package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DEFAULT_GITHUB_REPO
import com.example.data.local.SyncPreferencesEntity
import com.example.data.model.ContentPack
import com.example.data.model.GameMode
import com.example.data.model.PackTargetGame
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem
import com.example.data.repository.CatalogSyncOutcome
import com.example.data.repository.GameRepository
import com.example.data.sync.CatalogRemoteClient
import com.example.data.sync.GitHubCatalogClient
import com.example.data.sync.resolveGitHubCatalogUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableWordDraft(
    val localId: Int,
    val category: String,
    val word: String
)

data class EditableQuestionDraft(
    val localId: Int,
    val category: String,
    val mainQuestion: String,
    val imposterQuestion: String
)

data class PackEditorState(
    val isOpen: Boolean = false,
    val editingPackDbId: Long? = null,
    val title: String = "",
    val description: String = "",
    val mode: GameMode = GameMode.WORDS,
    val targetGame: PackTargetGame = PackTargetGame.SHARED,
    val defaultCategory: String = "",
    val wordDrafts: List<EditableWordDraft> = emptyList(),
    val questionDrafts: List<EditableQuestionDraft> = emptyList(),
    val newWordInput: String = "",
    val newMainQuestionInput: String = "",
    val newImposterQuestionInput: String = "",
    val errorMessage: String? = null
)

sealed interface CatalogSyncStatus {
    data object Idle : CatalogSyncStatus
    data object Syncing : CatalogSyncStatus
    data class Synced(
        val addedItems: Int,
        val updatedPacks: Int,
        val catalogVersion: String,
        val purgedItems: Int = 0
    ) : CatalogSyncStatus

    data class UpToDate(val catalogVersion: String) : CatalogSyncStatus
    data class Error(val message: String) : CatalogSyncStatus
}

data class CatalogSourceDialogState(
    val isOpen: Boolean = false,
    val input: String = DEFAULT_GITHUB_REPO,
    val errorMessage: String? = null
)

