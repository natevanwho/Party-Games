package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MAX_ACT_YOUR_AGE
import com.example.data.model.MIN_ACT_YOUR_AGE
import com.example.audio.GameStingKind
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.data.model.ActYourAgeTurnResult
import com.example.data.model.ageBracketLabelAndTip
import com.example.ui.components.AgeBracketBadge
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.ActYourAgeRoundState

@Composable
fun ActYourAgeTurnResultsScreen(
    roundState: ActYourAgeRoundState,
    onAdvanceNextTurn: () -> Unit,
    onConfirmExitGame: () -> Unit,
    onOverrideTurnGuess: (String, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var overrideTarget by remember { mutableStateOf<Triple<String, String, Int?>?>(null) }
    var overrideDraft by remember { mutableStateOf("") }

    BackHandler { showExitDialog = true }

    overrideTarget?.let { (targetId, targetName, existingAge) ->
        val parsed = overrideDraft.toIntOrNull()?.takeIf { it in MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE }
        AlertDialog(
            onDismissRequest = { overrideTarget = null },
            title = { Text("Override $targetName's Guess") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter the corrected age guess ($MIN_ACT_YOUR_AGE–$MAX_ACT_YOUR_AGE). Results and points will recalculate immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = overrideDraft,
                        onValueChange = { raw -> overrideDraft = raw.filter { it.isDigit() }.take(3) },
                        label = { Text("Age guess ($MIN_ACT_YOUR_AGE–$MAX_ACT_YOUR_AGE)") },
                        placeholder = { Text(existingAge?.toString() ?: "e.g. 34") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aya_override_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        parsed?.let { age ->
                            onOverrideTurnGuess(targetId, age)
                            overrideTarget = null
                        }
                    },
                    enabled = parsed != null,
                    modifier = Modifier.testTag("aya_override_confirm")
                ) {
                    Text("Save & Recalculate")
                }
            },
            dismissButton = {
                TextButton(onClick = { overrideTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showExitDialog) {
        EndRoundConfirmDialog(
            title = "Leave Act Your Age?",
            body = "Returning to Setup will end the current game and clear everyone's scores and hands.",
            onConfirmLeave = {
                showExitDialog = false
                onConfirmExitGame()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    val result: ActYourAgeTurnResult = roundState.lastTurnResult ?: return
    val isTiedClosest = result.closestPlayerIds.size > 1
    val (bracketLabel, _) = remember(result.secretAge) {
        ageBracketLabelAndTip(result.secretAge)
    }
    val nextActorName = if (!roundState.isFinalTurn && roundState.players.isNotEmpty()) {
        roundState.players[(roundState.currentTurnIndex + 1) % roundState.players.size].name
    } else {
        ""
    }
    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }
    LaunchedEffect(result.turnNumber, result.secretAge) {
        if (RoomChimePreferences.isEnabled(context)) {
            val sting = when {
                result.secretAge <= 9 -> GameStingKind.AGE_CHILD
                result.secretAge <= 19 -> GameStingKind.AGE_TEEN
                result.secretAge <= 59 -> GameStingKind.AGE_ADULT
                else -> GameStingKind.AGE_SENIOR
            }
            stingPlayer.playGameSting(sting)
        }
    }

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
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PastelPill(
                            text = "Turn ${result.turnNumber} of ${roundState.totalTurns} · Rotation ${result.rotationNumber}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(
                            onClick = { showExitDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Leave game"
                            )
                        }
                    }
                }

                // Big Secret Age Reveal Card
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
                            PastelPill(
                                text = "${result.actorName}'s Secret Age",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                            Text(
                                text = result.secretAge.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 68.sp,
                                    lineHeight = 72.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("aya_revealed_age_text")
                            )
                            AgeBracketBadge(age = result.secretAge)
                            Text(
                                text = bracketLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Exact Match Bonus or >10 Miss Penalty Banner for Actor
                if (result.exactMatchCount > 0 || result.exactMatchAwardedToActor) {
                    val bonus = if (result.exactMatchCount > 0) result.exactMatchCount else 1
                    item {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            borderColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Spot-On Acting! Exact Match Bonus",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "$bonus player${if (bonus == 1) "" else "s"} guessed ${result.secretAge} exactly—${result.actorName} earns +$bonus point${if (bonus == 1) "" else "s"}!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                } else if (result.actorMissedPenalty) {
                    item {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            borderColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Nobody Within 10 Years",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Closest guess was ${result.minDistance} years off—${result.actorName} loses 1 point (−1 pt).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Guesses Breakdown Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Guesses & Distances",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isTiedClosest) {
                            PastelPill(
                                text = if (result.minDistance == 0) "Tie! Exact +2 pts" else "Tie! Both +1 pt",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                itemsIndexed(result.guessOutcomes, key = { _, o -> o.playerId }) { index, outcome ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (outcome.isClosestWinner || outcome.isExactHit) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (outcome.isClosestWinner || outcome.isExactHit) 1.5.dp else 1.dp,
                            color = if (outcome.isClosestWinner || outcome.isExactHit) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircleOrderBadge(
                                number = index + 1,
                                containerColor = if (outcome.isClosestWinner || outcome.isExactHit) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (outcome.isClosestWinner || outcome.isExactHit) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = outcome.playerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val diffLabel = when {
                                    outcome.isExactHit -> "Exact hit! (0 off)"
                                    outcome.distance == 1 -> "1 year off"
                                    else -> "${outcome.distance} years off"
                                }
                                Text(
                                    text = "Guessed ${outcome.guessedAge} · $diffLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (outcome.pointsAwarded > 0) {
                                PastelPill(
                                    text = when {
                                        outcome.isExactHit -> "Exact +2 pts"
                                        isTiedClosest -> "Tied +1 pt"
                                        else -> "Closest +1 pt"
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    overrideTarget = Triple(outcome.playerId, outcome.playerName, outcome.guessedAge)
                                    overrideDraft = outcome.guessedAge.toString()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("aya_edit_guess_${outcome.playerId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${outcome.playerName}'s guess",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Allow entering a skipped/missing guesser's answer and recalculating
                val recordedIds = result.guessOutcomes.map { it.playerId }.toSet()
                val missingGuessers = roundState.guessQueueIds
                    .filter { it !in recordedIds }
                    .mapNotNull { id -> roundState.players.firstOrNull { it.id == id } }
                itemsIndexed(missingGuessers, key = { _, p -> "missing_${p.id}" }) { _, missing ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${missing.name} (no guess recorded)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    overrideTarget = Triple(missing.id, missing.name, null)
                                    overrideDraft = ""
                                },
                                modifier = Modifier.testTag("aya_add_missing_${missing.id}")
                            ) {
                                Text("Enter Guess")
                            }
                        }
                    }
                }

                // Live Standings Card
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Live Scoreboard",
                                style = MaterialTheme.typography.titleMedium
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            roundState.leaderboard.forEachIndexed { idx, player ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${player.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = "${player.score} pt${if (player.score == 1) "" else "s"}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onAdvanceNextTurn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("aya_next_turn_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = if (roundState.isFinalTurn) {
                                "See Final Winner"
                            } else {
                                "Next Turn: $nextActorName"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActYourAgeGameOverScreen(
    roundState: ActYourAgeRoundState,
    onPlayAgainSameCircle: () -> Unit,
    onEditSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onEditSetup() }

    val winners = roundState.topWinners
    val headlineText = when {
        winners.isEmpty() -> "Game Complete!"
        winners.size == 1 -> "${winners.first().name} Wins!"
        else -> "Tie Win: ${winners.joinToString(" & ") { it.name }}!"
    }
    val topScore = winners.firstOrNull()?.score ?: 0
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
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(44.dp)
                            )
                            PastelPill(
                                text = "${roundState.rotationsTotal} Rotation${if (roundState.rotationsTotal == 1) "" else "s"} · ${roundState.totalTurns} Turns Played",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = headlineText,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("aya_winner_headline")
                            )
                            Text(
                                text = "Finished on top with $topScore point${if (topScore == 1) "" else "s"}!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Final Standings",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                itemsIndexed(roundState.leaderboard, key = { _, p -> p.id }) { index, player ->
                    val isWinner = winners.any { it.id == player.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isWinner) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isWinner) 1.5.dp else 1.dp,
                            color = if (isWinner) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircleOrderBadge(
                                number = index + 1,
                                containerColor = if (isWinner) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isWinner) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isWinner) FontWeight.Bold else FontWeight.SemiBold
                                )
                                Text(
                                    text = buildString {
                                        append("${player.closestWins} closest")
                                        if (player.exactHitsAsGuesser > 0) {
                                            append(" · ${player.exactHitsAsGuesser} exact hit${if (player.exactHitsAsGuesser == 1) "" else "s"}")
                                        }
                                        if (player.exactBonusesAsActor > 0) {
                                            append(" · ${player.exactBonusesAsActor} actor bonus${if (player.exactBonusesAsActor == 1) "" else "es"}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PastelPill(
                                text = "${player.score} pt${if (player.score == 1) "" else "s"}",
                                containerColor = if (isWinner) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isWinner) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPlayAgainSameCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("aya_play_again_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Play Again (Same Circle)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditSetup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("aya_edit_setup_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Edit Setup")
                        }
                        TextButton(
                            onClick = onBackToHub,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("aya_back_to_hub_button")
                        ) {
                            Text("All Games")
                        }
                    }
                }
            }
        }
    }
}
