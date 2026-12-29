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
import com.example.audio.RoomChimePreferences
import com.example.data.model.HERD_MENTALITY_MAX_ANSWER_LEN
import com.example.data.room.HerdMentalityRoomProjection
import com.example.data.room.RoomStateProjection
import com.example.ui.components.HerdCowStackHud
import com.example.ui.components.HerdStandingDisplay
import com.example.ui.components.HerdStandingsBottomSheet
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomHerdMentalityContent(
    room: RoomStateProjection,
    hm: HerdMentalityRoomProjection,
    onSubmitAnswer: (String) -> Unit,
    onForceToReview: () -> Unit,
    onMergeGroups: (String, String) -> Unit,
    onSplitAnswer: (String, String) -> Unit,
    onConfirmRound: () -> Unit,
    onNextRound: () -> Unit,
    onSkipQuestion: () -> Unit = {},
    onSkipPlayer: (String) -> Unit = {},
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit = {},
    onEndRoom: () -> Unit,
    externalMooEnabled: Boolean? = null,
    onExternalMooEnabledChange: ((Boolean) -> Unit)? = null,
    onPlaySting: (GameStingKind) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mooPlayer = remember { PinkCowMooPlayer() }
    var localMooEnabled by remember { mutableStateOf(PinkCowSoundPreferences.isMooEnabled(context)) }
    val mooEnabled = externalMooEnabled ?: localMooEnabled
    val hapticsEnabled = remember { RoomChimePreferences.isHapticsEnabled(context) }
    var isMooing by remember { mutableStateOf(false) }
    var previousWasHolder by remember { mutableStateOf(false) }
    var showStandingsSheet by remember { mutableStateOf(false) }
    var selectedMergeGroupId by remember(hm.roundNumber, hm.promptRevision, hm.phase) { mutableStateOf<String?>(null) }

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
        onDispose { mooPlayer.release() }
    }

    // Immediate loud Moo when this player newly receives the Pink Cow
    LaunchedEffect(hm.isMePinkCowHolder) {
        if (hm.isMePinkCowHolder && !previousWasHolder) {
            previousWasHolder = true
            if (mooEnabled) {
                mooPlayer.playRandomMoo(context, hapticsEnabled)
            }
            isMooing = true
            delay(1600L)
            isMooing = false
        } else if (!hm.isMePinkCowHolder) {
            previousWasHolder = false
        }
    }

    // Ongoing random cow mooing with different voices while holding the Pink Cow
    LaunchedEffect(hm.isMePinkCowHolder, mooEnabled, hm.phase) {
        if (hm.isMePinkCowHolder && mooEnabled && hm.phase != "SETUP") {
            while (true) {
                delay(Random.nextLong(12_000L, 26_000L))
                mooPlayer.playRandomMoo(context, hapticsEnabled)
                isMooing = true
                delay(1500L)
                isMooing = false
            }
        }
    }

    val mePlayer = remember(hm.players, room.myPlayerId) {
        hm.players.firstOrNull { it.id == room.myPlayerId }
    }
    val standingsList = remember(hm.players) {
        hm.players.map { p ->
            HerdStandingDisplay(
                id = p.id,
                name = p.name,
                cows = p.cows,
                roundsWon = p.roundsWon,
                hasPinkCow = p.hasPinkCow
            )
        }
    }

    if (showStandingsSheet) {
        HerdStandingsBottomSheet(
            players = standingsList,
            winTargetCows = hm.winTargetCows,
            pinkCowHolderId = hm.pinkCowHolderId,
            myPlayerId = room.myPlayerId,
            onDismiss = { showStandingsSheet = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Always-visible Live Personal Cow Stack + Silly Pink Cow Companion / Holder Pill + Standings Trigger
        HerdCowStackHud(
            myName = room.myName,
            myCows = mePlayer?.cows ?: 0,
            winTargetCows = hm.winTargetCows,
            pinkCowHolderName = hm.pinkCowHolderName,
            isMePinkCowHolder = hm.isMePinkCowHolder,
            playersCount = hm.players.size,
            isMooing = isMooing,
            mooEnabled = mooEnabled,
            onToggleMooSound = {
                val next = !mooEnabled
                localMooEnabled = next
                PinkCowSoundPreferences.setMooEnabled(context, next)
                onExternalMooEnabledChange?.invoke(next)
                if (next) triggerInteractiveMoo()
            },
            onTapCowMoo = ::triggerInteractiveMoo,
            onExpandStandings = { showStandingsSheet = true }
        )

        // Round Prompt Card
        if (hm.question.isNotBlank() && hm.phase != "GAME_OVER") {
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
                            text = "Round ${hm.roundNumber}",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        PastelPill(
                            text = "First to ${hm.winTargetCows} Cows",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = hm.question,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (room.isHost && hm.phase in listOf("WRITE_ANSWERS", "REVIEW_ANSWERS")) {
            OutlinedButton(
                onClick = onSkipQuestion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("room_hm_skip_question_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Skip to Next Question")
            }
        }

        when (hm.phase) {
            "WRITE_ANSWERS" -> {
                var answerDraft by remember(hm.roundNumber, hm.promptRevision, hm.questionId, hm.mySubmittedAnswer) {
                    mutableStateOf(hm.mySubmittedAnswer.orEmpty())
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
                                text = "Your Answer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (hm.hasSubmitted) {
                                PastelPill(
                                    text = "Locked: ${hm.mySubmittedAnswer.orEmpty()}",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        OutlinedTextField(
                            value = answerDraft,
                            onValueChange = { raw ->
                                answerDraft = if (raw.length > HERD_MENTALITY_MAX_ANSWER_LEN) {
                                    raw.take(HERD_MENTALITY_MAX_ANSWER_LEN)
                                } else {
                                    raw
                                }
                            },
                            label = { Text("Match the herd in 1–3 words") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (answerDraft.isNotBlank()) onSubmitAnswer(answerDraft) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_hm_answer_input")
                        )
                        Button(
                            onClick = { onSubmitAnswer(answerDraft) },
                            enabled = answerDraft.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("room_hm_submit_answer_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (hm.hasSubmitted) "Update Answer" else "Lock In Answer")
                        }
                    }
                }

                // Live Player Submission Statuses
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val readyCount = hm.submissionStatuses.count { it.submitted }
                        Text(
                            text = "Herd Answers ($readyCount/${hm.submissionStatuses.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        hm.submissionStatuses.forEach { st ->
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
                                            else -> "Thinking…"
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
                                            modifier = Modifier.testTag("room_hm_skip_player_${st.playerId}")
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
                                    .testTag("room_hm_force_review_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compare Submitted Answers Now")
                            }
                        }
                    }
                }
            }

            "REVIEW_ANSWERS" -> {
                val eval = hm.liveEvaluation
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
                                text = "Compare & Merge Herd",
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
                                        text = if (selectedMergeGroupId != null) "TAP 2ND CARD TO MERGE" else "HOST ACTION REQUIRED",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = if (selectedMergeGroupId != null) {
                                            "Now tap a second group card to merge matching answers together."
                                        } else {
                                            "1. Tap any 2 cards to merge matching answers\n2. Tap the split icon on a name to separate it\n3. Tap \"Confirm & Award Cows\" below to submit results"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Waiting for the Host to merge/split matches and confirm this round's cows.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        hm.answerGroups.forEach { group ->
                            val isMergeSource = room.isHost && group.groupId == selectedMergeGroupId
                            val isMajority = eval?.winningGroupId == group.groupId
                            val isPinkTarget =
                                group.size == 1 && eval?.pinkCowRecipientId == group.members.firstOrNull()?.playerId

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isMergeSource -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                    isMajority -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    isPinkTarget -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isMergeSource || isMajority || isPinkTarget) 2.dp else 1.dp,
                                    color = when {
                                        isMergeSource -> MaterialTheme.colorScheme.primary
                                        isMajority -> MaterialTheme.colorScheme.secondary
                                        isPinkTarget -> MaterialTheme.colorScheme.tertiary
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
                                    .testTag("room_hm_group_${group.groupId}")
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
                                                    text = "+1 Cow",
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            } else if (isPinkTarget) {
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
                                                                .testTag("room_hm_split_${member.playerId}"),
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
                                        text = when {
                                            eval.cowWinnerNames.isNotEmpty() ->
                                                "Live Majority: +1 Cow to ${eval.cowWinnerNames.joinToString(", ")}"
                                            eval.isMajorityTie -> "Majority tied — 0 cows awarded"
                                            else -> "All unique — 0 cows awarded"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = when {
                                            eval.pinkCowRecipientName != null ->
                                                "Pink Cow transfers to ${eval.pinkCowRecipientName}"
                                            eval.nextPinkCowHolderName != null ->
                                                "Pink Cow stays with ${eval.nextPinkCowHolderName}"
                                            else -> "Pink Cow stays in the Barn"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (room.isHost) {
                            Button(
                                onClick = onConfirmRound,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_hm_confirm_round_button"),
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

            "ROUND_RESULTS" -> {
                val rec = hm.lastRoundResult
                LaunchedEffect(hm.roundNumber, hm.promptRevision, hm.phase) {
                    if (!hm.isMePinkCowHolder && rec?.cowWinnerNames?.isNotEmpty() == true) {
                        onPlaySting(GameStingKind.HERD_WIN_ROUND)
                    }
                }
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (rec?.cowWinnerNames?.isNotEmpty() == true) {
                                "Herd Match: \"${rec.winningLabel}\""
                            } else if (rec?.isMajorityTie == true) {
                                "Majority Tied — 0 Cows"
                            } else {
                                "No Matches — 0 Cows"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (rec?.cowWinnerNames?.isNotEmpty() == true) {
                            Text(
                                text = "+1 Cow awarded to ${rec.cowWinnerNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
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
                                    rec?.pinkCowRecipientName != null ->
                                        "MOOO! ${rec.pinkCowRecipientName} stood alone and got the Pink Cow!"
                                    rec?.pinkCowHolderNameAfter != null ->
                                        "Pink Cow stays with ${rec.pinkCowHolderNameAfter}."
                                    else -> "Pink Cow stays in the Barn."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        if (rec?.tiebreakerTriggered == true) {
                            PastelPill(
                                text = "Tiebreaker! Target raised to ${rec.winTargetAfter} Cows",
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
                                    .testTag("room_hm_next_round_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Next Round")
                            }
                        }
                    }
                }
            }

            "GAME_OVER" -> {
                LaunchedEffect(hm.phase, hm.roundNumber) {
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
                            text = "${hm.winnerName.orEmpty()} Wins the Herd!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Finished Pink-Cow-free at ${hm.winTargetCows}+ cows after ${hm.roundNumber} rounds.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = { showStandingsSheet = true }) {
                            Text("View Full Herd Standings")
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
                                    .testTag("room_hm_play_again_button")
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
                                    .testTag("room_hm_end_room_button")
                            ) {
                                Text("End Room")
                            }
                        }
                        OutlinedButton(
                            onClick = onSwitchGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_hm_switch_game_button")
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
