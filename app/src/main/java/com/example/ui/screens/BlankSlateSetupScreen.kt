package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.model.BLANK_SLATE_MIN_PLAYERS
import com.example.data.model.ContentPack
import com.example.ui.components.BlankSlateGameBadge
import com.example.ui.components.BlankSlateHowToPlaySheet
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.OwnDeviceHostSetupCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.PlayStyleSelectorCard
import com.example.ui.components.QuickAddRecentPlayersSection
import com.example.ui.components.RoomRelaySettingsDialog
import com.example.ui.viewmodel.BlankSlateSetupUiState

@Composable
fun BlankSlateSetupScreen(
    setupState: BlankSlateSetupUiState,
    blankSlatePacks: List<ContentPack>,
    recentPlayers: List<String>,
    onNameInputChange: (String) -> Unit,
    onAddPlayerFromInput: () -> Unit,
    onAddQuickPlayer: (String) -> Unit,
    onRemoveRecentPlayer: (String) -> Unit,
    onClearRecentPlayers: () -> Unit,
    onUseRecentCircle: () -> Unit,
    onRemovePlayerAt: (Int) -> Unit,
    onMovePlayerUp: (Int) -> Unit,
    onMovePlayerDown: (Int) -> Unit,
    onClearPlayers: () -> Unit,
    onSelectWinTarget: (Int) -> Unit,
    onTogglePack: (String) -> Unit,
    onSelectAllPacks: () -> Unit,
    onClearPacks: () -> Unit,
    onStartPassAndPlay: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier,
    roomHostName: String = "",
    onRoomHostNameChange: (String) -> Unit = {},
    roomRelayUrl: String = "",
    roomGuestBaseUrl: String = DEFAULT_GUEST_PWA_BASE_URL,
    roomError: String? = null,
    isOpeningRoom: Boolean = false,
    onSaveRelayConfig: (String, String) -> Unit = { _, _ -> },
    onPrefillHostName: () -> Unit = {},
    onOpenQrRoom: () -> Unit = {}
) {
    var showGuideSheet by remember { mutableStateOf(false) }
    var ownDeviceMode by remember { mutableStateOf(true) }
    var showRelayDialog by remember { mutableStateOf(false) }

    LaunchedEffect(ownDeviceMode, recentPlayers) {
        if (ownDeviceMode) {
            onPrefillHostName()
        }
    }

    val selectedPacks = remember(blankSlatePacks, setupState.selectedPackIds) {
        blankSlatePacks.filter { it.id in setupState.selectedPackIds }
    }
    val uniqueCueCount = remember(selectedPacks) {
        selectedPacks.flatMap { it.wordItems }
            .distinctBy { it.word.trim().lowercase() }
            .size
    }
    val activeUnplayedCount = remember(selectedPacks) {
        selectedPacks.sumOf { it.unplayedCount }
    }

    val canOpenRoom = uniqueCueCount >= 1 && roomRelayUrl.isNotBlank() && !isOpeningRoom
    val canStartLocal = setupState.canStartPassAndPlay && uniqueCueCount >= 1

    if (showGuideSheet) {
        BlankSlateHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }
    if (showRelayDialog) {
        RoomRelaySettingsDialog(
            initialRelayUrl = roomRelayUrl,
            initialGuestBaseUrl = roomGuestBaseUrl,
            onSave = onSaveRelayConfig,
            onDismiss = { showRelayDialog = false }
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
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackToHub,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("blank_slate_setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to games hub"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        BlankSlateGameBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.blank_slate_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.blank_slate_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("blank_slate_how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HelpOutline,
                                contentDescription = "How to play Blank Slate",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Play Style Selector (QR Room primary + Pass & Play option)
                item {
                    PlayStyleSelectorCard(
                        ownDeviceMode = ownDeviceMode,
                        onSelectOwnDeviceMode = { enableRoom ->
                            ownDeviceMode = enableRoom
                            if (enableRoom) onPrefillHostName()
                        },
                        onOpenRelaySettings = { showRelayDialog = true },
                        testTagPrefix = "blank_slate"
                    )
                }

                // QR Host Card or Pass & Play Roster
                if (ownDeviceMode) {
                    item {
                        OwnDeviceHostSetupCard(
                            hostName = roomHostName,
                            onHostNameChange = onRoomHostNameChange,
                            recentPlayers = recentPlayers,
                            relayUrl = roomRelayUrl,
                            roomError = roomError,
                            onOpenRelaySettings = { showRelayDialog = true },
                            testTagPrefix = "blank_slate"
                        )
                    }
                } else {
                    item {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.setup_players_heading),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        PastelPill(
                                            text = "${setupState.circlePlayers.size} seated",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        if (setupState.circlePlayers.isNotEmpty()) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            TextButton(
                                                onClick = onClearPlayers,
                                                modifier = Modifier.testTag("blank_slate_clear_players_button")
                                            ) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Pass one phone around so each player secretly writes 1 word to complete the cue card.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (setupState.circlePlayers.isEmpty() && recentPlayers.size >= BLANK_SLATE_MIN_PLAYERS) {
                                    OutlinedButton(
                                        onClick = onUseRecentCircle,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("blank_slate_use_recent_circle_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Use Recent Circle (${recentPlayers.size} players)")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = setupState.playerNameInput,
                                        onValueChange = onNameInputChange,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("blank_slate_player_input"),
                                        placeholder = { Text(stringResource(R.string.setup_player_input_hint)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { onAddPlayerFromInput() }
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    )
                                    Button(
                                        onClick = onAddPlayerFromInput,
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("blank_slate_add_player_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add player"
                                        )
                                    }
                                }

                                setupState.inputError?.let { error ->
                                    Text(
                                        text = error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                val availableRecent = remember(recentPlayers, setupState.circlePlayers) {
                                    val currentLower = setupState.circlePlayers.map { it.lowercase() }.toSet()
                                    recentPlayers.filter { it.lowercase() !in currentLower }
                                }
                                if (availableRecent.isNotEmpty()) {
                                    QuickAddRecentPlayersSection(
                                        availableRecent = availableRecent,
                                        onAddQuickPlayer = onAddQuickPlayer,
                                        onRemoveRecentPlayer = onRemoveRecentPlayer,
                                        onClearRecentPlayers = onClearRecentPlayers,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        testTagPrefix = "blank_slate"
                                    )
                                }

                                if (setupState.circlePlayers.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Add at least $BLANK_SLATE_MIN_PLAYERS players to start.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        setupState.circlePlayers.forEachIndexed { index, name ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CircleOrderBadge(
                                                        number = index + 1,
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = { onMovePlayerUp(index) },
                                                        enabled = index > 0,
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $name up")
                                                    }
                                                    IconButton(
                                                        onClick = { onMovePlayerDown(index) },
                                                        enabled = index < setupState.circlePlayers.lastIndex,
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $name down")
                                                    }
                                                    IconButton(
                                                        onClick = { onRemovePlayerAt(index) },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Remove $name",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Target Score & Rules Summary Card
                item {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Winning Target & Scoring",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showGuideSheet = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("blank_slate_rules_pill_button")
                                ) {
                                    Text("Official Rules")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    15 to "15 pts · Quick",
                                    25 to "25 pts · Official",
                                    35 to "35 pts · Long"
                                ).forEach { (pts, label) ->
                                    val selected = setupState.winTargetPoints == pts
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectWinTarget(pts) }
                                            .testTag("blank_slate_target_$pts")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onSecondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Write 1 word to fill the blank: exact pair (2 players) = +3 pts each, crowd match (3+ players) = +1 pt each, unique = 0 pts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Word Cue Packs
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Word Cue Packs",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$activeUnplayedCount fresh · $uniqueCueCount unique cues ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    TextButton(onClick = onSelectAllPacks) { Text("All") }
                                    TextButton(onClick = onClearPacks) { Text("None") }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                blankSlatePacks.forEach { pack ->
                                    val isSelected = pack.id in setupState.selectedPackIds
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onTogglePack(pack.id) }
                                            .testTag("blank_slate_pack_${pack.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = pack.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (pack.isCustom) {
                                                        PastelPill(
                                                            text = "Custom",
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${pack.unplayedCount}/${pack.itemCount} fresh · ${pack.description}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.secondary
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceVariant
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.onSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Start Bar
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
                    if (ownDeviceMode) {
                        if (!canOpenRoom) {
                            val reason = when {
                                roomRelayUrl.isBlank() -> "Configure your Cloudflare Worker URL in Relay Settings to open QR rooms"
                                isOpeningRoom -> "Connecting to Cloudflare relay…"
                                else -> "Select at least one Blank Slate cue pack"
                            }
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenQrRoom,
                            enabled = canOpenRoom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("blank_slate_open_qr_room_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (isOpeningRoom) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOpeningRoom) "Opening QR Room…" else "Open QR Room",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        if (!canStartLocal) {
                            val reason = when {
                                setupState.circlePlayers.size < BLANK_SLATE_MIN_PLAYERS ->
                                    "Add ${BLANK_SLATE_MIN_PLAYERS - setupState.circlePlayers.size} more player(s) to start"
                                else -> "Select at least one Blank Slate cue pack"
                            }
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onStartPassAndPlay,
                            enabled = canStartLocal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("blank_slate_start_pass_play_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Start Pass & Play (${setupState.circlePlayers.size} Players)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
