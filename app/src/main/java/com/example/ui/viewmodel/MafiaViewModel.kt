package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MafiaEliminationReason
import com.example.data.model.MafiaFaction
import com.example.data.model.MafiaPhase
import com.example.data.model.MafiaPlayer
import com.example.data.model.MafiaRole
import com.example.data.model.MafiaRoleConfig
import com.example.data.model.MafiaWinner
import com.example.data.model.dealMafiaPlayers
import com.example.data.model.evaluateMafiaWinner
import com.example.data.model.maxAllowedMafiaCount
import com.example.data.model.recommendedMafiaCount
import com.example.data.model.resolveMafiaNight
import com.example.data.model.validateMafiaRoleConfig
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MafiaSetupUiState(
    val circlePlayers: List<String> = emptyList(),
    val playerNameInput: String = "",
    val moderatorName: String = "",
    val mafiaCount: Int = 1,
    val hasCustomMafiaCount: Boolean = false,
    val includeDoctor: Boolean = true,
    val includeDetective: Boolean = true,
    val includeGodfather: Boolean = false,
    val includeJester: Boolean = false,
    val includeMayor: Boolean = false,
    val discussionSecondsOption: Int = 180,
    val inputError: String? = null
) {
    fun toRoleConfig(): MafiaRoleConfig = MafiaRoleConfig(
        mafiaCount = mafiaCount,
        includeDoctor = includeDoctor,
        includeDetective = includeDetective,
        includeGodfather = includeGodfather,
        includeJester = includeJester,
        includeMayor = includeMayor
    )

    val configValidationError: String?
        get() = validateMafiaRoleConfig(circlePlayers.size, toRoleConfig())

    val villagerCount: Int
        get() {
            val nonVillagers = mafiaCount +
                (if (includeDoctor) 1 else 0) +
                (if (includeDetective) 1 else 0) +
                (if (includeJester) 1 else 0) +
                (if (includeMayor) 1 else 0)
            return (circlePlayers.size - nonVillagers).coerceAtLeast(0)
        }
}

data class MafiaRoundState(
    val phase: MafiaPhase = MafiaPhase.SETUP,
    val roundNumber: Int = 1,
    val moderatorName: String = "",
    val players: List<MafiaPlayer> = emptyList(),
    val lastDoctorSavedPlayerId: String? = null,
    val nightMafiaTargetId: String? = null,
    val nightDoctorSaveId: String? = null,
    val nightDetectiveTargetId: String? = null,
    val nightDetectiveResultIsMafia: Boolean? = null,
    val morningWasSaved: Boolean = false,
    val morningEliminatedPlayer: MafiaPlayer? = null,
    val dayVoteResolved: Boolean = false,
    val dayEliminatedPlayer: MafiaPlayer? = null,
    val dayVoteSkipped: Boolean = false,
    val winner: MafiaWinner? = null,
    val winReason: String = "",
    val eventLog: List<String> = emptyList(),
    val discussionTotalSeconds: Int = 180,
    val discussionRemainingSeconds: Int = 180,
    val isTimerRunning: Boolean = false,
    val showModeratorRoster: Boolean = false,
    val skippedRevealPlayerIds: Set<String> = emptySet()
) {
    val allPlayersViewed: Boolean
        get() = players.isNotEmpty() && players.all { it.hasViewedRole || it.id in skippedRevealPlayerIds }

    val livingPlayers: List<MafiaPlayer>
        get() = players.filter { it.isAlive }

    val hasLivingDoctor: Boolean
        get() = players.any { it.isAlive && it.role == MafiaRole.DOCTOR }

    val hasLivingDetective: Boolean
        get() = players.any { it.isAlive && it.role == MafiaRole.DETECTIVE }

    val livingMafiaCount: Int
        get() = players.count { it.isAlive && it.role.faction == MafiaFaction.MAFIA }

    val livingNonMafiaCount: Int
        get() = players.count { it.isAlive && it.role.faction != MafiaFaction.MAFIA }
}

class MafiaViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _recentPlayers = MutableStateFlow<List<String>>(emptyList())
    val recentPlayers: StateFlow<List<String>> = _recentPlayers.asStateFlow()

    private val _setupState = MutableStateFlow(MafiaSetupUiState())
    val setupState: StateFlow<MafiaSetupUiState> = _setupState.asStateFlow()

    private val _roundState = MutableStateFlow(MafiaRoundState())
    val roundState: StateFlow<MafiaRoundState> = _roundState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.recentPlayerNames.collect { names ->
                _recentPlayers.value = names
            }
        }
    }

    // ==================== SETUP ACTIONS ====================

    fun updatePlayerNameInput(input: String) {
        _setupState.update { it.copy(playerNameInput = input, inputError = null) }
    }

    fun updateModeratorName(name: String) {
        _setupState.update { it.copy(moderatorName = name) }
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
                syncMafiaCountWithPlayers(
                    state.copy(
                        circlePlayers = updated,
                        playerNameInput = if (clearInput) "" else state.playerNameInput,
                        inputError = null
                    )
                )
            }
        }
    }

    fun loadRecentCircleIfEmpty(names: List<String>) {
        if (names.isEmpty()) return
        _setupState.update { state ->
            val existingLower = state.circlePlayers.map { it.lowercase() }.toMutableSet()
            val merged = state.circlePlayers.toMutableList()
            names.forEach { candidate ->
                val clean = candidate.trim()
                if (clean.isNotEmpty() && existingLower.add(clean.lowercase())) {
                    merged.add(clean)
                }
            }
            syncMafiaCountWithPlayers(state.copy(circlePlayers = merged, inputError = null))
        }
    }

    fun removePlayerAt(index: Int) {
        _setupState.update { state ->
            if (index !in state.circlePlayers.indices) return@update state
            val updated = state.circlePlayers.toMutableList().apply { removeAt(index) }
            syncMafiaCountWithPlayers(state.copy(circlePlayers = updated, inputError = null))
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
                mafiaCount = 1,
                hasCustomMafiaCount = false,
                inputError = null
            )
        }
    }

    fun incrementMafiaCount() {
        _setupState.update { state ->
            val maxMafia = maxAllowedMafiaCount(state.circlePlayers.size)
            if (state.mafiaCount < maxMafia) {
                state.copy(mafiaCount = state.mafiaCount + 1, hasCustomMafiaCount = true)
            } else {
                state
            }
        }
    }

    fun decrementMafiaCount() {
        _setupState.update { state ->
            if (state.mafiaCount > 1) {
                state.copy(mafiaCount = state.mafiaCount - 1, hasCustomMafiaCount = true)
            } else {
                state
            }
        }
    }

    fun toggleDoctor(enabled: Boolean) {
        _setupState.update { it.copy(includeDoctor = enabled) }
    }

    fun toggleDetective(enabled: Boolean) {
        _setupState.update { it.copy(includeDetective = enabled) }
    }

    fun toggleGodfather(enabled: Boolean) {
        _setupState.update { it.copy(includeGodfather = enabled) }
    }

    fun toggleJester(enabled: Boolean) {
        _setupState.update { it.copy(includeJester = enabled) }
    }

    fun toggleMayor(enabled: Boolean) {
        _setupState.update { it.copy(includeMayor = enabled) }
    }

    fun setDiscussionTimerOption(seconds: Int) {
        _setupState.update { it.copy(discussionSecondsOption = seconds) }
    }

    private fun syncMafiaCountWithPlayers(state: MafiaSetupUiState): MafiaSetupUiState {
        val count = state.circlePlayers.size
        val maxMafia = maxAllowedMafiaCount(count)
        val resolvedMafia = if (state.hasCustomMafiaCount) {
            state.mafiaCount.coerceIn(1, maxMafia)
        } else {
            recommendedMafiaCount(count).coerceIn(1, maxMafia)
        }
        return state.copy(mafiaCount = resolvedMafia)
    }

    // ==================== GAME FLOW ====================

    fun startRound(): Boolean {
        val setup = _setupState.value
        val validationError = setup.configValidationError
        if (validationError != null) {
            _setupState.update { it.copy(inputError = validationError) }
            return false
        }

        val dealtPlayers = dealMafiaPlayers(
            playerNames = setup.circlePlayers,
            config = setup.toRoleConfig()
        )

        viewModelScope.launch {
            repository.recordRecentPlayers(setup.circlePlayers)
        }

        stopTimer()
        _roundState.value = MafiaRoundState(
            phase = MafiaPhase.PASS_AND_REVEAL,
            roundNumber = 1,
            moderatorName = setup.moderatorName.trim(),
            players = dealtPlayers,
            discussionTotalSeconds = setup.discussionSecondsOption,
            discussionRemainingSeconds = setup.discussionSecondsOption
        )
        return true
    }

    fun markPlayerViewed(playerId: String) {
        _roundState.update { state ->
            state.copy(
                players = state.players.map {
                    if (it.id == playerId) it.copy(hasViewedRole = true) else it
                },
                skippedRevealPlayerIds = state.skippedRevealPlayerIds - playerId
            )
        }
    }

    fun skipRevealPlayer(playerId: String) {
        _roundState.update { state ->
            if (state.players.none { it.id == playerId }) return@update state
            state.copy(skippedRevealPlayerIds = state.skippedRevealPlayerIds + playerId)
        }
    }

    fun getPlayerById(playerId: String): MafiaPlayer? =
        _roundState.value.players.firstOrNull { it.id == playerId }

    fun getMafiaTeammatesFor(player: MafiaPlayer): List<MafiaPlayer> {
        if (player.role.faction != MafiaFaction.MAFIA) return emptyList()
        return _roundState.value.players.filter {
            it.id != player.id && it.role.faction == MafiaFaction.MAFIA
        }
    }

    fun proceedToModeratorHandoff() {
        val current = _roundState.value
        if (!current.allPlayersViewed) return
        _roundState.update {
            it.copy(
                phase = MafiaPhase.MODERATOR_HANDOFF,
                showModeratorRoster = false
            )
        }
    }

    fun beginNightPhase() {
        stopTimer()
        _roundState.update {
            it.copy(
                phase = MafiaPhase.NIGHT_MAFIA,
                nightMafiaTargetId = null,
                nightDoctorSaveId = null,
                nightDetectiveTargetId = null,
                nightDetectiveResultIsMafia = null,
                morningWasSaved = false,
                morningEliminatedPlayer = null,
                dayVoteResolved = false,
                dayEliminatedPlayer = null,
                dayVoteSkipped = false,
                showModeratorRoster = false
            )
        }
    }

    fun toggleModeratorRoster() {
        _roundState.update { it.copy(showModeratorRoster = !it.showModeratorRoster) }
    }

    fun selectMafiaTarget(playerId: String) {
        _roundState.update { state ->
            val validTarget = state.players.any { it.id == playerId && it.isAlive }
            if (!validTarget) return@update state
            val withTarget = state.copy(nightMafiaTargetId = playerId)
            when {
                withTarget.hasLivingDoctor -> withTarget.copy(phase = MafiaPhase.NIGHT_DOCTOR)
                withTarget.hasLivingDetective -> withTarget.copy(phase = MafiaPhase.NIGHT_DETECTIVE)
                else -> resolveIntoMorning(withTarget)
            }
        }
    }

    fun selectDoctorSave(playerId: String) {
        _roundState.update { state ->
            if (playerId == state.lastDoctorSavedPlayerId) return@update state
            val validTarget = state.players.any { it.id == playerId && it.isAlive }
            if (!validTarget) return@update state
            val withSave = state.copy(nightDoctorSaveId = playerId)
            if (withSave.hasLivingDetective) {
                withSave.copy(phase = MafiaPhase.NIGHT_DETECTIVE)
            } else {
                resolveIntoMorning(withSave)
            }
        }
    }

    fun skipDoctorSave() {
        _roundState.update { state ->
            if (state.phase != MafiaPhase.NIGHT_DOCTOR) return@update state
            val withSkip = state.copy(nightDoctorSaveId = null)
            if (withSkip.hasLivingDetective) {
                withSkip.copy(phase = MafiaPhase.NIGHT_DETECTIVE)
            } else {
                resolveIntoMorning(withSkip)
            }
        }
    }

    fun selectDetectiveTarget(playerId: String) {
        _roundState.update { state ->
            val target = state.players.firstOrNull { it.id == playerId && it.isAlive }
                ?: return@update state
            state.copy(
                nightDetectiveTargetId = target.id,
                nightDetectiveResultIsMafia = target.role.detectiveResultIsMafia
            )
        }
    }

    fun skipDetectiveCheck() {
        _roundState.update { state ->
            if (state.phase != MafiaPhase.NIGHT_DETECTIVE) return@update state
            resolveIntoMorning(
                state.copy(
                    nightDetectiveTargetId = null,
                    nightDetectiveResultIsMafia = null
                )
            )
        }
    }

    fun finishDetectiveAndOpenMorning() {
        _roundState.update { state ->
            if (state.nightDetectiveTargetId == null) return@update state
            resolveIntoMorning(state)
        }
    }

    private fun resolveIntoMorning(state: MafiaRoundState): MafiaRoundState {
        val resolution = resolveMafiaNight(
            players = state.players,
            mafiaTargetId = state.nightMafiaTargetId,
            doctorSaveId = state.nightDoctorSaveId,
            roundNumber = state.roundNumber
        )
        val winCheck = evaluateMafiaWinner(resolution.updatedPlayers)
        return state.copy(
            phase = MafiaPhase.MORNING_NEWS,
            players = resolution.updatedPlayers,
            lastDoctorSavedPlayerId = if (state.hasLivingDoctor) state.nightDoctorSaveId else null,
            morningWasSaved = resolution.wasSaved,
            morningEliminatedPlayer = resolution.eliminatedPlayer,
            winner = winCheck?.first,
            winReason = winCheck?.second.orEmpty(),
            eventLog = state.eventLog + resolution.logEntry,
            showModeratorRoster = false
        )
    }

    fun proceedFromMorning() {
        val current = _roundState.value
        if (current.winner != null) {
            stopTimer()
            _roundState.update { it.copy(phase = MafiaPhase.GAME_OVER) }
        } else {
            startDayDiscussion()
        }
    }

    private fun startDayDiscussion() {
        stopTimer()
        _roundState.update {
            it.copy(
                phase = MafiaPhase.DAY_DISCUSSION_VOTE,
                dayVoteResolved = false,
                dayEliminatedPlayer = null,
                dayVoteSkipped = false,
                discussionRemainingSeconds = it.discussionTotalSeconds,
                isTimerRunning = false
            )
        }
    }

    fun toggleTimerRunning() {
        val current = _roundState.value
        if (current.discussionTotalSeconds <= 0) return
        if (current.isTimerRunning) {
            stopTimer()
        } else {
            startTimerLoop()
        }
    }

    fun resetTimer() {
        stopTimer()
        _roundState.update {
            it.copy(
                discussionRemainingSeconds = it.discussionTotalSeconds,
                isTimerRunning = false
            )
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        _roundState.update { state ->
            val startFrom = if (state.discussionRemainingSeconds <= 0) {
                state.discussionTotalSeconds
            } else {
                state.discussionRemainingSeconds
            }
            state.copy(discussionRemainingSeconds = startFrom, isTimerRunning = true)
        }
        timerJob = viewModelScope.launch {
            while (_roundState.value.isTimerRunning && _roundState.value.discussionRemainingSeconds > 0) {
                delay(1000L)
                _roundState.update { state ->
                    val next = (state.discussionRemainingSeconds - 1).coerceAtLeast(0)
                    state.copy(
                        discussionRemainingSeconds = next,
                        isTimerRunning = next > 0 && state.isTimerRunning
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

    fun revealMayor(playerId: String) {
        _roundState.update { state ->
            state.copy(
                players = state.players.map { player ->
                    if (player.id == playerId && player.isAlive && player.role == MafiaRole.MAYOR) {
                        player.copy(isMayorRevealed = true)
                    } else {
                        player
                    }
                }
            )
        }
    }

    fun confirmDayElimination(playerId: String?) {
        stopTimer()
        _roundState.update { state ->
            if (state.dayVoteResolved) return@update state
            if (playerId == null) {
                return@update state.copy(
                    dayVoteResolved = true,
                    dayEliminatedPlayer = null,
                    dayVoteSkipped = true,
                    eventLog = state.eventLog + "Day ${state.roundNumber}: Town skipped elimination."
                )
            }

            val target = state.players.firstOrNull { it.id == playerId && it.isAlive }
                ?: return@update state
            val updatedPlayers = state.players.map { p ->
                if (p.id == target.id) {
                    p.copy(
                        isAlive = false,
                        eliminatedRound = state.roundNumber,
                        eliminatedReason = MafiaEliminationReason.DAY_VOTE
                    )
                } else {
                    p
                }
            }
            val eliminated = updatedPlayers.first { it.id == target.id }
            val winCheck = evaluateMafiaWinner(
                players = updatedPlayers,
                justEliminatedDayVotePlayer = eliminated
            )
            state.copy(
                players = updatedPlayers,
                dayVoteResolved = true,
                dayEliminatedPlayer = eliminated,
                dayVoteSkipped = false,
                winner = winCheck?.first,
                winReason = winCheck?.second.orEmpty(),
                eventLog = state.eventLog +
                    "Day ${state.roundNumber}: ${eliminated.name} was voted out (${eliminated.role.displayName})."
            )
        }
    }

    fun proceedFromDayResolution() {
        val current = _roundState.value
        if (!current.dayVoteResolved) return
        if (current.winner != null) {
            _roundState.update { it.copy(phase = MafiaPhase.GAME_OVER) }
        } else {
            _roundState.update {
                it.copy(
                    roundNumber = it.roundNumber + 1
                )
            }
            beginNightPhase()
        }
    }

    fun playAgainSameCircle() {
        startRound()
    }

    fun resetToSetup() {
        stopTimer()
        _roundState.value = MafiaRoundState()
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }

    class Factory(
        private val repository: GameRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MafiaViewModel(repository) as T
        }
    }
}
