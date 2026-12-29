package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.sp
import com.example.data.model.WerewolfPhase
import com.example.data.model.WerewolfRole
import com.example.data.model.WerewolfTeam
import com.example.data.model.WerewolfWinningSide
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.HoldToUnlockCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.WerewolfHowToPlaySheet
import com.example.ui.viewmodel.OneNightWerewolfRoundState

@Composable
fun OneNightWerewolfPlayScreen(
    roundState: OneNightWerewolfRoundState,
    onRevealActivePlayerRole: () -> Unit,
    onConfirmRoleAndPass: () -> Unit,
    onSkipRevealPlayer: () -> Unit,
    onBeginNightPhase: () -> Unit,
    onToggleMute: () -> Unit,
    onSkipCuePause: () -> Unit,
    onOpenNightTurn: () -> Unit,
    onConfirmNightTurnAndPass: () -> Unit,
    onSkipNightTurnPlayer: () -> Unit,
    onToggleDecoySeal: (Int) -> Unit,
    onLoneWolfPeekCenter: (Int) -> Unit,
    onSeerInspectPlayer: (String) -> Unit,
    onSeerInspectCenter: (Int) -> Unit,
    onRobberSwapPlayer: (String) -> Unit,
    onRobberSkipSwap: () -> Unit,
    onTroublemakerTogglePlayer: (String) -> Unit,
    onTroublemakerConfirmSwap: () -> Unit,
    onTroublemakerSkipSwap: () -> Unit,
    onDrunkSwapCenter: (Int) -> Unit,
    onToggleRoleReference: () -> Unit,
    onToggleDayTimer: () -> Unit,
    onResetDayTimer: () -> Unit,
    onBeginVoting: () -> Unit,
    onOpenVotePicker: () -> Unit,
    onSelectVoteTarget: (String) -> Unit,
    onLockInVote: () -> Unit,
    onSkipVoter: () -> Unit,
    onPlayAgainSamePlayers: () -> Unit,
    onEditSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    BackHandler {
        if (roundState.phase == WerewolfPhase.RESULTS) {
            onEditSetup()
        } else {
            showExitConfirm = true
        }
    }

    if (showExitConfirm) {
        EndRoundConfirmDialog(
            onConfirmLeave = {
                showExitConfirm = false
                onEditSetup()
            },
            onDismiss = { showExitConfirm = false },
            title = "Leave Werewolf Round?",
            body = "Returning to Setup will stop the current Night/Day round."
        )
    }

    if (showGuideSheet) {
        WerewolfHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    val inNightStage = roundState.phase == WerewolfPhase.NIGHT_INTRO_PAUSE ||
        roundState.phase == WerewolfPhase.NIGHT_PASS_HANDOFF ||
        roundState.phase == WerewolfPhase.NIGHT_PASS_TURN ||
        roundState.phase == WerewolfPhase.NIGHT_MORNING_INTRO ||
        roundState.phase == WerewolfPhase.NIGHT_DAWN_PAUSE

    if (inNightStage) {
        OneNightWerewolfNightStage(
            roundState = roundState,
            onToggleMute = onToggleMute,
            onSkipCuePause = onSkipCuePause,
            onOpenNightTurn = onOpenNightTurn,
            onConfirmTurnAndPass = onConfirmNightTurnAndPass,
            onSkipNightTurnPlayer = onSkipNightTurnPlayer,
            onToggleDecoySeal = onToggleDecoySeal,
            onLoneWolfPeekCenter = onLoneWolfPeekCenter,
            onSeerInspectPlayer = onSeerInspectPlayer,
            onSeerInspectCenter = onSeerInspectCenter,
            onRobberSwapPlayer = onRobberSwapPlayer,
            onRobberSkipSwap = onRobberSkipSwap,
            onTroublemakerTogglePlayer = onTroublemakerTogglePlayer,
            onTroublemakerConfirmSwap = onTroublemakerConfirmSwap,
            onTroublemakerSkipSwap = onTroublemakerSkipSwap,
            onDrunkSwapCenter = onDrunkSwapCenter,
            onRequestLeave = { showExitConfirm = true },
            modifier = modifier
        )
        return
    }

    if (roundState.showRoleReference) {
        RoleReferenceBottomSheet(
            roundState = roundState,
            onDismiss = onToggleRoleReference
        )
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
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (roundState.phase == WerewolfPhase.RESULTS) onEditSetup()
                        else showExitConfirm = true
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onuw_play_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit round"
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (roundState.phase) {
                            WerewolfPhase.ROLE_REVEAL_HANDOFF,
                            WerewolfPhase.ROLE_REVEAL_CARD -> "Secret Role Reveal"
                            WerewolfPhase.NIGHT_READY -> "Ready for Night"
                            WerewolfPhase.DAY_DISCUSSION -> "Day Discussion"
                            WerewolfPhase.VOTE_HANDOFF,
                            WerewolfPhase.VOTE_PICK -> "Private Village Vote"
                            WerewolfPhase.RESULTS -> "Final Results"
                            else -> "One Night Werewolf"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${roundState.players.size} players · 3 Center cards",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (roundState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (roundState.isMuted) "Unmute voice announcer" else "Mute voice announcer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onuw_play_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "How to play One Night Ultimate Werewolf",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when (roundState.phase) {
                WerewolfPhase.ROLE_REVEAL_HANDOFF,
                WerewolfPhase.ROLE_REVEAL_CARD -> {
                    RoleRevealContent(
                        roundState = roundState,
                        onReveal = onRevealActivePlayerRole,
                        onConfirmAndPass = onConfirmRoleAndPass,
                        onSkipPlayer = onSkipRevealPlayer,
                        modifier = Modifier.weight(1f)
                    )
                }
                WerewolfPhase.NIGHT_READY -> {
                    NightReadyContent(
                        roundState = roundState,
                        onToggleMute = onToggleMute,
                        onBeginNight = onBeginNightPhase,
                        modifier = Modifier.weight(1f)
                    )
                }
                WerewolfPhase.DAY_DISCUSSION -> {
                    DayDiscussionContent(
                        roundState = roundState,
                        onOpenRoleReference = onToggleRoleReference,
                        onToggleTimer = onToggleDayTimer,
                        onResetTimer = onResetDayTimer,
                        onVoteNow = onBeginVoting,
                        modifier = Modifier.weight(1f)
                    )
                }
                WerewolfPhase.VOTE_HANDOFF,
                WerewolfPhase.VOTE_PICK -> {
                    VotePhaseContent(
                        roundState = roundState,
                        onOpenPicker = onOpenVotePicker,
                        onSelectTarget = onSelectVoteTarget,
                        onLockVote = onLockInVote,
                        onSkipVoter = onSkipVoter,
                        modifier = Modifier.weight(1f)
                    )
                }
                WerewolfPhase.RESULTS -> {
                    ResultsContent(
                        roundState = roundState,
                        onPlayAgain = onPlayAgainSamePlayers,
                        onEditSetup = onEditSetup,
                        onBackToHub = onBackToHub,
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun RoleRevealContent(
    roundState: OneNightWerewolfRoundState,
    onReveal: () -> Unit,
    onConfirmAndPass: () -> Unit,
    onSkipPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val player = roundState.currentRevealPlayer ?: return
    val isCardVisible = roundState.phase == WerewolfPhase.ROLE_REVEAL_CARD

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PastelPill(
            text = "Player ${roundState.revealPlayerIndex + 1} of ${roundState.players.size}",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (!isCardVisible) {
            PastelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Pass the device · press and hold to reveal privately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = onSkipPlayer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onuw_skip_reveal_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip Player (This Round)")
                    }
                    HoldToUnlockCard(
                        resetKey = "${roundState.revealPlayerIndex}-${player.id}",
                        title = "Press & Hold to Reveal Role",
                        subtitle = "Keep holding for a moment so nobody else sees",
                        onUnlocked = onReveal,
                        icon = Icons.Rounded.Visibility,
                        testTag = "onuw_tap_reveal_role_button",
                        compact = true,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                        pressingBorderColor = MaterialTheme.colorScheme.tertiary,
                        badgeContainerColor = MaterialTheme.colorScheme.tertiary,
                        badgeContentColor = MaterialTheme.colorScheme.onTertiary,
                        progressColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        } else {
            val role = player.initialRole
            val (cardBg, pillBg, pillFg) = teamSurfaceColors(role.team)
            PastelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = cardBg
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = onSkipPlayer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onuw_skip_reveal_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip Player (This Round)")
                    }
                    Text(
                        text = role.displayName,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    PastelPill(
                        text = role.team.label,
                        containerColor = pillBg,
                        contentColor = pillFg
                    )
                    Text(
                        text = role.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onConfirmAndPass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onuw_hide_role_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.VisibilityOff, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        val nextLabel = if (roundState.revealPlayerIndex + 1 < roundState.players.size) {
                            "Got It / Hide Role"
                        } else {
                            "Got It / Finish Reveals"
                        }
                        Text(nextLabel, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun NightReadyContent(
    roundState: OneNightWerewolfRoundState,
    onToggleMute: () -> Unit,
    onBeginNight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PastelCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text(
                    text = "Pass-Around Night Circle",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Charon will open Night with a brief pause before the phone passes around the circle. Passive roles get Night Watch decoy seals so nobody hears or sees a tell!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                val morningLabel = if (roundState.hasInsomniacInDeck) " + Morning Check" else ""
                PastelPill(
                    text = "${roundState.players.size} night turns$morningLabel · ${roundState.cuePauseSeconds}s cue pauses",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                OutlinedButton(
                    onClick = onToggleMute,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (roundState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (roundState.isMuted) "Charon Voice Muted (Tap to Enable)" else "Charon Voice Host Active")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onBeginNight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onuw_begin_night_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Begin Night Phase", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun DayDiscussionContent(
    roundState: OneNightWerewolfRoundState,
    onOpenRoleReference: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onVoteNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PastelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Everyone Wake Up!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Compare night stories, sniff out bluffs, and figure out if swaps changed anyone's final card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (roundState.dayTotalSeconds > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val mins = roundState.dayRemainingSeconds / 60
                        val secs = roundState.dayRemainingSeconds % 60
                        Text(
                            text = "%d:%02d".format(mins, secs),
                            fontSize = 48.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (roundState.dayRemainingSeconds == 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onToggleTimer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("onuw_day_timer_toggle")
                            ) {
                                Icon(
                                    imageVector = if (roundState.isDayTimerRunning) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (roundState.isDayTimerRunning) "Pause" else "Resume")
                            }
                            OutlinedButton(
                                onClick = onResetTimer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("onuw_day_timer_reset")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenRoleReference,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onuw_role_reference_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Rounded.MenuBook, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Role Reference (${roundState.startingDeckCounts.totalCards} Cards in Game)")
            }
        }

        item {
            Button(
                onClick = onVoteNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onuw_vote_now_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                Icon(imageVector = Icons.Rounded.Gavel, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Vote Now", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleReferenceBottomSheet(
    roundState: OneNightWerewolfRoundState,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Starting Deck Reference",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "These ${roundState.startingDeckCounts.totalCards} cards were shuffled (${roundState.players.size} players + 3 face-down Center cards).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WerewolfRole.entries.forEach { role ->
                val count = roundState.startingDeckCounts.countOf(role)
                if (count > 0) {
                    val (_, pillBg, pillFg) = teamSurfaceColors(role.team)
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        cornerRadius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${count}× ${role.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                PastelPill(
                                    text = role.team.label,
                                    containerColor = pillBg,
                                    contentColor = pillFg
                                )
                            }
                            Text(
                                text = role.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun VotePhaseContent(
    roundState: OneNightWerewolfRoundState,
    onOpenPicker: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onLockVote: () -> Unit,
    onSkipVoter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val voter = roundState.currentVoter ?: return
    val isPickerOpen = roundState.phase == WerewolfPhase.VOTE_PICK

    if (!isPickerOpen) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PastelPill(
                text = "Voter ${roundState.voterIndex + 1} of ${roundState.players.size}",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(16.dp))
            PastelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = voter.name,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Vote secretly to eliminate a suspect (you cannot vote for yourself).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = onSkipVoter,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onuw_skip_voter_handoff_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip Voter (This Round)")
                    }
                    HoldToUnlockCard(
                        resetKey = "${roundState.voterIndex}-${voter.id}",
                        title = "Press & Hold to Open Ballot",
                        subtitle = "Confirm you are ${voter.name} before voting",
                        onUnlocked = onOpenPicker,
                        icon = Icons.Rounded.Gavel,
                        testTag = "onuw_open_ballot_button",
                        compact = true,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                        pressingBorderColor = MaterialTheme.colorScheme.tertiary,
                        badgeContainerColor = MaterialTheme.colorScheme.tertiary,
                        badgeContentColor = MaterialTheme.colorScheme.onTertiary,
                        progressColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = voter.name,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Who do you want to eliminate? (Cannot pick yourself)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onSkipVoter,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onuw_skip_voter_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skip Voter (This Round)")
                        }
                    }
                }

                roundState.players
                    .filter { it.id != voter.id }
                    .forEach { target ->
                        item(key = target.id) {
                            val selected = roundState.selectedVoteTargetId == target.id
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectTarget(target.id) }
                                    .testTag("onuw_vote_target_${target.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.tertiary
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
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onLockVote,
                        enabled = roundState.selectedVoteTargetId != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onuw_lock_vote_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        val nextLabel = if (roundState.voterIndex + 1 < roundState.players.size) {
                            "Lock In Vote & Pass"
                        } else {
                            "Lock In Final Vote & Reveal"
                        }
                        Text(nextLabel, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultsContent(
    roundState: OneNightWerewolfRoundState,
    onPlayAgain: () -> Unit,
    onEditSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = roundState.resultSummary ?: return
    val bannerBg = when (summary.winningSide) {
        WerewolfWinningSide.VILLAGE -> MaterialTheme.colorScheme.secondaryContainer
        WerewolfWinningSide.WEREWOLVES,
        WerewolfWinningSide.MINION_EVIL,
        WerewolfWinningSide.NOBODY_ALL_LOSE -> MaterialTheme.colorScheme.tertiaryContainer
        WerewolfWinningSide.TANNER_SOLO,
        WerewolfWinningSide.TANNER_AND_VILLAGE -> MaterialTheme.colorScheme.primaryContainer
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Winner Banner
        item {
            PastelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = bannerBg
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = summary.winningSide.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = summary.winReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Eliminations & Vote Breakdown
        item {
            PastelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Eliminations & Votes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.eliminatedPlayerIds.isEmpty()) {
                        Text(
                            text = "Nobody was eliminated (everyone received at most 1 vote).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            roundState.players
                                .filter { it.id in summary.eliminatedPlayerIds }
                                .forEach { dead ->
                                    PastelPill(
                                        text = "${dead.name} (${dead.currentRole.displayName})",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                        }
                    }
                    if (summary.hunterTriggeredByIds.isNotEmpty()) {
                        val hunters = roundState.players
                            .filter { it.id in summary.hunterTriggeredByIds }
                            .joinToString(", ") { it.name }
                        Text(
                            text = "Hunter Rule Triggered: $hunters dragged their vote target down with them!",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    roundState.players.forEach { p ->
                        val votesReceived = summary.voteCountsByPlayerId[p.id] ?: 0
                        val votedForName = roundState.players
                            .firstOrNull { it.id == summary.votesByVoterId[p.id] }
                            ?.name ?: "—"
                        val isEliminated = p.id in summary.eliminatedPlayerIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEliminated) "${p.name} · Eliminated" else p.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isEliminated) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "Voted for: $votedForName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PastelPill(
                                text = "$votesReceived vote${if (votesReceived == 1) "" else "s"}",
                                containerColor = if (isEliminated) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isEliminated) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // Starting -> Final Roles + Center Cards
        item {
            PastelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Night Swap Timeline (Start → Final)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    roundState.players.forEach { p ->
                        val changed = p.initialRole != p.currentRole
                        val (_, pillBg, pillFg) = teamSurfaceColors(p.currentRole.team)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = p.initialRole.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "to",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = p.currentRole.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (changed) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                                PastelPill(
                                    text = p.currentRole.team.label.removeSuffix(" Team"),
                                    containerColor = pillBg,
                                    contentColor = pillFg
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Final Center Cards",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        roundState.centerCards.forEachIndexed { idx, role ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Center ${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = role.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onuw_play_again_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Again (Same Players)", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditSetup,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("onuw_edit_setup_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Edit Setup")
                    }
                    OutlinedButton(
                        onClick = onBackToHub,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("onuw_back_to_menu_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Back to Menu")
                    }
                }
            }
        }
    }
}

@Composable
private fun teamSurfaceColors(team: WerewolfTeam) = when (team) {
    WerewolfTeam.EVIL -> Triple(
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.onTertiaryContainer
    )
    WerewolfTeam.VILLAGE -> Triple(
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.onSecondaryContainer
    )
    WerewolfTeam.INDEPENDENT -> Triple(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer
    )
}
