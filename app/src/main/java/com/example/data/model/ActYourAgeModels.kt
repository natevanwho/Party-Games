package com.example.data.model

import kotlin.math.abs

const val MIN_ACT_YOUR_AGE_PLAYERS = 3
const val ACT_YOUR_AGE_HAND_SIZE = 5
const val MIN_ACT_YOUR_AGE = 1
const val MAX_ACT_YOUR_AGE = 100

enum class ActYourAgePhase {
    SETUP,
    ACTOR_REVEAL,
    QUESTION_HANDOFF,
    QUESTION_PICK,
    QUESTION_READOUT,
    GUESS_HANDOFF,
    GUESS_INPUT,
    TURN_RESULTS,
    GAME_OVER
}

data class ActYourAgePlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val score: Int = 0,
    val closestWins: Int = 0,
    val exactHitsAsGuesser: Int = 0,
    val exactBonusesAsActor: Int = 0
)

data class ActYourAgeQuestionCard(
    val id: String,
    val category: String,
    val question: String,
    val addedAtMs: Long = 0L
)

data class ActYourAgeAskedLog(
    val guesserId: String,
    val guesserName: String,
    val question: String
)

data class ActYourAgeGuessOutcome(
    val playerId: String,
    val playerName: String,
    val guessedAge: Int,
    val distance: Int,
    val isClosestWinner: Boolean,
    val isExactHit: Boolean,
    val pointsAwarded: Int
)

data class ActYourAgeTurnResult(
    val turnNumber: Int,
    val rotationNumber: Int,
    val actorId: String,
    val actorName: String,
    val secretAge: Int,
    val closestPlayerIds: Set<String>,
    val minDistance: Int,
    val exactMatchAwardedToActor: Boolean,
    val guessOutcomes: List<ActYourAgeGuessOutcome>,
    val askedQuestions: List<ActYourAgeAskedLog>,
    val exactMatchCount: Int = 0,
    val actorMissedPenalty: Boolean = false,
    val actorPointsDelta: Int = 0
)

data class ActYourAgeHandDrawResult(
    val updatedHand: List<ActYourAgeQuestionCard>,
    val updatedDrawPile: List<ActYourAgeQuestionCard>,
    val updatedDiscardPile: List<ActYourAgeQuestionCard>,
    val drawnReplacementCard: ActYourAgeQuestionCard?
)

fun ageBracketLabelAndTip(age: Int): Pair<String, String> = when (age) {
    in 1..4 -> "Toddler / Preschool ($age)" to "Short simple sentences, big curiosity, naps, and favorite snacks."
    in 5..9 -> "Elementary Kid ($age)" to "Recess games, cartoons, losing teeth, and big enthusiasm."
    in 10..13 -> "Pre-Teen ($age)" to "Growing independence, weekend hobbies, friends, and favorite shows."
    in 14..18 -> "Teenager ($age)" to "High school life, learning to drive, late nights, and hanging out."
    in 19..25 -> "Young Adult ($age)" to "First apartment energy, takeout, staying out late, figuring life out."
    in 26..39 -> "Thirties Vibe ($age)" to "Busy schedules, strong coffee opinions, errands, and hosting friends."
    in 40..59 -> "Mid-Life Pro ($age)" to "Classic music nostalgia, practical advice, comfort routines, and travel."
    in 60..79 -> "Golden Years ($age)" to "Unrushed mornings, lifetime stories, favorite hobbies, and early dinners."
    else -> "Legend Status ($age)" to "Decades of perspective, sharp wit, zero rush, and bold honesty."
}

/**
 * Replaces the single played card in [currentHand] while keeping the other 4 cards untouched.
 * If [drawPile] runs empty, only [discardPile] is shuffled back into [drawPile] so cards
 * sitting in any player's active hand are never duplicated.
 */
