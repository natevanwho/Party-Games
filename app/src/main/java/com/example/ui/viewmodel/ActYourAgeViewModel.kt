package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ACT_YOUR_AGE_HAND_SIZE
import com.example.data.model.ActYourAgeAskedLog
import com.example.data.model.ActYourAgePhase
import com.example.data.model.ActYourAgePlayer
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.ActYourAgeTurnResult
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.MAX_ACT_YOUR_AGE
import com.example.data.model.MIN_ACT_YOUR_AGE
import com.example.data.model.MIN_ACT_YOUR_AGE_PLAYERS
import com.example.data.model.orderByOldestDateBlocksShuffled
import com.example.data.model.playCardAndDrawReplacement
import com.example.data.model.scoreActYourAgeTurn
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActYourAgeSetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val rotations: Int = 3,
    val availableQuestionCount: Int = 0,
    val inputError: String? = null
) {
    val totalTurnsPreview: Int
        get() = circlePlayers.size * rotations

    val validationError: String?
        get() = when {
            circlePlayers.size < MIN_ACT_YOUR_AGE_PLAYERS ->
                "Add at least $MIN_ACT_YOUR_AGE_PLAYERS players (1 Actor + 2+ guessers)."
            availableQuestionCount < circlePlayers.size * ACT_YOUR_AGE_HAND_SIZE ->
                "Need at least ${circlePlayers.size * ACT_YOUR_AGE_HAND_SIZE} Act Your Age questions loaded."
            else -> null
        }
}

data class ActYourAgeRoundState(
    val phase: ActYourAgePhase = ActYourAgePhase.SETUP,
    val rotationsTotal: Int = 3,
    val players: List<ActYourAgePlayer> = emptyList(),
    val ageDeck: List<Int> = emptyList(),
    val drawPile: List<ActYourAgeQuestionCard> = emptyList(),
    val discardPile: List<ActYourAgeQuestionCard> = emptyList(),
    val playerHands: Map<String, List<ActYourAgeQuestionCard>> = emptyMap(),
    val lastDrawnCardIdByPlayer: Map<String, String> = emptyMap(),
    val currentTurnIndex: Int = 0,
    val actorOffset: Int = 0,
    val skippedPlayerIds: Set<String> = emptySet(),
    val currentSecretAge: Int = 25,
    val questionQueueIds: List<String> = emptyList(),
    val questionQueueIndex: Int = 0,
    val selectedQuestionCardId: String? = null,
    val askedQuestionsThisTurn: List<ActYourAgeAskedLog> = emptyList(),
    val readoutCheckedPlayerIds: Set<String> = emptySet(),
    val guessQueueIds: List<String> = emptyList(),
    val guessQueueIndex: Int = 0,
    val currentGuessInput: String = "",
    val submittedGuesses: Map<String, Int> = emptyMap(),
    val playersBeforeTurnSnapshot: List<ActYourAgePlayer> = emptyList(),
    val lastTurnResult: ActYourAgeTurnResult? = null,
    val turnHistory: List<ActYourAgeTurnResult> = emptyList(),
    val promptRevision: Int = 1
) {
    val totalTurns: Int
        get() = players.size * rotationsTotal

    val currentRotation: Int
        get() = if (players.isEmpty()) 1 else (currentTurnIndex / players.size) + 1

    val turnWithinRotation: Int
        get() = if (players.isEmpty()) 1 else (currentTurnIndex % players.size) + 1

    val actorIndex: Int
        get() = if (players.isEmpty()) 0 else (currentTurnIndex + actorOffset) % players.size

    val actorPlayer: ActYourAgePlayer?
        get() = players.getOrNull(actorIndex)

    val activeQuestionPlayer: ActYourAgePlayer?
        get() {
            val id = questionQueueIds.getOrNull(questionQueueIndex) ?: return null
            return players.firstOrNull { it.id == id }
        }

    val activeQuestionHand: List<ActYourAgeQuestionCard>
        get() = activeQuestionPlayer?.let { playerHands[it.id] }.orEmpty()

    val activeQuestionNewCardId: String?
        get() = activeQuestionPlayer?.let { lastDrawnCardIdByPlayer[it.id] }

    val activeGuessPlayer: ActYourAgePlayer?
        get() {
            val id = guessQueueIds.getOrNull(guessQueueIndex) ?: return null
            return players.firstOrNull { it.id == id }
        }

    val parsedGuessAge: Int?
        get() = currentGuessInput.toIntOrNull()?.takeIf { it in MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE }

    val isFinalTurn: Boolean
        get() = currentTurnIndex + 1 >= totalTurns

    val leaderboard: List<ActYourAgePlayer>
        get() = players.sortedWith(
            compareByDescending<ActYourAgePlayer> { it.score }
                .thenByDescending { it.exactHitsAsGuesser }
                .thenByDescending { it.closestWins }
                .thenBy { it.circleIndex }
        )

    val topWinners: List<ActYourAgePlayer>
        get() {
            val maxScore = players.maxOfOrNull { it.score } ?: return emptyList()
            return leaderboard.filter { it.score == maxScore }
        }
}

class ActYourAgeViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(ActYourAgeSetupUiState())
    val setupState: StateFlow<ActYourAgeSetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(ActYourAgeRoundState())
    val roundState: StateFlow<ActYourAgeRoundState> = _roundState.asStateFlow()

    private val _questionDeck = MutableStateFlow<List<ActYourAgeQuestionCard>>(emptyList())
    private val _playedPromptTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val cardPackIdByCardId = mutableMapOf<String, String>()

    fun getQuestionDeckSnapshot(): List<ActYourAgeQuestionCard> {
        val timestamps = _playedPromptTimestamps.value
        return orderByOldestDateBlocksShuffled(
            candidates = _questionDeck.value.map { card ->
                DatedCandidate(card, "W:${card.id}", card.addedAtMs)
            },
            playedKeys = timestamps.keys,
            playedTimestamps = timestamps
        )
    }

    init {
        viewModelScope.launch {
            repository.allPacks.collect { allPacks ->
                val packIdLookup = mutableMapOf<String, String>()
                allPacks.filter { it.isForActYourAge() }.forEach { pack ->
                    pack.wordItems.forEach { item -> packIdLookup[item.id] = pack.id }
                }
                cardPackIdByCardId.clear()
                cardPackIdByCardId.putAll(packIdLookup)

                val cards = extractActYourAgeCards(allPacks)
                _questionDeck.value = cards
                _setupState.update { it.copy(availableQuestionCount = cards.size) }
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

    fun selectRotations(rotations: Int) {
        val clamped = rotations.coerceIn(1, 3)
        _setupState.update { it.copy(rotations = clamped) }
    }

    // ==================== GAMEPLAY FLOW ====================

    fun startGame(): Boolean {
        val setup = _setupState.value
        val error = setup.validationError
        if (error != null) {
            _setupState.update { it.copy(inputError = error) }
            return false
        }

        val deck = _questionDeck.value
        if (deck.size < setup.circlePlayers.size * ACT_YOUR_AGE_HAND_SIZE) {
            _setupState.update { it.copy(inputError = "Not enough questions loaded yet.") }
            return false
        }

        viewModelScope.launch {
            repository.recordRecentPlayers(setup.circlePlayers)
        }

        return startNewSession(
            playerNames = setup.circlePlayers,
            rotations = setup.rotations,
            sourceCards = deck
        )
    }

    fun startNewSession(
        playerNames: List<String>,
        rotations: Int,
        sourceCards: List<ActYourAgeQuestionCard>
    ): Boolean {
        if (playerNames.size < MIN_ACT_YOUR_AGE_PLAYERS) return false
        if (sourceCards.size < playerNames.size * ACT_YOUR_AGE_HAND_SIZE) return false

        val players = playerNames.mapIndexed { index, name ->
            ActYourAgePlayer(
                id = "aya_${index}_${name.lowercase().replace(" ", "_")}",
                name = name,
                circleIndex = index
            )
        }

        val shuffledAges = (MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE).shuffled()
        val timestamps = _playedPromptTimestamps.value
        val shuffledCards = orderByOldestDateBlocksShuffled(
            candidates = sourceCards.map { card ->
                DatedCandidate(card, "W:${card.id}", card.addedAtMs)
            },
            playedKeys = timestamps.keys,
            playedTimestamps = timestamps
        )
        val hands = mutableMapOf<String, List<ActYourAgeQuestionCard>>()
        var cursor = 0
        for (player in players) {
            hands[player.id] = shuffledCards.subList(cursor, cursor + ACT_YOUR_AGE_HAND_SIZE)
            cursor += ACT_YOUR_AGE_HAND_SIZE
        }
        val remainingDrawPile = shuffledCards.drop(cursor)

        val firstTurnState = prepareTurnState(
            baseState = ActYourAgeRoundState(
                phase = ActYourAgePhase.ACTOR_REVEAL,
                rotationsTotal = rotations.coerceIn(1, 3),
                players = players,
                ageDeck = shuffledAges,
                drawPile = remainingDrawPile,
                discardPile = emptyList(),
                playerHands = hands,
                lastDrawnCardIdByPlayer = emptyMap(),
                turnHistory = emptyList()
            ),
            turnIndex = 0
        )

        _roundState.value = firstTurnState
        return true
    }

    fun proceedFromActorRevealToQuestions() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.ACTOR_REVEAL) return@update state
            state.copy(
                phase = ActYourAgePhase.QUESTION_HANDOFF,
                questionQueueIndex = 0,
                selectedQuestionCardId = null
            )
        }
    }

    fun skipActor() {
        _roundState.update { state ->
            if (state.players.size <= 1) return@update state
            val nextOffset = (state.actorOffset + 1) % state.players.size
            val nextActorIdx = (state.currentTurnIndex + nextOffset) % state.players.size
            val rotatedGuessers = (1 until state.players.size).map { offset ->
                state.players[(nextActorIdx + offset) % state.players.size].id
            }
            val nextAge = state.ageDeck.getOrElse((state.currentTurnIndex + nextOffset) % state.ageDeck.size) {
                state.currentSecretAge
            }
            state.copy(
                phase = ActYourAgePhase.ACTOR_REVEAL,
                actorOffset = nextOffset,
                currentSecretAge = nextAge,
                skippedPlayerIds = emptySet(),
                questionQueueIds = rotatedGuessers,
                questionQueueIndex = 0,
                selectedQuestionCardId = null,
                askedQuestionsThisTurn = emptyList(),
                readoutCheckedPlayerIds = emptySet(),
                guessQueueIds = rotatedGuessers,
                guessQueueIndex = 0,
                currentGuessInput = "",
                submittedGuesses = emptyMap(),
                lastTurnResult = null,
                promptRevision = state.promptRevision + 1
            )
        }
    }

    fun skipAndRedrawQuestions() {
        _roundState.update { state ->
            if (state.players.isEmpty()) return@update state
            val neededCards = state.players.size * ACT_YOUR_AGE_HAND_SIZE
            var pool = (state.drawPile + state.discardPile + state.playerHands.values.flatten())
                .distinctBy { it.id }
                .shuffled()
            if (pool.size < neededCards) {
                pool = (_questionDeck.value + pool).distinctBy { it.id }.shuffled()
            }
            if (pool.size < state.players.size * ACT_YOUR_AGE_HAND_SIZE) {
                return@update state
            }
            val newHands = mutableMapOf<String, List<ActYourAgeQuestionCard>>()
            var cursor = 0
            for (player in state.players) {
                newHands[player.id] = pool.subList(cursor, cursor + ACT_YOUR_AGE_HAND_SIZE)
                cursor += ACT_YOUR_AGE_HAND_SIZE
            }
            val remainingDraw = pool.drop(cursor)
            state.copy(
                phase = ActYourAgePhase.QUESTION_HANDOFF,
                drawPile = remainingDraw,
                discardPile = emptyList(),
                playerHands = newHands,
                lastDrawnCardIdByPlayer = emptyMap(),
                skippedPlayerIds = emptySet(),
                questionQueueIndex = 0,
                selectedQuestionCardId = null,
                askedQuestionsThisTurn = emptyList(),
                readoutCheckedPlayerIds = emptySet(),
                guessQueueIndex = 0,
                currentGuessInput = "",
                submittedGuesses = emptyMap(),
                promptRevision = state.promptRevision + 1
            )
        }
    }

    fun swapAskedQuestion(guesserId: String) {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_READOUT) return@update state
            val idx = state.askedQuestionsThisTurn.indexOfFirst { it.guesserId == guesserId }
            if (idx < 0) return@update state
            var pool = state.drawPile
            var discard = state.discardPile
            if (pool.isEmpty() && discard.isNotEmpty()) {
                pool = discard.shuffled()
                discard = emptyList()
            }
            val replacement = pool.firstOrNull() ?: return@update state
            val nextDraw = pool.drop(1)
            val oldQuestion = state.askedQuestionsThisTurn[idx]
            val updatedLog = state.askedQuestionsThisTurn.toMutableList().apply {
                set(idx, oldQuestion.copy(question = replacement.question))
            }
            state.copy(
                drawPile = nextDraw,
                discardPile = discard,
                askedQuestionsThisTurn = updatedLog,
                readoutCheckedPlayerIds = state.readoutCheckedPlayerIds - guesserId,
                submittedGuesses = emptyMap(),
                currentGuessInput = "",
                promptRevision = state.promptRevision + 1
            )
        }
    }

    fun skipActiveGuesser() {
        _roundState.update { state ->
            when (state.phase) {
                ActYourAgePhase.QUESTION_HANDOFF,
                ActYourAgePhase.QUESTION_PICK -> {
                    val guesser = state.activeQuestionPlayer ?: return@update state
                    val nextSkipped = state.skippedPlayerIds + guesser.id
                    val nextIdx = state.questionQueueIndex + 1
                    val finishedAll = nextIdx >= state.questionQueueIds.size
                    if (finishedAll) {
                        val remainingGuessers = state.guessQueueIds.filterNot { it in nextSkipped }
                        if (remainingGuessers.isEmpty()) {
                            finalizeTurnResults(state.copy(skippedPlayerIds = nextSkipped))
                        } else {
                            state.copy(
                                phase = ActYourAgePhase.QUESTION_READOUT,
                                skippedPlayerIds = nextSkipped,
                                questionQueueIndex = nextIdx,
                                selectedQuestionCardId = null,
                                guessQueueIndex = 0,
                                currentGuessInput = "",
                                promptRevision = state.promptRevision + 1
                            )
                        }
                    } else {
                        state.copy(
                            phase = ActYourAgePhase.QUESTION_HANDOFF,
                            skippedPlayerIds = nextSkipped,
                            questionQueueIndex = nextIdx,
                            selectedQuestionCardId = null,
                            promptRevision = state.promptRevision + 1
                        )
                    }
                }
                ActYourAgePhase.GUESS_HANDOFF,
                ActYourAgePhase.GUESS_INPUT -> {
                    val guesser = state.activeGuessPlayer ?: return@update state
                    val nextSkipped = state.skippedPlayerIds + guesser.id
                    val updatedGuesses = state.submittedGuesses - guesser.id
                    var nextIdx = state.guessQueueIndex + 1
                    while (nextIdx < state.guessQueueIds.size && state.guessQueueIds[nextIdx] in nextSkipped) {
                        nextIdx++
                    }
                    if (nextIdx < state.guessQueueIds.size) {
                        state.copy(
                            phase = ActYourAgePhase.GUESS_HANDOFF,
                            skippedPlayerIds = nextSkipped,
                            guessQueueIndex = nextIdx,
                            currentGuessInput = "",
                            submittedGuesses = updatedGuesses,
                            promptRevision = state.promptRevision + 1
                        )
                    } else {
                        finalizeTurnResults(
                            state.copy(
                                skippedPlayerIds = nextSkipped,
                                submittedGuesses = updatedGuesses,
                                currentGuessInput = ""
                            )
                        )
                    }
                }
                else -> state
            }
        }
    }

    fun openActiveGuesserHand() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_HANDOFF) return@update state
            state.copy(
                phase = ActYourAgePhase.QUESTION_PICK,
                selectedQuestionCardId = null
            )
        }
    }

    fun selectQuestionCard(cardId: String) {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_PICK) return@update state
            state.copy(selectedQuestionCardId = cardId)
        }
    }

    fun confirmQuestionAskedAndDrawReplacement() {
        var playedCardToRecord: ActYourAgeQuestionCard? = null
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_PICK) return@update state
            val guesser = state.activeQuestionPlayer ?: return@update state
            val chosenId = state.selectedQuestionCardId ?: return@update state
            val currentHand = state.playerHands[guesser.id].orEmpty()
            val chosenCard = currentHand.firstOrNull { it.id == chosenId } ?: return@update state
            playedCardToRecord = chosenCard

            val drawResult = playCardAndDrawReplacement(
                currentHand = currentHand,
                playedCardId = chosenId,
                drawPile = state.drawPile,
                discardPile = state.discardPile
            )

            val updatedHands = state.playerHands.toMutableMap().apply {
                put(guesser.id, drawResult.updatedHand)
            }
            val updatedLastDrawn = state.lastDrawnCardIdByPlayer.toMutableMap().apply {
                val drawnId = drawResult.drawnReplacementCard?.id
                if (drawnId != null) put(guesser.id, drawnId) else remove(guesser.id)
            }
            val updatedLog = state.askedQuestionsThisTurn + ActYourAgeAskedLog(
                guesserId = guesser.id,
                guesserName = guesser.name,
                question = chosenCard.question
            )

            val nextQueueIdx = state.questionQueueIndex + 1
            val finishedAllQuestions = nextQueueIdx >= state.questionQueueIds.size

            state.copy(
                phase = if (finishedAllQuestions) ActYourAgePhase.QUESTION_READOUT else ActYourAgePhase.QUESTION_HANDOFF,
                drawPile = drawResult.updatedDrawPile,
                discardPile = drawResult.updatedDiscardPile,
                playerHands = updatedHands,
                lastDrawnCardIdByPlayer = updatedLastDrawn,
                questionQueueIndex = nextQueueIdx,
                selectedQuestionCardId = null,
                askedQuestionsThisTurn = updatedLog,
                readoutCheckedPlayerIds = emptySet(),
                guessQueueIndex = 0,
                currentGuessInput = ""
            )
        }
        playedCardToRecord?.let { card ->
            val packId = cardPackIdByCardId[card.id] ?: "builtin_act_your_age_mixed"
            viewModelScope.launch {
                repository.recordPlayedPrompt("W:${card.id}", packId)
            }
        }
    }

    fun toggleQuestionReadoutChecked(guesserId: String) {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_READOUT) return@update state
            val updated = state.readoutCheckedPlayerIds.toMutableSet()
            if (!updated.add(guesserId)) {
                updated.remove(guesserId)
            }
            state.copy(readoutCheckedPlayerIds = updated)
        }
    }

    fun proceedFromReadoutToGuessing() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.QUESTION_READOUT) return@update state
            var startIdx = 0
            while (startIdx < state.guessQueueIds.size && state.guessQueueIds[startIdx] in state.skippedPlayerIds) {
                startIdx++
            }
            if (startIdx >= state.guessQueueIds.size) {
                finalizeTurnResults(state)
            } else {
                state.copy(
                    phase = ActYourAgePhase.GUESS_HANDOFF,
                    guessQueueIndex = startIdx,
                    currentGuessInput = ""
                )
            }
        }
    }

    fun openActiveGuesserInput() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_HANDOFF) return@update state
            state.copy(
                phase = ActYourAgePhase.GUESS_INPUT,
                currentGuessInput = ""
            )
        }
    }

    fun appendGuessDigit(digit: Char) {
        if (!digit.isDigit()) return
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_INPUT) return@update state
            val current = state.currentGuessInput
            if (current.isEmpty() && digit == '0') return@update state
            val candidate = current + digit
            val numeric = candidate.toIntOrNull() ?: return@update state
            if (numeric > MAX_ACT_YOUR_AGE || candidate.length > 3) return@update state
            state.copy(currentGuessInput = candidate)
        }
    }

    fun backspaceGuessDigit() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_INPUT) return@update state
            if (state.currentGuessInput.isEmpty()) return@update state
            state.copy(currentGuessInput = state.currentGuessInput.dropLast(1))
        }
    }

    fun nudgeGuessAge(delta: Int) {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_INPUT) return@update state
            val base = state.currentGuessInput.toIntOrNull() ?: 30
            val next = (base + delta).coerceIn(MIN_ACT_YOUR_AGE, MAX_ACT_YOUR_AGE)
            state.copy(currentGuessInput = next.toString())
        }
    }

    fun clearGuessInput() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_INPUT) return@update state
            state.copy(currentGuessInput = "")
        }
    }

    fun submitActivePlayerGuess() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.GUESS_INPUT) return@update state
            val guesser = state.activeGuessPlayer ?: return@update state
            val guessedAge = state.parsedGuessAge ?: return@update state

            val updatedGuesses = state.submittedGuesses.toMutableMap().apply {
                put(guesser.id, guessedAge)
            }
            var nextIdx = state.guessQueueIndex + 1
            while (nextIdx < state.guessQueueIds.size && state.guessQueueIds[nextIdx] in state.skippedPlayerIds) {
                nextIdx++
            }

            if (nextIdx < state.guessQueueIds.size) {
                state.copy(
                    phase = ActYourAgePhase.GUESS_HANDOFF,
                    guessQueueIndex = nextIdx,
                    currentGuessInput = "",
                    submittedGuesses = updatedGuesses
                )
            } else {
                finalizeTurnResults(
                    state.copy(
                        submittedGuesses = updatedGuesses,
                        currentGuessInput = ""
                    )
                )
            }
        }
    }

    fun overrideTurnGuess(playerId: String, newAge: Int) {
        if (newAge !in MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE) return
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.TURN_RESULTS) return@update state
            val actor = state.actorPlayer ?: return@update state
            if (playerId == actor.id || playerId !in state.guessQueueIds) return@update state
            val updatedGuesses = state.submittedGuesses.toMutableMap().apply {
                put(playerId, newAge)
            }
            val updatedSkipped = state.skippedPlayerIds - playerId
            finalizeTurnResults(
                state.copy(
                    submittedGuesses = updatedGuesses,
                    skippedPlayerIds = updatedSkipped
                ),
                recalculate = true
            )
        }
    }

    private fun finalizeTurnResults(
        state: ActYourAgeRoundState,
        recalculate: Boolean = false
    ): ActYourAgeRoundState {
        val basePlayers = if (recalculate && state.playersBeforeTurnSnapshot.size == state.players.size) {
            state.playersBeforeTurnSnapshot
        } else {
            state.players
        }
        val actor = basePlayers.getOrNull(state.actorIndex) ?: state.actorPlayer ?: return state
        val guessers = state.guessQueueIds
            .filter { it !in state.skippedPlayerIds || it in state.submittedGuesses }
            .mapNotNull { id -> basePlayers.firstOrNull { it.id == id } }
        val result = scoreActYourAgeTurn(
            turnNumber = state.currentTurnIndex + 1,
            rotationNumber = state.currentRotation,
            actor = actor,
            secretAge = state.currentSecretAge,
            guessers = guessers,
            guesses = state.submittedGuesses,
            askedQuestions = state.askedQuestionsThisTurn
        )
        val updatedPlayers = basePlayers.map { player ->
            val outcome = result.guessOutcomes.firstOrNull { it.playerId == player.id }
            when {
                player.id == actor.id && result.actorPointsDelta != 0 -> player.copy(
                    score = player.score + result.actorPointsDelta,
                    exactBonusesAsActor = player.exactBonusesAsActor + result.exactMatchCount
                )
                outcome != null -> player.copy(
                    score = player.score + outcome.pointsAwarded,
                    closestWins = player.closestWins + if (outcome.isClosestWinner) 1 else 0,
                    exactHitsAsGuesser = player.exactHitsAsGuesser + if (outcome.isExactHit) 1 else 0
                )
                else -> player
            }
        }
        val updatedHistory = if (recalculate) {
            val idx = state.turnHistory.indexOfFirst { it.turnNumber == result.turnNumber }
            if (idx >= 0) {
                state.turnHistory.toMutableList().apply { set(idx, result) }
            } else {
                state.turnHistory + result
            }
        } else {
            state.turnHistory + result
        }
        return state.copy(
            phase = ActYourAgePhase.TURN_RESULTS,
            players = updatedPlayers,
            playersBeforeTurnSnapshot = if (recalculate) basePlayers else basePlayers,
            currentGuessInput = "",
            lastTurnResult = result,
            turnHistory = updatedHistory
        )
    }

    fun advanceAfterTurnResults() {
        _roundState.update { state ->
            if (state.phase != ActYourAgePhase.TURN_RESULTS) return@update state
            val nextTurnIndex = state.currentTurnIndex + 1
            if (nextTurnIndex >= state.totalTurns) {
                state.copy(phase = ActYourAgePhase.GAME_OVER)
            } else {
                prepareTurnState(baseState = state, turnIndex = nextTurnIndex)
            }
        }
    }

    fun playAgainSameCircle(): Boolean {
        val currentPlayers = _roundState.value.players.map { it.name }
            .ifEmpty { _setupState.value.circlePlayers }
        val rotations = _roundState.value.rotationsTotal
        val deck = _questionDeck.value
        return startNewSession(
            playerNames = currentPlayers,
            rotations = rotations,
            sourceCards = deck
        )
    }

    fun resetToSetup() {
        _roundState.value = ActYourAgeRoundState(phase = ActYourAgePhase.SETUP)
    }

    private fun prepareTurnState(
        baseState: ActYourAgeRoundState,
        turnIndex: Int
    ): ActYourAgeRoundState {
        val players = baseState.players
        val actorIdx = (turnIndex + baseState.actorOffset) % players.size
        val rotatedGuessers = (1 until players.size).map { offset ->
            players[(actorIdx + offset) % players.size].id
        }
        val secretAge = baseState.ageDeck.getOrElse(turnIndex % baseState.ageDeck.size) { 25 }
        return baseState.copy(
            phase = ActYourAgePhase.ACTOR_REVEAL,
            currentTurnIndex = turnIndex,
            skippedPlayerIds = emptySet(),
            currentSecretAge = secretAge,
            questionQueueIds = rotatedGuessers,
            questionQueueIndex = 0,
            selectedQuestionCardId = null,
            askedQuestionsThisTurn = emptyList(),
            readoutCheckedPlayerIds = emptySet(),
            guessQueueIds = rotatedGuessers,
            guessQueueIndex = 0,
            currentGuessInput = "",
            submittedGuesses = emptyMap(),
            playersBeforeTurnSnapshot = players,
            lastTurnResult = null,
            promptRevision = baseState.promptRevision + 1
        )
    }

    private fun extractActYourAgeCards(packs: List<ContentPack>): List<ActYourAgeQuestionCard> {
        return packs
            .filter { it.isForActYourAge() }
            .flatMap { pack ->
                pack.wordItems.map { item ->
                    ActYourAgeQuestionCard(
                        id = item.id,
                        category = item.category,
                        question = item.word,
                        addedAtMs = item.addedAtMs
                    )
                }
            }
            .distinctBy { it.question.trim().lowercase() }
    }

    class Factory(
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ActYourAgeViewModel(repository) as T
        }
    }
}
