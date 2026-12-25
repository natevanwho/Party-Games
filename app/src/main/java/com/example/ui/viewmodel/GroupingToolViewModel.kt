package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.UtilityToolsPreferences
import com.example.data.model.GroupingMode
import com.example.data.model.GroupingRemainderMode
import com.example.data.model.GroupingToolState
import com.example.data.model.generateShuffledGroups
import com.example.data.model.parsePlayerNamesList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GroupingToolViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(UtilityToolsPreferences.loadGroupingTool(application))
    val state: StateFlow<GroupingToolState> = _state.asStateFlow()

    private fun updateAndPersist(transform: (GroupingToolState) -> GroupingToolState) {
        _state.update { current ->
            val next = transform(current)
            UtilityToolsPreferences.saveGroupingTool(getApplication(), next)
            next
        }
    }

    fun updateNamesText(raw: String) {
        updateAndPersist { current ->
            current.copy(rawNamesText = raw)
        }
    }

    fun appendRecentCircle(names: List<String>) {
        if (names.isEmpty()) return
        updateAndPersist { current ->
            val existing = parsePlayerNamesList(current.rawNamesText)
            val existingLower = existing.map { it.lowercase() }.toSet()
            val added = names.map { it.trim() }.filter { it.isNotEmpty() && it.lowercase() !in existingLower }
            val merged = existing + added
            val text = merged.joinToString("\n")
            current.copy(rawNamesText = text)
        }
    }

    fun setMode(mode: GroupingMode) {
        updateAndPersist { current ->
            val next = current.copy(mode = mode)
            if (next.groups.isNotEmpty()) {
                val names = parsePlayerNamesList(next.rawNamesText)
                next.copy(
                    groups = if (names.isNotEmpty()) {
                        generateShuffledGroups(names, next.mode, next.value, next.remainderMode)
                    } else emptyList()
                )
            } else next
        }
    }

    fun setValue(newValue: Int) {
        val clamped = newValue.coerceIn(1, 50)
        updateAndPersist { current ->
            val next = current.copy(value = clamped)
            if (next.groups.isNotEmpty()) {
                val names = parsePlayerNamesList(next.rawNamesText)
                next.copy(
                    groups = if (names.isNotEmpty()) {
                        generateShuffledGroups(names, next.mode, next.value, next.remainderMode)
                    } else emptyList()
                )
            } else next
        }
    }

    fun setRemainderMode(remainderMode: GroupingRemainderMode) {
        updateAndPersist { current ->
            val next = current.copy(remainderMode = remainderMode)
            if (next.groups.isNotEmpty()) {
                val names = parsePlayerNamesList(next.rawNamesText)
                next.copy(
                    groups = if (names.isNotEmpty()) {
                        generateShuffledGroups(names, next.mode, next.value, next.remainderMode)
                    } else emptyList()
                )
            } else next
        }
    }

    fun randomizeGroups(): Boolean {
        val current = _state.value
        val names = parsePlayerNamesList(current.rawNamesText)
        if (names.isEmpty()) return false
        val groups = generateShuffledGroups(
            names = names,
            mode = current.mode,
            value = current.value,
            remainderMode = current.remainderMode
        )
        updateAndPersist { it.copy(groups = groups) }
        return true
    }

    fun clearGroupsOnly() {
        updateAndPersist { it.copy(groups = emptyList()) }
    }

    fun clearAll() {
        updateAndPersist { GroupingToolState() }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GroupingToolViewModel(application) as T
        }
    }
}
