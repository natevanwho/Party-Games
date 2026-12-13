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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.GameStingKind
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.data.model.SelectedPrompt
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.SusSpyMascot
import com.example.ui.viewmodel.ActiveRoundState

@Composable
fun ResultsScreen(
    roundState: ActiveRoundState,
    onPlayAgainSameCircle: () -> Unit,
    onEditSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onEditSetup()
    }

    val actualImposters = roundState.players.filter { it.isImposter }
    val actualImposterIds = actualImposters.map { it.id }.toSet()
    val accusedIds = roundState.selectedSuspectIds

    val (headline, subline, crewWon) = when {
        actualImposterIds.isEmpty() && roundState.votedNoImposters -> Triple(
            "Spot On!",
            "There really were zero imposters this round.",
            true
        )
        actualImposterIds.isEmpty() -> Triple(
            "Plot Twist!",
            "There were zero imposters in the circle!",
            false
        )
        actualImposterIds == accusedIds -> Triple(
            if (actualImposters.size == 1) "Imposter Caught!" else "All Imposters Caught!",
            "The circle spotted ${actualImposters.joinToString(", ") { it.name }}.",
            true
        )
        accusedIds.intersect(actualImposterIds).isNotEmpty() -> Triple(
            "Partial Catch!",
            "You caught some, but not every imposter.",
            false
        )
        else -> Triple(
            if (actualImposters.size == 1) "Imposter Escaped!" else "Imposters Escaped!",
            "${actualImposters.joinToString(", ") { it.name }} blended right in.",
            false
        )
    }

    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }
    LaunchedEffect(crewWon, headline) {
        if (RoomChimePreferences.isEnabled(context)) {
            stingPlayer.playGameSting(
                if (crewWon) GameStingKind.IMPOSTER_CAUGHT else GameStingKind.IMPOSTER_ESCAPED
            )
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Outcome Banner
                item {
                    PastelCard(
                        containerColor = if (crewWon) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        borderColor = if (crewWon) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SusSpyMascot(
                                variant = if (crewWon) "caught" else "escaped",
                                size = 76.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PastelPill(
                                    text = if (crewWon) "Crew Victory" else "Imposter Victory",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = headline,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (crewWon) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                                Text(
                                    text = subline,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (crewWon) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            }
                        }
                    }
                }

                // Prompt Reveal Card(s)
                roundState.selectedPrompt?.let { prompt ->
                    item {
                        when (prompt) {
                            is SelectedPrompt.Word -> {
                                PastelCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PastelPill(text = prompt.category)
                                            Text(
                                                text = prompt.packTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Secret Word",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = prompt.word,
                                            style = MaterialTheme.typography.headlineLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            is SelectedPrompt.Question -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PastelCard(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PastelPill(
                                                text = "Group Question · ${prompt.category}",
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            )
                                            Text(
                                                text = prompt.mainQuestion,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    PastelCard(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PastelPill(
                                                text = "Imposter's Silly Question",
                                                containerColor = MaterialTheme.colorScheme.tertiary,
                                                contentColor = MaterialTheme.colorScheme.onTertiary
                                            )
                                            Text(
                                                text = prompt.imposterQuestion,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Player Roles Breakdown
                item {
                    Text(
                        text = "Role Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(roundState.players, key = { it.id }) { player ->
                    val wasVoted = player.id in accusedIds
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (player.isImposter) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleOrderBadge(number = player.circleIndex + 1)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (roundState.mode.name == "QUESTIONS" && player.submittedAnswer.isNotBlank()) {
                                    Text(
                                        text = "“${player.submittedAnswer}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (wasVoted) {
                                PastelPill(
                                    text = "Voted",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            PastelPill(
                                text = if (player.isImposter) "Imposter" else "Crew",
                                containerColor = if (player.isImposter) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = if (player.isImposter) {
                                    MaterialTheme.colorScheme.onTertiary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Play Again Actions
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
                        onClick = onPlayAgainSameCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("next_round_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.results_play_again),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onEditSetup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_setup_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.results_back_setup),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}
