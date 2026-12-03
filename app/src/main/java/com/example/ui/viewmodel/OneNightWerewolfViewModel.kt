package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MAX_WEREWOLF_PLAYERS
import com.example.data.model.MIN_WEREWOLF_PLAYERS
import com.example.data.model.WEREWOLF_CENTER_CARD_COUNT
import com.example.data.model.WEREWOLF_NIGHT_BUFFER_SECONDS
import com.example.data.model.WerewolfDeckCounts
import com.example.data.model.WerewolfPhase
import com.example.data.model.WerewolfPlayer
import com.example.data.model.WerewolfResultSummary
import com.example.data.model.WerewolfRole
import com.example.data.model.applyDrunkSwap
import com.example.data.model.applyRobberSwap
import com.example.data.model.applyTroublemakerSwap
import com.example.data.model.dealWerewolfGame
import com.example.data.model.evaluateWerewolfGameResult
import com.example.data.model.recommendedWerewolfCounts
import com.example.data.model.validateWerewolfSetup
import com.example.data.repository.GameRepository
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OneNightWerewolfSetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val deckCounts: WerewolfDeckCounts = WerewolfDeckCounts(recommendedWerewolfCounts(MIN_WEREWOLF_PLAYERS)),
    val hasCustomDeck: Boolean = false,
    val nightActionSeconds: Int = 8,
    val dayDiscussionSecondsOption: Int = 300,
    val isMuted: Boolean = false,
    val inputError: String? = null
) {
    val requiredDeckCards: Int
        get() = if (circlePlayers.isEmpty()) 0 else circlePlayers.size + WEREWOLF_CENTER_CARD_COUNT

    val validationError: String?
        get() = validateWerewolfSetup(circlePlayers.size, deckCounts)
}

data class OneNightWerewolfRoundState(
    val phase: WerewolfPhase = WerewolfPhase.SETUP,
    val players: List<WerewolfPlayer> = emptyList(),
    val centerCards: List<WerewolfRole> = emptyList(),
    val startingDeckCounts: WerewolfDeckCounts = WerewolfDeckCounts(),
    val nightQueue: List<WerewolfRole> = emptyList(),
    val currentNightQueueIndex: Int = 0,
    val currentNightRole: WerewolfRole? = null,
    val nightCountdownSeconds: Int = 0,
    val nightActionTotalSeconds: Int = 8,
    val nightBufferMessage: String = "",
    val isMuted: Boolean = false,
    val revealPlayerIndex: Int = 0,
    // Night interactive turn state
    val loneWolfCenterIndex: Int? = null,
    val seerRevealedPlayerId: String? = null,
    val seerRevealedCenterIndices: List<Int> = emptyList(),
    val robberTargetPlayerId: String? = null,
    val robberNewRole: WerewolfRole? = null,
    val troublemakerSelectedIds: List<String> = emptyList(),
    val troublemakerConfirmed: Boolean = false,
    val drunkSwappedCenterIndex: Int? = null,
    // Day & voting state
    val dayTotalSeconds: Int = 300,
    val dayRemainingSeconds: Int = 300,
    val isDayTimerRunning: Boolean = false,
    val showRoleReference: Boolean = false,
    val voterIndex: Int = 0,
    val selectedVoteTargetId: String? = null,
    val votesByVoterId: Map<String, String> = emptyMap(),
    val resultSummary: WerewolfResultSummary? = null
) {
    val currentRevealPlayer: WerewolfPlayer?
        get() = players.getOrNull(revealPlayerIndex)

    val currentVoter: WerewolfPlayer?
        get() = players.getOrNull(voterIndex)
}

