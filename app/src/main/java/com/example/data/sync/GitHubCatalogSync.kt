package com.example.data.sync

import com.example.data.local.DEFAULT_GITHUB_REPO
import com.example.data.model.GameMode
import com.example.data.model.PackTargetGame
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem
import com.example.data.model.clueStemKey
import com.example.data.model.isActYourAgeQuestionValid
import com.example.data.model.isBlankSlateCueValid
import com.example.data.model.isHerdMentalityQuestionValid
import com.example.data.model.isSimpleNumberQuestion
import com.example.data.model.isSingleWordClueValid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

private val REPO_SHORTHAND_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
private val GITHUB_WEB_REPO_REGEX = Regex(
    "^https?://github\\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\\.git|/.*)?$",
    RegexOption.IGNORE_CASE
)
private val NORMALIZE_PROMPT_REGEX = Regex("[^a-z0-9\\s]")
private val WHITESPACE_REGEX = Regex("\\s+")

data class RemoteCatalogPack(
    val id: String,
    val title: String,
    val description: String,
    val mode: GameMode,
    val targetGame: PackTargetGame,
    val category: String,
    val words: List<WordItem> = emptyList(),
    val questions: List<QuestionItem> = emptyList()
)

data class RemoteCatalogPayload(
    val schemaVersion: Int,
    val catalogVersion: String,
    val updatedAt: String,
    val packs: List<RemoteCatalogPack>
)

sealed interface FetchCatalogResult {
    data object Unchanged : FetchCatalogResult
    data class Updated(
        val payload: RemoteCatalogPayload,
        val etag: String
    ) : FetchCatalogResult
    data class Error(val message: String) : FetchCatalogResult
}

fun normalizePromptKey(raw: String): String {
    return NORMALIZE_PROMPT_REGEX
        .replace(raw.trim().lowercase(), " ")
        .replace(WHITESPACE_REGEX, " ")
        .trim()
}

fun resolveGitHubCatalogUrl(source: String): String {
    val trimmed = source.trim().ifEmpty { DEFAULT_GITHUB_REPO }
    if (REPO_SHORTHAND_REGEX.matches(trimmed)) {
        return "https://raw.githubusercontent.com/$trimmed/main/catalog.json"
    }
    val webMatch = GITHUB_WEB_REPO_REGEX.matchEntire(trimmed)
    if (webMatch != null) {
        val repoSlug = webMatch.groupValues[1]
        return "https://raw.githubusercontent.com/$repoSlug/main/catalog.json"
    }
    if (trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return trimmed
    }
    throw IllegalArgumentException("Enter a GitHub repository like owner/repo or a full https:// URL.")
}

fun formatCatalogSourceDisplay(source: String): String {
    val trimmed = source.trim().ifEmpty { DEFAULT_GITHUB_REPO }
    return trimmed
        .removePrefix("https://github.com/")
        .removePrefix("https://raw.githubusercontent.com/")
        .removeSuffix("/main/catalog.json")
        .removeSuffix("/")
        .ifEmpty { DEFAULT_GITHUB_REPO }
}

