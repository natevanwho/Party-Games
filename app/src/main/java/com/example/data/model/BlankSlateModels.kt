package com.example.data.model

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.min

const val BLANK_SLATE_MIN_PLAYERS = 3
const val BLANK_SLATE_DEFAULT_WIN_TARGET = 25
const val BLANK_SLATE_MAX_ANSWER_LEN = 28

enum class BlankSlatePhase {
    SETUP,
    PASS_HANDOFF,
    PASS_INPUT,
    REVIEW_ANSWERS,
    ROUND_RESULTS,
    GAME_OVER
}

data class BlankSlatePlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val score: Int = 0,
    val exactPairsCount: Int = 0,
    val crowdMatchesCount: Int = 0
)

data class BlankSlateCueCard(
    val id: String,
    val category: String,
    val cue: String,
    val addedAtMs: Long = 0L
)

data class BlankSlateAnswerEntry(
    val playerId: String,
    val playerName: String,
    val rawAnswer: String
)

fun pointsForBlankSlateGroupSize(groupSize: Int): Int = when {
    groupSize == 2 -> 3
    groupSize >= 3 -> 1
    else -> 0
}

data class BlankSlateAnswerGroup(
    val groupId: String,
    val displayLabel: String,
    val members: List<BlankSlateAnswerEntry>
) {
    val size: Int
        get() = members.size

    val pointsEach: Int
        get() = pointsForBlankSlateGroupSize(size)
}

data class BlankSlateRoundEvaluation(
    val pairGroupIds: List<String>,
    val crowdGroupIds: List<String>,
    val playerPointsAwarded: Map<String, Int>,
    val winnerPlayerId: String?,
    val nextWinTargetPoints: Int,
    val tiebreakerTriggered: Boolean
)

data class BlankSlateRoundHistoryRecord(
    val roundNumber: Int,
    val cue: String,
    val scoringSummary: List<String>,
    val pointsByPlayerName: Map<String, Int>,
    val topScorerNames: List<String>
)

private val BLANK_SLATE_NON_ALNUM_REGEX = Regex("[^a-z0-9]")
private val BLANK_SLATE_WHITESPACE_REGEX = Regex("\\s+")
private val BLANK_SLATE_UNDERSCORE_REGEX = Regex("_+")

fun normalizeBlankSlateWord(raw: String): String {
    val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
    val ascii = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return BLANK_SLATE_NON_ALNUM_REGEX.replace(
        ascii.lowercase().replace("'", "").replace("’", ""),
        ""
    )
}

fun blankSlateWordStemKey(raw: String): String {
    val clean = normalizeBlankSlateWord(raw)
    if (clean.length <= 3) return clean
    return when {
        clean.endsWith("ies") && clean.length > 4 -> clean.dropLast(3) + "y"
        clean.endsWith("ches") || clean.endsWith("shes") || clean.endsWith("sses") ||
            clean.endsWith("xes") || clean.endsWith("zes") -> clean.dropLast(2)
        clean.endsWith("s") && !clean.endsWith("ss") -> clean.dropLast(1)
        else -> clean
    }
}

private fun extractBlankSlateCueTokens(cuePrompt: String): Set<String> {
    return BLANK_SLATE_UNDERSCORE_REGEX
        .replace(cuePrompt, " ")
        .split(BLANK_SLATE_WHITESPACE_REGEX)
        .map { normalizeBlankSlateWord(it) }
        .filter { it.isNotEmpty() }
        .toSet()
}

fun getBlankSlateAnswerValidationError(answer: String, cuePrompt: String = ""): String? {
    val trimmed = answer.trim()
    if (trimmed.isEmpty()) return "Write 1 word to complete the phrase."
    if (BLANK_SLATE_WHITESPACE_REGEX.containsMatchIn(trimmed)) {
        return "Only 1 word allowed (no spaces)."
    }
    if (trimmed.length > BLANK_SLATE_MAX_ANSWER_LEN) {
        return "Keep your word under $BLANK_SLATE_MAX_ANSWER_LEN characters."
    }
    val alnum = normalizeBlankSlateWord(trimmed)
    if (alnum.isEmpty()) {
        return "Enter a real word."
    }
    if (alnum.length == 1 && alnum[0].isLetter()) {
        return "Write a full word, not a single letter."
    }
    if (cuePrompt.isNotBlank()) {
        val cueTokens = extractBlankSlateCueTokens(cuePrompt)
        val stem = blankSlateWordStemKey(trimmed)
        if (alnum in cueTokens || (stem.length >= 3 && cueTokens.any { blankSlateWordStemKey(it) == stem })) {
            return "Don't repeat a word already on the cue card."
        }
    }
    return null
}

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

private fun isAllowedFirstCharSubstitution(a: String, b: String): Boolean {
    if (a.length != b.length || a.isEmpty()) return true
    if (a[0] == b[0]) return true
    if (a.substring(1) != b.substring(1)) return true
    val pair = setOf(a[0], b[0])
    return pair == setOf('c', 'k') || pair == setOf('c', 's')
}

fun areBlankSlateAnswersSimilar(first: String, second: String): Boolean {
    val normA = normalizeBlankSlateWord(first)
    val normB = normalizeBlankSlateWord(second)
    if (normA.isEmpty() || normB.isEmpty()) return false
    if (normA == normB) return true

    val stemA = blankSlateWordStemKey(first)
    val stemB = blankSlateWordStemKey(second)
    if (stemA == stemB) return true

    val minLen = min(stemA.length, stemB.length)
    val maxLen = maxOf(stemA.length, stemB.length)
    if (abs(stemA.length - stemB.length) <= 1 && minLen >= 5 && maxLen >= 5) {
        val dist = damerauLevenshtein(stemA, stemB)
        if (dist == 1 && isAllowedFirstCharSubstitution(stemA, stemB)) {
            return true
        }
    }
    return false
}

