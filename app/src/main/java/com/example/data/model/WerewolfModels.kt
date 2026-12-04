package com.example.data.model

import kotlin.random.Random

const val MIN_WEREWOLF_PLAYERS = 3
const val MAX_WEREWOLF_PLAYERS = 10
const val WEREWOLF_CENTER_CARD_COUNT = 3
const val WEREWOLF_NIGHT_BUFFER_SECONDS = 3
const val WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS = 3

enum class WerewolfTeam(val label: String) {
    VILLAGE("Village Team"),
    EVIL("Evil Team"),
    INDEPENDENT("Independent")
}

enum class WerewolfRole(
    val displayName: String,
    val team: WerewolfTeam,
    val maxCards: Int,
    val wakeOrder: Int?,
    val summary: String,
    val nightPrompt: String
) {
    WEREWOLF(
        displayName = "Werewolf",
        team = WerewolfTeam.EVIL,
        maxCards = 2,
        wakeOrder = 1,
        summary = "Sees other Werewolves during the Night turn. If alone, peeks at 1 Center card.",
        nightPrompt = "Look for any fellow Werewolves below. If you are the Lone Wolf, tap 1 Center card to peek at it."
    ),
    MINION(
        displayName = "Minion",
        team = WerewolfTeam.EVIL,
        maxCards = 1,
        wakeOrder = 2,
        summary = "Learns who the Werewolves are during Night. Helps Evil survive without Wolves knowing them.",
        nightPrompt = "Learn which players hold Werewolf cards and protect them during Day discussion."
    ),
    SEER(
        displayName = "Seer",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = 3,
        summary = "May look at 1 other player's starting card OR 2 Center cards during the night.",
        nightPrompt = "Choose ONE action: view 1 other player's card, or peek at 2 Center cards."
    ),
    ROBBER(
        displayName = "Robber",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = 4,
        summary = "May swap their card with another player's card, then view their new role.",
        nightPrompt = "Optionally tap 1 other player to steal their card and immediately see your new role."
    ),
    TROUBLEMAKER(
        displayName = "Troublemaker",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = 5,
        summary = "May swap the cards of 2 other players without looking at either one.",
        nightPrompt = "Optionally select 2 other players to silently swap their cards after Robber acts."
    ),
    DRUNK(
        displayName = "Drunk",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = 6,
        summary = "Must swap their card with 1 Center card without looking at their new card.",
        nightPrompt = "Tap 1 Center card to blindly swap your card with it."
    ),
    INSOMNIAC(
        displayName = "Insomniac",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = 7,
        summary = "Checks their own final card right before dawn to see whether it was swapped.",
        nightPrompt = "Complete a Night Watch decoy now; you will inspect your final role in the Morning Check pass."
    ),
    VILLAGER(
        displayName = "Villager",
        team = WerewolfTeam.VILLAGE,
        maxCards = 3,
        wakeOrder = null,
        summary = "No night swap ability. Uses decoy Night Watch taps so other players cannot read your turn.",
        nightPrompt = "Tap 2 Night Watch seals to keep your turn timing identical to active night roles."
    ),
    TANNER(
        displayName = "Tanner",
        team = WerewolfTeam.INDEPENDENT,
        maxCards = 1,
        wakeOrder = null,
        summary = "Hates their job and wins ONLY if they are voted out during the day.",
        nightPrompt = "Tap 2 Night Watch seals to blend in, then convince the Village to eliminate you."
    ),
    HUNTER(
        displayName = "Hunter",
        team = WerewolfTeam.VILLAGE,
        maxCards = 1,
        wakeOrder = null,
        summary = "If voted out during the day, the player the Hunter voted for is also eliminated.",
        nightPrompt = "Tap 2 Night Watch seals to blend in and listen carefully during Day debate."
    );

    val wakesAtNight: Boolean
        get() = wakeOrder != null

    companion object {
        val canonicalNightWakeOrder: List<WerewolfRole> = listOf(
            WEREWOLF,
            MINION,
            SEER,
            ROBBER,
            TROUBLEMAKER,
            DRUNK,
            INSOMNIAC
        )
    }
}

enum class WerewolfPhase {
    SETUP,
    ROLE_REVEAL_HANDOFF,
    ROLE_REVEAL_CARD,
    NIGHT_READY,
    NIGHT_INTRO_PAUSE,
    NIGHT_PASS_HANDOFF,
    NIGHT_PASS_TURN,
    NIGHT_MORNING_INTRO,
    NIGHT_DAWN_PAUSE,
    DAY_DISCUSSION,
    VOTE_HANDOFF,
    VOTE_PICK,
    RESULTS
}

