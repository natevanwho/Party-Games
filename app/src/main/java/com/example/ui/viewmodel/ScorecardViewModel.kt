package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.UtilityToolsPreferences
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import com.example.data.model.parsePlayerNamesList
import com.example.data.model.parseSignedScoreInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ScorecardViewModel(
    application: Application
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

    fun addPlayersFromText(raw: String): Int {
        val names = parsePlayerNamesList(raw)
        if (names.isEmpty()) return 0
        var added = 0
        updateAndPersist { current ->
            val newPlayers = current.players.toMutableList()
            names.forEach { name ->
                newPlayers.add(ScorecardPlayer(name = name))
                added += 1
            }
            current.copy(
                players = newPlayers,
                roundCount = current.roundCount.coerceAtLeast(1)
            )
        }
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
        updateAndPersist { current ->
            current.copy(
                players = current.players.map { p ->
                    if (p.id == playerId) p.copy(name = trimmed) else p
                }
            )
        }
    }

    fun removePlayer(playerId: String) {
        updateAndPersist { current ->
            current.copy(
                players = current.players.filterNot { it.id == playerId },
                scores = current.scores - playerId
            )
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

    fun setWinMode(winMode: ScorecardWinMode) {
        updateAndPersist { it.copy(winMode = winMode) }
    }

    fun addRound(): Int {
        var newRoundCount = 1
        updateAndPersist { current ->
            newRoundCount = current.roundCount + 1
            current.copy(roundCount = newRoundCount)
        }
        return newRoundCount
    }

    fun removeLastRound() {
        updateAndPersist { current ->
            if (current.roundCount <= 1) return@updateAndPersist current
            val lastIdx = current.roundCount - 1
            val cleanedScores = current.scores.mapValues { (_, rounds) -> rounds - lastIdx }
            current.copy(roundCount = lastIdx, scores = cleanedScores)
        }
    }

    fun setScore(playerId: String, roundIndex: Int, score: Int?) {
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
            current.copy(
                roundCount = current.roundCount.coerceAtLeast(roundIndex + 1),
                scores = nextScores
            )
        }
    }

    fun resetScoresKeepPlayers() {
        updateAndPersist { current ->
            current.copy(
                roundCount = 1,
                scores = emptyMap()
            )
        }
    }

    fun clearAll() {
        updateAndPersist { ScorecardState() }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScorecardViewModel(application) as T
        }
    }
}
