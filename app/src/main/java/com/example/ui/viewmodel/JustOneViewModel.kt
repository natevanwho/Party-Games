package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.GameMode
import com.example.data.model.JustOneCard
import com.example.data.model.JustOneClue
import com.example.data.model.JustOneClueWriterStatus
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.JustOneInputMode
import com.example.data.model.JustOneOutcome
import com.example.data.model.JustOnePhase
import com.example.data.model.JustOneRoundRecord
import com.example.data.model.WordItem
import com.example.data.model.autoFlagDuplicateClues
import com.example.data.model.orderByOldestDateBlocksShuffled
import com.example.data.model.resolveJustOneDeckSize
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val JUST_ONE_DECK_SIZE = 13
private const val WORDS_PER_CARD = 5

data class JustOneSetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val inputMode: JustOneInputMode = JustOneInputMode.PASS_AND_PLAY,
    val deckLengthMode: JustOneDeckLengthMode = JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
    val selectedWordPackIds: Set<String> = emptySet(),
    val inputError: String? = null
)

data class JustOneActiveState(
    val phase: JustOnePhase = JustOnePhase.SETUP,
    val inputMode: JustOneInputMode = JustOneInputMode.PASS_AND_PLAY,
    val players: List<String> = emptyList(),
    val guesserIndex: Int = 0,
    val deckTotalCards: Int = JUST_ONE_DECK_SIZE,
    val deckRemaining: Int = JUST_ONE_DECK_SIZE,
    val wonCount: Int = 0,
    val cardNumberInGame: Int = 1,
    val currentCard: JustOneCard? = null,
    val writerStatuses: List<JustOneClueWriterStatus> = emptyList(),
    val submittedClues: List<JustOneClue> = emptyList(),
    val lastOutcome: JustOneOutcome? = null,
    val lastExtraPenaltyFromWonPile: Boolean = false,
    val lastDeckCardsConsumed: Int = 0,
    val history: List<JustOneRoundRecord> = emptyList(),
    val promptRevision: Int = 1
) {
    val activeGuesserName: String
        get() = players.getOrNull(guesserIndex).orEmpty()

    val cluesPerWriter: Int
        get() = if (players.size == 3) 2 else 1

    val allWritersSubmitted: Boolean
        get() = writerStatuses.isNotEmpty() && writerStatuses.all { it.cluesSubmitted }

    val survivingClues: List<JustOneClue>
        get() = submittedClues.filter { !it.isCanceled }

    val canceledClues: List<JustOneClue>
        get() = submittedClues.filter { it.isCanceled }
}

data class JustOneScoreStep(
    val nextWonCount: Int,
    val nextDeckRemaining: Int,
    val deckCardsConsumed: Int,
    val extraPenaltyFromWonPile: Boolean
)

/**
 * Applies Just One card scoring:
 * - CORRECT: +1 won, 1 card removed from deck
 * - SKIPPED: +0 won, 1 card removed from deck
 * - WRONG: +0 won, 1 card removed from deck (counted as wrong, no extra card penalty)
 */
fun applyJustOneScoreStep(
    wonCount: Int,
    deckRemaining: Int,
    outcome: JustOneOutcome
): JustOneScoreStep {
    if (deckRemaining <= 0) {
        return JustOneScoreStep(
            nextWonCount = wonCount,
            nextDeckRemaining = 0,
            deckCardsConsumed = 0,
            extraPenaltyFromWonPile = false
        )
    }
    return when (outcome) {
        JustOneOutcome.CORRECT -> JustOneScoreStep(
            nextWonCount = wonCount + 1,
            nextDeckRemaining = (deckRemaining - 1).coerceAtLeast(0),
            deckCardsConsumed = 1,
            extraPenaltyFromWonPile = false
        )
        JustOneOutcome.SKIPPED,
        JustOneOutcome.WRONG -> JustOneScoreStep(
            nextWonCount = wonCount,
            nextDeckRemaining = (deckRemaining - 1).coerceAtLeast(0),
            deckCardsConsumed = 1,
            extraPenaltyFromWonPile = false
        )
    }
}

class JustOneViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _wordPacks = MutableStateFlow<List<ContentPack>>(emptyList())
    val wordPacks: StateFlow<List<ContentPack>> = _wordPacks.asStateFlow()

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(JustOneSetupUiState())
    val setupState: StateFlow<JustOneSetupUiState> = _setupState.asStateFlow()

    private val _activeState = MutableStateFlow(JustOneActiveState())
    val activeState: StateFlow<JustOneActiveState> = _activeState.asStateFlow()

    private val _playedPromptKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _playedPromptTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val usedWordIdsThisGame = mutableSetOf<String>()

    val needsBackgroundTopUp: StateFlow<Boolean> = _wordPacks
        .map { packs -> packs.any { it.unplayedCount < 12 } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        viewModelScope.launch {
            repository.allPacks.collect { packs ->
                val wordsOnly = packs.filter { it.isForJustOne() && it.wordItems.isNotEmpty() }
                _wordPacks.value = wordsOnly
                _setupState.update { state ->
                    val validIds = wordsOnly.map { it.id }.toSet()
                    val kept = state.selectedWordPackIds.intersect(validIds).ifEmpty { validIds }
                    state.copy(selectedWordPackIds = kept)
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
                state.copy(
                    circlePlayers = state.circlePlayers + trimmed,
                    playerNameInput = if (clearInput) "" else state.playerNameInput,
                    inputError = null
                )
            }
        }
    }

    fun loadPlayersIfEmpty(names: List<String>) {
        if (names.isEmpty()) return
        _setupState.update { state ->
            if (state.circlePlayers.isNotEmpty()) return@update state
            state.copy(circlePlayers = names.distinctBy { it.lowercase() }, inputError = null)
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
        _setupState.update { it.copy(circlePlayers = emptyList(), inputError = null) }
    }

    fun setInputMode(mode: JustOneInputMode) {
        _setupState.update { it.copy(inputMode = mode) }
    }

    fun setDeckLengthMode(mode: JustOneDeckLengthMode) {
        _setupState.update { it.copy(deckLengthMode = mode) }
    }

    fun togglePackSelection(packId: String) {
        _setupState.update { state ->
            val updated = state.selectedWordPackIds.toMutableSet()
            if (!updated.add(packId)) updated.remove(packId)
            state.copy(selectedWordPackIds = updated)
        }
    }

    fun selectAllPacks() {
        val allIds = _wordPacks.value.map { it.id }.toSet()
        _setupState.update { it.copy(selectedWordPackIds = allIds) }
    }

    fun clearPackSelection() {
        _setupState.update { it.copy(selectedWordPackIds = emptySet()) }
    }

    fun canStartGame(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < 3) return false
        return getSelectedWordPool(state).size >= WORDS_PER_CARD
    }

    fun getSelectedWordPool(state: JustOneSetupUiState = _setupState.value): List<WordItem> {
        val rawPool = _wordPacks.value
            .filter { it.id in state.selectedWordPackIds }
            .flatMap { it.wordItems }
            .distinctBy { it.word.trim().lowercase() }
        return orderByOldestDateBlocksShuffled(
            candidates = rawPool.map { DatedCandidate(it, "W:${it.id}", it.addedAtMs) },
            playedKeys = _playedPromptKeys.value,
            playedTimestamps = _playedPromptTimestamps.value
        )
    }

    fun startGame(): Boolean {
        val state = _setupState.value
        if (state.circlePlayers.size < 3) return false
        val pool = getSelectedWordPool(state)
        if (pool.size < WORDS_PER_CARD) return false

        usedWordIdsThisGame.clear()

        viewModelScope.launch {
            repository.recordRecentPlayers(state.circlePlayers)
        }

        val firstCard = dealFiveWordCard(cardNumber = 1, pool = pool) ?: return false
        recordChosenWordPlayed(firstCard)
        val deckSize = resolveJustOneDeckSize(state.circlePlayers.size, state.deckLengthMode)
        val writers = buildWritersForGuesser(state.circlePlayers, guesserIndex = 0)
        val initialPhase = if (state.inputMode == JustOneInputMode.PAPER) {
            JustOnePhase.PAPER_REVEAL
        } else {
            JustOnePhase.WRITE_CLUES
        }

        _activeState.value = JustOneActiveState(
            phase = initialPhase,
            inputMode = state.inputMode,
            players = state.circlePlayers,
            guesserIndex = 0,
            deckTotalCards = deckSize,
            deckRemaining = deckSize,
            wonCount = 0,
            cardNumberInGame = 1,
            currentCard = firstCard,
            writerStatuses = writers,
            submittedClues = emptyList(),
            lastOutcome = null,
            lastExtraPenaltyFromWonPile = false,
            lastDeckCardsConsumed = 0,
            history = emptyList()
        )
        return true
    }

    private fun buildWritersForGuesser(
        players: List<String>,
        guesserIndex: Int
    ): List<JustOneClueWriterStatus> {
        return players.mapIndexedNotNull { index, name ->
            if (index == guesserIndex) null
            else JustOneClueWriterStatus(seatIndex = index, name = name, cluesSubmitted = false)
        }
    }

    private fun recordChosenWordPlayed(card: JustOneCard) {
        val chosenWord = card.chosenWord ?: return
        val owningPack = _wordPacks.value.firstOrNull { pack ->
            pack.wordItems.any { it.id == chosenWord.id }
        }
        if (owningPack != null) {
            viewModelScope.launch {
                repository.recordPlayedPrompt("W:${chosenWord.id}", owningPack.id)
            }
        }
    }

    private fun dealFiveWordCard(cardNumber: Int, pool: List<WordItem>): JustOneCard? {
        if (pool.size < WORDS_PER_CARD) return null
        val playedKeys = _playedPromptKeys.value
        val playedTimestamps = _playedPromptTimestamps.value

        val gameUnusedOrdered = orderByOldestDateBlocksShuffled(
            candidates = pool
                .filter { it.id !in usedWordIdsThisGame }
                .map { DatedCandidate(it, "W:${it.id}", it.addedAtMs) },
            playedKeys = playedKeys,
            playedTimestamps = playedTimestamps
        )

        val chosenWords = if (gameUnusedOrdered.size >= WORDS_PER_CARD) {
            gameUnusedOrdered.take(WORDS_PER_CARD)
        } else {
            usedWordIdsThisGame.clear()
            val pickedIds = gameUnusedOrdered.map { it.id }.toSet()
            val remainderOrdered = orderByOldestDateBlocksShuffled(
                candidates = pool
                    .filter { it.id !in pickedIds }
                    .map { DatedCandidate(it, "W:${it.id}", it.addedAtMs) },
                playedKeys = playedKeys,
                playedTimestamps = playedTimestamps
            )
            (gameUnusedOrdered + remainderOrdered).take(WORDS_PER_CARD)
        }

        chosenWords.forEach { usedWordIdsThisGame.add(it.id) }
        val randomSlot = chosenWords.indices.random()
        return JustOneCard(cardNumber = cardNumber, words = chosenWords, chosenIndex = randomSlot)
    }

    fun selectCardSlot(slotIndex: Int) {
        val current = _activeState.value
        val card = current.currentCard ?: return
        if (slotIndex !in card.words.indices) return

        val updatedCard = card.copy(chosenIndex = slotIndex)
        recordChosenWordPlayed(updatedCard)

        val writers = buildWritersForGuesser(current.players, current.guesserIndex)

        val nextPhase = if (current.inputMode == JustOneInputMode.PAPER) {
            JustOnePhase.PAPER_REVEAL
        } else {
            JustOnePhase.WRITE_CLUES
        }

        _activeState.update {
            it.copy(
                phase = nextPhase,
                currentCard = card.copy(chosenIndex = slotIndex),
                writerStatuses = writers,
                submittedClues = emptyList()
            )
        }
    }

    fun getCluesForWriter(seatIndex: Int): List<String> {
        return _activeState.value.submittedClues
            .filter { it.writerSeatIndex == seatIndex }
            .sortedBy { it.clueNumber }
            .map { it.rawText }
    }

    fun submitWriterClues(seatIndex: Int, rawClues: List<String>) {
        _activeState.update { current ->
            val writer = current.writerStatuses.firstOrNull { it.seatIndex == seatIndex }
                ?: return@update current

            val cleaned = rawClues
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val remaining = current.submittedClues.filterNot { it.writerSeatIndex == seatIndex }
            val newEntries = cleaned.mapIndexed { idx, text ->
                JustOneClue(
                    id = "clue_${current.cardNumberInGame}_${seatIndex}_${idx + 1}",
                    writerSeatIndex = seatIndex,
                    writerName = writer.name,
                    clueNumber = idx + 1,
                    rawText = text
                )
            }

            val updatedStatuses = current.writerStatuses.map { status ->
                if (status.seatIndex == seatIndex) {
                    status.copy(cluesSubmitted = true, skipped = false)
                } else {
                    status
                }
            }

            current.copy(
                writerStatuses = updatedStatuses,
                submittedClues = remaining + newEntries
            )
        }
    }

    fun skipWriter(seatIndex: Int) {
        _activeState.update { current ->
            val exists = current.writerStatuses.any { it.seatIndex == seatIndex }
            if (!exists) return@update current
            val remaining = current.submittedClues.filterNot { it.writerSeatIndex == seatIndex }
            val updatedStatuses = current.writerStatuses.map { status ->
                if (status.seatIndex == seatIndex) {
                    status.copy(cluesSubmitted = true, skipped = true)
                } else {
                    status
                }
            }
            current.copy(
                writerStatuses = updatedStatuses,
                submittedClues = remaining
            )
        }
    }

    fun skipGuesser() {
        _activeState.update { current ->
            if (current.players.size <= 1) return@update current
            val nextGuesser = (current.guesserIndex + 1) % current.players.size
            val nextWriters = buildWritersForGuesser(current.players, nextGuesser)
            current.copy(
                guesserIndex = nextGuesser,
                writerStatuses = nextWriters,
                submittedClues = emptyList(),
                promptRevision = current.promptRevision + 1
            )
        }
    }

    fun skipCardInRound(): Boolean {
        val current = _activeState.value
        val pool = getSelectedWordPool()
        val nextCard = dealFiveWordCard(cardNumber = current.cardNumberInGame, pool = pool) ?: return false
        recordChosenWordPlayed(nextCard)
        val writers = buildWritersForGuesser(current.players, current.guesserIndex)
        val nextPhase = if (current.inputMode == JustOneInputMode.PAPER) {
            JustOnePhase.PAPER_REVEAL
        } else {
            JustOnePhase.WRITE_CLUES
        }
        _activeState.update {
            it.copy(
                phase = nextPhase,
                currentCard = nextCard,
                writerStatuses = writers,
                submittedClues = emptyList(),
                promptRevision = it.promptRevision + 1
            )
        }
        return true
    }

    fun proceedToClueReview() {
        _activeState.update { current ->
            val mysteryWord = current.currentCard?.chosenWord?.word.orEmpty()
            val flagged = autoFlagDuplicateClues(current.submittedClues, mysteryWord)
            current.copy(
                phase = JustOnePhase.REVIEW_CLUES,
                submittedClues = flagged
            )
        }
    }

    fun toggleClueCanceled(clueId: String) {
        _activeState.update { current ->
            current.copy(
                submittedClues = current.submittedClues.map { clue ->
                    if (clue.id == clueId) {
                        clue.copy(isManuallyOverridden = !clue.isManuallyOverridden)
                    } else {
                        clue
                    }
                }
            )
        }
    }

    fun confirmCluesForGuesser() {
        _activeState.update { it.copy(phase = JustOnePhase.GUESS_WORD) }
    }

    fun proceedFromPaperRevealToGuess() {
        _activeState.update { it.copy(phase = JustOnePhase.GUESS_WORD) }
    }

    fun recordOutcome(outcome: JustOneOutcome) {
        _activeState.update { current ->
            val card = current.currentCard ?: return@update current
            val mysteryWord = card.chosenWord?.word.orEmpty()
            val step = applyJustOneScoreStep(
                wonCount = current.wonCount,
                deckRemaining = current.deckRemaining,
                outcome = outcome
            )

            val record = JustOneRoundRecord(
                cardNumber = current.cardNumberInGame,
                guesserName = current.activeGuesserName,
                mysteryWord = mysteryWord,
                outcome = outcome,
                survivingClues = current.survivingClues.map { it.rawText },
                canceledClues = current.canceledClues.map { it.rawText },
                deckCardsConsumed = step.deckCardsConsumed
            )

            current.copy(
                phase = JustOnePhase.ROUND_OUTCOME,
                wonCount = step.nextWonCount,
                deckRemaining = step.nextDeckRemaining,
                lastOutcome = outcome,
                lastExtraPenaltyFromWonPile = step.extraPenaltyFromWonPile,
                lastDeckCardsConsumed = step.deckCardsConsumed,
                history = current.history + record
            )
        }
    }

    fun advanceAfterOutcome() {
        val current = _activeState.value
        if (current.deckRemaining <= 0) {
            _activeState.update { it.copy(phase = JustOnePhase.GAME_OVER) }
            return
        }

        val pool = getSelectedWordPool()
        val nextCardNumber = current.cardNumberInGame + 1
        val nextCard = dealFiveWordCard(cardNumber = nextCardNumber, pool = pool)
        if (nextCard == null) {
            _activeState.update { it.copy(phase = JustOnePhase.GAME_OVER) }
            return
        }

        val nextGuesser = if (current.players.isEmpty()) 0 else {
            (current.guesserIndex + 1) % current.players.size
        }
        recordChosenWordPlayed(nextCard)
        val writers = buildWritersForGuesser(current.players, nextGuesser)
        val nextPhase = if (current.inputMode == JustOneInputMode.PAPER) {
            JustOnePhase.PAPER_REVEAL
        } else {
            JustOnePhase.WRITE_CLUES
        }

        _activeState.update {
            it.copy(
                phase = nextPhase,
                guesserIndex = nextGuesser,
                cardNumberInGame = nextCardNumber,
                currentCard = nextCard,
                writerStatuses = writers,
                submittedClues = emptyList(),
                lastOutcome = null,
                lastExtraPenaltyFromWonPile = false,
                lastDeckCardsConsumed = 0,
                promptRevision = it.promptRevision + 1
            )
        }
    }

    fun resetToSetup() {
        usedWordIdsThisGame.clear()
        _activeState.value = JustOneActiveState(phase = JustOnePhase.SETUP)
    }

    class Factory(private val repository: GameRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JustOneViewModel(repository) as T
        }
    }
}