enum class WerewolfNightStage {
    PASS_ONE_ACTIONS,
    MORNING_CHECK
}

enum class WerewolfWinningSide(val title: String) {
    VILLAGE("Village Team Wins!"),
    WEREWOLVES("Werewolf Team Wins!"),
    TANNER_SOLO("Tanner Wins Alone!"),
    TANNER_AND_VILLAGE("Tanner & Village Both Win!"),
    MINION_EVIL("Evil Team (Minion) Wins!"),
    NOBODY_ALL_LOSE("Village Misvoted — Nobody Wins!")
}

data class WerewolfPlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val initialRole: WerewolfRole,
    val currentRole: WerewolfRole
)

data class WerewolfDeckCounts(
    val counts: Map<WerewolfRole, Int> = recommendedWerewolfCounts(3)
) {
    fun countOf(role: WerewolfRole): Int = (counts[role] ?: 0).coerceIn(0, role.maxCards)

    val totalCards: Int
        get() = WerewolfRole.entries.sumOf { countOf(it) }

    fun withRoleCount(role: WerewolfRole, newCount: Int): WerewolfDeckCounts {
        val updated = counts.toMutableMap()
        updated[role] = newCount.coerceIn(0, role.maxCards)
        return WerewolfDeckCounts(updated)
    }

    fun toCardPool(): List<WerewolfRole> {
        val pool = mutableListOf<WerewolfRole>()
        WerewolfRole.entries.forEach { role ->
            repeat(countOf(role)) {
                pool.add(role)
            }
        }
        return pool
    }

    fun canonicalActiveNightQueue(): List<WerewolfRole> =
        WerewolfRole.canonicalNightWakeOrder.filter { countOf(it) > 0 }
}

data class WerewolfDeal(
    val players: List<WerewolfPlayer>,
    val centerCards: List<WerewolfRole>
)

data class WerewolfResultSummary(
    val winningSide: WerewolfWinningSide,
    val winReason: String,
    val eliminatedPlayerIds: Set<String>,
    val hunterTriggeredByIds: Set<String>,
    val voteCountsByPlayerId: Map<String, Int>,
    val votesByVoterId: Map<String, String>
)

fun recommendedWerewolfCounts(playerCount: Int): Map<WerewolfRole, Int> {
    val clamped = playerCount.coerceIn(MIN_WEREWOLF_PLAYERS, MAX_WEREWOLF_PLAYERS)
    return when (clamped) {
        3 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.VILLAGER to 1
        )
        4 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.VILLAGER to 1
        )
        5 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.VILLAGER to 1
        )
        6 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.MINION to 1,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.VILLAGER to 1
        )
        7 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.MINION to 1,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.TANNER to 1,
            WerewolfRole.HUNTER to 1
        )
        8 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.MINION to 1,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.TANNER to 1,
            WerewolfRole.HUNTER to 1,
            WerewolfRole.VILLAGER to 1
        )
        9 -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.MINION to 1,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.TANNER to 1,
            WerewolfRole.HUNTER to 1,
            WerewolfRole.VILLAGER to 2
        )
        else -> mapOf(
            WerewolfRole.WEREWOLF to 2,
            WerewolfRole.MINION to 1,
            WerewolfRole.SEER to 1,
            WerewolfRole.ROBBER to 1,
            WerewolfRole.TROUBLEMAKER to 1,
            WerewolfRole.DRUNK to 1,
            WerewolfRole.INSOMNIAC to 1,
            WerewolfRole.TANNER to 1,
            WerewolfRole.HUNTER to 1,
            WerewolfRole.VILLAGER to 3
        )
    }
}

fun validateWerewolfSetup(playerCount: Int, deckCounts: WerewolfDeckCounts): String? {
    if (playerCount < MIN_WEREWOLF_PLAYERS) {
        return "Add at least $MIN_WEREWOLF_PLAYERS players to play One Night Ultimate Werewolf."
    }
    if (playerCount > MAX_WEREWOLF_PLAYERS) {
        return "Maximum $MAX_WEREWOLF_PLAYERS players supported for this role deck."
    }
    val requiredTotal = playerCount + WEREWOLF_CENTER_CARD_COUNT
    val currentTotal = deckCounts.totalCards
    if (currentTotal < requiredTotal) {
        val diff = requiredTotal - currentTotal
        return "Select $diff more role card${if (diff == 1) "" else "s"} ($currentTotal / $requiredTotal needed)."
    }
    if (currentTotal > requiredTotal) {
        val diff = currentTotal - requiredTotal
        return "Remove $diff role card${if (diff == 1) "" else "s"} ($currentTotal / $requiredTotal needed)."
    }
    return null
}

