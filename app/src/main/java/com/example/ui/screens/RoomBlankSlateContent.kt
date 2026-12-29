package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.GameStingKind
import com.example.data.model.BLANK_SLATE_MAX_ANSWER_LEN
import com.example.data.model.getBlankSlateAnswerValidationError
import com.example.data.room.BlankSlateRoomProjection
import com.example.data.room.RoomStateProjection
import com.example.ui.components.BlankSlateCueCardBanner
import com.example.ui.components.BlankSlateHowToPlaySheet
import com.example.ui.components.BlankSlateScoreboardHud
import com.example.ui.components.BlankSlateStandingDisplay
import com.example.ui.components.BlankSlateStandingsBottomSheet
import com.example.ui.components.ExactPairSparkleBadge
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomBlankSlateContent(
    room: RoomStateProjection,
    bs: BlankSlateRoomProjection,
    onSubmitAnswer: (String) -> Unit,
    onForceToReview: () -> Unit,
    onMergeGroups: (String, String) -> Unit,
    onSplitAnswer: (String, String) -> Unit,
    onConfirmRound: () -> Unit,
    onNextRound: () -> Unit,
    onSkipCue: () -> Unit = {},
    onSkipPlayer: (String) -> Unit = {},
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit = {},
    onEndRoom: () -> Unit,
    onPlaySting: (GameStingKind) -> Unit = {}
) {
    var showStandingsSheet by remember { mutableStateOf(false) }
    var showRulesSheet by remember { mutableStateOf(false) }
    var selectedMergeGroupId by remember(bs.roundNumber, bs.promptRevision, bs.phase) { mutableStateOf<String?>(null) }

    val standingsList = remember(bs.players) {
        bs.players.map { p ->
            BlankSlateStandingDisplay(
                id = p.id,
                name = p.name,
                score = p.score,
                exactPairsCount = p.exactPairsCount,
                crowdMatchesCount = p.crowdMatchesCount
            )
        }
    }

    if (showStandingsSheet) {
        BlankSlateStandingsBottomSheet(
            players = standingsList,
            winTargetPoints = bs.winTargetPoints,
            myPlayerId = room.myPlayerId,
            onDismiss = { showStandingsSheet = false }
        )
    }

    if (showRulesSheet) {
        BlankSlateHowToPlaySheet(onDismiss = { showRulesSheet = false })
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BlankSlateScoreboardHud(
            players = standingsList,
            winTargetPoints = bs.winTargetPoints,
            myPlayerId = room.myPlayerId,
            onExpandStandings = { showStandingsSheet = true }
        )

        if (bs.cue.isNotBlank() && bs.phase != "GAME_OVER") {
            BlankSlateCueCardBanner(
                cue = bs.cue,
                roundNumber = bs.roundNumber,
                winTargetPoints = bs.winTargetPoints
            )
        }

        if (room.isHost && bs.phase in listOf("WRITE_ANSWERS", "REVIEW_ANSWERS")) {
            OutlinedButton(
                onClick = onSkipCue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("room_bs_skip_cue_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Skip to Next Cue")
            }
        }

        when (bs.phase) {
            "WRITE_ANSWERS" -> {
                var answerDraft by remember(bs.roundNumber, bs.promptRevision, bs.cueId, bs.mySubmittedAnswer) {
                    mutableStateOf(bs.mySubmittedAnswer.orEmpty())
                }
                val validationError = remember(answerDraft, bs.cue) {
                    if (answerDraft.isBlank()) null else getBlankSlateAnswerValidationError(answerDraft, bs.cue)
                }
                val canSubmit = answerDraft.isNotBlank() &&
                    getBlankSlateAnswerValidationError(answerDraft, bs.cue) == null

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
                                text = "Your Slate",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (bs.hasSubmitted) {
                                    PastelPill(
                                        text = "Locked: ${bs.mySubmittedAnswer.orEmpty()}",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                TextButton(onClick = { showRulesSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.HelpOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rules")
                                }
                            }
                        }
                        OutlinedTextField(
                            value = answerDraft,
                            onValueChange = { raw ->
                                answerDraft = if (raw.length > BLANK_SLATE_MAX_ANSWER_LEN) {
                                    raw.take(BLANK_SLATE_MAX_ANSWER_LEN)
                                } else {
                                    raw
                                }
                            },
                            label = { Text("Write 1 word to fill the blank") },
                            placeholder = { Text("No spaces") },
                            singleLine = true,
                            isError = validationError != null,
                            supportingText = {
                                Text(
                                    text = validationError
                                        ?: "Exact pair = +3 pts · Crowd (3+) = +1 pt · Solo = 0"
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (canSubmit) onSubmitAnswer(answerDraft) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_bs_answer_input")
                        )
                        Button(
                            onClick = { onSubmitAnswer(answerDraft) },
                            enabled = canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("room_bs_submit_answer_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (bs.hasSubmitted) "Update Word" else "Lock In Word")
                        }
                    }
                }

                // Live Player Submission Statuses
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val readyCount = bs.submissionStatuses.count { it.submitted }
                        Text(
                            text = "Player Slates ($readyCount/${bs.submissionStatuses.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        bs.submissionStatuses.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = st.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PastelPill(
                                        text = when {
                                            st.skipped -> "Skipped"
                                            st.submitted -> "Locked In"
                                            else -> "Writing…"
                                        },
                                        containerColor = if (st.submitted && !st.skipped) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (st.submitted && !st.skipped) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (room.isHost && !st.submitted && !st.skipped) {
                                        TextButton(
                                            onClick = { onSkipPlayer(st.playerId) },
                                            modifier = Modifier.testTag("room_bs_skip_player_${st.playerId}")
                                        ) {
                                            Text("Skip")
                                        }
                                    }
                                }
                            }
                        }
                        if (room.isHost) {
                            OutlinedButton(
                                onClick = onForceToReview,
                                enabled = readyCount >= 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_bs_force_review_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compare Submitted Words Now")
                            }
                        }
                    }
                }
            }

            "REVIEW_ANSWERS" -> {
                val eval = bs.liveEvaluation
                LaunchedEffect(bs.roundNumber, bs.promptRevision, bs.phase) {
                    if (bs.answerGroups.any { it.pointsEach == 3 }) {
                        onPlaySting(GameStingKind.BLANK_SLATE_PAIR)
                    }
                }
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
                            if (selectedMergeGroupId != null && room.isHost) {
                                TextButton(onClick = { selectedMergeGroupId = null }) {
                                    Text("Cancel")
                                }
                            }
                        }
                        if (room.isHost) {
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
                                        text = if (selectedMergeGroupId != null) "TAP 2ND WORD TO MERGE" else "HOST ACTION REQUIRED",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = if (selectedMergeGroupId != null) {
                                            "Now tap a second word card to merge matching words together."
                                        } else {
                                            "1. Tap any 2 cards to merge matching words\n2. Tap the split icon on a name to separate it\n3. Tap \"Confirm & Award Points\" below to submit results"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Waiting for the Host to merge/split matches and confirm this round's points.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        bs.answerGroups.forEach { group ->
                            val isMergeSource = room.isHost && group.groupId == selectedMergeGroupId
                            val isExactPair = group.pointsEach == 3
                            val isCrowd = group.pointsEach == 1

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
                                    .let { mod ->
                                        if (room.isHost) {
                                            mod.clickable {
                                                val sel = selectedMergeGroupId
                                                when {
                                                    sel == null -> selectedMergeGroupId = group.groupId
                                                    sel == group.groupId -> selectedMergeGroupId = null
                                                    else -> {
                                                        onMergeGroups(sel, group.groupId)
                                                        selectedMergeGroupId = null
                                                    }
                                                }
                                            }
                                        } else {
                                            mod
                                        }
                                    }
                                    .testTag("room_bs_group_${group.groupId}")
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
                                                        end = if (room.isHost && group.size > 1) 4.dp else 10.dp,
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
                                                    if (room.isHost && group.size > 1) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(RoundedCornerShape(50))
                                                                .clickable {
                                                                    selectedMergeGroupId = null
                                                                    onSplitAnswer(group.groupId, member.playerId)
                                                                }
                                                                .testTag("room_bs_split_${member.playerId}"),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.CallSplit,
                                                                contentDescription = "Split ${member.playerName}",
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
                            val playerNames = bs.players.associateBy { it.id }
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
                                        text = if (threePtNames.isNotEmpty()) {
                                            "Exact Pairs (+3 pts): ${threePtNames.joinToString(", ")}"
                                        } else {
                                            "No exact pairs (+3) this round"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (onePtNames.isNotEmpty()) {
                                        Text(
                                            text = "Crowd Matches (+1 pt): ${onePtNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        if (room.isHost) {
                            Button(
                                onClick = onConfirmRound,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_bs_confirm_round_button"),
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

            "ROUND_RESULTS" -> {
                val rec = bs.lastRoundResult
                LaunchedEffect(bs.roundNumber, bs.promptRevision, bs.phase) {
                    val sting = when {
                        rec?.pairWinnerNames?.isNotEmpty() == true -> GameStingKind.BLANK_SLATE_PAIR
                        rec?.crowdWinnerNames?.isNotEmpty() == true -> GameStingKind.BLANK_SLATE_MATCH
                        else -> GameStingKind.BLANK_SLATE_MISS
                    }
                    onPlaySting(sting)
                }
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = when {
                                rec?.pairWinnerNames?.isNotEmpty() == true -> "Exact Pair Match!"
                                rec?.crowdWinnerNames?.isNotEmpty() == true -> "Crowd Match!"
                                else -> "No Matches — 0 Points"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (rec?.pairWinnerNames?.isNotEmpty() == true) {
                            Text(
                                text = "+3 pts to ${rec.pairWinnerNames.joinToString(", ")} (${rec.pairLabels.joinToString(", ")})",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (rec?.crowdWinnerNames?.isNotEmpty() == true) {
                            Text(
                                text = "+1 pt to ${rec.crowdWinnerNames.joinToString(", ")} (${rec.crowdLabels.joinToString(", ")})",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (rec?.groupsSummary?.isNotEmpty() == true) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rec.groupsSummary.forEach { line ->
                                        Text(text = line, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        if (rec?.tiebreakerTriggered == true) {
                            PastelPill(
                                text = "Sudden-Death Tiebreaker! Target raised to ${rec.winTargetAfter} pts",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (room.isHost) {
                            Button(
                                onClick = onNextRound,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_bs_next_round_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Next Cue (Round ${bs.roundNumber + 1})")
                            }
                        }
                    }
                }
            }

            "GAME_OVER" -> {
                LaunchedEffect(bs.phase, bs.roundNumber) {
                    onPlaySting(GameStingKind.GAME_OVER_FANFARE)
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
                            text = "${bs.winnerName.orEmpty()} Wins Blank Slate!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Reached ${bs.winTargetPoints}+ points after ${bs.roundNumber} rounds.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = { showStandingsSheet = true }) {
                            Text("View Full Standings")
                        }
                    }
                }
                if (room.isHost) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPlayAgain,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("room_bs_play_again_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Play Again")
                            }
                            OutlinedButton(
                                onClick = onEndRoom,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("room_bs_end_room_button")
                            ) {
                                Text("End Room")
                            }
                        }
                        OutlinedButton(
                            onClick = onSwitchGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_bs_switch_game_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch Game (Keep Same Circle)")
                        }
                    }
                }
            }
        }
    }
}
