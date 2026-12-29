package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.HERD_MENTALITY_DEFAULT_WIN_TARGET
import com.example.data.model.HERD_MENTALITY_MAX_ANSWER_LEN
import com.example.data.model.HERD_MENTALITY_MIN_PLAYERS
import com.example.data.model.HerdAnswerEntry
import com.example.data.model.HerdAnswerGroup
import com.example.data.model.HerdMentalityPhase
import com.example.data.model.HerdMentalityPlayer
import com.example.data.model.HerdMentalityPromptCard
import com.example.data.model.HerdRoundEvaluation
import com.example.data.model.HerdRoundHistoryRecord
import com.example.data.model.buildInitialHerdAnswerGroups
import com.example.data.model.evaluateHerdRound
import com.example.data.model.mergeHerdGroups
import com.example.data.model.orderByOldestDateBlocksShuffled
import com.example.data.model.splitHerdMemberFromGroup
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HerdMentalitySetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val selectedPackIds: Set<String> = emptySet(),
    val inputError: String? = null
) {
    val canStartPassAndPlay: Boolean
        get() = circlePlayers.size >= HERD_MENTALITY_MIN_PLAYERS
}

data class HerdMentalityRoundState(
    val phase: HerdMentalityPhase = HerdMentalityPhase.SETUP,
    val roundNumber: Int = 1,
    val winTargetCows: Int = HERD_MENTALITY_DEFAULT_WIN_TARGET,
    val players: List<HerdMentalityPlayer> = emptyList(),
    val pinkCowHolderId: String? = null,
    val currentCard: HerdMentalityPromptCard? = null,
    val deckQueue: List<HerdMentalityPromptCard> = emptyList(),
    val sourcePool: List<HerdMentalityPromptCard> = emptyList(),
    val activeInputIndex: Int = 0,
    val draftAnswerInput: String = "",
    val submissions: List<HerdAnswerEntry> = emptyList(),
    val skippedPlayerIds: Set<String> = emptySet(),
    val answerGroups: List<HerdAnswerGroup> = emptyList(),
    val selectedMergeGroupId: String? = null,
    val liveEvaluation: HerdRoundEvaluation? = null,
    val lastEvaluation: HerdRoundEvaluation? = null,
    val lastRoundRecord: HerdRoundHistoryRecord? = null,
    val winnerPlayerId: String? = null,
    val history: List<HerdRoundHistoryRecord> = emptyList(),
    val promptRevision: Int = 1
) {
    val activeInputPlayer: HerdMentalityPlayer?
        get() = players.getOrNull(activeInputIndex)

    val pinkCowHolder: HerdMentalityPlayer?
        get() = pinkCowHolderId?.let { id -> players.firstOrNull { it.id == id } }

    val winnerPlayer: HerdMentalityPlayer?
        get() = winnerPlayerId?.let { id -> players.firstOrNull { it.id == id } }

    val sortedStandings: List<HerdMentalityPlayer>
        get() = players.sortedWith(
            compareByDescending<HerdMentalityPlayer> { it.cows }
                .thenBy { if (it.id == pinkCowHolderId) 1 else 0 }
                .thenBy { it.circleIndex }
        )
}

class HerdMentalityViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _herdPacks = MutableStateFlow<List<ContentPack>>(emptyList())
    val herdPacks: StateFlow<List<ContentPack>> = _herdPacks.asStateFlow()

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(HerdMentalitySetupUiState())
    val setupState: StateFlow<HerdMentalitySetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(HerdMentalityRoundState())
    val roundState: StateFlow<HerdMentalityRoundState> = _roundState.asStateFlow()

    private val _playedPromptTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val packIdByPromptId = mutableMapOf<String, String>()

    init {
        viewModelScope.launch {
            repository.allPacks.collect { all ->
                val matching = all.filter { it.isForHerdMentality() && it.wordItems.isNotEmpty() }
                val lookup = mutableMapOf<String, String>()
                matching.forEach { pack ->
                    pack.wordItems.forEach { item -> lookup[item.id] = pack.id }
                }
                packIdByPromptId.clear()
                packIdByPromptId.putAll(lookup)
                _herdPacks.value = matching
                _setupState.update { state ->
                    val validIds = matching.map { it.id }.toSet()
                    val kept = state.selectedPackIds.intersect(validIds).ifEmpty { validIds }
                    state.copy(selectedPackIds = kept)
                }
            }
        }
        viewModelScope.launch {
            repository.recentPlayerNames.collect { names ->
                _recentPlayers.value = names
            }
        }
        viewModelScope.launch {
            repository.playedPromptTimestamps.collect { ts ->
                _playedPromptTimestamps.value = ts
            }
        }
    }

    // ==================== SETUP ACTIONS ====================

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
                state.copy(
                    circlePlayers = state.circlePlayers + trimmed,
                    playerNameInput = if (clearInput) "" else state.playerNameInput,
                    inputError = null
                )
            }
        }
    }

    fun loadRecentCircleIfEmpty(recentNames: List<String>) {
        val clean = recentNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        if (clean.isEmpty()) return
        _setupState.update { state ->
            if (state.circlePlayers.isEmpty()) {
                state.copy(circlePlayers = clean, inputError = null)
            } else {
                state
            }
        }
    }

    fun removePlayerAt(index: Int) {
        _setupState.update { state ->
            if (index !in state.circlePlayers.indices) return@update state
            val updated = state.circlePlayers.toMutableList().apply { removeAt(index) }
            state.copy(circlePlayers = updated, inputError = null)
        }
    }

    fun movePlayerUp(index: Int) {
        _setupState.update { state ->
            if (index <= 0 || index >= state.circlePlayers.size) return@update state
            val mutable = state.circlePlayers.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index - 1, item)
            state.copy(circlePlayers = mutable)
        }
    }

    fun movePlayerDown(index: Int) {
        _setupState.update { state ->
            if (index < 0 || index >= state.circlePlayers.lastIndex) return@update state
            val mutable = state.circlePlayers.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index + 1, item)
            state.copy(circlePlayers = mutable)
        }
    }

    fun clearPlayers() {
        _setupState.update { it.copy(circlePlayers = emptyList(), inputError = null) }
    }

    fun togglePackSelection(packId: String) {
        _setupState.update { state ->
            val updated = state.selectedPackIds.toMutableSet()
            if (!updated.add(packId)) updated.remove(packId)
            state.copy(selectedPackIds = updated)
        }
    }

    fun selectAllPacks() {
        val allIds = _herdPacks.value.map { it.id }.toSet()
        _setupState.update { it.copy(selectedPackIds = allIds) }
    }

    fun clearPackSelection() {
        _setupState.update { it.copy(selectedPackIds = emptySet()) }
    }

    fun getSelectedQuestionDeckSnapshot(state: HerdMentalitySetupUiState = _setupState.value): List<HerdMentalityPromptCard> {
        val rawPool = _herdPacks.value
            .filter { it.id in state.selectedPackIds }
            .flatMap { pack ->
                pack.wordItems.map { item ->
                    HerdMentalityPromptCard(
                        id = item.id,
                        category = item.category.ifBlank { pack.title },
                        question = item.word,
                        addedAtMs = item.addedAtMs
                    )
                }
            }
            .distinctBy { it.question.trim().lowercase() }

        val timestamps = _playedPromptTimestamps.value
        return orderByOldestDateBlocksShuffled(
            candidates = rawPool.map { card -> DatedCandidate(card, "W:${card.id}", card.addedAtMs) },
            playedKeys = timestamps.keys,
            playedTimestamps = timestamps
        )
    }

    fun markPromptsPlayed(promptIds: List<String>) {
        promptIds.forEach { promptId ->
            val owningPackId = packIdByPromptId[promptId]
            if (owningPackId != null) {
                viewModelScope.launch {
                    repository.recordPlayedPrompt("W:$promptId", owningPackId)
                }
            }
        }
    }

    // ==================== PASS & PLAY GAMEPLAY ====================

    fun startPassAndPlayGame(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < HERD_MENTALITY_MIN_PLAYERS) {
            _setupState.update {
                it.copy(inputError = "Add at least $HERD_MENTALITY_MIN_PLAYERS players to play Herd Mentality.")
            }
            return false
        }
        val orderedDeck = getSelectedQuestionDeckSnapshot(state)
        if (orderedDeck.isEmpty()) {
            _setupState.update { it.copy(inputError = "Select at least one Herd Mentality prompt pack.") }
            return false
        }

        viewModelScope.launch {
            repository.recordRecentPlayers(state.circlePlayers)
        }

        val players = state.circlePlayers.mapIndexed { idx, name ->
            HerdMentalityPlayer(
                id = "hm_p_$idx",
                name = name,
                circleIndex = idx
            )
        }

        val firstCard = orderedDeck.first()
        markPromptsPlayed(listOf(firstCard.id))

        _roundState.value = HerdMentalityRoundState(
            phase = HerdMentalityPhase.PASS_HANDOFF,
            roundNumber = 1,
            winTargetCows = HERD_MENTALITY_DEFAULT_WIN_TARGET,
            players = players,
            pinkCowHolderId = null,
            currentCard = firstCard,
            deckQueue = orderedDeck.drop(1),
            sourcePool = orderedDeck,
            activeInputIndex = 0,
            draftAnswerInput = "",
            submissions = emptyList(),
            answerGroups = emptyList(),
            selectedMergeGroupId = null,
            liveEvaluation = null,
            lastEvaluation = null,
            lastRoundRecord = null,
            winnerPlayerId = null,
            history = emptyList()
        )
        return true
    }

    fun openActivePlayerAnswerInput() {
        _roundState.update {
            it.copy(
                phase = HerdMentalityPhase.PASS_INPUT,
                draftAnswerInput = ""
            )
        }
    }

    fun updateDraftAnswerInput(raw: String) {
        val clipped = if (raw.length > HERD_MENTALITY_MAX_ANSWER_LEN) {
            raw.take(HERD_MENTALITY_MAX_ANSWER_LEN)
        } else {
            raw
        }
        _roundState.update { it.copy(draftAnswerInput = clipped) }
    }

    fun submitActivePlayerAnswer() {
        _roundState.update { state ->
            val player = state.activeInputPlayer ?: return@update state
            val cleanAnswer = state.draftAnswerInput.trim().replace(Regex("\\s+"), " ")
            if (cleanAnswer.isEmpty()) return@update state

            val updatedSubmissions = state.submissions
                .filterNot { it.playerId == player.id } +
                HerdAnswerEntry(
                    playerId = player.id,
                    playerName = player.name,
                    rawAnswer = cleanAnswer
                )
            val updatedSkipped = state.skippedPlayerIds - player.id

            val nextIdx = state.activeInputIndex + 1
            if (nextIdx < state.players.size) {
                state.copy(
                    phase = HerdMentalityPhase.PASS_HANDOFF,
                    activeInputIndex = nextIdx,
                    draftAnswerInput = "",
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped
                )
            } else {
                val groups = buildInitialHerdAnswerGroups(updatedSubmissions)
                val liveEval = evaluateHerdRound(
                    groups = groups,
                    currentPinkCowHolderId = state.pinkCowHolderId,
                    players = state.players,
                    winTargetCows = state.winTargetCows
                )
                state.copy(
                    phase = HerdMentalityPhase.REVIEW_ANSWERS,
                    draftAnswerInput = "",
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped,
                    answerGroups = groups,
                    selectedMergeGroupId = null,
                    liveEvaluation = liveEval
                )
            }
        }
    }

    fun skipActivePlayer() {
        _roundState.update { state ->
            val player = state.activeInputPlayer ?: return@update state
            val updatedSubmissions = state.submissions.filterNot { it.playerId == player.id }
            val updatedSkipped = state.skippedPlayerIds + player.id
            val nextIdx = state.activeInputIndex + 1
            if (nextIdx < state.players.size) {
                state.copy(
                    phase = HerdMentalityPhase.PASS_HANDOFF,
                    activeInputIndex = nextIdx,
                    draftAnswerInput = "",
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped
                )
            } else {
                val groups = buildInitialHerdAnswerGroups(updatedSubmissions)
                val liveEval = evaluateHerdRound(
                    groups = groups,
                    currentPinkCowHolderId = state.pinkCowHolderId,
                    players = state.players,
                    winTargetCows = state.winTargetCows
                )
                state.copy(
                    phase = HerdMentalityPhase.REVIEW_ANSWERS,
                    draftAnswerInput = "",
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped,
                    answerGroups = groups,
                    selectedMergeGroupId = null,
                    liveEvaluation = liveEval
                )
            }
        }
    }

    fun tapGroupForMerge(groupId: String) {
        _roundState.update { state ->
            if (state.phase != HerdMentalityPhase.REVIEW_ANSWERS) return@update state
            val selected = state.selectedMergeGroupId
            when {
                selected == null -> state.copy(selectedMergeGroupId = groupId)
                selected == groupId -> state.copy(selectedMergeGroupId = null)
                else -> {
                    val merged = mergeHerdGroups(
                        groups = state.answerGroups,
                        sourceGroupId = selected,
                        targetGroupId = groupId
                    )
                    val eval = evaluateHerdRound(
                        groups = merged,
                        currentPinkCowHolderId = state.pinkCowHolderId,
                        players = state.players,
                        winTargetCows = state.winTargetCows
                    )
                    state.copy(
                        answerGroups = merged,
                        selectedMergeGroupId = null,
                        liveEvaluation = eval
                    )
                }
            }
        }
    }

    fun clearMergeSelection() {
        _roundState.update { it.copy(selectedMergeGroupId = null) }
    }

    fun splitMemberFromGroup(groupId: String, playerId: String) {
        _roundState.update { state ->
            if (state.phase != HerdMentalityPhase.REVIEW_ANSWERS) return@update state
            val updated = splitHerdMemberFromGroup(state.answerGroups, groupId, playerId)
            val eval = evaluateHerdRound(
                groups = updated,
                currentPinkCowHolderId = state.pinkCowHolderId,
                players = state.players,
                winTargetCows = state.winTargetCows
            )
            state.copy(
                answerGroups = updated,
                selectedMergeGroupId = null,
                liveEvaluation = eval
            )
        }
    }

    fun lockInRoundResults() {
        _roundState.update { state ->
            if (state.phase != HerdMentalityPhase.REVIEW_ANSWERS) return@update state
            val evaluation = evaluateHerdRound(
                groups = state.answerGroups,
                currentPinkCowHolderId = state.pinkCowHolderId,
                players = state.players,
                winTargetCows = state.winTargetCows
            )
            val cowWinnerSet = evaluation.cowWinnerIds.toSet()
            val prevPinkHolderId = state.pinkCowHolderId
            val updatedPlayers = state.players.map { p ->
                val wonCow = p.id in cowWinnerSet
                val tookPinkCow = evaluation.pinkCowRecipientId == p.id && prevPinkHolderId != p.id
                p.copy(
                    cows = p.cows + if (wonCow) 1 else 0,
                    roundsWon = p.roundsWon + if (wonCow) 1 else 0,
                    pinkCowPickups = p.pinkCowPickups + if (tookPinkCow) 1 else 0
                )
            }
            val playerMap = updatedPlayers.associateBy { it.id }
            val record = HerdRoundHistoryRecord(
                roundNumber = state.roundNumber,
                question = state.currentCard?.question.orEmpty(),
                winningLabel = evaluation.winningLabel,
                cowWinnerNames = evaluation.cowWinnerIds.mapNotNull { playerMap[it]?.name },
                isMajorityTie = evaluation.isMajorityTie,
                pinkCowRecipientName = evaluation.pinkCowRecipientId?.let { playerMap[it]?.name },
                pinkCowHolderNameAfter = evaluation.nextPinkCowHolderId?.let { playerMap[it]?.name },
                groupsSummary = state.answerGroups.map { "${it.displayLabel} (${it.size})" }
            )

            state.copy(
                phase = if (evaluation.winnerPlayerId != null) {
                    HerdMentalityPhase.GAME_OVER
                } else {
                    HerdMentalityPhase.ROUND_RESULTS
                },
                players = updatedPlayers,
                pinkCowHolderId = evaluation.nextPinkCowHolderId,
                winTargetCows = evaluation.nextWinTargetCows,
                lastEvaluation = evaluation,
                lastRoundRecord = record,
                winnerPlayerId = evaluation.winnerPlayerId,
                history = state.history + record
            )
        }
    }

    fun skipQuestion() {
        _roundState.update { state ->
            if (state.phase != HerdMentalityPhase.PASS_HANDOFF &&
                state.phase != HerdMentalityPhase.PASS_INPUT &&
                state.phase != HerdMentalityPhase.REVIEW_ANSWERS
            ) {
                return@update state
            }
            val nextQueue = state.deckQueue.ifEmpty {
                getSelectedQuestionDeckSnapshot()
                    .filterNot { it.id == state.currentCard?.id }
                    .ifEmpty { state.sourcePool.shuffled() }
            }
            val nextCard = nextQueue.firstOrNull() ?: state.currentCard
            if (nextCard != null) {
                markPromptsPlayed(listOf(nextCard.id))
            }
            state.copy(
                phase = HerdMentalityPhase.PASS_HANDOFF,
                currentCard = nextCard,
                deckQueue = nextQueue.drop(1),
                activeInputIndex = 0,
                draftAnswerInput = "",
                submissions = emptyList(),
                skippedPlayerIds = emptySet(),
                answerGroups = emptyList(),
                selectedMergeGroupId = null,
                liveEvaluation = null,
                lastEvaluation = null,
                lastRoundRecord = null,
                promptRevision = state.promptRevision + 1
            )
        }
    }

    fun nextRound() {
        _roundState.update { state ->
            val nextQueue = state.deckQueue.ifEmpty {
                getSelectedQuestionDeckSnapshot()
                    .ifEmpty { state.sourcePool.shuffled() }
            }
            val nextCard = nextQueue.firstOrNull() ?: state.currentCard
            if (nextCard != null) {
                markPromptsPlayed(listOf(nextCard.id))
            }
            state.copy(
                phase = HerdMentalityPhase.PASS_HANDOFF,
                roundNumber = state.roundNumber + 1,
                currentCard = nextCard,
                deckQueue = nextQueue.drop(1),
                activeInputIndex = 0,
                draftAnswerInput = "",
                submissions = emptyList(),
                skippedPlayerIds = emptySet(),
                answerGroups = emptyList(),
                selectedMergeGroupId = null,
                liveEvaluation = null,
                lastEvaluation = null,
                lastRoundRecord = null,
                promptRevision = state.promptRevision + 1
            )
        }
    }

    fun playAgainSameCircle() {
        startPassAndPlayGame()
    }

    fun resetToSetup() {
        _roundState.value = HerdMentalityRoundState()
    }

    class Factory(
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HerdMentalityViewModel(repository) as T
        }
    }
}