fun dealWerewolfGame(
    playerNames: List<String>,
    deckCounts: WerewolfDeckCounts,
    random: Random = Random.Default
): WerewolfDeal {
    val err = validateWerewolfSetup(playerNames.size, deckCounts)
    require(err == null) { err ?: "Invalid One Night Werewolf setup" }

    val shuffled = deckCounts.toCardPool().shuffled(random)
    val players = playerNames.mapIndexed { idx, rawName ->
        val role = shuffled[idx]
        WerewolfPlayer(
            id = "onuw_p_${idx}_${rawName.trim().lowercase().hashCode()}",
            name = rawName.trim(),
            circleIndex = idx,
            initialRole = role,
            currentRole = role
        )
    }
    val centerCards = shuffled.subList(playerNames.size, playerNames.size + WEREWOLF_CENTER_CARD_COUNT)
    return WerewolfDeal(players = players, centerCards = centerCards)
}

fun applyRobberSwap(
    players: List<WerewolfPlayer>,
    robberPlayerId: String,
    targetPlayerId: String
): Pair<List<WerewolfPlayer>, WerewolfRole?> {
    val robber = players.firstOrNull { it.id == robberPlayerId } ?: return players to null
    val target = players.firstOrNull { it.id == targetPlayerId && it.id != robberPlayerId }
        ?: return players to null

    val robberNewRole = target.currentRole
    val targetNewRole = robber.currentRole
    val updated = players.map { p ->
        when (p.id) {
            robber.id -> p.copy(currentRole = robberNewRole)
            target.id -> p.copy(currentRole = targetNewRole)
            else -> p
        }
    }
    return updated to robberNewRole
}

fun applyTroublemakerSwap(
    players: List<WerewolfPlayer>,
    firstTargetId: String,
    secondTargetId: String
): List<WerewolfPlayer> {
    if (firstTargetId == secondTargetId) return players
    val first = players.firstOrNull { it.id == firstTargetId } ?: return players
    val second = players.firstOrNull { it.id == secondTargetId } ?: return players

    return players.map { p ->
        when (p.id) {
            first.id -> p.copy(currentRole = second.currentRole)
            second.id -> p.copy(currentRole = first.currentRole)
            else -> p
        }
    }
}

fun applyDrunkSwap(
    players: List<WerewolfPlayer>,
    centerCards: List<WerewolfRole>,
    drunkPlayerId: String,
    centerIndex: Int
): Pair<List<WerewolfPlayer>, List<WerewolfRole>> {
    if (centerIndex !in centerCards.indices) return players to centerCards
    val drunk = players.firstOrNull { it.id == drunkPlayerId } ?: return players to centerCards

    val oldDrunkRole = drunk.currentRole
    val oldCenterRole = centerCards[centerIndex]
    val updatedPlayers = players.map { p ->
        if (p.id == drunk.id) p.copy(currentRole = oldCenterRole) else p
    }
    val updatedCenter = centerCards.mapIndexed { idx, role ->
        if (idx == centerIndex) oldDrunkRole else role
    }
    return updatedPlayers to updatedCenter
}

/**
 * Executes recorded Night intents in strict canonical One Night Ultimate Werewolf wake order:
 * Robber (#4) -> Troublemaker (#5) -> Drunk (#6), regardless of player seating order.
 */
fun resolveCanonicalNightSwaps(
    players: List<WerewolfPlayer>,
    centerCards: List<WerewolfRole>,
    robberTargetPlayerId: String?,
    troublemakerSelectedIds: List<String>,
    drunkCenterIndex: Int?
): WerewolfDeal {
    var updatedPlayers = players.map { it.copy(currentRole = it.initialRole) }
    var updatedCenter = centerCards.toList()

    if (robberTargetPlayerId != null) {
        val robber = updatedPlayers.firstOrNull { it.initialRole == WerewolfRole.ROBBER }
        if (robber != null && robber.id != robberTargetPlayerId) {
            val (afterRobber, _) = applyRobberSwap(updatedPlayers, robber.id, robberTargetPlayerId)
            updatedPlayers = afterRobber
        }
    }

    if (troublemakerSelectedIds.size == 2) {
        updatedPlayers = applyTroublemakerSwap(
            players = updatedPlayers,
            firstTargetId = troublemakerSelectedIds[0],
            secondTargetId = troublemakerSelectedIds[1]
        )
    }

    if (drunkCenterIndex != null) {
        val drunk = updatedPlayers.firstOrNull { it.initialRole == WerewolfRole.DRUNK }
        if (drunk != null) {
            val (afterDrunkPlayers, afterDrunkCenter) = applyDrunkSwap(
                players = updatedPlayers,
                centerCards = updatedCenter,
                drunkPlayerId = drunk.id,
                centerIndex = drunkCenterIndex
            )
            updatedPlayers = afterDrunkPlayers
            updatedCenter = afterDrunkCenter
        }
    }

    return WerewolfDeal(players = updatedPlayers, centerCards = updatedCenter)
}

