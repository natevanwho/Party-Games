package com.example.data.model

enum class JustOneInputMode {
    PASS_AND_PLAY,
    PAPER
}

enum class JustOneDeckLengthMode {
    AUTO_13_OR_TWO_TURNS,
    CLASSIC_13,
    ONE_TURN_EACH,
    TWO_TURNS_EACH
}

fun resolveJustOneDeckSize(
    playerCount: Int,
    mode: JustOneDeckLengthMode
): Int {
    val safePlayers = playerCount.coerceAtLeast(3)
    return when (mode) {
        JustOneDeckLengthMode.CLASSIC_13 -> 13
        JustOneDeckLengthMode.ONE_TURN_EACH -> safePlayers
        JustOneDeckLengthMode.TWO_TURNS_EACH -> safePlayers * 2
        JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS -> maxOf(13, safePlayers)
    }
}

enum class JustOnePhase {
    SETUP,
    PICK_NUMBER,
    WRITE_CLUES,
    PAPER_REVEAL,
    REVIEW_CLUES,
    GUESS_WORD,
    ROUND_OUTCOME,
    GAME_OVER
}

enum class JustOneOutcome {
    CORRECT,
    SKIPPED,
    WRONG
}

data class JustOneCard(
    val cardNumber: Int,
    val words: List<WordItem>,
    val chosenIndex: Int? = null
) {
    val chosenWord: WordItem?
        get() = chosenIndex?.let { words.getOrNull(it) }
}

data class JustOneClue(
    val id: String,
    val writerSeatIndex: Int,
    val writerName: String,
    val clueNumber: Int,
    val rawText: String,
    val isAutoCanceled: Boolean = false,
    val isManuallyOverridden: Boolean = false
) {
    val isCanceled: Boolean
        get() = if (isManuallyOverridden) !isAutoCanceled else isAutoCanceled
}

data class JustOneClueWriterStatus(
    val seatIndex: Int,
    val name: String,
    val cluesSubmitted: Boolean = false,
    val skipped: Boolean = false
)

data class JustOneRoundRecord(
    val cardNumber: Int,
    val guesserName: String,
    val mysteryWord: String,
    val outcome: JustOneOutcome,
    val survivingClues: List<String>,
    val canceledClues: List<String>,
    val deckCardsConsumed: Int
)

private val NON_ALNUM_REGEX = Regex("[^a-z0-9]")
private val WHITESPACE_REGEX = Regex("\\s+")
private val HAS_ALNUM_REGEX = Regex("[A-Za-z0-9]")
private val DOTTED_ACRONYM_REGEX = Regex("^(?:[A-Za-z]\\.){2,}[A-Za-z]?$")
private val ALL_CAPS_ACRONYM_REGEX = Regex("^[A-Z]{2,}$")

fun isHyphenatedJustOneClue(clue: String): Boolean {
    return clue.trim().contains('-')
}

fun doesJustOneClueContainMysteryWord(clue: String, mysteryWord: String): Boolean {
    val cleanClue = normalizeJustOneClue(clue)
    val cleanTarget = normalizeJustOneClue(mysteryWord)
    if (cleanClue.isEmpty() || cleanTarget.isEmpty()) return false

    val targetTokens = buildList {
        add(cleanTarget)
        mysteryWord.trim()
            .split(Regex("[\\s-]+"))
            .map(::normalizeJustOneClue)
            .filter { it.isNotEmpty() }
            .forEach(::add)
    }

    return targetTokens.any { tok ->
        tok.isNotEmpty() && (
            cleanClue == tok ||
                (tok.length >= 3 && cleanClue.contains(tok)) ||
                (cleanClue.length >= 3 && tok.contains(cleanClue))
            )
    }
}

fun getJustOneClueValidationError(clue: String, mysteryWord: String = ""): String? {
    val trimmed = clue.trim()
    if (trimmed.isEmpty()) return "Enter a 1-word clue."
    if (WHITESPACE_REGEX.containsMatchIn(trimmed)) {
        return "Not allowed: Only 1-word clues allowed (no spaces). Reminder: no spaces, no acronyms, and no unnatural hyphenated words — please enter a legal word."
    }
    if (!HAS_ALNUM_REGEX.containsMatchIn(trimmed)) {
        return "Not allowed: Enter a real 1-word clue (no spaces, acronyms, or unnatural hyphenated words)."
    }
    if (DOTTED_ACRONYM_REGEX.matches(trimmed)) {
        return "Not allowed: Acronyms (like U.S.A.) aren't allowed. Reminder: enter 1 legal full word with no spaces, acronyms, or unnatural hyphenated words."
    }
    if (trimmed.contains('-')) {
        return "Not allowed: Hyphenated words aren't allowed (no unnatural hyphenated words). Reminder: enter 1 legal single word with no spaces or acronyms."
    }
    val lettersOnly = trimmed.filter(Char::isLetter)
    if (lettersOnly.length >= 2 && ALL_CAPS_ACRONYM_REGEX.matches(lettersOnly)) {
        return "Not allowed: Acronyms or all-caps abbreviations (like NASA or LOL) aren't allowed. Reminder: write 1 legal full word with no spaces or unnatural hyphenated words."
    }
    if (mysteryWord.isNotBlank() && doesJustOneClueContainMysteryWord(trimmed, mysteryWord)) {
        return "Not allowed: Your clue cannot contain or be part of the mystery word. Enter a different legal 1-word clue."
    }
    return null
}

fun isSingleWordClueValid(clue: String, mysteryWord: String = ""): Boolean {
    return getJustOneClueValidationError(clue, mysteryWord) == null
}

fun normalizeJustOneClue(raw: String): String {
    return NON_ALNUM_REGEX.replace(raw.trim().lowercase(), "")
}

