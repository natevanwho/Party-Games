package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceHostEngineState
import com.example.audio.WerewolfVoiceHost
import com.example.data.model.MAX_WEREWOLF_PLAYERS
import com.example.data.model.MIN_WEREWOLF_PLAYERS
import com.example.data.model.WEREWOLF_CENTER_CARD_COUNT
import com.example.data.model.WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS
import com.example.data.model.WerewolfDeckCounts
import com.example.data.model.WerewolfNightStage
import com.example.data.model.WerewolfPhase
import com.example.data.model.WerewolfPlayer
import com.example.data.model.WerewolfResultSummary
import com.example.data.model.WerewolfRole
import com.example.data.model.dealWerewolfGame
import com.example.data.model.evaluateWerewolfGameResult
import com.example.data.model.recommendedWerewolfCounts
import com.example.data.model.resolveCanonicalNightSwaps
import com.example.data.model.validateWerewolfSetup
import com.example.data.repository.GameRepository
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
    val cuePauseSeconds: Int = WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS,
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
    val cuePauseSeconds: Int = WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS,
    val nightStage: WerewolfNightStage = WerewolfNightStage.PASS_ONE_ACTIONS,
    val nightPassPlayerIndex: Int = 0,
    val isSpeakingCue: Boolean = false,
    val cuePauseRemainingSeconds: Int = 0,
    val activeCueCaption: String = "",
    val voiceEngineState: VoiceHostEngineState = VoiceHostEngineState.GEMINI_CHARON,
    val voiceNotice: String? = null,
    val isMuted: Boolean = false,
    val revealPlayerIndex: Int = 0,
    // Pass-around Night recorded actions & decoy tracking
    val loneWolfCenterIndex: Int? = null,
    val seerRevealedPlayerId: String? = null,
    val seerRevealedCenterIndices: List<Int> = emptyList(),
    val robberTargetPlayerId: String? = null,
    val robberNewRole: WerewolfRole? = null,
    val robberSkippedSwap: Boolean = false,
    val troublemakerSelectedIds: List<String> = emptyList(),
    val troublemakerConfirmed: Boolean = false,
    val troublemakerSkippedSwap: Boolean = false,
    val drunkSwappedCenterIndex: Int? = null,
    val decoyTappedIndices: List<Int> = emptyList(),
    // Day & voting state
    val dayTotalSeconds: Int = 300,
    val dayRemainingSeconds: Int = 300,
    val isDayTimerRunning: Boolean = false,
    val showRoleReference: Boolean = false,
    val voterIndex: Int = 0,
    val selectedVoteTargetId: String? = null,
    val votesByVoterId: Map<String, String> = emptyMap(),
    val resultSummary: WerewolfResultSummary? = null,
    val skippedRevealPlayerIds: Set<String> = emptySet(),
    val skippedNightPlayerIds: Set<String> = emptySet(),
    val skippedVoterIds: Set<String> = emptySet()
) {
    val currentRevealPlayer: WerewolfPlayer?
        get() = players.getOrNull(revealPlayerIndex)

    val currentNightPlayer: WerewolfPlayer?
        get() = players.getOrNull(nightPassPlayerIndex)

    val currentVoter: WerewolfPlayer?
        get() = players.getOrNull(voterIndex)

    val hasInsomniacInDeck: Boolean
        get() = startingDeckCounts.countOf(WerewolfRole.INSOMNIAC) > 0

    val isCurrentNightTurnCompleted: Boolean
        get() {
            val active = currentNightPlayer ?: return false
            if (nightStage == WerewolfNightStage.MORNING_CHECK) return true
            return when (active.initialRole) {
                WerewolfRole.WEREWOLF -> {
                    val wolvesCount = players.count { it.initialRole == WerewolfRole.WEREWOLF }
                    if (wolvesCount == 1) loneWolfCenterIndex != null else true
                }
                WerewolfRole.MINION -> true
                WerewolfRole.SEER -> seerRevealedPlayerId != null || seerRevealedCenterIndices.size >= 2
                WerewolfRole.ROBBER -> robberTargetPlayerId != null || robberSkippedSwap
                WerewolfRole.TROUBLEMAKER -> troublemakerConfirmed || troublemakerSkippedSwap
                WerewolfRole.DRUNK -> drunkSwappedCenterIndex != null
                WerewolfRole.INSOMNIAC,
                WerewolfRole.VILLAGER,
                WerewolfRole.TANNER,
                WerewolfRole.HUNTER -> decoyTappedIndices.size >= 2
            }
        }
}

