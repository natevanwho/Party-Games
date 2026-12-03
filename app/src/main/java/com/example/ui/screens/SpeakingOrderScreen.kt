package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SelectedPrompt
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.HowToPlaySheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.theme.ButtercreamContainer
import com.example.ui.theme.DarkButtercreamContainer
import com.example.ui.theme.DarkInkText
import com.example.ui.theme.OnButtercreamContainer
import com.example.ui.viewmodel.ActiveRoundState
import java.util.Locale

@Composable
fun SpeakingOrderScreen(
    roundState: ActiveRoundState,
    onRerollStarter: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleRevealQuestion: () -> Unit,
    onStartVote: () -> Unit,
    onConfirmExitRound: () -> Unit,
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

    // Keep the list in the exact entered circle order; highlight the randomly picked starter in place.
    val circlePlayers = roundState.players
    val starter = circlePlayers.getOrNull(roundState.starterIndex.coerceIn(0, (circlePlayers.size - 1).coerceAtLeast(0)))
    val isQuestionMode = roundState.selectedPrompt is SelectedPrompt.Question
    val isDark = isSystemInDarkTheme()
    val starterBg = if (isDark) DarkButtercreamContainer else ButtercreamContainer
    val starterFg = if (isDark) DarkInkText else OnButtercreamContainer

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.order_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isQuestionMode) {
                            "Read everyone's saved answers aloud in circle order"
                        } else {
                            "Circle order preserved · random starter highlighted"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("imposter_order_help_button")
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

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Random Starter Spotlight Card
                if (starter != null) {
                    item {
                        PastelCard(
                            containerColor = starterBg,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PastelPill(
                                        text = "${stringResource(R.string.order_starter_badge)} · Seat #${starter.circleIndex + 1}",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                    TextButton(
                                        onClick = onRerollStarter,
                                        modifier = Modifier.testTag("reroll_starter_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Casino,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Re-roll")
                                    }
                                }
                                Text(
                                    text = starter.name,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = starterFg
                                )
                                val modeHint = if (roundState.selectedPrompt is SelectedPrompt.Word) {
                                    "Gives the first clue about \"${roundState.selectedPrompt.category}\", then continue around the circle."
                                } else {
                                    "Start reading answers aloud with ${starter.name}, then go around the circle!"
                                }
                                Text(
                                    text = modeHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = starterFg.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                // Optional Discussion Timer
                if (roundState.timerTotalSeconds > 0) {
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = formatSeconds(roundState.timerRemainingSeconds),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (roundState.timerRemainingSeconds == 0) {
                                                "Time's up!"
                                            } else {
                                                "Discussion timer"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = onToggleTimer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("timer_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (roundState.isTimerRunning) {
                                                Icons.Rounded.Pause
                                            } else {
                                                Icons.Rounded.PlayArrow
                                            },
                                            contentDescription = if (roundState.isTimerRunning) "Pause" else "Start"
                                        )
                                    }
                                    IconButton(
                                        onClick = onResetTimer,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Reset timer"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Questions Mode: Group Question Card to Read Aloud
                val prompt = roundState.selectedPrompt
                if (prompt is SelectedPrompt.Question) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onToggleRevealQuestion)
                                .testTag("toggle_main_question_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (roundState.isMainQuestionRevealedInDiscussion) {
                                            "Group Question (Read Aloud)"
                                        } else {
                                            "Tap to reveal Group Question to read aloud"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = if (roundState.isMainQuestionRevealedInDiscussion) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = "Toggle main question",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (roundState.isMainQuestionRevealedInDiscussion) {
                                    Text(
                                        text = prompt.mainQuestion,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Circle Order List (stays in exact entered order, starting player highlighted!)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isQuestionMode) {
                                "Circle Order & Saved Answers"
                            } else {
                                "Circle Order"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${circlePlayers.size} players",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(circlePlayers, key = { it.id }) { player ->
                    val isStarter = player.circleIndex == roundState.starterIndex
                    val turnNumber = roundState.turnPositionFor(player)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isStarter) starterBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isStarter) 2.dp else 1.dp,
                            color = if (isStarter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("circle_player_${player.circleIndex}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircleOrderBadge(
                                    number = player.circleIndex + 1,
                                    containerColor = if (isStarter) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (isStarter) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isStarter) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isStarter) starterFg else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isStarter) "Turn 1 · Starts circle" else "Turn $turnNumber",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isStarter) {
                                            starterFg.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (isStarter) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.order_starter_badge),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            if (isQuestionMode) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isStarter) {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FormatQuote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = player.submittedAnswer.ifBlank { "No answer saved" },
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Vote CTA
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
                        onClick = onStartVote,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_vote_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HowToVote,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.order_start_vote),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
