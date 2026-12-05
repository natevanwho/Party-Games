package com.example.data.repository

import com.example.data.catalog.BuiltInContentCatalog
import com.example.data.local.CustomPackEntity
import com.example.data.local.CustomPackWithItems
import com.example.data.local.CustomPromptItemEntity
import com.example.data.local.ImposterDao
import com.example.data.local.PackExpansionItemEntity
import com.example.data.local.PackFreshnessEntity
import com.example.data.local.PackOverrideStateEntity
import com.example.data.local.PlayedPromptEntity
import com.example.data.local.RecentPlayerEntity
import com.example.data.local.DEFAULT_GITHUB_REPO
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.local.DEFAULT_ROOM_RELAY_URL
import com.example.data.local.SyncPreferencesEntity
import com.example.data.model.ContentPack
import com.example.data.model.GameMode
import com.example.data.model.PackTargetGame
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem
import com.example.data.model.clueStemKey
import com.example.data.model.isActYourAgeQuestionValid
import com.example.data.model.isSimpleNumberQuestion
import com.example.data.model.isSingleWordClueValid
import com.example.data.sync.CatalogRemoteClient
import com.example.data.sync.FetchCatalogResult
import com.example.data.sync.GitHubCatalogClient
import com.example.data.sync.RemoteCatalogPack
import com.example.data.sync.normalizePromptKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

sealed interface CatalogSyncOutcome {
    data class Synced(
        val addedItems: Int,
        val updatedPacks: Int,
        val catalogVersion: String
    ) : CatalogSyncOutcome

    data class UpToDate(val catalogVersion: String) : CatalogSyncOutcome
    data class Error(val message: String) : CatalogSyncOutcome
}

class GameRepository(private val dao: ImposterDao) {

    val playedPromptKeys: Flow<Set<String>> = dao.observePlayedPromptKeys()
        .map { it.toSet() }

    val packFreshnessMap: Flow<Map<String, Long>> = dao.observePackFreshness()
        .map { list -> list.associate { it.packId to it.lastRefreshedAt } }

    val syncPreferences: Flow<SyncPreferencesEntity> = dao.observeSyncPreferences()
        .map { prefs ->
            val current = prefs ?: SyncPreferencesEntity()
            if (current.roomRelayUrl.isBlank()) {
                current.copy(roomRelayUrl = DEFAULT_ROOM_RELAY_URL)
            } else {
                current
            }
        }

    val allPacks: Flow<List<ContentPack>> = combine(
        dao.observeCustomPacksWithItems(),
        dao.observeAllPackExpansions(),
        dao.observePackOverrideStates(),
        playedPromptKeys
    ) { customList, expansionList, overrideStates, playedKeys ->
        buildMergedPacks(
            customList = customList,
            expansionList = expansionList,
            overrideStates = overrideStates,
            playedKeys = playedKeys
        )
    }

    val recentPlayerNames: Flow<List<String>> = dao.observeRecentPlayers().map { entities ->
        entities.map { it.name }
    }

    suspend fun getCurrentPacksSnapshot(): List<ContentPack> {
        return buildMergedPacks(
            customList = dao.getCustomPacksWithItemsSnapshot(),
            expansionList = dao.getAllPackExpansionsSnapshot(),
            overrideStates = dao.getPackOverrideStatesSnapshot(),
            playedKeys = dao.getPlayedPromptKeysSnapshot().toSet()
        )
    }

    suspend fun getPlayedKeysSnapshot(): Set<String> =
        dao.getPlayedPromptKeysSnapshot().toSet()

    suspend fun getPackFreshnessSnapshot(): Map<String, Long> =
        dao.getPackFreshnessSnapshot().associate { it.packId to it.lastRefreshedAt }

    suspend fun getSyncPreferencesSnapshot(): SyncPreferencesEntity {
        val current = dao.getSyncPreferencesSnapshot() ?: SyncPreferencesEntity()
        return if (current.roomRelayUrl.isBlank()) {
            current.copy(roomRelayUrl = DEFAULT_ROOM_RELAY_URL)
        } else {
            current
        }
    }

