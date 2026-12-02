package com.example.data.model

import kotlin.random.Random

enum class MafiaFaction(val label: String) {
    MAFIA("Mafia Team"),
    TOWN("Town Team"),
    NEUTRAL("Neutral")
}

enum class MafiaRole(
    val displayName: String,
    val faction: MafiaFaction,
    val shortTagline: String,
    val roleDescription: String,
    val detectiveResultIsMafia: Boolean
) {
    MAFIA(
        displayName = "Mafia",
        faction = MafiaFaction.MAFIA,
        shortTagline = "Eliminate Town at night",
        roleDescription = "Blend in during the Day. Each Night, quietly agree with any fellow Mafia on one living player to eliminate.",
        detectiveResultIsMafia = true
    ),
    GODFATHER(
        displayName = "Godfather",
        faction = MafiaFaction.MAFIA,
        shortTagline = "Mafia boss · looks Innocent",
        roleDescription = "You lead the Mafia at Night to eliminate Town players, but if the Detective checks you, you appear Innocent!",
        detectiveResultIsMafia = false
    ),
    DOCTOR(
        displayName = "Doctor",
        faction = MafiaFaction.TOWN,
        shortTagline = "Save 1 player each night",
        roleDescription = "Each Night, silently pick one living player (including yourself) to protect from Mafia—just never the same person two nights in a row.",
        detectiveResultIsMafia = false
    ),
    DETECTIVE(
        displayName = "Detective",
        faction = MafiaFaction.TOWN,
        shortTagline = "Inspect 1 player at night",
        roleDescription = "Each Night, point to one living player to learn whether they are Mafia or Innocent (watch out—the Godfather reads as Innocent!).",
        detectiveResultIsMafia = false
    ),
    VILLAGER(
        displayName = "Villager",
        faction = MafiaFaction.TOWN,
        shortTagline = "Spot clues & vote Mafia",
        roleDescription = "You have no Night ability. Listen closely during Day discussions, catch bluffs, and vote out the Mafia.",
        detectiveResultIsMafia = false
    ),
    JESTER(
        displayName = "Jester",
        faction = MafiaFaction.NEUTRAL,
        shortTagline = "Win if Town votes you out",
        roleDescription = "You win solo immediately if the Town votes to eliminate you during the Day! Act suspicious enough to draw votes without dying at Night.",
        detectiveResultIsMafia = false
    ),
    MAYOR(
        displayName = "Mayor",
        faction = MafiaFaction.TOWN,
        shortTagline = "2× vote weight when revealed",
        roleDescription = "You are on the Town team. During any Day vote, you may reveal your Mayor role so your vote counts double.",
        detectiveResultIsMafia = false
    )
}

enum class MafiaEliminationReason {
    NIGHT_KILL,
    DAY_VOTE
}

enum class MafiaWinner(val title: String) {
    TOWN("Town Wins!"),
    MAFIA("Mafia Wins!"),
    JESTER("Jester Wins!")
}

enum class MafiaPhase {
    SETUP,
    PASS_AND_REVEAL,
    MODERATOR_HANDOFF,
    NIGHT_MAFIA,
    NIGHT_DOCTOR,
    NIGHT_DETECTIVE,
    MORNING_NEWS,
    DAY_DISCUSSION_VOTE,
    GAME_OVER
}

data class MafiaPlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val role: MafiaRole,
    val isAlive: Boolean = true,
    val hasViewedRole: Boolean = false,
    val isMayorRevealed: Boolean = false,
    val eliminatedRound: Int? = null,
    val eliminatedReason: MafiaEliminationReason? = null
)

data class MafiaRoleConfig(
    val mafiaCount: Int = 1,
    val includeDoctor: Boolean = true,
    val includeDetective: Boolean = true,
    val includeGodfather: Boolean = false,
    val includeJester: Boolean = false,
    val includeMayor: Boolean = false
)

data class MafiaNightResolution(
    val updatedPlayers: List<MafiaPlayer>,
    val eliminatedPlayer: MafiaPlayer?,
    val wasSaved: Boolean,
    val logEntry: String
)

const val MIN_MAFIA_PLAYERS = 4

fun recommendedMafiaCount(playerCount: Int): Int {
    return when {
        playerCount <= 6 -> 1
        playerCount <= 10 -> 2
        else -> 3
    }
}

fun maxAllowedMafiaCount(playerCount: Int): Int {
    if (playerCount < MIN_MAFIA_PLAYERS) return 1
    // Mafia must always be strictly fewer than non-Mafia at start
    return ((playerCount - 1) / 2).coerceAtLeast(1)
}

