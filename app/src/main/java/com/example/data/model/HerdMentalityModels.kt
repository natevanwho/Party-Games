package com.example.data.model

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.min

const val HERD_MENTALITY_MIN_PLAYERS = 3
const val HERD_MENTALITY_DEFAULT_WIN_TARGET = 8
const val HERD_MENTALITY_MAX_ANSWER_LEN = 60

enum class HerdMentalityPhase {
    SETUP,
    PASS_HANDOFF,
    PASS_INPUT,
    REVIEW_ANSWERS,
    ROUND_RESULTS,
    GAME_OVER
}

data class HerdMentalityPlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val cows: Int = 0,
    val roundsWon: Int = 0,
    val pinkCowPickups: Int = 0
)

data class HerdMentalityPromptCard(
    val id: String,
    val category: String,
    val question: String,
    val addedAtMs: Long = 0L
)

data class HerdAnswerEntry(
    val playerId: String,
    val playerName: String,
    val rawAnswer: String
)

data class HerdAnswerGroup(
    val groupId: String,
    val displayLabel: String,
    val members: List<HerdAnswerEntry>
) {
    val size: Int
        get() = members.size
}

data class HerdRoundEvaluation(
    val winningGroupId: String?,
    val winningLabel: String?,
    val cowWinnerIds: List<String>,
    val isMajorityTie: Boolean,
    val allUnique: Boolean,
    val pinkCowRecipientId: String?,
    val nextPinkCowHolderId: String?,
    val pinkCowChanged: Boolean,
    val soloAnswerPlayerIds: List<String>,
    val winnerPlayerId: String?,
    val nextWinTargetCows: Int,
    val tiebreakerTriggered: Boolean
)

data class HerdRoundHistoryRecord(
    val roundNumber: Int,
    val question: String,
    val winningLabel: String?,
    val cowWinnerNames: List<String>,
    val isMajorityTie: Boolean,
    val pinkCowRecipientName: String?,
    val pinkCowHolderNameAfter: String?,
    val groupsSummary: List<String>
)

private val HERD_NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
private val HERD_MULTI_SPACE_REGEX = Regex("\\s+")
private val HERD_STOP_ARTICLES = setOf("a", "an", "the", "my", "some")

fun normalizeHerdAnswerKey(raw: String): String {
    val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
    val ascii = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    val cleaned = HERD_NON_ALNUM_REGEX
        .replace(ascii.lowercase().replace("'", "").replace("’", ""), " ")
        .replace(HERD_MULTI_SPACE_REGEX, " ")
        .trim()
    if (cleaned.isEmpty()) return ""
    val tokens = cleaned.split(" ").filter { it.isNotEmpty() }
    val stripped = if (tokens.size > 1 && tokens.first() in HERD_STOP_ARTICLES) {
        tokens.drop(1)
    } else {
        tokens
    }
    return stripped.joinToString(" ")
}

private fun stemHerdToken(token: String): String {
    if (token.length <= 3) return token
    return when {
        token.endsWith("ies") && token.length > 4 -> token.dropLast(3) + "y"
        token.endsWith("ches") || token.endsWith("shes") || token.endsWith("sses") ||
            token.endsWith("xes") || token.endsWith("zes") -> token.dropLast(2)
        token.endsWith("s") && !token.endsWith("ss") -> token.dropLast(1)
        else -> token
    }
}

fun herdAnswerStemKey(raw: String): String {
    val norm = normalizeHerdAnswerKey(raw)
    if (norm.isEmpty()) return ""
    return norm.split(" ").joinToString(" ") { stemHerdToken(it) }
}

private fun herdCompactKey(raw: String): String =
    herdAnswerStemKey(raw).replace(" ", "")

private fun damerauLevenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) dp[i][0] = i
    for (j in 0..b.length) dp[0][j] = j
    for (i in 1..a.length) {
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var best = min(
                min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                dp[i - 1][j - 1] + cost
            )
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                best = min(best, dp[i - 2][j - 2] + 1)
            }
            dp[i][j] = best
        }
    }
    return dp[a.length][b.length]
}