    suspend fun setAutoTopUpEnabled(enabled: Boolean) {
        val current = getSyncPreferencesSnapshot()
        dao.upsertSyncPreferences(current.copy(autoTopUpEnabled = enabled))
    }

    suspend fun setDefaultBatchSize(batchSize: Int) {
        val normalized = if (batchSize >= 20) 25 else 15
        val current = getSyncPreferencesSnapshot()
        dao.upsertSyncPreferences(current.copy(defaultBatchSize = normalized))
    }

    suspend fun recordAutoSyncCompleted(timestamp: Long = System.currentTimeMillis()) {
        val current = getSyncPreferencesSnapshot()
        dao.upsertSyncPreferences(current.copy(lastAutoSyncAt = timestamp))
    }

    suspend fun setCatalogSource(source: String) {
        val normalized = source.trim().ifEmpty { DEFAULT_GITHUB_REPO }
        val current = getSyncPreferencesSnapshot()
        val changed = current.catalogSource != normalized
        dao.upsertSyncPreferences(
            current.copy(
                catalogSource = normalized,
                lastCatalogEtag = if (changed) "" else current.lastCatalogEtag,
                lastCatalogVersion = if (changed) "" else current.lastCatalogVersion
            )
        )
    }

    suspend fun setRoomRelayConfig(relayUrl: String, guestBaseUrl: String) {
        val current = getSyncPreferencesSnapshot()
        dao.upsertSyncPreferences(
            current.copy(
                roomRelayUrl = relayUrl.trim().ifEmpty { DEFAULT_ROOM_RELAY_URL },
                guestPwaBaseUrl = guestBaseUrl.trim().ifEmpty { DEFAULT_GUEST_PWA_BASE_URL }
            )
        )
    }

