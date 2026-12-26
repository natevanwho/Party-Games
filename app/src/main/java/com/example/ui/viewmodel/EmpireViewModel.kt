package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.model.EmpireBoardFilter
import com.example.data.model.EmpireEntry
import com.example.data.model.EmpirePhase
import com.example.data.model.buildShuffledEmpireList
import com.example.data.model.validateEmpireFakeNames
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EmpireUiState(
    val phase: EmpirePhase = EmpirePhase.ENTER_PLAYER_NAMES,
    val realNames: List<String> = emptyList(),
    val playerNameInput: String = "",
    val maskPlayerNames: Boolean = false,
    val fakeName1: String = "",
    val fakeName2: String = "",
    val fakeName3: String = "",
    val inputError: String? = null,
    val shuffledEntries: List<EmpireEntry> = emptyList(),
    val boardFilter: EmpireBoardFilter = EmpireBoardFilter.ALL,
    val showFakeHighlight: Boolean = true,
    val skippedEntryIds: Set<String> = emptySet()
) {
    val canProceedToFakeNames: Boolean
        get() = realNames.size >= MIN_EMPIRE_PLAYER_NAMES

    val canSubmitFakeNames: Boolean
        get() = validateEmpireFakeNames(realNames, listOf(fakeName1, fakeName2, fakeName3)) == null

    val totalCount: Int
        get() = shuffledEntries.size

    val markedOffCount: Int
        get() = shuffledEntries.count { it.isMarkedOff }

    val remainingCount: Int
        get() = shuffledEntries.count { !it.isMarkedOff }

    val remainingFakeCount: Int
        get() = shuffledEntries.count { it.isFake && !it.isMarkedOff }

    val hasActiveSession: Boolean
        get() = realNames.isNotEmpty() ||
            fakeName1.isNotBlank() ||
            fakeName2.isNotBlank() ||
            fakeName3.isNotBlank() ||
            shuffledEntries.isNotEmpty()

    companion object {
        const val MIN_EMPIRE_PLAYER_NAMES = 3
        const val REQUIRED_FAKE_NAMES = 3
    }
}

class EmpireViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EmpireUiState())
    val uiState: StateFlow<EmpireUiState> = _uiState.asStateFlow()

    fun updatePlayerNameInput(value: String) {
        _uiState.update { it.copy(playerNameInput = value, inputError = null) }
    }

    fun addPlayerNameFromInput() {
        val current = _uiState.value
        val trimmed = current.playerNameInput.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(inputError = "Enter a person's name first.") }
            return
        }
        val exists = current.realNames.any { it.equals(trimmed, ignoreCase = true) }
        if (exists) {
            _uiState.update { it.copy(inputError = "\"$trimmed\" is already on the list.") }
            return
        }
        _uiState.update {
            it.copy(
                realNames = it.realNames + trimmed,
                playerNameInput = "",
                inputError = null
            )
        }
    }

    fun removePlayerNameAt(index: Int) {
        _uiState.update { state ->
            if (index !in state.realNames.indices) return@update state
            state.copy(
                realNames = state.realNames.toMutableList().apply { removeAt(index) },
                inputError = null
            )
        }
    }

    fun clearPlayerNames() {
        _uiState.update {
            it.copy(
                realNames = emptyList(),
                playerNameInput = "",
                inputError = null
            )
        }
    }

    fun toggleMaskPlayerNames() {
        _uiState.update { it.copy(maskPlayerNames = !it.maskPlayerNames) }
    }

    fun proceedToFakeNames() {
        val current = _uiState.value
        if (current.realNames.size < EmpireUiState.MIN_EMPIRE_PLAYER_NAMES) {
            _uiState.update {
                it.copy(
                    inputError = "Add at least ${EmpireUiState.MIN_EMPIRE_PLAYER_NAMES} player-given names to continue."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                phase = EmpirePhase.ENTER_FAKE_NAMES,
                inputError = null
            )
        }
    }

    fun backToPlayerNames() {
        _uiState.update {
            it.copy(
                phase = EmpirePhase.ENTER_PLAYER_NAMES,
                inputError = null
            )
        }
    }

    fun updateFakeName(slotIndex: Int, value: String) {
        _uiState.update { state ->
            when (slotIndex) {
                0 -> state.copy(fakeName1 = value, inputError = null)
                1 -> state.copy(fakeName2 = value, inputError = null)
                2 -> state.copy(fakeName3 = value, inputError = null)
                else -> state
            }
        }
    }

    fun submitFakeNamesAndShuffle(): Boolean {
        val state = _uiState.value
        val fakes = listOf(state.fakeName1, state.fakeName2, state.fakeName3)
        val validationError = validateEmpireFakeNames(state.realNames, fakes)
        if (validationError != null) {
            _uiState.update { it.copy(inputError = validationError) }
            return false
        }
        val entries = buildShuffledEmpireList(
            realNames = state.realNames,
            fakeNames = fakes
        )
        _uiState.update {
            it.copy(
                phase = EmpirePhase.PLAY_BOARD,
                shuffledEntries = entries,
                boardFilter = EmpireBoardFilter.ALL,
                showFakeHighlight = true,
                skippedEntryIds = emptySet(),
                inputError = null
            )
        }
        return true
    }

    fun skipCurrentEntry() {
        _uiState.update { state ->
            val remaining = state.shuffledEntries.filter { !it.isMarkedOff }
            if (remaining.size < 2) return@update state
            val current = remaining.first()
            val rotatedRemaining = remaining.drop(1) + current
            val markedOff = state.shuffledEntries.filter { it.isMarkedOff }
            state.copy(
                shuffledEntries = rotatedRemaining + markedOff,
                skippedEntryIds = state.skippedEntryIds + current.id
            )
        }
    }

    fun toggleEntryMarkedOff(entryId: String) {
        _uiState.update { state ->
            val nextEntries = state.shuffledEntries.map { entry ->
                if (entry.id == entryId) {
                    entry.copy(isMarkedOff = !entry.isMarkedOff)
                } else {
                    entry
                }
            }
            val nowMarkedOff = nextEntries.firstOrNull { it.id == entryId }?.isMarkedOff == true
            state.copy(
                shuffledEntries = nextEntries,
                skippedEntryIds = if (nowMarkedOff) state.skippedEntryIds - entryId else state.skippedEntryIds
            )
        }
    }

    fun setBoardFilter(filter: EmpireBoardFilter) {
        _uiState.update { it.copy(boardFilter = filter) }
    }

    fun toggleFakeHighlight() {
        _uiState.update { it.copy(showFakeHighlight = !it.showFakeHighlight) }
    }

    fun resetNewGame() {
        _uiState.value = EmpireUiState()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EmpireViewModel() as T
        }
    }
}
