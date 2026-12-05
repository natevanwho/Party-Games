package com.example.data.room

import android.net.Uri
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.WordItem

enum class RoomGameType(val wireValue: String) {
    JUST_ONE("just_one"),
    ACT_YOUR_AGE("act_your_age");

    companion object {
        fun fromWire(value: String?): RoomGameType = when (value) {
            "act_your_age" -> ACT_YOUR_AGE
            else -> JUST_ONE
        }
    }
}

enum class RoomConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class RoomSeat(
    val playerId: String,
    val playerName: String,
    val seatIndex: Int,
    val isHost: Boolean,
    val connected: Boolean
)

data class JustOneRoomWriterStatus(
    val seatIndex: Int,
    val playerId: String,
    val name: String,
    val cluesSubmitted: Boolean,
    val skipped: Boolean
)

data class JustOneRoomClue(
    val id: String,
    val writerName: String,
    val rawText: String,
    val isAutoCanceled: Boolean,
    val isManuallyOverridden: Boolean,
    val isCanceled: Boolean
)

data class JustOneRoomSurvivingClue(
    val id: String = "",
    val writerName: String = "",
    val rawText: String
)

data class JustOneRoomHistoryRecord(
    val cardNumber: Int,
    val guesserName: String,
    val mysteryWord: String,
    val outcome: String,
    val survivingClues: List<String>,
    val canceledClues: List<String>
)

data class JustOneRoomProjection(
    val phase: String,
    val deckLengthMode: String,
    val cardNumberInGame: Int,
    val deckTotalCards: Int,
    val deckRemaining: Int,
    val wonCount: Int,
    val guesserSeatIndex: Int,
    val guesserName: String,
    val isGuesser: Boolean,
    val cluesPerWriter: Int,
    val chosenSlotNumber: Int?,
    val mysteryWord: String?,
    val mysteryCategory: String?,
    val writerStatuses: List<JustOneRoomWriterStatus>,
    val myCluesSubmitted: Boolean,
    val myClues: List<String>,
    val reviewClues: List<JustOneRoomClue>,
    val survivingClues: List<String>,
    val survivingClueDetails: List<JustOneRoomSurvivingClue> = emptyList(),
    val lastOutcome: String?,
    val tierTitle: String?,
    val history: List<JustOneRoomHistoryRecord>
)

data class ActYourAgeRoomQuestionProgress(
    val playerId: String,
    val playerName: String,
    val submitted: Boolean
)

data class ActYourAgeRoomAskedQuestion(
    val guesserId: String,
    val guesserName: String,
    val question: String,
    val category: String,
    val isMine: Boolean,
    val isRead: Boolean
)

data class ActYourAgeRoomGuessOutcome(
    val playerId: String,
    val playerName: String,
    val guessedAge: Int,
    val distance: Int,
    val isClosestWinner: Boolean,
    val isExactHit: Boolean,
    val pointsAwarded: Int
)

data class ActYourAgeRoomTurnResult(
    val turnNumber: Int,
    val rotationNumber: Int,
    val actorId: String,
    val actorName: String,
    val secretAge: Int,
    val minDistance: Int,
    val exactMatchAwardedToActor: Boolean,
    val guessOutcomes: List<ActYourAgeRoomGuessOutcome>,
    val askedQuestions: List<ActYourAgeRoomAskedQuestion>
)

data class ActYourAgeRoomLeaderboardEntry(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val score: Int,
    val closestWins: Int,
    val exactHitsAsGuesser: Int,
    val exactBonusesAsActor: Int
)

data class ActYourAgeRoomProjection(
    val phase: String,
    val rotationsTotal: Int,
    val currentRotation: Int,
    val turnNumber: Int,
    val totalTurns: Int,
    val drawPileRemaining: Int,
    val actorId: String,
    val actorName: String,
    val isActor: Boolean,
    val secretAge: Int?,
    val ageBracketTitle: String?,
    val ageBracketTip: String?,
    val myHand: List<ActYourAgeQuestionCard>,
    val myNewCardId: String?,
    val myPickedCardId: String?,
    val myLockedQuestionText: String?,
    val questionProgress: List<ActYourAgeRoomQuestionProgress>,
    val askedQuestionsThisTurn: List<ActYourAgeRoomAskedQuestion>,
    val readoutCheckedGuesserIds: List<String>,
    val mySubmittedGuess: Int?,
    val guessProgress: List<ActYourAgeRoomQuestionProgress>,
    val lastTurnResult: ActYourAgeRoomTurnResult?,
    val leaderboard: List<ActYourAgeRoomLeaderboardEntry>
)

data class RoomStateProjection(
    val roomCode: String,
    val gameType: RoomGameType,
    val status: String, // "LOBBY" | "PLAYING" | "ENDED"
    val myPlayerId: String,
    val myName: String,
    val mySeatIndex: Int,
    val isHost: Boolean,
    val seats: List<RoomSeat>,
    val justOne: JustOneRoomProjection?,
    val actYourAge: ActYourAgeRoomProjection?
)

data class PendingRoomDeckConfig(
    val gameType: RoomGameType,
    val justOneDeckLengthMode: JustOneDeckLengthMode = JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
    val justOneWords: List<WordItem> = emptyList(),
    val actYourAgeRotations: Int = 3,
    val actYourAgeCards: List<ActYourAgeQuestionCard> = emptyList()
)

fun normalizeRelayHttpUrl(raw: String): String {
    var trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("wss://", ignoreCase = true)) {
        trimmed = "https://" + trimmed.substring(6)
    } else if (trimmed.startsWith("ws://", ignoreCase = true)) {
        trimmed = "http://" + trimmed.substring(5)
    } else if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
    ) {
        val isLocal = trimmed.startsWith("localhost", ignoreCase = true) ||
            trimmed.startsWith("127.0.0.1") ||
            trimmed.startsWith("10.0.2.2")
        trimmed = (if (isLocal) "http://" else "https://") + trimmed
    }
    return trimmed.trimEnd('/')
}

fun relayHttpToWebSocketUrl(httpBaseUrl: String): String {
    val clean = normalizeRelayHttpUrl(httpBaseUrl)
    if (clean.isEmpty()) return ""
    return when {
        clean.startsWith("https://", ignoreCase = true) -> "wss://" + clean.substring(8)
        clean.startsWith("http://", ignoreCase = true) -> "ws://" + clean.substring(7)
        else -> "wss://$clean"
    }
}

fun normalizeGuestBaseUrl(raw: String): String {
    val trimmed = raw.trim().ifEmpty { DEFAULT_GUEST_PWA_BASE_URL }
    val withScheme = if (
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
}

fun buildGuestInviteUrl(
    guestBaseUrl: String,
    roomCode: String,
    relayHttpUrl: String
): String {
    val base = normalizeGuestBaseUrl(guestBaseUrl)
    val cleanCode = roomCode.trim().uppercase()
    val cleanRelay = normalizeRelayHttpUrl(relayHttpUrl)
    val builder = Uri.parse(base).buildUpon()
        .appendQueryParameter("room", cleanCode)
    if (cleanRelay.isNotEmpty()) {
        val compactRelay = cleanRelay.removePrefix("https://").removePrefix("HTTPS://")
        builder.appendQueryParameter("r", compactRelay)
    }
    return builder.build().toString()
}