    suspend fun syncFromGitHubCatalog(
        client: CatalogRemoteClient = GitHubCatalogClient(),
        forceCheck: Boolean = false
    ): CatalogSyncOutcome {
        val prefs = getSyncPreferencesSnapshot()
        val source = prefs.catalogSource.trim().ifEmpty { DEFAULT_GITHUB_REPO }
        val result = client.fetchCatalog(
            source = source,
            cachedEtag = prefs.lastCatalogEtag,
            bypassEtag = forceCheck
        )
        val now = System.currentTimeMillis()
        return when (result) {
            is FetchCatalogResult.Unchanged -> {
                dao.upsertSyncPreferences(prefs.copy(lastAutoSyncAt = now))
                CatalogSyncOutcome.UpToDate(prefs.lastCatalogVersion)
            }
            is FetchCatalogResult.Error -> CatalogSyncOutcome.Error(result.message)
            is FetchCatalogResult.Updated -> {
                val currentPacks = getCurrentPacksSnapshot()
                val packsById = currentPacks.associateBy { it.id }
                var addedItemsTotal = 0
                var updatedPacksTotal = 0
                val dynamicPacks = currentPacks.toMutableList()

                for (remotePack in result.payload.packs) {
                    val localPack = packsById[remotePack.id] ?: continue
                    val categoryLabel = if (localPack.mode == GameMode.QUESTIONS) {
                        localPack.questionItems.firstOrNull()?.category ?: remotePack.category
                    } else {
                        localPack.wordItems.firstOrNull()?.category ?: remotePack.category
                    }

                    if (localPack.mode == GameMode.WORDS && remotePack.mode == GameMode.WORDS) {
                        val crossGameWords = getCrossGameWords(dynamicPacks, localPack.targetGame)
                        val newWords = filterUnseenRemoteWords(
                            existingPack = localPack,
                            remoteWords = remotePack.words,
                            crossGameWords = crossGameWords
                        ).map { it.copy(category = categoryLabel) }

                        if (newWords.isNotEmpty()) {
                            appendItemsToPack(
                                pack = localPack,
                                newWords = newWords,
                                newQuestions = emptyList()
                            )
                            val refreshedPack = localPack.copy(wordItems = localPack.wordItems + newWords)
                            val idx = dynamicPacks.indexOfFirst { it.id == localPack.id }
                            if (idx >= 0) dynamicPacks[idx] = refreshedPack
                            addedItemsTotal += newWords.size
                            updatedPacksTotal++
                        }
                    } else if (localPack.mode == GameMode.AGE_QUESTIONS && remotePack.mode == GameMode.AGE_QUESTIONS) {
                        val newAgePrompts = filterUnseenRemoteAgeQuestions(
                            existingPack = localPack,
                            remoteQuestions = remotePack.words
                        ).map { it.copy(category = categoryLabel) }

                        if (newAgePrompts.isNotEmpty()) {
                            appendItemsToPack(
                                pack = localPack,
                                newWords = newAgePrompts,
                                newQuestions = emptyList()
                            )
                            val refreshedPack = localPack.copy(wordItems = localPack.wordItems + newAgePrompts)
                            val idx = dynamicPacks.indexOfFirst { it.id == localPack.id }
                            if (idx >= 0) dynamicPacks[idx] = refreshedPack
                            addedItemsTotal += newAgePrompts.size
                            updatedPacksTotal++
                        }
                    } else if (localPack.mode == GameMode.QUESTIONS && remotePack.mode == GameMode.QUESTIONS) {
                        val newQuestions = filterUnseenRemoteQuestions(
                            existingPack = localPack,
                            remoteQuestions = remotePack.questions
                        ).map { it.copy(category = categoryLabel) }

                        if (newQuestions.isNotEmpty()) {
                            appendItemsToPack(
                                pack = localPack,
                                newWords = emptyList(),
                                newQuestions = newQuestions
                            )
                            addedItemsTotal += newQuestions.size
                            updatedPacksTotal++
                        }
                    }
                }

                dao.upsertSyncPreferences(
                    prefs.copy(
                        lastAutoSyncAt = now,
                        lastCatalogEtag = result.etag,
                        lastCatalogVersion = result.payload.catalogVersion,
                        lastSyncedItemCount = if (addedItemsTotal > 0) addedItemsTotal else prefs.lastSyncedItemCount
                    )
                )

                if (addedItemsTotal > 0) {
                    CatalogSyncOutcome.Synced(
                        addedItems = addedItemsTotal,
                        updatedPacks = updatedPacksTotal,
                        catalogVersion = result.payload.catalogVersion
                    )
                } else {
                    CatalogSyncOutcome.UpToDate(result.payload.catalogVersion)
                }
            }
        }
    }