fun evaluateWerewolfGameResult(
    players: List<WerewolfPlayer>,
    votesByVoterId: Map<String, String>
): WerewolfResultSummary {
    val voteCounts = players.associate { it.id to 0 }.toMutableMap()
    votesByVoterId.forEach { (voterId, targetId) ->
        if (voterId != targetId && voteCounts.containsKey(targetId)) {
            voteCounts[targetId] = (voteCounts[targetId] ?: 0) + 1
        }
    }

    val maxVotes = voteCounts.values.maxOrNull() ?: 0
    val initialEliminated = if (maxVotes >= 2) {
        voteCounts.filterValues { it == maxVotes }.keys.toMutableSet()
    } else {
        mutableSetOf()
    }

    val hunterTriggeredBy = mutableSetOf<String>()
    val processingQueue = ArrayDeque(initialEliminated)
    while (processingQueue.isNotEmpty()) {
        val deadId = processingQueue.removeFirst()
        val deadPlayer = players.firstOrNull { it.id == deadId } ?: continue
        if (deadPlayer.currentRole == WerewolfRole.HUNTER && deadId !in hunterTriggeredBy) {
            hunterTriggeredBy.add(deadId)
            val hunterTargetId = votesByVoterId[deadId]
            if (hunterTargetId != null && hunterTargetId != deadId && initialEliminated.add(hunterTargetId)) {
                processingQueue.addLast(hunterTargetId)
            }
        }
    }

    val eliminatedPlayers = players.filter { it.id in initialEliminated }
    val finalWerewolves = players.filter { it.currentRole == WerewolfRole.WEREWOLF }
    val finalMinions = players.filter { it.currentRole == WerewolfRole.MINION }

    val werewolfDied = eliminatedPlayers.any { it.currentRole == WerewolfRole.WEREWOLF }
    val tannerDied = eliminatedPlayers.any { it.currentRole == WerewolfRole.TANNER }

    val (winningSide, winReason) = when {
        tannerDied && werewolfDied -> {
            val tannerNames = eliminatedPlayers.filter { it.currentRole == WerewolfRole.TANNER }.joinToString(", ") { it.name }
            WerewolfWinningSide.TANNER_AND_VILLAGE to
                "Both the Tanner ($tannerNames) and a Werewolf were eliminated, so Tanner and Village share the win!"
        }
        tannerDied -> {
            val tannerNames = eliminatedPlayers.filter { it.currentRole == WerewolfRole.TANNER }.joinToString(", ") { it.name }
            WerewolfWinningSide.TANNER_SOLO to
                "The Tanner ($tannerNames) was eliminated and no Werewolf died—Tanner wins alone!"
        }
        werewolfDied -> {
            val wolfNames = eliminatedPlayers.filter { it.currentRole == WerewolfRole.WEREWOLF }.joinToString(", ") { it.name }
            WerewolfWinningSide.VILLAGE to
                "The Village caught Werewolf $wolfNames!"
        }
        finalWerewolves.isNotEmpty() -> {
            val survivingWolves = finalWerewolves.joinToString(", ") { it.name }
            val noKillNote = if (initialEliminated.isEmpty()) " (everyone received at most 1 vote)" else ""
            WerewolfWinningSide.WEREWOLVES to
                "No Werewolf was eliminated$noKillNote. Surviving Werewolves: $survivingWolves."
        }
        initialEliminated.isEmpty() -> {
            WerewolfWinningSide.VILLAGE to
                "All Werewolves were in the Center, and nobody was eliminated (max 1 vote each)!"
        }
        finalMinions.isNotEmpty() -> {
            val minionNames = finalMinions.joinToString(", ") { it.name }
            WerewolfWinningSide.MINION_EVIL to
                "No Werewolves were among players, yet the Village eliminated someone instead of passing—Minion ($minionNames) wins!"
        }
        else -> {
            val wrongNames = eliminatedPlayers.joinToString(", ") { it.name }
            WerewolfWinningSide.NOBODY_ALL_LOSE to
                "No Werewolves were in players' hands, yet $wrongNames was eliminated!"
        }
    }

    return WerewolfResultSummary(
        winningSide = winningSide,
        winReason = winReason,
        eliminatedPlayerIds = initialEliminated.toSet(),
        hunterTriggeredByIds = hunterTriggeredBy.toSet(),
        voteCountsByPlayerId = voteCounts.toMap(),
        votesByVoterId = votesByVoterId.toMap()
    )
}
