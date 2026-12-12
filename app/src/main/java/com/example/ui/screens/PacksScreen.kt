package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.ContentPack
import com.example.data.model.GameMode
import com.example.data.model.PackTargetGame
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.PackEditorState

import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import com.example.data.local.DEFAULT_GITHUB_REPO
import com.example.data.local.SyncPreferencesEntity
import com.example.data.sync.formatCatalogSourceDisplay
import com.example.ui.viewmodel.CatalogSourceDialogState
import com.example.ui.viewmodel.CatalogSyncStatus
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacksScreen(
    packs: List<ContentPack>,
    editorState: PackEditorState,
    catalogSyncStatus: CatalogSyncStatus,
    sourceDialogState: CatalogSourceDialogState,
    syncPreferences: SyncPreferencesEntity,
    hasPlayedHistory: Boolean,
    onCreateNewPack: (GameMode, PackTargetGame) -> Unit,
    onEditCustomPack: (ContentPack) -> Unit,
    onDeleteCustomPack: (ContentPack) -> Unit,
    onSyncCatalogNow: () -> Unit,
    onSetAutoSync: (Boolean) -> Unit,
    onOpenSourceDialog: () -> Unit,
    onCloseSourceDialog: () -> Unit,
    onSourceInputChange: (String) -> Unit,
    onResetSourceDefault: () -> Unit,
    onSaveSourceAndSync: () -> Unit,
    onResetPlayedHistory: () -> Unit,
    onEditorClose: () -> Unit,
    onEditorTitleChange: (String) -> Unit,
    onEditorDescriptionChange: (String) -> Unit,
    onEditorModeChange: (GameMode) -> Unit,
    onEditorTargetGameChange: (PackTargetGame) -> Unit,
    onEditorCategoryChange: (String) -> Unit,
    onEditorWordInputChange: (String) -> Unit,
    onEditorAddWord: () -> Unit,
    onEditorRemoveWord: (Int) -> Unit,
    onEditorMainQuestionChange: (String) -> Unit,
    onEditorImposterQuestionChange: (String) -> Unit,
    onEditorAddQuestion: () -> Unit,
    onEditorRemoveQuestion: (Int) -> Unit,
    onEditorSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeFilter by remember { mutableStateOf<GameMode?>(null) }
    var targetFilter by remember { mutableStateOf<PackTargetGame?>(null) }
    var showResetHistoryDialog by remember { mutableStateOf(false) }

    val filteredPacks = remember(packs, modeFilter, targetFilter) {
        packs
            .filter { pack ->
                val matchesMode = modeFilter == null || pack.mode == modeFilter
                val matchesTarget = when (targetFilter) {
                    null -> true
                    PackTargetGame.IMPOSTER -> pack.isForImposter()
                    PackTargetGame.JUST_ONE -> pack.isForJustOne()
                    PackTargetGame.ACT_YOUR_AGE -> pack.isForActYourAge()
                    PackTargetGame.HERD_MENTALITY -> pack.isForHerdMentality()
                    PackTargetGame.BLANK_SLATE -> pack.isForBlankSlate()
                    PackTargetGame.SHARED -> pack.targetGame == PackTargetGame.SHARED
                }
                matchesMode && matchesTarget
            }
            .sortedByDescending { it.isCustom }
    }

    if (showResetHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showResetHistoryDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Reset Played History?") },
            text = {
                Text("This marks all words and questions as fresh again so older prompts can appear in upcoming rounds.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPlayedHistory()
                        showResetHistoryDialog = false
                    }
                ) {
                    Text("Reset History")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (editorState.isOpen) {
        PackEditorDialog(
            state = editorState,
            onDismiss = onEditorClose,
            onTitleChange = onEditorTitleChange,
            onDescriptionChange = onEditorDescriptionChange,
            onModeChange = onEditorModeChange,
            onTargetGameChange = onEditorTargetGameChange,
            onCategoryChange = onEditorCategoryChange,
            onWordInputChange = onEditorWordInputChange,
            onAddWord = onEditorAddWord,
            onRemoveWord = onEditorRemoveWord,
            onMainQuestionChange = onEditorMainQuestionChange,
            onImposterQuestionChange = onEditorImposterQuestionChange,
            onAddQuestion = onEditorAddQuestion,
            onRemoveQuestion = onEditorRemoveQuestion,
            onSave = onEditorSave
        )
    }

    if (sourceDialogState.isOpen) {
        AlertDialog(
            onDismissRequest = onCloseSourceDialog,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("GitHub Catalog Source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your GitHub repository (owner/repo) or a full https:// URL to catalog.json.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = sourceDialogState.input,
                        onValueChange = onSourceInputChange,
                        label = { Text("Repository or URL") },
                        placeholder = { Text(DEFAULT_GITHUB_REPO) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_source_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    sourceDialogState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(
                        onClick = onResetSourceDefault,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Reset to $DEFAULT_GITHUB_REPO")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onSaveSourceAndSync,
                    modifier = Modifier.testTag("save_catalog_source_button")
                ) {
                    Text("Save & Sync")
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseSourceDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.packs_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Smart no-repeat deck · Weekly GitHub drops",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onCreateNewPack(
                                    modeFilter ?: GameMode.WORDS,
                                    targetFilter ?: PackTargetGame.SHARED
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("new_pack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.packs_new_custom))
                        }
                    }
                }

                // Shared GitHub Catalog Sync Banner
                item {
                    val isSyncing = catalogSyncStatus is CatalogSyncStatus.Syncing
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Shared Pack Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                PastelPill(
                                    text = "Fridays · Weekly Drops",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Fresh prompts download automatically in under a second on startup over Wi-Fi or cellular (~65 KB). Played history stays private on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            when (catalogSyncStatus) {
                                is CatalogSyncStatus.Synced -> {
                                    val syncBannerText = when {
                                        catalogSyncStatus.addedItems > 0 && catalogSyncStatus.purgedItems > 0 ->
                                            "Added ${catalogSyncStatus.addedItems} new prompts & cleaned up ${catalogSyncStatus.purgedItems} retired prompts!"
                                        catalogSyncStatus.addedItems > 0 ->
                                            "Added ${catalogSyncStatus.addedItems} new prompts across ${catalogSyncStatus.updatedPacks} packs!"
                                        else ->
                                            "Cleaned up ${catalogSyncStatus.purgedItems} retired ${if (catalogSyncStatus.purgedItems == 1) "prompt" else "prompts"}."
                                    }
                                    SyncStatusBanner(
                                        icon = Icons.Rounded.CheckCircle,
                                        text = syncBannerText,
                                        isError = false
                                    )
                                }
                                is CatalogSyncStatus.UpToDate -> {
                                    SyncStatusBanner(
                                        icon = Icons.Rounded.CheckCircle,
                                        text = "All packs are up to date.",
                                        isError = false
                                    )
                                }
                                is CatalogSyncStatus.Error -> {
                                    SyncStatusBanner(
                                        icon = Icons.Rounded.ErrorOutline,
                                        text = catalogSyncStatus.message,
                                        isError = true
                                    )
                                }
                                CatalogSyncStatus.Idle,
                                CatalogSyncStatus.Syncing -> Unit
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Auto-sync on startup",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val syncSubtitle = if (syncPreferences.lastAutoSyncAt > 0L) {
                                            val formatted = DateFormat.getDateInstance(DateFormat.MEDIUM)
                                                .format(Date(syncPreferences.lastAutoSyncAt))
                                            "Wi-Fi or cellular · Last checked: $formatted"
                                        } else {
                                            "Downloads new Friday drops automatically on Wi-Fi or cellular"
                                        }
                                        Text(
                                            text = syncSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = syncPreferences.autoTopUpEnabled,
                                        onCheckedChange = onSetAutoSync,
                                        modifier = Modifier.testTag("auto_sync_switch")
                                    )
                                }
                            }

                            Button(
                                onClick = onSyncCatalogNow,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sync_catalog_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Syncing Shared Catalog...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sync Fresh Packs Now")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenSourceDialog,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("edit_catalog_source_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Source: ${formatCatalogSourceDisplay(syncPreferences.catalogSource)}")
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = modeFilter == null && targetFilter == null,
                                onClick = {
                                    modeFilter = null
                                    targetFilter = null
                                },
                                label = { Text("All (${packs.size})") }
                            )
                            FilterChip(
                                selected = targetFilter == PackTargetGame.IMPOSTER,
                                onClick = {
                                    targetFilter = if (targetFilter == PackTargetGame.IMPOSTER) null else PackTargetGame.IMPOSTER
                                },
                                label = { Text("Imposter") }
                            )
                            FilterChip(
                                selected = targetFilter == PackTargetGame.JUST_ONE,
                                onClick = {
                                    targetFilter = if (targetFilter == PackTargetGame.JUST_ONE) null else PackTargetGame.JUST_ONE
                                },
                                label = { Text("Just One") }
                            )
                            FilterChip(
                                selected = targetFilter == PackTargetGame.ACT_YOUR_AGE,
                                onClick = {
                                    targetFilter = if (targetFilter == PackTargetGame.ACT_YOUR_AGE) null else PackTargetGame.ACT_YOUR_AGE
                                },
                                label = { Text("Act Your Age") }
                            )
                            FilterChip(
                                selected = targetFilter == PackTargetGame.HERD_MENTALITY,
                                onClick = {
                                    targetFilter = if (targetFilter == PackTargetGame.HERD_MENTALITY) null else PackTargetGame.HERD_MENTALITY
                                },
                                label = { Text("Herd Mentality") }
                            )
                            FilterChip(
                                selected = targetFilter == PackTargetGame.BLANK_SLATE,
                                onClick = {
                                    targetFilter = if (targetFilter == PackTargetGame.BLANK_SLATE) null else PackTargetGame.BLANK_SLATE
                                },
                                label = { Text("Blank Slate") }
                            )
                            FilterChip(
                                selected = modeFilter == GameMode.WORDS,
                                onClick = {
                                    modeFilter = if (modeFilter == GameMode.WORDS) null else GameMode.WORDS
                                },
                                label = { Text("Words") }
                            )
                            FilterChip(
                                selected = modeFilter == GameMode.QUESTIONS,
                                onClick = {
                                    modeFilter = if (modeFilter == GameMode.QUESTIONS) null else GameMode.QUESTIONS
                                },
                                label = { Text("Questions") }
                            )
                        }
                        if (hasPlayedHistory) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { showResetHistoryDialog = true },
                                    modifier = Modifier.testTag("reset_played_history_button")
                                ) {
                                    Text("Reset Played History")
                                }
                            }
                        }
                    }
                }

                items(filteredPacks, key = { it.id }) { pack ->
                    PackLibraryCard(
                        pack = pack,
                        onEdit = { onEditCustomPack(pack) },
                        onDelete = { onDeleteCustomPack(pack) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncStatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    isError: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}

@Composable
private fun PackLibraryCard(
    pack: ContentPack,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    PastelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PastelPill(
                            text = when (pack.targetGame) {
                                PackTargetGame.JUST_ONE -> "Just One"
                                PackTargetGame.IMPOSTER -> "Imposter"
                                PackTargetGame.ACT_YOUR_AGE -> "Act Your Age"
                                PackTargetGame.HERD_MENTALITY -> "Herd Mentality"
                                PackTargetGame.BLANK_SLATE -> "Blank Slate"
                                PackTargetGame.SHARED -> "Both Games"
                            },
                            containerColor = when (pack.targetGame) {
                                PackTargetGame.JUST_ONE -> MaterialTheme.colorScheme.secondaryContainer
                                PackTargetGame.IMPOSTER -> MaterialTheme.colorScheme.primaryContainer
                                PackTargetGame.ACT_YOUR_AGE -> MaterialTheme.colorScheme.tertiaryContainer
                                PackTargetGame.HERD_MENTALITY -> MaterialTheme.colorScheme.tertiaryContainer
                                PackTargetGame.BLANK_SLATE -> MaterialTheme.colorScheme.secondaryContainer
                                PackTargetGame.SHARED -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = when (pack.targetGame) {
                                PackTargetGame.JUST_ONE -> MaterialTheme.colorScheme.onSecondaryContainer
                                PackTargetGame.IMPOSTER -> MaterialTheme.colorScheme.onPrimaryContainer
                                PackTargetGame.ACT_YOUR_AGE -> MaterialTheme.colorScheme.onTertiaryContainer
                                PackTargetGame.HERD_MENTALITY -> MaterialTheme.colorScheme.onTertiaryContainer
                                PackTargetGame.BLANK_SLATE -> MaterialTheme.colorScheme.onSecondaryContainer
                                PackTargetGame.SHARED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        PastelPill(
                            text = when (pack.mode) {
                                GameMode.WORDS -> "Words"
                                GameMode.QUESTIONS -> "Questions"
                                GameMode.AGE_QUESTIONS -> "Age Deck"
                                GameMode.HERD_QUESTIONS -> "Herd Prompts"
                                GameMode.BLANK_SLATE_CUES -> "Word Cues"
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (pack.isCustom) {
                            PastelPill(
                                text = "Custom",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        val lowMark = when (pack.targetGame) {
                            PackTargetGame.JUST_ONE -> 12
                            PackTargetGame.ACT_YOUR_AGE -> 30
                            PackTargetGame.HERD_MENTALITY -> 20
                            PackTargetGame.BLANK_SLATE -> 20
                            else -> 8
                        }
                        val countLabel = if (pack.mode == GameMode.AGE_QUESTIONS) {
                            "${pack.itemCount} cards"
                        } else {
                            "${pack.unplayedCount}/${pack.itemCount} fresh"
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pack.unplayedCount < lowMark) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pack.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pack.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pack.isCustom) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${pack.title}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${pack.title}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Hide preview" else "Preview pack",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Preview",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pack.mode == GameMode.WORDS) {
                    pack.wordItems.take(6).forEach { item ->
                        Text(
                            text = "• ${item.word} (${item.category})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (pack.wordItems.size > 6) {
                        Text(
                            text = "+ ${pack.wordItems.size - 6} more words",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (pack.mode == GameMode.AGE_QUESTIONS || pack.mode == GameMode.HERD_QUESTIONS || pack.mode == GameMode.BLANK_SLATE_CUES) {
                    pack.wordItems.take(5).forEach { item ->
                        Text(
                            text = "• ${item.word}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (pack.wordItems.size > 5) {
                        val noun = when (pack.mode) {
                            GameMode.HERD_QUESTIONS -> "herd prompts"
                            GameMode.BLANK_SLATE_CUES -> "word cues"
                            else -> "age questions"
                        }
                        Text(
                            text = "+ ${pack.wordItems.size - 5} more $noun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    pack.questionItems.take(3).forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Group: ${item.mainQuestion}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Imposter: ${item.imposterQuestion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    if (pack.questionItems.size > 3) {
                        Text(
                            text = "+ ${pack.questionItems.size - 3} more question pairs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackEditorDialog(
    state: PackEditorState,
    onDismiss: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onModeChange: (GameMode) -> Unit,
    onTargetGameChange: (PackTargetGame) -> Unit,
    onCategoryChange: (String) -> Unit,
    onWordInputChange: (String) -> Unit,
    onAddWord: () -> Unit,
    onRemoveWord: (Int) -> Unit,
    onMainQuestionChange: (String) -> Unit,
    onImposterQuestionChange: (String) -> Unit,
    onAddQuestion: () -> Unit,
    onRemoveQuestion: (Int) -> Unit,
    onSave: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close editor"
                            )
                        }
                        Text(
                            text = if (state.editingPackDbId == null) "Create Custom Pack" else "Edit Custom Pack",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(
                            onClick = onSave,
                            modifier = Modifier.testTag("save_pack_button")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.editingPackDbId == null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = state.mode == GameMode.WORDS,
                            onClick = { onModeChange(GameMode.WORDS) },
                            label = { Text("Words Pack") }
                        )
                        FilterChip(
                            selected = state.mode == GameMode.QUESTIONS,
                            onClick = { onModeChange(GameMode.QUESTIONS) },
                            label = { Text("Imposter Q&A") }
                        )
                        FilterChip(
                            selected = state.mode == GameMode.AGE_QUESTIONS,
                            onClick = { onModeChange(GameMode.AGE_QUESTIONS) },
                            label = { Text("Act Your Age") }
                        )
                        FilterChip(
                            selected = state.mode == GameMode.HERD_QUESTIONS,
                            onClick = { onModeChange(GameMode.HERD_QUESTIONS) },
                            label = { Text("Herd Mentality") }
                        )
                        FilterChip(
                            selected = state.mode == GameMode.BLANK_SLATE_CUES,
                            onClick = { onModeChange(GameMode.BLANK_SLATE_CUES) },
                            label = { Text("Blank Slate") }
                        )
                    }
                }
                if (state.mode == GameMode.WORDS) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Use Pack In",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.targetGame == PackTargetGame.IMPOSTER,
                                onClick = { onTargetGameChange(PackTargetGame.IMPOSTER) },
                                label = { Text("Imposter") }
                            )
                            FilterChip(
                                selected = state.targetGame == PackTargetGame.JUST_ONE,
                                onClick = { onTargetGameChange(PackTargetGame.JUST_ONE) },
                                label = { Text("Just One") }
                            )
                            FilterChip(
                                selected = state.targetGame == PackTargetGame.SHARED,
                                onClick = { onTargetGameChange(PackTargetGame.SHARED) },
                                label = { Text("Both") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = { Text("Pack Name") },
                    placeholder = { Text("e.g. Summer Camp Favorites") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pack_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = state.defaultCategory,
                    onValueChange = onCategoryChange,
                    label = { Text("Category Label") },
                    placeholder = { Text("Shown as the category hint") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pack_category_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Short Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                state.errorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.mode == GameMode.WORDS || state.mode == GameMode.AGE_QUESTIONS || state.mode == GameMode.HERD_QUESTIONS || state.mode == GameMode.BLANK_SLATE_CUES) {
                            Text(
                                text = when (state.mode) {
                                    GameMode.AGE_QUESTIONS -> "Add Age Questions"
                                    GameMode.HERD_QUESTIONS -> "Add Herd Prompts"
                                    GameMode.BLANK_SLATE_CUES -> "Add Word Cues"
                                    else -> "Add Secret Words"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = state.newWordInput,
                                    onValueChange = onWordInputChange,
                                    placeholder = {
                                        Text(
                                            when (state.mode) {
                                                GameMode.AGE_QUESTIONS -> "e.g. What time do you usually eat dinner?"
                                                GameMode.HERD_QUESTIONS -> "e.g. Name a classic pizza topping everyone loves."
                                                GameMode.BLANK_SLATE_CUES -> "e.g. Cream ______ or ______ Party"
                                                else -> "e.g. Marshmallow"
                                            }
                                        )
                                    },
                                    singleLine = state.mode == GameMode.WORDS || state.mode == GameMode.BLANK_SLATE_CUES,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pack_word_input"),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Button(
                                    onClick = onAddWord,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("pack_add_word_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add item")
                                }
                            }
                        } else {
                            Text(
                                text = "Add Question Pair",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = state.newMainQuestionInput,
                                onValueChange = onMainQuestionChange,
                                label = { Text("Group Question") },
                                placeholder = { Text("What everyone else sees") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pack_main_question_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.newImposterQuestionInput,
                                onValueChange = onImposterQuestionChange,
                                label = { Text("Imposter's Silly Question") },
                                placeholder = { Text("Similar topic, funnier answer") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pack_imposter_question_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = onAddQuestion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pack_add_question_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Question Pair")
                            }
                        }
                    }
                }

                if (state.mode == GameMode.WORDS || state.mode == GameMode.AGE_QUESTIONS || state.mode == GameMode.HERD_QUESTIONS || state.mode == GameMode.BLANK_SLATE_CUES) {
                    Text(
                        text = when (state.mode) {
                            GameMode.AGE_QUESTIONS -> "Questions in Deck (${state.wordDrafts.size})"
                            GameMode.HERD_QUESTIONS -> "Prompts in Deck (${state.wordDrafts.size})"
                            GameMode.BLANK_SLATE_CUES -> "Word Cues in Deck (${state.wordDrafts.size})"
                            else -> "Words in Pack (${state.wordDrafts.size})"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    state.wordDrafts.forEach { draft ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(draft.word, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        draft.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveWord(draft.localId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove item")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Question Pairs in Pack (${state.questionDrafts.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    state.questionDrafts.forEach { draft ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(draft.mainQuestion, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Imposter: ${draft.imposterQuestion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveQuestion(draft.localId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove question")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
