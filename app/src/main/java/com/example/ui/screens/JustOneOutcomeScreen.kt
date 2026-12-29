package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.JustOneInputMode
import com.example.data.model.JustOneOutcome
import com.example.data.model.JustOnePhase
import com.example.data.model.JustOneRoundRecord
import com.example.data.model.getJustOneClueValidationError
import com.example.data.model.isHyphenatedJustOneClue
import com.example.ui.components.CanceledRubberStamp
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.JustOneActiveState

@Composable
fun JustOneOutcomeScreen(
    activeState: JustOneActiveState,
    onRequestExit: () -> Unit,
    onRecordOutcome: (JustOneOutcome) -> Unit,
    onAdvanceAfterOutcome: () -> Unit,
    onPlayAgainSameCircle: () -> Unit,
    onBackToSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            if (activeState.phase != JustOnePhase.GAME_OVER) {
                JustOneTopHud(
                    cardNumber = activeState.cardNumberInGame,
                    deckRemaining = activeState.deckRemaining,
                    wonCount = activeState.wonCount,
                    onCloseClick = onRequestExit
                )
            }

            when (activeState.phase) {
                JustOnePhase.GUESS_WORD -> GuessWordContent(
                    activeState = activeState,
                    onRecordOutcome = onRecordOutcome,
                    modifier = Modifier.weight(1f)
                )
                JustOnePhase.ROUND_OUTCOME -> RoundOutcomeContent(
                    activeState = activeState,
                    onAdvanceAfterOutcome = onAdvanceAfterOutcome,
                    modifier = Modifier.weight(1f)
                )
                JustOnePhase.GAME_OVER -> GameOverContent(
                    activeState = activeState,
                    onPlayAgainSameCircle = onPlayAgainSameCircle,
                    onBackToSetup = onBackToSetup,
                    onBackToHub = onBackToHub,
                    modifier = Modifier.weight(1f)
                )
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessWordContent(
    activeState: JustOneActiveState,
    onRecordOutcome: (JustOneOutcome) -> Unit,
    modifier: Modifier = Modifier
) {
    val chosenSlot = (activeState.currentCard?.chosenIndex ?: 0) + 1
    val surviving = activeState.survivingClues

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PastelPill(
                        text = stringResource(R.string.just_one_guesser_view_title),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "${activeState.activeGuesserName}'s Guess",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Card #${activeState.cardNumberInGame} · Say your one guess aloud!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                if (activeState.inputMode == JustOneInputMode.PAPER) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Check Your Tabletop Clues",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Read the unique clues on paper, give one guess aloud, then record the outcome below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (surviving.isEmpty()) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "All Clues Were Canceled!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Every clue matched another or matched the mystery word. You can take a blind guess or Skip with no extra penalty!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Surviving Clues (${surviving.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            surviving.forEach { clue ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = clue.rawText,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = clue.writerName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Outcome Action Buttons
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onRecordOutcome(JustOneOutcome.CORRECT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("just_one_outcome_correct"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Correct (+1 Point)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onRecordOutcome(JustOneOutcome.SKIPPED) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("just_one_outcome_skip"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip (0)")
                    }

                    Button(
                        onClick = { onRecordOutcome(JustOneOutcome.WRONG) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("just_one_outcome_wrong"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Wrong (0)")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundOutcomeContent(
    activeState: JustOneActiveState,
    onAdvanceAfterOutcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }
    val outcome = activeState.lastOutcome ?: JustOneOutcome.SKIPPED
    val chosenWord = activeState.currentCard?.chosenWord

    LaunchedEffect(activeState.cardNumberInGame, outcome) {
        if (RoomChimePreferences.isEnabled(context)) {
            val sting = when (outcome) {
                JustOneOutcome.CORRECT -> GameStingKind.JUST_ONE_SPARKLE
                JustOneOutcome.SKIPPED -> GameStingKind.JUST_ONE_SKIP
                JustOneOutcome.WRONG -> GameStingKind.JUST_ONE_WRONG
            }
            stingPlayer.playGameSting(sting)
        }
    }

    val (containerColor, contentColor, headingText, explanation) = when (outcome) {
        JustOneOutcome.CORRECT -> OutcomeVisuals(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Correct! +1 Card Won",
            "Great clue teamwork! 1 card scored into your won pile."
        )
        JustOneOutcome.SKIPPED -> OutcomeVisuals(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Skipped",
            "No points scored. Moving on to the next card."
        )
        JustOneOutcome.WRONG -> OutcomeVisuals(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Missed Guess!",
            "Counted as wrong — no extra cards lost. Moving on to the next card."
        )
    }

    val nextGuesserName = if (activeState.players.isEmpty()) {
        ""
    } else {
        activeState.players[(activeState.guesserIndex + 1) % activeState.players.size]
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PastelCard(
                    containerColor = containerColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        PastelPill(
                            text = chosenWord?.category.orEmpty(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mystery Word",
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor.copy(alpha = 0.8f)
                        )
                        Text(
                            text = chosenWord?.word.orEmpty(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        label = "Cards Won",
                        value = "${activeState.wonCount}",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Deck Remaining",
                        value = "${activeState.deckRemaining}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeState.inputMode != JustOneInputMode.PAPER && activeState.submittedClues.isNotEmpty()) {
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Full Clue List (${activeState.submittedClues.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            activeState.submittedClues.forEach { clue ->
                                val isCanceled = clue.isCanceled
                                val badgeText = when {
                                    isCanceled && isHyphenatedJustOneClue(clue.rawText) -> "Hyphenated"
                                    isCanceled && getJustOneClueValidationError(clue.rawText) != null -> "Invalid/Acronym"
                                    isCanceled -> "Canceled"
                                    else -> "Valid"
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCanceled) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCanceled) {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = clue.rawText,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = if (isCanceled) TextDecoration.LineThrough else null
                                            )
                                            Text(
                                                text = clue.writerName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isCanceled) {
                                            CanceledRubberStamp(text = badgeText.uppercase())
                                        } else {
                                            PastelPill(
                                                text = badgeText,
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onAdvanceAfterOutcome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("just_one_next_card_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(
                        text = if (activeState.deckRemaining > 0) {
                            "Next Card ($nextGuesserName)"
                        } else {
                            "See Final Score"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun GameOverContent(
    activeState: JustOneActiveState,
    onPlayAgainSameCircle: () -> Unit,
    onBackToSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tierTitle = computeJustOneTierTitle(
        wonCount = activeState.wonCount,
        deckTotalCards = activeState.deckTotalCards
    )
    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }
    LaunchedEffect(Unit) {
        if (RoomChimePreferences.isEnabled(context)) {
            stingPlayer.playGameSting(GameStingKind.GAME_OVER_FANFARE)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PastelCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    borderColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Deck Complete!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${activeState.wonCount} / ${activeState.deckTotalCards}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        PastelPill(
                            text = tierTitle,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }

            item {
                val rightCount = activeState.history.count { it.outcome == JustOneOutcome.CORRECT }
                val wrongCount = activeState.history.count { it.outcome == JustOneOutcome.WRONG }
                val skippedCount = activeState.history.count { it.outcome == JustOneOutcome.SKIPPED }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Right",
                        value = "$rightCount",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Wrong",
                        value = "$wrongCount",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Skipped",
                        value = "$skippedCount",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "Card Recap (${activeState.history.size} played)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(activeState.history, key = { it.cardNumber }) { record ->
                HistoryRecordRow(record = record)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlayAgainSameCircle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("just_one_play_again_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Again (Same Circle)", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackToSetup,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Edit Setup")
                    }
                    TextButton(
                        onClick = onBackToHub,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Games Hub")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordRow(record: JustOneRoundRecord) {
    val (badgeLabel, badgeContainer, badgeContent) = when (record.outcome) {
        JustOneOutcome.CORRECT -> Triple(
            "Won",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        JustOneOutcome.SKIPPED -> Triple(
            "Skipped",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        JustOneOutcome.WRONG -> Triple(
            "Wrong",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "#${record.cardNumber} · ${record.mysteryWord}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append("Guesser: ${record.guesserName}")
                        if (record.survivingClues.isNotEmpty()) {
                            append(" · Clues: ${record.survivingClues.joinToString(", ")}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            PastelPill(
                text = badgeLabel,
                containerColor = badgeContainer,
                contentColor = badgeContent
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    PastelCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class OutcomeVisuals(
    val containerColor: androidx.compose.ui.graphics.Color,
    val contentColor: androidx.compose.ui.graphics.Color,
    val headingText: String,
    val explanation: String
)

internal fun computeJustOneTierTitle(wonCount: Int, deckTotalCards: Int): String {
    val safeTotal = deckTotalCards.coerceAtLeast(1)
    val clampedWon = wonCount.coerceIn(0, safeTotal)
    val normalizedScore = when {
        safeTotal == 13 -> clampedWon
        clampedWon >= safeTotal -> 13
        else -> ((clampedWon * 13 + safeTotal / 2) / safeTotal).coerceIn(0, 12)
    }
    return when {
        normalizedScore >= 13 -> "Perfect score! Can you do it again?"
        normalizedScore == 12 -> "Incredible! Your friends must be impressed?"
        normalizedScore == 11 -> "Awesome! That's a score worth celebrating!"
        normalizedScore in 9..10 -> "Wow, not bad at all!"
        normalizedScore in 7..8 -> "You're in the average. Can you do better?"
        normalizedScore in 4..6 -> "That's a good start. Try again!"
        else -> "Try again, and again, and again."
    }
}
