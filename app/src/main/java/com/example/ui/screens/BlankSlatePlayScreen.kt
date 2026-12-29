package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.GameStingKind
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.data.model.BLANK_SLATE_MAX_ANSWER_LEN
import com.example.data.model.BlankSlatePhase
import com.example.data.model.getBlankSlateAnswerValidationError
import com.example.ui.components.BlankSlateCueCardBanner
import com.example.ui.components.BlankSlateHowToPlaySheet
import com.example.ui.components.BlankSlateScoreboardHud
import com.example.ui.components.BlankSlateStandingDisplay
import com.example.ui.components.BlankSlateStandingsBottomSheet
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.ExactPairSparkleBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.BlankSlateRoundState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlankSlatePlayScreen(
    roundState: BlankSlateRoundState,
    onOpenAnswerInput: () -> Unit,
    onDraftAnswerChange: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onSkipActivePlayer: () -> Unit,
    onSkipCue: () -> Unit = {},
    onTapGroupForMerge: (String) -> Unit,
    onClearMergeSelection: () -> Unit,
    onSplitMember: (String, String) -> Unit,
    onLockInRound: () -> Unit,
    onNextRound: () -> Unit,
    onPlayAgain: () -> Unit,
    onEditSetup: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stingPlayer = remember { RoomChimePlayer() }
    DisposableEffect(Unit) {
        onDispose { stingPlayer.release() }
    }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showStandingsSheet by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    BackHandler { showExitConfirm = true }

    if (showExitConfirm) {
        EndRoundConfirmDialog(
            title = "Leave Blank Slate?",
            body = "Current scores and round progress will reset.",
            onConfirmLeave = {
                showExitConfirm = false
                onEditSetup()
            },
            onDismiss = { showExitConfirm = false }
        )
    }

    if (showGuideSheet) {
        BlankSlateHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    val standingItems = remember(roundState.sortedStandings) {
        roundState.sortedStandings.map { p ->
            BlankSlateStandingDisplay(
                id = p.id,
                name = p.name,
                score = p.score,
                exactPairsCount = p.exactPairsCount,
                crowdMatchesCount = p.crowdMatchesCount
            )
        }
    }

    val hudFocusPlayer = when (roundState.phase) {
        BlankSlatePhase.PASS_HANDOFF,
        BlankSlatePhase.PASS_INPUT -> roundState.activeInputPlayer
        else -> roundState.sortedStandings.firstOrNull()
    }

    if (showStandingsSheet) {
        BlankSlateStandingsBottomSheet(
            players = standingItems,
            winTargetPoints = roundState.winTargetPoints,
            myPlayerId = hudFocusPlayer?.id,
            onDismiss = { showStandingsSheet = false }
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
            // Top Header Bar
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
                        onClick = { showExitConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("blank_slate_play_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave game")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Blank Slate · Round ${roundState.roundNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pass & Play · Goal ${roundState.winTargetPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showGuideSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("blank_slate_play_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HelpOutline,
                            contentDescription = "How to play Blank Slate",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    BlankSlateScoreboardHud(
                        players = standingItems,
                        winTargetPoints = roundState.winTargetPoints,
                        myPlayerId = hudFocusPlayer?.id,
                        onExpandStandings = { showStandingsSheet = true }
                    )
                }

                if (roundState.currentCard != null && roundState.phase != BlankSlatePhase.GAME_OVER) {
                    val canSkipCue = roundState.phase == BlankSlatePhase.PASS_HANDOFF ||
                        roundState.phase == BlankSlatePhase.PASS_INPUT ||
                        roundState.phase == BlankSlatePhase.REVIEW_ANSWERS
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canSkipCue) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = onSkipCue,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("blank_slate_skip_cue_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Skip Cue")
                                    }
                                }
                            }
                            BlankSlateCueCardBanner(
                                cue = roundState.currentCard.cue,
                                roundNumber = roundState.roundNumber,
                                winTargetPoints = roundState.winTargetPoints
                            )
                        }
                    }
                }

                when (roundState.phase) {
                    BlankSlatePhase.PASS_HANDOFF -> {
                        item {
                            val active = roundState.activeInputPlayer
                            PastelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PastelPill(
                                        text = "Slate ${roundState.activeInputIndex + 1} of ${roundState.players.size}",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = active?.name.orEmpty(),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Pass phone · secretly write 1 word to complete the cue — try to match just 1 other player!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    TextButton(
                                        onClick = onSkipActivePlayer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("blank_slate_pass_skip_player_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Skip Player (This Round)")
                                    }
                                    Button(
                                        onClick = onOpenAnswerInput,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("blank_slate_pass_open_input_button"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("I'm ${active?.name.orEmpty()} — Write Word")
                                    }
                                }
                            }
                        }
                    }

                    BlankSlatePhase.PASS_INPUT -> {
                        item {
                            val active = roundState.activeInputPlayer
                            val cueText = roundState.currentCard?.cue.orEmpty()
                            val validationError = remember(roundState.draftAnswerInput, roundState.draftAnswerError, cueText) {
                                if (roundState.draftAnswerError != null) {
                                    roundState.draftAnswerError
                                } else if (roundState.draftAnswerInput.isNotBlank()) {
                                    getBlankSlateAnswerValidationError(roundState.draftAnswerInput, cueText)
                                } else {
                                    null
                                }
                            }
                            val canSubmit = roundState.draftAnswerInput.isNotBlank() &&
                                getBlankSlateAnswerValidationError(roundState.draftAnswerInput, cueText) == null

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
                                        Text(
                                            text = active?.name.orEmpty(),
                                            style = MaterialTheme.typography.headlineLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = onSkipActivePlayer,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("blank_slate_pass_input_skip_player_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SkipNext,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Skip Player")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = roundState.draftAnswerInput,
                                        onValueChange = onDraftAnswerChange,
                                        label = { Text("1-word completion (no spaces)") },
                                        placeholder = { Text("Write 1 word") },
                                        singleLine = true,
                                        isError = validationError != null,
                                        supportingText = {
                                            Text(
                                                text = validationError
                                                    ?: "${roundState.draftAnswerInput.length}/$BLANK_SLATE_MAX_ANSWER_LEN chars · Exact pair = +3 pts"
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { if (canSubmit) onSubmitAnswer() }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("blank_slate_pass_answer_input")
                                    )
                                    Button(
                                        onClick = onSubmitAnswer,
                                        enabled = canSubmit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("blank_slate_pass_submit_answer_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (roundState.activeInputIndex + 1 < roundState.players.size) {
                                                "Lock In & Hide Word"
                                            } else {
                                                "Lock In & Reveal Slates"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    BlankSlatePhase.REVIEW_ANSWERS -> {
                        item {
                            LaunchedEffect(roundState.roundNumber, roundState.phase) {
                                if (roundState.answerGroups.any { it.pointsEach == 3 } &&
                                    RoomChimePreferences.isEnabled(context)
                                ) {
                                    stingPlayer.playGameSting(GameStingKind.BLANK_SLATE_PAIR)
                                }
                            }
                            val eval = roundState.liveEvaluation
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
                                        Text(
                                            text = "Compare & Merge Words",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (roundState.selectedMergeGroupId != null) {
                                            TextButton(onClick = onClearMergeSelection) {
                                                Text("Cancel Merge")
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            PastelPill(
                                                text = if (roundState.selectedMergeGroupId != null) "TAP 2ND WORD TO MERGE" else "HOST ACTION REQUIRED",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Text(
                                                text = if (roundState.selectedMergeGroupId != null) {
                                                    "Now tap a SECOND word card to merge matching words together."
                                                } else {
                                                    "1. Tap any 2 cards to merge matching words\n2. Tap the split icon on a name to separate it\n3. Tap \"Confirm & Award Points\" below to submit results"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    roundState.answerGroups.forEach { group ->
                                        val isMergeSource = group.groupId == roundState.selectedMergeGroupId
                                        val ptsEach = group.pointsEach
                                        val isExactPair = ptsEach == 3
                                        val isCrowd = ptsEach == 1

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = when {
                                                isMergeSource -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                                isExactPair -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                isCrowd -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (isMergeSource || isExactPair || isCrowd) 2.dp else 1.dp,
                                                color = when {
                                                    isMergeSource -> MaterialTheme.colorScheme.primary
                                                    isExactPair -> MaterialTheme.colorScheme.secondary
                                                    isCrowd -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { onTapGroupForMerge(group.groupId) }
                                                .testTag("blank_slate_review_group_${group.groupId}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = group.displayLabel,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (isExactPair) {
                                                            ExactPairSparkleBadge()
                                                        } else {
                                                            PastelPill(
                                                                text = if (isCrowd) "Crowd (${group.size}) · +1 pt" else "Solo · 0 pts",
                                                                containerColor = if (isCrowd) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.surfaceVariant
                                                                },
                                                                contentColor = if (isCrowd) {
                                                                    MaterialTheme.colorScheme.onPrimary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    group.members.forEach { member ->
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = MaterialTheme.colorScheme.surface,
                                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(
                                                                    start = 10.dp,
                                                                    end = if (group.size > 1) 4.dp else 10.dp,
                                                                    top = 4.dp,
                                                                    bottom = 4.dp
                                                                ),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = if (member.rawAnswer.equals(group.displayLabel, ignoreCase = true)) {
                                                                        member.playerName
                                                                    } else {
                                                                        "${member.playerName}: ${member.rawAnswer}"
                                                                    },
                                                                    style = MaterialTheme.typography.labelMedium
                                                                )
                                                                if (group.size > 1) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(24.dp)
                                                                            .clip(RoundedCornerShape(50))
                                                                            .clickable {
                                                                                onSplitMember(group.groupId, member.playerId)
                                                                            }
                                                                            .testTag("blank_slate_split_${member.playerId}"),
                                                                        contentAlignment = Alignment.Center
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.CallSplit,
                                                                            contentDescription = "Split ${member.playerName} out",
                                                                            modifier = Modifier.size(14.dp),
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

                                    if (eval != null) {
                                        val playerNames = roundState.players.associateBy { it.id }
                                        val threePtNames = eval.playerPointsAwarded
                                            .filterValues { it == 3 }
                                            .keys
                                            .mapNotNull { playerNames[it]?.name }
                                        val onePtNames = eval.playerPointsAwarded
                                            .filterValues { it == 1 }
                                            .keys
                                            .mapNotNull { playerNames[it]?.name }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Live Points Preview",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (threePtNames.isNotEmpty()) {
                                                        "+3 pts (Exact Pairs): ${threePtNames.joinToString(", ")}"
                                                    } else {
                                                        "No exact pairs (+3) this round"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                if (onePtNames.isNotEmpty()) {
                                                    Text(
                                                        text = "+1 pt (Crowd): ${onePtNames.joinToString(", ")}",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = onLockInRound,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("blank_slate_confirm_round_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Confirm & Award Points")
                                    }
                                }
                            }
                        }
                    }

                    BlankSlatePhase.ROUND_RESULTS -> {
                        item {
                            val record = roundState.lastRoundRecord
                            val eval = roundState.lastEvaluation
                            val threePtNames = record?.pointsByPlayerName
                                ?.filterValues { it == 3 }
                                ?.keys
                                ?.toList()
                                .orEmpty()
                            val onePtNames = record?.pointsByPlayerName
                                ?.filterValues { it == 1 }
                                ?.keys
                                ?.toList()
                                .orEmpty()

                            LaunchedEffect(roundState.roundNumber, roundState.phase) {
                                if (RoomChimePreferences.isEnabled(context)) {
                                    val sting = when {
                                        threePtNames.isNotEmpty() -> GameStingKind.BLANK_SLATE_PAIR
                                        onePtNames.isNotEmpty() -> GameStingKind.BLANK_SLATE_MATCH
                                        else -> GameStingKind.BLANK_SLATE_MISS
                                    }
                                    stingPlayer.playGameSting(sting)
                                }
                            }

                            PastelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = when {
                                            threePtNames.isNotEmpty() -> "Exact Pair Match!"
                                            onePtNames.isNotEmpty() -> "Crowd Match!"
                                            else -> "Everyone Wrote Unique Words"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (threePtNames.isNotEmpty()) {
                                        Text(
                                            text = "+3 pts: ${threePtNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (onePtNames.isNotEmpty()) {
                                        Text(
                                            text = "+1 pt: ${onePtNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (threePtNames.isEmpty() && onePtNames.isEmpty()) {
                                        Text(
                                            text = "0 points awarded this round.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (record?.scoringSummary?.isNotEmpty() == true) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                record.scoringSummary.forEach { summaryLine ->
                                                    Text(
                                                        text = summaryLine,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (eval?.tiebreakerTriggered == true) {
                                        PastelPill(
                                            text = "Sudden-Death Tiebreaker! Target raised to ${eval.nextWinTargetPoints} pts",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Button(
                                        onClick = onNextRound,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("blank_slate_next_round_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text("Next Cue (Round ${roundState.roundNumber + 1})")
                                    }
                                }
                            }
                        }
                    }

                    BlankSlatePhase.GAME_OVER -> {
                        item {
                            val winner = roundState.winnerPlayer
                            LaunchedEffect(roundState.phase, roundState.roundNumber) {
                                if (RoomChimePreferences.isEnabled(context)) {
                                    stingPlayer.playGameSting(GameStingKind.GAME_OVER_FANFARE)
                                }
                            }
                            PastelCard(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                borderColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "${winner?.name.orEmpty()} Wins Blank Slate!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Finished with ${winner?.score ?: 25} points (${winner?.exactPairsCount ?: 0} exact pairs) in ${roundState.roundNumber} rounds.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = { showStandingsSheet = true },
                                        modifier = Modifier.testTag("blank_slate_view_final_standings_button")
                                    ) {
                                        Text("View Full Standings")
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onPlayAgain,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("blank_slate_play_again_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play Again")
                                }
                                OutlinedButton(
                                    onClick = onBackToHub,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("blank_slate_back_hub_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hub")
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
