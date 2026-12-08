package com.example.data.model

import kotlin.random.Random

enum class EmpirePhase {
    ENTER_PLAYER_NAMES,
    ENTER_FAKE_NAMES,
    PLAY_BOARD
}

enum class EmpireBoardFilter {
    ALL,
    REMAINING
}

data class EmpireEntry(
    val id: String,
    val name: String,
    val isFake: Boolean,
    val isMarkedOff: Boolean = false
)

fun validateEmpireFakeNames(
    realNames: List<String>,
    fakeInputs: List<String>
): String? {
    if (fakeInputs.size != 3) {
        return "Please enter all 3 fake names."
    }
    val trimmedFakes = fakeInputs.map { it.trim() }
    if (trimmedFakes.any { it.isBlank() }) {
        return "All 3 fake names are required."
    }
    val seenFakes = mutableSetOf<String>()
    for (fake in trimmedFakes) {
        val key = fake.lowercase()
        if (!seenFakes.add(key)) {
            return "\"$fake\" is entered twice in the fake names."
        }
    }
    val realKeys = realNames.map { it.trim().lowercase() }.toSet()
    for (fake in trimmedFakes) {
        if (fake.lowercase() in realKeys) {
            return "\"$fake\" was already given by a player. Pick a different fake name."
        }
    }
    return null
}

data class EmpireBoardDisplayEntry(
    val readOrder: Int,
    val entry: EmpireEntry
)

fun orderEmpireEntriesForBoard(
    entries: List<EmpireEntry>,
    filter: EmpireBoardFilter
): List<EmpireBoardDisplayEntry> {
    val indexed = entries.mapIndexed { index, entry ->
        EmpireBoardDisplayEntry(readOrder = index + 1, entry = entry)
    }
    val remaining = indexed.filter { !it.entry.isMarkedOff }
    return when (filter) {
        EmpireBoardFilter.REMAINING -> remaining
        EmpireBoardFilter.ALL -> remaining + indexed.filter { it.entry.isMarkedOff }
    }
}

fun buildShuffledEmpireList(
    realNames: List<String>,
    fakeNames: List<String>,
    random: Random = Random.Default
): List<EmpireEntry> {
    val realEntries = realNames.mapIndexedNotNull { index, raw ->
        val clean = raw.trim()
        if (clean.isBlank()) null
        else EmpireEntry(
            id = "real_$index",
            name = clean,
            isFake = false,
            isMarkedOff = false
        )
    }
    val fakeEntries = fakeNames.mapIndexedNotNull { index, raw ->
        val clean = raw.trim()
        if (clean.isBlank()) null
        else EmpireEntry(
            id = "fake_$index",
            name = clean,
            isFake = true,
            isMarkedOff = false
        )
    }
    return (realEntries + fakeEntries).shuffled(random)
}
