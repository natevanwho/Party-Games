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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.audio.PinkCowMooPlayer
import com.example.audio.PinkCowSoundPreferences
import com.example.audio.RoomChimePlayer
import com.example.audio.RoomChimePreferences
import com.example.data.model.HERD_MENTALITY_MAX_ANSWER_LEN
import com.example.data.model.HerdMentalityPhase
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.HerdCowStackHud
import com.example.ui.components.HerdStandingDisplay
import com.example.ui.components.HerdStandingsBottomSheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.HerdMentalityRoundState
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HerdMentalityPlayScreen(
    roundState: HerdMentalityRoundState,
    onOpenAnswerInput: () -> Unit,
    onDraftAnswerChange: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onSkipActivePlayer: () -> Unit,
    onSkipQuestion: () -> Unit = {},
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
    val scope = rememberCoroutineScope()
    val mooPlayer = remember { PinkCowMooPlayer() }
    val stingPlayer = remember { RoomChimePlayer() }
    var mooEnabled by remember { mutableStateOf(PinkCowSoundPreferences.isMooEnabled(context)) }
    val hapticsEnabled = remember { RoomChimePreferences.isHapticsEnabled(context) }
    var isMooing by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showStandingsSheet by remember { mutableStateOf(false) }

    fun triggerInteractiveMoo() {
        if (mooEnabled) {
            mooPlayer.playRandomMoo(context, hapticsEnabled)
        }
        scope.launch {
            isMooing = true
            delay(1500L)
            isMooing = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mooPlayer.release()
            stingPlayer.release()
        }
    }

    // Loud Pink Cow pickup moo when a new recipient takes the Pink Cow on results/game over
    LaunchedEffect(roundState.phase, roundState.roundNumber, roundState.lastEvaluation?.pinkCowChanged) {
        if ((roundState.phase == HerdMentalityPhase.ROUND_RESULTS || roundState.phase == HerdMentalityPhase.GAME_OVER) &&
            roundState.lastEvaluation?.pinkCowChanged == true &&
            mooEnabled
        ) {
            mooPlayer.playRandomMoo(context, hapticsEnabled)
            isMooing = true
            delay(1600L)
            isMooing = false
        }
    }

    // Random cow moos while the Pink Cow holder is holding the phone during their turn
    val activeInputIsPinkHolder =
        roundState.phase == HerdMentalityPhase.PASS_INPUT &&
            roundState.activeInputPlayer?.id == roundState.pinkCowHolderId &&
            roundState.pinkCowHolderId != null

    LaunchedEffect(activeInputIsPinkHolder, mooEnabled) {
        if (activeInputIsPinkHolder && mooEnabled) {
            delay(1400L)
            mooPlayer.playRandomMoo(context, hapticsEnabled)
            isMooing = true
            delay(1400L)
            isMooing = false
            while (true) {
                delay(Random.nextLong(10_000L, 20_000L))
                mooPlayer.playRandomMoo(context, hapticsEnabled)
                isMooing = true
                delay(1400L)
                isMooing = false
            }
        }
    }

    BackHandler { showExitConfirm = true }

    if (showExitConfirm) {
        EndRoundConfirmDialog(
            title = "Leave Herd Mentality?",
            body = "Current cow stacks and round progress will reset.",
            onConfirmLeave = {
                showExitConfirm = false
                onEditSetup()
            },
            onDismiss = { showExitConfirm = false }
        )
    }

    val standingItems = remember(roundState.sortedStandings, roundState.pinkCowHolderId) {
        roundState.sortedStandings.map { p ->
            HerdStandingDisplay(
                id = p.id,
                name = p.name,
                cows = p.cows,
                roundsWon = p.roundsWon,
                hasPinkCow = p.id == roundState.pinkCowHolderId
            )
        }
    }

    val hudFocusPlayer = when (roundState.phase) {
        HerdMentalityPhase.PASS_HANDOFF,
        HerdMentalityPhase.PASS_INPUT -> roundState.activeInputPlayer
        else -> roundState.sortedStandings.firstOrNull()
    }

    val showCompanionForCurrent = when (roundState.phase) {
        HerdMentalityPhase.PASS_INPUT -> hudFocusPlayer?.id == roundState.pinkCowHolderId && roundState.pinkCowHolderId != null
        HerdMentalityPhase.ROUND_RESULTS -> roundState.lastEvaluation?.pinkCowChanged == true
        else -> false
    }

    if (showStandingsSheet) {
        HerdStandingsBottomSheet(
            players = standingItems,
            winTargetCows = roundState.winTargetCows,
            pinkCowHolderId = roundState.pinkCowHolderId,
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
                            .testTag("herd_play_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave game")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Herd Mentality · Round ${roundState.roundNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pass & Play · Goal ${roundState.winTargetCows} Cows",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PastelPill(
                        text = "${roundState.players.size} Players",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Non-blocking Live Cow Stack HUD + Pink Cow Companion/Badge
                item {
                    HerdCowStackHud(
                        myName = hudFocusPlayer?.name,
                        myCows = hudFocusPlayer?.cows ?: 0,
                        winTargetCows = roundState.winTargetCows,
                        pinkCowHolderName = roundState.pinkCowHolder?.name,
                        isMePinkCowHolder = showCompanionForCurrent,
                        playersCount = roundState.players.size,
                        isMooing = isMooing,
                        mooEnabled = mooEnabled,
                        onToggleMooSound = {
                            val next = !mooEnabled
                            mooEnabled = next
                            PinkCowSoundPreferences.setMooEnabled(context, next)
                            if (next) triggerInteractiveMoo()
                        },
                        onTapCowMoo = ::triggerInteractiveMoo,
                        onExpandStandings = { showStandingsSheet = true }
                    )
                }

                // Active Prompt Banner
                if (roundState.currentCard != null && roundState.phase != HerdMentalityPhase.GAME_OVER) {
                    val canSkipQuestion = roundState.phase == HerdMentalityPhase.PASS_HANDOFF ||
                        roundState.phase == HerdMentalityPhase.PASS_INPUT ||
                        roundState.phase == HerdMentalityPhase.REVIEW_ANSWERS
                    item {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PastelPill(
                                        text = roundState.currentCard.category.ifBlank { "Round ${roundState.roundNumber}" },
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (canSkipQuestion) {
                                        TextButton(
                                            onClick = onSkipQuestion,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("herd_skip_question_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SkipNext,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Skip Question")
                                        }
                                    }
                                }
                                Text(
                                    text = roundState.currentCard.question,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                when (roundState.phase) {
                    HerdMentalityPhase.PASS_HANDOFF -> {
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
                                        text = "Answer ${roundState.activeInputIndex + 1} of ${roundState.players.size}",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = active?.name.orEmpty(),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Pass phone · keep answers secret until everyone finishes!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    TextButton(
                                        onClick = onSkipActivePlayer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("herd_pass_skip_player_button")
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
                                            .testTag("herd_pass_open_input_button"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("I'm ${active?.name.orEmpty()} — Enter Answer")
                                    }
                                }
                            }
                        }
                    }

                    HerdMentalityPhase.PASS_INPUT -> {
                        item {
                            val active = roundState.activeInputPlayer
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
                                                .testTag("herd_pass_input_skip_player_button")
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
                                        label = { Text("First answer that pops into your head") },
                                        placeholder = { Text("1–3 words") },
                                        singleLine = true,
                                        supportingText = {
                                            Text("${roundState.draftAnswerInput.length}/$HERD_MENTALITY_MAX_ANSWER_LEN")
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { if (roundState.draftAnswerInput.isNotBlank()) onSubmitAnswer() }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("herd_pass_answer_input")
                                    )
                                    Button(
                                        onClick = onSubmitAnswer,
                                        enabled = roundState.draftAnswerInput.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("herd_pass_submit_answer_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (roundState.activeInputIndex + 1 < roundState.players.size) {
                                                "Lock In & Hide Answer"
                                            } else {
                                                "Lock In & Reveal Herd"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HerdMentalityPhase.REVIEW_ANSWERS -> {
                        item {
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
                                            text = "Group & Merge Answers",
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
                                                text = if (roundState.selectedMergeGroupId != null) "TAP 2ND CARD TO MERGE" else "HOST ACTION REQUIRED",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Text(
                                                text = if (roundState.selectedMergeGroupId != null) {
                                                    "Now tap a SECOND group card to merge matching answers together."
                                                } else {
                                                    "1. Tap any 2 cards to merge matching answers\n2. Tap the split icon on a name to separate it\n3. Tap \"Confirm & Award Cows\" below to submit results"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    roundState.answerGroups.forEach { group ->
                                        val isMergeSource = group.groupId == roundState.selectedMergeGroupId
                                        val isMajority = eval?.winningGroupId == group.groupId
                                        val isSolePinkTarget =
                                            group.size == 1 && eval?.pinkCowRecipientId == group.members.firstOrNull()?.playerId

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = when {
                                                isMergeSource -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                                isMajority -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                isSolePinkTarget -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (isMergeSource || isMajority || isSolePinkTarget) 2.dp else 1.dp,
                                                color = when {
                                                    isMergeSource -> MaterialTheme.colorScheme.primary
                                                    isMajority -> MaterialTheme.colorScheme.secondary
                                                    isSolePinkTarget -> MaterialTheme.colorScheme.tertiary
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { onTapGroupForMerge(group.groupId) }
                                                .testTag("herd_review_group_${group.groupId}")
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
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (isMajority) {
                                                            PastelPill(
                                                                text = "Majority +1 Cow",
                                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                                            )
                                                        } else if (isSolePinkTarget) {
                                                            PastelPill(
                                                                text = "Pink Cow!",
                                                                containerColor = MaterialTheme.colorScheme.tertiary,
                                                                contentColor = MaterialTheme.colorScheme.onTertiary
                                                            )
                                                        }
                                                        PastelPill(
                                                            text = "${group.size}",
                                                            containerColor = MaterialTheme.colorScheme.surface,
                                                            contentColor = MaterialTheme.colorScheme.onSurface
                                                        )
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
                                                                            .testTag("herd_split_${member.playerId}"),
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

                                    // Live Outcome Preview
                                    if (eval != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val playerNames = roundState.players.associateBy { it.id }
                                            val cowSummary = when {
                                                eval.cowWinnerIds.isNotEmpty() ->
                                                    "+1 Cow: ${eval.cowWinnerIds.mapNotNull { playerNames[it]?.name }.joinToString(", ")}"
                                                eval.isMajorityTie -> "Majority tied — 0 cows awarded"
                                                else -> "No matching pair — 0 cows awarded"
                                            }
                                            val pinkSummary = when {
                                                eval.pinkCowRecipientId != null ->
                                                    "Sole odd-one-out → Pink Cow moves to ${playerNames[eval.pinkCowRecipientId]?.name}"
                                                else -> "0 or 2+ solo answers — Pink Cow stays put"
                                            }
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Live Preview",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(text = cowSummary, style = MaterialTheme.typography.bodySmall)
                                                Text(text = pinkSummary, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = onLockInRound,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("herd_confirm_round_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Confirm & Award Cows")
                                    }
                                }
                            }
                        }
                    }

                    HerdMentalityPhase.ROUND_RESULTS -> {
                        item {
                            val record = roundState.lastRoundRecord
                            val eval = roundState.lastEvaluation
                            LaunchedEffect(roundState.roundNumber, roundState.phase) {
                                if (eval?.pinkCowChanged != true &&
                                    record?.cowWinnerNames?.isNotEmpty() == true &&
                                    RoomChimePreferences.isEnabled(context)
                                ) {
                                    stingPlayer.playGameSting(GameStingKind.HERD_WIN_ROUND)
                                }
                            }
                            PastelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (record?.cowWinnerNames?.isNotEmpty() == true) {
                                            "Herd Match: \"${record.winningLabel}\""
                                        } else if (record?.isMajorityTie == true) {
                                            "Split Herd! Tied for Majority"
                                        } else {
                                            "Zero Herd Matches This Round"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (record?.cowWinnerNames?.isNotEmpty() == true) {
                                        Text(
                                            text = "+1 Cow awarded to ${record.cowWinnerNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        Text(
                                            text = "No cow tokens awarded this round.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = when {
                                                eval?.pinkCowRecipientId != null && record?.pinkCowRecipientName != null ->
                                                    "MOOO! ${record.pinkCowRecipientName} was the sole odd-one-out and takes the Silly Pink Cow!"
                                                record?.pinkCowHolderNameAfter != null ->
                                                    "Multiple or zero solo answers — Pink Cow stays with ${record.pinkCowHolderNameAfter}."
                                                else ->
                                                    "Multiple or zero solo answers — Pink Cow stays in the Barn."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    if (eval?.tiebreakerTriggered == true) {
                                        PastelPill(
                                            text = "Sudden-Death Tiebreaker! Target raised to ${eval.nextWinTargetCows} Cows",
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
                                            .testTag("herd_next_round_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text("Next Prompt (Round ${roundState.roundNumber + 1})")
                                    }
                                }
                            }
                        }
                    }

                    HerdMentalityPhase.GAME_OVER -> {
                        item {
                            val winner = roundState.winnerPlayer
                            LaunchedEffect(roundState.phase, roundState.roundNumber) {
                                if (roundState.lastEvaluation?.pinkCowChanged != true &&
                                    RoomChimePreferences.isEnabled(context)
                                ) {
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
                                        text = "${winner?.name.orEmpty()} Wins the Herd!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Reached ${winner?.cows ?: 8} cow tokens Pink-Cow-free in ${roundState.roundNumber} rounds.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = { showStandingsSheet = true },
                                        modifier = Modifier.testTag("herd_view_final_standings_button")
                                    ) {
                                        Text("View Full Herd Standings")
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
                                        .testTag("herd_play_again_button")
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
                                        .testTag("herd_back_hub_button")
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