fun areHerdAnswersSimilar(first: String, second: String): Boolean {
    val normA = normalizeHerdAnswerKey(first)
    val normB = normalizeHerdAnswerKey(second)
    if (normA.isEmpty() || normB.isEmpty()) return false
    if (normA == normB) return true

    val stemA = herdAnswerStemKey(first)
    val stemB = herdAnswerStemKey(second)
    if (stemA == stemB) return true

    val compactA = herdCompactKey(first)
    val compactB = herdCompactKey(second)
    if (compactA == compactB) return true

    // Close spelling tolerance ("fries" vs "frys" handled via plural/edit, "icecream" handled above)
    val minLen = min(compactA.length, compactB.length)
    val maxLen = maxOf(compactA.length, compactB.length)
    if (abs(compactA.length - compactB.length) <= 2 && minLen >= 5) {
        val dist = damerauLevenshtein(compactA, compactB)
        if ((maxLen >= 5 && dist == 1) || (minLen >= 8 && dist <= 2)) {
            return true
        }
    }
    return false
}

private fun pickGroupDisplayLabel(members: List<HerdAnswerEntry>): String {
    if (members.isEmpty()) return ""
    val counts = members.groupingBy { it.rawAnswer.trim() }.eachCount()
    return counts.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenBy { it.key.length }
                .thenBy { it.key.lowercase() }
        )
        .first()
        .key
}

