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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContentPack
import com.example.ui.components.ActYourAgeGameBadge
import com.example.ui.components.BlankSlateGameBadge
import com.example.ui.components.EmpireGameBadge
import com.example.ui.components.GroupingToolGameBadge
import com.example.ui.components.HerdMentalityGameBadge
import com.example.ui.components.ImposterGameBadge
import com.example.ui.components.JustOneGameBadge
import com.example.ui.components.MafiaGameBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.ScorecardGameBadge
import com.example.ui.components.WerewolfGameBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    allPacks: List<ContentPack>,
    recentPlayers: List<String>,
    onOpenImposterParty: () -> Unit,
    onOpenJustOne: () -> Unit,
    onOpenEmpire: () -> Unit,
    onOpenMafia: () -> Unit,
    onOpenActYourAge: () -> Unit,
    onOpenHerdMentality: () -> Unit,
    onOpenBlankSlate: () -> Unit,
    onOpenWerewolf: () -> Unit,
    onOpenScorecard: () -> Unit,
    onOpenGroupingTool: () -> Unit,
    onOpenPacks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalFreshImposterPrompts = remember(allPacks) {
        allPacks.filter { it.isForImposter() }.sumOf { it.unplayedCount }
    }
    val totalFreshJustOneWords = remember(allPacks) {
        allPacks.filter { it.isForJustOne() }.sumOf { it.unplayedCount }
    }
    val totalActYourAgeCards = remember(allPacks) {
        allPacks.filter { it.isForActYourAge() }.sumOf { it.itemCount }
    }
    val totalFreshHerdQuestions = remember(allPacks) {
        allPacks.filter { it.isForHerdMentality() }.sumOf { it.unplayedCount }
    }
    val totalFreshBlankSlateCues = remember(allPacks) {
        allPacks.filter { it.isForBlankSlate() }.sumOf { it.unplayedCount }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PastelPill(
                        text = "Pass & Play · All Ages",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recentPlayers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Last circle saved: ${recentPlayers.take(5).joinToString(", ")}${if (recentPlayers.size > 5) " +${recentPlayers.size - 5}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Game 1: Imposter
            item {
                DashboardGameCard(
                    title = "Imposter",
                    tagline = "Social Deduction · Words & Questions",
                    description = "Join via QR code on everyone's phone or pass one phone around, give clues or answer sneaky questions, and vote out the hidden imposter.",
                    badges = listOf(
                        "3+ Players",
                        "QR Room Primary",
                        "Words & Questions",
                        "$totalFreshImposterPrompts fresh prompts"
                    ),
                    buttonLabel = "Play Imposter",
                    badgeIcon = { ImposterGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.primary,
                    buttonContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onOpenImposterParty,
                    testTag = "dashboard_imposter_card"
                )
            }

            // Game 2: Just One
            item {
                DashboardGameCard(
                    title = stringResource(R.string.just_one_title),
                    tagline = "Cooperative Word Guessing · Separate Word Deck",
                    description = "Pick 1 of 5 hidden words, secretly write a one-word clue, cancel matching clues together, and play a 13-card min deck (1 turn each at 14+ players)!",
                    badges = listOf(
                        "3+ Players",
                        "13+ Card Deck",
                        "Separate Word Set",
                        "$totalFreshJustOneWords fresh words"
                    ),
                    buttonLabel = "Play Just One",
                    badgeIcon = { JustOneGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.secondary,
                    buttonContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = onOpenJustOne,
                    testTag = "dashboard_just_one_card"
                )
            }

            // Game 3: Act Your Age
            item {
                DashboardGameCard(
                    title = stringResource(R.string.act_your_age_title),
                    tagline = stringResource(R.string.act_your_age_subtitle),
                    description = "Get a secret age 1–100, answer one question from each player's 5-card hand, then guess closest to score (exact hits award the actor +1 too!).",
                    badges = listOf(
                        "3+ Players",
                        "1–100 Age Deck",
                        "5-Card Hands",
                        "$totalActYourAgeCards questions"
                    ),
                    buttonLabel = "Play Act Your Age",
                    badgeIcon = { ActYourAgeGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.tertiary,
                    buttonContentColor = MaterialTheme.colorScheme.onTertiary,
                    onClick = onOpenActYourAge,
                    testTag = "dashboard_act_your_age_card"
                )
            }

            // Game 4: Herd Mentality
            item {
                DashboardGameCard(
                    title = stringResource(R.string.herd_mentality_title),
                    tagline = stringResource(R.string.herd_mentality_subtitle),
                    description = "Answer prompts to match the majority (+1 cow), dodge being the sole odd one out with the loud Pink Cow, and reach 8 cows free of it to win!",
                    badges = listOf(
                        "3–20 Players",
                        "QR Room Primary",
                        "8 Cows to Win",
                        "$totalFreshHerdQuestions fresh questions"
                    ),
                    buttonLabel = "Play Herd Mentality",
                    badgeIcon = { HerdMentalityGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.primary,
                    buttonContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onOpenHerdMentality,
                    testTag = "dashboard_herd_mentality_card"
                )
            }

            // Game 5: Blank Slate
            item {
                DashboardGameCard(
                    title = stringResource(R.string.blank_slate_title),
                    tagline = stringResource(R.string.blank_slate_subtitle),
                    description = "Secretly write 1 word to complete a cue phrase—score +3 points if you match just ONE player, +1 point with a crowd of 3+, and race to 25!",
                    badges = listOf(
                        "3–20 Players",
                        "QR Room Primary",
                        "+3 Exact Pair",
                        "$totalFreshBlankSlateCues fresh cues"
                    ),
                    buttonLabel = stringResource(R.string.blank_slate_start),
                    badgeIcon = { BlankSlateGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.secondary,
                    buttonContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = onOpenBlankSlate,
                    testTag = "dashboard_blank_slate_card"
                )
            }

            // Game 6: Empire
            item {
                DashboardGameCard(
                    title = stringResource(R.string.empire_title),
                    tagline = "Memory & Bluffing · Real + 3 Fake Names",
                    description = "Each player secretly gives a person name, the host mixes in 3 fake names, shuffles the list to read aloud, and marks names off as players guess.",
                    badges = listOf(
                        "3+ Players",
                        "+3 Host Fakes",
                        "Shuffled Read-Out",
                        "Tap to Mark Off"
                    ),
                    buttonLabel = "Play Empire",
                    badgeIcon = { EmpireGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.tertiary,
                    buttonContentColor = MaterialTheme.colorScheme.onTertiary,
                    onClick = onOpenEmpire,
                    testTag = "dashboard_empire_card"
                )
            }

            // Game 7: Mafia
            item {
                DashboardGameCard(
                    title = stringResource(R.string.mafia_title),
                    tagline = "Night & Day Deduction · Dedicated Moderator",
                    description = "Deal secret Mafia, Doctor, Detective, and bonus roles, pass the phone to peek, then let your Moderator guide every Night, Morning news, and Day vote.",
                    badges = listOf(
                        "4+ Players",
                        "Moderator Console",
                        "Doctor & Detective",
                        "Optional Roles"
                    ),
                    buttonLabel = "Play Mafia",
                    badgeIcon = { MafiaGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.primary,
                    buttonContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onOpenMafia,
                    testTag = "dashboard_mafia_card"
                )
            }

            // Game 8: One Night Werewolf
            item {
                DashboardGameCard(
                    title = "One Night Werewolf",
                    tagline = "Blind Night Swaps · Voice Narrator",
                    description = "Deal secret roles plus 3 Center cards, pass the phone for sneaky Night swaps with decoy taps for passive roles, debate, and vote once!",
                    badges = listOf(
                        "3–10 Players",
                        "N+3 Deck",
                        "Charon Voice",
                        "No Eliminations"
                    ),
                    buttonLabel = "Play One Night Werewolf",
                    badgeIcon = { WerewolfGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.secondary,
                    buttonContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = onOpenWerewolf,
                    testTag = "dashboard_werewolf_card"
                )
            }

            // Utility 1: Scorecard
            item {
                DashboardGameCard(
                    title = stringResource(R.string.scorecard_title),
                    tagline = stringResource(R.string.scorecard_subtitle),
                    description = "Track scores for any game round by round with automatic totals, negative number entry, optional target win score, and highest/lowest wins toggle.",
                    badges = listOf(
                        "Any Game",
                        "Negative Scores",
                        "Target to Win",
                        "Auto-Saved"
                    ),
                    buttonLabel = "Open Scorecard",
                    badgeIcon = { ScorecardGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.secondary,
                    buttonContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = onOpenScorecard,
                    testTag = "dashboard_scorecard_card"
                )
            }

            // Utility 2: Grouping Tool
            item {
                DashboardGameCard(
                    title = stringResource(R.string.grouping_tool_title),
                    tagline = stringResource(R.string.grouping_tool_subtitle),
                    description = "Paste or type a list of names, pick a group size or number of groups, choose balanced or remainder splits, and reshuffle or clear anytime.",
                    badges = listOf(
                        "Size or Count",
                        "Balance / Remainder",
                        "Reshuffle & Clear",
                        "Auto-Saved"
                    ),
                    buttonLabel = "Open Grouping Tool",
                    badgeIcon = { GroupingToolGameBadge(size = 58.dp) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    buttonColor = MaterialTheme.colorScheme.primary,
                    buttonContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onOpenGroupingTool,
                    testTag = "dashboard_grouping_tool_card"
                )
            }

            // Shared Word & Question Packs Strip
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenPacks)
                        .testTag("dashboard_packs_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CollectionsBookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Shared Word & Question Packs",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "Your ${allPacks.size} packs auto-sync from GitHub and stay no-repeat on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Packs",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardGameCard(
    title: String,
    tagline: String,
    description: String,
    badges: List<String>,
    buttonLabel: String,
    badgeIcon: @Composable () -> Unit,
    containerColor: Color,
    buttonColor: Color,
    buttonContentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    PastelCard(
        containerColor = containerColor,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                badgeIcon()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                badges.forEach { badge ->
                    PastelPill(
                        text = badge,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonColor,
                    contentColor = buttonContentColor
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
