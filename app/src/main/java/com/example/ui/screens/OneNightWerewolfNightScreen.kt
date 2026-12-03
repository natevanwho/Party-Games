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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.WEREWOLF_NIGHT_BUFFER_SECONDS
import com.example.data.model.WerewolfPhase
import com.example.data.model.WerewolfPlayer
import com.example.data.model.WerewolfRole
import com.example.data.model.WerewolfTeam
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
    onLoneWolfPeekCenter: (Int) -> Unit,
    onSeerInspectPlayer: (String) -> Unit,
    onSeerInspectCenter: (Int) -> Unit,
    onRobberSwapPlayer: (String) -> Unit,
    onTroublemakerTogglePlayer: (String) -> Unit,
    onTroublemakerConfirmSwap: () -> Unit,
    onDrunkSwapCenter: (Int) -> Unit,
    onRequestLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                        text = "Night Phase",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkInkText
                    )
                    val totalSteps = roundState.nightQueue.size
                    val stepText = if (totalSteps > 0 && roundState.currentNightRole != null) {
                        "Role ${(roundState.currentNightQueueIndex + 1).coerceAtMost(totalSteps)} of $totalSteps"
                    } else {
                        "Everyone Close Your Eyes"
                    }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkMutedInk
                    )
                }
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

            if (roundState.phase == WerewolfPhase.NIGHT_BUFFER) {
                NightBufferContent(
                    message = roundState.nightBufferMessage,
                    countdown = roundState.nightCountdownSeconds,
                    modifier = Modifier.weight(1f)
                )
            } else {
                val activeRole = roundState.currentNightRole
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (activeRole != null) {
                        item {
                            NightRoleHeaderCard(
                                role = activeRole,
                                remainingSeconds = roundState.nightCountdownSeconds,
                                totalSeconds = roundState.nightActionTotalSeconds
                            )
                        }
                        item {
                            NightRoleInteractiveCard(
                                role = activeRole,
                                roundState = roundState,
                                onLoneWolfPeekCenter = onLoneWolfPeekCenter,
                                onSeerInspectPlayer = onSeerInspectPlayer,
                                onSeerInspectCenter = onSeerInspectCenter,
                                onRobberSwapPlayer = onRobberSwapPlayer,
                                onTroublemakerTogglePlayer = onTroublemakerTogglePlayer,
                                onTroublemakerConfirmSwap = onTroublemakerConfirmSwap,
                                onDrunkSwapCenter = onDrunkSwapCenter
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NightBufferContent(
    message: String,
    countdown: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(DarkLavenderContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = DarkLavenderPrimary,
                modifier = Modifier.size(46.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Night Phase — Everyone Close Your Eyes",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = DarkInkText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = DarkMutedInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))
        Surface(
            shape = CircleShape,
            color = DarkSurfaceElevated,
            border = BorderStroke(2.dp, DarkLavenderPrimary),
            modifier = Modifier.size(104.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = countdown.coerceIn(0, WEREWOLF_NIGHT_BUFFER_SECONDS).toString(),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkLavenderPrimary
                )
            }
        }
    }
}

@Composable
private fun NightRoleHeaderCard(
    role: WerewolfRole,
    remainingSeconds: Int,
    totalSeconds: Int
) {
    val progress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val (teamBg, teamFg) = nightTeamColors(role.team)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelPill(
                    text = role.team.label,
                    containerColor = teamBg,
                    contentColor = teamFg
                )
                PastelPill(
                    text = "${remainingSeconds}s left",
                    containerColor = DarkLavenderContainer,
                    contentColor = DarkInkText
                )
            }
            Text(
                text = "${role.displayName}, Wake Up",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DarkInkText
            )
            Text(
                text = role.nightPrompt,
                style = MaterialTheme.typography.bodyMedium,
                color = DarkMutedInk
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = DarkLavenderPrimary,
                trackColor = DarkSurfaceElevated
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NightRoleInteractiveCard(
    role: WerewolfRole,
    roundState: OneNightWerewolfRoundState,
    onLoneWolfPeekCenter: (Int) -> Unit,
    onSeerInspectPlayer: (String) -> Unit,
    onSeerInspectCenter: (Int) -> Unit,
    onRobberSwapPlayer: (String) -> Unit,
    onTroublemakerTogglePlayer: (String) -> Unit,
    onTroublemakerConfirmSwap: () -> Unit,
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
            when (role) {
                WerewolfRole.WEREWOLF -> {
                    val playerWolves = roundState.players.filter { it.initialRole == WerewolfRole.WEREWOLF }
                    when {
                        playerWolves.size >= 2 -> {
                            Text(
                                text = "Werewolves at the table:",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkInkText
                            )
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
                                text = "Acknowledge your partner(s) silently before the timer ends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkMutedInk
                            )
                        }
                        playerWolves.size == 1 -> {
                            Text(
                                text = "Lone Wolf Bonus (${playerWolves.first().name})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkInkText
                            )
                            Text(
                                text = "You are the only Werewolf among players. Tap 1 Center card to peek at it:",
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
                        else -> {
                            NightNoPlayerWaitingNote(
                                title = "Keep Eyes Closed",
                                subtitle = "Wait calmly for the countdown to finish."
                            )
                        }
                    }
                }

                WerewolfRole.MINION -> {
                    val minion = roundState.players.firstOrNull { it.initialRole == WerewolfRole.MINION }
                    if (minion == null) {
                        NightNoPlayerWaitingNote(
                            title = "Keep Eyes Closed",
                            subtitle = "Wait calmly for the countdown to finish."
                        )
                    } else {
                        val playerWolves = roundState.players.filter { it.initialRole == WerewolfRole.WEREWOLF }
                        Text(
                            text = "Werewolf Identities for ${minion.name}:",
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
                }

                WerewolfRole.SEER -> {
                    val seer = roundState.players.firstOrNull { it.initialRole == WerewolfRole.SEER }
                    val pickedPlayer = roundState.players.firstOrNull { it.id == roundState.seerRevealedPlayerId }
                    val pickedCenters = roundState.seerRevealedCenterIndices

                    Text(
                        text = if (seer != null) "${seer.name}, choose ONE action:" else "Seer Action:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkInkText
                    )

                    if (pickedPlayer != null) {
                        NightRevealedCardBox(
                            headline = "${pickedPlayer.name}'s Card",
                            role = pickedPlayer.currentRole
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
                                .filter { it.initialRole != WerewolfRole.SEER }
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
                    val robber = roundState.players.firstOrNull { it.initialRole == WerewolfRole.ROBBER }
                    val target = roundState.players.firstOrNull { it.id == roundState.robberTargetPlayerId }
                    if (target != null && roundState.robberNewRole != null) {
                        Text(
                            text = "You robbed ${target.name}!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                        NightRevealedCardBox(
                            headline = "Your New Role",
                            role = roundState.robberNewRole
                        )
                    } else {
                        Text(
                            text = "Tap 1 player to swap cards with them and view your new role (optional):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkMutedInk
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            roundState.players
                                .filter { it.id != robber?.id }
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

                WerewolfRole.TROUBLEMAKER -> {
                    val tm = roundState.players.firstOrNull { it.initialRole == WerewolfRole.TROUBLEMAKER }
                    if (roundState.troublemakerConfirmed) {
                        val swappedNames = roundState.troublemakerSelectedIds.mapNotNull { id ->
                            roundState.players.firstOrNull { it.id == id }?.name
                        }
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
                                    text = "Silently swapped ${swappedNames.joinToString(" & ")}'s cards without looking!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DarkInkText
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Select 2 other players, then tap Confirm Swap (${roundState.troublemakerSelectedIds.size}/2):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkMutedInk
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            roundState.players
                                .filter { it.id != tm?.id }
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

                WerewolfRole.DRUNK -> {
                    if (roundState.drunkSwappedCenterIndex != null) {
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
                                    text = "Swapped your card with Center ${roundState.drunkSwappedCenterIndex + 1} without looking!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DarkInkText
                                )
                            }
                        }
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

                WerewolfRole.INSOMNIAC -> {
                    val insomniac = roundState.players.firstOrNull { it.initialRole == WerewolfRole.INSOMNIAC }
                    if (insomniac == null) {
                        NightNoPlayerWaitingNote(
                            title = "Keep Eyes Closed",
                            subtitle = "Wait calmly for the countdown to finish."
                        )
                    } else {
                        val stayedSame = insomniac.currentRole == WerewolfRole.INSOMNIAC
                        Text(
                            text = "${insomniac.name}, check your final role card:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkInkText
                        )
                        NightRevealedCardBox(
                            headline = if (stayedSame) "Unchanged — Still Insomniac" else "Swapped! Your Current Role",
                            role = insomniac.currentRole
                        )
                    }
                }

                else -> Unit
            }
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

@Composable
private fun NightNoPlayerWaitingNote(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkInkText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkMutedInk,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun nightTeamColors(team: WerewolfTeam) = when (team) {
    WerewolfTeam.EVIL -> DarkBlushContainer to DarkApricotCoral
    WerewolfTeam.VILLAGE -> DarkMintContainer to DarkSageMint
    WerewolfTeam.INDEPENDENT -> DarkLavenderContainer to DarkLavenderPrimary
}
