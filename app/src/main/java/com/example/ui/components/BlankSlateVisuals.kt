package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BlankSlateStandingDisplay(
    val id: String,
    val name: String,
    val score: Int,
    val exactPairsCount: Int,
    val crowdMatchesCount: Int
)

@Composable
fun BlankSlateGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -9f
                    translationX = -size.value * 0.13f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 6f
                    translationX = size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Aa",
                        fontSize = (size.value * 0.26f).sp,
                        lineHeight = (size.value * 0.28f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                    Box(
                        modifier = Modifier
                            .width(size * 0.40f)
                            .height((size.value * 0.07f).dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSecondary)
                    )
                }
            }
        }
    }
}

@Composable
fun BlankSlateHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Blank Slate · How to Play",
        playerBadge = "3–20 Players · QR Room & Pass",
        overviewTitle = "What Is Blank Slate?",
        introText = "The snappy mind-reading party game! Each round reveals a two-part word cue with a blank space—like \"Cream ______\" or \"______ Out\". Secretly write ONE word to complete the phrase and hope you match just ONE other player!",
        goalText = "Official Scoring & Rules: You earn +3 POINTS if you match with EXACTLY ONE other player (a duo!), +1 POINT if 3 or more players write the same word, and 0 POINTS for a unique word. First player to 25 points (with sudden-death tiebreakers if tied) wins!",
        flowSummary = "Reveal Cue → Secret 1-Word Slate → Auto-Group & Merge → +3 Pair / +1 Crowd / 0 Solo → First to 25 Wins",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.Edit,
                title = "1. Secret 1-Word Completion",
                body = "Write ONE single word (no spaces, not a single letter, and don't repeat a word already on the cue card) to fill the blank on your own phone via QR Room or Pass & Play."
            ),
            RuleSection(
                icon = Icons.AutoMirrored.Rounded.MergeType,
                title = "2. Auto-Match & Host Merge",
                body = "Close variations like plurals or minor spelling typos auto-group together. During Review, the Host can tap any 2 groups to merge them—or tap a split icon on any chip to separate them."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "3. Exact Pair (+3) vs. Crowd (+1)",
                body = "Pair of 2 matching players: +3 points each! Group of 3+ matching players: +1 point each. Solo unique word: 0 points. Reading the table for an exact pair is the fastest way to win!"
            ),
            RuleSection(
                icon = Icons.Rounded.EmojiEvents,
                title = "4. Reaching 25 Points & Tiebreaker",
                body = "Play continues until someone reaches the target score (25 points default). If two or more players tie at the top >= target, play a sudden-death round (target bumps by +1) until one champion stands alone!"
            )
        ),
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlankSlateCueCardBanner(
    cue: String,
    roundNumber: Int,
    winTargetPoints: Int,
    modifier: Modifier = Modifier
) {
    val blankMatch = Regex("_+").find(cue)
    val prefix = if (blankMatch != null) cue.substring(0, blankMatch.range.first).trim() else cue
    val suffix = if (blankMatch != null) cue.substring(blankMatch.range.last + 1).trim() else ""

    PastelCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        modifier = modifier.fillMaxWidth()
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
                    text = "Round $roundNumber",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                PastelPill(
                    text = "Goal $winTargetPoints pts",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (prefix.isNotEmpty()) {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
                if (blankMatch != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            text = "______",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
                if (suffix.isNotEmpty()) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlankSlateScoreboardHud(
    players: List<BlankSlateStandingDisplay>,
    winTargetPoints: Int,
    myPlayerId: String?,
    onExpandStandings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val myEntry = myPlayerId?.let { id -> players.firstOrNull { it.id == id } } ?: players.firstOrNull()
    val leader = players.firstOrNull()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExpandStandings)
            .testTag("blank_slate_scoreboard_hud")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (myEntry != null && myPlayerId != null) {
                            "${myEntry.name}: ${myEntry.score} / $winTargetPoints pts"
                        } else if (leader != null) {
                            "Leader: ${leader.name} (${leader.score}/$winTargetPoints pts)"
                        } else {
                            "Scoreboard · Goal $winTargetPoints pts"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "+3 exact pair · +1 crowd (3+) · 0 solo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${players.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "View full Blank Slate standings",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (players.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    players.take(6).forEach { player ->
                        val isFocus = myPlayerId != null && player.id == myPlayerId
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isFocus) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isFocus) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                text = "${player.name} ${player.score}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isFocus) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (players.size > 6) {
                        Text(
                            text = "+${players.size - 6} more",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlankSlateStandingsBottomSheet(
    players: List<BlankSlateStandingDisplay>,
    winTargetPoints: Int,
    myPlayerId: String?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Blank Slate Standings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "First player to $winTargetPoints pts wins (+3 pairs, +1 crowd)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("blank_slate_standings_close_button")
                ) {
                    Text("Done")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(players, key = { _, p -> p.id }) { index, player ->
                    val isMe = myPlayerId != null && player.id == myPlayerId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMe) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isMe) 1.5.dp else 1.dp,
                            color = if (isMe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${index + 1} ${player.name}" + if (isMe) " (You)" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (player.exactPairsCount > 0) {
                                        PastelPill(
                                            text = "${player.exactPairsCount} pair${if (player.exactPairsCount == 1) "" else "s"}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    PastelPill(
                                        text = "${player.score} / $winTargetPoints",
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (player.score.toFloat() / winTargetPoints.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
