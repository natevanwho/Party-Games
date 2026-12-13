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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.ContentPack
import com.example.data.model.GameMode
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.HowToPlaySheet
import com.example.ui.components.ImposterGameBadge
import com.example.ui.components.OwnDeviceHostSetupCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.PlayStyleSelectorCard
import com.example.ui.components.QuickAddRecentPlayersSection
import com.example.ui.components.RoomRelaySettingsDialog
import com.example.ui.viewmodel.SetupUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    setupState: SetupUiState,
    allPacks: List<ContentPack>,
    recentPlayers: List<String>,
    onNameInputChange: (String) -> Unit,
    onAddPlayerFromInput: () -> Unit,
    onAddQuickPlayer: (String) -> Unit,
    onRemoveRecentPlayer: (String) -> Unit,
    onClearRecentPlayers: () -> Unit,
    onRemovePlayerAt: (Int) -> Unit,
    onMovePlayerUp: (Int) -> Unit,
    onMovePlayerDown: (Int) -> Unit,
    onClearPlayers: () -> Unit,
    onIncrementImposters: () -> Unit,
    onDecrementImposters: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onTogglePack: (String) -> Unit,
    onSelectAllPacks: () -> Unit,
    onClearPacks: () -> Unit,
    onSelectTimerSeconds: (Int) -> Unit,
    onStartRound: () -> Unit,
    onBackToHub: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onToggleRandomImposters: () -> Unit = {},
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

    val packsForMode = remember(allPacks, setupState.selectedMode) {
        allPacks.filter { it.mode == setupState.selectedMode }
    }
    val selectedPackIds = if (setupState.selectedMode == GameMode.WORDS) {
        setupState.selectedWordPackIds
    } else {
        setupState.selectedQuestionPackIds
    }
    val activeItemCount = remember(packsForMode, selectedPackIds) {
        packsForMode.filter { it.id in selectedPackIds }.sumOf { it.itemCount }
    }
    val activeUnplayedCount = remember(packsForMode, selectedPackIds) {
        packsForMode.filter { it.id in selectedPackIds }.sumOf { it.unplayedCount }
    }
    val canStart = setupState.circlePlayers.size >= 3 && activeItemCount > 0
    val canOpenRoom = activeItemCount > 0 && roomRelayUrl.isNotBlank() && !isOpeningRoom

    if (showGuideSheet) {
        HowToPlaySheet(onDismiss = { showGuideSheet = false })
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
            .let { base ->
                if (onBackToHub != null) {
                    base
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                } else {
                    base
                }
            },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onBackToHub != null) {
                            IconButton(
                                onClick = onBackToHub,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("setup_back_to_hub_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to games hub"
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        ImposterGameBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Imposter",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Social deduction · QR Room & Pass",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HelpOutline,
                                contentDescription = "How to play",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Play Style Selector (QR Room primary vs Pass & Play)
                item {
                    PlayStyleSelectorCard(
                        ownDeviceMode = ownDeviceMode,
                        onSelectOwnDeviceMode = { enableRoom ->
                            ownDeviceMode = enableRoom
                            if (enableRoom) onPrefillHostName()
                        },
                        onOpenRelaySettings = { showRelayDialog = true },
                        testTagPrefix = "imposter"
                    )
                }

                // Players in Circle Order OR Host QR Setup Card
                if (ownDeviceMode) {
                    item {
                        OwnDeviceHostSetupCard(
                            hostName = roomHostName,
                            onHostNameChange = onRoomHostNameChange,
                            recentPlayers = recentPlayers,
                            relayUrl = roomRelayUrl,
                            roomError = roomError,
                            onOpenRelaySettings = { showRelayDialog = true },
                            testTagPrefix = "imposter"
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
                                            modifier = Modifier.testTag("clear_players_button")
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.setup_players_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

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
                                        .testTag("player_name_input"),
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
                                        .testTag("add_player_button"),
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
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    testTagPrefix = "imp"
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
                                                CircleOrderBadge(number = index + 1)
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

                // Imposters & Discussion Timer
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Psychology,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.setup_imposters_heading),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val subtitle = when {
                                        setupState.isRandomImposterCount -> "Random surprise (0–2 imposters) each round"
                                        setupState.imposterCount == 0 -> "No imposters (surprise round!)"
                                        !ownDeviceMode && setupState.circlePlayers.isNotEmpty() &&
                                            setupState.imposterCount >= setupState.circlePlayers.size ->
                                            "Everyone is an imposter!"
                                        setupState.imposterCount == 1 -> "1 imposter hidden in the circle"
                                        else -> "${setupState.imposterCount} imposters hidden in the circle"
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !setupState.isRandomImposterCount && setupState.imposterCount > 0) {
                                                onDecrementImposters()
                                            }
                                            .testTag("decrement_imposter_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "Decrease imposters",
                                                tint = if (!setupState.isRandomImposterCount && setupState.imposterCount > 0) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (setupState.isRandomImposterCount) "?" else setupState.imposterCount.toString(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp)
                                            .testTag("imposter_count_text")
                                    )

                                    val maxAllowed = if (ownDeviceMode) 4 else setupState.circlePlayers.size.coerceAtLeast(1)
                                    val canIncrement = !setupState.isRandomImposterCount && setupState.imposterCount < maxAllowed
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = canIncrement) {
                                                onIncrementImposters()
                                            }
                                            .testTag("increment_imposter_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Increase imposters",
                                                tint = if (canIncrement) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.4f)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = setupState.isRandomImposterCount,
                                    onClick = onToggleRandomImposters,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Random Count") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("imposter_random_toggle")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Discussion Timer",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Off", 60 to "1m", 90 to "1.5m", 120 to "2m").forEach { (sec, label) ->
                                    val selected = setupState.discussionSecondsOption == sec
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectTimerSeconds(sec) },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Game Mode Selector
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.setup_mode_heading),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModeOptionCard(
                                    title = stringResource(R.string.mode_words),
                                    subtitle = "Imposter gets Category hint",
                                    icon = Icons.Rounded.TextFields,
                                    selected = setupState.selectedMode == GameMode.WORDS,
                                    onClick = { onSelectMode(GameMode.WORDS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_words_button")
                                )
                                ModeOptionCard(
                                    title = stringResource(R.string.mode_questions),
                                    subtitle = "Sneaky silly-answer decoy",
                                    icon = Icons.Rounded.Quiz,
                                    selected = setupState.selectedMode == GameMode.QUESTIONS,
                                    onClick = { onSelectMode(GameMode.QUESTIONS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_questions_button")
                                )
                            }
                        }
                    }
                }

                // Category Packs Selection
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
                                Column {
                                    Text(
                                        text = stringResource(R.string.setup_packs_heading),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$activeUnplayedCount fresh · $activeItemCount total prompts ready",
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
                                packsForMode.forEach { pack ->
                                    val isSelected = pack.id in selectedPackIds
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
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
                                                            MaterialTheme.colorScheme.primary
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
                                                        tint = MaterialTheme.colorScheme.onPrimary,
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
                                else -> "Select at least 1 pack with prompts"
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
                                .testTag("imposter_open_qr_room_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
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
                        if (!canStart) {
                            val reason = when {
                                setupState.circlePlayers.size < 3 ->
                                    "Add ${3 - setupState.circlePlayers.size} more player(s) to start"
                                else -> "Select at least 1 pack with prompts"
                            }
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onStartRound,
                            enabled = canStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_round_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.setup_start_game),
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
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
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
                    MaterialTheme.colorScheme.primary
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
