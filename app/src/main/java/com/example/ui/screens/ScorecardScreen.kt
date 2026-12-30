package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.minimumInteractiveComponentSize
import kotlinx.coroutines.delay
import com.example.data.model.ScorecardEndReason
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardSortMode
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import com.example.data.model.evaluateScorecard
import com.example.data.model.parsePlayerNamesList
import com.example.data.model.parsePositiveIntInput
import com.example.data.model.parseSignedScoreInput
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.theme.ButtercreamContainer
import com.example.ui.theme.DarkButtercreamContainer
import com.example.ui.theme.DarkInkText
import com.example.ui.theme.OnButtercreamContainer
import kotlinx.coroutines.launch

private data class EditingCell(
    val playerOrderIds: List<String>,
    val orderIndex: Int,
    val roundIndex: Int
) {
    val activePlayerId: String?
        get() = playerOrderIds.getOrNull(orderIndex)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScorecardScreen(
    state: ScorecardState,
    recentPlayers: List<String>,
    onAddPlayersFromText: (String) -> Int,
    onLoadRecentCircle: (List<String>) -> Unit,
    onRenamePlayer: (String, String) -> Unit,
    onRemovePlayer: (String) -> Unit,
    onMovePlayer: (Int, Int) -> Unit,
    onSetTargetScoreFromText: (String) -> Unit,
    onClearTargetScore: () -> Unit,
    onSetTargetRoundsFromText: (String) -> Unit,
    onClearTargetRounds: () -> Unit,
    onSetWinMode: (ScorecardWinMode) -> Unit,
    onSetSortMode: (ScorecardSortMode) -> Unit,
    onSetFillZerosOnNextRound: (Boolean) -> Unit,
    onNextRound: () -> Pair<Int, Int>,
    onRemoveLastRound: () -> Unit,
    onSetScore: (String, Int, Int?) -> Unit,
    onResetScoresWithPlayers: (List<ScorecardPlayer>) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val evaluation = remember(state) { evaluateScorecard(state) }
    val isDark = isSystemInDarkTheme()

    var playerInput by remember { mutableStateOf("") }
    var targetInput by remember {
        mutableStateOf(state.targetScore?.toString() ?: "")
    }
    var targetRoundsInput by remember {
        mutableStateOf(state.targetRounds?.toString() ?: "")
    }
    LaunchedEffect(state.targetScore) {
        if (parseSignedScoreInput(targetInput) != state.targetScore) {
            targetInput = state.targetScore?.toString() ?: ""
        }
    }
    LaunchedEffect(state.targetRounds) {
        if (parsePositiveIntInput(targetRoundsInput) != state.targetRounds) {
            targetRoundsInput = state.targetRounds?.toString() ?: ""
        }
    }
    var rulesExpanded by remember {
        mutableStateOf(state.players.isEmpty() || state.targetScore != null || state.targetRounds != null)
    }
    var editingCell by remember { mutableStateOf<EditingCell?>(null) }
    var editingPlayer by remember { mutableStateOf<ScorecardPlayer?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val horizontalScrollState = rememberScrollState()
    var lastRoundCount by remember { mutableStateOf(state.roundCount) }

    LaunchedEffect(state.roundCount) {
        if (state.roundCount > lastRoundCount) {
            horizontalScrollState.animateScrollTo(horizontalScrollState.maxValue)
        }
        lastRoundCount = state.roundCount
    }

    val existingLower = remember(state.players) {
        state.players.map { it.name.lowercase() }.toSet()
    }
    val hasUnaddedRecent = remember(recentPlayers, existingLower) {
        recentPlayers.any { it.trim().lowercase() !in existingLower }
    }

    val winnerBg = if (isDark) DarkButtercreamContainer else ButtercreamContainer
    val winnerFg = if (isDark) DarkInkText else OnButtercreamContainer

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Scorecard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        PastelPill(
                            text = "Auto-saved",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("scorecard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Games"
                        )
                    }
                },
                actions = {
                    if (state.players.isNotEmpty() || state.hasAnyScore) {
                        IconButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.testTag("scorecard_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset or clear scorecard"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Winner / Leader banner
                if (evaluation.gameOver && evaluation.winners.isNotEmpty()) {
                    item {
                        PastelCard(
                            containerColor = winnerBg,
                            borderColor = winnerFg.copy(alpha = 0.25f),
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scorecard_winner_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Winner",
                                    tint = winnerFg,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    val names = evaluation.winners.joinToString(" & ") { it.player.name }
                                    val heading = if (evaluation.winners.size > 1) {
                                        "Tie for Winner: $names!"
                                    } else {
                                        "Winner: $names!"
                                    }
                                    Text(
                                        text = heading,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = winnerFg
                                    )
                                    val winScore = evaluation.winners.first().total
                                    val isLowest = state.winMode == ScorecardWinMode.LOWEST_WINS
                                    val roundWord = if (state.targetRounds == 1) "round" else "rounds"
                                    val subtitle = when (evaluation.endReason) {
                                        ScorecardEndReason.SCORE_AND_ROUNDS ->
                                            "Target ${state.targetScore} & ${state.targetRounds} $roundWord reached — ${if (isLowest) "lowest" else "highest"} total wins ($winScore${if (isLowest) "" else " pts"})"
                                        ScorecardEndReason.ROUND_LIMIT ->
                                            "Completed ${state.targetRounds} $roundWord — ${if (isLowest) "lowest" else "highest"} total wins ($winScore${if (isLowest) "" else " pts"})"
                                        else -> if (isLowest) {
                                            "Target ${state.targetScore} reached — lowest total wins ($winScore)"
                                        } else {
                                            "Reached target ${state.targetScore} with $winScore pts"
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = winnerFg.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Game Rules Strip (Collapsible)
                item {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rulesExpanded = !rulesExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("scorecard_rules_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Target & Win Rule",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val summaryParts = buildList {
                                    add(state.winMode.label)
                                    if (state.targetScore != null) {
                                        add("Target: ${state.targetScore}")
                                    }
                                    if (state.targetRounds != null) {
                                        add("R${state.roundCount}/${state.targetRounds}")
                                    }
                                    if (state.targetScore == null && state.targetRounds == null) {
                                        add("No limit")
                                    }
                                }
                                Text(
                                    text = summaryParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (rulesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (rulesExpanded) "Collapse rules" else "Expand rules",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = rulesExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    ScorecardWinMode.entries.forEachIndexed { index, mode ->
                                        SegmentedButton(
                                            selected = state.winMode == mode,
                                            onClick = { onSetWinMode(mode) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = ScorecardWinMode.entries.size
                                            ),
                                            modifier = Modifier.testTag("scorecard_win_mode_${mode.wireValue}")
                                        ) {
                                            Text(mode.label)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = targetInput,
                                        onValueChange = { raw ->
                                            targetInput = raw
                                            if (raw.isBlank()) {
                                                onClearTargetScore()
                                            } else if (parseSignedScoreInput(raw) != null) {
                                                onSetTargetScoreFromText(raw)
                                            }
                                        },
                                        label = { Text("Target pts") },
                                        placeholder = { Text("e.g. 100") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        trailingIcon = {
                                            if (targetInput.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        targetInput = ""
                                                        onClearTargetScore()
                                                    },
                                                    modifier = Modifier.testTag("scorecard_clear_target_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Clear target score"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("scorecard_target_input")
                                    )

                                    OutlinedTextField(
                                        value = targetRoundsInput,
                                        onValueChange = { raw ->
                                            val digitsOnly = raw.filter { it.isDigit() }
                                            targetRoundsInput = digitsOnly
                                            if (digitsOnly.isBlank()) {
                                                onClearTargetRounds()
                                            } else if (parsePositiveIntInput(digitsOnly) != null) {
                                                onSetTargetRoundsFromText(digitsOnly)
                                            }
                                        },
                                        label = { Text("Max rounds") },
                                        placeholder = { Text("e.g. 5") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        trailingIcon = {
                                            if (targetRoundsInput.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        targetRoundsInput = ""
                                                        onClearTargetRounds()
                                                    },
                                                    modifier = Modifier.testTag("scorecard_clear_target_rounds_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Clear round limit"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("scorecard_target_rounds_input")
                                    )
                                }

                                val ruleExplanation = when {
                                    state.targetScore != null && state.targetRounds != null ->
                                        if (state.winMode == ScorecardWinMode.LOWEST_WINS) {
                                            "Game ends as soon as anyone reaches ${state.targetScore} pts or ${state.targetRounds} rounds finish — lowest total wins."
                                        } else {
                                            "Game ends as soon as anyone reaches ${state.targetScore} pts or ${state.targetRounds} rounds finish — highest total wins."
                                        }
                                    state.targetRounds != null ->
                                        if (state.winMode == ScorecardWinMode.LOWEST_WINS) {
                                            "Game ends after ${state.targetRounds} rounds and crowns the lowest total."
                                        } else {
                                            "Game ends after ${state.targetRounds} rounds and crowns the highest total."
                                        }
                                    state.winMode == ScorecardWinMode.LOWEST_WINS ->
                                        "Optional: set target pts, max rounds, or both. Reaching either ends the game and lowest total wins (great for Hearts, Uno, or Rummy)."
                                    else ->
                                        "Optional: set target pts, max rounds, or both. Reaching either ends the game and highest total wins."
                                }
                                Text(
                                    text = ruleExplanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Add player row
                item {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = playerInput,
                                    onValueChange = { playerInput = it },
                                    label = { Text("Add player(s)") },
                                    placeholder = { Text("Alex, Sam, Maya…") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (onAddPlayersFromText(playerInput) > 0) {
                                                playerInput = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("scorecard_player_input")
                                )
                                Button(
                                    onClick = {
                                        if (onAddPlayersFromText(playerInput) > 0) {
                                            playerInput = ""
                                        }
                                    },
                                    enabled = playerInput.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("scorecard_add_player_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }

                            if (hasUnaddedRecent) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                onLoadRecentCircle(recentPlayers)
                                            }
                                            .testTag("scorecard_use_recent_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Groups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Optional: Import last game (${recentPlayers.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Scorecard grid or empty state
                if (state.players.isEmpty()) {
                    item {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            cornerRadius = 22.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Scoreboard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Add players to start scoring",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Type a name (or paste comma-separated names), then tap any cell to enter positive or negative round scores.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    if (state.players.size > 1) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ScorecardSortMode.entries.forEachIndexed { index, mode ->
                                        SegmentedButton(
                                            selected = state.sortMode == mode,
                                            onClick = { onSetSortMode(mode) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = ScorecardSortMode.entries.size
                                            ),
                                            modifier = Modifier.testTag("scorecard_sort_mode_${mode.wireValue}")
                                        ) {
                                            Text(
                                                text = if (mode == ScorecardSortMode.WINNING) "Winning" else "Manual",
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (state.sortMode == ScorecardSortMode.WINNING) {
                                    PastelPill(
                                        text = if (state.winMode == ScorecardWinMode.LOWEST_WINS) "Low → High" else "High → Low",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val haptics = LocalHapticFeedback.current
                        val density = LocalDensity.current
                        val fallbackRowHeightPx = remember(density) { with(density) { 52.dp.toPx() } }
                        var draggedPlayerId by remember { mutableStateOf<String?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }
                        val rowHeights = remember { mutableStateMapOf<String, Int>() }
                        val latestSummaries by rememberUpdatedState(evaluation.summaries)
                        val latestOnMovePlayer by rememberUpdatedState(onMovePlayer)
                        val isWinningSort = state.sortMode == ScorecardSortMode.WINNING
                        val canReorder = !isWinningSort && evaluation.summaries.size > 1
                        val playerColWidth = if (canReorder || isWinningSort) 146.dp else 118.dp

                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scorecard_grid_card")
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(playerColWidth)
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "Player",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(horizontalScrollState)
                                ) {
                                    for (r in 0 until state.roundCount) {
                                        Box(
                                            modifier = Modifier
                                                .width(64.dp)
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "R${r + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Total",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Player Rows
                            evaluation.summaries.forEachIndexed { playerIdx, summary ->
                                val player = summary.player
                                key(player.id) {
                                val playerRounds = state.scores[player.id].orEmpty()
                                val highlightRow = summary.isWinner || summary.isLeader
                                val isDragging = draggedPlayerId == player.id

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 2f else 0f)
                                        .onGloballyPositioned { coords ->
                                            rowHeights[player.id] = coords.size.height
                                        }
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationY = dragOffsetY
                                                scaleX = 1.015f
                                                scaleY = 1.015f
                                                shadowElevation = 10f
                                            }
                                        }
                                        .background(
                                            when {
                                                isDragging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                summary.isWinner -> winnerBg.copy(alpha = 0.45f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Sticky Player Name cell (drag handle + tappable name)
                                    Row(
                                        modifier = Modifier
                                            .width(playerColWidth)
                                            .heightIn(min = 52.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (canReorder) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(34.dp)
                                                    .heightIn(min = 52.dp)
                                                    .pointerInput(player.id) {
                                                        detectVerticalDragGestures(
                                                            onDragStart = {
                                                                draggedPlayerId = player.id
                                                                dragOffsetY = 0f
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            },
                                                            onDragEnd = {
                                                                draggedPlayerId = null
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragCancel = {
                                                                draggedPlayerId = null
                                                                dragOffsetY = 0f
                                                            },
                                                            onVerticalDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount
                                                                val items = latestSummaries
                                                                val currentIdx = items.indexOfFirst { it.player.id == player.id }
                                                                if (currentIdx == -1) return@detectVerticalDragGestures
                                                                val currentHeight = (rowHeights[player.id]?.toFloat() ?: fallbackRowHeightPx).coerceAtLeast(36f)
                                                                if (dragOffsetY > currentHeight * 0.5f && currentIdx < items.lastIndex) {
                                                                    val neighborId = items[currentIdx + 1].player.id
                                                                    val neighborHeight = (rowHeights[neighborId]?.toFloat() ?: fallbackRowHeightPx).coerceAtLeast(36f)
                                                                    latestOnMovePlayer(currentIdx, currentIdx + 1)
                                                                    dragOffsetY -= neighborHeight
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                } else if (dragOffsetY < -currentHeight * 0.5f && currentIdx > 0) {
                                                                    val neighborId = items[currentIdx - 1].player.id
                                                                    val neighborHeight = (rowHeights[neighborId]?.toFloat() ?: fallbackRowHeightPx).coerceAtLeast(36f)
                                                                    latestOnMovePlayer(currentIdx, currentIdx - 1)
                                                                    dragOffsetY += neighborHeight
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        )
                                                    }
                                                    .testTag("scorecard_drag_handle_${playerIdx}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DragIndicator,
                                                    contentDescription = "Drag to reorder ${player.name}",
                                                    tint = if (isDragging) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else if (isWinningSort && summary.rank != null) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(32.dp)
                                                    .padding(start = 6.dp)
                                            ) {
                                                Text(
                                                    text = "#${summary.rank}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (summary.isWinner || summary.isLeader) {
                                                        if (summary.isWinner) winnerFg else MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clickable { editingPlayer = player }
                                                .padding(
                                                    start = if (canReorder || (isWinningSort && summary.rank != null)) 2.dp else 10.dp,
                                                    end = 8.dp,
                                                    top = 8.dp,
                                                    bottom = 8.dp
                                                )
                                                .testTag("scorecard_player_cell_${playerIdx}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (highlightRow) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EmojiEvents,
                                                    contentDescription = if (summary.isWinner) "Winner" else "Leader",
                                                    tint = if (summary.isWinner) winnerFg else MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = player.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit or remove ${player.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    // Horizontally scrollable round cells
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(horizontalScrollState)
                                    ) {
                                        for (r in 0 until state.roundCount) {
                                            val value = playerRounds[r]
                                            val textColor = when {
                                                value == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                value < 0 -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(64.dp)
                                                    .heightIn(min = 52.dp)
                                                    .clickable {
                                                        editingCell = EditingCell(
                                                            playerOrderIds = evaluation.summaries.map { it.player.id },
                                                            orderIndex = playerIdx,
                                                            roundIndex = r
                                                        )
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                                    .testTag("scorecard_cell_${playerIdx}_${r}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = when {
                                                        value == null -> MaterialTheme.colorScheme.surfaceContainerLow
                                                        value < 0 -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(36.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = value?.toString() ?: "—",
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            fontWeight = if (value != null) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = textColor,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Sticky Total cell
                                    val totalBg = when {
                                        summary.isWinner -> winnerBg
                                        summary.isLeader -> MaterialTheme.colorScheme.secondaryContainer
                                        summary.total < 0 -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                    val totalFg = when {
                                        summary.isWinner -> winnerFg
                                        summary.isLeader -> MaterialTheme.colorScheme.onSecondaryContainer
                                        summary.total < 0 -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(74.dp)
                                            .heightIn(min = 52.dp)
                                            .background(totalBg)
                                            .padding(horizontal = 6.dp, vertical = 8.dp)
                                            .testTag("scorecard_total_${playerIdx}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = summary.total.toString(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = totalFg,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (playerIdx < evaluation.summaries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                }
                            }
                        }
                    }

                    // Tip + Round Controls
                    item {
                        val tipText = if (state.sortMode == ScorecardSortMode.WINNING) {
                            val dir = if (state.winMode == ScorecardWinMode.LOWEST_WINS) "lowest first" else "highest first"
                            "Sorted by winning order ($dir). Switch to Manual to drag players."
                        } else {
                            "Drag the grip handle to match your circle order. Tap a name to rename or remove, or tap any round cell for scores."
                        }
                        Text(
                            text = tipText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSetFillZerosOnNextRound(!state.fillZerosOnNextRound) }
                                .testTag("scorecard_fill_zeros_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Fill blanks with 0 on Next Round",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Blank cells in R${state.roundCount} become 0 when advancing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.fillZerosOnNextRound,
                                    onCheckedChange = onSetFillZerosOnNextRound,
                                    modifier = Modifier.testTag("scorecard_fill_zeros_switch")
                                )
                            }
                        }
                    }

                    item {
                        val currentRoundIdx = (state.roundCount - 1).coerceAtLeast(0)
                        val blanksInCurrentRound = state.players.count { p ->
                            state.scores[p.id]?.get(currentRoundIdx) == null
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val (roundNum, filled) = onNextRound()
                                    coroutineScope.launch {
                                        val msg = if (filled > 0) {
                                            val noun = if (filled == 1) "blank" else "blanks"
                                            "Filled $filled $noun with 0 · Round $roundNum"
                                        } else {
                                            "Added Round $roundNum"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("scorecard_add_round_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.fillZerosOnNextRound && blanksInCurrentRound > 0 ->
                                            "Next Round (Fill $blanksInCurrentRound with 0)"
                                        state.targetRounds != null && state.roundCount >= state.targetRounds ->
                                            "Add Round ${state.roundCount + 1} (Extra)"
                                        state.targetRounds != null ->
                                            "Next Round (R${state.roundCount + 1}/${state.targetRounds})"
                                        state.fillZerosOnNextRound ->
                                            "Next Round (R${state.roundCount + 1})"
                                        else ->
                                            "Add Round ${state.roundCount + 1}"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (state.roundCount > 1) {
                                OutlinedButton(
                                    onClick = onRemoveLastRound,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("scorecard_remove_round_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("R${state.roundCount}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Score Entry Dialog
    val activeCell = editingCell
    val activePlayerId = activeCell?.activePlayerId
    val activePlayer = activePlayerId?.let { id -> state.players.firstOrNull { it.id == id } }
    if (activeCell != null && activePlayer != null) {
        val existingScore = state.scores[activePlayer.id]?.get(activeCell.roundIndex)
        val hasNextPlayer = activeCell.orderIndex < activeCell.playerOrderIds.lastIndex

        ScoreEntryDialog(
            playerName = activePlayer.name,
            roundNumber = activeCell.roundIndex + 1,
            initialScore = existingScore,
            hasNextPlayer = hasNextPlayer,
            onDismiss = { editingCell = null },
            onClear = {
                onSetScore(activePlayer.id, activeCell.roundIndex, null)
                editingCell = null
            },
            onSave = { parsed, goNext ->
                onSetScore(activePlayer.id, activeCell.roundIndex, parsed)
                editingCell = if (goNext && hasNextPlayer) {
                    activeCell.copy(orderIndex = activeCell.orderIndex + 1)
                } else {
                    null
                }
            }
        )
    }

    // Edit Player Dialog
    val targetPlayer = editingPlayer
    if (targetPlayer != null) {
        var nameDraft by remember(targetPlayer.id) { mutableStateOf(targetPlayer.name) }
        AlertDialog(
            onDismissRequest = { editingPlayer = null },
            icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            title = { Text("Edit Player") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Player name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scorecard_rename_input")
                    )
                    TextButton(
                        onClick = {
                            onRemovePlayer(targetPlayer.id)
                            editingPlayer = null
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("scorecard_remove_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove ${targetPlayer.name}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePlayer(targetPlayer.id, nameDraft)
                        editingPlayer = null
                    },
                    enabled = nameDraft.isNotBlank(),
                    modifier = Modifier.testTag("scorecard_rename_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlayer = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Reset Confirmation Dialog (with editable rematch players)
    if (showResetDialog) {
        ResetScorecardDialog(
            initialPlayers = state.players,
            onDismiss = { showResetDialog = false },
            onClearAll = {
                onClearAll()
                showResetDialog = false
            },
            onResetScores = { updatedPlayers ->
                onResetScoresWithPlayers(updatedPlayers)
                showResetDialog = false
                coroutineScope.launch {
                    val msg = if (updatedPlayers.isNotEmpty()) {
                        "Scores reset — group saved"
                    } else {
                        "Scorecard reset"
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResetScorecardDialog(
    initialPlayers: List<ScorecardPlayer>,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit,
    onResetScores: (List<ScorecardPlayer>) -> Unit
) {
    var draftPlayers by remember(initialPlayers) { mutableStateOf(initialPlayers) }
    var newPlayerInput by remember { mutableStateOf("") }

    fun addDraftPlayers() {
        val names = parsePlayerNamesList(newPlayerInput)
        if (names.isEmpty()) return
        draftPlayers = draftPlayers + names.map { ScorecardPlayer(name = it) }
        newPlayerInput = ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
        title = { Text("Reset Scorecard?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Clear all scores back to Round 1. Add or remove players for your rematch below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPlayerInput,
                        onValueChange = { newPlayerInput = it },
                        label = { Text("Add player(s)") },
                        placeholder = { Text("Alex, Sam…") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { addDraftPlayers() }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scorecard_reset_add_input")
                    )
                    Button(
                        onClick = { addDraftPlayers() },
                        enabled = newPlayerInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("scorecard_reset_add_button")
                    ) {
                        Text("Add")
                    }
                }

                if (draftPlayers.isEmpty()) {
                    Text(
                        text = "No players in list — resetting will clear the scorecard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val haptics = LocalHapticFeedback.current
                    val density = LocalDensity.current
                    val fallbackHeightPx = remember(density) { with(density) { 48.dp.toPx() } }
                    var draggedId by remember { mutableStateOf<String?>(null) }
                    var dragOffset by remember { mutableFloatStateOf(0f) }
                    val itemHeights = remember { mutableStateMapOf<String, Int>() }
                    val latestDraft by rememberUpdatedState(draftPlayers)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        draftPlayers.forEachIndexed { idx, player ->
                            key(player.id) {
                            val isDragging = draggedId == player.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .zIndex(if (isDragging) 2f else 0f)
                                    .onGloballyPositioned { itemHeights[player.id] = it.size.height }
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationY = dragOffset
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                            shadowElevation = 8f
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 2.dp, end = 2.dp)
                                ) {
                                    if (draftPlayers.size > 1) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(40.dp)
                                                .heightIn(min = 48.dp)
                                                .pointerInput(player.id) {
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            draggedId = player.id
                                                            dragOffset = 0f
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        },
                                                        onDragEnd = {
                                                            draggedId = null
                                                            dragOffset = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggedId = null
                                                            dragOffset = 0f
                                                        },
                                                        onVerticalDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffset += dragAmount
                                                            val list = latestDraft
                                                            val cur = list.indexOfFirst { it.id == player.id }
                                                            if (cur == -1) return@detectVerticalDragGestures
                                                            val h = (itemHeights[player.id]?.toFloat() ?: fallbackHeightPx).coerceAtLeast(36f)
                                                            if (dragOffset > h * 0.5f && cur < list.lastIndex) {
                                                                val nId = list[cur + 1].id
                                                                val nH = (itemHeights[nId]?.toFloat() ?: fallbackHeightPx).coerceAtLeast(36f)
                                                                val m = list.toMutableList()
                                                                val moved = m.removeAt(cur)
                                                                m.add(cur + 1, moved)
                                                                draftPlayers = m
                                                                dragOffset -= nH
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            } else if (dragOffset < -h * 0.5f && cur > 0) {
                                                                val nId = list[cur - 1].id
                                                                val nH = (itemHeights[nId]?.toFloat() ?: fallbackHeightPx).coerceAtLeast(36f)
                                                                val m = list.toMutableList()
                                                                val moved = m.removeAt(cur)
                                                                m.add(cur - 1, moved)
                                                                draftPlayers = m
                                                                dragOffset += nH
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    )
                                                }
                                                .testTag("scorecard_reset_drag_${idx}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DragIndicator,
                                                contentDescription = "Drag to reorder ${player.name}",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            draftPlayers = draftPlayers.filterNot { it.id == player.id }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("scorecard_reset_remove_${player.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${player.name}",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }

                    Text(
                        text = "Drag to match circle order. This list is saved as your last played group.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onResetScores(draftPlayers) },
                modifier = Modifier.testTag("scorecard_reset_scores_only_button")
            ) {
                Text("Reset Scores")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("scorecard_clear_all_button")
                ) {
                    Text("Clear All")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
private fun ScoreEntryDialog(
    playerName: String,
    roundNumber: Int,
    initialScore: Int?,
    hasNextPlayer: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onSave: (Int?, Boolean) -> Unit
) {
    val initialText = initialScore?.toString() ?: ""
    var draft by remember(playerName, roundNumber, initialScore) {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val parsedPreview = parseSignedScoreInput(draft.text)

    LaunchedEffect(playerName, roundNumber) {
        delay(60)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Round $roundNumber",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { raw ->
                            val sanitized = raw.text.replace("−", "-").filter {
                                it.isDigit() || it == '-' || it == '+'
                            }
                            draft = if (sanitized == raw.text) {
                                raw
                            } else {
                                TextFieldValue(
                                    text = sanitized,
                                    selection = TextRange(sanitized.length)
                                )
                            }
                        },
                        label = { Text("Score") },
                        placeholder = { Text("0 (or -5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = if (hasNextPlayer) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { onSave(parseSignedScoreInput(draft.text), true) },
                            onDone = { onSave(parseSignedScoreInput(draft.text), false) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("scorecard_entry_input")
                    )

                    OutlinedButton(
                        onClick = {
                            val trimmed = draft.text.trim()
                            val nextText = when {
                                trimmed.startsWith("-") -> trimmed.removePrefix("-")
                                trimmed.startsWith("+") -> "-${trimmed.removePrefix("+")}"
                                trimmed.isEmpty() -> "-"
                                else -> "-$trimmed"
                            }
                            draft = TextFieldValue(
                                text = nextText,
                                selection = TextRange(nextText.length)
                            )
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("scorecard_entry_sign_toggle")
                    ) {
                        Text(
                            text = "+/−",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasNextPlayer) {
                    OutlinedButton(
                        onClick = { onSave(parsedPreview, true) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scorecard_entry_next_button")
                    ) {
                        Text("Save & Next Player")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsedPreview, false) },
                modifier = Modifier.testTag("scorecard_entry_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (initialScore != null) {
                    TextButton(
                        onClick = onClear,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("scorecard_entry_clear_button")
                    ) {
                        Text("Clear")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