/**
 * Computes a deterministic stem key to catch identical clues, plurals (-s, -es, -ies),
 * and simple common inflections (-ing, -ed) for Just One duplicate elimination.
 */
fun clueStemKey(raw: String): String {
    val clean = normalizeJustOneClue(raw)
    if (clean.length <= 3) return clean
    return when {
        clean.endsWith("ies") && clean.length > 4 -> clean.dropLast(3) + "y"
        clean.endsWith("ches") || clean.endsWith("shes") || clean.endsWith("sses") ||
            clean.endsWith("xes") || clean.endsWith("zes") -> clean.dropLast(2)
        clean.endsWith("s") && !clean.endsWith("ss") -> clean.dropLast(1)
        clean.endsWith("ing") && clean.length > 5 -> {
            val base = clean.dropLast(3)
            if (base.length >= 2 && base.last() == base[base.length - 2]) base.dropLast(1) else base
        }
        clean.endsWith("ed") && clean.length > 4 -> {
            val base = clean.dropLast(2)
            if (base.length >= 2 && base.last() == base[base.length - 2]) base.dropLast(1) else base
        }
        else -> clean
    }
}

private fun foldSpellingVariants(stem: String): String {
    if (stem.isEmpty()) return stem
    val phonetic = stem
        .replace("ph", "f")
        .replace("ck", "k")
    return buildString(phonetic.length) {
        var prev: Char? = null
        for (ch in phonetic) {
            if (ch != prev) {
                append(ch)
                prev = ch
            }
        }
    }
}

private fun damerauLevenshteinDistance(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length

    val dp = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) dp[i][0] = i
    for (j in 0..b.length) dp[0][j] = j

    for (i in 1..a.length) {
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var best = minOf(
                dp[i - 1][j] + 1,      // deletion
                dp[i][j - 1] + 1,      // insertion
                dp[i - 1][j - 1] + cost // substitution
            )
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                best = minOf(best, dp[i - 2][j - 2] + 1) // adjacent transposition
            }
            dp[i][j] = best
        }
    }
    return dp[a.length][b.length]
}

private fun isAllowedFirstCharSubstitution(a: String, b: String): Boolean {
    if (a.length != b.length || a.isEmpty()) return true
    if (a[0] == b[0]) return true
    // Only index-0 change (e.g. Mountain vs Fountain) is normally a different rhyming word,
    // except common phonetic lookalikes C/K or C/S.
    val onlyFirstDiffers = a.substring(1) == b.substring(1)
    if (!onlyFirstDiffers) return true
    val pair = setOf(a[0], b[0])
    return pair == setOf('c', 'k') || pair == setOf('c', 's')
}

/**
 * Returns true if two clue/target words are identical, share a plural/inflected stem,
 * or differ only by a slight misspelling (double letters, ph/f, adjacent letter swap,
 * or small edit distance scaled by word length).
 */
fun areJustOneWordsSimilar(first: String, second: String): Boolean {
    val stemA = clueStemKey(first)
    val stemB = clueStemKey(second)
    if (stemA.isBlank() || stemB.isBlank()) return false
    if (stemA == stemB) return true

    val maxLen = maxOf(stemA.length, stemB.length)
    val minLen = minOf(stemA.length, stemB.length)
    if (maxLen <= 3 || minLen <= 2) return false

    val foldA = foldSpellingVariants(stemA)
    val foldB = foldSpellingVariants(stemB)
    if (maxLen >= 5 && foldA == foldB) return true

    val distStem = damerauLevenshteinDistance(stemA, stemB)

    // Adjacent-letter transposition (e.g. "wierd"/"weird", "baot"/"boat", "restuarant"/"restaurant")
    if (stemA.length == stemB.length && maxLen >= 4 && distStem == 1 &&
        stemA.toCharArray().sorted() == stemB.toCharArray().sorted()
    ) {
        return true
    }

    val distFold = damerauLevenshteinDistance(foldA, foldB)

    if (maxLen >= 6 && minLen >= 5 && (distStem <= 1 || distFold <= 1)) {
        if (distStem <= 1 && isAllowedFirstCharSubstitution(stemA, stemB)) {
            return true
        }
        if (distFold <= 1 && isAllowedFirstCharSubstitution(foldA, foldB)) {
            return true
        }
    }

    if (maxLen >= 8 && minLen >= 6 && (distStem <= 2 || distFold <= 2)) {
        if (stemA[0] == stemB[0] || foldA[0] == foldB[0]) {
            return true
        }
    }

    return false
}

fun cluesMatchMysteryWord(clue: String, mysteryWord: String): Boolean {
    if (doesJustOneClueContainMysteryWord(clue, mysteryWord)) return true
    if (areJustOneWordsSimilar(clue, mysteryWord)) return true
    val mysteryTokens = mysteryWord.trim().split(WHITESPACE_REGEX)
        .filter { it.isNotBlank() }
    return mysteryTokens.any { token -> areJustOneWordsSimilar(clue, token) }
}

fun autoFlagDuplicateClues(
    clues: List<JustOneClue>,
    mysteryWord: String
): List<JustOneClue> {
    return clues.mapIndexed { index, clue ->
        val isDuplicate = clues.indices.any { otherIndex ->
            otherIndex != index && areJustOneWordsSimilar(clue.rawText, clues[otherIndex].rawText)
        }
        val matchesTarget = cluesMatchMysteryWord(clue.rawText, mysteryWord)
        val isInvalidOrHyphen = clue.rawText.contains('-') ||
            getJustOneClueValidationError(clue.rawText, mysteryWord) != null
        clue.copy(
            isAutoCanceled = isDuplicate || matchesTarget || isInvalidOrHyphen,
            isManuallyOverridden = false
        )
    }
}
