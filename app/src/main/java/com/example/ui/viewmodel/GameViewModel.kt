package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.GameMode
import com.example.data.model.GamePhase
import com.example.data.model.PlayerRole
import com.example.data.model.SelectedPrompt
import com.example.data.model.pickOldestDateBlockCandidate
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

import com.example.data.room.ImposterRoomPromptItem

data class SetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val imposterCount: Int = 1,
    val isRandomImposterCount: Boolean = false,
    val selectedMode: GameMode = GameMode.WORDS,
    val selectedWordPackIds: Set<String> = emptySet(),
    val selectedQuestionPackIds: Set<String> = emptySet(),
    val discussionSecondsOption: Int = 90, // 0 = Off, 60, 90, 120
    val inputError: String? = null
)

data class ActiveRoundState(
    val phase: GamePhase = GamePhase.SETUP,
    val mode: GameMode = GameMode.WORDS,
    val imposterCount: Int = 1,
    val players: List<PlayerRole> = emptyList(), // Preserves exact entered circle order
    val selectedPrompt: SelectedPrompt? = null,
    val starterIndex: Int = 0,
    val selectedSuspectIds: Set<String> = emptySet(),
    val votedNoImposters: Boolean = false,
    val timerTotalSeconds: Int = 90,
    val timerRemainingSeconds: Int = 90,
    val isTimerRunning: Boolean = false,
    val isMainQuestionRevealedInDiscussion: Boolean = false,
    val promptRevision: Int = 1
) {
    val allPlayersViewed: Boolean
        get() = players.isNotEmpty() && players.all { it.hasViewedRole || it.skippedThisRound }

    /**
     * Speaking order always preserves the exact circle sequence entered in Setup,
     * starting at [starterIndex] and wrapping around.
     */
    val speakingOrder: List<PlayerRole>
        get() {
            if (players.isEmpty()) return emptyList()
            val safeStart = starterIndex.coerceIn(0, players.lastIndex)
            return List(players.size) { offset ->
                players[(safeStart + offset) % players.size]
            }
        }

    /**
     * Returns the 1-based speaking turn around the circle starting from [starterIndex],
     * allowing lists to stay in the exact entered circle order.
     */
    fun turnPositionFor(player: PlayerRole): Int {
        if (players.isEmpty()) return 1
        val safeStart = starterIndex.coerceIn(0, players.lastIndex)
        val safeIndex = player.circleIndex.coerceIn(0, players.lastIndex)
        return ((safeIndex - safeStart + players.size) % players.size) + 1
    }
}

class GameViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _allPacks = MutableStateFlow<List<ContentPack>>(emptyList())
    val allPacks: StateFlow<List<ContentPack>> = _allPacks.asStateFlow()

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(SetupUiState())
    val setupState: StateFlow<SetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(ActiveRoundState())
    val roundState: StateFlow<ActiveRoundState> = _roundState.asStateFlow()

    private val _playedPromptKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _playedPromptTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val recentlyUsedPromptKeys = ArrayDeque<String>()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.allPacks.collect { all ->
                val packs = all.filter { it.isForImposter() }
                _allPacks.value = packs
                _setupState.update { state ->
                    val wordPackIds = packs.filter { it.mode == GameMode.WORDS && it.wordItems.isNotEmpty() }
                        .map { it.id }.toSet()
                    val questionPackIds = packs.filter { it.mode == GameMode.QUESTIONS && it.questionItems.isNotEmpty() }
                        .map { it.id }.toSet()

                    val validWordSelection = state.selectedWordPackIds.intersect(wordPackIds)
                        .ifEmpty { wordPackIds }
                    val validQuestionSelection = state.selectedQuestionPackIds.intersect(questionPackIds)
                        .ifEmpty { questionPackIds }

                    state.copy(
                        selectedWordPackIds = validWordSelection,
                        selectedQuestionPackIds = validQuestionSelection
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.recentPlayerNames.collect { names ->
                _recentPlayers.value = names
            }
        }
        viewModelScope.launch {
            repository.playedPromptTimestamps.collect { timestamps ->
                _playedPromptTimestamps.value = timestamps
                _playedPromptKeys.value = timestamps.keys
            }
        }
    }

    fun updatePlayerNameInput(input: String) {
        _setupState.update { it.copy(playerNameInput = input, inputError = null) }
    }

    fun addPlayerFromInput() {
        val raw = _setupState.value.playerNameInput.trim()
        if (raw.isEmpty()) {
            _setupState.update { it.copy(inputError = "Enter a player name first.") }
            return
        }
        addPlayerName(raw, clearInput = true)
    }

    fun addPlayerName(name: String, clearInput: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _setupState.update { state ->
            val exists = state.circlePlayers.any { it.equals(trimmed, ignoreCase = true) }
            if (exists) {
                state.copy(inputError = "$trimmed is already in the circle.")
            } else {
                val updated = state.circlePlayers + trimmed
                val clampedImposters = state.imposterCount.coerceIn(0, updated.size)
                state.copy(
                    circlePlayers = updated,
                    playerNameInput = if (clearInput) "" else state.playerNameInput,
                    imposterCount = clampedImposters,
                    inputError = null
                )
            }
        }
    }

    fun removePlayerAt(index: Int) {
        _setupState.update { state ->
            if (index !in state.circlePlayers.indices) return@update state
            val updated = state.circlePlayers.toMutableList().apply { removeAt(index) }
            val maxImposters = updated.size
            state.copy(
                circlePlayers = updated,
                imposterCount = state.imposterCount.coerceIn(0, maxImposters),
                inputError = null
            )
        }
    }

    fun movePlayerUp(index: Int) {
        _setupState.update { state ->
            if (index <= 0 || index >= state.circlePlayers.size) return@update state
            val updated = state.circlePlayers.toMutableList()
            val item = updated.removeAt(index)
            updated.add(index - 1, item)
            state.copy(circlePlayers = updated)
        }
    }

    fun movePlayerDown(index: Int) {
        _setupState.update { state ->
            if (index < 0 || index >= state.circlePlayers.lastIndex) return@update state
            val updated = state.circlePlayers.toMutableList()
            val item = updated.removeAt(index)
            updated.add(index + 1, item)
            state.copy(circlePlayers = updated)
        }
    }

    fun clearPlayers() {
        _setupState.update { it.copy(circlePlayers = emptyList(), imposterCount = 1, inputError = null) }
    }

    fun removeRecentPlayer(name: String) {
        viewModelScope.launch {
            repository.removeRecentPlayer(name)
        }
    }

    fun clearRecentPlayers() {
        viewModelScope.launch {
            repository.clearRecentPlayers()
        }
    }

    fun incrementImposters() {
        _setupState.update { state ->
            val maxAllowed = state.circlePlayers.size.coerceAtLeast(1)
            val next = (state.imposterCount + 1).coerceAtMost(maxAllowed)
            state.copy(imposterCount = next, isRandomImposterCount = false)
        }
    }

    fun decrementImposters() {
        _setupState.update { state ->
            val next = (state.imposterCount - 1).coerceAtLeast(0)
            state.copy(imposterCount = next, isRandomImposterCount = false)
        }
    }

    fun toggleRandomImposterCount() {
        _setupState.update { state ->
            state.copy(isRandomImposterCount = !state.isRandomImposterCount)
        }
    }

    fun selectMode(mode: GameMode) {
        _setupState.update { it.copy(selectedMode = mode) }
    }

    fun togglePackSelection(packId: String) {
        _setupState.update { state ->
            when (state.selectedMode) {
                GameMode.WORDS -> {
                    val updated = state.selectedWordPackIds.toMutableSet()
                    if (!updated.add(packId)) updated.remove(packId)
                    state.copy(selectedWordPackIds = updated)
                }
                GameMode.QUESTIONS -> {
                    val updated = state.selectedQuestionPackIds.toMutableSet()
                    if (!updated.add(packId)) updated.remove(packId)
                    state.copy(selectedQuestionPackIds = updated)
                }
                GameMode.AGE_QUESTIONS,
                GameMode.HERD_QUESTIONS,
                GameMode.BLANK_SLATE_CUES -> state
            }
        }
    }

    fun selectAllPacksForCurrentMode() {
        val packs = _allPacks.value
        _setupState.update { state ->
            when (state.selectedMode) {
                GameMode.WORDS -> state.copy(
                    selectedWordPackIds = packs
                        .filter { it.mode == GameMode.WORDS && it.wordItems.isNotEmpty() }
                        .map { it.id }.toSet()
                )
                GameMode.QUESTIONS -> state.copy(
                    selectedQuestionPackIds = packs
                        .filter { it.mode == GameMode.QUESTIONS && it.questionItems.isNotEmpty() }
                        .map { it.id }.toSet()
                )
                GameMode.AGE_QUESTIONS,
                GameMode.HERD_QUESTIONS,
                GameMode.BLANK_SLATE_CUES -> state
            }
        }
    }

    fun clearPackSelectionForCurrentMode() {
        _setupState.update { state ->
            when (state.selectedMode) {
                GameMode.WORDS -> state.copy(selectedWordPackIds = emptySet())
                GameMode.QUESTIONS -> state.copy(selectedQuestionPackIds = emptySet())
                GameMode.AGE_QUESTIONS,
                GameMode.HERD_QUESTIONS,
                GameMode.BLANK_SLATE_CUES -> state
            }
        }
    }

    fun setDiscussionTimerOption(seconds: Int) {
        _setupState.update { it.copy(discussionSecondsOption = seconds) }
    }

    fun canStartRound(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < 3) return false
        return getAvailablePromptCount(state) > 0
    }

    private fun getAvailablePromptCount(state: SetupUiState): Int {
        val selectedIds = if (state.selectedMode == GameMode.WORDS) {
            state.selectedWordPackIds
        } else {
            state.selectedQuestionPackIds
        }
        return _allPacks.value
            .filter { it.mode == state.selectedMode && it.id in selectedIds }
            .sumOf { it.itemCount }
    }

    private data class PickedPrompt(
        val prompt: SelectedPrompt,
        val promptKey: String,
        val packId: String
    )

    fun startRound(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < 3) return false

        val picked = pickRandomPrompt(state) ?: return false

        viewModelScope.launch {
            repository.recordRecentPlayers(state.circlePlayers)
            repository.recordPlayedPrompt(picked.promptKey, picked.packId)
        }

        val clampedImposters = if (state.isRandomImposterCount) {
            val maxCap = state.circlePlayers.size.coerceAtMost(maxOf(1, (state.circlePlayers.size + 1) / 2))
            val roll = Random.nextDouble()
            when {
                roll < 0.08 -> 0
                maxCap >= 2 && roll > 0.72 -> 2
                else -> 1
            }.coerceIn(0, state.circlePlayers.size)
        } else {
            state.imposterCount.coerceIn(0, state.circlePlayers.size)
        }
        val imposterIndices = state.circlePlayers.indices
            .shuffled()
            .take(clampedImposters)
            .toSet()

        // Preserve exact entered circle order!
        val playerRoles = state.circlePlayers.mapIndexed { index, name ->
            PlayerRole(
                id = "player_$index",
                name = name,
                circleIndex = index,
                isImposter = index in imposterIndices,
                hasViewedRole = false
            )
        }

        val randomStarter = Random.nextInt(playerRoles.size)
        stopTimer()

        _roundState.value = ActiveRoundState(
            phase = GamePhase.PASS_AND_REVEAL,
            mode = state.selectedMode,
            imposterCount = clampedImposters,
            players = playerRoles,
            selectedPrompt = picked.prompt,
            starterIndex = randomStarter,
            selectedSuspectIds = emptySet(),
            votedNoImposters = false,
            timerTotalSeconds = state.discussionSecondsOption,
            timerRemainingSeconds = state.discussionSecondsOption,
            isTimerRunning = false,
            isMainQuestionRevealedInDiscussion = false
        )
        return true
    }

    private fun pickRandomPrompt(state: SetupUiState): PickedPrompt? {
        val selectedIds = if (state.selectedMode == GameMode.WORDS) {
            state.selectedWordPackIds
        } else {
            state.selectedQuestionPackIds
        }
        val activePacks = _allPacks.value.filter { it.mode == state.selectedMode && it.id in selectedIds }
        val playedKeys = _playedPromptKeys.value
        val playedTimestamps = _playedPromptTimestamps.value

        return when (state.selectedMode) {
            GameMode.WORDS -> {
                val candidates = activePacks.flatMap { pack ->
                    pack.wordItems.map { item ->
                        DatedCandidate(
                            value = pack to item,
                            promptKey = "W:${item.id}",
                            addedAtMs = item.addedAtMs
                        )
                    }
                }
                val chosen = pickOldestDateBlockCandidate(
                    candidates = candidates,
                    playedKeys = playedKeys,
                    playedTimestamps = playedTimestamps,
                    recentlyUsedKeys = recentlyUsedPromptKeys
                ) ?: return null
                val (chosenPack, chosenItem) = chosen.value
                recordUsedKey(chosen.promptKey)
                PickedPrompt(
                    prompt = SelectedPrompt.Word(
                        packTitle = chosenPack.title,
                        category = chosenItem.category,
                        word = chosenItem.word
                    ),
                    promptKey = chosen.promptKey,
                    packId = chosenPack.id
                )
            }
            GameMode.QUESTIONS -> {
                val candidates = activePacks.flatMap { pack ->
                    pack.questionItems.map { item ->
                        DatedCandidate(
                            value = pack to item,
                            promptKey = "Q:${item.id}",
                            addedAtMs = item.addedAtMs
                        )
                    }
                }
                val chosen = pickOldestDateBlockCandidate(
                    candidates = candidates,
                    playedKeys = playedKeys,
                    playedTimestamps = playedTimestamps,
                    recentlyUsedKeys = recentlyUsedPromptKeys
                ) ?: return null
                val (chosenPack, chosenItem) = chosen.value
                recordUsedKey(chosen.promptKey)
                PickedPrompt(
                    prompt = SelectedPrompt.Question(
                        packTitle = chosenPack.title,
                        category = chosenItem.category,
                        mainQuestion = chosenItem.mainQuestion,
                        imposterQuestion = chosenItem.imposterQuestion
                    ),
                    promptKey = chosen.promptKey,
                    packId = chosenPack.id
                )
            }
            GameMode.AGE_QUESTIONS,
            GameMode.HERD_QUESTIONS,
            GameMode.BLANK_SLATE_CUES -> null
        }
    }

    fun getSelectedImposterRoomPrompts(mode: GameMode = _setupState.value.selectedMode): List<ImposterRoomPromptItem> {
        val state = _setupState.value
        val selectedIds = if (mode == GameMode.WORDS) state.selectedWordPackIds else state.selectedQuestionPackIds
        val modePacks = _allPacks.value.filter { it.mode == mode }
        val activePacks = modePacks.filter { it.id in selectedIds }.ifEmpty { modePacks }
        return when (mode) {
            GameMode.WORDS -> activePacks.flatMap { pack ->
                pack.wordItems.map { w ->
                    ImposterRoomPromptItem(
                        id = w.id,
                        category = w.category,
                        word = w.word
                    )
                }
            }.distinctBy { it.word.trim().lowercase() }
            GameMode.QUESTIONS -> activePacks.flatMap { pack ->
                pack.questionItems.map { q ->
                    ImposterRoomPromptItem(
                        id = q.id,
                        category = q.category,
                        mainQuestion = q.mainQuestion,
                        imposterQuestion = q.imposterQuestion
                    )
                }
            }.distinctBy { it.mainQuestion.trim().lowercase() }
            else -> emptyList()
        }
    }

    private fun recordUsedKey(key: String) {
        recentlyUsedPromptKeys.addLast(key)
        while (recentlyUsedPromptKeys.size > 30) {
            recentlyUsedPromptKeys.removeFirst()
        }
    }

    fun getPlayerById(playerId: String): PlayerRole? {
        return _roundState.value.players.firstOrNull { it.id == playerId }
    }

    fun markPlayerViewed(playerId: String, submittedAnswer: String? = null) {
        _roundState.update { round ->
            round.copy(
                players = round.players.map { player ->
                    if (player.id == playerId) {
                        player.copy(
                            hasViewedRole = true,
                            submittedAnswer = submittedAnswer?.trim() ?: player.submittedAnswer
                        )
                    } else {
                        player
                    }
                }
            )
        }
    }

    fun proceedToDiscussionOrder() {
        val totalSeconds = _setupState.value.discussionSecondsOption
        _roundState.update {
            it.copy(
                phase = GamePhase.DISCUSSION_ORDER,
                timerTotalSeconds = totalSeconds,
                timerRemainingSeconds = totalSeconds,
                isTimerRunning = false
            )
        }
    }

    fun rerollRandomStarter() {
        _roundState.update { round ->
            if (round.players.size <= 1) return@update round
            val candidates = round.players.indices.filter { it != round.starterIndex }
            val nextStarter = candidates.randomOrNull() ?: 0
            round.copy(starterIndex = nextStarter)
        }
    }

    fun skipPlayerRoleReveal(playerId: String) {
        _roundState.update { round ->
            val updated = round.players.map { player ->
                if (player.id == playerId) {
                    player.copy(skippedThisRound = true, submittedAnswer = "")
                } else {
                    player
                }
            }
            val nextStarter = advanceStarterPastSkipped(updated, round.starterIndex)
            round.copy(
                players = updated,
                starterIndex = nextStarter,
                selectedSuspectIds = round.selectedSuspectIds - playerId
            )
        }
    }

    fun skipPromptInRound(): Boolean {
        val current = _roundState.value
        val stateForMode = _setupState.value.copy(selectedMode = current.mode)
        val picked = pickRandomPrompt(stateForMode) ?: return false

        viewModelScope.launch {
            repository.recordPlayedPrompt(picked.promptKey, picked.packId)
        }

        stopTimer()
        _roundState.update { round ->
            val resetPlayers = round.players.map { player ->
                player.copy(
                    hasViewedRole = false,
                    skippedThisRound = false,
                    submittedAnswer = ""
                )
            }
            val firstNonSkipped = advanceStarterPastSkipped(resetPlayers, round.starterIndex)
            round.copy(
                phase = GamePhase.PASS_AND_REVEAL,
                players = resetPlayers,
                selectedPrompt = picked.prompt,
                starterIndex = firstNonSkipped,
                selectedSuspectIds = emptySet(),
                votedNoImposters = false,
                timerRemainingSeconds = round.timerTotalSeconds,
                isTimerRunning = false,
                isMainQuestionRevealedInDiscussion = false,
                promptRevision = round.promptRevision + 1
            )
        }
        return true
    }

    fun togglePlayerSkippedThisRound(playerId: String) {
        _roundState.update { round ->
            val updated = round.players.map { player ->
                if (player.id == playerId) {
                    player.copy(skippedThisRound = !player.skippedThisRound)
                } else {
                    player
                }
            }
            val nextStarter = advanceStarterPastSkipped(updated, round.starterIndex)
            val nowSkipped = updated.firstOrNull { it.id == playerId }?.skippedThisRound == true
            round.copy(
                players = updated,
                starterIndex = nextStarter,
                selectedSuspectIds = if (nowSkipped) round.selectedSuspectIds - playerId else round.selectedSuspectIds
            )
        }
    }

    private fun advanceStarterPastSkipped(players: List<PlayerRole>, currentStarter: Int): Int {
        if (players.isEmpty()) return 0
        val safeStart = currentStarter.coerceIn(0, players.lastIndex)
        if (!players[safeStart].skippedThisRound) return safeStart
        for (offset in 1 until players.size) {
            val candidate = (safeStart + offset) % players.size
            if (!players[candidate].skippedThisRound) return candidate
        }
        return safeStart
    }

    fun toggleMainQuestionInDiscussion() {
        _roundState.update { it.copy(isMainQuestionRevealedInDiscussion = !it.isMainQuestionRevealedInDiscussion) }
    }

    fun toggleTimerRunning() {
        val current = _roundState.value
        if (current.timerTotalSeconds <= 0) return
        if (current.isTimerRunning) {
            stopTimer()
        } else {
            if (current.timerRemainingSeconds <= 0) {
                _roundState.update { it.copy(timerRemainingSeconds = it.timerTotalSeconds) }
            }
            startTimer()
        }
    }

    fun resetTimer() {
        stopTimer()
        _roundState.update { it.copy(timerRemainingSeconds = it.timerTotalSeconds, isTimerRunning = false) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        _roundState.update { it.copy(isTimerRunning = true) }
        timerJob = viewModelScope.launch {
            while (_roundState.value.timerRemainingSeconds > 0 && _roundState.value.isTimerRunning) {
                delay(1000L)
                _roundState.update { round ->
                    val next = (round.timerRemainingSeconds - 1).coerceAtLeast(0)
                    round.copy(
                        timerRemainingSeconds = next,
                        isTimerRunning = next > 0 && round.isTimerRunning
                    )
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _roundState.update { it.copy(isTimerRunning = false) }
    }

    fun proceedToVoting() {
        stopTimer()
        _roundState.update {
            it.copy(
                phase = GamePhase.VOTING,
                selectedSuspectIds = emptySet(),
                votedNoImposters = false
            )
        }
    }

    fun toggleSuspectSelection(playerId: String) {
        _roundState.update { round ->
            val updated = round.selectedSuspectIds.toMutableSet()
            if (!updated.add(playerId)) {
                updated.remove(playerId)
            }
            round.copy(
                selectedSuspectIds = updated,
                votedNoImposters = false
            )
        }
    }

    fun toggleNoImpostersVote() {
        _roundState.update { round ->
            val next = !round.votedNoImposters
            round.copy(
                votedNoImposters = next,
                selectedSuspectIds = if (next) emptySet() else round.selectedSuspectIds
            )
        }
    }

    fun lockInVote() {
        _roundState.update { it.copy(phase = GamePhase.RESULTS) }
    }

    fun nextRoundSameCircle(): Boolean {
        return startRound()
    }

    fun resetToSetup() {
        stopTimer()
        _roundState.value = ActiveRoundState(phase = GamePhase.SETUP)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    class Factory(private val repository: GameRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository) as T
        }
    }
}