fun parseCatalogPayload(jsonText: String): RemoteCatalogPayload {
    val root = JSONObject(jsonText)
    val schemaVersion = root.optInt("schemaVersion", 1)
    val catalogVersion = root.optString("catalogVersion", "").trim()
    val updatedAt = root.optString("updatedAt", catalogVersion).trim()
    val packsArray = root.optJSONArray("packs")
        ?: throw IllegalStateException("Shared catalog is missing the packs list.")

    val packs = buildList {
        for (i in 0 until packsArray.length()) {
            val obj = packsArray.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            val title = obj.optString("title", "").trim()
            if (id.isEmpty() || title.isEmpty()) continue

            val modeStr = obj.optString("mode", "WORDS").trim().uppercase()
            val mode = runCatching { GameMode.valueOf(modeStr) }.getOrDefault(GameMode.WORDS)

            val targetStr = obj.optString("targetGame", "IMPOSTER").trim().uppercase()
            val parsedTarget = runCatching { PackTargetGame.valueOf(targetStr) }
                .getOrDefault(PackTargetGame.IMPOSTER)
            val targetGame = when (mode) {
                GameMode.QUESTIONS -> PackTargetGame.IMPOSTER
                GameMode.AGE_QUESTIONS -> PackTargetGame.ACT_YOUR_AGE
                GameMode.HERD_QUESTIONS -> PackTargetGame.HERD_MENTALITY
                GameMode.BLANK_SLATE_CUES -> PackTargetGame.BLANK_SLATE
                GameMode.WORDS -> parsedTarget
            }
            val category = obj.optString("category", title).trim().ifEmpty { title }
            val description = obj.optString("description", "").trim()

            when (mode) {
                GameMode.WORDS -> {
                    val wordsArray = obj.optJSONArray("words") ?: continue
                    val seenKeys = mutableSetOf<String>()
                    val words = buildList {
                        for (wIdx in 0 until wordsArray.length()) {
                            val wordObj = wordsArray.optJSONObject(wIdx)
                            val wordId = wordObj?.optString("id", "")?.trim().orEmpty()
                            val wordText = (wordObj?.optString("word", "") ?: wordsArray.optString(wIdx, ""))
                                .trim()
                            if (wordText.isEmpty()) continue
                            if (targetGame == PackTargetGame.JUST_ONE && !isSingleWordClueValid(wordText)) {
                                continue
                            }
                            val key = if (targetGame == PackTargetGame.JUST_ONE) {
                                clueStemKey(wordText)
                            } else {
                                normalizePromptKey(wordText)
                            }
                            if (key.isNotEmpty() && seenKeys.add(key)) {
                                add(
                                    WordItem(
                                        id = wordId.ifEmpty { "gh_w_${id}_$wIdx" },
                                        category = category,
                                        word = wordText
                                    )
                                )
                            }
                        }
                    }
                    if (words.isNotEmpty()) {
                        add(
                            RemoteCatalogPack(
                                id = id,
                                title = title,
                                description = description,
                                mode = mode,
                                targetGame = targetGame,
                                category = category,
                                words = words
                            )
                        )
                    }
                }
                GameMode.AGE_QUESTIONS -> {
                    val promptArray = obj.optJSONArray("prompts") ?: obj.optJSONArray("words") ?: continue
                    val seenKeys = mutableSetOf<String>()
                    val prompts = buildList {
                        for (pIdx in 0 until promptArray.length()) {
                            val pObj = promptArray.optJSONObject(pIdx)
                            val pId = pObj?.optString("id", "")?.trim().orEmpty()
                            val rawText = pObj?.optString("question", "")?.trim()
                                ?.ifEmpty { pObj.optString("word", "").trim() }
                                ?: promptArray.optString(pIdx, "").trim()
                            if (!isActYourAgeQuestionValid(rawText)) continue
                            val key = normalizePromptKey(rawText)
                            if (key.isNotEmpty() && seenKeys.add(key)) {
                                add(
                                    WordItem(
                                        id = pId.ifEmpty { "gh_aya_${id}_$pIdx" },
                                        category = category,
                                        word = rawText
                                    )
                                )
                            }
                        }
                    }
                    if (prompts.isNotEmpty()) {
                        add(
                            RemoteCatalogPack(
                                id = id,
                                title = title,
                                description = description,
                                mode = mode,
                                targetGame = targetGame,
                                category = category,
                                words = prompts
                            )
                        )
                    }
                }
                GameMode.HERD_QUESTIONS -> {
                    val promptArray = obj.optJSONArray("prompts") ?: obj.optJSONArray("words") ?: continue
                    val seenKeys = mutableSetOf<String>()
                    val prompts = buildList {
                        for (pIdx in 0 until promptArray.length()) {
                            val pObj = promptArray.optJSONObject(pIdx)
                            val pId = pObj?.optString("id", "")?.trim().orEmpty()
                            val rawText = pObj?.optString("question", "")?.trim()
                                ?.ifEmpty { pObj.optString("word", "").trim() }
                                ?: promptArray.optString(pIdx, "").trim()
                            if (!isHerdMentalityQuestionValid(rawText)) continue
                            val key = normalizePromptKey(rawText)
                            if (key.isNotEmpty() && seenKeys.add(key)) {
                                add(
                                    WordItem(
                                        id = pId.ifEmpty { "gh_hm_${id}_$pIdx" },
                                        category = category,
                                        word = rawText
                                    )
                                )
                            }
                        }
                    }
                    if (prompts.isNotEmpty()) {
                        add(
                            RemoteCatalogPack(
                                id = id,
                                title = title,
                                description = description,
                                mode = mode,
                                targetGame = targetGame,
                                category = category,
                                words = prompts
                            )
                        )
                    }
                }
                GameMode.BLANK_SLATE_CUES -> {
                    val promptArray = obj.optJSONArray("prompts") ?: obj.optJSONArray("words") ?: continue
                    val seenKeys = mutableSetOf<String>()
                    val cues = buildList {
                        for (pIdx in 0 until promptArray.length()) {
                            val pObj = promptArray.optJSONObject(pIdx)
                            val pId = pObj?.optString("id", "")?.trim().orEmpty()
                            val rawText = pObj?.optString("cue", "")?.trim()
                                ?.ifEmpty { pObj.optString("question", "").trim() }
                                ?.ifEmpty { pObj.optString("word", "").trim() }
                                ?: promptArray.optString(pIdx, "").trim()
                            if (!isBlankSlateCueValid(rawText)) continue
                            val key = normalizePromptKey(rawText)
                            if (key.isNotEmpty() && seenKeys.add(key)) {
                                add(
                                    WordItem(
                                        id = pId.ifEmpty { "gh_bs_${id}_$pIdx" },
                                        category = category,
                                        word = rawText
                                    )
                                )
                            }
                        }
                    }
                    if (cues.isNotEmpty()) {
                        add(
                            RemoteCatalogPack(
                                id = id,
                                title = title,
                                description = description,
                                mode = mode,
                                targetGame = targetGame,
                                category = category,
                                words = cues
                            )
                        )
                    }
                }
                GameMode.QUESTIONS -> {
                    val qArray = obj.optJSONArray("questions") ?: continue
                    val seenKeys = mutableSetOf<String>()
                    val questions = buildList {
                        for (qIdx in 0 until qArray.length()) {
                            val qObj = qArray.optJSONObject(qIdx) ?: continue
                            val qId = qObj.optString("id", "").trim()
                            val mainQ = qObj.optString("mainQuestion", "").trim()
                            val imposterQ = qObj.optString("imposterQuestion", "").trim()
                            if (mainQ.isEmpty() || imposterQ.isEmpty()) continue
                            if (normalizePromptKey(mainQ) == normalizePromptKey(imposterQ)) continue
                            if (isSimpleNumberQuestion(mainQ) || isSimpleNumberQuestion(imposterQ)) continue

                            val key = normalizePromptKey(mainQ)
                            if (key.isNotEmpty() && seenKeys.add(key)) {
                                add(
                                    QuestionItem(
                                        id = qId.ifEmpty { "gh_q_${id}_$qIdx" },
                                        category = category,
                                        mainQuestion = mainQ,
                                        imposterQuestion = imposterQ
                                    )
                                )
                            }
                        }
                    }
                    if (questions.isNotEmpty()) {
                        add(
                            RemoteCatalogPack(
                                id = id,
                                title = title,
                                description = description,
                                mode = mode,
                                targetGame = targetGame,
                                category = category,
                                questions = questions
                            )
                        )
                    }
                }
            }
        }
    }

    return RemoteCatalogPayload(
        schemaVersion = schemaVersion,
        catalogVersion = catalogVersion,
        updatedAt = updatedAt,
        packs = packs
    )
}

