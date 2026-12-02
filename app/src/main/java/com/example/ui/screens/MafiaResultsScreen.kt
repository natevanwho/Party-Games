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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MafiaEliminationReason
import com.example.data.model.MafiaFaction
import com.example.data.model.MafiaWinner
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.MafiaRoundState

@Composable
fun MafiaResultsScreen(
    roundState: MafiaRoundState,
    onPlayAgainSameCircle: () -> Unit,
    onEditSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onEditSetup() }

    val winner = roundState.winner ?: MafiaWinner.TOWN
    val bannerColor = when (winner) {
        MafiaWinner.TOWN -> MaterialTheme.colorScheme.secondaryContainer
        MafiaWinner.MAFIA -> MaterialTheme.colorScheme.tertiaryContainer
        MafiaWinner.JESTER -> MaterialTheme.colorScheme.primaryContainer
    }
    val bannerTextColor = when (winner) {
        MafiaWinner.TOWN -> MaterialTheme.colorScheme.onSecondaryContainer
        MafiaWinner.MAFIA -> MaterialTheme.colorScheme.onTertiaryContainer
        MafiaWinner.JESTER -> MaterialTheme.colorScheme.onPrimaryContainer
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mafia Results",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(
                    onClick = onBackToHub,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Back to games hub")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PastelCard(
                        containerColor = bannerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = bannerTextColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = winner.title,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = bannerTextColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = roundState.winReason,
                                style = MaterialTheme.typography.bodyLarge,
                                color = bannerTextColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Full Role Reveal",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(roundState.players, key = { it.id }) { player ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleOrderBadge(number = player.circleIndex + 1)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val statusText = if (player.isAlive) {
                                    "Survived"
                                } else {
                                    val phaseLabel = if (player.eliminatedReason == MafiaEliminationReason.NIGHT_KILL) {
                                        "Night ${player.eliminatedRound ?: 1}"
                                    } else {
                                        "Day ${player.eliminatedRound ?: 1} vote"
                                    }
                                    "Eliminated ($phaseLabel)"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PastelPill(
                                text = player.role.displayName,
                                containerColor = when (player.role.faction) {
                                    MafiaFaction.MAFIA -> MaterialTheme.colorScheme.tertiaryContainer
                                    MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.primaryContainer
                                    MafiaFaction.TOWN -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (roundState.eventLog.isNotEmpty()) {
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Round Timeline",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                roundState.eventLog.forEach { entry ->
                                    Text(
                                        text = "• $entry",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPlayAgainSameCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("mafia_play_again_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play Again (Same Circle)", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = onEditSetup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mafia_edit_setup_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.results_back_setup))
                    }
                }
            }
        }
    }
}
