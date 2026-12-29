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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MafiaFaction
import com.example.data.model.MafiaPlayer
import com.example.data.model.MafiaRole
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.MafiaHowToPlaySheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.MafiaRoundState
import kotlinx.coroutines.delay

private const val MAFIA_HOLD_TO_REVEAL_MS = 260

@Composable
fun MafiaPassRosterScreen(
    roundState: MafiaRoundState,
    onSelectPlayer: (String) -> Unit,
    onSkipPlayer: (String) -> Unit,
    onProceedToModeratorHandoff: () -> Unit,
    onConfirmExitRound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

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

    val checkedCount = roundState.players.count { it.hasViewedRole || it.id in roundState.skippedRevealPlayerIds }
    val totalCount = roundState.players.size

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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pass_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap your name, then press & hold to learn your Mafia role.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mafia_pass_help_button")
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PastelPill(
                    text = "$checkedCount / $totalCount checked",
                    containerColor = if (roundState.allPlayersViewed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (roundState.allPlayersViewed) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                PastelPill(
                    text = if (roundState.moderatorName.isNotBlank()) {
                        "Mod: ${roundState.moderatorName}"
                    } else {
                        "Moderator Guided"
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(roundState.players, key = { it.id }) { player ->
                    val isChecked = player.hasViewedRole
                    val isSkipped = player.id in roundState.skippedRevealPlayerIds && !isChecked
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isSkipped -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            isChecked -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isSkipped -> MaterialTheme.colorScheme.outlineVariant
                                isChecked -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectPlayer(player.id) }
                            .testTag("mafia_pass_player_${player.circleIndex}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleOrderBadge(
                                number = player.circleIndex + 1,
                                containerColor = when {
                                    isSkipped -> MaterialTheme.colorScheme.surfaceVariant
                                    isChecked -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when {
                                    isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isChecked -> MaterialTheme.colorScheme.onSecondary
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSkipped) {
                                        PastelPill(
                                            text = "Skipped",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                                Text(
                                    text = when {
                                        isSkipped -> "Skipped this reveal · tap to peek instead"
                                        isChecked -> "Role checked · tap to peek again"
                                        else -> "Tap, then press & hold to reveal"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Checked",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp)
                                )
                            } else if (isSkipped) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Skipped",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp)
                                )
                            } else {
                                TextButton(
                                    onClick = { onSkipPlayer(player.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mafia_pass_skip_player_${player.circleIndex}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Skip ${player.name} this round",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Skip")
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
                        onClick = onProceedToModeratorHandoff,
                        enabled = roundState.allPlayersViewed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("mafia_hand_to_mod_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = if (roundState.allPlayersViewed) {
                                "Hand Phone to Moderator"
                            } else {
                                "Waiting on ${totalCount - checkedCount} player(s)..."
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
fun MafiaHoldRevealScreen(
    player: MafiaPlayer,
    teammates: List<MafiaPlayer>,
    onDoneAndPass: () -> Unit,
    onSkipPlayer: () -> Unit,
    onBackWithoutDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressing by remember(player.id) { mutableStateOf(false) }
    var isRevealed by remember(player.id) { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isPressing, isRevealed) {
        if (isPressing && !isRevealed) {
            delay(MAFIA_HOLD_TO_REVEAL_MS.toLong())
            isRevealed = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BackHandler {
        isPressing = false
        onBackWithoutDone()
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !isRevealed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mafia_hold_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = when {
            isRevealed -> 1f
            isPressing -> 1f
            else -> 0f
        },
        animationSpec = tween(
            durationMillis = if (isPressing && !isRevealed) MAFIA_HOLD_TO_REVEAL_MS else 120,
            easing = LinearEasing
        ),
        label = "mafia_hold_progress"
    )

    val revealedSurfaceColor = when {
        !isRevealed -> MaterialTheme.colorScheme.surface
        player.role.faction == MafiaFaction.MAFIA -> MaterialTheme.colorScheme.tertiaryContainer
        player.role.faction == MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }

    val revealedBorderColor = when {
        !isRevealed && isPressing -> MaterialTheme.colorScheme.primary
        !isRevealed -> MaterialTheme.colorScheme.outlineVariant
        player.role.faction == MafiaFaction.MAFIA -> MaterialTheme.colorScheme.tertiary
        player.role.faction == MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        isPressing = false
                        onBackWithoutDone()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to player list"
                    )
                }
                PastelPill(
                    text = "Seat #${player.circleIndex + 1}",
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Hand device to",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        isPressing = false
                        onSkipPlayer()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mafia_hold_reveal_skip_player_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Skip This Round")
                }
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 340.dp)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .pointerInput(player.id, isRevealed) {
                            if (!isRevealed) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isPressing = true
                                    waitForUpOrCancellation()
                                    isPressing = false
                                }
                            }
                        }
                        .testTag("mafia_hold_to_peek_card"),
                    shape = RoundedCornerShape(28.dp),
                    color = revealedSurfaceColor,
                    border = BorderStroke(if (isRevealed || isPressing) 2.dp else 1.dp, revealedBorderColor)
                ) {
                    AnimatedContent(
                        targetState = isRevealed,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "mafia_role_reveal"
                    ) { unlocked ->
                        if (!unlocked) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 340.dp)
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = stringResource(R.string.hold_to_peek),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.hold_release_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (isPressing || holdProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { holdProgress },
                                        modifier = Modifier
                                            .width(160.dp)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        } else {
                            MafiaRoleDetailCardContent(
                                role = player.role,
                                teammates = teammates
                            )
                        }
                    }
                }
            }

            if (!isRevealed) {
                Text(
                    text = "Press & hold the card above to unlock your role",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    isPressing = false
                    onDoneAndPass()
                },
                enabled = isRevealed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("mafia_done_pass_button"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = if (isRevealed) Icons.Rounded.Check else Icons.Rounded.Lock,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.hold_done_pass),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun MafiaRoleDetailCardContent(
    role: MafiaRole,
    teammates: List<MafiaPlayer>
) {
    val pillContainer = when (role.faction) {
        MafiaFaction.MAFIA -> MaterialTheme.colorScheme.tertiary
        MafiaFaction.TOWN -> MaterialTheme.colorScheme.secondary
        MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.primary
    }
    val pillContent = when (role.faction) {
        MafiaFaction.MAFIA -> MaterialTheme.colorScheme.onTertiary
        MafiaFaction.TOWN -> MaterialTheme.colorScheme.onSecondary
        MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.onPrimary
    }
    val contentTint = when (role.faction) {
        MafiaFaction.MAFIA -> MaterialTheme.colorScheme.onTertiaryContainer
        MafiaFaction.TOWN -> MaterialTheme.colorScheme.onSecondaryContainer
        MafiaFaction.NEUTRAL -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val icon = when (role) {
        MafiaRole.MAFIA, MafiaRole.GODFATHER -> Icons.Rounded.NightsStay
        MafiaRole.DOCTOR -> Icons.Rounded.Shield
        MafiaRole.DETECTIVE -> Icons.Rounded.Search
        MafiaRole.JESTER -> Icons.Rounded.TheaterComedy
        MafiaRole.MAYOR, MafiaRole.VILLAGER -> Icons.Rounded.Groups
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PastelPill(
            text = role.faction.label,
            containerColor = pillContainer,
            contentColor = pillContent
        )
        Spacer(modifier = Modifier.height(16.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = role.displayName,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = contentTint,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = role.shortTagline,
            style = MaterialTheme.typography.labelLarge,
            color = contentTint.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = role.roleDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = contentTint,
            textAlign = TextAlign.Center
        )

        if (teammates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, contentTint.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Your Mafia Teammate${if (teammates.size > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = teammates.joinToString(", ") {
                            if (it.role == MafiaRole.GODFATHER) "${it.name} (Godfather)" else it.name
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun MafiaModeratorHandoffScreen(
    roundState: MafiaRoundState,
    onBeginNightOne: () -> Unit,
    onConfirmExitRound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mafia_handoff_help_button")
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

            PastelCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    PastelPill(
                        text = "Privacy Gate",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (roundState.moderatorName.isNotBlank()) {
                            "Hand Phone to ${roundState.moderatorName}"
                        } else {
                            "Hand Phone to Moderator"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Everyone has checked their role. Only the Moderator should see the screen from here on.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onBeginNightOne,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("mafia_begin_night_1_button"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(imageVector = Icons.Rounded.NightsStay, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "I'm the Moderator — Start Night 1",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