class PacksViewModel(
    private val repository: GameRepository,
    private val catalogClient: CatalogRemoteClient = GitHubCatalogClient()
) : ViewModel() {

    val allPacks: StateFlow<List<ContentPack>> = repository.allPacks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val syncPreferences: StateFlow<SyncPreferencesEntity> = repository.syncPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SyncPreferencesEntity()
        )

    val hasPlayedHistory: StateFlow<Boolean> = repository.playedPromptKeys
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    private val _editorState = MutableStateFlow(PackEditorState())
    val editorState: StateFlow<PackEditorState> = _editorState.asStateFlow()

    private val _catalogSyncStatus = MutableStateFlow<CatalogSyncStatus>(CatalogSyncStatus.Idle)
    val catalogSyncStatus: StateFlow<CatalogSyncStatus> = _catalogSyncStatus.asStateFlow()

    private val _sourceDialogState = MutableStateFlow(CatalogSourceDialogState())
    val sourceDialogState: StateFlow<CatalogSourceDialogState> = _sourceDialogState.asStateFlow()

    private var syncJob: Job? = null
    private var startupSyncChecked = false
    private var nextLocalId = 1

    // ==================== MANUAL PACK EDITOR ====================

    fun openCreatePack(
        initialMode: GameMode = GameMode.WORDS,
        initialTargetGame: PackTargetGame = PackTargetGame.SHARED
    ) {
        val resolvedMode = when (initialTargetGame) {
            PackTargetGame.ACT_YOUR_AGE -> GameMode.AGE_QUESTIONS
            PackTargetGame.HERD_MENTALITY -> GameMode.HERD_QUESTIONS
            PackTargetGame.BLANK_SLATE -> GameMode.BLANK_SLATE_CUES
            else -> initialMode
        }
        val resolvedTarget = when (resolvedMode) {
            GameMode.QUESTIONS -> PackTargetGame.IMPOSTER
            GameMode.AGE_QUESTIONS -> PackTargetGame.ACT_YOUR_AGE
            GameMode.HERD_QUESTIONS -> PackTargetGame.HERD_MENTALITY
            GameMode.BLANK_SLATE_CUES -> PackTargetGame.BLANK_SLATE
            GameMode.WORDS -> initialTargetGame
        }
        _editorState.value = PackEditorState(
            isOpen = true,
            editingPackDbId = null,
            mode = resolvedMode,
            targetGame = resolvedTarget
        )
    }

    fun openEditPack(pack: ContentPack) {
        val dbId = pack.id.removePrefix("custom_").toLongOrNull() ?: return
        val wordDrafts = pack.wordItems.map {
            EditableWordDraft(
                localId = nextLocalId++,
                category = it.category,
                word = it.word
            )
        }
        val questionDrafts = pack.questionItems.map {
            EditableQuestionDraft(
                localId = nextLocalId++,
                category = it.category,
                mainQuestion = it.mainQuestion,
                imposterQuestion = it.imposterQuestion
            )
        }
        val inferredCategory = wordDrafts.firstOrNull()?.category
            ?: questionDrafts.firstOrNull()?.category
            ?: pack.title

        _editorState.value = PackEditorState(
            isOpen = true,
            editingPackDbId = dbId,
            title = pack.title,
            description = pack.description,
            mode = pack.mode,
            targetGame = pack.targetGame,
            defaultCategory = inferredCategory,
            wordDrafts = wordDrafts,
            questionDrafts = questionDrafts
        )
    }

    fun closeEditor() {
        _editorState.value = PackEditorState()
    }

    fun updateTitle(title: String) {
        _editorState.update { it.copy(title = title, errorMessage = null) }
    }

    fun updateDescription(description: String) {
        _editorState.update { it.copy(description = description) }
    }

    fun updateMode(mode: GameMode) {
        _editorState.update {
            if (it.editingPackDbId != null) {
                it
            } else {
                val resolvedTarget = when (mode) {
                    GameMode.QUESTIONS -> PackTargetGame.IMPOSTER
                    GameMode.AGE_QUESTIONS -> PackTargetGame.ACT_YOUR_AGE
                    GameMode.HERD_QUESTIONS -> PackTargetGame.HERD_MENTALITY
                    GameMode.BLANK_SLATE_CUES -> PackTargetGame.BLANK_SLATE
                    GameMode.WORDS -> if (
                        it.targetGame == PackTargetGame.ACT_YOUR_AGE ||
                        it.targetGame == PackTargetGame.HERD_MENTALITY ||
                        it.targetGame == PackTargetGame.BLANK_SLATE
                    ) {
                        PackTargetGame.SHARED
                    } else {
                        it.targetGame
                    }
                }
                it.copy(
                    mode = mode,
                    targetGame = resolvedTarget,
                    errorMessage = null
                )
            }
        }
    }

    fun updateEditorTargetGame(targetGame: PackTargetGame) {
        _editorState.update {
            if (it.mode != GameMode.WORDS) it else it.copy(targetGame = targetGame)
        }
    }

    fun updateDefaultCategory(category: String) {
        _editorState.update { it.copy(defaultCategory = category, errorMessage = null) }
    }

    fun updateNewWordInput(text: String) {
        _editorState.update { it.copy(newWordInput = text, errorMessage = null) }
    }

    fun updateNewMainQuestionInput(text: String) {
        _editorState.update { it.copy(newMainQuestionInput = text, errorMessage = null) }
    }

    fun updateNewImposterQuestionInput(text: String) {
        _editorState.update { it.copy(newImposterQuestionInput = text, errorMessage = null) }
    }

    fun addWordDraft() {
        val state = _editorState.value
        val word = state.newWordInput.trim()
        val category = state.defaultCategory.trim().ifEmpty { state.title.trim() }
        if (word.isEmpty()) {
            val msg = when (state.mode) {
                GameMode.AGE_QUESTIONS -> "Enter an Act Your Age question to add."
                GameMode.HERD_QUESTIONS -> "Enter a Herd Mentality prompt to add."
                GameMode.BLANK_SLATE_CUES -> "Enter a Blank Slate cue (use ______ for the blank)."
                else -> "Enter a secret word to add."
            }
            _editorState.update { it.copy(errorMessage = msg) }
            return
        }
        if (category.isEmpty()) {
            _editorState.update { it.copy(errorMessage = "Enter a category or pack name first.") }
            return
        }
        _editorState.update {
            it.copy(
                wordDrafts = it.wordDrafts + EditableWordDraft(
                    localId = nextLocalId++,
                    category = category,
                    word = word
                ),
                newWordInput = "",
                errorMessage = null
            )
        }
    }

    fun removeWordDraft(localId: Int) {
        _editorState.update { state ->
            state.copy(wordDrafts = state.wordDrafts.filterNot { it.localId == localId })
        }
    }

    fun addQuestionDraft() {
        val state = _editorState.value
        val mainQ = state.newMainQuestionInput.trim()
        val imposterQ = state.newImposterQuestionInput.trim()
        val category = state.defaultCategory.trim().ifEmpty { state.title.trim() }

        if (category.isEmpty()) {
            _editorState.update { it.copy(errorMessage = "Enter a category or pack name first.") }
            return
        }
        if (mainQ.isEmpty() || imposterQ.isEmpty()) {
            _editorState.update {
                it.copy(errorMessage = "Enter both the group question and the imposter's silly question.")
            }
            return
        }
        _editorState.update {
            it.copy(
                questionDrafts = it.questionDrafts + EditableQuestionDraft(
                    localId = nextLocalId++,
                    category = category,
                    mainQuestion = mainQ,
                    imposterQuestion = imposterQ
                ),
                newMainQuestionInput = "",
                newImposterQuestionInput = "",
                errorMessage = null
            )
        }
    }

    fun removeQuestionDraft(localId: Int) {
        _editorState.update { state ->
            state.copy(questionDrafts = state.questionDrafts.filterNot { it.localId == localId })
        }
    }

    fun savePack() {
        val state = _editorState.value
        val title = state.title.trim()
        if (title.isEmpty()) {
            _editorState.update { it.copy(errorMessage = "Give your pack a name.") }
            return
        }
        val itemCount = if (state.mode == GameMode.QUESTIONS) state.questionDrafts.size else state.wordDrafts.size
        if (itemCount == 0) {
            _editorState.update { it.copy(errorMessage = "Add at least one item before saving.") }
            return
        }

        val wordItems = state.wordDrafts.map {
            WordItem(id = "", category = it.category, word = it.word)
        }
        val questionItems = state.questionDrafts.map {
            QuestionItem(
                id = "",
                category = it.category,
                mainQuestion = it.mainQuestion,
                imposterQuestion = it.imposterQuestion
            )
        }

        viewModelScope.launch {
            repository.saveCustomPack(
                packId = state.editingPackDbId,
                title = title,
                description = state.description.trim(),
                mode = state.mode,
                wordItems = wordItems,
                questionItems = questionItems,
                targetGame = state.targetGame
            )
            closeEditor()
        }
    }

    fun deleteCustomPack(pack: ContentPack) {
        val dbId = pack.id.removePrefix("custom_").toLongOrNull() ?: return
        viewModelScope.launch {
            repository.deleteCustomPack(dbId)
        }
    }

    // ==================== GITHUB SHARED CATALOG SYNC ====================

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoTopUpEnabled(enabled)
        }
    }

    fun resetAllPlayedHistory() {
        viewModelScope.launch {
            repository.resetAllPlayedHistory()
        }
    }

    fun openCatalogSourceDialog() {
        val current = syncPreferences.value.catalogSource.ifBlank { DEFAULT_GITHUB_REPO }
        _sourceDialogState.value = CatalogSourceDialogState(
            isOpen = true,
            input = current,
            errorMessage = null
        )
    }

    fun closeCatalogSourceDialog() {
        _sourceDialogState.value = CatalogSourceDialogState()
    }

    fun updateCatalogSourceInput(value: String) {
        _sourceDialogState.update { it.copy(input = value, errorMessage = null) }
    }

    fun resetCatalogSourceToDefault() {
        _sourceDialogState.update { it.copy(input = DEFAULT_GITHUB_REPO, errorMessage = null) }
    }

    fun saveCatalogSourceAndSync() {
        val raw = _sourceDialogState.value.input.trim().ifEmpty { DEFAULT_GITHUB_REPO }
        try {
            resolveGitHubCatalogUrl(raw)
        } catch (e: IllegalArgumentException) {
            _sourceDialogState.update {
                it.copy(errorMessage = e.message ?: "Enter owner/repo or a full HTTPS URL.")
            }
            return
        }

        viewModelScope.launch {
            repository.setCatalogSource(raw)
            closeCatalogSourceDialog()
            syncCatalogNow()
        }
    }

    /**
     * Quietly checks GitHub catalog on app launch over any internet connection (cellular or Wi-Fi),
     * skipping download cleanly via ETag when nothing has changed and never interrupting gameplay.
     */
    fun maybeRunStartupCatalogSync(isNetworkConnected: Boolean) {
        if (startupSyncChecked || !isNetworkConnected) return
        startupSyncChecked = true

        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            try {
                val prefs = repository.getSyncPreferencesSnapshot()
                if (!prefs.autoTopUpEnabled) return@launch

                when (val outcome = repository.syncFromGitHubCatalog(client = catalogClient, forceCheck = false)) {
                    is CatalogSyncOutcome.Synced -> {
                        _catalogSyncStatus.value = CatalogSyncStatus.Synced(
                            addedItems = outcome.addedItems,
                            updatedPacks = outcome.updatedPacks,
                            catalogVersion = outcome.catalogVersion,
                            purgedItems = outcome.purgedItems
                        )
                    }
                    is CatalogSyncOutcome.UpToDate -> {
                        if (_catalogSyncStatus.value is CatalogSyncStatus.Idle) {
                            _catalogSyncStatus.value = CatalogSyncStatus.UpToDate(outcome.catalogVersion)
                        }
                    }
                    is CatalogSyncOutcome.Error -> {
                        // Silent startup failure; keep local packs playable without bothering players
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Silent background best-effort
            }
        }
    }

    fun syncCatalogNow() {
        syncJob?.cancel()
        _catalogSyncStatus.value = CatalogSyncStatus.Syncing
        syncJob = viewModelScope.launch {
            try {
                when (val outcome = repository.syncFromGitHubCatalog(client = catalogClient, forceCheck = true)) {
                    is CatalogSyncOutcome.Synced -> {
                        _catalogSyncStatus.value = CatalogSyncStatus.Synced(
                            addedItems = outcome.addedItems,
                            updatedPacks = outcome.updatedPacks,
                            catalogVersion = outcome.catalogVersion,
                            purgedItems = outcome.purgedItems
                        )
                    }
                    is CatalogSyncOutcome.UpToDate -> {
                        _catalogSyncStatus.value = CatalogSyncStatus.UpToDate(outcome.catalogVersion)
                    }
                    is CatalogSyncOutcome.Error -> {
                        _catalogSyncStatus.value = CatalogSyncStatus.Error(outcome.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _catalogSyncStatus.value = CatalogSyncStatus.Error(
                    e.localizedMessage ?: "Unable to sync pack catalog."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        syncJob?.cancel()
    }

    class Factory(
        private val repository: GameRepository,
        private val catalogClient: CatalogRemoteClient = GitHubCatalogClient()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PacksViewModel(repository, catalogClient) as T
        }
    }
}
