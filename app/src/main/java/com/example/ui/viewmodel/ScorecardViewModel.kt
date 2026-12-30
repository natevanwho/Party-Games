package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UtilityToolsPreferences
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardSortMode
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import com.example.data.model.advanceScorecardToNextRound
import com.example.data.model.parsePlayerNamesList
import com.example.data.model.parsePositiveIntInput
import com.example.data.model.parseSignedScoreInput
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScorecardViewModel(
    application: Application,
    private val repository: GameRepository? = null
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(UtilityToolsPreferences.loadScorecard(application))
    val state: StateFlow<ScorecardState> = _state.asStateFlow()

    private fun updateAndPersist(transform: (ScorecardState) -> ScorecardState) {
        _state.update { current ->
            val next = transform(current)
            UtilityToolsPreferences.saveScorecard(getApplication(), next)
            next
        }
    }

    private fun saveAsLastPlayedGroup(players: List<ScorecardPlayer>) {
        val repo = repository ?: return
        val names = players.map { it.name.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return
        viewModelScope.launch {
            repo.recordRecentPlayers(names)
        }
    }

    fun addPlayersFromText(raw: String): Int {
        val names = parsePlayerNamesList(raw)
        if (names.isEmpty()) return 0
        var added = 0
        var updatedPlayers: List<ScorecardPlayer> = emptyList()
        updateAndPersist { current ->
            val newPlayers = current.players.toMutableList()
            names.forEach { name ->
                newPlayers.add(ScorecardPlayer(name = name))
                added += 1
            }
            updatedPlayers = newPlayers
            current.copy(
                players = newPlayers,
                roundCount = current.roundCount.coerceAtLeast(1)
            )
        }
        saveAsLastPlayedGroup(updatedPlayers)
        return added
    }

    fun loadRecentCircle(names: List<String>) {
        if (names.isEmpty()) return
        updateAndPersist { current ->
            val existingLower = current.players.map { it.name.lowercase() }.toSet()
            val toAdd = names
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.lowercase() !in existingLower }
                .map { ScorecardPlayer(name = it) }
            if (toAdd.isEmpty()) current else current.copy(players = current.players + toAdd)
        }
    }

    fun renamePlayer(playerId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        var updatedPlayers: List<ScorecardPlayer> = emptyList()
        updateAndPersist { current ->
            val nextPlayers = current.players.map { p ->
                if (p.id == playerId) p.copy(name = trimmed) else p
            }
            updatedPlayers = nextPlayers
            current.copy(players = nextPlayers)
        }
        saveAsLastPlayedGroup(updatedPlayers)
    }

    fun removePlayer(playerId: String) {
        updateAndPersist { current ->
            current.copy(
                players = current.players.filterNot { it.id == playerId },
                scores = current.scores - playerId
            )
        }
    }

    fun movePlayer(fromIndex: Int, toIndex: Int) {
        var updatedPlayers: List<ScorecardPlayer> = emptyList()
        updateAndPersist { current ->
            if (fromIndex == toIndex ||
                fromIndex !in current.players.indices ||
                toIndex !in current.players.indices
            ) {
                return@updateAndPersist current
            }
            val mutable = current.players.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            updatedPlayers = mutable
            current.copy(players = mutable)
        }
        if (updatedPlayers.isNotEmpty()) {
            saveAsLastPlayedGroup(updatedPlayers)
        }
    }

    fun setTargetScoreFromText(raw: String) {
        val parsed = if (raw.isBlank()) null else parseSignedScoreInput(raw)
        if (raw.isNotBlank() && parsed == null) return
        updateAndPersist { current ->
            current.copy(targetScore = parsed)
        }
    }

    fun clearTargetScore() {
        updateAndPersist { it.copy(targetScore = null) }
    }

    fun setTargetRoundsFromText(raw: String) {
        val parsed = if (raw.isBlank()) null else parsePositiveIntInput(raw)
        if (raw.isNotBlank() && parsed == null) return
        updateAndPersist { current ->
            current.copy(targetRounds = parsed)
        }
    }

    fun clearTargetRounds() {
        updateAndPersist { it.copy(targetRounds = null) }
    }

    fun setWinMode(winMode: ScorecardWinMode) {
        updateAndPersist { it.copy(winMode = winMode) }
    }

    fun setSortMode(sortMode: ScorecardSortMode) {
        updateAndPersist { it.copy(sortMode = sortMode) }
    }

    fun setFillZerosOnNextRound(enabled: Boolean) {
        updateAndPersist { it.copy(fillZerosOnNextRound = enabled) }
    }

    fun advanceToNextRound(): Pair<Int, Int> {
        var resultRound = 1
        var filledCount = 0
        var activePlayers: List<ScorecardPlayer> = emptyList()
        updateAndPersist { current ->
            val (next, filled) = advanceScorecardToNextRound(current, current.fillZerosOnNextRound)
            resultRound = next.roundCount
            filledCount = filled
            activePlayers = next.players
            next
        }
        if (filledCount > 0 && activePlayers.isNotEmpty()) {
            saveAsLastPlayedGroup(activePlayers)
        }
        return resultRound to filledCount
    }

    fun addRound(): Int = advanceToNextRound().first

    fun removeLastRound() {
        updateAndPersist { current ->
            if (current.roundCount <= 1) return@updateAndPersist current
            val lastIdx = current.roundCount - 1
            val cleanedScores = current.scores.mapValues { (_, rounds) -> rounds - lastIdx }
            current.copy(roundCount = lastIdx, scores = cleanedScores)
        }
    }

    fun setScore(playerId: String, roundIndex: Int, score: Int?) {
        var activePlayers: List<ScorecardPlayer> = emptyList()
        updateAndPersist { current ->
            if (roundIndex < 0) return@updateAndPersist current
            val playerRounds = current.scores[playerId].orEmpty().toMutableMap()
            if (score == null) {
                playerRounds.remove(roundIndex)
            } else {
                playerRounds[roundIndex] = score
            }
            val nextScores = current.scores.toMutableMap()
            if (playerRounds.isEmpty()) {
                nextScores.remove(playerId)
            } else {
                nextScores[playerId] = playerRounds
            }
            activePlayers = current.players
            current.copy(
                roundCount = current.roundCount.coerceAtLeast(roundIndex + 1),
                scores = nextScores
            )
        }
        if (score != null && activePlayers.isNotEmpty()) {
            saveAsLastPlayedGroup(activePlayers)
        }
    }

    fun resetScoresKeepPlayers() {
        resetScoresWithPlayers(_state.value.players)
    }

    fun resetScoresWithPlayers(updatedPlayers: List<ScorecardPlayer>) {
        val cleaned = updatedPlayers
            .map { it.copy(name = it.name.trim()) }
            .filter { it.name.isNotEmpty() }
        updateAndPersist { current ->
            current.copy(
                players = cleaned,
                roundCount = 1,
                scores = emptyMap()
            )
        }
        saveAsLastPlayedGroup(cleaned)
    }

    fun clearAll() {
        updateAndPersist { ScorecardState() }
    }

    class Factory(
        private val application: Application,
        private val repository: GameRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScorecardViewModel(application, repository) as T
        }
    }
}
