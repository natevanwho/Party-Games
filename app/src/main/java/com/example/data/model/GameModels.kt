package com.example.data.model

enum class GameMode {
    WORDS,
    QUESTIONS
}

enum class PackTargetGame {
    IMPOSTER,
    JUST_ONE,
    SHARED
}

data class WordItem(
    val id: String,
    val category: String,
    val word: String
)

data class QuestionItem(
    val id: String,
    val category: String,
    val mainQuestion: String,
    val imposterQuestion: String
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
        get() = if (mode == GameMode.WORDS) wordItems.size else questionItems.size

    val unplayedCount: Int
        get() = (unplayedCountOverride ?: itemCount).coerceIn(0, itemCount)

    fun isForImposter(): Boolean =
        targetGame == PackTargetGame.IMPOSTER || targetGame == PackTargetGame.SHARED

    fun isForJustOne(): Boolean =
        mode == GameMode.WORDS &&
            (targetGame == PackTargetGame.JUST_ONE || targetGame == PackTargetGame.SHARED)
}

data class PlayerRole(
    val id: String,
    val name: String,
    val circleIndex: Int,
    val isImposter: Boolean,
    val hasViewedRole: Boolean = false,
    val submittedAnswer: String = ""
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

fun isSimpleNumberQuestion(question: String): Boolean {
    return SIMPLE_NUMBER_QUESTION_REGEX.containsMatchIn(question.trim())
}

