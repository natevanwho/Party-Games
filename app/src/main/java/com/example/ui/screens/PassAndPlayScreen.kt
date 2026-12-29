package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.R
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.HowToPlaySheet
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.ActiveRoundState

@Composable
fun PassAndPlayScreen(
    roundState: ActiveRoundState,
    onSelectPlayer: (String) -> Unit,
    onSkipPlayer: (String) -> Unit,
    onProceedToOrder: () -> Unit,
    onConfirmExitRound: () -> Unit,
    onSkipPrompt: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    BackHandler {
        showExitDialog = true
    }

    if (showGuideSheet) {
        HowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    if (showExitDialog) {
        EndRoundConfirmDialog(
            onConfirmLeave = {
                showExitDialog = false
                onConfirmExitRound()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    val checkedCount = roundState.players.count { it.hasViewedRole || it.skippedThisRound }
    val totalCount = roundState.players.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pass_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.pass_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("imposter_pass_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "How to play Imposter"
                    )
                }
                IconButton(
                    onClick = { showExitDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Leave round"
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelPill(
                    text = "$checkedCount / $totalCount checked",
                    containerColor = if (roundState.allPlayersViewed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (roundState.allPlayersViewed) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                PastelPill(
                    text = if (roundState.mode.name == "WORDS") "Words Mode" else "Questions Mode",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onSkipPrompt != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onSkipPrompt,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pass_skip_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (roundState.mode.name == "WORDS") "Skip Word" else "Skip Question")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Player Cards in exact Circle Order
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(roundState.players, key = { it.id }) { player ->
                    val isChecked = player.hasViewedRole
                    val isSkipped = player.skippedThisRound && !isChecked
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isSkipped -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            isChecked -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isSkipped -> MaterialTheme.colorScheme.outlineVariant
                                isChecked -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectPlayer(player.id) }
                            .testTag("pass_player_${player.circleIndex}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleOrderBadge(
                                number = player.circleIndex + 1,
                                containerColor = when {
                                    isSkipped -> MaterialTheme.colorScheme.surfaceVariant
                                    isChecked -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when {
                                    isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isChecked -> MaterialTheme.colorScheme.onSecondary
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSkipped) {
                                        PastelPill(
                                            text = "Skipped",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                                val statusHint = when {
                                    isSkipped -> "Skipped this round · tap to reveal instead"
                                    roundState.mode.name == "QUESTIONS" && isChecked ->
                                        "Answer saved · tap to peek or edit"
                                    roundState.mode.name == "QUESTIONS" ->
                                        "Tap, hold to reveal & type answer"
                                    isChecked -> "Checked · tap to peek again"
                                    else -> "Tap, then press & hold to reveal"
                                }
                                Text(
                                    text = statusHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = stringResource(R.string.pass_checked),
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(26.dp)
                                )
                            } else if (isSkipped) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Skipped this round",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp)
                                )
                            } else {
                                TextButton(
                                    onClick = { onSkipPlayer(player.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pass_skip_player_${player.circleIndex}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Skip ${player.name} this round",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Skip")
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onProceedToOrder,
                        enabled = roundState.allPlayersViewed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("proceed_to_order_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = if (roundState.allPlayersViewed) {
                                stringResource(R.string.pass_begin_discussion)
                            } else {
                                "Waiting on ${totalCount - checkedCount} player(s)..."
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
