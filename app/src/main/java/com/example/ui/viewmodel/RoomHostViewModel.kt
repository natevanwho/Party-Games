package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.local.DEFAULT_ROOM_RELAY_URL
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.BLANK_SLATE_DEFAULT_WIN_TARGET
import com.example.data.model.BlankSlateCueCard
import com.example.data.model.GameMode
import com.example.data.model.HerdMentalityPromptCard
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.WordItem
import com.example.data.repository.GameRepository
import com.example.data.room.ImposterRoomPromptItem
import com.example.data.room.PartyRoomSocketClient
import com.example.data.room.PendingRoomDeckConfig
import com.example.data.room.RoomConnectionStatus
import com.example.data.room.RoomGameType
import com.example.data.room.RoomStateProjection
import com.example.data.room.buildGuestInviteUrl
import com.example.data.room.normalizeGuestBaseUrl
import com.example.data.room.normalizeRelayHttpUrl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class RoomHostUiState(
    val relayUrl: String = DEFAULT_ROOM_RELAY_URL,
    val guestBaseUrl: String = DEFAULT_GUEST_PWA_BASE_URL,
    val hostNameDraft: String = "",
    val isCreatingRoom: Boolean = false,
    val errorMessage: String? = null,
    val pendingDeck: PendingRoomDeckConfig? = null,
    val unlockedSecretKey: String? = null,
    val roomEndedNotice: String? = null
)

class RoomHostViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val socketClient = PartyRoomSocketClient(viewModelScope)

    val roomState: StateFlow<RoomStateProjection?> = socketClient.roomState
    val connectionStatus: StateFlow<RoomConnectionStatus> = socketClient.connectionStatus

    private val _uiState = MutableStateFlow(RoomHostUiState())
    val uiState: StateFlow<RoomHostUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncPreferences.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        relayUrl = prefs.roomRelayUrl.ifBlank { DEFAULT_ROOM_RELAY_URL },
                        guestBaseUrl = prefs.guestPwaBaseUrl.ifBlank { DEFAULT_GUEST_PWA_BASE_URL }
                    )
                }
            }
        }
        viewModelScope.launch {
            socketClient.errors.collect { message ->
                _uiState.update { it.copy(errorMessage = message) }
            }
        }
        viewModelScope.launch {
            socketClient.roomEnded.collect { reason ->
                _uiState.update { it.copy(roomEndedNotice = reason) }
            }
        }
    }

    fun updateHostNameDraft(name: String) {
        _uiState.update { it.copy(hostNameDraft = name, errorMessage = null) }
    }

    fun prefillHostNameIfBlank(recentNames: List<String>) {
        val candidate = recentNames.firstOrNull()?.trim().orEmpty()
        if (candidate.isEmpty()) return
        _uiState.update { state ->
            if (state.hostNameDraft.isBlank()) state.copy(hostNameDraft = candidate) else state
        }
    }

    fun saveRelayConfig(relayUrl: String, guestBaseUrl: String) {
        val cleanRelay = normalizeRelayHttpUrl(relayUrl).ifEmpty { DEFAULT_ROOM_RELAY_URL }
        val cleanGuest = normalizeGuestBaseUrl(guestBaseUrl)
        viewModelScope.launch {
            repository.setRoomRelayConfig(cleanRelay, cleanGuest)
        }
        _uiState.update {
            it.copy(
                relayUrl = cleanRelay,
                guestBaseUrl = cleanGuest,
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun unlockSecret(key: String) {
        _uiState.update { it.copy(unlockedSecretKey = key) }
    }

    fun clearUnlockedSecret() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
    }

    fun currentInviteUrl(): String? {
        val room = roomState.value ?: return null
        val state = _uiState.value
        return buildGuestInviteUrl(
            guestBaseUrl = state.guestBaseUrl,
            roomCode = room.roomCode,
            relayHttpUrl = state.relayUrl
        )
    }

    suspend fun openJustOneRoom(
        hostName: String,
        deckLengthMode: JustOneDeckLengthMode,
        words: List<WordItem>
    ): Boolean {
        val cleanHost = hostName.trim().ifEmpty { "Host" }
        return openRoomInternal(
            hostName = cleanHost,
            deck = PendingRoomDeckConfig(
                gameType = RoomGameType.JUST_ONE,
                justOneDeckLengthMode = deckLengthMode,
                justOneWords = words
            )
        )
    }

    suspend fun openActYourAgeRoom(
        hostName: String,
        rotations: Int,
        cards: List<ActYourAgeQuestionCard>
    ): Boolean {
        val cleanHost = hostName.trim().ifEmpty { "Host" }
        return openRoomInternal(
            hostName = cleanHost,
            deck = PendingRoomDeckConfig(
                gameType = RoomGameType.ACT_YOUR_AGE,
                actYourAgeRotations = rotations.coerceIn(1, 3),
                actYourAgeCards = cards
            )
        )
    }

    suspend fun openHerdMentalityRoom(
        hostName: String,
        questions: List<HerdMentalityPromptCard>
    ): Boolean {
        val cleanHost = hostName.trim().ifEmpty { "Host" }
        return openRoomInternal(
            hostName = cleanHost,
            deck = PendingRoomDeckConfig(
                gameType = RoomGameType.HERD_MENTALITY,
                herdQuestions = questions
            )
        )
    }

    suspend fun openBlankSlateRoom(
        hostName: String,
        cues: List<BlankSlateCueCard>,
        winTargetPoints: Int = BLANK_SLATE_DEFAULT_WIN_TARGET
    ): Boolean {
        val cleanHost = hostName.trim().ifEmpty { "Host" }
        return openRoomInternal(
            hostName = cleanHost,
            deck = PendingRoomDeckConfig(
                gameType = RoomGameType.BLANK_SLATE,
                blankSlateCues = cues,
                blankSlateWinTarget = winTargetPoints.coerceIn(5, 100)
            )
        )
    }

    suspend fun openImposterRoom(
        hostName: String,
        mode: GameMode,
        imposterCount: Int,
        isRandomImposterCount: Boolean,
        discussionSeconds: Int,
        prompts: List<ImposterRoomPromptItem>
    ): Boolean {
        val cleanHost = hostName.trim().ifEmpty { "Host" }
        return openRoomInternal(
            hostName = cleanHost,
            deck = PendingRoomDeckConfig(
                gameType = RoomGameType.IMPOSTER,
                imposterMode = mode,
                imposterCount = imposterCount.coerceIn(0, 4),
                isRandomImposterCount = isRandomImposterCount,
                imposterDiscussionSeconds = 0,
                imposterPrompts = prompts
            )
        )
    }

    private suspend fun openRoomInternal(
        hostName: String,
        deck: PendingRoomDeckConfig
    ): Boolean {
        val relay = normalizeRelayHttpUrl(_uiState.value.relayUrl).ifEmpty { DEFAULT_ROOM_RELAY_URL }

        _uiState.update {
            it.copy(
                isCreatingRoom = true,
                errorMessage = null,
                roomEndedNotice = null,
                unlockedSecretKey = null,
                pendingDeck = deck,
                hostNameDraft = hostName
            )
        }

        val result = socketClient.createRoom(
            relayHttpUrl = relay,
            gameType = deck.gameType,
            hostName = hostName
        )

        return result.fold(
            onSuccess = { created ->
                repository.recordRecentPlayers(listOf(hostName))
                socketClient.connectHost(relay, created.roomCode, created.hostToken)
                _uiState.update { it.copy(isCreatingRoom = false) }
                true
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        isCreatingRoom = false,
                        errorMessage = err.message ?: "Unable to open QR room."
                    )
                }
                false
            }
        )
    }

    fun reconnectIfNeeded() {
        socketClient.reconnectIfNeeded()
    }

    fun updateHostNameInLobby(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter a Host name first.") }
            return
        }
        viewModelScope.launch { repository.recordRecentPlayers(listOf(clean)) }
        _uiState.update { it.copy(hostNameDraft = clean) }
        socketClient.sendCommand(
            JSONObject().put("type", "HOST_UPDATE_NAME").put("name", clean)
        )
    }

    fun reorderSeat(fromIndex: Int, toIndex: Int) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "REORDER_SEAT")
                .put("fromIndex", fromIndex)
                .put("toIndex", toIndex)
        )
    }

    fun kickSeat(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "KICK_SEAT").put("playerId", playerId)
        )
    }

    fun startRoomGame() {
        val deck = _uiState.value.pendingDeck ?: return
        when (deck.gameType) {
            RoomGameType.JUST_ONE -> {
                val wordsArray = JSONArray()
                deck.justOneWords.forEach { w ->
                    wordsArray.put(
                        JSONObject()
                            .put("id", w.id)
                            .put("category", w.category)
                            .put("word", w.word)
                    )
                }
                socketClient.sendCommand(
                    JSONObject()
                        .put("type", "START_JUST_ONE")
                        .put("deckLengthMode", deck.justOneDeckLengthMode.name)
                        .put("words", wordsArray)
                )
            }
            RoomGameType.ACT_YOUR_AGE -> {
                val cardsArray = JSONArray()
                deck.actYourAgeCards.forEach { c ->
                    cardsArray.put(
                        JSONObject()
                            .put("id", c.id)
                            .put("category", c.category)
                            .put("question", c.question)
                    )
                }
                socketClient.sendCommand(
                    JSONObject()
                        .put("type", "START_ACT_YOUR_AGE")
                        .put("rotations", deck.actYourAgeRotations)
                        .put("cards", cardsArray)
                )
            }
            RoomGameType.HERD_MENTALITY -> {
                val questionsArray = JSONArray()
                deck.herdQuestions.forEach { q ->
                    questionsArray.put(
                        JSONObject()
                            .put("id", q.id)
                            .put("category", q.category)
                            .put("question", q.question)
                            .put("addedAtMs", q.addedAtMs)
                    )
                }
                socketClient.sendCommand(
                    JSONObject()
                        .put("type", "START_HERD_MENTALITY")
                        .put("questions", questionsArray)
                )
            }
            RoomGameType.BLANK_SLATE -> {
                val cuesArray = JSONArray()
                deck.blankSlateCues.forEach { c ->
                    cuesArray.put(
                        JSONObject()
                            .put("id", c.id)
                            .put("category", c.category)
                            .put("cue", c.cue)
                            .put("addedAtMs", c.addedAtMs)
                    )
                }
                socketClient.sendCommand(
                    JSONObject()
                        .put("type", "START_BLANK_SLATE")
                        .put("winTargetPoints", deck.blankSlateWinTarget)
                        .put("cues", cuesArray)
                )
            }
            RoomGameType.IMPOSTER -> {
                val promptsArray = JSONArray()
                deck.imposterPrompts.forEach { p ->
                    val obj = JSONObject()
                        .put("id", p.id)
                        .put("category", p.category)
                    if (deck.imposterMode == GameMode.QUESTIONS) {
                        obj.put("mainQuestion", p.mainQuestion)
                        obj.put("imposterQuestion", p.imposterQuestion)
                    } else {
                        obj.put("word", p.word)
                    }
                    promptsArray.put(obj)
                }
                socketClient.sendCommand(
                    JSONObject()
                        .put("type", "START_IMPOSTER")
                        .put("mode", deck.imposterMode.name)
                        .put("imposterCountOption", deck.imposterCount)
                        .put("isRandomImposterCount", deck.isRandomImposterCount)
                        .put("discussionSeconds", 0)
                        .put("prompts", promptsArray)
                )
            }
        }
        _uiState.update { it.copy(unlockedSecretKey = null) }
    }

    fun playAgain() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "PLAY_AGAIN"))
    }

    fun switchGame(targetGame: RoomGameType) {
        _uiState.update { it.copy(unlockedSecretKey = null, errorMessage = null) }
        socketClient.sendCommand(
            JSONObject()
                .put("type", "SWITCH_GAME")
                .put("gameType", targetGame.wireValue)
        )
        viewModelScope.launch {
            val allPacks = repository.getCurrentPacksSnapshot()
            val nextDeck = when (targetGame) {
                RoomGameType.IMPOSTER -> {
                    val prompts = allPacks
                        .filter { it.isForImposter() && it.mode == GameMode.WORDS }
                        .flatMap { pack ->
                            pack.wordItems.map { w ->
                                ImposterRoomPromptItem(id = w.id, category = w.category, word = w.word)
                            }
                        }
                        .distinctBy { it.word.trim().lowercase() }
                    PendingRoomDeckConfig(
                        gameType = RoomGameType.IMPOSTER,
                        imposterMode = GameMode.WORDS,
                        imposterCount = 1,
                        isRandomImposterCount = false,
                        imposterDiscussionSeconds = 0,
                        imposterPrompts = prompts
                    )
                }
                RoomGameType.JUST_ONE -> {
                    val words = allPacks
                        .filter { it.isForJustOne() }
                        .flatMap { it.wordItems }
                        .distinctBy { it.word.trim().lowercase() }
                    PendingRoomDeckConfig(
                        gameType = RoomGameType.JUST_ONE,
                        justOneDeckLengthMode = JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
                        justOneWords = words
                    )
                }
                RoomGameType.ACT_YOUR_AGE -> {
                    val cards = allPacks
                        .filter { it.isForActYourAge() }
                        .flatMap { it.wordItems }
                        .distinctBy { it.word.trim().lowercase() }
                        .map { ActYourAgeQuestionCard(id = it.id, category = it.category, question = it.word) }
                    PendingRoomDeckConfig(
                        gameType = RoomGameType.ACT_YOUR_AGE,
                        actYourAgeRotations = 3,
                        actYourAgeCards = cards
                    )
                }
                RoomGameType.HERD_MENTALITY -> {
                    val questions = allPacks
                        .filter { it.isForHerdMentality() }
                        .flatMap { it.wordItems }
                        .distinctBy { it.word.trim().lowercase() }
                        .map {
                            HerdMentalityPromptCard(
                                id = it.id,
                                category = it.category,
                                question = it.word,
                                addedAtMs = it.addedAtMs
                            )
                        }
                    PendingRoomDeckConfig(
                        gameType = RoomGameType.HERD_MENTALITY,
                        herdQuestions = questions
                    )
                }
                RoomGameType.BLANK_SLATE -> {
                    val cues = allPacks
                        .filter { it.isForBlankSlate() }
                        .flatMap { it.wordItems }
                        .distinctBy { it.word.trim().lowercase() }
                        .map {
                            BlankSlateCueCard(
                                id = it.id,
                                category = it.category,
                                cue = it.word,
                                addedAtMs = it.addedAtMs
                            )
                        }
                    PendingRoomDeckConfig(
                        gameType = RoomGameType.BLANK_SLATE,
                        blankSlateCues = cues,
                        blankSlateWinTarget = BLANK_SLATE_DEFAULT_WIN_TARGET
                    )
                }
            }
            _uiState.update { state ->
                if (state.pendingDeck?.gameType == targetGame &&
                    state.pendingDeck.gameType == RoomGameType.IMPOSTER &&
                    state.pendingDeck.imposterPrompts.isNotEmpty()
                ) {
                    state
                } else {
                    state.copy(pendingDeck = nextDeck)
                }
            }
        }
    }

    fun updatePendingImposterConfig(
        mode: GameMode,
        imposterCount: Int,
        isRandomImposterCount: Boolean,
        discussionSeconds: Int
    ) {
        val current = _uiState.value.pendingDeck ?: return
        if (current.gameType != RoomGameType.IMPOSTER) return
        val modeChanged = current.imposterMode != mode
        _uiState.update {
            it.copy(
                pendingDeck = current.copy(
                    imposterMode = mode,
                    imposterCount = imposterCount.coerceIn(0, 4),
                    isRandomImposterCount = isRandomImposterCount,
                    imposterDiscussionSeconds = discussionSeconds.coerceIn(0, 300)
                )
            )
        }
        if (modeChanged) {
            viewModelScope.launch {
                val allPacks = repository.getCurrentPacksSnapshot()
                val prompts = allPacks
                    .filter { it.isForImposter() && it.mode == mode }
                    .flatMap { pack ->
                        if (mode == GameMode.QUESTIONS) {
                            pack.questionItems.map { q ->
                                ImposterRoomPromptItem(
                                    id = q.id,
                                    category = q.category,
                                    mainQuestion = q.mainQuestion,
                                    imposterQuestion = q.imposterQuestion
                                )
                            }
                        } else {
                            pack.wordItems.map { w ->
                                ImposterRoomPromptItem(id = w.id, category = w.category, word = w.word)
                            }
                        }
                    }
                _uiState.update { st ->
                    val cur = st.pendingDeck
                    if (cur != null && cur.gameType == RoomGameType.IMPOSTER && cur.imposterMode == mode) {
                        st.copy(pendingDeck = cur.copy(imposterPrompts = prompts))
                    } else {
                        st
                    }
                }
            }
        }
    }

    fun updatePendingActYourAgeRotations(rotations: Int) {
        val current = _uiState.value.pendingDeck ?: return
        if (current.gameType != RoomGameType.ACT_YOUR_AGE) return
        _uiState.update {
            it.copy(
                pendingDeck = current.copy(actYourAgeRotations = rotations.coerceIn(1, 3))
            )
        }
    }

    // ==================== JUST ONE COMMANDS ====================

    fun joPickSlot(slotIndex: Int) {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(
            JSONObject().put("type", "JO_PICK_SLOT").put("slotIndex", slotIndex)
        )
    }

    fun joSubmitClues(clues: List<String>) {
        val arr = JSONArray()
        clues.forEach { arr.put(it.trim()) }
        socketClient.sendCommand(
            JSONObject().put("type", "JO_SUBMIT_CLUES").put("clues", arr)
        )
    }

    fun joSkipWriter(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "JO_SKIP_WRITER").put("playerId", playerId)
        )
    }

    fun joSkipGuesser() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "JO_SKIP_GUESSER"))
    }

    fun joForceToReview() {
        socketClient.sendCommand(JSONObject().put("type", "JO_FORCE_TO_REVIEW"))
    }

    fun joToggleClue(clueId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "JO_TOGGLE_CLUE").put("clueId", clueId)
        )
    }

    fun joConfirmClues() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "JO_CONFIRM_CLUES"))
    }

    fun joRecordOutcome(outcome: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "JO_RECORD_OUTCOME").put("outcome", outcome)
        )
    }

    fun joNextCard() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "JO_NEXT_CARD"))
    }

    fun joSkipCard() {
        recordSkippedJustOneCard()
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "JO_SKIP_CARD"))
    }

    // ==================== ACT YOUR AGE COMMANDS ====================

    fun ayaSubmitQuestion(cardId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "AYA_SUBMIT_QUESTION").put("cardId", cardId)
        )
    }

    fun ayaForceToReadout() {
        socketClient.sendCommand(JSONObject().put("type", "AYA_FORCE_TO_READOUT"))
    }

    fun ayaToggleReadout(guesserId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "AYA_TOGGLE_READOUT").put("guesserId", guesserId)
        )
    }

    fun ayaStartGuessing() {
        socketClient.sendCommand(JSONObject().put("type", "AYA_START_GUESSING"))
    }

    fun ayaSubmitGuess(age: Int) {
        socketClient.sendCommand(
            JSONObject().put("type", "AYA_SUBMIT_GUESS").put("age", age)
        )
    }

    fun ayaForceScoreTurn() {
        socketClient.sendCommand(JSONObject().put("type", "AYA_FORCE_SCORE_TURN"))
    }

    fun ayaOverrideGuess(playerId: String, age: Int) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "AYA_OVERRIDE_GUESS")
                .put("playerId", playerId)
                .put("age", age)
        )
    }

    fun ayaNextTurn() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "AYA_NEXT_TURN"))
    }

    fun ayaSkipQuestion(guesserId: String? = null) {
        recordSkippedActYourAgeQuestions(guesserId)
        _uiState.update { it.copy(unlockedSecretKey = null) }
        val cmd = JSONObject().put("type", "AYA_SKIP_QUESTION")
        if (!guesserId.isNullOrBlank()) {
            cmd.put("guesserId", guesserId)
        }
        socketClient.sendCommand(cmd)
    }

    fun ayaSkipActor() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "AYA_SKIP_ACTOR"))
    }

    fun ayaSkipPlayer(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "AYA_SKIP_PLAYER").put("playerId", playerId)
        )
    }

    // ==================== HERD MENTALITY COMMANDS ====================

    fun hmSubmitAnswer(answer: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "HM_SUBMIT_ANSWER").put("answer", answer.trim())
        )
    }

    fun hmForceToReview() {
        socketClient.sendCommand(JSONObject().put("type", "HM_FORCE_TO_REVIEW"))
    }

    fun hmMergeGroups(sourceGroupId: String, targetGroupId: String) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "HM_MERGE_GROUPS")
                .put("sourceGroupId", sourceGroupId)
                .put("targetGroupId", targetGroupId)
        )
    }

    fun hmSplitAnswer(groupId: String, playerId: String) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "HM_SPLIT_ANSWER")
                .put("groupId", groupId)
                .put("playerId", playerId)
        )
    }

    fun hmConfirmRound() {
        socketClient.sendCommand(JSONObject().put("type", "HM_CONFIRM_ROUND"))
    }

    fun hmNextRound() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "HM_NEXT_ROUND"))
    }

    fun hmSkipQuestion() {
        recordSkippedHerdQuestion()
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "HM_SKIP_QUESTION"))
    }

    fun hmSkipPlayer(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "HM_SKIP_PLAYER").put("playerId", playerId)
        )
    }

    // ==================== BLANK SLATE COMMANDS ====================

    fun bsSubmitAnswer(answer: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "BS_SUBMIT_ANSWER").put("answer", answer.trim())
        )
    }

    fun bsForceToReview() {
        socketClient.sendCommand(JSONObject().put("type", "BS_FORCE_TO_REVIEW"))
    }

    fun bsMergeGroups(sourceGroupId: String, targetGroupId: String) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "BS_MERGE_GROUPS")
                .put("sourceGroupId", sourceGroupId)
                .put("targetGroupId", targetGroupId)
        )
    }

    fun bsSplitAnswer(groupId: String, playerId: String) {
        socketClient.sendCommand(
            JSONObject()
                .put("type", "BS_SPLIT_ANSWER")
                .put("groupId", groupId)
                .put("playerId", playerId)
        )
    }

    fun bsConfirmRound() {
        socketClient.sendCommand(JSONObject().put("type", "BS_CONFIRM_ROUND"))
    }

    fun bsNextRound() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "BS_NEXT_ROUND"))
    }

    fun bsSkipCue() {
        recordSkippedBlankSlateCue()
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "BS_SKIP_CUE"))
    }

    fun bsSkipPlayer(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "BS_SKIP_PLAYER").put("playerId", playerId)
        )
    }

    // ==================== IMPOSTER COMMANDS ====================

    fun impMarkReady(ready: Boolean = true) {
        socketClient.sendCommand(
            JSONObject().put("type", "IMP_MARK_READY").put("ready", ready)
        )
    }

    fun impSubmitAnswer(answer: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "IMP_SUBMIT_ANSWER").put("answer", answer.trim())
        )
    }

    fun impStartDiscussion() {
        socketClient.sendCommand(JSONObject().put("type", "IMP_START_DISCUSSION"))
    }

    fun impRerollStarter() {
        socketClient.sendCommand(JSONObject().put("type", "IMP_REROLL_STARTER"))
    }

    fun impToggleMainQuestion() {
        socketClient.sendCommand(JSONObject().put("type", "IMP_TOGGLE_MAIN_QUESTION"))
    }

    fun impStartVoting() {
        socketClient.sendCommand(JSONObject().put("type", "IMP_START_VOTING"))
    }

    fun impCastVote(noImposters: Boolean, suspectIds: List<String>) {
        val arr = JSONArray()
        suspectIds.forEach { arr.put(it) }
        socketClient.sendCommand(
            JSONObject()
                .put("type", "IMP_CAST_VOTE")
                .put("noImposters", noImposters)
                .put("suspectIds", arr)
        )
    }

    fun impLockResults() {
        socketClient.sendCommand(JSONObject().put("type", "IMP_LOCK_RESULTS"))
    }

    fun impNextRound() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "IMP_NEXT_ROUND"))
    }

    fun impSkipPrompt() {
        recordSkippedImposterPrompt()
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "IMP_SKIP_PROMPT"))
    }

    fun impSkipPlayer(playerId: String) {
        socketClient.sendCommand(
            JSONObject().put("type", "IMP_SKIP_PLAYER").put("playerId", playerId)
        )
    }

    private fun recordSkippedJustOneCard() {
        val jo = roomState.value?.justOne ?: return
        val wordId = jo.mysteryWordId?.takeIf { it.isNotBlank() }
        val wordText = jo.mysteryWord?.trim()?.lowercase().orEmpty()
        if (wordId == null && wordText.isEmpty()) return
        viewModelScope.launch {
            val packs = repository.getCurrentPacksSnapshot()
            for (pack in packs) {
                val match = pack.wordItems.firstOrNull { w ->
                    (wordId != null && w.id == wordId) ||
                        (wordText.isNotEmpty() && w.word.trim().lowercase() == wordText)
                }
                if (match != null) {
                    repository.recordPlayedPrompt("W:${match.id}", pack.id.toString())
                    return@launch
                }
            }
            if (wordId != null) {
                repository.recordPlayedPrompt("W:$wordId", "room_skipped")
            }
        }
    }

    private fun recordSkippedActYourAgeQuestions(guesserId: String?) {
        val aya = roomState.value?.actYourAge ?: return
        val targets = if (aya.phase == "PICK_QUESTIONS") {
            aya.myHand.map { it.id to it.question }
        } else {
            aya.askedQuestionsThisTurn
                .filter { guesserId.isNullOrBlank() || it.guesserId == guesserId }
                .map { it.cardId to it.question }
        }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val packs = repository.getCurrentPacksSnapshot()
            for ((cardId, qText) in targets) {
                val normalized = qText.trim().lowercase()
                var recorded = false
                for (pack in packs) {
                    val match = pack.wordItems.firstOrNull { w ->
                        (!cardId.isNullOrBlank() && w.id == cardId) ||
                            (normalized.isNotEmpty() && w.word.trim().lowercase() == normalized)
                    }
                    if (match != null) {
                        repository.recordPlayedPrompt("W:${match.id}", pack.id.toString())
                        recorded = true
                        break
                    }
                }
                if (!recorded && !cardId.isNullOrBlank()) {
                    repository.recordPlayedPrompt("W:$cardId", "room_skipped")
                }
            }
        }
    }

    private fun recordSkippedHerdQuestion() {
        val hm = roomState.value?.herdMentality ?: return
        val qId = hm.questionId.takeIf { it.isNotBlank() }
        val qText = hm.question.trim().lowercase()
        if (qId == null && qText.isEmpty()) return
        viewModelScope.launch {
            val packs = repository.getCurrentPacksSnapshot()
            for (pack in packs) {
                val match = pack.wordItems.firstOrNull { w ->
                    (qId != null && w.id == qId) ||
                        (qText.isNotEmpty() && w.word.trim().lowercase() == qText)
                }
                if (match != null) {
                    repository.recordPlayedPrompt("W:${match.id}", pack.id.toString())
                    return@launch
                }
            }
            if (qId != null) {
                repository.recordPlayedPrompt("W:$qId", "room_skipped")
            }
        }
    }

    private fun recordSkippedBlankSlateCue() {
        val bs = roomState.value?.blankSlate ?: return
        val cId = bs.cueId.takeIf { it.isNotBlank() }
        val cText = bs.cue.trim().lowercase()
        if (cId == null && cText.isEmpty()) return
        viewModelScope.launch {
            val packs = repository.getCurrentPacksSnapshot()
            for (pack in packs) {
                val match = pack.wordItems.firstOrNull { w ->
                    (cId != null && w.id == cId) ||
                        (cText.isNotEmpty() && w.word.trim().lowercase() == cText)
                }
                if (match != null) {
                    repository.recordPlayedPrompt("W:${match.id}", pack.id.toString())
                    return@launch
                }
            }
            if (cId != null) {
                repository.recordPlayedPrompt("W:$cId", "room_skipped")
            }
        }
    }

    private fun recordSkippedImposterPrompt() {
        val imp = roomState.value?.imposter ?: return
        val promptId = imp.promptId?.takeIf { it.isNotBlank() } ?: return
        val prefix = if (imp.mode == "QUESTIONS") "Q" else "W"
        val key = "$prefix:$promptId"
        viewModelScope.launch {
            val packs = repository.getCurrentPacksSnapshot()
            val ownerPack = if (imp.mode == "QUESTIONS") {
                packs.firstOrNull { p -> p.questionItems.any { it.id == promptId } }
            } else {
                packs.firstOrNull { p -> p.wordItems.any { it.id == promptId } }
            }
            repository.recordPlayedPrompt(key, ownerPack?.id?.toString() ?: "room_skipped")
        }
    }

    fun endRoomAndLeave() {
        socketClient.sendCommand(JSONObject().put("type", "END_ROOM"))
        socketClient.disconnect(clearState = true)
        _uiState.update {
            it.copy(
                pendingDeck = null,
                unlockedSecretKey = null,
                errorMessage = null,
                roomEndedNotice = null
            )
        }
    }

    fun leaveDisconnectedRoom() {
        socketClient.disconnect(clearState = true)
        _uiState.update {
            it.copy(
                pendingDeck = null,
                unlockedSecretKey = null,
                errorMessage = null,
                roomEndedNotice = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        socketClient.disconnect(clearState = false)
    }

    class Factory(
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RoomHostViewModel(repository) as T
        }
    }
}
