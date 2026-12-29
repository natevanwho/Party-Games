package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.audio.GameStingKind
import com.example.data.model.areJustOneWordsSimilar
import com.example.data.model.cluesMatchMysteryWord
import com.example.data.model.getJustOneClueValidationError
import com.example.data.model.isHyphenatedJustOneClue
import com.example.data.model.isSingleWordClueValid
import com.example.data.room.JustOneRoomClue
import com.example.data.room.JustOneRoomProjection
import com.example.data.room.JustOneRoomSurvivingClue
import com.example.data.room.RoomStateProjection
import com.example.ui.components.CanceledRubberStamp
import com.example.ui.components.HoldToUnlockCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomJustOneContent(
    room: RoomStateProjection,
    jo: JustOneRoomProjection,
    unlockedSecretKey: String?,
    onUnlockSecret: (String) -> Unit,
    onLockSecret: () -> Unit,
    onPickSlot: (Int) -> Unit,
    onSubmitClues: (List<String>) -> Unit,
    onSkipWriter: (String) -> Unit,
    onSkipGuesser: () -> Unit = {},
    onForceReview: () -> Unit,
    onToggleClue: (String) -> Unit,
    onConfirmClues: () -> Unit,
    onRecordOutcome: (String) -> Unit,
    onNextCard: () -> Unit,
    onSkipCard: () -> Unit = {},
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit = {},
    onEndRoom: () -> Unit,
    onPlaySting: (GameStingKind) -> Unit = {}
) {
    val cardSecretKey = "jo_card_${jo.cardNumberInGame}_${jo.promptRevision}_${jo.guesserSeatIndex}"
    val isSecretUnlocked = unlockedSecretKey == cardSecretKey
    val correctCount = remember(jo.history) { jo.history.count { it.outcome == "CORRECT" } }
    val wrongCount = remember(jo.history) { jo.history.count { it.outcome == "WRONG" } }
    val skippedCount = remember(jo.history) { jo.history.count { it.outcome == "SKIPPED" } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Score & Guesser Status Header (Correct / Wrong / Left visible to Host and Guests)
        PastelCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            text = if (jo.isGuesser) "GUESSER (YOU)" else "CURRENT GUESSER",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = jo.guesserName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Card ${jo.cardNumberInGame} of ${jo.deckTotalCards} · You: ${room.myName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PastelPill(
                        text = "Left ${jo.deckRemaining}",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PastelPill(
                        text = "Correct: $correctCount",
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                    PastelPill(
                        text = "Wrong: $wrongCount",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (skippedCount > 0) {
                        PastelPill(
                            text = "Skipped: $skippedCount",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PastelPill(
                        text = "Left: ${jo.deckRemaining}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (room.isHost && jo.phase in listOf("PICK_NUMBER", "WRITE_CLUES", "REVIEW_CLUES", "GUESS_WORD")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSkipCard,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("room_jo_skip_card_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip Word")
                }
                if (jo.phase in listOf("PICK_NUMBER", "WRITE_CLUES")) {
                    OutlinedButton(
                        onClick = onSkipGuesser,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("room_jo_skip_guesser_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Skip Guesser")
                    }
                }
            }
        }

        when (jo.phase) {
            "PICK_NUMBER" -> {
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (jo.isGuesser) {
                            Text(
                                text = "You Are the Guesser!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pick a mystery word slot 1–5 blind. Everyone else will see only that word and write 1-word clues.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Waiting for ${jo.guesserName}…",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${jo.guesserName} is picking slot 1–5 on their phone. Or if they called out a number, tap it here as Host:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            (0..4).forEach { slotIdx ->
                                Button(
                                    onClick = { onPickSlot(slotIdx) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(54.dp)
                                        .testTag("room_jo_slot_${slotIdx + 1}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = if (jo.isGuesser) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    } else {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                ) {
                                    Text(
                                        text = "#${slotIdx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "WRITE_CLUES" -> {
                if (jo.isGuesser) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PastelPill(
                                text = "Your Turn to Guess",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                            Text(
                                text = "You Are Guessing This Turn!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "A mystery word was assigned automatically. Look away while everyone else enters secret 1-word clues (no acronyms or unnatural hyphenated words) on their phones.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Host Privacy Shield for Mystery Word
                    if (!isSecretUnlocked) {
                        HoldToUnlockCard(
                            resetKey = cardSecretKey,
                            title = "Hold to Reveal Mystery Word",
                            subtitle = "Keeps the word hidden if ${jo.guesserName} is nearby",
                            onUnlocked = { onUnlockSecret(cardSecretKey) },
                            testTag = "room_jo_hold_word"
                        )
                    } else {
                        PastelCard(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            borderColor = MaterialTheme.colorScheme.secondary,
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
                                        text = jo.mysteryCategory ?: "Mystery Word",
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.secondary
                                    )
                                    TextButton(
                                        onClick = onLockSecret,
                                        modifier = Modifier.testTag("room_jo_hide_word_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hide")
                                    }
                                }
                                Text(
                                    text = jo.mysteryWord.orEmpty(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // Clue Entry Card for Host Writer
                    var clue1 by remember(jo.cardNumberInGame, jo.promptRevision, jo.guesserSeatIndex, jo.myClues) {
                        mutableStateOf(jo.myClues.getOrNull(0).orEmpty())
                    }
                    var clue2 by remember(jo.cardNumberInGame, jo.promptRevision, jo.guesserSeatIndex, jo.myClues) {
                        mutableStateOf(jo.myClues.getOrNull(1).orEmpty())
                    }
                    LaunchedEffect(jo.cardNumberInGame, jo.promptRevision, jo.guesserSeatIndex) {
                        clue1 = jo.myClues.getOrNull(0).orEmpty()
                        clue2 = jo.myClues.getOrNull(1).orEmpty()
                    }

                    val clue1Trim = clue1.trim()
                    val clue2Trim = clue2.trim()
                    val mysteryStr = jo.mysteryWord.orEmpty()
                    val clue1Error = if (clue1Trim.isNotEmpty()) {
                        getJustOneClueValidationError(clue1Trim, mysteryStr)
                    } else {
                        null
                    }
                    val clue2Error = if (jo.cluesPerWriter == 2 && clue2Trim.isNotEmpty()) {
                        getJustOneClueValidationError(clue2Trim, mysteryStr)
                    } else {
                        null
                    }
                    val clue1Valid = clue1Trim.isNotEmpty() && clue1Error == null
                    val clue2Valid = jo.cluesPerWriter < 2 || (clue2Trim.isNotEmpty() && clue2Error == null)
                    val twoCluesSameStem = jo.cluesPerWriter == 2 &&
                        clue1Valid && clue2Valid &&
                        areJustOneWordsSimilar(clue1Trim, clue2Trim)
                    val clue1MatchesMystery = clue1Valid && mysteryStr.isNotBlank() &&
                        cluesMatchMysteryWord(clue1Trim, mysteryStr)
                    val clue2MatchesMystery = jo.cluesPerWriter == 2 && clue2Valid && mysteryStr.isNotBlank() &&
                        cluesMatchMysteryWord(clue2Trim, mysteryStr)
                    val cluesValid = clue1Valid && clue2Valid && !twoCluesSameStem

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
                                    text = if (jo.cluesPerWriter == 2) "Your 2 Secret Clues" else "Your 1-Word Clue",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (jo.myCluesSubmitted) {
                                    PastelPill(
                                        text = "Submitted",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "Rules: Only 1-word clues · No spaces, acronyms, or unnatural hyphenated words.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = clue1,
                                onValueChange = { clue1 = it },
                                label = { Text(if (jo.cluesPerWriter == 2) "Clue 1 (1 legal word)" else "1-word clue") },
                                placeholder = { Text("No spaces, acronyms, or hyphens") },
                                singleLine = true,
                                isError = clue1Error != null,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_jo_clue_1_input")
                            )
                            if (clue1Error != null) {
                                Text(
                                    text = clue1Error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (clue1MatchesMystery) {
                                Text(
                                    text = "Heads up: matches the mystery word and will auto-cancel in Review.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            if (jo.cluesPerWriter == 2) {
                                OutlinedTextField(
                                    value = clue2,
                                    onValueChange = { clue2 = it },
                                    label = { Text("Clue 2 (1 legal word)") },
                                    placeholder = { Text("No spaces, acronyms, or hyphens") },
                                    singleLine = true,
                                    isError = clue2Error != null,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("room_jo_clue_2_input")
                                )
                                if (clue2Error != null) {
                                    Text(
                                        text = clue2Error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else if (clue2MatchesMystery) {
                                    Text(
                                        text = "Heads up: matches the mystery word and will auto-cancel in Review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                if (twoCluesSameStem) {
                                    Text(
                                        text = "Not allowed: Your two clues match each other! Enter two different legal 1-word clues.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val list = if (jo.cluesPerWriter == 2) listOf(clue1Trim, clue2Trim) else listOf(clue1Trim)
                                    onSubmitClues(list)
                                },
                                enabled = cluesValid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("room_jo_submit_clues_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Text(if (jo.myCluesSubmitted) "Update Clues" else "Submit Secret Clues")
                            }
                        }
                    }
                }

                // Writer Progress + Host Skip / Force Review
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Writer Status",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        jo.writerStatuses.forEach { w ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = w.name, style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PastelPill(
                                        text = when {
                                            w.skipped -> "Skipped"
                                            w.cluesSubmitted -> "Ready"
                                            else -> "Writing…"
                                        },
                                        containerColor = if (w.cluesSubmitted) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (w.cluesSubmitted) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (room.isHost && !w.cluesSubmitted) {
                                        TextButton(
                                            onClick = { onSkipWriter(w.playerId) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("room_jo_skip_${w.playerId}")
                                        ) {
                                            Text("Skip")
                                        }
                                    }
                                }
                            }
                        }
                        if (room.isHost) {
                            OutlinedButton(
                                onClick = onForceReview,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_jo_force_review_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Force Advance to Clue Review")
                            }
                        }
                    }
                }
            }

            "REVIEW_CLUES" -> {
                val canReview = jo.canReviewClues
                val isTeamReview = canReview && jo.hostIsGuesser
                if (jo.isGuesser) {
                    PastelCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (room.isHost) {
                                PastelPill(
                                    text = "TEAM IS REVIEWING",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                            Text(
                                text = if (room.isHost) "Your Team Is Filtering Clues" else "Host Is Reviewing Clues",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (room.isHost) {
                                    "You're guessing this round! Your teammates can filter duplicates and submit the valid clues to you — discuss who's doing it. Your screen will update automatically."
                                } else {
                                    "Waiting for the Host to check matches and submit the valid clues to your screen. It will update automatically!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (room.isHost) {
                                OutlinedButton(
                                    onClick = onConfirmClues,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("room_jo_confirm_clues_blind_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.DoneAll, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Emergency: Send Auto-Checked Clues (Don't Peek)")
                                }
                            }
                        }
                    }
                } else if (!isSecretUnlocked) {
                    HoldToUnlockCard(
                        resetKey = "${cardSecretKey}_review",
                        title = when {
                            isTeamReview -> "Team Action: Hold to Filter Clues"
                            canReview -> "Host Action: Hold to Check Clues"
                            else -> "Hold to Review All Clues"
                        },
                        subtitle = when {
                            isTeamReview -> "${jo.guesserName} (Host) is guessing — pick 1 teammate to cancel duplicates & submit"
                            canReview -> "Check matches & cancel duplicates, then submit to ${jo.guesserName}"
                            else -> "Double-check duplicates without letting ${jo.guesserName} peek"
                        },
                        onUnlocked = { onUnlockSecret(cardSecretKey) },
                        testTag = "room_jo_hold_review"
                    )
                } else {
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Review Clues (${jo.mysteryWord.orEmpty()})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!canReview) {
                                        Text(
                                            text = "Only the Host can cancel, restore, or submit clues to ${jo.guesserName}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = onLockSecret) {
                                    Text("Hide")
                                }
                            }
                            if (canReview) {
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
                                            text = if (isTeamReview) "TEAM ACTION — PICK 1 REVIEWER" else "HOST ACTION REQUIRED",
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Text(
                                            text = if (isTeamReview) {
                                                "${jo.guesserName} (Host) is guessing! Decide who on the team is filtering:\n1. Tap any matching or invalid clue to cancel or restore it\n2. Double-check duplicates, plurals & spelling\n3. Tap \"Confirm & Submit Clues to ${jo.guesserName}\" below"
                                            } else {
                                                "1. Tap any matching or invalid clue to cancel or restore it\n2. Double-check duplicates, plurals & spelling\n3. Tap \"Confirm & Submit Clues to ${jo.guesserName}\" below"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            if (jo.reviewClues.isEmpty()) {
                                Text(
                                    text = "No clues submitted this round.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LaunchedEffect(jo.cardNumberInGame, jo.promptRevision, jo.phase) {
                                    if (jo.reviewClues.any { it.isCanceled }) {
                                        onPlaySting(GameStingKind.JUST_ONE_CANCEL)
                                    }
                                }
                                jo.reviewClues.forEach { clue ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .let { base ->
                                                if (canReview) {
                                                    base.clickable {
                                                        if (!clue.isCanceled) {
                                                            onPlaySting(GameStingKind.JUST_ONE_CANCEL)
                                                        }
                                                        onToggleClue(clue.id)
                                                    }
                                                } else {
                                                    base
                                                }
                                            }
                                            .testTag("room_jo_clue_row_${clue.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (clue.isCanceled) {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (clue.isCanceled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = clue.rawText,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    textDecoration = if (clue.isCanceled) TextDecoration.LineThrough else null
                                                )
                                                Text(
                                                    text = "by ${clue.writerName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (clue.isCanceled) {
                                                CanceledRubberStamp()
                                            } else {
                                                PastelPill(
                                                    text = "Active",
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (canReview) {
                                Button(
                                    onClick = onConfirmClues,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("room_jo_confirm_clues_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.DoneAll, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Confirm & Submit Clues to ${jo.guesserName}")
                                }
                            } else {
                                Text(
                                    text = "Waiting for the Host to check matches and submit clues to ${jo.guesserName}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            "GUESS_WORD" -> {
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val survivingEntries = jo.survivingClueDetails.ifEmpty {
                            jo.survivingClues.map { JustOneRoomSurvivingClue(rawText = it) }
                        }
                        Text(
                            text = when {
                                jo.isGuesser -> "Your Surviving Clues"
                                jo.reviewClues.isNotEmpty() -> "All Submitted Clues (${jo.reviewClues.size})"
                                else -> "Clues Shown to ${jo.guesserName}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (!jo.isGuesser && !jo.mysteryWord.isNullOrBlank()) {
                            PastelPill(
                                text = "Mystery Word: ${jo.mysteryWord}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (!jo.isGuesser && jo.reviewClues.isNotEmpty()) {
                            Text(
                                text = if (survivingEntries.isEmpty()) {
                                    "All clues canceled out! ${jo.guesserName} only sees 0 clues and can guess blind or Skip safely."
                                } else {
                                    "${jo.guesserName} only sees the ${survivingEntries.size} valid clue(s); canceled words stay visible here for everyone else."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (survivingEntries.isEmpty()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            RoomClueBreakdownList(clues = jo.reviewClues)
                        } else if (survivingEntries.isEmpty()) {
                            Text(
                                text = "All clues canceled out! ${jo.guesserName} can guess blind or Skip safely.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                survivingEntries.forEach { clue ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = clue.rawText,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            if (clue.writerName.isNotBlank()) {
                                                Text(
                                                    text = clue.writerName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (room.isHost) {
                            Text(
                                text = "Record ${jo.guesserName}'s guess aloud:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onRecordOutcome("CORRECT") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("room_jo_outcome_correct"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Correct (+1 Card)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onRecordOutcome("SKIPPED") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("room_jo_outcome_skip"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Skip (0)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Button(
                                        onClick = { onRecordOutcome("WRONG") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("room_jo_outcome_wrong"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Wrong (0)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Waiting for the Host to record ${jo.guesserName}'s guess.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            "ROUND_OUTCOME" -> {
                LaunchedEffect(jo.cardNumberInGame, jo.promptRevision, jo.phase, jo.lastOutcome) {
                    val sting = when (jo.lastOutcome) {
                        "CORRECT" -> GameStingKind.JUST_ONE_SPARKLE
                        "SKIPPED" -> GameStingKind.JUST_ONE_SKIP
                        else -> GameStingKind.JUST_ONE_WRONG
                    }
                    onPlaySting(sting)
                }
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val outcomeLabel = when (jo.lastOutcome) {
                            "CORRECT" -> "Correct! +1 Card"
                            "SKIPPED" -> "Skipped (0 pts)"
                            else -> "Wrong Guess"
                        }
                        PastelPill(
                            text = outcomeLabel,
                            containerColor = when (jo.lastOutcome) {
                                "CORRECT" -> MaterialTheme.colorScheme.secondaryContainer
                                "SKIPPED" -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.errorContainer
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mystery Word: ${jo.mysteryWord.orEmpty()}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (jo.reviewClues.isNotEmpty()) {
                            Text(
                                text = "Full Clue List (${jo.reviewClues.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            RoomClueBreakdownList(clues = jo.reviewClues)
                        }
                        if (room.isHost) {
                            Button(
                                onClick = onNextCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_jo_next_card_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (jo.deckRemaining <= 0) "View Final Team Score" else "Next Card")
                            }
                        } else {
                            Text(
                                text = "Waiting for the Host to advance to the next card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            "GAME_OVER" -> {
                LaunchedEffect(jo.phase, jo.cardNumberInGame) {
                    onPlaySting(GameStingKind.GAME_OVER_FANFARE)
                }
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Final Team Score: ${jo.wonCount} / ${jo.deckTotalCards}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        jo.tierTitle?.let { tier ->
                            PastelPill(text = tier)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PastelPill(
                                text = "Correct: $correctCount",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                            PastelPill(
                                text = "Skipped: $skippedCount",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            PastelPill(
                                text = "Wrong: $wrongCount",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                            PastelPill(
                                text = "Left: ${jo.deckRemaining}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        jo.history.forEach { h ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${h.cardNumber} ${h.mysteryWord} (${h.guesserName})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = h.outcome,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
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
                                            .testTag("room_jo_play_again_button")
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
                                            .testTag("room_jo_end_room_button")
                                    ) {
                                        Text("End Room")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onSwitchGame,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("room_jo_switch_game_button")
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
    }
}

@Composable
private fun RoomClueBreakdownList(clues: List<JustOneRoomClue>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        clues.forEach { clue ->
            val statusBadge = when {
                clue.isCanceled && isHyphenatedJustOneClue(clue.rawText) -> "HYPHENATED!"
                clue.isCanceled && getJustOneClueValidationError(clue.rawText) != null -> "INVALID!"
                clue.isCanceled -> "CANCELED!"
                else -> "Shown"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (clue.isCanceled) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                },
                border = BorderStroke(
                    1.dp,
                    if (clue.isCanceled) MaterialTheme.colorScheme.error.copy(alpha = 0.65f) else MaterialTheme.colorScheme.secondary
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clue.rawText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (clue.isCanceled) TextDecoration.LineThrough else null
                        )
                        if (clue.writerName.isNotBlank()) {
                            Text(
                                text = "by ${clue.writerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (clue.isCanceled) {
                        CanceledRubberStamp(text = statusBadge)
                    } else {
                        PastelPill(
                            text = statusBadge,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }
    }
}
