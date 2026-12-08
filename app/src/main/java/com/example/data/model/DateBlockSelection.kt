package com.example.data.model

import kotlin.random.Random

private const val DAY_MILLIS = 86_400_000L
private const val MIN_EPOCH_MILLIS = 1_000_000_000_000L

data class DatedCandidate<T>(
    val value: T,
    val promptKey: String,
    val addedAtMs: Long
)

fun parseRemoteCatalogTimestampMs(remoteId: String, fallbackMs: Long = 0L): Long {
    val parts = remoteId.trim().split('_')
    for (part in parts) {
        val parsed = part.toLongOrNull() ?: continue
        if (parsed >= MIN_EPOCH_MILLIS) {
            return parsed
        }
    }
    return fallbackMs
}

fun promptDateBlock(addedAtMs: Long): Long {
    return if (addedAtMs <= 0L) 0L else addedAtMs / DAY_MILLIS
}

fun <T> pickOldestDateBlockCandidate(
    candidates: List<DatedCandidate<T>>,
    playedKeys: Set<String>,
    playedTimestamps: Map<String, Long> = emptyMap(),
    recentlyUsedKeys: Collection<String> = emptySet(),
    random: Random = Random.Default
): DatedCandidate<T>? {
    if (candidates.isEmpty()) return null

    val unplayed = candidates.filter { it.promptKey !in playedKeys }
    if (unplayed.isNotEmpty()) {
        val byDateBlock = unplayed.groupBy { promptDateBlock(it.addedAtMs) }
        val earliestBlock = byDateBlock.keys.min()
        val earliestPool = byDateBlock.getValue(earliestBlock)
        return earliestPool.random(random)
    }

    val recentSet = recentlyUsedKeys.toSet()
    val eligible = candidates.filter { it.promptKey !in recentSet }.ifEmpty { candidates }
    val ordered = eligible.sortedWith(
        compareBy<DatedCandidate<T>>(
            { playedTimestamps[it.promptKey] ?: 0L },
            { promptDateBlock(it.addedAtMs) },
            { it.addedAtMs }
        )
    )
    val firstPlayedAt = playedTimestamps[ordered.first().promptKey] ?: 0L
    val cohort = if (firstPlayedAt <= 0L) {
        val zeroTs = ordered.filter { (playedTimestamps[it.promptKey] ?: 0L) <= 0L }
        val minBlock = zeroTs.minOf { promptDateBlock(it.addedAtMs) }
        zeroTs.filter { promptDateBlock(it.addedAtMs) == minBlock }
    } else {
        val cohortSize = (ordered.size / 3).coerceIn(1, 8)
        ordered.take(cohortSize)
    }
    return cohort.random(random)
}

fun <T> orderByOldestDateBlocksShuffled(
    candidates: List<DatedCandidate<T>>,
    playedKeys: Set<String>,
    playedTimestamps: Map<String, Long> = emptyMap(),
    random: Random = Random.Default
): List<T> {
    if (candidates.isEmpty()) return emptyList()

    val (unplayed, played) = candidates.partition { it.promptKey !in playedKeys }

    val unplayedOrdered = if (unplayed.isEmpty()) {
        emptyList()
    } else {
        unplayed
            .groupBy { promptDateBlock(it.addedAtMs) }
            .toSortedMap()
            .values
            .flatMap { block -> block.shuffled(random).map { it.value } }
    }

    val playedOrdered = if (played.isEmpty()) {
        emptyList()
    } else {
        val sortedPlayed = played.sortedWith(
            compareBy<DatedCandidate<T>>(
                { playedTimestamps[it.promptKey] ?: 0L },
                { promptDateBlock(it.addedAtMs) },
                { it.addedAtMs }
            )
        )
        val (legacyZero, timestamped) = sortedPlayed.partition { (playedTimestamps[it.promptKey] ?: 0L) <= 0L }
        val legacyOrdered = if (legacyZero.isEmpty()) {
            emptyList()
        } else {
            legacyZero
                .groupBy { promptDateBlock(it.addedAtMs) }
                .toSortedMap()
                .values
                .flatMap { block -> block.shuffled(random).map { it.value } }
        }
        val cohortSize = (timestamped.size / 4).coerceIn(1, 10)
        val timestampedOrdered = if (timestamped.isEmpty()) {
            emptyList()
        } else {
            timestamped
                .chunked(cohortSize)
                .flatMap { cohort -> cohort.shuffled(random).map { it.value } }
        }
        legacyOrdered + timestampedOrdered
    }

    return unplayedOrdered + playedOrdered
}
