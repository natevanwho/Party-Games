package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EmpireBoardFilter
import com.example.data.model.EmpireEntry
import com.example.data.model.orderEmpireEntriesForBoard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.EmpireUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmpirePlayBoard(
    uiState: EmpireUiState,
    onToggleEntryMarkedOff: (String) -> Unit,
    onSkipCurrentEntry: () -> Unit,
    onSetBoardFilter: (EmpireBoardFilter) -> Unit,
    onToggleFakeHighlight: () -> Unit,
    onRequestNewGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedEntries = remember(uiState.shuffledEntries, uiState.boardFilter) {
        orderEmpireEntriesForBoard(uiState.shuffledEntries, uiState.boardFilter)
    }
    val remainingEntries = remember(displayedEntries) {
        displayedEntries.filter { !it.entry.isMarkedOff }
    }
    val markedOffEntries = remember(displayedEntries) {
        displayedEntries.filter { it.entry.isMarkedOff }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PastelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.empire_board_tip),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmpireStatBox(
                                label = "Remaining",
                                value = uiState.remainingCount.toString(),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            EmpireStatBox(
                                label = "Marked Off",
                                value = uiState.markedOffCount.toString(),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            EmpireStatBox(
                                label = "Fake Left",
                                value = uiState.remainingFakeCount.toString(),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = uiState.boardFilter == EmpireBoardFilter.ALL,
                                onClick = { onSetBoardFilter(EmpireBoardFilter.ALL) },
                                label = { Text("All (${uiState.totalCount})") },
                                modifier = Modifier.testTag("empire_filter_all")
                            )
                            FilterChip(
                                selected = uiState.boardFilter == EmpireBoardFilter.REMAINING,
                                onClick = { onSetBoardFilter(EmpireBoardFilter.REMAINING) },
                                label = { Text("Remaining (${uiState.remainingCount})") },
                                modifier = Modifier.testTag("empire_filter_remaining")
                            )
                            FilterChip(
                                selected = uiState.showFakeHighlight,
                                onClick = onToggleFakeHighlight,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (uiState.showFakeHighlight) {
                                            Icons.Rounded.Visibility
                                        } else {
                                            Icons.Rounded.VisibilityOff
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(if (uiState.showFakeHighlight) "Fake Color On" else "Fake Color Hidden")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier.testTag("empire_toggle_fake_highlight")
                            )
                            if (uiState.remainingCount >= 2) {
                                OutlinedButton(
                                    onClick = onSkipCurrentEntry,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("empire_skip_current_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skip Current")
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.remainingCount == 0 && uiState.shuffledEntries.isNotEmpty()) {
                item {
                    PastelCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "All Names Marked Off!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Tap any name below to unmark it or start a brand-new Empire game.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (displayedEntries.isEmpty()) {
                item {
                    PastelCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No remaining names",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Switch to \"All\" to review marked-off names or unmark one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = remainingEntries,
                    key = { it.entry.id }
                ) { item ->
                    EmpireBoardEntryCard(
                        orderNumber = item.readOrder,
                        entry = item.entry,
                        showFakeHighlight = uiState.showFakeHighlight,
                        isSkipped = item.entry.id in uiState.skippedEntryIds && !item.entry.isMarkedOff,
                        onClick = { onToggleEntryMarkedOff(item.entry.id) }
                    )
                }

                if (markedOffEntries.isNotEmpty()) {
                    item(key = "empire_checked_off_header") {
                        Text(
                            text = "Checked Off (${markedOffEntries.size}) · Original Order",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(
                        items = markedOffEntries,
                        key = { it.entry.id }
                    ) { item ->
                        EmpireBoardEntryCard(
                            orderNumber = item.readOrder,
                            entry = item.entry,
                            showFakeHighlight = uiState.showFakeHighlight,
                            isSkipped = false,
                            onClick = { onToggleEntryMarkedOff(item.entry.id) }
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onRequestNewGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("empire_new_game_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text(
                        text = "New Game",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun EmpireStatBox(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun EmpireBoardEntryCard(
    orderNumber: Int,
    entry: EmpireEntry,
    showFakeHighlight: Boolean,
    isSkipped: Boolean,
    onClick: () -> Unit
) {
    val highlightAsFake = entry.isFake && showFakeHighlight
    val containerColor = when {
        highlightAsFake && !entry.isMarkedOff -> MaterialTheme.colorScheme.tertiaryContainer
        highlightAsFake && entry.isMarkedOff -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        !entry.isMarkedOff -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = when {
        highlightAsFake && !entry.isMarkedOff -> MaterialTheme.colorScheme.tertiary
        highlightAsFake && entry.isMarkedOff -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
        !entry.isMarkedOff -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    val borderWidth = if (highlightAsFake && !entry.isMarkedOff) 1.5.dp else 1.dp
    val textColor = when {
        highlightAsFake && !entry.isMarkedOff -> MaterialTheme.colorScheme.onTertiaryContainer
        highlightAsFake && entry.isMarkedOff -> MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.55f)
        !entry.isMarkedOff -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("empire_entry_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (entry.isMarkedOff) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = if (entry.isMarkedOff) "Marked off" else "Tap to mark off",
                tint = when {
                    entry.isMarkedOff && highlightAsFake -> MaterialTheme.colorScheme.tertiary
                    entry.isMarkedOff -> MaterialTheme.colorScheme.secondary
                    highlightAsFake -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "$orderNumber.",
                style = MaterialTheme.typography.labelLarge,
                color = textColor.copy(alpha = 0.72f),
                modifier = Modifier.width(28.dp)
            )

            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (entry.isMarkedOff) FontWeight.Normal else FontWeight.SemiBold,
                textDecoration = if (entry.isMarkedOff) TextDecoration.LineThrough else TextDecoration.None,
                color = textColor,
                modifier = Modifier.weight(1f)
            )

            if (isSkipped) {
                Spacer(modifier = Modifier.width(8.dp))
                PastelPill(
                    text = "Skipped",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            if (highlightAsFake) {
                Spacer(modifier = Modifier.width(8.dp))
                PastelPill(
                    text = "FAKE",
                    containerColor = if (entry.isMarkedOff) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            } else if (entry.isMarkedOff) {
                Spacer(modifier = Modifier.width(8.dp))
                PastelPill(
                    text = "Out",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