fun validateMafiaRoleConfig(playerCount: Int, config: MafiaRoleConfig): String? {
    if (playerCount < MIN_MAFIA_PLAYERS) {
        return "Add at least $MIN_MAFIA_PLAYERS players (5+ recommended) to play Mafia."
    }
    if (config.mafiaCount < 1) {
        return "At least 1 Mafia role is required."
    }
    if (config.mafiaCount > maxAllowedMafiaCount(playerCount)) {
        return "Too many Mafia for $playerCount players (max ${maxAllowedMafiaCount(playerCount)})."
    }
    val nonMafiaSpecials = listOf(
        config.includeDoctor,
        config.includeDetective,
        config.includeJester,
        config.includeMayor
    ).count { it }
    val requiredSlots = config.mafiaCount + nonMafiaSpecials
    if (requiredSlots > playerCount) {
        return "Too many special roles for $playerCount players — turn off a bonus role or add players."
    }
    val townCount = playerCount - config.mafiaCount - (if (config.includeJester) 1 else 0)
    if (townCount < 1) {
        return "At least 1 Town player is required."
    }
    return null
}

fun buildMafiaRolePool(playerCount: Int, config: MafiaRoleConfig): List<MafiaRole> {
    val error = validateMafiaRoleConfig(playerCount, config)
    require(error == null) { error ?: "Invalid Mafia configuration" }

    val pool = mutableListOf<MafiaRole>()
    if (config.includeGodfather && config.mafiaCount >= 1) {
        pool.add(MafiaRole.GODFATHER)
        repeat(config.mafiaCount - 1) { pool.add(MafiaRole.MAFIA) }
    } else {
        repeat(config.mafiaCount) { pool.add(MafiaRole.MAFIA) }
    }

    if (config.includeDoctor) pool.add(MafiaRole.DOCTOR)
    if (config.includeDetective) pool.add(MafiaRole.DETECTIVE)
    if (config.includeMayor) pool.add(MafiaRole.MAYOR)
    if (config.includeJester) pool.add(MafiaRole.JESTER)

    while (pool.size < playerCount) {
        pool.add(MafiaRole.VILLAGER)
    }
    return pool
}

fun dealMafiaPlayers(
    playerNames: List<String>,
    config: MafiaRoleConfig,
    random: Random = Random.Default
): List<MafiaPlayer> {
    val shuffledRoles = buildMafiaRolePool(playerNames.size, config).shuffled(random)
    return playerNames.mapIndexed { index, name ->
        MafiaPlayer(
            id = "mafia_p_${index}_${name.hashCode()}",
            name = name.trim(),
            circleIndex = index,
            role = shuffledRoles[index]
        )
    }
}

fun evaluateMafiaWinner(
    players: List<MafiaPlayer>,
    justEliminatedDayVotePlayer: MafiaPlayer? = null
): Pair<MafiaWinner, String>? {
    if (justEliminatedDayVotePlayer?.role == MafiaRole.JESTER) {
        return MafiaWinner.JESTER to
            "${justEliminatedDayVotePlayer.name} was the Jester and tricked the Town into voting them out!"
    }

    val living = players.filter { it.isAlive }
    val livingMafia = living.count { it.role.faction == MafiaFaction.MAFIA }
    val livingNonMafia = living.count { it.role.faction != MafiaFaction.MAFIA }

    return when {
        livingMafia == 0 ->
            MafiaWinner.TOWN to "All Mafia members have been eliminated."
        livingMafia >= livingNonMafia ->
            MafiaWinner.MAFIA to "The Mafia now equals or outnumbers the remaining players."
        else -> null
    }
}

fun resolveMafiaNight(
    players: List<MafiaPlayer>,
    mafiaTargetId: String?,
    doctorSaveId: String?,
    roundNumber: Int
): MafiaNightResolution {
    val target = players.firstOrNull { it.id == mafiaTargetId && it.isAlive }
    if (target == null) {
        return MafiaNightResolution(
            updatedPlayers = players,
            eliminatedPlayer = null,
            wasSaved = false,
            logEntry = "Night $roundNumber: No one was eliminated."
        )
    }

    if (doctorSaveId != null && doctorSaveId == target.id) {
        return MafiaNightResolution(
            updatedPlayers = players,
            eliminatedPlayer = null,
            wasSaved = true,
            logEntry = "Night $roundNumber: Doctor saved ${target.name} from elimination."
        )
    }

    val updated = players.map { player ->
        if (player.id == target.id) {
            player.copy(
                isAlive = false,
                eliminatedRound = roundNumber,
                eliminatedReason = MafiaEliminationReason.NIGHT_KILL
            )
        } else {
            player
        }
    }
    val eliminated = updated.first { it.id == target.id }
    return MafiaNightResolution(
        updatedPlayers = updated,
        eliminatedPlayer = eliminated,
        wasSaved = false,
        logEntry = "Night $roundNumber: ${eliminated.name} was eliminated (${eliminated.role.displayName})."
    )
}
