package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameStingKind
import com.example.audio.PinkCowSoundPreferences
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.audio.RoomChimeType
import com.example.audio.determineRoomChimeType
import com.example.data.model.ACT_YOUR_AGE_HAND_SIZE
import com.example.data.model.GameMode
import com.example.data.room.QrCodeBitmapGenerator
import com.example.data.room.RoomConnectionStatus
import com.example.data.room.RoomGameType
import com.example.data.room.RoomStateProjection
import com.example.data.room.buildGuestInviteUrl
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.RoomRelaySettingsDialog
import com.example.ui.viewmodel.RoomHostUiState
import com.example.ui.viewmodel.RoomHostViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomHostScreen(
    roomState: RoomStateProjection?,
    connectionStatus: RoomConnectionStatus,
    uiState: RoomHostUiState,
    viewModel: RoomHostViewModel,
    onExitRoomToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var showExitConfirm by remember { mutableStateOf(false) }
    var showQrModal by remember { mutableStateOf(false) }
    var showControlsModal by remember { mutableStateOf(false) }
    var showSwitchGameDialog by remember { mutableStateOf(false) }
    var showRelayDialog by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }
    var chimesEnabled by remember { mutableStateOf(RoomChimePreferences.isEnabled(context)) }
    var hapticsEnabled by remember { mutableStateOf(RoomChimePreferences.isHapticsEnabled(context)) }
    var mooEnabled by remember { mutableStateOf(PinkCowSoundPreferences.isMooEnabled(context)) }
    val chimePlayer = remember { RoomChimePlayer() }
    var previousRoomSnapshot by remember { mutableStateOf<RoomStateProjection?>(null) }

    DisposableEffect(Unit) {
        onDispose { chimePlayer.release() }
    }

    LaunchedEffect(roomState) {
        val prev = previousRoomSnapshot
        previousRoomSnapshot = roomState
        val chime = determineRoomChimeType(prev, roomState)
        val willPlayResultSting = when {
            roomState?.status != "PLAYING" -> false
            roomState.gameType == RoomGameType.IMPOSTER && roomState.imposter?.phase == "RESULTS" -> true
            roomState.gameType == RoomGameType.JUST_ONE && roomState.justOne?.phase == "GAME_OVER" -> true
            roomState.gameType == RoomGameType.ACT_YOUR_AGE && roomState.actYourAge?.phase == "GAME_OVER" -> true
            roomState.gameType == RoomGameType.HERD_MENTALITY && roomState.herdMentality?.phase == "GAME_OVER" -> true
            roomState.gameType == RoomGameType.BLANK_SLATE && roomState.blankSlate?.phase == "GAME_OVER" -> true
            else -> false
        }
        if (chime != null) {
            if (chimesEnabled && !(chime == RoomChimeType.ROUND_DONE && willPlayResultSting)) {
                chimePlayer.play(chime)
            }
            if (hapticsEnabled) chimePlayer.triggerHaptic(context, chime)
        }
    }

    BackHandler(enabled = roomState != null) {
        showExitConfirm = true
    }

    val inviteUrl = remember(roomState?.roomCode, uiState.relayUrl, uiState.guestBaseUrl) {
        roomState?.let {
            buildGuestInviteUrl(
                guestBaseUrl = uiState.guestBaseUrl,
                roomCode = it.roomCode,
                relayHttpUrl = uiState.relayUrl
            )
        }
    }
    val qrBitmap = remember(inviteUrl) {
        inviteUrl?.let { QrCodeBitmapGenerator.generateQrBitmap(it, 520) }
    }

    if (showExitConfirm) {
        EndRoundConfirmDialog(
            title = "End QR Room?",
            body = "Leaving will close the room for all connected guests.",
            onConfirmLeave = {
                showExitConfirm = false
                viewModel.endRoomAndLeave()
                onExitRoomToSetup()
            },
            onDismiss = { showExitConfirm = false }
        )
    }

    if (uiState.roomEndedNotice != null) {
        AlertDialog(
            onDismissRequest = {
                viewModel.leaveDisconnectedRoom()
                onExitRoomToSetup()
            },
            title = { Text("Room Closed") },
            text = { Text(uiState.roomEndedNotice) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.leaveDisconnectedRoom()
                        onExitRoomToSetup()
                    }
                ) {
                    Text("Back to Setup")
                }
            }
        )
    }

    if (showRelayDialog) {
        RoomRelaySettingsDialog(
            initialRelayUrl = uiState.relayUrl,
            initialGuestBaseUrl = uiState.guestBaseUrl,
            onSave = viewModel::saveRelayConfig,
            onDismiss = { showRelayDialog = false }
        )
    }

    if (showSwitchGameDialog && roomState != null) {
        val gameChoices = listOf(
            RoomGameType.IMPOSTER to "Imposter",
            RoomGameType.JUST_ONE to "Just One",
            RoomGameType.ACT_YOUR_AGE to "Act Your Age",
            RoomGameType.HERD_MENTALITY to "Herd Mentality",
            RoomGameType.BLANK_SLATE to "Blank Slate"
        )
        AlertDialog(
            onDismissRequest = { showSwitchGameDialog = false },
            title = { Text("Switch Game (Keep Circle)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Everyone stays seated in room ${roomState.roomCode}. Switching returns the room to the Lobby for the next game.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    gameChoices.forEach { (gameType, label) ->
                        val isCurrent = roomState.gameType == gameType
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    showSwitchGameDialog = false
                                    viewModel.switchGame(gameType)
                                }
                                .testTag("switch_game_option_${gameType.wireValue}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Current game",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwitchGameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showQrModal && roomState != null && inviteUrl != null) {
        AlertDialog(
            onDismissRequest = { showQrModal = false },
            title = { Text("Join Room ${roomState.roomCode}") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "QR code to join room ${roomState.roomCode}",
                                modifier = Modifier
                                    .size(220.dp)
                                    .padding(12.dp)
                            )
                        }
                    }
                    Text(
                        text = roomState.roomCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 6.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "Scan with any phone camera — zero app install needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(inviteUrl))
                                copiedBanner = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (copiedBanner) "Copied" else "Copy")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "Join my Party Games room ${roomState.roomCode}: $inviteUrl")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Room Invite"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrModal = false }) { Text("Done") }
            }
        )
    }

    if (showControlsModal && roomState != null) {
        AlertDialog(
            onDismissRequest = { showControlsModal = false },
            title = { Text("Host Room Controls") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Manage seated players or force-advance if someone's browser sleeps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    roomState.seats.forEach { seat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${seat.seatIndex + 1}. ${seat.playerName}" + if (seat.isHost) " (Host)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (!seat.isHost) {
                                TextButton(onClick = { viewModel.kickSeat(seat.playerId) }) {
                                    Text("Kick", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    val joState = roomState.justOne
                    if (roomState.gameType == RoomGameType.JUST_ONE && joState?.phase == "REVIEW_CLUES") {
                        Button(
                            onClick = {
                                showControlsModal = false
                                viewModel.joConfirmClues()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_host_force_confirm_clues_button")
                        ) {
                            Text("Force Reveal Clues to ${joState.guesserName}")
                        }
                    }
                    val hmState = roomState.herdMentality
                    if (roomState.gameType == RoomGameType.HERD_MENTALITY && hmState?.phase == "WRITE_ANSWERS") {
                        Button(
                            onClick = {
                                showControlsModal = false
                                viewModel.hmForceToReview()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_host_force_hm_review_button")
                        ) {
                            Text("Force Reveal Herd Answers")
                        }
                    }
                    val bsState = roomState.blankSlate
                    if (roomState.gameType == RoomGameType.BLANK_SLATE && bsState?.phase == "WRITE_ANSWERS") {
                        Button(
                            onClick = {
                                showControlsModal = false
                                viewModel.bsForceToReview()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_host_force_bs_review_button")
                        ) {
                            Text("Force Reveal Blank Slate Words")
                        }
                    }
                    val canSkipActivePrompt = when (roomState.gameType) {
                        RoomGameType.JUST_ONE -> joState?.phase in listOf("PICK_NUMBER", "WRITE_CLUES", "REVIEW_CLUES", "GUESS_WORD")
                        RoomGameType.IMPOSTER -> roomState.imposter?.phase in listOf("ROLE_VIEW", "DISCUSSION", "VOTING")
                        RoomGameType.HERD_MENTALITY -> hmState?.phase in listOf("WRITE_ANSWERS", "REVIEW_ANSWERS")
                        RoomGameType.BLANK_SLATE -> bsState?.phase in listOf("WRITE_ANSWERS", "REVIEW_ANSWERS")
                        RoomGameType.ACT_YOUR_AGE -> roomState.actYourAge?.phase in listOf("PICK_QUESTIONS", "QUESTION_READOUT", "SUBMIT_GUESSES")
                    }
                    if (canSkipActivePrompt) {
                        val skipLabel = when (roomState.gameType) {
                            RoomGameType.JUST_ONE -> "Skip to Next Word"
                            RoomGameType.IMPOSTER -> if (roomState.imposter?.phase != null && roomState.imposter.mode == "QUESTIONS") {
                                "Skip to Next Question"
                            } else {
                                "Skip to Next Word"
                            }
                            RoomGameType.HERD_MENTALITY -> "Skip to Next Question"
                            RoomGameType.BLANK_SLATE -> "Skip to Next Cue"
                            RoomGameType.ACT_YOUR_AGE -> "Redraw New Questions"
                        }
                        OutlinedButton(
                            onClick = {
                                showControlsModal = false
                                when (roomState.gameType) {
                                    RoomGameType.JUST_ONE -> viewModel.joSkipCard()
                                    RoomGameType.IMPOSTER -> viewModel.impSkipPrompt()
                                    RoomGameType.HERD_MENTALITY -> viewModel.hmSkipQuestion()
                                    RoomGameType.BLANK_SLATE -> viewModel.bsSkipCue()
                                    RoomGameType.ACT_YOUR_AGE -> viewModel.ayaSkipQuestion()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_controls_skip_prompt_button")
                        ) {
                            Text(skipLabel)
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Room Ready Chimes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Chime when everyone submits or your turn starts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = chimesEnabled,
                            onCheckedChange = { enabled ->
                                chimesEnabled = enabled
                                RoomChimePreferences.setEnabled(context, enabled)
                                if (enabled) {
                                    chimePlayer.play(RoomChimeType.ACTION_READY)
                                }
                            },
                            modifier = Modifier.testTag("room_host_sound_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vibration & Haptics",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Buzz gently on ready cues (works even when muted)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = { enabled ->
                                hapticsEnabled = enabled
                                RoomChimePreferences.setHapticsEnabled(context, enabled)
                                if (enabled) {
                                    chimePlayer.triggerHaptic(context, RoomChimeType.ACTION_READY)
                                }
                            },
                            modifier = Modifier.testTag("room_host_haptics_switch")
                        )
                    }
                    if (roomState.gameType == RoomGameType.HERD_MENTALITY) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pink Cow Moo Sounds",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Play moos when holding the Pink Cow",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = mooEnabled,
                                onCheckedChange = { enabled ->
                                    mooEnabled = enabled
                                    PinkCowSoundPreferences.setMooEnabled(context, enabled)
                                },
                                modifier = Modifier.testTag("room_host_moo_switch")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showControlsModal = false
                            showSwitchGameDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_controls_switch_game_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Switch Game (Keep Circle)")
                    }
                    OutlinedButton(
                        onClick = {
                            showControlsModal = false
                            showRelayDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Relay Settings")
                    }
                    Button(
                        onClick = {
                            showControlsModal = false
                            viewModel.endRoomAndLeave()
                            onExitRoomToSetup()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("End Room For Everyone")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showControlsModal = false }) { Text("Close") }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Slim Pinned Host Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (roomState == null) onExitRoomToSetup() else showExitConfirm = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("room_host_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave room")
                    }

                    val dotColor = when (connectionStatus) {
                        RoomConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.secondary
                        RoomConnectionStatus.CONNECTING,
                        RoomConnectionStatus.RECONNECTING -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val gameTitle = when (roomState?.gameType) {
                            RoomGameType.IMPOSTER -> "Imposter"
                            RoomGameType.ACT_YOUR_AGE -> "Act Your Age"
                            RoomGameType.HERD_MENTALITY -> "Herd Mentality"
                            RoomGameType.BLANK_SLATE -> "Blank Slate"
                            else -> "Just One"
                        }
                        Text(
                            text = if (roomState != null) "$gameTitle · ${roomState.roomCode}" else "Connecting Room…",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val onlineCount = roomState?.seats?.count { it.connected } ?: 0
                        val totalCount = roomState?.seats?.size ?: 0
                        Text(
                            text = when (connectionStatus) {
                                RoomConnectionStatus.CONNECTED -> "$onlineCount/$totalCount online"
                                RoomConnectionStatus.RECONNECTING -> "Reconnecting…"
                                RoomConnectionStatus.CONNECTING -> "Connecting…"
                                else -> "Disconnected"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (connectionStatus != RoomConnectionStatus.CONNECTED && roomState != null) {
                        IconButton(
                            onClick = viewModel::reconnectIfNeeded,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reconnect")
                        }
                    }
                    if (roomState != null) {
                        IconButton(
                            onClick = {
                                val next = !chimesEnabled
                                chimesEnabled = next
                                RoomChimePreferences.setEnabled(context, next)
                                if (next) {
                                    chimePlayer.play(RoomChimeType.ACTION_READY)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_host_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (chimesEnabled) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = if (chimesEnabled) "Mute room chimes" else "Enable room chimes",
                                tint = if (chimesEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                copiedBanner = false
                                showQrModal = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_host_qr_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "Show QR code")
                        }
                        IconButton(
                            onClick = { showControlsModal = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_host_controls_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Host controls")
                        }
                    }
                }
            }

            if (uiState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (roomState == null) {
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Opening Cloudflare QR Room…",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Waiting for room handshake.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (roomState.status == "LOBBY") {
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PastelPill(text = "Scan to Join · Zero Install")
                                if (qrBitmap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "QR code for room ${roomState.roomCode}",
                                            modifier = Modifier
                                                .size(220.dp)
                                                .padding(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = roomState.roomCode,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                inviteUrl?.let { url ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(url))
                                                copiedBanner = true
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("room_copy_invite_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (copiedBanner) "Copied!" else "Copy Link")
                                        }
                                        Button(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    putExtra(Intent.EXTRA_TEXT, "Join my Party Games room ${roomState.roomCode}: $url")
                                                    type = "text/plain"
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share Invite"))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("room_share_invite_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Host Name Editor
                    item {
                        var hostDraft by remember(roomState.myName) { mutableStateOf(roomState.myName) }
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Your Name in Circle (Host)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = hostDraft,
                                        onValueChange = { hostDraft = it },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("room_lobby_host_name_input")
                                    )
                                    Button(
                                        onClick = { viewModel.updateHostNameInLobby(hostDraft) },
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("room_lobby_host_name_save"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Update")
                                    }
                                }
                            }
                        }
                    }

                    // Seated Players & Circle Order
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Seated Circle (${roomState.seats.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Guests appear live as they join",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                roomState.seats.forEachIndexed { idx, seat ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircleOrderBadge(number = idx + 1)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = seat.playerName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = (if (seat.isHost) "Host · " else "") +
                                                        if (seat.connected) "Online" else "Reconnecting",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.reorderSeat(idx, idx - 1) },
                                                enabled = idx > 0,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                            }
                                            IconButton(
                                                onClick = { viewModel.reorderSeat(idx, idx + 1) },
                                                enabled = idx < roomState.seats.lastIndex,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                            }
                                            if (!seat.isHost) {
                                                IconButton(
                                                    onClick = { viewModel.kickSeat(seat.playerId) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${seat.playerName}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Imposter Lobby Quick Settings (so mode/count/timer can be adjusted or set after Switch Game)
                    val pendingDeck = uiState.pendingDeck
                    if (roomState.gameType == RoomGameType.IMPOSTER && pendingDeck != null) {
                        item {
                            PastelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Imposter Round Settings",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Mode",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = pendingDeck.imposterMode == GameMode.WORDS,
                                            onClick = {
                                                viewModel.updatePendingImposterConfig(
                                                    mode = GameMode.WORDS,
                                                    imposterCount = pendingDeck.imposterCount,
                                                    isRandomImposterCount = pendingDeck.isRandomImposterCount,
                                                    discussionSeconds = pendingDeck.imposterDiscussionSeconds
                                                )
                                            },
                                            label = { Text("Words") },
                                            modifier = Modifier.testTag("room_lobby_imp_mode_words")
                                        )
                                        FilterChip(
                                            selected = pendingDeck.imposterMode == GameMode.QUESTIONS,
                                            onClick = {
                                                viewModel.updatePendingImposterConfig(
                                                    mode = GameMode.QUESTIONS,
                                                    imposterCount = pendingDeck.imposterCount,
                                                    isRandomImposterCount = pendingDeck.isRandomImposterCount,
                                                    discussionSeconds = pendingDeck.imposterDiscussionSeconds
                                                )
                                            },
                                            label = { Text("Questions") },
                                            modifier = Modifier.testTag("room_lobby_imp_mode_questions")
                                        )
                                    }
                                    Text(
                                        text = "Imposters",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        (0..3).forEach { cnt ->
                                            FilterChip(
                                                selected = !pendingDeck.isRandomImposterCount && pendingDeck.imposterCount == cnt,
                                                onClick = {
                                                    viewModel.updatePendingImposterConfig(
                                                        mode = pendingDeck.imposterMode,
                                                        imposterCount = cnt,
                                                        isRandomImposterCount = false,
                                                        discussionSeconds = pendingDeck.imposterDiscussionSeconds
                                                    )
                                                },
                                                label = { Text(if (cnt == 0) "0 (Chaos)" else "$cnt") },
                                                modifier = Modifier.testTag("room_lobby_imp_count_$cnt")
                                            )
                                        }
                                        FilterChip(
                                            selected = pendingDeck.isRandomImposterCount,
                                            onClick = {
                                                viewModel.updatePendingImposterConfig(
                                                    mode = pendingDeck.imposterMode,
                                                    imposterCount = pendingDeck.imposterCount,
                                                    isRandomImposterCount = !pendingDeck.isRandomImposterCount,
                                                    discussionSeconds = pendingDeck.imposterDiscussionSeconds
                                                )
                                            },
                                            label = { Text("Random") },
                                            modifier = Modifier.testTag("room_lobby_imp_random")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (roomState.gameType == RoomGameType.ACT_YOUR_AGE && pendingDeck != null) {
                        item {
                            PastelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Act Your Age Rounds",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Choose how many full circle rounds (everyone acts once per round).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(1, 2, 3).forEach { count ->
                                            val label = when (count) {
                                                1 -> "1 Round (Quick)"
                                                2 -> "2 Rounds"
                                                else -> "3 Rounds (Classic)"
                                            }
                                            FilterChip(
                                                selected = pendingDeck.actYourAgeRotations == count,
                                                onClick = { viewModel.updatePendingActYourAgeRotations(count) },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("room_lobby_aya_rot_$count")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Switch Game in Lobby
                    item {
                        OutlinedButton(
                            onClick = { showSwitchGameDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_lobby_switch_game_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch Game (Keep ${roomState.seats.size} Seated)")
                        }
                    }
                } else {
                    val handlePlaySting: (GameStingKind) -> Unit = { kind ->
                        if (chimesEnabled) chimePlayer.playGameSting(kind)
                    }
                    item {
                        when {
                            roomState.gameType == RoomGameType.IMPOSTER && roomState.imposter != null -> {
                                RoomImposterContent(
                                    room = roomState,
                                    imp = roomState.imposter,
                                    unlockedSecretKey = uiState.unlockedSecretKey,
                                    onUnlockSecret = viewModel::unlockSecret,
                                    onLockSecret = viewModel::clearUnlockedSecret,
                                    onMarkReady = viewModel::impMarkReady,
                                    onSubmitAnswer = viewModel::impSubmitAnswer,
                                    onStartDiscussion = viewModel::impStartDiscussion,
                                    onRerollStarter = viewModel::impRerollStarter,
                                    onToggleMainQuestion = viewModel::impToggleMainQuestion,
                                    onStartVoting = viewModel::impStartVoting,
                                    onCastVote = viewModel::impCastVote,
                                    onLockResults = viewModel::impLockResults,
                                    onNextRound = viewModel::impNextRound,
                                    onSkipPrompt = viewModel::impSkipPrompt,
                                    onSkipPlayer = viewModel::impSkipPlayer,
                                    onPlayAgain = viewModel::playAgain,
                                    onSwitchGame = { showSwitchGameDialog = true },
                                    onEndRoom = {
                                        viewModel.endRoomAndLeave()
                                        onExitRoomToSetup()
                                    },
                                    onPlaySting = handlePlaySting
                                )
                            }
                            roomState.gameType == RoomGameType.JUST_ONE && roomState.justOne != null -> {
                                RoomJustOneContent(
                                    room = roomState,
                                    jo = roomState.justOne,
                                    unlockedSecretKey = uiState.unlockedSecretKey,
                                    onUnlockSecret = viewModel::unlockSecret,
                                    onLockSecret = viewModel::clearUnlockedSecret,
                                    onPickSlot = viewModel::joPickSlot,
                                    onSubmitClues = viewModel::joSubmitClues,
                                    onSkipWriter = viewModel::joSkipWriter,
                                    onSkipGuesser = viewModel::joSkipGuesser,
                                    onForceReview = viewModel::joForceToReview,
                                    onToggleClue = viewModel::joToggleClue,
                                    onConfirmClues = viewModel::joConfirmClues,
                                    onRecordOutcome = viewModel::joRecordOutcome,
                                    onNextCard = viewModel::joNextCard,
                                    onSkipCard = viewModel::joSkipCard,
                                    onPlayAgain = viewModel::playAgain,
                                    onSwitchGame = { showSwitchGameDialog = true },
                                    onEndRoom = {
                                        viewModel.endRoomAndLeave()
                                        onExitRoomToSetup()
                                    },
                                    onPlaySting = handlePlaySting
                                )
                            }
                            roomState.gameType == RoomGameType.ACT_YOUR_AGE && roomState.actYourAge != null -> {
                                RoomActYourAgeContent(
                                    room = roomState,
                                    aya = roomState.actYourAge,
                                    unlockedSecretKey = uiState.unlockedSecretKey,
                                    onUnlockSecret = viewModel::unlockSecret,
                                    onLockSecret = viewModel::clearUnlockedSecret,
                                    onSubmitQuestion = viewModel::ayaSubmitQuestion,
                                    onForceToReadout = viewModel::ayaForceToReadout,
                                    onToggleReadout = viewModel::ayaToggleReadout,
                                    onStartGuessing = viewModel::ayaStartGuessing,
                                    onSubmitGuess = viewModel::ayaSubmitGuess,
                                    onForceScoreTurn = viewModel::ayaForceScoreTurn,
                                    onOverrideGuess = viewModel::ayaOverrideGuess,
                                    onNextTurn = viewModel::ayaNextTurn,
                                    onSkipQuestion = viewModel::ayaSkipQuestion,
                                    onSkipActor = viewModel::ayaSkipActor,
                                    onSkipPlayer = viewModel::ayaSkipPlayer,
                                    onPlayAgain = viewModel::playAgain,
                                    onSwitchGame = { showSwitchGameDialog = true },
                                    onEndRoom = {
                                        viewModel.endRoomAndLeave()
                                        onExitRoomToSetup()
                                    },
                                    onPlaySting = handlePlaySting
                                )
                            }
                            roomState.gameType == RoomGameType.HERD_MENTALITY && roomState.herdMentality != null -> {
                                RoomHerdMentalityContent(
                                    room = roomState,
                                    hm = roomState.herdMentality,
                                    onSubmitAnswer = viewModel::hmSubmitAnswer,
                                    onForceToReview = viewModel::hmForceToReview,
                                    onMergeGroups = viewModel::hmMergeGroups,
                                    onSplitAnswer = viewModel::hmSplitAnswer,
                                    onConfirmRound = viewModel::hmConfirmRound,
                                    onNextRound = viewModel::hmNextRound,
                                    onSkipQuestion = viewModel::hmSkipQuestion,
                                    onSkipPlayer = viewModel::hmSkipPlayer,
                                    onPlayAgain = viewModel::playAgain,
                                    onSwitchGame = { showSwitchGameDialog = true },
                                    onEndRoom = {
                                        viewModel.endRoomAndLeave()
                                        onExitRoomToSetup()
                                    },
                                    externalMooEnabled = mooEnabled,
                                    onExternalMooEnabledChange = { mooEnabled = it },
                                    onPlaySting = handlePlaySting
                                )
                            }
                            roomState.gameType == RoomGameType.BLANK_SLATE && roomState.blankSlate != null -> {
                                RoomBlankSlateContent(
                                    room = roomState,
                                    bs = roomState.blankSlate,
                                    onSubmitAnswer = viewModel::bsSubmitAnswer,
                                    onForceToReview = viewModel::bsForceToReview,
                                    onMergeGroups = viewModel::bsMergeGroups,
                                    onSplitAnswer = viewModel::bsSplitAnswer,
                                    onConfirmRound = viewModel::bsConfirmRound,
                                    onNextRound = viewModel::bsNextRound,
                                    onSkipCue = viewModel::bsSkipCue,
                                    onSkipPlayer = viewModel::bsSkipPlayer,
                                    onPlayAgain = viewModel::playAgain,
                                    onSwitchGame = { showSwitchGameDialog = true },
                                    onEndRoom = {
                                        viewModel.endRoomAndLeave()
                                        onExitRoomToSetup()
                                    },
                                    onPlaySting = handlePlaySting
                                )
                            }
                        }
                    }
                }
            }

            if (roomState?.status == "LOBBY") {
                val deck = uiState.pendingDeck
                val needPlayers = (3 - roomState.seats.size).coerceAtLeast(0)
                val deckEnough = when (roomState.gameType) {
                    RoomGameType.IMPOSTER -> (deck?.imposterPrompts?.size ?: 0) >= 1
                    RoomGameType.JUST_ONE -> (deck?.justOneWords?.size ?: 0) >= 5
                    RoomGameType.ACT_YOUR_AGE -> (deck?.actYourAgeCards?.size ?: 0) >= roomState.seats.size * ACT_YOUR_AGE_HAND_SIZE
                    RoomGameType.HERD_MENTALITY -> (deck?.herdQuestions?.size ?: 0) >= 1
                    RoomGameType.BLANK_SLATE -> (deck?.blankSlateCues?.size ?: 0) >= 1
                }
                val canStart = needPlayers == 0 && deckEnough

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!canStart) {
                            Text(
                                text = when {
                                    needPlayers > 0 -> "Waiting for $needPlayers more player(s) to scan QR & join"
                                    else -> "Not enough cards/words loaded for ${roomState.seats.size} players"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = viewModel::startRoomGame,
                            enabled = canStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("room_lobby_start_button"),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Start Game (${roomState.seats.size} Players)")
                        }
                    }
                }
            }
        }
    }
}
