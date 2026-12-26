package com.example.data.model

import java.util.UUID
import kotlin.math.ceil
import kotlin.random.Random

// ==================== SCORECARD MODELS & LOGIC ====================

enum class ScorecardWinMode(val wireValue: String, val label: String) {
    HIGHEST_WINS("highest", "Highest wins"),
    LOWEST_WINS("lowest", "Lowest wins");

    companion object {
        fun fromWire(raw: String?): ScorecardWinMode = when (raw?.trim()?.lowercase()) {
            LOWEST_WINS.wireValue -> LOWEST_WINS
            else -> HIGHEST_WINS
        }
    }
}

data class ScorecardPlayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String
)

data class ScorecardState(
    val players: List<ScorecardPlayer> = emptyList(),
    val roundCount: Int = 1,
    val scores: Map<String, Map<Int, Int?>> = emptyMap(),
    val targetScore: Int? = null,
    val winMode: ScorecardWinMode = ScorecardWinMode.HIGHEST_WINS,
    val fillZerosOnNextRound: Boolean = false
) {
    val hasAnyScore: Boolean
        get() = scores.values.any { roundMap -> roundMap.values.any { it != null } }
}

data class ScorecardPlayerSummary(
    val player: ScorecardPlayer,
    val total: Int,
    val enteredRounds: Int,
    val hitTarget: Boolean,
    val isLeader: Boolean,
    val isWinner: Boolean
)

data class ScorecardEvaluation(
    val summaries: List<ScorecardPlayerSummary>,
    val gameOver: Boolean,
    val leaders: List<ScorecardPlayerSummary>,
    val winners: List<ScorecardPlayerSummary>
)

/**
 * Strictly parses a signed integer score string (supports optional leading '-' or '+').
 * Returns null if blank or malformed (e.g. lone "-", letters, decimals).
 */
fun parseSignedScoreInput(raw: String): Int? {
    val cleaned = raw.trim().replace("−", "-")
    if (cleaned.isEmpty() || cleaned == "-" || cleaned == "+") return null
    return cleaned.toIntOrNull()
}

/**
 * Parses a pasted or typed list of player names separated by newlines, commas, or semicolons.
 */
