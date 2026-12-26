package com.example.data.model

enum class GameMode {
    WORDS,
    QUESTIONS,
    AGE_QUESTIONS,
    HERD_QUESTIONS,
    BLANK_SLATE_CUES
}

enum class PackTargetGame {
    IMPOSTER,
    JUST_ONE,
    ACT_YOUR_AGE,
    HERD_MENTALITY,
    BLANK_SLATE,
    SHARED
}

data class WordItem(
    val id: String,
    val category: String,
    val word: String,
    val addedAtMs: Long = 0L
)

data class QuestionItem(
    val id: String,
    val category: String,
    val mainQuestion: String,
    val imposterQuestion: String,
    val addedAtMs: Long = 0L
)

data class ContentPack(
    val id: String,
    val title: String,
    val description: String,
    val mode: GameMode,
    val targetGame: PackTargetGame = PackTargetGame.IMPOSTER,
    val isCustom: Boolean = false,
    val wordItems: List<WordItem> = emptyList(),
    val questionItems: List<QuestionItem> = emptyList(),
    val unplayedCountOverride: Int? = null
) {
    val itemCount: Int
        get() = if (mode == GameMode.QUESTIONS) questionItems.size else wordItems.size

    val unplayedCount: Int
        get() = (unplayedCountOverride ?: itemCount).coerceIn(0, itemCount)

    fun isForImposter(): Boolean =
        mode != GameMode.AGE_QUESTIONS &&
            mode != GameMode.HERD_QUESTIONS &&
            mode != GameMode.BLANK_SLATE_CUES &&
            (targetGame == PackTargetGame.IMPOSTER || targetGame == PackTargetGame.SHARED)

    fun isForJustOne(): Boolean =
        mode == GameMode.WORDS &&
            (targetGame == PackTargetGame.JUST_ONE || targetGame == PackTargetGame.SHARED)

    fun isForActYourAge(): Boolean =
        mode == GameMode.AGE_QUESTIONS || targetGame == PackTargetGame.ACT_YOUR_AGE

    fun isForHerdMentality(): Boolean =
        mode == GameMode.HERD_QUESTIONS || targetGame == PackTargetGame.HERD_MENTALITY

    fun isForBlankSlate(): Boolean =
        mode == GameMode.BLANK_SLATE_CUES || targetGame == PackTargetGame.BLANK_SLATE
}

data class PlayerRole(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val isImposter: Boolean,
    val hasViewedRole: Boolean = false,
    val submittedAnswer: String = "",
    val skippedThisRound: Boolean = false
)

sealed interface SelectedPrompt {
    val packTitle: String
    val category: String

    data class Word(
        override val packTitle: String,
        override val category: String,
        val word: String
    ) : SelectedPrompt

    data class Question(
        override val packTitle: String,
        override val category: String,
        val mainQuestion: String,
        val imposterQuestion: String
    ) : SelectedPrompt
}

enum class GamePhase {
    SETUP,
    PASS_AND_REVEAL,
    DISCUSSION_ORDER,
    VOTING,
    RESULTS
}

private val SIMPLE_NUMBER_QUESTION_REGEX = Regex(
    """\b(?:how many|on a scale|scale of\s+\d+|1\s*(?:to|-)\s*10|what number|pick a number|guess a number|how old|what percent(?:age)?|how long\s+(?:in|for)\s+(?:seconds|minutes|hours|days|weeks|months|years))\b""",
    RegexOption.IGNORE_CASE
)

private val DIRECT_AGE_GIVEAWAY_REGEX = Regex(
    """\b(?:how old are you|what(?:'s| is) your age|what year were you born|when were you born|what decade were you born|what grade are you in|what generation are you|are you a (?:boomer|millennial|gen ?z|gen ?x|baby boomer|teenager|toddler|senior citizen))\b""",
    RegexOption.IGNORE_CASE
)

fun isSimpleNumberQuestion(question: String): Boolean {
    return SIMPLE_NUMBER_QUESTION_REGEX.containsMatchIn(question.trim())
}

fun isActYourAgeQuestionValid(question: String): Boolean {
    val trimmed = question.trim()
    if (trimmed.length !in 10..150) return false
    return !DIRECT_AGE_GIVEAWAY_REGEX.containsMatchIn(trimmed)
}

fun isHerdMentalityQuestionValid(question: String): Boolean {
    val trimmed = question.trim()
    return trimmed.length in 8..160
}

fun isBlankSlateCueValid(cue: String): Boolean {
    val trimmed = cue.trim()
    if (trimmed.length !in 4..80) return false
    if (!trimmed.contains("___")) return false
    return trimmed.replace("_", "").any { it.isLetterOrDigit() }
}