fun playCardAndDrawReplacement(
    currentHand: List<ActYourAgeQuestionCard>,
    playedCardId: String,
    drawPile: List<ActYourAgeQuestionCard>,
    discardPile: List<ActYourAgeQuestionCard>
): ActYourAgeHandDrawResult {
    val playedCard = currentHand.firstOrNull { it.id == playedCardId }
        ?: return ActYourAgeHandDrawResult(
            updatedHand = currentHand,
            updatedDrawPile = drawPile,
            updatedDiscardPile = discardPile,
            drawnReplacementCard = null
        )

    val keptCards = currentHand.filterNot { it.id == playedCardId }
    var nextDraw = drawPile
    var nextDiscard = discardPile + playedCard

    if (nextDraw.isEmpty() && nextDiscard.isNotEmpty()) {
        // Keep the just-played card out if other discards exist so it doesn't bounce back immediately.
        val recyclable = discardPile.ifEmpty { nextDiscard }
        nextDraw = recyclable.shuffled()
        nextDiscard = if (discardPile.isNotEmpty()) listOf(playedCard) else emptyList()
    }

    val replacement = nextDraw.firstOrNull()
    val remainingDraw = if (replacement != null) nextDraw.drop(1) else emptyList()
    val updatedHand = if (replacement != null) keptCards + replacement else keptCards

    return ActYourAgeHandDrawResult(
        updatedHand = updatedHand,
        updatedDrawPile = remainingDraw,
        updatedDiscardPile = nextDiscard,
        drawnReplacementCard = replacement
    )
}

/**
 * Computes Act Your Age turn scoring:
 * - Closest non-exact guesser(s) earn +1 point each (ties both get +1 point).
 * - Exact age guess (distance == 0) earns +2 points for the guesser.
 * - Actor earns +1 point for each exact guesser.
 * - If nobody guesses within 10 years (minDistance > 10), Actor loses 1 point (-1).
 */
fun scoreActYourAgeTurn(
    turnNumber: Int,
    rotationNumber: Int,
    actor: ActYourAgePlayer,
    secretAge: Int,
    guessers: List<ActYourAgePlayer>,
    guesses: Map<String, Int>,
    askedQuestions: List<ActYourAgeAskedLog>
): ActYourAgeTurnResult {
    val distances = guessers.mapNotNull { player ->
        val guessed = guesses[player.id] ?: return@mapNotNull null
        player to abs(guessed - secretAge)
    }
    val minDistance = distances.minOfOrNull { it.second } ?: Int.MAX_VALUE
    val closestIds = distances
        .filter { it.second == minDistance }
        .map { it.first.id }
        .toSet()
    val exactMatchCount = distances.count { it.second == 0 }
    val exactHitAwarded = exactMatchCount > 0
    val actorMissedPenalty = distances.isNotEmpty() && minDistance > 10
    val actorPointsDelta = when {
        exactMatchCount > 0 -> exactMatchCount
        actorMissedPenalty -> -1
        else -> 0
    }

    val outcomes = distances
        .sortedWith(compareBy<Pair<ActYourAgePlayer, Int>> { it.second }.thenBy { it.first.circleIndex })
        .map { (player, distance) ->
            val isClosest = player.id in closestIds
            val isExact = distance == 0
            val points = when {
                isExact -> 2
                isClosest -> 1
                else -> 0
            }
            ActYourAgeGuessOutcome(
                playerId = player.id,
                playerName = player.name,
                guessedAge = guesses.getValue(player.id),
                distance = distance,
                isClosestWinner = isClosest,
                isExactHit = isExact,
                pointsAwarded = points
            )
        }

    return ActYourAgeTurnResult(
        turnNumber = turnNumber,
        rotationNumber = rotationNumber,
        actorId = actor.id,
        actorName = actor.name,
        secretAge = secretAge,
        closestPlayerIds = closestIds,
        minDistance = minDistance,
        exactMatchAwardedToActor = exactHitAwarded,
        guessOutcomes = outcomes,
        askedQuestions = askedQuestions,
        exactMatchCount = exactMatchCount,
        actorMissedPenalty = actorMissedPenalty,
        actorPointsDelta = actorPointsDelta
    )
}
