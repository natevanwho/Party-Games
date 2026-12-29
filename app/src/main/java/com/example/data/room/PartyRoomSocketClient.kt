package com.example.data.room

import com.example.data.model.ActYourAgeQuestionCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CreatedRoomResponse(
    val roomCode: String,
    val hostToken: String,
    val hostPlayerId: String
)

class PartyRoomSocketClient(
    private val scope: CoroutineScope,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()
) {
    private val _roomState = MutableStateFlow<RoomStateProjection?>(null)
    val roomState: StateFlow<RoomStateProjection?> = _roomState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(RoomConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<RoomConnectionStatus> = _connectionStatus.asStateFlow()

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    private val _roomEnded = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val roomEnded: SharedFlow<String> = _roomEnded.asSharedFlow()

    private var activeWebSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var activeRelayHttpUrl: String = ""
    private var activeRoomCode: String = ""
    private var activeToken: String = ""
    private var intentionalClose: Boolean = false
    private var reconnectAttempt: Int = 0

    suspend fun createRoom(
        relayHttpUrl: String,
        gameType: RoomGameType,
        hostName: String
    ): Result<CreatedRoomResponse> = withContext(Dispatchers.IO) {
        val baseUrl = normalizeRelayHttpUrl(relayHttpUrl)
        if (baseUrl.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter your Cloudflare Worker URL first."))
        }
        val payload = JSONObject()
            .put("gameType", gameType.wireValue)
            .put("hostName", hostName.trim().ifEmpty { "Host" })
            .toString()

        val request = Request.Builder()
            .url("$baseUrl/rooms")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful) {
                    val serverMsg = json?.optString("error").orEmpty()
                    throw IllegalStateException(
                        serverMsg.ifEmpty { "Relay returned HTTP ${response.code}." }
                    )
                }
                val code = json?.optString("roomCode").orEmpty()
                val hostToken = json?.optString("hostToken").orEmpty()
                val hostPlayerId = json?.optString("hostPlayerId").orEmpty()
                if (code.isEmpty() || hostToken.isEmpty()) {
                    throw IllegalStateException("Invalid room response from relay.")
                }
                CreatedRoomResponse(
                    roomCode = code,
                    hostToken = hostToken,
                    hostPlayerId = hostPlayerId
                )
            }
        }
    }

    fun connectHost(relayHttpUrl: String, roomCode: String, hostToken: String) {
        activeRelayHttpUrl = normalizeRelayHttpUrl(relayHttpUrl)
        activeRoomCode = roomCode.trim().uppercase()
        activeToken = hostToken
        intentionalClose = false
        reconnectAttempt = 0
        openSocket()
    }

    fun reconnectIfNeeded() {
        if (intentionalClose || activeRelayHttpUrl.isEmpty() || activeRoomCode.isEmpty() || activeToken.isEmpty()) {
            return
        }
        if (_connectionStatus.value == RoomConnectionStatus.CONNECTED ||
            _connectionStatus.value == RoomConnectionStatus.CONNECTING
        ) {
            return
        }
        reconnectJob?.cancel()
        openSocket()
    }

    fun sendCommand(payload: JSONObject) {
        val ws = activeWebSocket
        if (ws == null || _connectionStatus.value != RoomConnectionStatus.CONNECTED) {
            _errors.tryEmit("Reconnecting to room… wait a second and try again.")
            reconnectIfNeeded()
            return
        }
        ws.send(payload.toString())
    }

    fun disconnect(clearState: Boolean = true) {
        intentionalClose = true
        reconnectJob?.cancel()
        reconnectJob = null
        activeWebSocket?.close(1000, "Host left")
        activeWebSocket = null
        _connectionStatus.value = RoomConnectionStatus.DISCONNECTED
        if (clearState) {
            activeRelayHttpUrl = ""
            activeRoomCode = ""
            activeToken = ""
            _roomState.value = null
        }
    }

    private fun openSocket() {
        reconnectJob?.cancel()
        activeWebSocket?.cancel()
        activeWebSocket = null

        val wsBase = relayHttpToWebSocketUrl(activeRelayHttpUrl)
        if (wsBase.isEmpty() || activeRoomCode.isEmpty()) return

        _connectionStatus.value = if (reconnectAttempt > 0) {
            RoomConnectionStatus.RECONNECTING
        } else {
            RoomConnectionStatus.CONNECTING
        }

        val url = "$wsBase/ws?room=${urlEncode(activeRoomCode)}&token=${urlEncode(activeToken)}"
        val request = Request.Builder().url(url).build()

        activeWebSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                _connectionStatus.value = RoomConnectionStatus.CONNECTED
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (webSocket === activeWebSocket) {
                    activeWebSocket = null
                }
                if (!intentionalClose) {
                    scheduleReconnect()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (webSocket === activeWebSocket) {
                    activeWebSocket = null
                }
                if (!intentionalClose) {
                    scheduleReconnect()
                }
            }
        })
    }

    private fun scheduleReconnect() {
        if (intentionalClose || activeRoomCode.isEmpty() || activeToken.isEmpty()) {
            _connectionStatus.value = RoomConnectionStatus.DISCONNECTED
            return
        }
        _connectionStatus.value = RoomConnectionStatus.RECONNECTING
        val attempt = reconnectAttempt++
        val delayMs = (1200L * (1 shl attempt.coerceAtMost(3))).coerceAtMost(8000L)
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!intentionalClose) {
                openSocket()
            }
        }
    }

    private fun handleIncomingMessage(text: String) {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return
        when (json.optString("type")) {
            "WELCOME" -> {
                val token = json.optString("token")
                if (token.isNotEmpty()) activeToken = token
            }
            "ROOM_STATE" -> {
                val stateObj = json.optJSONObject("state") ?: return
                val parsed = parseRoomState(stateObj)
                _roomState.value = parsed
                if (parsed.status == "ENDED") {
                    intentionalClose = true
                    _roomEnded.tryEmit("Room ended by Host.")
                }
            }
            "ERROR" -> {
                val message = json.optString("message").ifEmpty { "Room action failed." }
                _errors.tryEmit(message)
            }
            "ROOM_ENDED" -> {
                val reason = json.optString("reason").ifEmpty { "Room ended." }
                intentionalClose = true
                _connectionStatus.value = RoomConnectionStatus.DISCONNECTED
                _roomEnded.tryEmit(reason)
            }
        }
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseRoomState(obj: JSONObject): RoomStateProjection {
        val seats = obj.optJSONArray("seats").toObjectList().map { s ->
            RoomSeat(
                playerId = s.optString("playerId"),
                playerName = s.optString("playerName"),
                seatIndex = s.optInt("seatIndex"),
                isHost = s.optBoolean("isHost"),
                connected = s.optBoolean("connected")
            )
        }
        val joObj = obj.optJSONObject("justOne")
        val ayaObj = obj.optJSONObject("actYourAge")
        val hmObj = obj.optJSONObject("herdMentality")
        val bsObj = obj.optJSONObject("blankSlate")
        val impObj = obj.optJSONObject("imposter")

        return RoomStateProjection(
            roomCode = obj.optString("roomCode"),
            gameType = RoomGameType.fromWire(obj.optString("gameType")),
            status = obj.optString("status", "LOBBY"),
            myPlayerId = obj.optString("myPlayerId"),
            myName = obj.optString("myName"),
            mySeatIndex = obj.optInt("mySeatIndex", -1),
            isHost = obj.optBoolean("isHost"),
            seats = seats,
            justOne = joObj?.let { parseJustOne(it) },
            actYourAge = ayaObj?.let { parseActYourAge(it) },
            herdMentality = hmObj?.let { parseHerdMentality(it) },
            blankSlate = bsObj?.let { parseBlankSlate(it) },
            imposter = impObj?.let { parseImposter(it) }
        )
    }

    private fun parseJustOne(obj: JSONObject): JustOneRoomProjection {
        return JustOneRoomProjection(
            phase = obj.optString("phase", "PICK_NUMBER"),
            promptRevision = obj.optInt("promptRevision", 1),
            deckLengthMode = obj.optString("deckLengthMode", "AUTO_13_OR_TWO_TURNS"),
            cardNumberInGame = obj.optInt("cardNumberInGame", 1),
            deckTotalCards = obj.optInt("deckTotalCards", 13),
            deckRemaining = obj.optInt("deckRemaining", 13),
            wonCount = obj.optInt("wonCount", 0),
            guesserSeatIndex = obj.optInt("guesserSeatIndex", 0),
            guesserName = obj.optString("guesserName"),
            isGuesser = obj.optBoolean("isGuesser"),
            hostIsGuesser = obj.optBoolean("hostIsGuesser"),
            canReviewClues = obj.optBoolean("canReviewClues"),
            cluesPerWriter = obj.optInt("cluesPerWriter", 1),
            chosenSlotNumber = obj.optNullableInt("chosenSlotNumber"),
            mysteryWord = obj.optNullableString("mysteryWord"),
            mysteryCategory = obj.optNullableString("mysteryCategory"),
            mysteryWordId = obj.optNullableString("mysteryWordId"),
            writerStatuses = obj.optJSONArray("writerStatuses").toObjectList().map { w ->
                JustOneRoomWriterStatus(
                    seatIndex = w.optInt("seatIndex"),
                    playerId = w.optString("playerId"),
                    name = w.optString("name"),
                    cluesSubmitted = w.optBoolean("cluesSubmitted"),
                    skipped = w.optBoolean("skipped")
                )
            },
            myCluesSubmitted = obj.optBoolean("myCluesSubmitted"),
            myClues = obj.optJSONArray("myClues").toStringList(),
            reviewClues = obj.optJSONArray("reviewClues").toObjectList().map { c ->
                JustOneRoomClue(
                    id = c.optString("id"),
                    writerName = c.optString("writerName"),
                    rawText = c.optString("rawText"),
                    isAutoCanceled = c.optBoolean("isAutoCanceled"),
                    isManuallyOverridden = c.optBoolean("isManuallyOverridden"),
                    isCanceled = c.optBoolean("isCanceled")
                )
            },
            survivingClues = obj.optJSONArray("survivingClues").toStringList(),
            survivingClueDetails = obj.optJSONArray("survivingClueDetails").toObjectList().map { c ->
                com.example.data.room.JustOneRoomSurvivingClue(
                    id = c.optString("id"),
                    writerName = c.optString("writerName"),
                    rawText = c.optString("rawText")
                )
            },
            lastOutcome = obj.optNullableString("lastOutcome"),
            tierTitle = obj.optNullableString("tierTitle"),
            history = obj.optJSONArray("history").toObjectList().map { h ->
                JustOneRoomHistoryRecord(
                    cardNumber = h.optInt("cardNumber"),
                    guesserName = h.optString("guesserName"),
                    mysteryWord = h.optString("mysteryWord"),
                    outcome = h.optString("outcome"),
                    survivingClues = h.optJSONArray("survivingClues").toStringList(),
                    canceledClues = h.optJSONArray("canceledClues").toStringList()
                )
            }
        )
    }

    private fun parseActYourAge(obj: JSONObject): ActYourAgeRoomProjection {
        val lastResultObj = obj.optJSONObject("lastTurnResult")
        return ActYourAgeRoomProjection(
            phase = obj.optString("phase", "PICK_QUESTIONS"),
            promptRevision = obj.optInt("promptRevision", 1),
            rotationsTotal = obj.optInt("rotationsTotal", 3),
            currentRotation = obj.optInt("currentRotation", 1),
            turnNumber = obj.optInt("turnNumber", 1),
            totalTurns = obj.optInt("totalTurns", 1),
            drawPileRemaining = obj.optInt("drawPileRemaining", 0),
            actorId = obj.optString("actorId"),
            actorName = obj.optString("actorName"),
            isActor = obj.optBoolean("isActor"),
            secretAge = obj.optNullableInt("secretAge"),
            ageBracketTitle = obj.optNullableString("ageBracketTitle"),
            ageBracketTip = obj.optNullableString("ageBracketTip"),
            myHand = obj.optJSONArray("myHand").toObjectList().map { card ->
                ActYourAgeQuestionCard(
                    id = card.optString("id"),
                    category = card.optString("category"),
                    question = card.optString("question")
                )
            },
            myNewCardId = obj.optNullableString("myNewCardId"),
            myPickedCardId = obj.optNullableString("myPickedCardId"),
            myLockedQuestionText = obj.optNullableString("myLockedQuestionText"),
            questionProgress = obj.optJSONArray("questionProgress").toObjectList().map { q ->
                ActYourAgeRoomQuestionProgress(
                    playerId = q.optString("playerId"),
                    playerName = q.optString("playerName"),
                    submitted = q.optBoolean("submitted"),
                    skipped = q.optBoolean("skipped")
                )
            },
            askedQuestionsThisTurn = obj.optJSONArray("askedQuestionsThisTurn").toObjectList().map { a ->
                ActYourAgeRoomAskedQuestion(
                    guesserId = a.optString("guesserId"),
                    guesserName = a.optString("guesserName"),
                    question = a.optString("question"),
                    category = a.optString("category"),
                    isMine = a.optBoolean("isMine"),
                    isRead = a.optBoolean("isRead"),
                    cardId = a.optNullableString("cardId")
                )
            },
            readoutCheckedGuesserIds = obj.optJSONArray("readoutCheckedGuesserIds").toStringList(),
            mySubmittedGuess = obj.optNullableInt("mySubmittedGuess"),
            guessProgress = obj.optJSONArray("guessProgress").toObjectList().map { g ->
                ActYourAgeRoomQuestionProgress(
                    playerId = g.optString("playerId"),
                    playerName = g.optString("playerName"),
                    submitted = g.optBoolean("submitted"),
                    skipped = g.optBoolean("skipped")
                )
            },
            lastTurnResult = lastResultObj?.let { tr ->
                ActYourAgeRoomTurnResult(
                    turnNumber = tr.optInt("turnNumber"),
                    rotationNumber = tr.optInt("rotationNumber"),
                    actorId = tr.optString("actorId"),
                    actorName = tr.optString("actorName"),
                    secretAge = tr.optInt("secretAge"),
                    minDistance = tr.optInt("minDistance"),
                    exactMatchAwardedToActor = tr.optBoolean("exactMatchAwardedToActor"),
                    exactMatchCount = tr.optInt("exactMatchCount", if (tr.optBoolean("exactMatchAwardedToActor")) 1 else 0),
                    actorMissedPenalty = tr.optBoolean("actorMissedPenalty"),
                    actorPointsDelta = tr.optInt(
                        "actorPointsDelta",
                        when {
                            tr.optBoolean("exactMatchAwardedToActor") -> 1
                            tr.optBoolean("actorMissedPenalty") -> -1
                            else -> 0
                        }
                    ),
                    guessOutcomes = tr.optJSONArray("guessOutcomes").toObjectList().map { o ->
                        ActYourAgeRoomGuessOutcome(
                            playerId = o.optString("playerId"),
                            playerName = o.optString("playerName"),
                            guessedAge = o.optInt("guessedAge"),
                            distance = o.optInt("distance"),
                            isClosestWinner = o.optBoolean("isClosestWinner"),
                            isExactHit = o.optBoolean("isExactHit"),
                            pointsAwarded = o.optInt("pointsAwarded")
                        )
                    },
                    askedQuestions = tr.optJSONArray("askedQuestions").toObjectList().map { a ->
                        ActYourAgeRoomAskedQuestion(
                            guesserId = a.optString("guesserId"),
                            guesserName = a.optString("guesserName"),
                            question = a.optString("question"),
                            category = a.optString("category"),
                            isMine = false,
                            isRead = true
                        )
                    }
                )
            },
            leaderboard = obj.optJSONArray("leaderboard").toObjectList().map { p ->
                ActYourAgeRoomLeaderboardEntry(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    circleIndex = p.optInt("circleIndex"),
                    score = p.optInt("score"),
                    closestWins = p.optInt("closestWins"),
                    exactHitsAsGuesser = p.optInt("exactHitsAsGuesser"),
                    exactBonusesAsActor = p.optInt("exactBonusesAsActor")
                )
            }
        )
    }

    private fun parseHerdMentality(obj: JSONObject): HerdMentalityRoomProjection {
        val evalObj = obj.optJSONObject("liveEvaluation")
        val lastRoundObj = obj.optJSONObject("lastRoundResult")
        return HerdMentalityRoomProjection(
            phase = obj.optString("phase", "WRITE_ANSWERS"),
            promptRevision = obj.optInt("promptRevision", 1),
            roundNumber = obj.optInt("roundNumber", 1),
            winTargetCows = obj.optInt("winTargetCows", 8),
            questionId = obj.optString("questionId"),
            questionCategory = obj.optString("questionCategory", "Herd Mentality"),
            question = obj.optString("question"),
            pinkCowHolderId = obj.optNullableString("pinkCowHolderId"),
            pinkCowHolderName = obj.optNullableString("pinkCowHolderName"),
            isMePinkCowHolder = obj.optBoolean("isMePinkCowHolder"),
            players = obj.optJSONArray("players").toObjectList().map { p ->
                HerdMentalityRoomPlayer(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    circleIndex = p.optInt("circleIndex"),
                    cows = p.optInt("cows"),
                    roundsWon = p.optInt("roundsWon"),
                    pinkCowPickups = p.optInt("pinkCowPickups"),
                    hasPinkCow = p.optBoolean("hasPinkCow")
                )
            },
            submissionStatuses = obj.optJSONArray("submissionStatuses").toObjectList().map { s ->
                HerdMentalityRoomSubmissionStatus(
                    playerId = s.optString("playerId"),
                    name = s.optString("name"),
                    submitted = s.optBoolean("submitted"),
                    skipped = s.optBoolean("skipped")
                )
            },
            hasSubmitted = obj.optBoolean("hasSubmitted"),
            mySubmittedAnswer = obj.optNullableString("mySubmittedAnswer"),
            answerGroups = obj.optJSONArray("answerGroups").toObjectList().map { g ->
                HerdMentalityRoomAnswerGroup(
                    groupId = g.optString("groupId"),
                    displayLabel = g.optString("displayLabel"),
                    members = g.optJSONArray("members").toObjectList().map { m ->
                        HerdMentalityRoomAnswerMember(
                            playerId = m.optString("playerId"),
                            playerName = m.optString("playerName"),
                            rawAnswer = m.optString("rawAnswer")
                        )
                    }
                )
            },
            liveEvaluation = evalObj?.let { ev ->
                HerdMentalityRoomLiveEval(
                    winningGroupId = ev.optNullableString("winningGroupId"),
                    winningLabel = ev.optNullableString("winningLabel"),
                    cowWinnerIds = ev.optJSONArray("cowWinnerIds").toStringList(),
                    cowWinnerNames = ev.optJSONArray("cowWinnerNames").toStringList(),
                    isMajorityTie = ev.optBoolean("isMajorityTie"),
                    allUnique = ev.optBoolean("allUnique"),
                    pinkCowRecipientId = ev.optNullableString("pinkCowRecipientId"),
                    pinkCowRecipientName = ev.optNullableString("pinkCowRecipientName"),
                    nextPinkCowHolderId = ev.optNullableString("nextPinkCowHolderId"),
                    nextPinkCowHolderName = ev.optNullableString("nextPinkCowHolderName"),
                    pinkCowChanged = ev.optBoolean("pinkCowChanged"),
                    soloAnswerPlayerIds = ev.optJSONArray("soloAnswerPlayerIds").toStringList()
                )
            },
            lastRoundResult = lastRoundObj?.let { parseHerdRoundRecord(it) },
            winnerPlayerId = obj.optNullableString("winnerPlayerId"),
            winnerName = obj.optNullableString("winnerName"),
            history = obj.optJSONArray("history").toObjectList().map { parseHerdRoundRecord(it) }
        )
    }

    private fun parseHerdRoundRecord(obj: JSONObject): HerdMentalityRoomRoundRecord {
        return HerdMentalityRoomRoundRecord(
            roundNumber = obj.optInt("roundNumber"),
            question = obj.optString("question"),
            winningGroupId = obj.optNullableString("winningGroupId"),
            winningLabel = obj.optNullableString("winningLabel"),
            cowWinnerIds = obj.optJSONArray("cowWinnerIds").toStringList(),
            cowWinnerNames = obj.optJSONArray("cowWinnerNames").toStringList(),
            isMajorityTie = obj.optBoolean("isMajorityTie"),
            allUnique = obj.optBoolean("allUnique"),
            pinkCowRecipientId = obj.optNullableString("pinkCowRecipientId"),
            pinkCowRecipientName = obj.optNullableString("pinkCowRecipientName"),
            pinkCowChanged = obj.optBoolean("pinkCowChanged"),
            pinkCowHolderIdAfter = obj.optNullableString("pinkCowHolderIdAfter"),
            pinkCowHolderNameAfter = obj.optNullableString("pinkCowHolderNameAfter"),
            tiebreakerTriggered = obj.optBoolean("tiebreakerTriggered"),
            winTargetAfter = obj.optInt("winTargetAfter", 8),
            groupsSummary = obj.optJSONArray("groupsSummary").toStringList()
        )
    }

    private fun parseBlankSlate(obj: JSONObject): BlankSlateRoomProjection {
        val evalObj = obj.optJSONObject("liveEvaluation")
        val lastRoundObj = obj.optJSONObject("lastRoundResult")
        return BlankSlateRoomProjection(
            phase = obj.optString("phase", "WRITE_ANSWERS"),
            promptRevision = obj.optInt("promptRevision", 1),
            roundNumber = obj.optInt("roundNumber", 1),
            winTargetPoints = obj.optInt("winTargetPoints", 25),
            cueId = obj.optString("cueId"),
            cueCategory = obj.optString("cueCategory", "Blank Slate"),
            cue = obj.optString("cue"),
            players = obj.optJSONArray("players").toObjectList().map { p ->
                BlankSlateRoomPlayer(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    circleIndex = p.optInt("circleIndex"),
                    score = p.optInt("score"),
                    exactPairsCount = p.optInt("exactPairsCount"),
                    crowdMatchesCount = p.optInt("crowdMatchesCount")
                )
            },
            submissionStatuses = obj.optJSONArray("submissionStatuses").toObjectList().map { s ->
                BlankSlateRoomSubmissionStatus(
                    playerId = s.optString("playerId"),
                    name = s.optString("name"),
                    submitted = s.optBoolean("submitted"),
                    skipped = s.optBoolean("skipped")
                )
            },
            hasSubmitted = obj.optBoolean("hasSubmitted"),
            mySubmittedAnswer = obj.optNullableString("mySubmittedAnswer"),
            answerGroups = obj.optJSONArray("answerGroups").toObjectList().map { g ->
                BlankSlateRoomAnswerGroup(
                    groupId = g.optString("groupId"),
                    displayLabel = g.optString("displayLabel"),
                    pointsEach = g.optInt("pointsEach"),
                    members = g.optJSONArray("members").toObjectList().map { m ->
                        BlankSlateRoomAnswerMember(
                            playerId = m.optString("playerId"),
                            playerName = m.optString("playerName"),
                            rawAnswer = m.optString("rawAnswer")
                        )
                    }
                )
            },
            liveEvaluation = evalObj?.let { ev ->
                val ptsObj = ev.optJSONObject("playerPointsAwarded")
                val ptsMap = buildMap {
                    if (ptsObj != null) {
                        val keys = ptsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            put(k, ptsObj.optInt(k, 0))
                        }
                    }
                }
                BlankSlateRoomLiveEval(
                    pairGroupIds = ev.optJSONArray("pairGroupIds").toStringList(),
                    crowdGroupIds = ev.optJSONArray("crowdGroupIds").toStringList(),
                    playerPointsAwarded = ptsMap,
                    winnerPlayerId = ev.optNullableString("winnerPlayerId"),
                    winnerName = ev.optNullableString("winnerName"),
                    nextWinTargetPoints = ev.optInt("nextWinTargetPoints", 25),
                    tiebreakerTriggered = ev.optBoolean("tiebreakerTriggered")
                )
            },
            lastRoundResult = lastRoundObj?.let { parseBlankSlateRoundRecord(it) },
            winnerPlayerId = obj.optNullableString("winnerPlayerId"),
            winnerName = obj.optNullableString("winnerName"),
            history = obj.optJSONArray("history").toObjectList().map { parseBlankSlateRoundRecord(it) }
        )
    }

    private fun parseBlankSlateRoundRecord(obj: JSONObject): BlankSlateRoomRoundRecord {
        return BlankSlateRoomRoundRecord(
            roundNumber = obj.optInt("roundNumber"),
            cue = obj.optString("cue"),
            pairLabels = obj.optJSONArray("pairLabels").toStringList(),
            crowdLabels = obj.optJSONArray("crowdLabels").toStringList(),
            pairWinnerNames = obj.optJSONArray("pairWinnerNames").toStringList(),
            crowdWinnerNames = obj.optJSONArray("crowdWinnerNames").toStringList(),
            tiebreakerTriggered = obj.optBoolean("tiebreakerTriggered"),
            winTargetAfter = obj.optInt("winTargetAfter", 25),
            groupsSummary = obj.optJSONArray("groupsSummary").toStringList()
        )
    }

    private fun parseImposter(obj: JSONObject): ImposterRoomProjection {
        val resultsObj = obj.optJSONObject("results")
        val endsAtMs = if (obj.has("discussionEndsAtMs") && !obj.isNull("discussionEndsAtMs")) {
            obj.optLong("discussionEndsAtMs")
        } else {
            null
        }
        return ImposterRoomProjection(
            mode = obj.optString("mode", "WORDS"),
            phase = obj.optString("phase", "ROLE_VIEW"),
            promptRevision = obj.optInt("promptRevision", 1),
            roundNumber = obj.optInt("roundNumber", 1),
            discussionSeconds = obj.optInt("discussionSeconds", 0),
            discussionEndsAtMs = endsAtMs,
            category = obj.optString("category", "Mixed"),
            promptId = obj.optNullableString("promptId"),
            isMeImposter = obj.optNullableBoolean("isMeImposter"),
            myWord = obj.optNullableString("myWord"),
            myQuestion = obj.optNullableString("myQuestion"),
            secretWord = obj.optNullableString("secretWord"),
            mainQuestion = obj.optNullableString("mainQuestion"),
            imposterQuestion = obj.optNullableString("imposterQuestion"),
            mainQuestionRevealed = obj.optBoolean("mainQuestionRevealed"),
            startingPlayerId = obj.optString("startingPlayerId"),
            startingPlayerName = obj.optString("startingPlayerName"),
            isMeReady = obj.optBoolean("isMeReady"),
            mySubmittedAnswer = obj.optNullableString("mySubmittedAnswer"),
            myVoteNoImposters = obj.optBoolean("myVoteNoImposters"),
            myVoteSuspectIds = obj.optJSONArray("myVoteSuspectIds").toStringList(),
            hasVoted = obj.optBoolean("hasVoted"),
            playerStatuses = obj.optJSONArray("playerStatuses").toObjectList().map { p ->
                ImposterRoomPlayerStatus(
                    playerId = p.optString("playerId"),
                    playerName = p.optString("playerName"),
                    seatIndex = p.optInt("seatIndex"),
                    ready = p.optBoolean("ready"),
                    answerSubmitted = p.optBoolean("answerSubmitted"),
                    submittedAnswer = p.optNullableString("submittedAnswer"),
                    hasVoted = p.optBoolean("hasVoted"),
                    isImposter = p.optNullableBoolean("isImposter"),
                    wasAccused = p.optBoolean("wasAccused"),
                    voteCount = p.optInt("voteCount", 0),
                    voters = p.optJSONArray("voters").toStringList(),
                    skipped = p.optBoolean("skipped")
                )
            },
            results = resultsObj?.let { r ->
                ImposterRoomResult(
                    headline = r.optString("headline"),
                    subline = r.optString("subline"),
                    crewWon = r.optBoolean("crewWon"),
                    votedNoImposters = r.optBoolean("votedNoImposters"),
                    accusedIds = r.optJSONArray("accusedIds").toStringList(),
                    noImpostersVotes = r.optInt("noImpostersVotes", 0),
                    noImpostersVoterNames = r.optJSONArray("noImpostersVoterNames").toStringList()
                )
            }
        )
    }

    private fun JSONArray?.toObjectList(): List<JSONObject> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                optJSONObject(i)?.let { add(it) }
            }
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                val value = optString(i)
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key)
        return value.ifEmpty { null }
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }

    private fun JSONObject.optNullableBoolean(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return optBoolean(key)
    }
}