class OneNightWerewolfViewModel(
    private val application: Application,
    private val repository: GameRepository
) : ViewModel() {

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(OneNightWerewolfSetupUiState())
    val setupState: StateFlow<OneNightWerewolfSetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(OneNightWerewolfRoundState())
    val roundState: StateFlow<OneNightWerewolfRoundState> = _roundState.asStateFlow()

    private var nightJob: Job? = null
    private var dayTimerJob: Job? = null

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    init {
        viewModelScope.launch {
            repository.recentPlayerNames.collect { names ->
                _recentPlayers.value = names
            }
        }
        try {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.setSpeechRate(0.95f)
                    ttsReady = true
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun speak(text: String) {
        if (text.isBlank()) return
        if (_roundState.value.isMuted) return
        if (!ttsReady) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "onuw_${System.nanoTime()}")
        } catch (_: Exception) {
            // Ignore TTS hardware quirks on headless/emulator audio
        }
    }

    private fun stopSpeech() {
        try {
            tts?.stop()
        } catch (_: Exception) {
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
            if (state.circlePlayers.size >= MAX_WEREWOLF_PLAYERS) {
                return@update state.copy(
                    inputError = "Maximum $MAX_WEREWOLF_PLAYERS players allowed."
                )
            }
            if (state.circlePlayers.any { it.equals(trimmed, ignoreCase = true) }) {
                return@update state.copy(inputError = "$trimmed is already in the circle.")
            }
            val updatedPlayers = state.circlePlayers + trimmed
            val nextDeck = if (!state.hasCustomDeck) {
                WerewolfDeckCounts(recommendedWerewolfCounts(updatedPlayers.size))
            } else {
                state.deckCounts
            }
            state.copy(
                circlePlayers = updatedPlayers,
                playerNameInput = if (clearInput) "" else state.playerNameInput,
                deckCounts = nextDeck,
                inputError = null
            )
        }
    }

    fun loadRecentCircleIfEmpty(names: List<String>) {
        if (names.isEmpty()) return
        _setupState.update { state ->
            val existingLower = state.circlePlayers.map { it.lowercase() }.toMutableSet()
            val merged = state.circlePlayers.toMutableList()
            names.forEach { candidate ->
                val clean = candidate.trim()
                if (clean.isNotEmpty() && merged.size < MAX_WEREWOLF_PLAYERS && existingLower.add(clean.lowercase())) {
                    merged.add(clean)
                }
            }
            val nextDeck = if (!state.hasCustomDeck) {
                WerewolfDeckCounts(recommendedWerewolfCounts(merged.size))
            } else {
                state.deckCounts
            }
            state.copy(circlePlayers = merged, deckCounts = nextDeck, inputError = null)
        }
    }

    fun removePlayerAt(index: Int) {
        _setupState.update { state ->
            if (index !in state.circlePlayers.indices) return@update state
            val updated = state.circlePlayers.toMutableList().apply { removeAt(index) }
            val nextDeck = if (!state.hasCustomDeck) {
                WerewolfDeckCounts(recommendedWerewolfCounts(updated.size))
            } else {
                state.deckCounts
            }
            state.copy(circlePlayers = updated, deckCounts = nextDeck, inputError = null)
        }
    }

    fun movePlayerUp(index: Int) {
        _setupState.update { state ->
            if (index <= 0 || index >= state.circlePlayers.size) return@update state
            val updated = state.circlePlayers.toMutableList()
            val moved = updated.removeAt(index)
            updated.add(index - 1, moved)
            state.copy(circlePlayers = updated)
        }
    }

    fun movePlayerDown(index: Int) {
        _setupState.update { state ->
            if (index < 0 || index >= state.circlePlayers.lastIndex) return@update state
            val updated = state.circlePlayers.toMutableList()
            val moved = updated.removeAt(index)
            updated.add(index + 1, moved)
            state.copy(circlePlayers = updated)
        }
    }

    fun clearPlayers() {
        _setupState.update {
            it.copy(
                circlePlayers = emptyList(),
                deckCounts = WerewolfDeckCounts(recommendedWerewolfCounts(MIN_WEREWOLF_PLAYERS)),
                hasCustomDeck = false,
                inputError = null
            )
        }
    }

    fun setRoleCount(role: WerewolfRole, count: Int) {
        _setupState.update { state ->
            state.copy(
                deckCounts = state.deckCounts.withRoleCount(role, count),
                hasCustomDeck = true
            )
        }
    }

    fun toggleSingleRole(role: WerewolfRole) {
        _setupState.update { state ->
            val current = state.deckCounts.countOf(role)
            val next = if (current > 0) 0 else 1
            state.copy(
                deckCounts = state.deckCounts.withRoleCount(role, next),
                hasCustomDeck = true
            )
        }
    }

    fun applyRecommendedPreset() {
        _setupState.update { state ->
            state.copy(
                deckCounts = WerewolfDeckCounts(recommendedWerewolfCounts(state.circlePlayers.size)),
                hasCustomDeck = false
            )
        }
    }

    fun setNightActionSeconds(seconds: Int) {
        _setupState.update { it.copy(nightActionSeconds = seconds) }
    }

    fun setDayDiscussionSeconds(seconds: Int) {
        _setupState.update { it.copy(dayDiscussionSecondsOption = seconds) }
    }

    fun toggleMute() {
        _setupState.update { it.copy(isMuted = !it.isMuted) }
        _roundState.update { current ->
            val nextMuted = !current.isMuted
            if (nextMuted) stopSpeech()
            current.copy(isMuted = nextMuted)
        }
    }

    // ==================== GAME FLOW ====================

    fun startGame(): Boolean {
        val setup = _setupState.value
        val error = setup.validationError
        if (error != null) {
            _setupState.update { it.copy(inputError = error) }
            return false
        }

        val deal = dealWerewolfGame(setup.circlePlayers, setup.deckCounts)
        viewModelScope.launch {
            repository.recordRecentPlayers(setup.circlePlayers)
        }

        cancelAllTimers()
        _roundState.value = OneNightWerewolfRoundState(
            phase = WerewolfPhase.ROLE_REVEAL_HANDOFF,
            players = deal.players,
            centerCards = deal.centerCards,
            startingDeckCounts = setup.deckCounts,
            nightQueue = setup.deckCounts.canonicalActiveNightQueue(),
            nightActionTotalSeconds = setup.nightActionSeconds,
            dayTotalSeconds = setup.dayDiscussionSecondsOption,
            dayRemainingSeconds = setup.dayDiscussionSecondsOption,
            isMuted = setup.isMuted,
            revealPlayerIndex = 0
        )
        return true
    }

    fun openActivePlayerRoleCard() {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.ROLE_REVEAL_HANDOFF) return@update state
            state.copy(phase = WerewolfPhase.ROLE_REVEAL_CARD)
        }
    }

    fun confirmRoleViewedAndPass() {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.ROLE_REVEAL_CARD) return@update state
            val nextIdx = state.revealPlayerIndex + 1
            if (nextIdx < state.players.size) {
                state.copy(
                    phase = WerewolfPhase.ROLE_REVEAL_HANDOFF,
                    revealPlayerIndex = nextIdx
                )
            } else {
                state.copy(phase = WerewolfPhase.NIGHT_READY)
            }
        }
    }

    fun beginAutomatedNightPhase() {
        nightJob?.cancel()
        dayTimerJob?.cancel()
        val state = _roundState.value
        val queue = state.nightQueue
        val actionDuration = state.nightActionTotalSeconds

        nightJob = viewModelScope.launch {
            if (queue.isEmpty()) {
                _roundState.update {
                    it.copy(
                        phase = WerewolfPhase.NIGHT_BUFFER,
                        nightCountdownSeconds = WEREWOLF_NIGHT_BUFFER_SECONDS,
                        nightBufferMessage = "Everyone close your eyes... Morning is about to break..."
                    )
                }
                speak("Everyone, close your eyes.")
                for (sec in WEREWOLF_NIGHT_BUFFER_SECONDS downTo 1) {
                    _roundState.update { it.copy(nightCountdownSeconds = sec) }
                    delay(1000L)
                }
                enterDayPhaseFromNight()
                return@launch
            }

            var prevRole: WerewolfRole? = null
            for ((index, role) in queue.withIndex()) {
                val closeMsg = if (prevRole == null) {
                    "Everyone close your eyes... ${role.displayName} waking up in"
                } else {
                    "${prevRole.displayName}, close your eyes. Everyone keep eyes closed... Next role in"
                }
                val closeSpeech = if (prevRole == null) {
                    "Everyone, close your eyes."
                } else {
                    "${prevRole.displayName}, close your eyes. Everyone keep your eyes closed."
                }

                _roundState.update {
                    it.copy(
                        phase = WerewolfPhase.NIGHT_BUFFER,
                        currentNightQueueIndex = index,
                        currentNightRole = role,
                        nightBufferMessage = closeMsg,
                        nightCountdownSeconds = WEREWOLF_NIGHT_BUFFER_SECONDS
                    )
                }
                speak(closeSpeech)
                for (sec in WEREWOLF_NIGHT_BUFFER_SECONDS downTo 1) {
                    _roundState.update { it.copy(nightCountdownSeconds = sec) }
                    delay(1000L)
                }

                // Active Role Turn
                _roundState.update {
                    it.copy(
                        phase = WerewolfPhase.NIGHT_ROLE_ACTIVE,
                        currentNightQueueIndex = index,
                        currentNightRole = role,
                        nightCountdownSeconds = actionDuration
                    )
                }
                speak(role.nightPrompt)
                for (sec in actionDuration downTo 1) {
                    _roundState.update { it.copy(nightCountdownSeconds = sec) }
                    delay(1000L)
                }
                prevRole = role
            }

            // Final eye-close buffer before everyone wakes up
            val finalRoleName = prevRole?.displayName ?: "Everyone"
            _roundState.update {
                it.copy(
                    phase = WerewolfPhase.NIGHT_BUFFER,
                    currentNightRole = null,
                    nightBufferMessage = "$finalRoleName, close your eyes. Waking the village in",
                    nightCountdownSeconds = WEREWOLF_NIGHT_BUFFER_SECONDS
                )
            }
            speak("$finalRoleName, close your eyes. Everyone keep your eyes closed.")
            for (sec in WEREWOLF_NIGHT_BUFFER_SECONDS downTo 1) {
                _roundState.update { it.copy(nightCountdownSeconds = sec) }
                delay(1000L)
            }

            enterDayPhaseFromNight()
        }
    }

    private fun enterDayPhaseFromNight() {
        speak("Everyone wake up!")
        _roundState.update {
            it.copy(
                phase = WerewolfPhase.DAY_DISCUSSION,
                currentNightRole = null,
                dayRemainingSeconds = it.dayTotalSeconds,
                isDayTimerRunning = it.dayTotalSeconds > 0,
                showRoleReference = false
            )
        }
        if (_roundState.value.dayTotalSeconds > 0) {
            startDayTimerLoop()
        }
    }

    // ==================== NIGHT INTERACTIVE ACTIONS ====================

    fun loneWolfPeekCenter(centerIndex: Int) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.WEREWOLF) {
                return@update state
            }
            if (state.loneWolfCenterIndex != null || centerIndex !in state.centerCards.indices) {
                return@update state
            }
            val playerWolvesCount = state.players.count { it.initialRole == WerewolfRole.WEREWOLF }
            if (playerWolvesCount != 1) return@update state
            state.copy(loneWolfCenterIndex = centerIndex)
        }
    }

    fun seerInspectPlayer(targetPlayerId: String) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.SEER) {
                return@update state
            }
            if (state.seerRevealedPlayerId != null || state.seerRevealedCenterIndices.isNotEmpty()) {
                return@update state
            }
            val target = state.players.firstOrNull {
                it.id == targetPlayerId && it.initialRole != WerewolfRole.SEER
            } ?: return@update state
            state.copy(seerRevealedPlayerId = target.id)
        }
    }

    fun seerInspectCenterCard(centerIndex: Int) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.SEER) {
                return@update state
            }
            if (state.seerRevealedPlayerId != null) return@update state
            if (state.seerRevealedCenterIndices.size >= 2) return@update state
            if (centerIndex !in state.centerCards.indices || centerIndex in state.seerRevealedCenterIndices) {
                return@update state
            }
            state.copy(seerRevealedCenterIndices = state.seerRevealedCenterIndices + centerIndex)
        }
    }

    fun robberSwapWithPlayer(targetPlayerId: String) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.ROBBER) {
                return@update state
            }
            if (state.robberTargetPlayerId != null) return@update state
            val robber = state.players.firstOrNull { it.initialRole == WerewolfRole.ROBBER }
                ?: return@update state
            if (targetPlayerId == robber.id) return@update state
            val (updatedPlayers, newRole) = applyRobberSwap(state.players, robber.id, targetPlayerId)
            if (newRole == null) return@update state
            state.copy(
                players = updatedPlayers,
                robberTargetPlayerId = targetPlayerId,
                robberNewRole = newRole
            )
        }
    }

    fun troublemakerTogglePlayer(targetPlayerId: String) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.TROUBLEMAKER) {
                return@update state
            }
            if (state.troublemakerConfirmed) return@update state
            val tm = state.players.firstOrNull { it.initialRole == WerewolfRole.TROUBLEMAKER }
            if (tm != null && tm.id == targetPlayerId) return@update state

            val current = state.troublemakerSelectedIds
            val next = if (targetPlayerId in current) {
                current - targetPlayerId
            } else if (current.size < 2) {
                current + targetPlayerId
            } else {
                current
            }
            state.copy(troublemakerSelectedIds = next)
        }
    }

    fun troublemakerConfirmSwap() {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.TROUBLEMAKER) {
                return@update state
            }
            if (state.troublemakerConfirmed || state.troublemakerSelectedIds.size != 2) {
                return@update state
            }
            val updated = applyTroublemakerSwap(
                players = state.players,
                firstTargetId = state.troublemakerSelectedIds[0],
                secondTargetId = state.troublemakerSelectedIds[1]
            )
            state.copy(
                players = updated,
                troublemakerConfirmed = true
            )
        }
    }

    fun drunkSwapWithCenter(centerIndex: Int) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_ROLE_ACTIVE || state.currentNightRole != WerewolfRole.DRUNK) {
                return@update state
            }
            if (state.drunkSwappedCenterIndex != null || centerIndex !in state.centerCards.indices) {
                return@update state
            }
            val drunk = state.players.firstOrNull { it.initialRole == WerewolfRole.DRUNK }
                ?: return@update state
            val (updatedPlayers, updatedCenter) = applyDrunkSwap(
                players = state.players,
                centerCards = state.centerCards,
                drunkPlayerId = drunk.id,
                centerIndex = centerIndex
            )
            state.copy(
                players = updatedPlayers,
                centerCards = updatedCenter,
                drunkSwappedCenterIndex = centerIndex
            )
        }
    }

    // ==================== DAY & VOTING ACTIONS ====================

    fun toggleRoleReferenceDrawer() {
        _roundState.update { it.copy(showRoleReference = !it.showRoleReference) }
    }

    fun toggleDayTimerRunning() {
        val current = _roundState.value
        if (current.dayTotalSeconds <= 0) return
        if (current.isDayTimerRunning) {
            dayTimerJob?.cancel()
            dayTimerJob = null
            _roundState.update { it.copy(isDayTimerRunning = false) }
        } else {
            if (current.dayRemainingSeconds <= 0) {
                _roundState.update { it.copy(dayRemainingSeconds = it.dayTotalSeconds) }
            }
            _roundState.update { it.copy(isDayTimerRunning = true) }
            startDayTimerLoop()
        }
    }

    fun resetDayTimer() {
        dayTimerJob?.cancel()
        dayTimerJob = null
        _roundState.update {
            it.copy(
                dayRemainingSeconds = it.dayTotalSeconds,
                isDayTimerRunning = false
            )
        }
    }

    private fun startDayTimerLoop() {
        dayTimerJob?.cancel()
        dayTimerJob = viewModelScope.launch {
            while (_roundState.value.isDayTimerRunning && _roundState.value.dayRemainingSeconds > 0) {
                delay(1000L)
                _roundState.update { state ->
                    val next = (state.dayRemainingSeconds - 1).coerceAtLeast(0)
                    state.copy(
                        dayRemainingSeconds = next,
                        isDayTimerRunning = next > 0 && state.isDayTimerRunning
                    )
                }
            }
        }
    }

    fun beginVotingPhase() {
        dayTimerJob?.cancel()
        dayTimerJob = null
        _roundState.update {
            it.copy(
                phase = WerewolfPhase.VOTE_HANDOFF,
                isDayTimerRunning = false,
                showRoleReference = false,
                voterIndex = 0,
                selectedVoteTargetId = null,
                votesByVoterId = emptyMap()
            )
        }
    }

    fun openVotePicker() {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.VOTE_HANDOFF) return@update state
            state.copy(
                phase = WerewolfPhase.VOTE_PICK,
                selectedVoteTargetId = null
            )
        }
    }

    fun selectVoteTarget(targetPlayerId: String) {
        _roundState.update { state ->
            val voter = state.currentVoter ?: return@update state
            if (voter.id == targetPlayerId) return@update state
            state.copy(selectedVoteTargetId = targetPlayerId)
        }
    }

    fun lockInCurrentPlayerVote() {
        _roundState.update { state ->
            val voter = state.currentVoter ?: return@update state
            val targetId = state.selectedVoteTargetId ?: return@update state
            if (targetId == voter.id) return@update state

            val nextVotes = state.votesByVoterId + (voter.id to targetId)
            val nextVoterIdx = state.voterIndex + 1
            if (nextVoterIdx < state.players.size) {
                state.copy(
                    phase = WerewolfPhase.VOTE_HANDOFF,
                    voterIndex = nextVoterIdx,
                    selectedVoteTargetId = null,
                    votesByVoterId = nextVotes
                )
            } else {
                val summary = evaluateWerewolfGameResult(state.players, nextVotes)
                state.copy(
                    phase = WerewolfPhase.RESULTS,
                    votesByVoterId = nextVotes,
                    selectedVoteTargetId = null,
                    resultSummary = summary
                )
            }
        }
    }

    fun playAgainSamePlayers() {
        startGame()
    }

    fun resetToSetup() {
        cancelAllTimers()
        _roundState.value = OneNightWerewolfRoundState(isMuted = _setupState.value.isMuted)
    }

    private fun cancelAllTimers() {
        nightJob?.cancel()
        nightJob = null
        dayTimerJob?.cancel()
        dayTimerJob = null
        stopSpeech()
    }

    override fun onCleared() {
        super.onCleared()
        cancelAllTimers()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    class Factory(
        private val application: Application,
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OneNightWerewolfViewModel(application, repository) as T
        }
    }
}
