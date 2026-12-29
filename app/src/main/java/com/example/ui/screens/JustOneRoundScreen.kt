package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.GameStingKind
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.data.model.JustOneClue
import com.example.data.model.JustOneOutcome
import com.example.data.model.JustOnePhase
import com.example.data.model.getJustOneClueValidationError
import com.example.data.model.isHyphenatedJustOneClue
import com.example.ui.components.CanceledRubberStamp
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.JustOneHowToPlaySheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.JustOneActiveState
import kotlinx.coroutines.delay

private const val PAPER_HOLD_MS = 260

@Composable
fun JustOnePlayScreen(
    activeState: JustOneActiveState,
    onSelectCardSlot: (Int) -> Unit,
    onOpenWriterClueEntry: (Int) -> Unit,
    onSkipWriter: (Int) -> Unit,
    onSkipGuesser: () -> Unit,
    onSkipCard: () -> Unit = {},
    onProceedToReview: () -> Unit,
    onToggleClueCanceled: (String) -> Unit,
    onConfirmCluesForGuesser: () -> Unit,
    onProceedFromPaperToGuess: () -> Unit,
    onRecordOutcome: (JustOneOutcome) -> Unit,
    onAdvanceAfterOutcome: () -> Unit,
    onPlayAgainSameCircle: () -> Unit,
    onBackToSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }

    val allowInstantExit = activeState.phase == JustOnePhase.GAME_OVER
    BackHandler(enabled = !allowInstantExit) {
        showExitDialog = true
    }

    if (showExitDialog) {
        EndRoundConfirmDialog(
            onConfirmLeave = {
                showExitDialog = false
                onBackToSetup()
            },
            onDismiss = { showExitDialog = false },
            title = "End Just One Game?",
            body = "Returning to Setup will end this ${activeState.deckTotalCards}-card game and clear the current score."
        )
    }

    when (activeState.phase) {
        JustOnePhase.GUESS_WORD,
        JustOnePhase.ROUND_OUTCOME,
        JustOnePhase.GAME_OVER -> {
            JustOneOutcomeScreen(
                activeState = activeState,
                onRequestExit = { showExitDialog = true },
                onRecordOutcome = onRecordOutcome,
                onAdvanceAfterOutcome = onAdvanceAfterOutcome,
                onPlayAgainSameCircle = onPlayAgainSameCircle,
                onBackToSetup = onBackToSetup,
                onBackToHub = onBackToHub,
                modifier = modifier
            )
        }
        else -> {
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
                    JustOneTopHud(
                        cardNumber = activeState.cardNumberInGame,
                        deckRemaining = activeState.deckRemaining,
                        wonCount = activeState.wonCount,
                        onCloseClick = { showExitDialog = true }
                    )

                    when (activeState.phase) {
                        JustOnePhase.PICK_NUMBER -> PickNumberContent(
                            activeState = activeState,
                            onSelectCardSlot = onSelectCardSlot,
                            onSkipGuesser = onSkipGuesser,
                            onSkipCard = onSkipCard,
                            modifier = Modifier.weight(1f)
                        )
                        JustOnePhase.WRITE_CLUES -> WriteCluesContent(
                            activeState = activeState,
                            onOpenWriterClueEntry = onOpenWriterClueEntry,
                            onSkipWriter = onSkipWriter,
                            onSkipGuesser = onSkipGuesser,
                            onSkipCard = onSkipCard,
                            onProceedToReview = onProceedToReview,
                            modifier = Modifier.weight(1f)
                        )
                        JustOnePhase.PAPER_REVEAL -> PaperRevealContent(
                            activeState = activeState,
                            onProceedFromPaperToGuess = onProceedFromPaperToGuess,
                            onSkipGuesser = onSkipGuesser,
                            onSkipCard = onSkipCard,
                            modifier = Modifier.weight(1f)
                        )
                        JustOnePhase.REVIEW_CLUES -> ReviewCluesContent(
                            activeState = activeState,
                            onToggleClueCanceled = onToggleClueCanceled,
                            onConfirmCluesForGuesser = onConfirmCluesForGuesser,
                            onSkipCard = onSkipCard,
                            modifier = Modifier.weight(1f)
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun JustOneTopHud(
    cardNumber: Int,
    deckRemaining: Int,
    wonCount: Int,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showGuideSheet by remember { mutableStateOf(false) }

    if (showGuideSheet) {
        JustOneHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onCloseClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("just_one_exit_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "End Just One game"
            )
        }
        PastelPill(
            text = "Card $cardNumber · $deckRemaining left",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            PastelPill(
                text = "Score: $wonCount",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            IconButton(
                onClick = { showGuideSheet = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("just_one_play_help_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = "How to play Just One"
                )
            }
        }
    }
}

@Composable
private fun PickNumberContent(
    activeState: JustOneActiveState,
    onSelectCardSlot: (Int) -> Unit,
    onSkipGuesser: () -> Unit,
    onSkipCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PastelCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PastelPill(
                        text = "GUESSER THIS CARD",
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                    Text(
                        text = activeState.activeGuesserName,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.just_one_pick_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkipGuesser,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("just_one_skip_guesser_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Skip Guesser")
                        }
                        TextButton(
                            onClick = onSkipCard,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("just_one_skip_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Skip Word")
                        }
                    }
                }
            }
        }

        val wordCount = activeState.currentCard?.words?.size ?: 5
        items((0 until wordCount).toList()) { slotIndex ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectCardSlot(slotIndex) }
                    .testTag("just_one_slot_${slotIndex + 1}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleOrderBadge(
                        number = slotIndex + 1,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mystery Word #${slotIndex + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap to lock in & hand to clue writers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WriteCluesContent(
    activeState: JustOneActiveState,
    onOpenWriterClueEntry: (Int) -> Unit,
    onSkipWriter: (Int) -> Unit,
    onSkipGuesser: () -> Unit,
    onSkipCard: () -> Unit,
    onProceedToReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val submittedCount = activeState.writerStatuses.count { it.cluesSubmitted }
    val totalWriters = activeState.writerStatuses.size
    val chosenNum = (activeState.currentCard?.chosenIndex ?: 0) + 1

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PastelPill(
                                    text = "GUESSER THIS TURN",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                                if (activeState.cluesPerWriter >= 2) {
                                    PastelPill(
                                        text = "3-Player Rule: 2 clues each",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Text(
                                text = activeState.activeGuesserName,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Mystery word assigned automatically — keep the screen hidden from ${activeState.activeGuesserName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onSkipGuesser,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("just_one_skip_guesser_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skip Guesser")
                                }
                                TextButton(
                                    onClick = onSkipCard,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("just_one_skip_card_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skip Word")
                                }
                            }
                        }
                    }
                    Text(
                        text = "Pass Phone to Clue Writers",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Each writer taps their name, holds to see the mystery word, and enters ${if (activeState.cluesPerWriter >= 2) "2 legal 1-word clues" else "1 legal 1-word clue"} (no spaces, acronyms, or unnatural hyphenated words).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(activeState.writerStatuses, key = { it.seatIndex }) { writer ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        writer.skipped -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        writer.cluesSubmitted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (writer.cluesSubmitted && !writer.skipped) 1.5.dp else 1.dp,
                        color = when {
                            writer.skipped -> MaterialTheme.colorScheme.outlineVariant
                            writer.cluesSubmitted -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenWriterClueEntry(writer.seatIndex) }
                        .testTag("just_one_writer_${writer.seatIndex}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleOrderBadge(
                            number = writer.seatIndex + 1,
                            containerColor = when {
                                writer.skipped -> MaterialTheme.colorScheme.surfaceVariant
                                writer.cluesSubmitted -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = when {
                                writer.skipped -> MaterialTheme.colorScheme.onSurfaceVariant
                                writer.cluesSubmitted -> MaterialTheme.colorScheme.onSecondary
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = writer.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (writer.skipped) {
                                    PastelPill(
                                        text = "Skipped",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    writer.skipped -> "Skipped this card (tap to submit instead)"
                                    writer.cluesSubmitted -> "Submitted (tap to edit)"
                                    activeState.cluesPerWriter >= 2 -> "Tap to enter 2 one-word clues"
                                    else -> "Tap to enter 1 one-word clue"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!writer.cluesSubmitted && !writer.skipped) {
                            TextButton(
                                onClick = { onSkipWriter(writer.seatIndex) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("just_one_skip_writer_${writer.seatIndex}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Skip ${writer.name} this round",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Skip")
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (writer.skipped) "Skipped" else "Submitted",
                                tint = if (writer.skipped) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$submittedCount of $totalWriters clue writers ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onProceedToReview,
                    enabled = activeState.allWritersSubmitted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("just_one_review_clues_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(
                        text = "${activeState.activeGuesserName} Look Away — Review Clues",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun PaperRevealContent(
    activeState: JustOneActiveState,
    onProceedFromPaperToGuess: () -> Unit,
    onSkipGuesser: () -> Unit,
    onSkipCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chosenWord = activeState.currentCard?.chosenWord
    val chosenSlot = (activeState.currentCard?.chosenIndex ?: 0) + 1
    var isPressing by remember(activeState.cardNumberInGame, activeState.promptRevision) { mutableStateOf(false) }
    var isRevealed by remember(activeState.cardNumberInGame, activeState.promptRevision) { mutableStateOf(false) }
    var hasUnlockedOnce by remember(activeState.cardNumberInGame, activeState.promptRevision) { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    LaunchedEffect(isPressing, isRevealed) {
        if (isPressing && !isRevealed) {
            delay(PAPER_HOLD_MS.toLong())
            isRevealed = true
            hasUnlockedOnce = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !isRevealed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "paper_hold_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = when {
            isRevealed -> 1f
            isPressing -> 1f
            else -> 0f
        },
        animationSpec = tween(
            durationMillis = if (isPressing && !isRevealed) PAPER_HOLD_MS else 120,
            easing = LinearEasing
        ),
        label = "paper_hold_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Guesser: ${activeState.activeGuesserName}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Tabletop Mode: ${activeState.activeGuesserName} must look away while writers view the word!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    isPressing = false
                    onSkipGuesser()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("just_one_skip_guesser_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Skip Guesser")
            }
            TextButton(
                onClick = {
                    isPressing = false
                    onSkipCard()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("just_one_skip_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Skip Word")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 240.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(RoundedCornerShape(28.dp))
                .pointerInput(activeState.cardNumberInGame, activeState.promptRevision, isRevealed) {
                    if (!isRevealed) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isPressing = true
                            waitForUpOrCancellation()
                            isPressing = false
                        }
                    }
                }
                .testTag("just_one_paper_hold_card"),
            shape = RoundedCornerShape(28.dp),
            color = if (isRevealed) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = if (isRevealed || isPressing) 2.dp else 1.dp,
                color = if (isRevealed || isPressing) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            AnimatedContent(
                targetState = isRevealed,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "paper_reveal_content"
            ) { unlocked ->
                if (!unlocked) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Writers: Hold to Reveal Word",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Write your clues on paper, compare together, and hide matching clues before tapping Ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (isPressing || holdProgress > 0f) {
                            LinearProgressIndicator(
                                progress = { holdProgress },
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .width(160.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PastelPill(
                            text = chosenWord?.category.orEmpty(),
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "MYSTERY WORD",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = chosenWord?.word.orEmpty(),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        TextButton(onClick = { isRevealed = false }) {
                            Text("Re-cover Word")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                isRevealed = false
                onProceedFromPaperToGuess()
            },
            enabled = hasUnlockedOnce,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("just_one_paper_ready_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Clues Checked — Ready for ${activeState.activeGuesserName}",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun ReviewCluesContent(
    activeState: JustOneActiveState,
    onToggleClueCanceled: (String) -> Unit,
    onConfirmCluesForGuesser: () -> Unit,
    onSkipCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }

    val mysteryWord = activeState.currentCard?.chosenWord?.word.orEmpty()
    val keptCount = activeState.survivingClues.size
    val canceledCount = activeState.canceledClues.size

    LaunchedEffect(activeState.cardNumberInGame, activeState.promptRevision) {
        if (canceledCount > 0 && RoomChimePreferences.isEnabled(context)) {
            stingPlayer.playGameSting(GameStingKind.JUST_ONE_CANCEL)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PastelPill(
                                    text = "HOST ACTION REQUIRED",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                                TextButton(
                                    onClick = onSkipCard,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("just_one_skip_card_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Skip Word")
                                }
                            }
                            Text(
                                text = "${activeState.activeGuesserName} Look Away!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Mystery Word: \"$mysteryWord\"",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "1. Tap any matching or invalid clue below to cancel or restore it\n2. Double-check auto-canceled duplicates & spelling\n3. Tap \"Confirm & Submit Clues to ${activeState.activeGuesserName}\" below",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.just_one_review_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    PastelPill(
                        text = "$keptCount kept · $canceledCount out",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            items(activeState.submittedClues, key = { it.id }) { clue ->
                ReviewClueRow(
                    clue = clue,
                    onToggle = {
                        if (!clue.isCanceled && RoomChimePreferences.isEnabled(context)) {
                            stingPlayer.playGameSting(GameStingKind.JUST_ONE_CANCEL)
                        }
                        onToggleClueCanceled(clue.id)
                    }
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (keptCount == 0) {
                        "All clues are canceled — ${activeState.activeGuesserName} can guess blind or Skip."
                    } else {
                        "$keptCount clue(s) will be shown to ${activeState.activeGuesserName}."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onConfirmCluesForGuesser,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("just_one_hand_to_guesser_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(
                        text = "Confirm & Submit Clues to ${activeState.activeGuesserName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewClueRow(
    clue: JustOneClue,
    onToggle: () -> Unit
) {
    val isCanceled = clue.isCanceled
    val statusNote = when {
        isCanceled && clue.isAutoCanceled && isHyphenatedJustOneClue(clue.rawText) -> "Auto-canceled (hyphenated)"
        isCanceled && clue.isAutoCanceled && getJustOneClueValidationError(clue.rawText) != null -> "Auto-canceled (invalid/acronym)"
        isCanceled && clue.isAutoCanceled -> "Auto-canceled (match)"
        isCanceled && !clue.isAutoCanceled -> "Manually canceled"
        !isCanceled && clue.isAutoCanceled -> "Manually restored"
        else -> "Unique — kept"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCanceled) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCanceled) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("just_one_review_clue_${clue.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clue.rawText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        textDecoration = if (isCanceled) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isCanceled) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
                Text(
                    text = "${clue.writerName} · $statusNote",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCanceled) {
                        MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    }
                )
            }
            if (isCanceled) {
                CanceledRubberStamp()
                Spacer(modifier = Modifier.width(6.dp))
            }
            PastelPill(
                text = if (isCanceled) "Restore" else "Cancel",
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (isCanceled) Icons.Rounded.Undo else Icons.Rounded.Block,
                contentDescription = if (isCanceled) "Restore clue" else "Cancel clue",
                tint = if (isCanceled) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}