fun parsePlayerNamesList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw
        .split('\n', '\r', ',', ';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

/**
 * Evaluates running totals, leader(s), target hits, and game-over winner(s).
 *
 * Rules:
 * - Negative scores reduce totals naturally.
 * - With no target score: highlights current leader(s) once at least one score is entered.
 * - Highest wins + target: game ends when any player reaches total >= target; highest total(s) win.
 * - Lowest wins + target: game ends when any player reaches total >= target (classic Hearts/Uno/Rummy cap);
 *   lowest total(s) win.
 */
fun evaluateScorecard(state: ScorecardState): ScorecardEvaluation {
    if (state.players.isEmpty()) {
        return ScorecardEvaluation(
            summaries = emptyList(),
            gameOver = false,
            leaders = emptyList(),
            winners = emptyList()
        )
    }

    val rawTotals = state.players.map { player ->
        val playerRounds = state.scores[player.id].orEmpty()
        var sum = 0
        var count = 0
        for (r in 0 until state.roundCount) {
            val value = playerRounds[r]
            if (value != null) {
                sum += value
                count += 1
            }
        }
        Triple(player, sum, count)
    }

    val anyEntered = rawTotals.any { it.third > 0 }
    val target = state.targetScore
    val anyHitTarget = target != null && anyEntered && rawTotals.any { it.second >= target }

    val bestTotal = if (anyEntered) {
        when (state.winMode) {
            ScorecardWinMode.HIGHEST_WINS -> rawTotals.maxOf { it.second }
            ScorecardWinMode.LOWEST_WINS -> rawTotals.minOf { it.second }
        }
    } else {
        null
    }

    val summaries = rawTotals.map { (player, total, count) ->
        val hitTarget = target != null && anyEntered && total >= target
        val isLeader = bestTotal != null && total == bestTotal
        val isWinner = anyHitTarget && isLeader
        ScorecardPlayerSummary(
            player = player,
            total = total,
            enteredRounds = count,
            hitTarget = hitTarget,
            isLeader = isLeader,
            isWinner = isWinner
        )
    }

    return ScorecardEvaluation(
        summaries = summaries,
        gameOver = anyHitTarget,
        leaders = summaries.filter { it.isLeader },
        winners = summaries.filter { it.isWinner }
    )
}

fun formatSignedScore(score: Int): String = if (score > 0) "$score" else "$score"

/**
 * Advances the scorecard to the next round.
 * When [fillBlanksWithZero] is true, any blank cell in the current (last) round
 * is filled with 0 before adding the next round column.
 * Returns the updated state paired with the count of blank cells filled with 0.
 */
fun advanceScorecardToNextRound(
    state: ScorecardState,
    fillBlanksWithZero: Boolean = state.fillZerosOnNextRound
): Pair<ScorecardState, Int> {
    val currentRoundIdx = (state.roundCount - 1).coerceAtLeast(0)
    var filledCount = 0
    val nextScores = state.scores.toMutableMap()
    if (fillBlanksWithZero && state.players.isNotEmpty()) {
        for (player in state.players) {
            val playerRounds = nextScores[player.id].orEmpty().toMutableMap()
            if (playerRounds[currentRoundIdx] == null) {
                playerRounds[currentRoundIdx] = 0
                nextScores[player.id] = playerRounds
                filledCount += 1
            }
        }
    }
    val nextState = state.copy(
        roundCount = state.roundCount.coerceAtLeast(1) + 1,
        scores = nextScores
    )
    return nextState to filledCount
}

// ==================== GROUPING TOOL MODELS & LOGIC ====================

enum class GroupingMode(val wireValue: String, val label: String) {
    BY_GROUP_SIZE("size", "Group size"),
    BY_GROUP_COUNT("count", "Number of groups");

    companion object {
        fun fromWire(raw: String?): GroupingMode = when (raw?.trim()?.lowercase()) {
            BY_GROUP_COUNT.wireValue -> BY_GROUP_COUNT
            else -> BY_GROUP_SIZE
        }
    }
}

enum class GroupingRemainderMode(val wireValue: String, val label: String) {
    BALANCE_EVENLY("balance", "Balance evenly"),
    LEAVE_REMAINDER("remainder", "Leave remainder");

    companion object {
        fun fromWire(raw: String?): GroupingRemainderMode = when (raw?.trim()?.lowercase()) {
            LEAVE_REMAINDER.wireValue -> LEAVE_REMAINDER
            else -> BALANCE_EVENLY
        }
    }
}

data class GroupingToolState(
    val rawNamesText: String = "",
    val mode: GroupingMode = GroupingMode.BY_GROUP_SIZE,
    val value: Int = 2,
    val remainderMode: GroupingRemainderMode = GroupingRemainderMode.BALANCE_EVENLY,
    val groups: List<List<String>> = emptyList()
)

fun computeGroupSizePreview(
    nameCount: Int,
    mode: GroupingMode,
    value: Int,
    remainderMode: GroupingRemainderMode
): List<Int> {
    if (nameCount <= 0) return emptyList()
    val safeVal = value.coerceAtLeast(1)
    return when (mode) {
        GroupingMode.BY_GROUP_SIZE -> {
            val size = safeVal.coerceAtMost(nameCount)
            if (remainderMode == GroupingRemainderMode.LEAVE_REMAINDER) {
                val full = nameCount / size
                val rem = nameCount % size
                buildList {
                    repeat(full) { add(size) }
                    if (rem > 0) add(rem)
                }
            } else {
                val groupCount = ceil(nameCount.toDouble() / size.toDouble()).toInt().coerceAtLeast(1)
                val base = nameCount / groupCount
                val rem = nameCount % groupCount
                List(groupCount) { idx -> base + if (idx < rem) 1 else 0 }
            }
        }
        GroupingMode.BY_GROUP_COUNT -> {
            val groupCount = safeVal.coerceAtMost(nameCount)
            val base = nameCount / groupCount
            val rem = nameCount % groupCount
            if (remainderMode == GroupingRemainderMode.LEAVE_REMAINDER && rem > 0) {
                buildList {
                    repeat(groupCount) { add(base) }
                    add(rem)
                }
            } else {
                List(groupCount) { idx -> base + if (idx < rem) 1 else 0 }
            }
        }
    }
}

fun hasUnevenGroupDivision(nameCount: Int, mode: GroupingMode, value: Int): Boolean {
    if (nameCount <= 1) return false
    val safeVal = value.coerceAtLeast(1)
    return when (mode) {
        GroupingMode.BY_GROUP_SIZE -> {
            val size = safeVal.coerceAtMost(nameCount)
            size > 1 && nameCount % size != 0
        }
        GroupingMode.BY_GROUP_COUNT -> {
            val count = safeVal.coerceAtMost(nameCount)
            count > 1 && nameCount % count != 0
        }
    }
}

/**
 * Partitions an already-ordered list of names into groups using the selected mode and remainder rule.
 */
fun partitionIntoGroups(
    names: List<String>,
    mode: GroupingMode,
    value: Int,
    remainderMode: GroupingRemainderMode
): List<List<String>> {
    if (names.isEmpty()) return emptyList()
    val sizes = computeGroupSizePreview(names.size, mode, value, remainderMode)
    val result = mutableListOf<List<String>>()
    var cursor = 0
    for (size in sizes) {
        if (size <= 0 || cursor >= names.size) continue
        val end = (cursor + size).coerceAtMost(names.size)
        result.add(names.subList(cursor, end).toList())
        cursor = end
    }
    return result
}

fun generateShuffledGroups(
    names: List<String>,
    mode: GroupingMode,
    value: Int,
    remainderMode: GroupingRemainderMode,
    random: Random = Random.Default
): List<List<String>> {
    if (names.isEmpty()) return emptyList()
    val shuffled = names.toMutableList()
    for (i in shuffled.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        val tmp = shuffled[i]
        shuffled[i] = shuffled[j]
        shuffled[j] = tmp
    }
    return partitionIntoGroups(shuffled, mode, value, remainderMode)
}

fun formatGroupsForSharing(groups: List<List<String>>): String {
    if (groups.isEmpty()) return ""
    return groups.mapIndexed { idx, members ->
        "Group ${idx + 1}: ${members.joinToString(", ")}"
    }.joinToString("\n")
}