class OneNightWerewolfViewModel(
    private val application: Application,
    private val repository: GameRepository
) : ViewModel() {

    private companion object {
        const val CUE_NIGHT_INTRO =
            "Night falls on the village. Keep your eyes down and pass the device around the circle for your secret night turns."
        const val CUE_MORNING_INTRO =
            "Night swaps are complete. Pass the device around the circle once more for final morning checks."
        const val CUE_DAWN_WAKE =
            "Dawn breaks over the village. Everyone, wake up!"
        const val CUE_VOTE_START =
            "Discussion is over. Cast your secret votes around the circle."
    }

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(OneNightWerewolfSetupUiState())
    val setupState: StateFlow<OneNightWerewolfSetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(OneNightWerewolfRoundState())
    val roundState: StateFlow<OneNightWerewolfRoundState> = _roundState.asStateFlow()

    private val voiceHost = WerewolfVoiceHost(application)

    private var cueJob: Job? = null
    private var handoffSpeechJob: Job? = null
    private var prewarmJob: Job? = null
    private var dayTimerJob: Job? = null
    private var pendingCueContinuation: (() -> Unit)? = null

    init {
        viewModelScope.launch {
            repository.recentPlayerNames.collect { names ->
                _recentPlayers.value = names
            }
        }
        viewModelScope.launch {
            voiceHost.engineState.collect { engine ->
                _roundState.update { it.copy(voiceEngineState = engine) }
            }
        }
        viewModelScope.launch {
            voiceHost.lastErrorMessage.collect { notice ->
                _roundState.update { it.copy(voiceNotice = notice) }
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

    fun setCuePauseSeconds(seconds: Int) {
        _setupState.update { it.copy(cuePauseSeconds = seconds) }
    }

    fun setDayDiscussionSeconds(seconds: Int) {
        _setupState.update { it.copy(dayDiscussionSecondsOption = seconds) }
    }

    fun toggleMute() {
        _setupState.update { it.copy(isMuted = !it.isMuted) }
        _roundState.update { current ->
            val nextMuted = !current.isMuted
            if (nextMuted) {
                handoffSpeechJob?.cancel()
                voiceHost.stop()
            }
            current.copy(isMuted = nextMuted, isSpeakingCue = false)
        }
    }

    // ==================== GAME FLOW & PASS-AROUND NIGHT ====================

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

        cancelAllAudioAndTimers()
        _roundState.value = OneNightWerewolfRoundState(
            phase = WerewolfPhase.ROLE_REVEAL_HANDOFF,
            players = deal.players,
            centerCards = deal.centerCards,
            startingDeckCounts = setup.deckCounts,
            nightQueue = setup.deckCounts.canonicalActiveNightQueue(),
            cuePauseSeconds = setup.cuePauseSeconds,
            isMuted = setup.isMuted,
            revealPlayerIndex = 0,
            dayTotalSeconds = setup.dayDiscussionSecondsOption,
            dayRemainingSeconds = setup.dayDiscussionSecondsOption,
            voiceEngineState = voiceHost.engineState.value,
            voiceNotice = voiceHost.lastErrorMessage.value
        )

        if (!setup.isMuted) {
            prewarmRoundVoices(deal.players, setup.deckCounts)
        }
        return true
    }

    private fun prewarmRoundVoices(players: List<WerewolfPlayer>, deck: WerewolfDeckCounts) {
        prewarmJob?.cancel()
        prewarmJob = viewModelScope.launch {
            val phrases = buildList {
                add(CUE_NIGHT_INTRO)
                if (deck.countOf(WerewolfRole.INSOMNIAC) > 0) {
                    add(CUE_MORNING_INTRO)
                }
                add(CUE_DAWN_WAKE)
                add(CUE_VOTE_START)
                players.forEach { add("Pass the device to ${it.name}.") }
            }
            voiceHost.prewarmPhrases(phrases)
        }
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

    fun skipRevealPlayer() {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.ROLE_REVEAL_HANDOFF && state.phase != WerewolfPhase.ROLE_REVEAL_CARD) {
                return@update state
            }
            val player = state.currentRevealPlayer ?: return@update state
            val updatedSkipped = state.skippedRevealPlayerIds + player.id
            val nextIdx = state.revealPlayerIndex + 1
            if (nextIdx < state.players.size) {
                state.copy(
                    phase = WerewolfPhase.ROLE_REVEAL_HANDOFF,
                    revealPlayerIndex = nextIdx,
                    skippedRevealPlayerIds = updatedSkipped
                )
            } else {
                state.copy(
                    phase = WerewolfPhase.NIGHT_READY,
                    skippedRevealPlayerIds = updatedSkipped
                )
            }
        }
    }

    fun beginPassAroundNightPhase() {
        val pauseSeconds = _roundState.value.cuePauseSeconds
        runCueAndPause(
            phaseDuringCue = WerewolfPhase.NIGHT_INTRO_PAUSE,
            caption = CUE_NIGHT_INTRO,
            spokenText = CUE_NIGHT_INTRO,
            pauseSeconds = pauseSeconds
        ) {
            startNightPass(WerewolfNightStage.PASS_ONE_ACTIONS, playerIndex = 0)
        }
    }

    fun skipCurrentCuePause() {
        val continuation = pendingCueContinuation ?: return
        cueJob?.cancel()
        cueJob = null
        pendingCueContinuation = null
        voiceHost.stop()
        _roundState.update { it.copy(isSpeakingCue = false, cuePauseRemainingSeconds = 0) }
        continuation()
    }

    private fun runCueAndPause(
        phaseDuringCue: WerewolfPhase,
        caption: String,
        spokenText: String,
        pauseSeconds: Int,
        onComplete: () -> Unit
    ) {
        cueJob?.cancel()
        handoffSpeechJob?.cancel()
        voiceHost.stop()
        pendingCueContinuation = onComplete

        val muted = _roundState.value.isMuted
        _roundState.update {
            it.copy(
                phase = phaseDuringCue,
                activeCueCaption = caption,
                isSpeakingCue = !muted,
                cuePauseRemainingSeconds = pauseSeconds
            )
        }

        cueJob = viewModelScope.launch {
            if (!_roundState.value.isMuted) {
                voiceHost.speakAndWait(spokenText, isMuted = false)
            }
            _roundState.update { it.copy(isSpeakingCue = false) }
            for (sec in pauseSeconds downTo 1) {
                _roundState.update { it.copy(cuePauseRemainingSeconds = sec) }
                delay(1000L)
            }
            val done = pendingCueContinuation
            pendingCueContinuation = null
            done?.invoke()
        }
    }

    private fun startNightPass(stage: WerewolfNightStage, playerIndex: Int) {
        val player = _roundState.value.players.getOrNull(playerIndex) ?: return
        _roundState.update {
            it.copy(
                phase = WerewolfPhase.NIGHT_PASS_HANDOFF,
                nightStage = stage,
                nightPassPlayerIndex = playerIndex,
                decoyTappedIndices = emptyList(),
                isSpeakingCue = false,
                cuePauseRemainingSeconds = 0
            )
        }
        announceHandoffIfUnmuted("Pass the device to ${player.name}.")
    }

    private fun announceHandoffIfUnmuted(text: String) {
        handoffSpeechJob?.cancel()
        if (_roundState.value.isMuted) return
        handoffSpeechJob = viewModelScope.launch {
            voiceHost.speakAndWait(text, isMuted = false)
        }
    }

    fun openActiveNightTurn() {
        handoffSpeechJob?.cancel()
        voiceHost.stop()
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_PASS_HANDOFF) return@update state
            state.copy(
                phase = WerewolfPhase.NIGHT_PASS_TURN,
                decoyTappedIndices = emptyList()
            )
        }
    }

    fun confirmNightTurnAndPass() {
        val state = _roundState.value
        if (state.phase != WerewolfPhase.NIGHT_PASS_TURN || !state.isCurrentNightTurnCompleted) return
        advanceNightTurnAfterCurrent(state)
    }

    fun skipNightTurnPlayer() {
        val state = _roundState.value
        if (state.phase != WerewolfPhase.NIGHT_PASS_HANDOFF && state.phase != WerewolfPhase.NIGHT_PASS_TURN) return
        val player = state.currentNightPlayer ?: return
        handoffSpeechJob?.cancel()
        voiceHost.stop()
        val updatedState = state.copy(
            skippedNightPlayerIds = state.skippedNightPlayerIds + player.id,
            decoyTappedIndices = emptyList()
        )
        _roundState.value = updatedState
        advanceNightTurnAfterCurrent(updatedState)
    }

    private fun advanceNightTurnAfterCurrent(state: OneNightWerewolfRoundState) {
        val nextIdx = state.nightPassPlayerIndex + 1
        if (nextIdx < state.players.size) {
            startNightPass(state.nightStage, nextIdx)
            return
        }

        if (state.nightStage == WerewolfNightStage.PASS_ONE_ACTIONS) {
            val resolved = resolveCanonicalNightSwaps(
                players = state.players,
                centerCards = state.centerCards,
                robberTargetPlayerId = state.robberTargetPlayerId,
                troublemakerSelectedIds = state.troublemakerSelectedIds,
                drunkCenterIndex = state.drunkSwappedCenterIndex
            )
            _roundState.update {
                it.copy(
                    players = resolved.players,
                    centerCards = resolved.centerCards
                )
            }

            if (state.hasInsomniacInDeck) {
                runCueAndPause(
                    phaseDuringCue = WerewolfPhase.NIGHT_MORNING_INTRO,
                    caption = CUE_MORNING_INTRO,
                    spokenText = CUE_MORNING_INTRO,
                    pauseSeconds = state.cuePauseSeconds
                ) {
                    startNightPass(WerewolfNightStage.MORNING_CHECK, playerIndex = 0)
                }
            } else {
                triggerDawnAndOpenDay()
            }
        } else {
            triggerDawnAndOpenDay()
        }
    }

    private fun triggerDawnAndOpenDay() {
        val pauseSeconds = _roundState.value.cuePauseSeconds
        runCueAndPause(
            phaseDuringCue = WerewolfPhase.NIGHT_DAWN_PAUSE,
            caption = CUE_DAWN_WAKE,
            spokenText = CUE_DAWN_WAKE,
            pauseSeconds = pauseSeconds
        ) {
            enterDayPhaseFromNight()
        }
    }

    private fun enterDayPhaseFromNight() {
        _roundState.update {
            it.copy(
                phase = WerewolfPhase.DAY_DISCUSSION,
                isSpeakingCue = false,
                cuePauseRemainingSeconds = 0,
                dayRemainingSeconds = it.dayTotalSeconds,
                isDayTimerRunning = it.dayTotalSeconds > 0,
                showRoleReference = false
            )
        }
        if (_roundState.value.dayTotalSeconds > 0) {
            startDayTimerLoop()
        }
    }

    // ==================== PASS-AROUND NIGHT ACTIONS & DECOYS ====================

    fun toggleDecoySeal(sealIndex: Int) {
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN || state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS) {
                return@update state
            }
            if (sealIndex !in 0..2) return@update state
            val current = state.decoyTappedIndices
            val next = if (sealIndex in current) {
                current - sealIndex
            } else if (current.size < 2) {
                current + sealIndex
            } else {
                current
            }
            state.copy(decoyTappedIndices = next)
        }
    }

    fun loneWolfPeekCenter(centerIndex: Int) {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.WEREWOLF
            ) {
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
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.SEER
            ) {
                return@update state
            }
            if (state.seerRevealedPlayerId != null || state.seerRevealedCenterIndices.isNotEmpty()) {
                return@update state
            }
            val target = state.players.firstOrNull {
                it.id == targetPlayerId && it.id != active.id
            } ?: return@update state
            state.copy(seerRevealedPlayerId = target.id)
        }
    }

    fun seerInspectCenterCard(centerIndex: Int) {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.SEER
            ) {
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
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.ROBBER
            ) {
                return@update state
            }
            if (state.robberTargetPlayerId != null || state.robberSkippedSwap) return@update state
            val target = state.players.firstOrNull { it.id == targetPlayerId && it.id != active.id }
                ?: return@update state
            // In canonical ONUW (#1-#3 never swap), at Robber #4 the target holds their initialRole.
            state.copy(
                robberTargetPlayerId = target.id,
                robberNewRole = target.initialRole
            )
        }
    }

    fun robberSkipSwap() {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                active.initialRole != WerewolfRole.ROBBER ||
                state.robberTargetPlayerId != null
            ) {
                return@update state
            }
            state.copy(robberSkippedSwap = true)
        }
    }

    fun troublemakerTogglePlayer(targetPlayerId: String) {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.TROUBLEMAKER
            ) {
                return@update state
            }
            if (state.troublemakerConfirmed || state.troublemakerSkippedSwap) return@update state
            if (targetPlayerId == active.id) return@update state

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
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.TROUBLEMAKER
            ) {
                return@update state
            }
            if (state.troublemakerConfirmed || state.troublemakerSelectedIds.size != 2) {
                return@update state
            }
            state.copy(troublemakerConfirmed = true)
        }
    }

    fun troublemakerSkipSwap() {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                active.initialRole != WerewolfRole.TROUBLEMAKER ||
                state.troublemakerConfirmed
            ) {
                return@update state
            }
            state.copy(troublemakerSelectedIds = emptyList(), troublemakerSkippedSwap = true)
        }
    }

    fun drunkSwapWithCenter(centerIndex: Int) {
        _roundState.update { state ->
            val active = state.currentNightPlayer ?: return@update state
            if (state.phase != WerewolfPhase.NIGHT_PASS_TURN ||
                state.nightStage != WerewolfNightStage.PASS_ONE_ACTIONS ||
                active.initialRole != WerewolfRole.DRUNK
            ) {
                return@update state
            }
            if (state.drunkSwappedCenterIndex != null || centerIndex !in state.centerCards.indices) {
                return@update state
            }
            state.copy(drunkSwappedCenterIndex = centerIndex)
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
        announceHandoffIfUnmuted(CUE_VOTE_START)
    }

    fun openVotePicker() {
        handoffSpeechJob?.cancel()
        voiceHost.stop()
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

    fun skipVoter() {
        handoffSpeechJob?.cancel()
        voiceHost.stop()
        _roundState.update { state ->
            if (state.phase != WerewolfPhase.VOTE_HANDOFF && state.phase != WerewolfPhase.VOTE_PICK) {
                return@update state
            }
            val voter = state.currentVoter ?: return@update state
            val nextVotes = state.votesByVoterId - voter.id
            val nextSkipped = state.skippedVoterIds + voter.id
            val nextVoterIdx = state.voterIndex + 1
            if (nextVoterIdx < state.players.size) {
                state.copy(
                    phase = WerewolfPhase.VOTE_HANDOFF,
                    voterIndex = nextVoterIdx,
                    selectedVoteTargetId = null,
                    votesByVoterId = nextVotes,
                    skippedVoterIds = nextSkipped
                )
            } else {
                val summary = evaluateWerewolfGameResult(state.players, nextVotes)
                state.copy(
                    phase = WerewolfPhase.RESULTS,
                    votesByVoterId = nextVotes,
                    selectedVoteTargetId = null,
                    skippedVoterIds = nextSkipped,
                    resultSummary = summary
                )
            }
        }
    }

    fun playAgainSamePlayers() {
        startGame()
    }

    fun resetToSetup() {
        cancelAllAudioAndTimers()
        _roundState.value = OneNightWerewolfRoundState(
            isMuted = _setupState.value.isMuted,
            cuePauseSeconds = _setupState.value.cuePauseSeconds,
            voiceEngineState = voiceHost.engineState.value,
            voiceNotice = voiceHost.lastErrorMessage.value
        )
    }

    private fun cancelAllAudioAndTimers() {
        cueJob?.cancel()
        cueJob = null
        pendingCueContinuation = null
        handoffSpeechJob?.cancel()
        handoffSpeechJob = null
        prewarmJob?.cancel()
        prewarmJob = null
        dayTimerJob?.cancel()
        dayTimerJob = null
        voiceHost.stop()
    }

    override fun onCleared() {
        super.onCleared()
        cancelAllAudioAndTimers()
        voiceHost.release()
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