private fun pickBlankSlateGroupDisplayLabel(members: List<BlankSlateAnswerEntry>): String {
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

fun buildInitialBlankSlateGroups(submissions: List<BlankSlateAnswerEntry>): List<BlankSlateAnswerGroup> {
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
            if (areBlankSlateAnswersSimilar(submissions[i].rawAnswer, submissions[j].rawAnswer)) {
                union(i, j)
            }
        }
    }

    val buckets = linkedMapOf<Int, MutableList<BlankSlateAnswerEntry>>()
    for (i in 0 until n) {
        buckets.getOrPut(find(i)) { mutableListOf() }.add(submissions[i])
    }

    return buckets.values
        .map { members ->
            val cleanMembers = members.sortedBy { it.playerName.lowercase() }
            BlankSlateAnswerGroup(
                groupId = "bsg_${cleanMembers.first().playerId}",
                displayLabel = pickBlankSlateGroupDisplayLabel(cleanMembers),
                members = cleanMembers
            )
        }
        .sortedWith(
            compareByDescending<BlankSlateAnswerGroup> { it.pointsEach }
                .thenByDescending { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun mergeBlankSlateGroups(
    groups: List<BlankSlateAnswerGroup>,
    sourceGroupId: String,
    targetGroupId: String
): List<BlankSlateAnswerGroup> {
    if (sourceGroupId == targetGroupId) return groups
    val source = groups.firstOrNull { it.groupId == sourceGroupId } ?: return groups
    val target = groups.firstOrNull { it.groupId == targetGroupId } ?: return groups
    val combinedMembers = (target.members + source.members)
        .distinctBy { it.playerId }
        .sortedBy { it.playerName.lowercase() }
    val mergedGroup = BlankSlateAnswerGroup(
        groupId = target.groupId,
        displayLabel = if (source.size > target.size) source.displayLabel else target.displayLabel,
        members = combinedMembers
    )
    return groups
        .filterNot { it.groupId == sourceGroupId || it.groupId == targetGroupId }
        .plus(mergedGroup)
        .sortedWith(
            compareByDescending<BlankSlateAnswerGroup> { it.pointsEach }
                .thenByDescending { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun splitBlankSlateMemberFromGroup(
    groups: List<BlankSlateAnswerGroup>,
    groupId: String,
    playerId: String
): List<BlankSlateAnswerGroup> {
    val target = groups.firstOrNull { it.groupId == groupId } ?: return groups
    if (target.size <= 1) return groups
    val extracted = target.members.firstOrNull { it.playerId == playerId } ?: return groups
    val remaining = target.members.filterNot { it.playerId == playerId }
    val updatedExisting = BlankSlateAnswerGroup(
        groupId = if (target.groupId == "bsg_${extracted.playerId}") {
            "bsg_${remaining.first().playerId}"
        } else {
            target.groupId
        },
        displayLabel = pickBlankSlateGroupDisplayLabel(remaining),
        members = remaining
    )
    val standalone = BlankSlateAnswerGroup(
        groupId = "bsg_${extracted.playerId}_${System.nanoTime() % 100000}",
        displayLabel = extracted.rawAnswer.trim(),
        members = listOf(extracted)
    )
    return groups
        .filterNot { it.groupId == groupId }
        .plus(updatedExisting)
        .plus(standalone)
        .sortedWith(
            compareByDescending<BlankSlateAnswerGroup> { it.pointsEach }
                .thenByDescending { it.size }
                .thenBy { it.displayLabel.lowercase() }
        )
}

fun evaluateBlankSlateRound(
    groups: List<BlankSlateAnswerGroup>,
    players: List<BlankSlatePlayer>,
    winTargetPoints: Int = BLANK_SLATE_DEFAULT_WIN_TARGET
): BlankSlateRoundEvaluation {
    val nonEmpty = groups.filter { it.members.isNotEmpty() }
    val pairGroupIds = nonEmpty.filter { it.size == 2 }.map { it.groupId }
    val crowdGroupIds = nonEmpty.filter { it.size >= 3 }.map { it.groupId }

    val awardedByPlayer = linkedMapOf<String, Int>()
    players.forEach { awardedByPlayer[it.id] = 0 }
    nonEmpty.forEach { group ->
        val pts = group.pointsEach
        group.members.forEach { member ->
            awardedByPlayer[member.playerId] = pts
        }
    }

    val projectedPlayers = players.map { player ->
        player.copy(score = player.score + (awardedByPlayer[player.id] ?: 0))
    }

    val eligibleAtTarget = projectedPlayers.filter { it.score >= winTargetPoints }
    var winnerPlayerId: String? = null
    var nextWinTargetPoints = winTargetPoints
    var tiebreakerTriggered = false

    if (eligibleAtTarget.isNotEmpty()) {
        val highestScore = eligibleAtTarget.maxOf { it.score }
        val leaders = eligibleAtTarget.filter { it.score == highestScore }
        if (leaders.size == 1) {
            winnerPlayerId = leaders.first().id
        } else {
            tiebreakerTriggered = true
            nextWinTargetPoints = highestScore + 1
        }
    }

    return BlankSlateRoundEvaluation(
        pairGroupIds = pairGroupIds,
        crowdGroupIds = crowdGroupIds,
        playerPointsAwarded = awardedByPlayer,
        winnerPlayerId = winnerPlayerId,
        nextWinTargetPoints = nextWinTargetPoints,
        tiebreakerTriggered = tiebreakerTriggered
    )
}