interface CatalogRemoteClient {
    suspend fun fetchCatalog(
        source: String,
        cachedEtag: String?,
        bypassEtag: Boolean = false
    ): FetchCatalogResult
}

class GitHubCatalogClient : CatalogRemoteClient {

    override suspend fun fetchCatalog(
        source: String,
        cachedEtag: String?,
        bypassEtag: Boolean
    ): FetchCatalogResult = withContext(Dispatchers.IO) {
        val urlString = try {
            resolveGitHubCatalogUrl(source)
        } catch (e: IllegalArgumentException) {
            return@withContext FetchCatalogResult.Error(e.message ?: "Invalid catalog repository URL.")
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PartyGames-Android/1.0")
                if (!bypassEtag && !cachedEtag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", cachedEtag)
                }
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return@withContext FetchCatalogResult.Unchanged
            }
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext FetchCatalogResult.Error(
                    "Catalog not found at ${formatCatalogSourceDisplay(source)}. Push catalog.json to your main branch first."
                )
            }
            if (code !in 200..299) {
                return@withContext FetchCatalogResult.Error(
                    "Unable to download pack catalog (HTTP $code)."
                )
            }

            val body = connection.inputStream.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            }
            val etag = connection.getHeaderField("ETag").orEmpty().trim()
            val payload = parseCatalogPayload(body)
            FetchCatalogResult.Updated(payload = payload, etag = etag)
        } catch (e: Exception) {
            FetchCatalogResult.Error(
                e.localizedMessage ?: "Network error while checking shared pack catalog."
            )
        } finally {
            connection?.disconnect()
        }
    }
}
