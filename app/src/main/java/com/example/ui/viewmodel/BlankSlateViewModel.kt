package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BLANK_SLATE_DEFAULT_WIN_TARGET
import com.example.data.model.BLANK_SLATE_MAX_ANSWER_LEN
import com.example.data.model.BLANK_SLATE_MIN_PLAYERS
import com.example.data.model.BlankSlateAnswerEntry
import com.example.data.model.BlankSlateAnswerGroup
import com.example.data.model.BlankSlateCueCard
import com.example.data.model.BlankSlatePhase
import com.example.data.model.BlankSlatePlayer
import com.example.data.model.BlankSlateRoundEvaluation
import com.example.data.model.BlankSlateRoundHistoryRecord
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.buildInitialBlankSlateGroups
import com.example.data.model.evaluateBlankSlateRound
import com.example.data.model.getBlankSlateAnswerValidationError
import com.example.data.model.mergeBlankSlateGroups
import com.example.data.model.orderByOldestDateBlocksShuffled
import com.example.data.model.splitBlankSlateMemberFromGroup
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BlankSlateSetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val selectedPackIds: Set<String> = emptySet(),
    val winTargetPoints: Int = BLANK_SLATE_DEFAULT_WIN_TARGET,
    val inputError: String? = null
) {
    val canStartPassAndPlay: Boolean
        get() = circlePlayers.size >= BLANK_SLATE_MIN_PLAYERS
}

data class BlankSlateRoundState(
    val phase: BlankSlatePhase = BlankSlatePhase.SETUP,
    val roundNumber: Int = 1,
    val winTargetPoints: Int = BLANK_SLATE_DEFAULT_WIN_TARGET,
    val players: List<BlankSlatePlayer> = emptyList(),
    val currentCard: BlankSlateCueCard? = null,
    val deckQueue: List<BlankSlateCueCard> = emptyList(),
    val sourcePool: List<BlankSlateCueCard> = emptyList(),
    val activeInputIndex: Int = 0,
    val draftAnswerInput: String = "",
    val draftAnswerError: String? = null,
    val submissions: List<BlankSlateAnswerEntry> = emptyList(),
    val skippedPlayerIds: Set<String> = emptySet(),
    val answerGroups: List<BlankSlateAnswerGroup> = emptyList(),
    val selectedMergeGroupId: String? = null,
    val liveEvaluation: BlankSlateRoundEvaluation? = null,
    val lastEvaluation: BlankSlateRoundEvaluation? = null,
    val lastRoundRecord: BlankSlateRoundHistoryRecord? = null,
    val winnerPlayerId: String? = null,
    val history: List<BlankSlateRoundHistoryRecord> = emptyList(),
    val promptRevision: Int = 1
) {
    val activeInputPlayer: BlankSlatePlayer?
        get() = players.getOrNull(activeInputIndex)

    val winnerPlayer: BlankSlatePlayer?
        get() = winnerPlayerId?.let { id -> players.firstOrNull { it.id == id } }

    val sortedStandings: List<BlankSlatePlayer>
        get() = players.sortedWith(
            compareByDescending<BlankSlatePlayer> { it.score }
                .thenByDescending { it.exactPairsCount }
                .thenBy { it.circleIndex }
        )
}

class BlankSlateViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _blankSlatePacks = MutableStateFlow<List<ContentPack>>(emptyList())
    val blankSlatePacks: StateFlow<List<ContentPack>> = _blankSlatePacks.asStateFlow()

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(BlankSlateSetupUiState())
    val setupState: StateFlow<BlankSlateSetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(BlankSlateRoundState())
    val roundState: StateFlow<BlankSlateRoundState> = _roundState.asStateFlow()

    private val _playedPromptTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val packIdByCueId = mutableMapOf<String, String>()

    init {
        viewModelScope.launch {
            repository.allPacks.collect { all ->
                val matching = all.filter { it.isForBlankSlate() && it.wordItems.isNotEmpty() }
                val lookup = mutableMapOf<String, String>()
                matching.forEach { pack ->
                    pack.wordItems.forEach { item -> lookup[item.id] = pack.id }
                }
                packIdByCueId.clear()
                packIdByCueId.putAll(lookup)
                _blankSlatePacks.value = matching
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

    fun setWinTargetPoints(points: Int) {
        _setupState.update { it.copy(winTargetPoints = points.coerceIn(5, 100)) }
    }

    fun togglePackSelection(packId: String) {
        _setupState.update { state ->
            val updated = state.selectedPackIds.toMutableSet()
            if (!updated.add(packId)) updated.remove(packId)
            state.copy(selectedPackIds = updated)
        }
    }

    fun selectAllPacks() {
        val allIds = _blankSlatePacks.value.map { it.id }.toSet()
        _setupState.update { it.copy(selectedPackIds = allIds) }
    }

    fun clearPackSelection() {
        _setupState.update { it.copy(selectedPackIds = emptySet()) }
    }

    fun getSelectedCueDeckSnapshot(state: BlankSlateSetupUiState = _setupState.value): List<BlankSlateCueCard> {
        val rawPool = _blankSlatePacks.value
            .filter { it.id in state.selectedPackIds }
            .flatMap { pack ->
                pack.wordItems.map { item ->
                    BlankSlateCueCard(
                        id = item.id,
                        category = item.category.ifBlank { pack.title },
                        cue = item.word,
                        addedAtMs = item.addedAtMs
                    )
                }
            }
            .distinctBy { it.cue.trim().lowercase() }

        val timestamps = _playedPromptTimestamps.value
        return orderByOldestDateBlocksShuffled(
            candidates = rawPool.map { card -> DatedCandidate(card, "W:${card.id}", card.addedAtMs) },
            playedKeys = timestamps.keys,
            playedTimestamps = timestamps
        )
    }

    fun markCuesPlayed(cueIds: List<String>) {
        cueIds.forEach { cueId ->
            val owningPackId = packIdByCueId[cueId]
            if (owningPackId != null) {
                viewModelScope.launch {
                    repository.recordPlayedPrompt("W:$cueId", owningPackId)
                }
            }
        }
    }

    // ==================== PASS & PLAY GAMEPLAY ====================

    fun startPassAndPlayGame(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < BLANK_SLATE_MIN_PLAYERS) {
            _setupState.update {
                it.copy(inputError = "Add at least $BLANK_SLATE_MIN_PLAYERS players to play Blank Slate.")
            }
            return false
        }
        val orderedDeck = getSelectedCueDeckSnapshot(state)
        if (orderedDeck.isEmpty()) {
            _setupState.update { it.copy(inputError = "Select at least one Blank Slate cue pack.") }
            return false
        }

        viewModelScope.launch {
            repository.recordRecentPlayers(state.circlePlayers)
        }

        val players = state.circlePlayers.mapIndexed { idx, name ->
            BlankSlatePlayer(
                id = "bs_p_$idx",
                name = name,
                circleIndex = idx
            )
        }

        val firstCard = orderedDeck.first()
        markCuesPlayed(listOf(firstCard.id))

        _roundState.value = BlankSlateRoundState(
            phase = BlankSlatePhase.PASS_HANDOFF,
            roundNumber = 1,
            winTargetPoints = state.winTargetPoints.coerceIn(5, 100),
            players = players,
            currentCard = firstCard,
            deckQueue = orderedDeck.drop(1),
            sourcePool = orderedDeck,
            activeInputIndex = 0,
            draftAnswerInput = "",
            draftAnswerError = null,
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
                phase = BlankSlatePhase.PASS_INPUT,
                draftAnswerInput = "",
                draftAnswerError = null
            )
        }
    }

    fun updateDraftAnswerInput(raw: String) {
        val clipped = if (raw.length > BLANK_SLATE_MAX_ANSWER_LEN) {
            raw.take(BLANK_SLATE_MAX_ANSWER_LEN)
        } else {
            raw
        }
        _roundState.update { it.copy(draftAnswerInput = clipped, draftAnswerError = null) }
    }

    fun submitActivePlayerAnswer() {
        _roundState.update { state ->
            val player = state.activeInputPlayer ?: return@update state
            val cueText = state.currentCard?.cue.orEmpty()
            val err = getBlankSlateAnswerValidationError(state.draftAnswerInput, cueText)
            if (err != null) {
                return@update state.copy(draftAnswerError = err)
            }

            val cleanAnswer = state.draftAnswerInput.trim()
            val updatedSubmissions = state.submissions
                .filterNot { it.playerId == player.id } +
                BlankSlateAnswerEntry(
                    playerId = player.id,
                    playerName = player.name,
                    rawAnswer = cleanAnswer
                )
            val updatedSkipped = state.skippedPlayerIds - player.id

            val nextIdx = state.activeInputIndex + 1
            if (nextIdx < state.players.size) {
                state.copy(
                    phase = BlankSlatePhase.PASS_HANDOFF,
                    activeInputIndex = nextIdx,
                    draftAnswerInput = "",
                    draftAnswerError = null,
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped
                )
            } else {
                val groups = buildInitialBlankSlateGroups(updatedSubmissions)
                val liveEval = evaluateBlankSlateRound(
                    groups = groups,
                    players = state.players,
                    winTargetPoints = state.winTargetPoints
                )
                state.copy(
                    phase = BlankSlatePhase.REVIEW_ANSWERS,
                    draftAnswerInput = "",
                    draftAnswerError = null,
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
                    phase = BlankSlatePhase.PASS_HANDOFF,
                    activeInputIndex = nextIdx,
                    draftAnswerInput = "",
                    draftAnswerError = null,
                    submissions = updatedSubmissions,
                    skippedPlayerIds = updatedSkipped
                )
            } else {
                val groups = buildInitialBlankSlateGroups(updatedSubmissions)
                val liveEval = evaluateBlankSlateRound(
                    groups = groups,
                    players = state.players,
                    winTargetPoints = state.winTargetPoints
                )
                state.copy(
                    phase = BlankSlatePhase.REVIEW_ANSWERS,
                    draftAnswerInput = "",
                    draftAnswerError = null,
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
            if (state.phase != BlankSlatePhase.REVIEW_ANSWERS) return@update state
            val selected = state.selectedMergeGroupId
            when {
                selected == null -> state.copy(selectedMergeGroupId = groupId)
                selected == groupId -> state.copy(selectedMergeGroupId = null)
                else -> {
                    val merged = mergeBlankSlateGroups(
                        groups = state.answerGroups,
                        sourceGroupId = selected,
                        targetGroupId = groupId
                    )
                    val eval = evaluateBlankSlateRound(
                        groups = merged,
                        players = state.players,
                        winTargetPoints = state.winTargetPoints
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
            if (state.phase != BlankSlatePhase.REVIEW_ANSWERS) return@update state
            val updated = splitBlankSlateMemberFromGroup(state.answerGroups, groupId, playerId)
            val eval = evaluateBlankSlateRound(
                groups = updated,
                players = state.players,
                winTargetPoints = state.winTargetPoints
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
            if (state.phase != BlankSlatePhase.REVIEW_ANSWERS) return@update state
            val evaluation = evaluateBlankSlateRound(
                groups = state.answerGroups,
                players = state.players,
                winTargetPoints = state.winTargetPoints
            )
            val updatedPlayers = state.players.map { p ->
                val pts = evaluation.playerPointsAwarded[p.id] ?: 0
                p.copy(
                    score = p.score + pts,
                    exactPairsCount = p.exactPairsCount + if (pts == 3) 1 else 0,
                    crowdMatchesCount = p.crowdMatchesCount + if (pts == 1) 1 else 0
                )
            }
            val playerMap = updatedPlayers.associateBy { it.id }
            val pointsByName = evaluation.playerPointsAwarded.entries
                .mapNotNull { (pid, pts) -> playerMap[pid]?.name?.let { it to pts } }
                .toMap()
            val topScorers = pointsByName.filterValues { it > 0 }.keys.toList()

            val record = BlankSlateRoundHistoryRecord(
                roundNumber = state.roundNumber,
                cue = state.currentCard?.cue.orEmpty(),
                scoringSummary = state.answerGroups.map { "${it.displayLabel} (${it.size}: +${it.pointsEach})" },
                pointsByPlayerName = pointsByName,
                topScorerNames = topScorers
            )

            state.copy(
                phase = if (evaluation.winnerPlayerId != null) {
                    BlankSlatePhase.GAME_OVER
                } else {
                    BlankSlatePhase.ROUND_RESULTS
                },
                players = updatedPlayers,
                winTargetPoints = evaluation.nextWinTargetPoints,
                lastEvaluation = evaluation,
                lastRoundRecord = record,
                winnerPlayerId = evaluation.winnerPlayerId,
                history = state.history + record
            )
        }
    }

    fun skipCue() {
        _roundState.update { state ->
            if (state.phase != BlankSlatePhase.PASS_HANDOFF &&
                state.phase != BlankSlatePhase.PASS_INPUT &&
                state.phase != BlankSlatePhase.REVIEW_ANSWERS
            ) {
                return@update state
            }
            val nextQueue = state.deckQueue.ifEmpty {
                getSelectedCueDeckSnapshot()
                    .filterNot { it.id == state.currentCard?.id }
                    .ifEmpty { state.sourcePool.shuffled() }
            }
            val nextCard = nextQueue.firstOrNull() ?: state.currentCard
            if (nextCard != null) {
                markCuesPlayed(listOf(nextCard.id))
            }
            state.copy(
                phase = BlankSlatePhase.PASS_HANDOFF,
                currentCard = nextCard,
                deckQueue = nextQueue.drop(1),
                activeInputIndex = 0,
                draftAnswerInput = "",
                draftAnswerError = null,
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
                getSelectedCueDeckSnapshot()
                    .ifEmpty { state.sourcePool.shuffled() }
            }
            val nextCard = nextQueue.firstOrNull() ?: state.currentCard
            if (nextCard != null) {
                markCuesPlayed(listOf(nextCard.id))
            }
            state.copy(
                phase = BlankSlatePhase.PASS_HANDOFF,
                roundNumber = state.roundNumber + 1,
                currentCard = nextCard,
                deckQueue = nextQueue.drop(1),
                activeInputIndex = 0,
                draftAnswerInput = "",
                draftAnswerError = null,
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
        _roundState.value = BlankSlateRoundState()
    }

    class Factory(
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BlankSlateViewModel(repository) as T
        }
    }
}
