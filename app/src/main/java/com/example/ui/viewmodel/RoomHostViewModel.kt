package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.local.DEFAULT_ROOM_RELAY_URL
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.BLANK_SLATE_DEFAULT_WIN_TARGET
import com.example.data.model.BlankSlateCueCard
import com.example.data.model.HerdMentalityPromptCard
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.WordItem
import com.example.data.repository.GameRepository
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
        }
        _uiState.update { it.copy(unlockedSecretKey = null) }
    }

    fun playAgain() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "PLAY_AGAIN"))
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

    fun ayaNextTurn() {
        _uiState.update { it.copy(unlockedSecretKey = null) }
        socketClient.sendCommand(JSONObject().put("type", "AYA_NEXT_TURN"))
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
        socketClient.sendCommand(JSONObject().put("type", "HM_NEXT_ROUND"))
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
        socketClient.sendCommand(JSONObject().put("type", "BS_NEXT_ROUND"))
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
