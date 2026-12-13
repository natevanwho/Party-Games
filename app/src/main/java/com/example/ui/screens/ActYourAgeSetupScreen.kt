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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.model.ACT_YOUR_AGE_HAND_SIZE
import com.example.data.model.MIN_ACT_YOUR_AGE_PLAYERS
import com.example.ui.components.ActYourAgeGameBadge
import com.example.ui.components.ActYourAgeHowToPlaySheet
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.OwnDeviceHostSetupCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.PlayStyleSelectorCard
import com.example.ui.components.QuickAddRecentPlayersSection
import com.example.ui.components.RoomRelaySettingsDialog
import com.example.ui.viewmodel.ActYourAgeSetupUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActYourAgeSetupScreen(
    setupState: ActYourAgeSetupUiState,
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
    onSelectRotations: (Int) -> Unit,
    onStartGame: () -> Unit,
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

    LaunchedEffect(Unit) {
        onPrefillHostName()
    }

    val validationError = setupState.validationError
    val canStartLocal = validationError == null
    val canOpenRoom = setupState.availableQuestionCount >= MIN_ACT_YOUR_AGE_PLAYERS * ACT_YOUR_AGE_HAND_SIZE &&
        roomRelayUrl.isNotBlank() &&
        !isOpeningRoom

    if (showGuideSheet) {
        ActYourAgeHowToPlaySheet(onDismiss = { showGuideSheet = false })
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
                                .testTag("aya_setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to games hub"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        ActYourAgeGameBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.act_your_age_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.act_your_age_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("aya_how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = "How to play Act Your Age",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Play Style Selector
                item {
                    PlayStyleSelectorCard(
                        ownDeviceMode = ownDeviceMode,
                        onSelectOwnDeviceMode = { enableRoom ->
                            ownDeviceMode = enableRoom
                            if (enableRoom) onPrefillHostName()
                        },
                        onOpenRelaySettings = { showRelayDialog = true },
                        testTagPrefix = "aya"
                    )
                }

                // Circle Players Card or QR Host Card
                if (ownDeviceMode) {
                    item {
                        OwnDeviceHostSetupCard(
                            hostName = roomHostName,
                            onHostNameChange = onRoomHostNameChange,
                            recentPlayers = recentPlayers,
                            relayUrl = roomRelayUrl,
                            roomError = roomError,
                            onOpenRelaySettings = { showRelayDialog = true },
                            testTagPrefix = "aya"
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
                                        tint = MaterialTheme.colorScheme.primary,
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
                                            modifier = Modifier.testTag("aya_clear_players_button")
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Add 3+ players in seating order. Everyone acts out secret ages 1–100 and competes to make the closest guess.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (setupState.circlePlayers.isEmpty() && recentPlayers.size >= MIN_ACT_YOUR_AGE_PLAYERS) {
                                OutlinedButton(
                                    onClick = onUseRecentCircle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("aya_use_recent_circle_button"),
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
                                        .testTag("aya_player_input"),
                                    placeholder = {
                                        Text(stringResource(R.string.setup_player_input_hint))
                                    },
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
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                                Button(
                                    onClick = onAddPlayerFromInput,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("aya_add_player_button"),
                                    shape = RoundedCornerShape(14.dp)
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
                                    testTagPrefix = "aya"
                                )
                            }

                            if (setupState.circlePlayers.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    setupState.circlePlayers.forEachIndexed { index, name ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CircleOrderBadge(number = index + 1)
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { onMovePlayerUp(index) },
                                                    enabled = index > 0,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowUpward,
                                                        contentDescription = "Move $name up"
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMovePlayerDown(index) },
                                                    enabled = index < setupState.circlePlayers.lastIndex,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Move $name down"
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onRemovePlayerAt(index) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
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

                // Circle Rotations Card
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Circle Rotations",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                if (setupState.circlePlayers.isNotEmpty()) {
                                    PastelPill(
                                        text = "${setupState.totalTurnsPreview} total turns",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "One rotation means every seated player takes one turn acting. Standard game is 3 rotations; pick 1 or 2 for larger circles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 2, 3).forEach { count ->
                                    val label = when (count) {
                                        1 -> "1 Rotation (Quick)"
                                        2 -> "2 Rotations"
                                        else -> "3 Rotations (Classic)"
                                    }
                                    FilterChip(
                                        selected = setupState.rotations == count,
                                        onClick = { onSelectRotations(count) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("aya_rotations_$count")
                                    )
                                }
                            }
                        }
                    }
                }

                // Question Deck Info Card
                item {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Mixed Question Deck",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                PastelPill(
                                    text = "${setupState.availableQuestionCount} cards",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = "Every player starts with 5 question cards. Pick 1 to ask aloud, keep your other 4, and draw 1 fresh card each turn—plus weekly GitHub drops grow this deck up to 250 cards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom Start Bar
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
                    if (ownDeviceMode) {
                        if (!canOpenRoom) {
                            val reason = when {
                                roomRelayUrl.isBlank() -> "Configure your Cloudflare Worker URL in Relay Settings to open QR rooms"
                                isOpeningRoom -> "Connecting to Cloudflare relay…"
                                else -> "Need at least ${MIN_ACT_YOUR_AGE_PLAYERS * ACT_YOUR_AGE_HAND_SIZE} Act Your Age questions loaded."
                            }
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenQrRoom,
                            enabled = canOpenRoom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("aya_open_qr_room_button"),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            if (isOpeningRoom) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOpeningRoom) "Opening QR Room…" else "Open QR Room",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        if (validationError != null) {
                            Text(
                                text = validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = onStartGame,
                            enabled = canStartLocal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("aya_start_game_button"),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.act_your_age_start),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