fun buildInitialHerdAnswerGroups(submissions: List<HerdAnswerEntry>): List<HerdAnswerGroup> {
    if (submissions.isEmpty()) return emptyList()
    val n = submissions.size
    val parent = IntArray(n) { it }

    fun find(x: Int): Int {
        var cur = x
        while (parent[cur] != cur) {
            parent[cur] = parent[parent[cur]]
            cur = parent[cur]
        }
        return cur
    }

    fun union(a: Int, b: Int) {
        val ra = find(a)
        val rb = find(b)
        if (ra != rb) parent[rb] = ra
    }

    for (i in 0 until n) {
        for (j in i + 1 until n) {
            if (areHerdAnswersSimilar(submissions[i].rawAnswer, submissions[j].rawAnswer)) {
                union(i, j)
            }
        }
    }

    val buckets = linkedMapOf<Int, MutableList<HerdAnswerEntry>>()
    for (i in 0 until n) {
        buckets.getOrPut(find(i)) { mutableListOf() }.add(submissions[i])
    }

    return buckets.values
        .map { members ->
            val cleanMembers = members.sortedBy { it.playerName.lowercase() }
            HerdAnswerGroup(
                groupId = "grp_${cleanMembers.first().playerId}",
                displayLabel = pickGroupDisplayLabel(cleanMembers),
                members = cleanMembers
            )
        }
        .sortedWith(
            compareByDescending<HerdAnswerGroup> { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun mergeHerdGroups(
    groups: List<HerdAnswerGroup>,
    sourceGroupId: String,
    targetGroupId: String
): List<HerdAnswerGroup> {
    if (sourceGroupId == targetGroupId) return groups
    val source = groups.firstOrNull { it.groupId == sourceGroupId } ?: return groups
    val target = groups.firstOrNull { it.groupId == targetGroupId } ?: return groups
    val combinedMembers = (target.members + source.members)
        .distinctBy { it.playerId }
        .sortedBy { it.playerName.lowercase() }
    val mergedGroup = HerdAnswerGroup(
        groupId = target.groupId,
        displayLabel = if (source.size > target.size) source.displayLabel else target.displayLabel,
        members = combinedMembers
    )
    return groups
        .filterNot { it.groupId == sourceGroupId || it.groupId == targetGroupId }
        .plus(mergedGroup)
        .sortedWith(
            compareByDescending<HerdAnswerGroup> { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun splitHerdMemberFromGroup(
    groups: List<HerdAnswerGroup>,
    groupId: String,
    playerId: String
): List<HerdAnswerGroup> {
    val target = groups.firstOrNull { it.groupId == groupId } ?: return groups
    if (target.size <= 1) return groups
    val extracted = target.members.firstOrNull { it.playerId == playerId } ?: return groups
    val remaining = target.members.filterNot { it.playerId == playerId }
    val updatedExisting = HerdAnswerGroup(
        groupId = if (target.groupId == "grp_${extracted.playerId}") {
            "grp_${remaining.first().playerId}"
        } else {
            target.groupId
        },
        displayLabel = pickGroupDisplayLabel(remaining),
        members = remaining
    )
    val standalone = HerdAnswerGroup(
        groupId = "grp_${extracted.playerId}_${System.nanoTime() % 100000}",
        displayLabel = extracted.rawAnswer.trim(),
        members = listOf(extracted)
    )
    return groups
        .filterNot { it.groupId == groupId }
        .plus(updatedExisting)
        .plus(standalone)
        .sortedWith(
            compareByDescending<HerdAnswerGroup> { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun evaluateHerdRound(
    groups: List<HerdAnswerGroup>,
    currentPinkCowHolderId: String?,
    players: List<HerdMentalityPlayer>,
    winTargetCows: Int = HERD_MENTALITY_DEFAULT_WIN_TARGET
): HerdRoundEvaluation {
    val nonEmpty = groups.filter { it.members.isNotEmpty() }
    val maxSize = nonEmpty.maxOfOrNull { it.size } ?: 0
    val topGroups = if (maxSize >= 2) nonEmpty.filter { it.size == maxSize } else emptyList()

    val winningGroup = if (topGroups.size == 1) topGroups.first() else null
    val cowWinnerIds = winningGroup?.members?.map { it.playerId }.orEmpty()
    val cowWinnerSet = cowWinnerIds.toSet()

    val soloGroups = nonEmpty.filter { it.size == 1 }
    val soloAnswerPlayerIds = soloGroups.map { it.members.first().playerId }
    val pinkCowRecipientId = if (soloGroups.size == 1) soloGroups.first().members.first().playerId else null
    val nextPinkCowHolderId = pinkCowRecipientId ?: currentPinkCowHolderId
    val pinkCowChanged = pinkCowRecipientId != null && pinkCowRecipientId != currentPinkCowHolderId

    val projectedPlayers = players.map { p ->
        val gained = if (p.id in cowWinnerSet) 1 else 0
        p.copy(cows = p.cows + gained)
    }

    val eligibleAtTarget = projectedPlayers.filter { p ->
        p.cows >= winTargetCows && p.id != nextPinkCowHolderId
    }

    var winnerPlayerId: String? = null
    var nextWinTargetCows = winTargetCows
    var tiebreakerTriggered = false

    if (eligibleAtTarget.isNotEmpty()) {
        val highestCows = eligibleAtTarget.maxOf { it.cows }
        val leaders = eligibleAtTarget.filter { it.cows == highestCows }
        if (leaders.size == 1) {
            winnerPlayerId = leaders.first().id
        } else {
            tiebreakerTriggered = true
            nextWinTargetCows = highestCows + 1
        }
    }

    return HerdRoundEvaluation(
        winningGroupId = winningGroup?.groupId,
        winningLabel = winningGroup?.displayLabel,
        cowWinnerIds = cowWinnerIds,
        isMajorityTie = maxSize >= 2 && topGroups.size > 1,
        allUnique = maxSize <= 1 && nonEmpty.isNotEmpty(),
        pinkCowRecipientId = pinkCowRecipientId,
        nextPinkCowHolderId = nextPinkCowHolderId,
        pinkCowChanged = pinkCowChanged,
        soloAnswerPlayerIds = soloAnswerPlayerIds,
        winnerPlayerId = winnerPlayerId,
        nextWinTargetCows = nextWinTargetCows,
        tiebreakerTriggered = tiebreakerTriggered
    )
}
