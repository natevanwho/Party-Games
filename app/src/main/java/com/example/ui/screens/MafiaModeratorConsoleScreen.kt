package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.MafiaFaction
import com.example.data.model.MafiaPhase
import com.example.data.model.MafiaPlayer
import com.example.data.model.MafiaRole
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.MafiaHowToPlaySheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.MafiaRoundState

@Composable
fun MafiaModeratorConsoleScreen(
    roundState: MafiaRoundState,
    onToggleRoster: () -> Unit,
    onConfirmMafiaTarget: (String) -> Unit,
    onConfirmDoctorSave: (String) -> Unit,
    onSkipDoctorSave: () -> Unit,
    onSelectDetectiveTarget: (String) -> Unit,
    onSkipDetectiveCheck: () -> Unit,
    onFinishDetectiveNight: () -> Unit,
    onProceedFromMorning: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onRevealMayor: (String) -> Unit,
    onConfirmDayElimination: (String?) -> Unit,
    onProceedFromDayResolution: () -> Unit,
    onConfirmExitRound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }
    var selectedTargetId by remember(roundState.phase, roundState.roundNumber) {
        mutableStateOf<String?>(null)
    }

    BackHandler { showExitDialog = true }

    if (showGuideSheet) {
        MafiaHowToPlaySheet(onDismiss = { showGuideSheet = false })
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

    val isNight = roundState.phase == MafiaPhase.NIGHT_MAFIA ||
        roundState.phase == MafiaPhase.NIGHT_DOCTOR ||
        roundState.phase == MafiaPhase.NIGHT_DETECTIVE

    val phaseTitle = when (roundState.phase) {
        MafiaPhase.NIGHT_MAFIA -> "Night ${roundState.roundNumber} · Mafia"
        MafiaPhase.NIGHT_DOCTOR -> "Night ${roundState.roundNumber} · Doctor"
        MafiaPhase.NIGHT_DETECTIVE -> "Night ${roundState.roundNumber} · Detective"
        MafiaPhase.MORNING_NEWS -> "Morning ${roundState.roundNumber}"
        MafiaPhase.DAY_DISCUSSION_VOTE -> "Day ${roundState.roundNumber} · Discussion & Vote"
        else -> "Moderator Console"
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
            // Top Moderator Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isNight) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = if (isNight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                    Column {
                        Text(
                            text = phaseTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${roundState.livingPlayers.size}/${roundState.players.size} alive · ${roundState.livingMafiaCount} Mafia left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onToggleRoster,
                    modifier = Modifier.testTag("mafia_peek_roster_button")
                ) {
                    Icon(
                        imageVector = if (roundState.showModeratorRoster) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (roundState.showModeratorRoster) "Hide Roles" else "Peek Roles")
                }
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mafia_console_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "How to play Mafia"
                    )
                }
                IconButton(
                    onClick = { showExitDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Leave Mafia game"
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
                // Collapsible Moderator Secret Roster
                item {
                    AnimatedVisibility(visible = roundState.showModeratorRoster) {
                        ModeratorMasterRosterCard(players = roundState.players)
                    }
                }

                when (roundState.phase) {
                    MafiaPhase.NIGHT_MAFIA -> {
                        item {
                            ModeratorScriptCard(
                                badge = "Mafia Wake Up",
                                script = "\"Everyone, close your eyes. Mafia, open your eyes and quietly agree on one player to eliminate.\"",
                                hint = "Living Mafia: ${
                                    roundState.livingPlayers
                                        .filter { it.role.faction == MafiaFaction.MAFIA }
                                        .joinToString(", ") { "${it.name} (${it.role.displayName})" }
                                }"
                            )
                        }
                        items(roundState.livingPlayers, key = { it.id }) { player ->
                            val isSelected = selectedTargetId == player.id
                            val isMafiaAlly = player.role.faction == MafiaFaction.MAFIA
                            SelectablePlayerActionCard(
                                player = player,
                                selected = isSelected,
                                enabled = true,
                                subtitle = if (isMafiaAlly) "Mafia teammate" else "Tap to target",
                                pillText = null,
                                onClick = { selectedTargetId = player.id },
                                testTag = "mafia_night_target_${player.circleIndex}"
                            )
                        }
                    }

                    MafiaPhase.NIGHT_DOCTOR -> {
                        item {
                            ModeratorScriptCard(
                                badge = "Doctor Wake Up",
                                script = "\"Mafia, close your eyes. Doctor, open your eyes and silently point to one player to save tonight.\"",
                                hint = "Doctor cannot protect the same player two nights in a row."
                            )
                        }
                        item {
                            OutlinedButton(
                                onClick = onSkipDoctorSave,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("mafia_skip_doctor_save"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Skip Doctor Tonight")
                            }
                        }
                        items(roundState.livingPlayers, key = { it.id }) { player ->
                            val blockedLastNight = player.id == roundState.lastDoctorSavedPlayerId
                            val isSelected = selectedTargetId == player.id
                            SelectablePlayerActionCard(
                                player = player,
                                selected = isSelected,
                                enabled = !blockedLastNight,
                                subtitle = if (blockedLastNight) {
                                    "Protected last night (ineligible tonight)"
                                } else {
                                    "Tap to protect tonight"
                                },
                                pillText = if (blockedLastNight) "Last Night" else null,
                                onClick = { selectedTargetId = player.id },
                                testTag = "mafia_doctor_target_${player.circleIndex}"
                            )
                        }
                    }

                    MafiaPhase.NIGHT_DETECTIVE -> {
                        item {
                            ModeratorScriptCard(
                                badge = "Detective Wake Up",
                                script = "\"Doctor, close your eyes. Detective, open your eyes and point to one player to investigate.\"",
                                hint = "Signal silently: Thumbs UP = Innocent · Thumbs DOWN = Mafia (Godfather reads Innocent!)."
                            )
                        }
                        if (roundState.nightDetectiveTargetId == null) {
                            item {
                                OutlinedButton(
                                    onClick = onSkipDetectiveCheck,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("mafia_skip_detective_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Skip Detective Tonight")
                                }
                            }
                        }
                        val inspectedId = roundState.nightDetectiveTargetId
                        val inspectedPlayer = roundState.players.firstOrNull { it.id == inspectedId }
                        val isMafiaResult = roundState.nightDetectiveResultIsMafia
                        if (inspectedPlayer != null && isMafiaResult != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isMafiaResult) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    border = BorderStroke(
                                        2.dp,
                                        if (isMafiaResult) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mafia_detective_result_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = "${inspectedPlayer.name} reads as:",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (isMafiaResult) "MAFIA" else "INNOCENT",
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isMafiaResult) {
                                                "Give Detective a thumbs-down signal, then have them close their eyes."
                                            } else {
                                                "Give Detective a thumbs-up signal, then have them close their eyes."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        items(roundState.livingPlayers, key = { it.id }) { player ->
                            val isSelected = roundState.nightDetectiveTargetId == player.id
                            SelectablePlayerActionCard(
                                player = player,
                                selected = isSelected,
                                enabled = roundState.nightDetectiveTargetId == null,
                                subtitle = if (isSelected) "Inspected tonight" else "Tap to inspect",
                                pillText = null,
                                onClick = { onSelectDetectiveTarget(player.id) },
                                testTag = "mafia_detective_target_${player.circleIndex}"
                            )
                        }
                    }

                    MafiaPhase.MORNING_NEWS -> {
                        item {
                            MorningAnnouncementCard(roundState = roundState)
                        }
                        item {
                            PlayerStatusSummaryCard(players = roundState.players)
                        }
                    }

                    MafiaPhase.DAY_DISCUSSION_VOTE -> {
                        if (!roundState.dayVoteResolved) {
                            if (roundState.discussionTotalSeconds > 0) {
                                item {
                                    DayDiscussionTimerCard(
                                        remainingSeconds = roundState.discussionRemainingSeconds,
                                        isRunning = roundState.isTimerRunning,
                                        onToggle = onToggleTimer,
                                        onReset = onResetTimer
                                    )
                                }
                            }

                            val unrevealedMayor = roundState.livingPlayers.firstOrNull {
                                it.role == MafiaRole.MAYOR && !it.isMayorRevealed
                            }
                            if (unrevealedMayor != null) {
                                item {
                                    OutlinedButton(
                                        onClick = { onRevealMayor(unrevealedMayor.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mafia_reveal_mayor_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Gavel,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Mayor Reveal: ${unrevealedMayor.name} claims 2× Vote")
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Town Elimination Vote",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Tap the player Town votes out, or skip if tied/undecided.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            item {
                                OutlinedButton(
                                    onClick = { onConfirmDayElimination(null) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("mafia_skip_day_vote"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Skip / Tie — No Elimination")
                                }
                            }

                            items(roundState.livingPlayers, key = { it.id }) { player ->
                                val isSelected = selectedTargetId == player.id
                                SelectablePlayerActionCard(
                                    player = player,
                                    selected = isSelected,
                                    enabled = true,
                                    subtitle = if (player.isMayorRevealed) {
                                        "Revealed Mayor (2× vote weight)"
                                    } else {
                                        "Living player · tap to select for elimination"
                                    },
                                    pillText = if (player.isMayorRevealed) "Mayor 2×" else null,
                                    onClick = { selectedTargetId = player.id },
                                    testTag = "mafia_day_vote_${player.circleIndex}"
                                )
                            }
                        } else {
                            item {
                                DayResolutionRevealCard(roundState = roundState)
                            }
                            item {
                                PlayerStatusSummaryCard(players = roundState.players)
                            }
                        }
                    }

                    else -> Unit
                }
            }

            // Bottom Sticky Action Footer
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
                    when (roundState.phase) {
                        MafiaPhase.NIGHT_MAFIA -> {
                            Button(
                                onClick = { selectedTargetId?.let(onConfirmMafiaTarget) },
                                enabled = selectedTargetId != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("mafia_confirm_night_kill"),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("Confirm Mafia Target", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        MafiaPhase.NIGHT_DOCTOR -> {
                            Button(
                                onClick = { selectedTargetId?.let(onConfirmDoctorSave) },
                                enabled = selectedTargetId != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("mafia_confirm_doctor_save"),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Confirm Doctor Save", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        MafiaPhase.NIGHT_DETECTIVE -> {
                            Button(
                                onClick = onFinishDetectiveNight,
                                enabled = roundState.nightDetectiveTargetId != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("mafia_finish_detective_button"),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("Continue to Morning News", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        MafiaPhase.MORNING_NEWS -> {
                            Button(
                                onClick = onProceedFromMorning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("mafia_proceed_morning_button"),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text(
                                    text = if (roundState.winner != null) {
                                        "Reveal Final Winner"
                                    } else {
                                        "Start Day ${roundState.roundNumber} Discussion"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        MafiaPhase.DAY_DISCUSSION_VOTE -> {
                            if (!roundState.dayVoteResolved) {
                                Button(
                                    onClick = { onConfirmDayElimination(selectedTargetId) },
                                    enabled = selectedTargetId != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("mafia_confirm_day_vote"),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                ) {
                                    Icon(Icons.Rounded.HowToVote, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Vote Out Selected Player", style = MaterialTheme.typography.titleMedium)
                                }
                            } else {
                                Button(
                                    onClick = onProceedFromDayResolution,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("mafia_proceed_day_button"),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Text(
                                        text = if (roundState.winner != null) {
                                            "Reveal Final Winner"
                                        } else {
                                            "Begin Night ${roundState.roundNumber + 1}"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeratorScriptCard(
    badge: String,
    script: String,
    hint: String
) {
    PastelCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                PastelPill(
                    text = badge,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = script,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModeratorMasterRosterCard(players: List<MafiaPlayer>) {
    PastelCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Moderator Master Roster (Keep Hidden)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            players.forEach { player ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${player.circleIndex + 1}. ${player.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (player.isAlive) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    PastelPill(
                        text = if (player.isAlive) {
                            player.role.displayName
                        } else {
                            "${player.role.displayName} · OUT"
                        },
                        containerColor = when {
                            !player.isAlive -> MaterialTheme.colorScheme.surfaceVariant
                            player.role.faction == MafiaFaction.MAFIA -> MaterialTheme.colorScheme.tertiaryContainer
                            player.role.faction == MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectablePlayerActionCard(
    player: MafiaPlayer,
    selected: Boolean,
    enabled: Boolean,
    subtitle: String,
    pillText: String?,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            selected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = when {
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleOrderBadge(number = player.circleIndex + 1)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (pillText != null) {
                PastelPill(text = pillText)
                Spacer(modifier = Modifier.width(8.dp))
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MorningAnnouncementCard(roundState: MafiaRoundState) {
    val eliminated = roundState.morningEliminatedPlayer
    PastelCard(
        containerColor = when {
            roundState.morningWasSaved -> MaterialTheme.colorScheme.secondaryContainer
            eliminated != null -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PastelPill(text = "Everyone, Wake Up!")
            if (roundState.morningWasSaved) {
                Text(
                    text = "Saved by the Doctor!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "The Mafia attacked last night, but the Doctor protected the target. Nobody was eliminated!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            } else if (eliminated != null) {
                Text(
                    text = "${eliminated.name} Was Eliminated",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                PastelPill(
                    text = "Revealed Role: ${eliminated.role.displayName}",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${eliminated.name} is now marked out for the rest of the round.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "A Quiet Night",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "No one was eliminated overnight.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun DayResolutionRevealCard(roundState: MafiaRoundState) {
    val eliminated = roundState.dayEliminatedPlayer
    PastelCard(
        containerColor = if (eliminated != null) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (eliminated != null) {
                PastelPill(text = "Town Verdict")
                Text(
                    text = "${eliminated.name} Was Voted Out",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                PastelPill(
                    text = "Revealed Role: ${eliminated.role.displayName}",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${eliminated.name} is marked out. Watch out—only living players vote going forward.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            } else {
                PastelPill(text = "No Elimination")
                Text(
                    text = "Town Passed This Vote",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "No one was voted out. Night falls again soon.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DayDiscussionTimerCard(
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = "%d:%02d".format(mins, secs)

    PastelCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Discussion Timer",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = onToggle,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
            }
        }
    }
}

@Composable
private fun PlayerStatusSummaryCard(players: List<MafiaPlayer>) {
    PastelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Table Status",
                style = MaterialTheme.typography.titleSmall
            )
            players.forEach { player ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (player.isAlive) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (player.isAlive) {
                        PastelPill(
                            text = if (player.isMayorRevealed) "Alive · Mayor 2×" else "Alive",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else {
                        PastelPill(
                            text = "Out · ${player.role.displayName}",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
