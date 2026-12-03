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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MAX_WEREWOLF_PLAYERS
import com.example.data.model.MIN_WEREWOLF_PLAYERS
import com.example.data.model.WerewolfRole
import com.example.data.model.WerewolfTeam
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.WerewolfGameBadge
import com.example.ui.components.WerewolfHowToPlaySheet
import com.example.ui.viewmodel.OneNightWerewolfSetupUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OneNightWerewolfSetupScreen(
    setupState: OneNightWerewolfSetupUiState,
    recentPlayers: List<String>,
    onNameInputChange: (String) -> Unit,
    onAddPlayerFromInput: () -> Unit,
    onAddQuickPlayer: (String) -> Unit,
    onUseRecentCircle: () -> Unit,
    onRemovePlayerAt: (Int) -> Unit,
    onMovePlayerUp: (Int) -> Unit,
    onMovePlayerDown: (Int) -> Unit,
    onClearPlayers: () -> Unit,
    onSetRoleCount: (WerewolfRole, Int) -> Unit,
    onToggleSingleRole: (WerewolfRole) -> Unit,
    onApplyRecommendedPreset: () -> Unit,
    onSelectNightActionSeconds: (Int) -> Unit,
    onSelectDayDiscussionSeconds: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onStartGame: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showGuideSheet by remember { mutableStateOf(false) }

    val validationError = setupState.validationError
    val canStart = validationError == null

    if (showGuideSheet) {
        WerewolfHowToPlaySheet(onDismiss = { showGuideSheet = false })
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
                                .testTag("onuw_setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to games hub"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        WerewolfGameBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.werewolf_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.werewolf_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onuw_setup_mute_button")
                        ) {
                            Icon(
                                imageVector = if (setupState.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (setupState.isMuted) "Unmute voice announcer" else "Mute voice announcer",
                                tint = if (setupState.isMuted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                            )
                        }
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onuw_how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = "How to play One Night Ultimate Werewolf",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Players Card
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
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Players ($MIN_WEREWOLF_PLAYERS–$MAX_WEREWOLF_PLAYERS)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PastelPill(
                                        text = "${setupState.circlePlayers.size} / $MAX_WEREWOLF_PLAYERS",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    if (setupState.circlePlayers.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        TextButton(
                                            onClick = onClearPlayers,
                                            modifier = Modifier.testTag("onuw_clear_players_button")
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Everyone plays! No moderator is needed—place the device in the center of the table during the Night Phase.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (setupState.circlePlayers.isEmpty() && recentPlayers.size >= MIN_WEREWOLF_PLAYERS) {
                                OutlinedButton(
                                    onClick = onUseRecentCircle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onuw_use_recent_circle_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val loadCount = recentPlayers.size.coerceAtMost(MAX_WEREWOLF_PLAYERS)
                                    Text("Use Recent Circle ($loadCount players)")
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
                                        .testTag("onuw_player_input"),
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
                                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                                Button(
                                    onClick = onAddPlayerFromInput,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("onuw_add_player_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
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
                            if (availableRecent.isNotEmpty() && setupState.circlePlayers.size < MAX_WEREWOLF_PLAYERS) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Quick Add Recent",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableRecent.take(8).forEach { name ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { onAddQuickPlayer(name) },
                                                label = { Text(name) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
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
                                                CircleOrderBadge(
                                                    number = index + 1,
                                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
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

                // Role Deck Builder Card
                item {
                    val required = setupState.requiredDeckCards
                    val total = setupState.deckCounts.totalCards
                    val isDeckExact = required > 0 && total == required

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
                                        imageVector = Icons.Rounded.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Role Deck Builder",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                val pillLabel = if (required > 0) {
                                    "$total / $required cards"
                                } else {
                                    "$total cards"
                                }
                                PastelPill(
                                    text = pillLabel,
                                    containerColor = if (isDeckExact) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = if (isDeckExact) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            }

                            Text(
                                text = "Always select Player Count + 3 cards so 3 extra cards sit face-down in the Center.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = onApplyRecommendedPreset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onuw_recommended_preset_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val presetLabelCount = setupState.circlePlayers.size.coerceIn(MIN_WEREWOLF_PLAYERS, MAX_WEREWOLF_PLAYERS)
                                Text("Load Recommended Preset ($presetLabelCount Players)")
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            WerewolfRole.entries.forEachIndexed { idx, role ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                                val currentCount = setupState.deckCounts.countOf(role)
                                if (role.maxCards > 1) {
                                    MultiRoleStepperRow(
                                        role = role,
                                        count = currentCount,
                                        onDecrement = { onSetRoleCount(role, currentCount - 1) },
                                        onIncrement = { onSetRoleCount(role, currentCount + 1) }
                                    )
                                } else {
                                    SingleRoleToggleRow(
                                        role = role,
                                        checked = currentCount > 0,
                                        onToggle = { onToggleSingleRole(role) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Night Timing & Day Discussion Settings Card
                item {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.NightsStay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Night Action Duration",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "Time each waking role has to open their eyes, peek/swap, and close eyes (plus a 3s buffer between roles).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5 to "5s Fast", 8 to "8s Standard", 12 to "12s Relaxed").forEach { (sec, label) ->
                                    FilterChip(
                                        selected = setupState.nightActionSeconds == sec,
                                        onClick = { onSelectNightActionSeconds(sec) },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("onuw_night_duration_$sec")
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Day Discussion Timer",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Off", 180 to "3m", 300 to "5m", 420 to "7m", 600 to "10m").forEach { (sec, label) ->
                                    FilterChip(
                                        selected = setupState.dayDiscussionSecondsOption == sec,
                                        onClick = { onSelectDayDiscussionSeconds(sec) },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("onuw_day_duration_$sec")
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Voice Audio Announcer",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Speaks wake cues and 3-second eye-close buffers aloud during the Night Phase.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = !setupState.isMuted,
                                    onCheckedChange = { onToggleMute() },
                                    modifier = Modifier.testTag("onuw_voice_switch")
                                )
                            }
                        }
                    }
                }
            }

            // Sticky Start Footer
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
                    if (validationError != null) {
                        Text(
                            text = validationError,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onStartGame,
                        enabled = canStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onuw_deal_roles_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.werewolf_deal_roles),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoleHeaderMeta(role: WerewolfRole) {
    val (teamBg, teamFg) = when (role.team) {
        WerewolfTeam.EVIL -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        WerewolfTeam.VILLAGE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        WerewolfTeam.INDEPENDENT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = role.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        PastelPill(
            text = role.team.label,
            containerColor = teamBg,
            contentColor = teamFg,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        if (role.wakeOrder != null) {
            PastelPill(
                text = "Night #${role.wakeOrder}",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
private fun MultiRoleStepperRow(
    role: WerewolfRole,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RoleHeaderMeta(role)
            Text(
                text = role.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = count > 0) { onDecrement() }
                    .testTag("onuw_role_${role.name.lowercase()}_minus")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Remove ${role.displayName}"
                    )
                }
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = count < role.maxCards) { onIncrement() }
                    .testTag("onuw_role_${role.name.lowercase()}_plus")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add ${role.displayName}",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleRoleToggleRow(
    role: WerewolfRole,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RoleHeaderMeta(role)
            Text(
                text = role.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag("onuw_role_${role.name.lowercase()}_switch")
        )
    }
}
