package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.audio.GameStingKind
import com.example.data.room.ImposterRoomProjection
import com.example.data.room.RoomStateProjection
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.HoldToUnlockCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.components.SusSpyMascot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomImposterContent(
    room: RoomStateProjection,
    imp: ImposterRoomProjection,
    unlockedSecretKey: String?,
    onUnlockSecret: (String) -> Unit,
    onLockSecret: () -> Unit,
    onMarkReady: (Boolean) -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onStartDiscussion: () -> Unit,
    onRerollStarter: () -> Unit,
    onToggleMainQuestion: () -> Unit,
    onStartVoting: () -> Unit,
    onCastVote: (Boolean, List<String>) -> Unit,
    onLockResults: () -> Unit,
    onNextRound: () -> Unit,
    onSkipPrompt: () -> Unit = {},
    onSkipPlayer: (String) -> Unit = {},
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit,
    onEndRoom: () -> Unit,
    onPlaySting: (GameStingKind) -> Unit = {}
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val roleSecretKey = "imp_role_${imp.roundNumber}_${imp.promptRevision}"
    val isSecretUnlocked = unlockedSecretKey == roleSecretKey

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header Status Card
        PastelCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "YOU ARE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = room.myName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (imp.mode == "QUESTIONS") "Questions Mode" else "Words Mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PastelPill(
                        text = "Round ${imp.roundNumber}",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = imp.category.ifBlank { "Mixed" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (room.isHost && imp.phase in listOf("ROLE_VIEW", "DISCUSSION", "VOTING")) {
            OutlinedButton(
                onClick = onSkipPrompt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("room_imp_skip_prompt_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (imp.mode == "QUESTIONS") "Skip to Next Question" else "Skip to Next Word")
            }
        }

        when (imp.phase) {
            "ROLE_VIEW" -> {
                if (!isSecretUnlocked) {
                    HoldToUnlockCard(
                        resetKey = roleSecretKey,
                        title = "Hold to Reveal Your Role",
                        subtitle = if (imp.mode == "QUESTIONS") {
                            "Shows only your personal question — keep nearby eyes away"
                        } else {
                            "Keeps your secret word or Imposter status hidden from nearby players"
                        },
                        onUnlocked = { onUnlockSecret(roleSecretKey) },
                        testTag = "room_imp_hold_role_card"
                    )
                } else {
                    if (imp.mode == "QUESTIONS") {
                        // In Questions mode, isMeImposter stays hidden until RESULTS
                        var answerDraft by remember(imp.roundNumber, imp.promptRevision, imp.mySubmittedAnswer) {
                            mutableStateOf(imp.mySubmittedAnswer.orEmpty())
                        }
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            borderColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PastelPill(
                                        text = "Your Secret Question",
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                    TextButton(
                                        onClick = onLockSecret,
                                        modifier = Modifier.testTag("room_imp_hide_role_button")
                                    ) {
                                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hide")
                                    }
                                }
                                Text(
                                    text = imp.myQuestion.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Answer honestly (or playfully!) so your response blends in once everyone hears the group question.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                                OutlinedTextField(
                                    value = answerDraft,
                                    onValueChange = { if (it.length <= 80) answerDraft = it },
                                    label = { Text("Your Private Answer") },
                                    placeholder = { Text("Type short answer (max 80 chars)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            keyboardController?.hide()
                                            if (answerDraft.isNotBlank()) {
                                                onSubmitAnswer(answerDraft.trim())
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("room_imp_answer_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (!imp.mySubmittedAnswer.isNullOrBlank()) {
                                            "Saved: “${imp.mySubmittedAnswer}”"
                                        } else {
                                            "${answerDraft.length}/80"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            keyboardController?.hide()
                                            onSubmitAnswer(answerDraft.trim())
                                        },
                                        enabled = answerDraft.trim().isNotEmpty(),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("room_imp_submit_answer_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (imp.mySubmittedAnswer.isNullOrBlank()) "Save Answer" else "Update")
                                    }
                                }
                            }
                        }
                    } else {
                        val isImp = imp.isMeImposter == true
                        PastelCard(
                            containerColor = if (isImp) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            },
                            borderColor = if (isImp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PastelPill(
                                        text = if (isImp) "IMPOSTER" else "CREW MEMBER",
                                        containerColor = if (isImp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                        contentColor = if (isImp) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondary
                                    )
                                    TextButton(
                                        onClick = onLockSecret,
                                        modifier = Modifier.testTag("room_imp_hide_role_button")
                                    ) {
                                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hide")
                                    }
                                }
                                if (isImp) {
                                    Text(
                                        text = "You are an IMPOSTER!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "CATEGORY HINT",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = imp.category.ifBlank { "Mixed" },
                                                style = MaterialTheme.typography.displaySmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Listen closely to everyone's clues and blend in without knowing the exact word.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Text(
                                            text = "Category: ${imp.category.ifBlank { "Mixed" }}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                    Text(
                                        text = imp.myWord.orEmpty(),
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Give a clever clue without making it too obvious!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Button(
                                    onClick = { onMarkReady(!imp.isMeReady) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("room_imp_ready_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (imp.isMeReady) {
                                            MaterialTheme.colorScheme.surface
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        contentColor = if (imp.isMeReady) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimary
                                        }
                                    )
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (imp.isMeReady) "Ready ✓ (Tap to undo)" else "I'm Ready")
                                }
                            }
                        }
                    }
                }

                // Live Readiness Checklist
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val readyCount = imp.playerStatuses.count {
                            if (imp.mode == "QUESTIONS") it.answerSubmitted else it.ready
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (imp.mode == "QUESTIONS") "Private Answers" else "Player Check-In",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            PastelPill(text = "$readyCount/${imp.playerStatuses.size} ready")
                        }
                        imp.playerStatuses.forEach { st ->
                            val done = if (imp.mode == "QUESTIONS") st.answerSubmitted else st.ready
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CircleOrderBadge(number = st.seatIndex + 1)
                                    Text(
                                        text = st.playerName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PastelPill(
                                        text = when {
                                            st.skipped -> "Skipped"
                                            done && imp.mode == "QUESTIONS" -> "Answered"
                                            done -> "Ready"
                                            else -> "Peeking…"
                                        },
                                        containerColor = if (done && !st.skipped) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (done && !st.skipped) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (room.isHost && !done && !st.skipped) {
                                        TextButton(
                                            onClick = { onSkipPlayer(st.playerId) },
                                            modifier = Modifier.testTag("room_imp_skip_player_${st.playerId}")
                                        ) {
                                            Text("Skip")
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = onStartDiscussion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("room_imp_start_discussion_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Start Discussion")
                        }
                    }
                }
            }

            "DISCUSSION" -> {
                PastelCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SusSpyMascot(variant = "investigate", size = 58.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                PastelPill(
                                    text = "Discussion Time",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "STARTS FIRST",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = imp.startingPlayerName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Go around the circle and spot who sounds sus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (room.isHost) {
                                OutlinedButton(
                                    onClick = onRerollStarter,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("room_imp_reroll_starter_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reroll starter", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reroll")
                                }
                            }
                        }
                    }
                }

                // Order of Play (visible to Host and Guests alike)
                val sortedStatuses = remember(imp.playerStatuses) {
                    imp.playerStatuses.sortedBy { it.seatIndex }
                }
                val startIdx = remember(sortedStatuses, imp.startingPlayerId) {
                    sortedStatuses.indexOfFirst { it.playerId == imp.startingPlayerId }.coerceAtLeast(0)
                }
                val orderedPlayers = remember(sortedStatuses, startIdx) {
                    if (sortedStatuses.isEmpty()) emptyList()
                    else sortedStatuses.drop(startIdx) + sortedStatuses.take(startIdx)
                }
                if (orderedPlayers.isNotEmpty()) {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Order of Play",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                PastelPill(text = "${orderedPlayers.size} players")
                            }
                            orderedPlayers.forEachIndexed { turnIdx, st ->
                                val isFirst = turnIdx == 0
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isFirst) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isFirst) 1.5.dp else 1.dp,
                                        color = if (isFirst) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircleOrderBadge(number = turnIdx + 1)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = st.playerName + if (st.playerId == room.myPlayerId) " (You)" else "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (imp.mode == "QUESTIONS" && imp.mainQuestionRevealed && !st.submittedAnswer.isNullOrBlank()) {
                                                Text(
                                                    text = "Answer: “${st.submittedAnswer}”",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (st.skipped) {
                                            PastelPill(
                                                text = "Skipped",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else if (isFirst) {
                                            PastelPill(
                                                text = "First",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Text(
                                                text = "Turn ${turnIdx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (room.isHost && !st.skipped) {
                                            TextButton(
                                                onClick = { onSkipPlayer(st.playerId) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("room_imp_disc_skip_${st.playerId}")
                                            ) {
                                                Text("Skip")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Questions Mode Reveal Toggle & Answers Board
                if (imp.mode == "QUESTIONS") {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "Group Question & Answers",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (room.isHost) {
                                    OutlinedButton(
                                        onClick = onToggleMainQuestion,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("room_imp_toggle_question_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (imp.mainQuestionRevealed) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (imp.mainQuestionRevealed) "Hide Question" else "Reveal Group Question")
                                    }
                                }
                            }
                            if (imp.mainQuestionRevealed && !imp.mainQuestion.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "REAL GROUP QUESTION",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = imp.mainQuestion,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                imp.playerStatuses.forEach { st ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = st.playerName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = st.submittedAnswer?.let { "“$it”" } ?: "—",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Tap Reveal Group Question above to show everyone the real question alongside all submitted answers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (room.isHost) {
                    Button(
                        onClick = onStartVoting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("room_imp_start_vote_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.HowToVote, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Start Group Vote")
                    }
                }
            }

            "VOTING" -> {
                var selectedIds by remember(imp.roundNumber, imp.promptRevision, imp.myVoteSuspectIds) {
                    mutableStateOf(imp.myVoteSuspectIds.toSet())
                }
                var noImposters by remember(imp.roundNumber, imp.promptRevision, imp.myVoteNoImposters) {
                    mutableStateOf(imp.myVoteNoImposters)
                }

                if (imp.mode == "QUESTIONS" && !imp.mainQuestion.isNullOrBlank()) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "GROUP QUESTION",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = imp.mainQuestion,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cast Your Secret Vote",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (imp.mode == "QUESTIONS") {
                                "Review each player's answer below, then tap one or more suspects — or choose No Imposters."
                            } else {
                                "Tap one or more suspects — or choose No Imposters if you think everyone was innocent."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        room.seats.forEach { seat ->
                            val isSelected = !noImposters && seat.playerId in selectedIds
                            val seatStatus = imp.playerStatuses.firstOrNull { it.playerId == seat.playerId }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        noImposters = false
                                        selectedIds = if (seat.playerId in selectedIds) {
                                            selectedIds - seat.playerId
                                        } else {
                                            selectedIds + seat.playerId
                                        }
                                    }
                                    .testTag("room_imp_suspect_${seat.playerId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CircleOrderBadge(number = seat.seatIndex + 1)
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = seat.playerName + if (seat.playerId == room.myPlayerId) " (You)" else "",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (imp.mode == "QUESTIONS") {
                                                Text(
                                                    text = seatStatus?.submittedAnswer?.takeIf { it.isNotBlank() }?.let { "“$it”" }
                                                        ?: if (seatStatus?.skipped == true) "Skipped" else "No answer",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (isSelected) {
                                        Spacer(Modifier.width(8.dp))
                                        PastelPill(
                                            text = "Suspect",
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (noImposters) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (noImposters) 2.dp else 1.dp,
                                color = if (noImposters) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    noImposters = !noImposters
                                    if (noImposters) selectedIds = emptySet()
                                }
                                .testTag("room_imp_no_imposters_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No Imposters (Everyone is Crew)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (noImposters) {
                                    PastelPill(
                                        text = "Selected",
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onCastVote(noImposters, selectedIds.toList()) },
                            enabled = noImposters || selectedIds.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("room_imp_cast_vote_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.HowToVote, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (imp.hasVoted) "Update Vote" else "Lock In Vote")
                        }
                    }
                }

                // Vote Tally Progress
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val votedCount = imp.playerStatuses.count { it.hasVoted }
                        Text(
                            text = "Ballots In: $votedCount/${imp.playerStatuses.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            imp.playerStatuses.forEach { st ->
                                PastelPill(
                                    text = st.playerName + when {
                                        st.skipped -> " (Skip)"
                                        st.hasVoted -> " ✓"
                                        else -> " …"
                                    },
                                    containerColor = if (st.hasVoted && !st.skipped) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (st.hasVoted && !st.skipped) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        if (room.isHost) {
                            Button(
                                onClick = onLockResults,
                                enabled = votedCount >= 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("room_imp_lock_results_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Reveal Results")
                            }
                        }
                    }
                }
            }

            "RESULTS" -> {
                val res = imp.results
                val crewWon = res?.crewWon == true

                // Short comedic sting ONLY on result reveal (NO music in Imposter)
                LaunchedEffect(imp.roundNumber, imp.phase, crewWon) {
                    onPlaySting(
                        if (crewWon) GameStingKind.IMPOSTER_CAUGHT else GameStingKind.IMPOSTER_ESCAPED
                    )
                }

                PastelCard(
                    containerColor = if (crewWon) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    borderColor = if (crewWon) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SusSpyMascot(
                            variant = if (crewWon) "caught" else "escaped",
                            size = 76.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PastelPill(
                                text = if (crewWon) "Crew Victory" else "Imposter Victory",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = res?.headline ?: "Round Complete",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (!res?.subline.isNullOrBlank()) {
                                Text(
                                    text = res!!.subline,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Word / Questions Reveal
                if (imp.mode == "WORDS" && !imp.secretWord.isNullOrBlank()) {
                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PastelPill(text = "Secret Word · ${imp.category}")
                            Text(
                                text = imp.secretWord,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (imp.mode == "QUESTIONS") {
                    if (!imp.mainQuestion.isNullOrBlank()) {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PastelPill(
                                    text = "Group Question",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                                Text(
                                    text = imp.mainQuestion,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (!imp.imposterQuestion.isNullOrBlank()) {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PastelPill(
                                    text = "Imposter's Question",
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                )
                                Text(
                                    text = imp.imposterQuestion,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Role & Vote Breakdown
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Role & Vote Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        imp.playerStatuses.forEach { st ->
                            val isImp = st.isImposter == true
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isImp) {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            CircleOrderBadge(number = st.seatIndex + 1)
                                            Text(
                                                text = st.playerName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (st.wasAccused) {
                                                PastelPill(text = "Accused")
                                            }
                                            PastelPill(
                                                text = if (isImp) "Imposter" else "Crew",
                                                containerColor = if (isImp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (isImp) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    if (imp.mode == "QUESTIONS" && !st.submittedAnswer.isNullOrBlank()) {
                                        Text(
                                            text = "Answer: “${st.submittedAnswer}”",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (st.voteCount > 0) {
                                        Text(
                                            text = "${st.voteCount} vote(s): ${st.voters.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (res != null && res.noImpostersVotes > 0) {
                            Text(
                                text = "Voted No Imposters (${res.noImpostersVotes}): ${res.noImpostersVoterNames.joinToString(", ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Host Round Actions
                if (room.isHost) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onNextRound,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("room_imp_next_round_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Next Round")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPlayAgain,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_imp_play_again_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play Again")
                            }
                            OutlinedButton(
                                onClick = onSwitchGame,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_imp_switch_game_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Game")
                            }
                        }
                        TextButton(
                            onClick = onEndRoom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_imp_end_room_button")
                        ) {
                            Text("End Room", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
