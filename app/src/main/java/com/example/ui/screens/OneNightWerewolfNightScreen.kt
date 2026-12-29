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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.VoiceHostEngineState
import com.example.data.model.WerewolfNightStage
import com.example.data.model.WerewolfPhase
import com.example.data.model.WerewolfPlayer
import com.example.data.model.WerewolfRole
import com.example.data.model.WerewolfTeam
import com.example.ui.components.HoldToUnlockCard
import com.example.ui.components.PastelPill
import com.example.ui.theme.DarkApricotCoral
import com.example.ui.theme.DarkBlushContainer
import com.example.ui.theme.DarkCanvas
import com.example.ui.theme.DarkInkText
import com.example.ui.theme.DarkLavenderContainer
import com.example.ui.theme.DarkLavenderPrimary
import com.example.ui.theme.DarkMintContainer
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSageMint
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.viewmodel.OneNightWerewolfRoundState

@Composable
fun OneNightWerewolfNightStage(
    roundState: OneNightWerewolfRoundState,
    onToggleMute: () -> Unit,
    onSkipCuePause: () -> Unit,
    onOpenNightTurn: () -> Unit,
    onConfirmTurnAndPass: () -> Unit,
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
    onRequestLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMorning = roundState.nightStage == WerewolfNightStage.MORNING_CHECK
    val totalPlayers = roundState.players.size
    val currentPassNumber = (roundState.nightPassPlayerIndex + 1).coerceIn(1, totalPlayers.coerceAtLeast(1))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Night Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRequestLeave,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onuw_night_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Leave round",
                        tint = DarkInkText
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMorning && (roundState.phase == WerewolfPhase.NIGHT_PASS_HANDOFF || roundState.phase == WerewolfPhase.NIGHT_PASS_TURN)) {
                            "Morning Check"
                        } else {
                            "Night Phase"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkInkText
                    )
                    val subtitle = when (roundState.phase) {
                        WerewolfPhase.NIGHT_INTRO_PAUSE -> "Charon Voice Cue · Night Falls"
                        WerewolfPhase.NIGHT_MORNING_INTRO -> "Charon Voice Cue · Morning Check"
                        WerewolfPhase.NIGHT_DAWN_PAUSE -> "Charon Voice Cue · Dawn Approaches"
                        WerewolfPhase.NIGHT_PASS_HANDOFF,
                        WerewolfPhase.NIGHT_PASS_TURN -> if (isMorning) {
                            "Final Check $currentPassNumber of $totalPlayers"
                        } else {
                            "Pass $currentPassNumber of $totalPlayers · Blind Night Circle"
                        }
                        else -> "Blind Pass-Around Night"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkMutedInk
                    )
                }

                VoiceHostStatusBadge(
                    engineState = roundState.voiceEngineState,
                    isMuted = roundState.isMuted
                )

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onuw_night_mute_button")
                ) {
                    Icon(
                        imageVector = if (roundState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (roundState.isMuted) "Unmute announcer" else "Mute announcer",
                        tint = if (roundState.isMuted) DarkMutedInk else DarkLavenderPrimary
                    )
                }
            }

            when (roundState.phase) {
                WerewolfPhase.NIGHT_INTRO_PAUSE,
                WerewolfPhase.NIGHT_MORNING_INTRO,
                WerewolfPhase.NIGHT_DAWN_PAUSE -> {
                    NightCuePauseContent(
                        phase = roundState.phase,
                        caption = roundState.activeCueCaption,
                        isSpeaking = roundState.isSpeakingCue,
                        pauseRemaining = roundState.cuePauseRemainingSeconds,
                        voiceNotice = roundState.voiceNotice,
                        onSkipCuePause = onSkipCuePause,
                        modifier = Modifier.weight(1f)
                    )
                }

                WerewolfPhase.NIGHT_PASS_HANDOFF -> {
                    val activePlayer = roundState.currentNightPlayer
                    if (activePlayer != null) {
                        NightPassHandoffContent(
                            player = activePlayer,
                            passNumber = currentPassNumber,
                            totalPlayers = totalPlayers,
                            isMorningCheck = isMorning,
                            resetKey = "${roundState.nightStage}-${roundState.nightPassPlayerIndex}-${activePlayer.id}",
                            onUnlocked = onOpenNightTurn,
                            onSkipPlayer = onSkipNightTurnPlayer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                WerewolfPhase.NIGHT_PASS_TURN -> {
                    val activePlayer = roundState.currentNightPlayer
                    if (activePlayer != null) {
                        NightPassTurnContent(
                            player = activePlayer,
                            roundState = roundState,
                            isMorningCheck = isMorning,
                            passNumber = currentPassNumber,
                            totalPlayers = totalPlayers,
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
                            onConfirmTurnAndPass = onConfirmTurnAndPass,
                            onSkipPlayer = onSkipNightTurnPlayer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun VoiceHostStatusBadge(
    engineState: VoiceHostEngineState,
    isMuted: Boolean
) {
    val label = when {
        isMuted -> "Muted"
        engineState == VoiceHostEngineState.GEMINI_CHARON -> "Charon"
        engineState == VoiceHostEngineState.SYNTHESIZING_CHARON -> "Charon..."
        else -> "Male Voice"
    }
    val (bg, fg) = when {
        isMuted -> DarkSurfaceElevated to DarkMutedInk
        engineState == VoiceHostEngineState.SYSTEM_MALE_FALLBACK -> DarkMintContainer to DarkSageMint
        else -> DarkLavenderContainer to DarkLavenderPrimary
    }
    PastelPill(
        text = label,
        containerColor = bg,
        contentColor = fg
    )
}

@Composable
private fun NightCuePauseContent(
    phase: WerewolfPhase,
    caption: String,
    isSpeaking: Boolean,
    pauseRemaining: Int,
    voiceNotice: String?,
    onSkipCuePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when (phase) {
        WerewolfPhase.NIGHT_INTRO_PAUSE -> "Night Falls on the Village"
        WerewolfPhase.NIGHT_MORNING_INTRO -> "Night Swaps Complete"
        WerewolfPhase.NIGHT_DAWN_PAUSE -> "Dawn Approaches"
        else -> "Listen Carefully"
    }
    val iconVector = if (phase == WerewolfPhase.NIGHT_DAWN_PAUSE) {
        Icons.Rounded.WbSunny
    } else {
        Icons.Rounded.NightsStay
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(DarkLavenderContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = DarkLavenderPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }

            PastelPill(
                text = if (isSpeaking) "Charon speaking..." else "Pause before next step",
                containerColor = DarkSurfaceElevated,
                contentColor = if (isSpeaking) DarkLavenderPrimary else DarkSageMint
            )

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DarkInkText,
                textAlign = TextAlign.Center
            )

            Text(
                text = caption,
                style = MaterialTheme.typography.bodyLarge,
                color = DarkMutedInk,
                textAlign = TextAlign.Center
            )

            if (!voiceNotice.isNullOrBlank()) {
                PastelPill(
                    text = voiceNotice,
                    containerColor = DarkSurfaceElevated,
                    contentColor = DarkMutedInk
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = CircleShape,
                color = DarkSurfaceElevated,
                border = BorderStroke(2.dp, DarkLavenderPrimary),
                modifier = Modifier.size(104.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isSpeaking) "..." else pauseRemaining.coerceAtLeast(0).toString(),
                        fontSize = if (isSpeaking) 30.sp else 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkLavenderPrimary
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onSkipCuePause,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onuw_skip_cue_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DarkOutline)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = DarkInkText
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Continue Now",
                style = MaterialTheme.typography.titleMedium,
                color = DarkInkText
            )
        }
    }
}

@Composable
private fun NightPassHandoffContent(
    player: WerewolfPlayer,
    passNumber: Int,
    totalPlayers: Int,
    isMorningCheck: Boolean,
    resetKey: String,
    onUnlocked: () -> Unit,
    onSkipPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PastelPill(
            text = if (isMorningCheck) {
                "Morning Check $passNumber of $totalPlayers"
            } else {
                "Night Turn $passNumber of $totalPlayers"
            },
            containerColor = DarkLavenderContainer,
            contentColor = DarkLavenderPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = player.name,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = DarkInkText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isMorningCheck) {
                "Everyone completes a quick Morning Check before dawn so nobody knows who the Insomniac is."
            } else {
                "Hold to unlock privately. Every player completes a brief interaction so nobody hears who has a Night power."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = DarkMutedInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onSkipPlayer,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("onuw_night_skip_handoff_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = DarkMutedInk,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Skip Player (This Round)", color = DarkMutedInk)
        }
        Spacer(modifier = Modifier.height(10.dp))
        HoldToUnlockCard(
            resetKey = resetKey,
            title = if (isMorningCheck) "Press & Hold for Morning Check" else "Press & Hold to Begin Night Turn",
            subtitle = "Confirm you are ${player.name} so nobody else peeks",
            onUnlocked = onUnlocked,
            icon = Icons.Rounded.TouchApp,
            testTag = "onuw_night_hold_unlock_card",
            containerColor = DarkSurface,
            borderColor = DarkOutline,
            pressingBorderColor = DarkLavenderPrimary,
            badgeContainerColor = DarkLavenderContainer,
            badgeContentColor = DarkLavenderPrimary,
            titleColor = DarkInkText,
            subtitleColor = DarkMutedInk,
            progressColor = DarkLavenderPrimary,
            progressTrackColor = DarkSurfaceElevated
        )
    }
}

@Composable
private fun NightPassTurnContent(
    player: WerewolfPlayer,
    roundState: OneNightWerewolfRoundState,
    isMorningCheck: Boolean,
    passNumber: Int,
    totalPlayers: Int,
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
    onConfirmTurnAndPass: () -> Unit,
    onSkipPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLastPlayer = passNumber >= totalPlayers
    val footerLabel = when {
        isMorningCheck && isLastPlayer -> "Finish Morning Checks"
        isMorningCheck -> "Confirm Dawn & Pass"
        isLastPlayer -> "Finish Night Pass"
        else -> "Hide & Pass Device"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onSkipPlayer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onuw_night_skip_turn_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = DarkMutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip Player (This Round)", color = DarkMutedInk)
                    }
                }
            }
            item {
                if (isMorningCheck) {
                    MorningTurnHeaderCard(playerName = player.name)
                } else {
                    NightTurnRoleHeaderCard(
                        playerName = player.name,
                        role = player.initialRole
                    )
                }
            }

            item {
                if (isMorningCheck) {
                    MorningCheckBodyCard(player = player)
                } else {
                    NightPassInteractiveCard(
                        player = player,
                        roundState = roundState,
                        onToggleDecoySeal = onToggleDecoySeal,
                        onLoneWolfPeekCenter = onLoneWolfPeekCenter,
                        onSeerInspectPlayer = onSeerInspectPlayer,
                        onSeerInspectCenter = onSeerInspectCenter,
                        onRobberSwapPlayer = onRobberSwapPlayer,
                        onRobberSkipSwap = onRobberSkipSwap,
                        onTroublemakerTogglePlayer = onTroublemakerTogglePlayer,
                        onTroublemakerConfirmSwap = onTroublemakerConfirmSwap,
                        onTroublemakerSkipSwap = onTroublemakerSkipSwap,
                        onDrunkSwapCenter = onDrunkSwapCenter
                    )
                }
            }
        }

        Surface(
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onConfirmTurnAndPass,
                    enabled = roundState.isCurrentNightTurnCompleted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onuw_night_confirm_pass_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkLavenderPrimary,
                        contentColor = DarkCanvas,
                        disabledContainerColor = DarkSurfaceElevated,
                        disabledContentColor = DarkMutedInk
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = footerLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun NightTurnRoleHeaderCard(
    playerName: String,
    role: WerewolfRole
) {
    val (teamBg, teamFg) = nightTeamColors(role.team)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkInkText,
                    modifier = Modifier.weight(1f)
                )
                PastelPill(
                    text = role.team.label,
                    containerColor = teamBg,
                    contentColor = teamFg
                )
            }
            Text(
                text = role.displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DarkLavenderPrimary
            )
            Text(
                text = role.nightPrompt,
                style = MaterialTheme.typography.bodyMedium,
                color = DarkMutedInk
            )
        }
    }
}