    suspend fun recordPlayedPrompt(promptKey: String, packId: String) {
        dao.insertPlayedPrompt(
            PlayedPromptEntity(
                promptKey = promptKey,
                packId = packId,
                playedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetPlayedHistoryForPack(packId: String) {
        dao.clearPlayedPromptsForPack(packId)
    }

    suspend fun resetAllPlayedHistory() {
        dao.clearAllPlayedPrompts()
    }

    suspend fun saveCustomPack(
        packId: Long?,
        title: String,
        description: String,
        mode: GameMode,
        wordItems: List<WordItem>,
        questionItems: List<QuestionItem>,
        targetGame: PackTargetGame = PackTargetGame.SHARED
    ): Long {
        val resolvedTarget = when (mode) {
            GameMode.QUESTIONS -> PackTargetGame.IMPOSTER
            GameMode.AGE_QUESTIONS -> PackTargetGame.ACT_YOUR_AGE
            GameMode.WORDS -> targetGame
        }
        val packEntity = CustomPackEntity(
            id = packId ?: 0L,
            title = title.trim(),
            description = description.trim(),
            mode = mode.name,
            targetGame = resolvedTarget.name
        )
        val itemEntities = when (mode) {
            GameMode.WORDS,
            GameMode.AGE_QUESTIONS -> wordItems.map {
                CustomPromptItemEntity(
                    packId = packId ?: 0L,
                    category = it.category.trim(),
                    primaryText = it.word.trim(),
                    imposterQuestionText = ""
                )
            }
            GameMode.QUESTIONS -> questionItems.map {
                CustomPromptItemEntity(
                    packId = packId ?: 0L,
                    category = it.category.trim(),
                    primaryText = it.mainQuestion.trim(),
                    imposterQuestionText = it.imposterQuestion.trim()
                )
            }
        }
        val savedId = dao.upsertPackWithItems(packEntity, itemEntities)
        dao.upsertPackFreshness(PackFreshnessEntity(packId = "custom_$savedId"))
        return savedId
    }

    suspend fun appendItemsToPack(
        pack: ContentPack,
        newWords: List<WordItem>,
        newQuestions: List<QuestionItem>
    ) {
        if (pack.isCustom) {
            val dbId = pack.id.removePrefix("custom_").toLongOrNull() ?: return
            val existingWords = pack.wordItems.map { it.word.lowercase() }.toSet()
            val existingQuestions = pack.questionItems.map { it.mainQuestion.lowercase() }.toSet()
            val toInsert = when (pack.mode) {
                GameMode.WORDS,
                GameMode.AGE_QUESTIONS -> newWords
                    .filter { it.word.trim().lowercase() !in existingWords }
                    .distinctBy { it.word.trim().lowercase() }
                    .map {
                        CustomPromptItemEntity(
                            packId = dbId,
                            category = it.category.trim(),
                            primaryText = it.word.trim(),
                            imposterQuestionText = ""
                        )
                    }
                GameMode.QUESTIONS -> newQuestions
                    .filter { it.mainQuestion.trim().lowercase() !in existingQuestions }
                    .distinctBy { it.mainQuestion.trim().lowercase() }
                    .map {
                        CustomPromptItemEntity(
                            packId = dbId,
                            category = it.category.trim(),
                            primaryText = it.mainQuestion.trim(),
                            imposterQuestionText = it.imposterQuestion.trim()
                        )
                    }
            }
            if (toInsert.isNotEmpty()) {
                dao.insertItems(toInsert)
                dao.upsertPackFreshness(PackFreshnessEntity(packId = pack.id))
            }
        } else {
            val existingWords = pack.wordItems.map { it.word.lowercase() }.toSet()
            val existingQuestions = pack.questionItems.map { it.mainQuestion.lowercase() }.toSet()
            val toInsert = when (pack.mode) {
                GameMode.WORDS,
                GameMode.AGE_QUESTIONS -> newWords
                    .filter { it.word.trim().lowercase() !in existingWords }
                    .distinctBy { it.word.trim().lowercase() }
                    .map {
                        PackExpansionItemEntity(
                            packId = pack.id,
                            mode = pack.mode.name,
                            category = it.category.trim(),
                            primaryText = it.word.trim(),
                            imposterQuestionText = ""
                        )
                    }
                GameMode.QUESTIONS -> newQuestions
                    .filter { it.mainQuestion.trim().lowercase() !in existingQuestions }
                    .distinctBy { it.mainQuestion.trim().lowercase() }
                    .map {
                        PackExpansionItemEntity(
                            packId = pack.id,
                            mode = GameMode.QUESTIONS.name,
                            category = it.category.trim(),
                            primaryText = it.mainQuestion.trim(),
                            imposterQuestionText = it.imposterQuestion.trim()
                        )
                    }
            }
            if (toInsert.isNotEmpty()) {
                dao.insertPackExpansions(toInsert)
                dao.upsertPackFreshness(PackFreshnessEntity(packId = pack.id))
            }
        }
    }

    suspend fun replaceItemsInPack(
        pack: ContentPack,
        newWords: List<WordItem>,
        newQuestions: List<QuestionItem>
    ) {
        if (pack.isCustom) {
            val dbId = pack.id.removePrefix("custom_").toLongOrNull() ?: return
            val toInsert = when (pack.mode) {
                GameMode.WORDS,
                GameMode.AGE_QUESTIONS -> newWords
                    .distinctBy { it.word.trim().lowercase() }
                    .map {
                        CustomPromptItemEntity(
                            packId = dbId,
                            category = it.category.trim(),
                            primaryText = it.word.trim(),
                            imposterQuestionText = ""
                        )
                    }
                GameMode.QUESTIONS -> newQuestions
                    .distinctBy { it.mainQuestion.trim().lowercase() }
                    .map {
                        CustomPromptItemEntity(
                            packId = dbId,
                            category = it.category.trim(),
                            primaryText = it.mainQuestion.trim(),
                            imposterQuestionText = it.imposterQuestion.trim()
                        )
                    }
            }
            if (toInsert.isNotEmpty()) {
                dao.replaceCustomPackItems(dbId, toInsert)
                dao.clearPlayedPromptsForPack(pack.id)
                dao.upsertPackFreshness(PackFreshnessEntity(packId = pack.id))
            }
        } else {
            val toInsert = when (pack.mode) {
                GameMode.WORDS,
                GameMode.AGE_QUESTIONS -> newWords
                    .distinctBy { it.word.trim().lowercase() }
                    .map {
                        PackExpansionItemEntity(
                            packId = pack.id,
                            mode = pack.mode.name,
                            category = it.category.trim(),
                            primaryText = it.word.trim(),
                            imposterQuestionText = ""
                        )
                    }
                GameMode.QUESTIONS -> newQuestions
                    .distinctBy { it.mainQuestion.trim().lowercase() }
                    .map {
                        PackExpansionItemEntity(
                            packId = pack.id,
                            mode = GameMode.QUESTIONS.name,
                            category = it.category.trim(),
                            primaryText = it.mainQuestion.trim(),
                            imposterQuestionText = it.imposterQuestion.trim()
                        )
                    }
            }
            if (toInsert.isNotEmpty()) {
                dao.replaceBuiltInPackItems(pack.id, toInsert)
                dao.clearPlayedPromptsForPack(pack.id)
                dao.upsertPackFreshness(PackFreshnessEntity(packId = pack.id))
            }
        }
    }

    suspend fun deleteCustomPack(packId: Long) {
        dao.deletePackById(packId)
        dao.clearPlayedPromptsForPack("custom_$packId")
    }

    suspend fun recordRecentPlayers(names: List<String>) {
        val now = System.currentTimeMillis()
        val entities = names
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .mapIndexed { index, name ->
                RecentPlayerEntity(name = name, lastUsedAt = now - index)
            }
        if (entities.isNotEmpty()) {
            dao.upsertRecentPlayers(entities)
        }
    }

    suspend fun removeRecentPlayer(name: String) {
        dao.deleteRecentPlayer(name)
    }

    suspend fun clearRecentPlayers() {
        dao.clearRecentPlayers()
    }

    private fun buildMergedPacks(
        customList: List<CustomPackWithItems>,
        expansionList: List<PackExpansionItemEntity>,
        overrideStates: List<PackOverrideStateEntity>,
        playedKeys: Set<String>
    ): List<ContentPack> {
        val expansionsByPackId = expansionList.groupBy { it.packId }
        val replacedPackIds = overrideStates
            .filter { it.replaceBuiltInItems }
            .map { it.packId }
            .toSet()

        val enrichedBuiltIn = BuiltInContentCatalog.builtInPacks.map { basePack ->
            val extra = expansionsByPackId[basePack.id].orEmpty()
            val shouldReplaceBuiltIn = basePack.id in replacedPackIds && extra.isNotEmpty()
            when (basePack.mode) {
                GameMode.WORDS -> {
                    val extraItems = extra.map {
                        WordItem(
                            id = "exp_w_${it.id}",
                            category = it.category,
                            word = it.primaryText
                        )
                    }
                    val mergedWords = if (shouldReplaceBuiltIn) extraItems else basePack.wordItems + extraItems
                    val unplayed = mergedWords.count { "W:${it.id}" !in playedKeys }
                    basePack.copy(
                        wordItems = mergedWords,
                        unplayedCountOverride = unplayed
                    )
                }
                GameMode.AGE_QUESTIONS -> {
                    val extraItems = extra.map {
                        WordItem(
                            id = "exp_aya_${it.id}",
                            category = it.category,
                            word = it.primaryText
                        )
                    }
                    val mergedPrompts = if (shouldReplaceBuiltIn) extraItems else basePack.wordItems + extraItems
                    basePack.copy(
                        wordItems = mergedPrompts,
                        unplayedCountOverride = mergedPrompts.size
                    )
                }
                GameMode.QUESTIONS -> {
                    val extraItems = extra.map {
                        QuestionItem(
                            id = "exp_q_${it.id}",
                            category = it.category,
                            mainQuestion = it.primaryText,
                            imposterQuestion = it.imposterQuestionText
                        )
                    }
                    val mergedQuestions = if (shouldReplaceBuiltIn) extraItems else basePack.questionItems + extraItems
                    val unplayed = mergedQuestions.count { "Q:${it.id}" !in playedKeys }
                    basePack.copy(
                        questionItems = mergedQuestions,
                        unplayedCountOverride = unplayed
                    )
                }
            }
        }

        val customPacks = customList.map { it.toDomain(playedKeys) }
        return enrichedBuiltIn + customPacks
    }

    private fun CustomPackWithItems.toDomain(playedKeys: Set<String>): ContentPack {
        val gameMode = runCatching { GameMode.valueOf(pack.mode) }.getOrDefault(GameMode.WORDS)
        val parsedTarget = runCatching { PackTargetGame.valueOf(pack.targetGame) }
            .getOrDefault(PackTargetGame.SHARED)
        val resolvedTarget = when (gameMode) {
            GameMode.QUESTIONS -> PackTargetGame.IMPOSTER
            GameMode.AGE_QUESTIONS -> PackTargetGame.ACT_YOUR_AGE
            GameMode.WORDS -> parsedTarget
        }
        val domainId = "custom_${pack.id}"
        return when (gameMode) {
            GameMode.WORDS -> {
                val words = items.map {
                    WordItem(
                        id = "cw_${it.id}",
                        category = it.category,
                        word = it.primaryText
                    )
                }
                ContentPack(
                    id = domainId,
                    title = pack.title,
                    description = pack.description.ifBlank { "Custom word pack" },
                    mode = GameMode.WORDS,
                    targetGame = resolvedTarget,
                    isCustom = true,
                    wordItems = words,
                    unplayedCountOverride = words.count { "W:${it.id}" !in playedKeys }
                )
            }
            GameMode.AGE_QUESTIONS -> {
                val prompts = items.map {
                    WordItem(
                        id = "caya_${it.id}",
                        category = it.category,
                        word = it.primaryText
                    )
                }
                ContentPack(
                    id = domainId,
                    title = pack.title,
                    description = pack.description.ifBlank { "Custom Act Your Age deck" },
                    mode = GameMode.AGE_QUESTIONS,
                    targetGame = PackTargetGame.ACT_YOUR_AGE,
                    isCustom = true,
                    wordItems = prompts,
                    unplayedCountOverride = prompts.size
                )
            }
            GameMode.QUESTIONS -> {
                val questions = items.map {
                    QuestionItem(
                        id = "cq_${it.id}",
                        category = it.category,
                        mainQuestion = it.primaryText,
                        imposterQuestion = it.imposterQuestionText
                    )
                }
                ContentPack(
                    id = domainId,
                    title = pack.title,
                    description = pack.description.ifBlank { "Custom question pack" },
                    mode = GameMode.QUESTIONS,
                    targetGame = resolvedTarget,
                    isCustom = true,
                    questionItems = questions,
                    unplayedCountOverride = questions.count { "Q:${it.id}" !in playedKeys }
                )
            }
        }
    }

    fun getCrossGameWords(
        allPacks: List<ContentPack>,
        targetGame: PackTargetGame
    ): List<String> {
        return when (targetGame) {
            PackTargetGame.JUST_ONE -> allPacks
                .filter { it.mode == GameMode.WORDS && it.targetGame == PackTargetGame.IMPOSTER }
                .flatMap { pack -> pack.wordItems.map { it.word } }
            PackTargetGame.IMPOSTER -> allPacks
                .filter { it.mode == GameMode.WORDS && it.targetGame == PackTargetGame.JUST_ONE }
                .flatMap { pack -> pack.wordItems.map { it.word } }
            PackTargetGame.ACT_YOUR_AGE,
            PackTargetGame.SHARED -> emptyList()
        }
    }
}

fun filterUnseenRemoteWords(
    existingPack: ContentPack,
    remoteWords: List<WordItem>,
    crossGameWords: List<String>
): List<WordItem> {
    if (existingPack.mode != GameMode.WORDS) return emptyList()
    val requireSingleWord = existingPack.targetGame == PackTargetGame.JUST_ONE

    val existingExact = existingPack.wordItems
        .map { normalizePromptKey(it.word) }
        .filter { it.isNotEmpty() }
        .toMutableSet()
    val existingStems = existingPack.wordItems
        .map { clueStemKey(it.word) }
        .filter { it.isNotEmpty() }
        .toMutableSet()

    val crossExact = crossGameWords.map { normalizePromptKey(it) }.filter { it.isNotEmpty() }.toSet()
    val crossStems = crossGameWords.map { clueStemKey(it) }.filter { it.isNotEmpty() }.toSet()

    return buildList {
        for (candidate in remoteWords) {
            val cleanWord = candidate.word.trim()
            if (cleanWord.isEmpty()) continue
            if (requireSingleWord && !isSingleWordClueValid(cleanWord)) continue

            val exact = normalizePromptKey(cleanWord)
            val stem = clueStemKey(cleanWord)
            if (exact.isEmpty()) continue
            if (exact in existingExact || stem in existingStems) continue
            if (exact in crossExact || stem in crossStems) continue

            existingExact.add(exact)
            if (stem.isNotEmpty()) existingStems.add(stem)
            add(candidate.copy(word = cleanWord))
        }
    }
}

fun filterUnseenRemoteQuestions(
    existingPack: ContentPack,
    remoteQuestions: List<QuestionItem>
): List<QuestionItem> {
    if (existingPack.mode != GameMode.QUESTIONS) return emptyList()
    val existingExact = existingPack.questionItems
        .map { normalizePromptKey(it.mainQuestion) }
        .filter { it.isNotEmpty() }
        .toMutableSet()

    return buildList {
        for (candidate in remoteQuestions) {
            val mainQ = candidate.mainQuestion.trim()
            val imposterQ = candidate.imposterQuestion.trim()
            if (mainQ.isEmpty() || imposterQ.isEmpty()) continue
            if (normalizePromptKey(mainQ) == normalizePromptKey(imposterQ)) continue
            if (isSimpleNumberQuestion(mainQ) || isSimpleNumberQuestion(imposterQ)) continue

            val key = normalizePromptKey(mainQ)
            if (key.isEmpty() || !existingExact.add(key)) continue
            add(candidate.copy(mainQuestion = mainQ, imposterQuestion = imposterQ))
        }
    }
}

fun filterUnseenRemoteAgeQuestions(
    existingPack: ContentPack,
    remoteQuestions: List<WordItem>
): List<WordItem> {
    if (existingPack.mode != GameMode.AGE_QUESTIONS) return emptyList()
    val existingExact = existingPack.wordItems
        .map { normalizePromptKey(it.word) }
        .filter { it.isNotEmpty() }
        .toMutableSet()

    return buildList {
        for (candidate in remoteQuestions) {
            val clean = candidate.word.trim()
            if (!isActYourAgeQuestionValid(clean)) continue
            val key = normalizePromptKey(clean)
            if (key.isEmpty() || !existingExact.add(key)) continue
            add(candidate.copy(word = clean))
        }
    }
}

