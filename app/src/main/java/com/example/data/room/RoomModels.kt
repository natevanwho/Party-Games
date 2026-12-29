package com.example.data.room

import android.net.Uri
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.WordItem

import com.example.data.model.GameMode

enum class RoomGameType(val wireValue: String) {
    IMPOSTER("imposter"),
    JUST_ONE("just_one"),
    ACT_YOUR_AGE("act_your_age"),
    HERD_MENTALITY("herd_mentality"),
    BLANK_SLATE("blank_slate");

    companion object {
        fun fromWire(value: String?): RoomGameType = when (value) {
            "imposter" -> IMPOSTER
            "act_your_age" -> ACT_YOUR_AGE
            "herd_mentality" -> HERD_MENTALITY
            "blank_slate" -> BLANK_SLATE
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
    val promptRevision: Int = 1,
    val deckLengthMode: String,
    val cardNumberInGame: Int,
    val deckTotalCards: Int,
    val deckRemaining: Int,
    val wonCount: Int,
    val guesserSeatIndex: Int,
    val guesserName: String,
    val isGuesser: Boolean,
    val hostIsGuesser: Boolean = false,
    val canReviewClues: Boolean = false,
    val cluesPerWriter: Int,
    val chosenSlotNumber: Int?,
    val mysteryWord: String?,
    val mysteryCategory: String?,
    val mysteryWordId: String? = null,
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
    val submitted: Boolean,
    val skipped: Boolean = false
)

data class ActYourAgeRoomAskedQuestion(
    val guesserId: String,
    val guesserName: String,
    val question: String,
    val category: String,
    val isMine: Boolean,
    val isRead: Boolean,
    val cardId: String? = null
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
    val askedQuestions: List<ActYourAgeRoomAskedQuestion>,
    val exactMatchCount: Int = 0,
    val actorMissedPenalty: Boolean = false,
    val actorPointsDelta: Int = 0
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
    val promptRevision: Int = 1,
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

data class HerdMentalityRoomPlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val cows: Int,
    val roundsWon: Int,
    val pinkCowPickups: Int,
    val hasPinkCow: Boolean
)

data class HerdMentalityRoomSubmissionStatus(
    val playerId: String,
    val name: String,
    val submitted: Boolean,
    val skipped: Boolean = false
)

data class HerdMentalityRoomAnswerMember(
    val playerId: String,
    val playerName: String,
    val rawAnswer: String
)

data class HerdMentalityRoomAnswerGroup(
    val groupId: String,
    val displayLabel: String,
    val members: List<HerdMentalityRoomAnswerMember>
) {
    val size: Int get() = members.size
}

data class HerdMentalityRoomLiveEval(
    val winningGroupId: String?,
    val winningLabel: String?,
    val cowWinnerIds: List<String>,
    val cowWinnerNames: List<String>,
    val isMajorityTie: Boolean,
    val allUnique: Boolean,
    val pinkCowRecipientId: String?,
    val pinkCowRecipientName: String?,
    val nextPinkCowHolderId: String?,
    val nextPinkCowHolderName: String?,
    val pinkCowChanged: Boolean,
    val soloAnswerPlayerIds: List<String>
)

data class HerdMentalityRoomRoundRecord(
    val roundNumber: Int,
    val question: String,
    val winningGroupId: String?,
    val winningLabel: String?,
    val cowWinnerIds: List<String>,
    val cowWinnerNames: List<String>,
    val isMajorityTie: Boolean,
    val allUnique: Boolean,
    val pinkCowRecipientId: String?,
    val pinkCowRecipientName: String?,
    val pinkCowChanged: Boolean,
    val pinkCowHolderIdAfter: String?,
    val pinkCowHolderNameAfter: String?,
    val tiebreakerTriggered: Boolean,
    val winTargetAfter: Int,
    val groupsSummary: List<String>
)

data class HerdMentalityRoomProjection(
    val phase: String,
    val promptRevision: Int = 1,
    val roundNumber: Int,
    val winTargetCows: Int,
    val questionId: String,
    val questionCategory: String,
    val question: String,
    val pinkCowHolderId: String?,
    val pinkCowHolderName: String?,
    val isMePinkCowHolder: Boolean,
    val players: List<HerdMentalityRoomPlayer>,
    val submissionStatuses: List<HerdMentalityRoomSubmissionStatus>,
    val hasSubmitted: Boolean,
    val mySubmittedAnswer: String?,
    val answerGroups: List<HerdMentalityRoomAnswerGroup>,
    val liveEvaluation: HerdMentalityRoomLiveEval?,
    val lastRoundResult: HerdMentalityRoomRoundRecord?,
    val winnerPlayerId: String?,
    val winnerName: String?,
    val history: List<HerdMentalityRoomRoundRecord>
)

data class BlankSlateRoomPlayer(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val score: Int,
    val exactPairsCount: Int,
    val crowdMatchesCount: Int
)

data class BlankSlateRoomSubmissionStatus(
    val playerId: String,
    val name: String,
    val submitted: Boolean,
    val skipped: Boolean = false
)

data class BlankSlateRoomAnswerMember(
    val playerId: String,
    val playerName: String,
    val rawAnswer: String
)

data class BlankSlateRoomAnswerGroup(
    val groupId: String,
    val displayLabel: String,
    val pointsEach: Int,
    val members: List<BlankSlateRoomAnswerMember>
) {
    val size: Int get() = members.size
}

data class BlankSlateRoomLiveEval(
    val pairGroupIds: List<String>,
    val crowdGroupIds: List<String>,
    val playerPointsAwarded: Map<String, Int>,
    val winnerPlayerId: String?,
    val winnerName: String?,
    val nextWinTargetPoints: Int,
    val tiebreakerTriggered: Boolean
)

data class BlankSlateRoomRoundRecord(
    val roundNumber: Int,
    val cue: String,
    val pairLabels: List<String>,
    val crowdLabels: List<String>,
    val pairWinnerNames: List<String>,
    val crowdWinnerNames: List<String>,
    val tiebreakerTriggered: Boolean,
    val winTargetAfter: Int,
    val groupsSummary: List<String>
)

data class BlankSlateRoomProjection(
    val phase: String,
    val promptRevision: Int = 1,
    val roundNumber: Int,
    val winTargetPoints: Int,
    val cueId: String,
    val cueCategory: String,
    val cue: String,
    val players: List<BlankSlateRoomPlayer>,
    val submissionStatuses: List<BlankSlateRoomSubmissionStatus>,
    val hasSubmitted: Boolean,
    val mySubmittedAnswer: String?,
    val answerGroups: List<BlankSlateRoomAnswerGroup>,
    val liveEvaluation: BlankSlateRoomLiveEval?,
    val lastRoundResult: BlankSlateRoomRoundRecord?,
    val winnerPlayerId: String?,
    val winnerName: String?,
    val history: List<BlankSlateRoomRoundRecord>
)

data class ImposterRoomPromptItem(
    val id: String,
    val category: String,
    val word: String = "",
    val mainQuestion: String = "",
    val imposterQuestion: String = ""
)

data class ImposterRoomPlayerStatus(
    val playerId: String,
    val playerName: String,
    val seatIndex: Int,
    val ready: Boolean,
    val answerSubmitted: Boolean,
    val submittedAnswer: String?,
    val hasVoted: Boolean,
    val isImposter: Boolean?,
    val wasAccused: Boolean,
    val voteCount: Int,
    val voters: List<String>,
    val skipped: Boolean = false
)

data class ImposterRoomResult(
    val headline: String,
    val subline: String,
    val crewWon: Boolean,
    val votedNoImposters: Boolean,
    val accusedIds: List<String>,
    val noImpostersVotes: Int,
    val noImpostersVoterNames: List<String>
)

data class ImposterRoomProjection(
    val mode: String, // "WORDS" | "QUESTIONS"
    val phase: String, // "ROLE_VIEW" | "DISCUSSION" | "VOTING" | "RESULTS"
    val promptRevision: Int = 1,
    val roundNumber: Int,
    val discussionSeconds: Int,
    val discussionEndsAtMs: Long?,
    val category: String,
    val promptId: String? = null,
    val isMeImposter: Boolean?,
    val myWord: String?,
    val myQuestion: String?,
    val secretWord: String?,
    val mainQuestion: String?,
    val imposterQuestion: String?,
    val mainQuestionRevealed: Boolean,
    val startingPlayerId: String,
    val startingPlayerName: String,
    val isMeReady: Boolean,
    val mySubmittedAnswer: String?,
    val myVoteNoImposters: Boolean,
    val myVoteSuspectIds: List<String>,
    val hasVoted: Boolean,
    val playerStatuses: List<ImposterRoomPlayerStatus>,
    val results: ImposterRoomResult?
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
    val actYourAge: ActYourAgeRoomProjection?,
    val herdMentality: HerdMentalityRoomProjection? = null,
    val blankSlate: BlankSlateRoomProjection? = null,
    val imposter: ImposterRoomProjection? = null
)

data class PendingRoomDeckConfig(
    val gameType: RoomGameType,
    val justOneDeckLengthMode: JustOneDeckLengthMode = JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
    val justOneWords: List<WordItem> = emptyList(),
    val actYourAgeRotations: Int = 3,
    val actYourAgeCards: List<ActYourAgeQuestionCard> = emptyList(),
    val herdQuestions: List<com.example.data.model.HerdMentalityPromptCard> = emptyList(),
    val blankSlateCues: List<com.example.data.model.BlankSlateCueCard> = emptyList(),
    val blankSlateWinTarget: Int = com.example.data.model.BLANK_SLATE_DEFAULT_WIN_TARGET,
    val imposterMode: GameMode = GameMode.WORDS,
    val imposterCount: Int = 1,
    val isRandomImposterCount: Boolean = false,
    val imposterDiscussionSeconds: Int = 90,
    val imposterPrompts: List<ImposterRoomPromptItem> = emptyList()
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