@Composable
private fun MorningTurnHeaderCard(playerName: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkInkText,
                    modifier = Modifier.weight(1f)
                )
                PastelPill(
                    text = "Morning Check",
                    containerColor = DarkMintContainer,
                    contentColor = DarkSageMint
                )
            }
            Text(
                text = "Final Dawn Check",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DarkSageMint
            )
            Text(
                text = "All night swaps are locked in. Tap Confirm Dawn when ready to pass.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkMutedInk
            )
        }
    }
}

@Composable
private fun MorningCheckBodyCard(player: WerewolfPlayer) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (player.initialRole == WerewolfRole.INSOMNIAC) {
                val stayedSame = player.currentRole == WerewolfRole.INSOMNIAC
                Text(
                    text = "${player.name}, inspect your final card:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkInkText
                )
                NightRevealedCardBox(
                    headline = if (stayedSame) "Unchanged — Still Insomniac" else "Swapped Overnight! Your Final Role",
                    role = player.currentRole
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DarkLavenderContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = DarkLavenderPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quiet Sleep",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                        Text(
                            text = "You slept soundly through the night. Tap Confirm Dawn below to pass cleanly to the next player.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkMutedInk
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NightPassInteractiveCard(
    player: WerewolfPlayer,
    roundState: OneNightWerewolfRoundState,
    onToggleDecoySeal: (Int) -> Unit,
    onLoneWolfPeekCenter: (Int) -> Unit,
    onSeerInspectPlayer: (String) -> Unit,
    onSeerInspectCenter: (Int) -> Unit,
    onRobberSwapPlayer: (String) -> Unit,
    onRobberSkipSwap: () -> Unit,
    onTroublemakerTogglePlayer: (String) -> Unit,
    onTroublemakerConfirmSwap: () -> Unit,
    onTroublemakerSkipSwap: () -> Unit,
    onDrunkSwapCenter: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (player.initialRole) {
                WerewolfRole.WEREWOLF -> {
                    val partnerWolves = roundState.players.filter {
                        it.initialRole == WerewolfRole.WEREWOLF && it.id != player.id
                    }
                    if (partnerWolves.isNotEmpty()) {
                        Text(
                            text = "Your Fellow Werewolf Partner(s):",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            partnerWolves.forEach { wolf ->
                                PastelPill(
                                    text = wolf.name,
                                    containerColor = DarkBlushContainer,
                                    contentColor = DarkApricotCoral
                                )
                            }
                        }
                        Text(
                            text = "Remember your pack, then tap Hide & Pass Device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkMutedInk
                        )
                    } else {
                        Text(
                            text = "Lone Wolf Bonus",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                        Text(
                            text = "No other player started as a Werewolf. Tap 1 Center card to peek before passing:",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkMutedInk
                        )
                        NightCenterCardRow(
                            revealedIndices = roundState.loneWolfCenterIndex?.let { setOf(it) } ?: emptySet(),
                            centerCards = roundState.centerCards,
                            enabled = roundState.loneWolfCenterIndex == null,
                            onSelectCenter = onLoneWolfPeekCenter,
                            testTagPrefix = "onuw_wolf_center"
                        )
                    }
                }

                WerewolfRole.MINION -> {
                    val playerWolves = roundState.players.filter { it.initialRole == WerewolfRole.WEREWOLF }
                    Text(
                        text = "Werewolf Identities:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkInkText
                    )
                    if (playerWolves.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DarkSurfaceElevated,
                            border = BorderStroke(1.dp, DarkOutline)
                        ) {
                            Text(
                                text = "No players hold a Werewolf card — all Werewolves are in the Center! Protect yourself and misdirect the Village.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkInkText,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            playerWolves.forEach { wolf ->
                                PastelPill(
                                    text = wolf.name,
                                    containerColor = DarkBlushContainer,
                                    contentColor = DarkApricotCoral
                                )
                            }
                        }
                        Text(
                            text = "Help these Werewolves escape elimination! (They do not know you are the Minion.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkMutedInk
                        )
                    }
                }

                WerewolfRole.SEER -> {
                    val pickedPlayer = roundState.players.firstOrNull { it.id == roundState.seerRevealedPlayerId }
                    val pickedCenters = roundState.seerRevealedCenterIndices

                    Text(
                        text = "Choose ONE Seer Vision:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkInkText
                    )

                    if (pickedPlayer != null) {
                        NightRevealedCardBox(
                            headline = "${pickedPlayer.name}'s Card",
                            role = pickedPlayer.initialRole
                        )
                    } else {
                        Text(
                            text = "Option A · View 1 Player's Card",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkLavenderPrimary
                        )
                        val playerButtonsEnabled = pickedCenters.isEmpty()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            roundState.players
                                .filter { it.id != player.id }
                                .forEach { target ->
                                    OutlinedButton(
                                        onClick = { onSeerInspectPlayer(target.id) },
                                        enabled = playerButtonsEnabled,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, DarkOutline),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("onuw_seer_player_${target.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = if (playerButtonsEnabled) DarkInkText else DarkMutedInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = target.name,
                                            color = if (playerButtonsEnabled) DarkInkText else DarkMutedInk
                                        )
                                    }
                                }
                        }
                    }

                    Text(
                        text = "Option B · View 2 Center Cards (${pickedCenters.size}/2)",
                        style = MaterialTheme.typography.labelLarge,
                        color = DarkSageMint
                    )
                    NightCenterCardRow(
                        revealedIndices = pickedCenters.toSet(),
                        centerCards = roundState.centerCards,
                        enabled = pickedPlayer == null && pickedCenters.size < 2,
                        onSelectCenter = onSeerInspectCenter,
                        testTagPrefix = "onuw_seer_center"
                    )
                }

                WerewolfRole.ROBBER -> {
                    val target = roundState.players.firstOrNull { it.id == roundState.robberTargetPlayerId }
                    when {
                        target != null && roundState.robberNewRole != null -> {
                            Text(
                                text = "You will swap with ${target.name}!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkInkText
                            )
                            NightRevealedCardBox(
                                headline = "Your New Role",
                                role = roundState.robberNewRole
                            )
                        }
                        roundState.robberSkippedSwap -> {
                            NightConfirmationBox(
                                message = "You chose not to swap. You remain the Robber tonight."
                            )
                        }
                        else -> {
                            Text(
                                text = "Tap 1 player to swap cards with them and view your new role (or skip to stay Robber):",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkMutedInk
                            )
                            OutlinedButton(
                                onClick = onRobberSkipSwap,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DarkOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("onuw_robber_skip_button")
                            ) {
                                Text("Skip Swap (Keep Robber)", color = DarkMutedInk)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                roundState.players
                                    .filter { it.id != player.id }
                                    .forEach { candidate ->
                                        Button(
                                            onClick = { onRobberSwapPlayer(candidate.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DarkLavenderContainer,
                                                contentColor = DarkInkText
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("onuw_robber_player_${candidate.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(candidate.name)
                                        }
                                    }
                            }
                        }
                    }
                }

                WerewolfRole.TROUBLEMAKER -> {
                    when {
                        roundState.troublemakerConfirmed -> {
                            val swappedNames = roundState.troublemakerSelectedIds.mapNotNull { id ->
                                roundState.players.firstOrNull { it.id == id }?.name
                            }
                            NightConfirmationBox(
                                message = "Queued blind swap between ${swappedNames.joinToString(" & ")} in canonical Night order!"
                            )
                        }
                        roundState.troublemakerSkippedSwap -> {
                            NightConfirmationBox(
                                message = "You skipped your swap — no players were swapped."
                            )
                        }
                        else -> {
                            Text(
                                text = "Select 2 other players, then tap Confirm Swap (${roundState.troublemakerSelectedIds.size}/2), or skip:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkMutedInk
                            )
                            OutlinedButton(
                                onClick = onTroublemakerSkipSwap,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DarkOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("onuw_tm_skip_button")
                            ) {
                                Text("Skip Swap", color = DarkMutedInk)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                roundState.players
                                    .filter { it.id != player.id }
                                    .forEach { candidate ->
                                        val isSelected = candidate.id in roundState.troublemakerSelectedIds
                                        Button(
                                            onClick = { onTroublemakerTogglePlayer(candidate.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSelected) DarkLavenderPrimary else DarkSurfaceElevated,
                                                contentColor = if (isSelected) DarkCanvas else DarkInkText
                                            ),
                                            border = BorderStroke(1.dp, if (isSelected) DarkLavenderPrimary else DarkOutline),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("onuw_tm_player_${candidate.id}")
                                        ) {
                                            Text(candidate.name, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                            }
                            Button(
                                onClick = onTroublemakerConfirmSwap,
                                enabled = roundState.troublemakerSelectedIds.size == 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("onuw_tm_confirm_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DarkSageMint,
                                    contentColor = DarkCanvas
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Confirm Silent Swap", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                WerewolfRole.DRUNK -> {
                    if (roundState.drunkSwappedCenterIndex != null) {
                        NightConfirmationBox(
                            message = "Queued blind swap with Center ${roundState.drunkSwappedCenterIndex + 1} (happens last after Robber & Troublemaker)!"
                        )
                    } else {
                        Text(
                            text = "Tap 1 Center card to blindly swap your card with it:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkMutedInk
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (0..2).forEach { idx ->
                                Button(
                                    onClick = { onDrunkSwapCenter(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .testTag("onuw_drunk_center_$idx"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DarkSurfaceElevated,
                                        contentColor = DarkInkText
                                    ),
                                    border = BorderStroke(1.dp, DarkOutline)
                                ) {
                                    Text(
                                        text = "Center ${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                WerewolfRole.INSOMNIAC,
                WerewolfRole.VILLAGER,
                WerewolfRole.TANNER,
                WerewolfRole.HUNTER -> {
                    NightWatchDecoyCard(
                        isInsomniac = player.initialRole == WerewolfRole.INSOMNIAC,
                        tappedIndices = roundState.decoyTappedIndices,
                        onToggleSeal = onToggleDecoySeal
                    )
                }
            }
        }
    }
}

@Composable
private fun NightWatchDecoyCard(
    isInsomniac: Boolean,
    tappedIndices: List<Int>,
    onToggleSeal: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = DarkLavenderPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Night Watch Decoy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkInkText
                )
            }
            PastelPill(
                text = "${tappedIndices.size} / 2 seals",
                containerColor = if (tappedIndices.size >= 2) DarkMintContainer else DarkLavenderContainer,
                contentColor = if (tappedIndices.size >= 2) DarkSageMint else DarkLavenderPrimary
            )
        }

        Text(
            text = if (isInsomniac) {
                "Tap any 2 of the 3 Dream Seals below to blend in during Pass 1. You will check your final role during Morning Check right before dawn!"
            } else {
                "Tap any 2 of the 3 Dream Seals below so your turn feels identical to active Night roles."
            },
            style = MaterialTheme.typography.bodySmall,
            color = DarkMutedInk
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (0..2).forEach { idx ->
                val isSelected = idx in tappedIndices
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) DarkMintContainer else DarkSurfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) DarkSageMint else DarkOutline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(82.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleSeal(idx) }
                        .testTag("onuw_decoy_seal_$idx")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = if (isSelected) DarkSageMint else DarkLavenderPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Seal ${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NightConfirmationBox(message: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkMintContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = DarkSageMint
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DarkInkText
            )
        }
    }
}

@Composable
private fun NightCenterCardRow(
    revealedIndices: Set<Int>,
    centerCards: List<WerewolfRole>,
    enabled: Boolean,
    onSelectCenter: (Int) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        centerCards.forEachIndexed { idx, role ->
            val isRevealed = idx in revealedIndices
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isRevealed) DarkLavenderContainer else DarkSurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isRevealed) DarkLavenderPrimary else DarkOutline
                ),
                modifier = Modifier.weight(1f)
            ) {
                if (isRevealed) {
                    val (bg, fg) = nightTeamColors(role.team)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Center ${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkMutedInk
                        )
                        Text(
                            text = role.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText,
                            textAlign = TextAlign.Center
                        )
                        PastelPill(
                            text = role.team.label.removeSuffix(" Team"),
                            containerColor = bg,
                            contentColor = fg
                        )
                    }
                } else {
                    Button(
                        onClick = { onSelectCenter(idx) },
                        enabled = enabled,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurfaceElevated,
                            contentColor = DarkInkText,
                            disabledContainerColor = DarkSurfaceElevated.copy(alpha = 0.5f),
                            disabledContentColor = DarkMutedInk
                        ),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .testTag("${testTagPrefix}_$idx")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Center ${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NightRevealedCardBox(
    headline: String,
    role: WerewolfRole
) {
    val (bg, fg) = nightTeamColors(role.team)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.5.dp, DarkLavenderPrimary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.labelLarge,
                color = DarkMutedInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = role.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = DarkInkText
                )
                PastelPill(
                    text = role.team.label,
                    containerColor = bg,
                    contentColor = fg
                )
            }
            Text(
                text = role.summary,
                style = MaterialTheme.typography.bodySmall,
                color = DarkMutedInk
            )
        }
    }
}

private fun nightTeamColors(team: WerewolfTeam) = when (team) {
    WerewolfTeam.EVIL -> DarkBlushContainer to DarkApricotCoral
    WerewolfTeam.VILLAGE -> DarkMintContainer to DarkSageMint
    WerewolfTeam.INDEPENDENT -> DarkLavenderContainer to DarkLavenderPrimary
}
