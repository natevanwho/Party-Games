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
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.model.ContentPack
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.JustOneInputMode
import com.example.data.model.resolveJustOneDeckSize
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.JustOneGameBadge
import com.example.ui.components.JustOneHowToPlaySheet
import com.example.ui.components.OwnDeviceHostSetupCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.PlayStyleSelectorCard
import com.example.ui.components.QuickAddRecentPlayersSection
import com.example.ui.components.RoomRelaySettingsDialog
import com.example.ui.viewmodel.JustOneSetupUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JustOneSetupScreen(
    setupState: JustOneSetupUiState,
    wordPacks: List<ContentPack>,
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
    onSelectInputMode: (JustOneInputMode) -> Unit,
    onSelectDeckLengthMode: (JustOneDeckLengthMode) -> Unit,
    onTogglePack: (String) -> Unit,
    onSelectAllPacks: () -> Unit,
    onClearPacks: () -> Unit,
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

    val selectedPacks = remember(wordPacks, setupState.selectedWordPackIds) {
        wordPacks.filter { it.id in setupState.selectedWordPackIds }
    }
    val uniqueWordCount = remember(selectedPacks) {
        selectedPacks.flatMap { it.wordItems }
            .distinctBy { it.word.trim().lowercase() }
            .size
    }
    val activeUnplayedCount = remember(selectedPacks) {
        selectedPacks.sumOf { it.unplayedCount }
    }
    val resolvedDeckSize = remember(setupState.circlePlayers.size, setupState.deckLengthMode) {
        resolveJustOneDeckSize(setupState.circlePlayers.size, setupState.deckLengthMode)
    }
    val canStartLocal = setupState.circlePlayers.size >= 3 && uniqueWordCount >= 5
    val canOpenRoom = uniqueWordCount >= 5 && roomRelayUrl.isNotBlank() && !isOpeningRoom

    if (showGuideSheet) {
        JustOneHowToPlaySheet(onDismiss = { showGuideSheet = false })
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
                                .testTag("just_one_setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to games hub"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        JustOneGameBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.just_one_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.just_one_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("just_one_how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HelpOutline,
                                contentDescription = "How to play Just One",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Play Style Selector (Pass & Play vs Own-Device QR Room)
                item {
                    PlayStyleSelectorCard(
                        ownDeviceMode = ownDeviceMode,
                        onSelectOwnDeviceMode = { enableRoom ->
                            ownDeviceMode = enableRoom
                            if (enableRoom) onPrefillHostName()
                        },
                        onOpenRelaySettings = { showRelayDialog = true },
                        testTagPrefix = "just_one"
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
                            testTagPrefix = "just_one"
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
                                            modifier = Modifier.testTag("just_one_clear_players_button")
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Guesser rotates clockwise around this circle each card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (setupState.circlePlayers.isEmpty() && recentPlayers.size >= 3) {
                                OutlinedButton(
                                    onClick = onUseRecentCircle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("just_one_use_recent_circle_button"),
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
                                        .testTag("just_one_player_input"),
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
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                                Button(
                                    onClick = onAddPlayerFromInput,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("just_one_add_player_button"),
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
                                    testTagPrefix = "just_one"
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
                                        text = "Add at least 3 players in seating order around your circle.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                if (setupState.circlePlayers.size == 3) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "3-Player Official Rule active: Both clue writers submit 2 unique one-word clues per card (4 clues total).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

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
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowUpward,
                                                        contentDescription = "Move $name earlier in circle"
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMovePlayerDown(index) },
                                                    enabled = index < setupState.circlePlayers.lastIndex,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Move $name later in circle"
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onRemovePlayerAt(index) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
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

                // Clue Input Style Selector (Pass & Play only)
                if (!ownDeviceMode) {
                    item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Clue Input Style",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                JustOneModeCard(
                                    title = "Pass & Play",
                                    subtitle = "Write clues on phone & auto-cancel matches",
                                    icon = Icons.Rounded.Smartphone,
                                    selected = setupState.inputMode == JustOneInputMode.PASS_AND_PLAY,
                                    onClick = { onSelectInputMode(JustOneInputMode.PASS_AND_PLAY) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("just_one_mode_phone")
                                )
                                JustOneModeCard(
                                    title = "Paper / Tabletop",
                                    subtitle = "Write clues on paper, track deck & score here",
                                    icon = Icons.Rounded.EditNote,
                                    selected = setupState.inputMode == JustOneInputMode.PAPER,
                                    onClick = { onSelectInputMode(JustOneInputMode.PAPER) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("just_one_mode_paper")
                                )
                            }
                        }
                    }
                }
                }

                // Deck Length Selector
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
                                    text = "Deck Length",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                PastelPill(
                                    text = "$resolvedDeckSize cards",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = setupState.deckLengthMode == JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
                                    onClick = { onSelectDeckLengthMode(JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS) },
                                    label = { Text("Auto (13 min · 1× if 14+)") },
                                    modifier = Modifier.testTag("just_one_deck_auto")
                                )
                                FilterChip(
                                    selected = setupState.deckLengthMode == JustOneDeckLengthMode.CLASSIC_13,
                                    onClick = { onSelectDeckLengthMode(JustOneDeckLengthMode.CLASSIC_13) },
                                    label = { Text("Classic 13") },
                                    modifier = Modifier.testTag("just_one_deck_classic")
                                )
                                FilterChip(
                                    selected = setupState.deckLengthMode == JustOneDeckLengthMode.ONE_TURN_EACH,
                                    onClick = { onSelectDeckLengthMode(JustOneDeckLengthMode.ONE_TURN_EACH) },
                                    label = { Text("1 Turn Each") },
                                    modifier = Modifier.testTag("just_one_deck_one_turn")
                                )
                                FilterChip(
                                    selected = setupState.deckLengthMode == JustOneDeckLengthMode.TWO_TURNS_EACH,
                                    onClick = { onSelectDeckLengthMode(JustOneDeckLengthMode.TWO_TURNS_EACH) },
                                    label = { Text("2 Turns Each") },
                                    modifier = Modifier.testTag("just_one_deck_two_turns")
                                )
                            }
                            val deckNote = when {
                                setupState.circlePlayers.size < 3 ->
                                    "Uses a 13-card minimum, scaling to 1 turn per player at 14+ seated."
                                setupState.deckLengthMode == JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS &&
                                    setupState.circlePlayers.size >= 14 ->
                                    "${setupState.circlePlayers.size} players seated → $resolvedDeckSize cards (1 turn each)."
                                setupState.deckLengthMode == JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS &&
                                    setupState.circlePlayers.size > 7 ->
                                    "${setupState.circlePlayers.size} players seated → 13-card minimum so everyone gets a turn."
                                setupState.deckLengthMode == JustOneDeckLengthMode.ONE_TURN_EACH ->
                                    "${setupState.circlePlayers.size} players × 1 = $resolvedDeckSize cards (1 turn per person)."
                                setupState.deckLengthMode == JustOneDeckLengthMode.TWO_TURNS_EACH ->
                                    "${setupState.circlePlayers.size} players × 2 = $resolvedDeckSize cards (2 turns per person)."
                                else ->
                                    "Classic 13-card deck — count how many cards you get right vs. wrong."
                            }
                            Text(
                                text = deckNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Words Mode Packs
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
                                        text = "Mystery Word Packs",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$activeUnplayedCount fresh · $uniqueWordCount unique words ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    TextButton(onClick = onSelectAllPacks) {
                                        Text("All")
                                    }
                                    TextButton(onClick = onClearPacks) {
                                        Text("None")
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                wordPacks.forEach { pack ->
                                    val isSelected = pack.id in setupState.selectedWordPackIds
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
                                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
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
                                else -> "Select word packs with at least 5 unique words"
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
                                .testTag("just_one_open_qr_room_button"),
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
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null
                                )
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
                                setupState.circlePlayers.size < 3 ->
                                    "Add ${3 - setupState.circlePlayers.size} more player(s) to start"
                                else -> "Select word packs with at least 5 unique words"
                            }
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onStartGame,
                            enabled = canStartLocal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("just_one_start_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Start $resolvedDeckSize-Card Game",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JustOneModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
