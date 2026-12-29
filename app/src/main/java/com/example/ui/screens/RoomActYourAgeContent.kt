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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.audio.GameStingKind
import com.example.data.model.MAX_ACT_YOUR_AGE
import com.example.data.model.MIN_ACT_YOUR_AGE
import com.example.data.room.ActYourAgeRoomProjection
import com.example.data.room.RoomStateProjection
import com.example.ui.components.AgeBracketBadge
import com.example.ui.components.HoldToUnlockCard
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomActYourAgeContent(
    room: RoomStateProjection,
    aya: ActYourAgeRoomProjection,
    unlockedSecretKey: String?,
    onUnlockSecret: (String) -> Unit,
    onLockSecret: () -> Unit,
    onSubmitQuestion: (String) -> Unit,
    onForceToReadout: () -> Unit,
    onToggleReadout: (String) -> Unit,
    onStartGuessing: () -> Unit,
    onSubmitGuess: (Int) -> Unit,
    onForceScoreTurn: () -> Unit,
    onOverrideGuess: (String, Int) -> Unit = { _, _ -> },
    onNextTurn: () -> Unit,
    onSkipQuestion: (String?) -> Unit = {},
    onSkipActor: () -> Unit = {},
    onSkipPlayer: (String) -> Unit = {},
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit = {},
    onEndRoom: () -> Unit,
    onPlaySting: (GameStingKind) -> Unit = {}
) {
    val ageSecretKey = "aya_age_${aya.turnNumber}_${aya.promptRevision}_${aya.actorId}"
    val isAgeUnlocked = unlockedSecretKey == ageSecretKey
    var overrideTarget by remember { mutableStateOf<Triple<String, String, Int?>?>(null) }
    var overrideDraft by remember { mutableStateOf("") }

    overrideTarget?.let { (targetId, targetName, existingAge) ->
        val parsed = overrideDraft.toIntOrNull()?.takeIf { it in MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE }
        AlertDialog(
            onDismissRequest = { overrideTarget = null },
            title = { Text("Override $targetName's Guess") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (aya.phase == "TURN_RESULTS") {
                            "Enter the corrected age guess ($MIN_ACT_YOUR_AGE–$MAX_ACT_YOUR_AGE). Results and points will recalculate immediately."
                        } else {
                            "Enter $targetName's age guess ($MIN_ACT_YOUR_AGE–$MAX_ACT_YOUR_AGE) if their phone didn't submit it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = overrideDraft,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            overrideDraft = digits
                        },
                        label = { Text("Age guess ($MIN_ACT_YOUR_AGE–$MAX_ACT_YOUR_AGE)") },
                        placeholder = { Text(existingAge?.toString() ?: "e.g. 34") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_aya_override_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        parsed?.let { age ->
                            onOverrideGuess(targetId, age)
                            overrideTarget = null
                        }
                    },
                    enabled = parsed != null,
                    modifier = Modifier.testTag("room_aya_override_confirm")
                ) {
                    Text(if (aya.phase == "TURN_RESULTS") "Save & Recalculate" else "Save Guess")
                }
            },
            dismissButton = {
                TextButton(onClick = { overrideTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Turn & Actor Status Header
        PastelCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (aya.isActor) "ACTOR (YOU)" else "ACTING NOW",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = aya.actorName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Rotation ${aya.currentRotation}/${aya.rotationsTotal} · Turn ${aya.turnNumber}/${aya.totalTurns} · You: ${room.myName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PastelPill(
                    text = "${aya.drawPileRemaining} deck left",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (room.isHost && aya.phase in listOf("PICK_QUESTIONS", "QUESTION_READOUT", "SUBMIT_GUESSES")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSkipQuestion(null) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("room_aya_skip_questions_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (aya.phase == "PICK_QUESTIONS") "Redraw" else "Redraw All")
                }
                OutlinedButton(
                    onClick = onSkipActor,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("room_aya_skip_actor_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip Actor")
                }
            }
        }

        when (aya.phase) {
            "PICK_QUESTIONS" -> {
                if (aya.isActor) {
                    if (!isAgeUnlocked) {
                        HoldToUnlockCard(
                            resetKey = ageSecretKey,
                            title = "Hold to Reveal Your Secret Age",
                            subtitle = "Make sure nobody is peeking at your screen",
                            onUnlocked = { onUnlockSecret(ageSecretKey) },
                            testTag = "room_aya_hold_age"
                        )
                    } else {
                        SecretAgeRevealedCard(
                            secretAge = aya.secretAge ?: 25,
                            bracketTitle = aya.ageBracketTitle.orEmpty(),
                            bracketTip = aya.ageBracketTip.orEmpty(),
                            onHide = onLockSecret
                        )
                    }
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
                                Text(
                                    text = "Your 5-Card Hand",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (aya.myPickedCardId != null) {
                                    PastelPill(
                                        text = "Question Locked",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "Pick 1 question to ask ${aya.actorName}. You keep the other 4 and draw 1 fresh card once everyone picks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            aya.myHand.forEach { card ->
                                val isSelected = card.id == aya.myPickedCardId
                                val isNewDraw = card.id == aya.myNewCardId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSubmitQuestion(card.id) }
                                        .testTag("room_aya_hand_card_${card.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PastelPill(
                                                text = card.category,
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isNewDraw) {
                                                PastelPill(
                                                    text = "New Draw",
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            if (isSelected) {
                                                PastelPill(
                                                    text = "Selected",
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            }
                                        }
                                        Text(
                                            text = card.question,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Guesser Question Progress
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Question Selection Progress",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        aya.questionProgress.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.playerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PastelPill(
                                        text = when {
                                            p.skipped -> "Skipped"
                                            p.submitted -> "Picked"
                                            else -> "Choosing…"
                                        },
                                        containerColor = if (p.submitted && !p.skipped) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (p.submitted && !p.skipped) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (room.isHost && !p.submitted && !p.skipped) {
                                        TextButton(
                                            onClick = { onSkipPlayer(p.playerId) },
                                            modifier = Modifier.testTag("room_aya_skip_q_player_${p.playerId}")
                                        ) {
                                            Text("Skip")
                                        }
                                    }
                                }
                            }
                        }
                        if (room.isHost) {
                            OutlinedButton(
                                onClick = onForceToReadout,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_aya_force_readout_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Force Advance to Q&A Read-Out")
                            }
                        }
                    }
                }
            }

            "QUESTION_READOUT" -> {
                if (aya.isActor && isAgeUnlocked) {
                    SecretAgeRevealedCard(
                        secretAge = aya.secretAge ?: 25,
                        bracketTitle = aya.ageBracketTitle.orEmpty(),
                        bracketTip = aya.ageBracketTip.orEmpty(),
                        onHide = onLockSecret
                    )
                } else if (aya.isActor) {
                    HoldToUnlockCard(
                        resetKey = "${ageSecretKey}_readout",
                        title = "Hold to Peek Your Secret Age",
                        subtitle = "Keep your age private while answering aloud",
                        compact = true,
                        onUnlocked = { onUnlockSecret(ageSecretKey) },
                        testTag = "room_aya_hold_age_readout"
                    )
                }

                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Circle Q&A Read-Out",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Start with the player to ${aya.actorName}'s left and go around the circle. Each person reads their highlighted question aloud while ${aya.actorName} answers in character. Tap each card once answered.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        aya.askedQuestionsThisTurn.forEachIndexed { idx, q ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onToggleReadout(q.guesserId) }
                                    .testTag("room_aya_readout_${q.guesserId}"),
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    q.isRead -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    q.isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (q.isMine || q.isRead) 1.5.dp else 1.dp,
                                    color = when {
                                        q.isRead -> MaterialTheme.colorScheme.secondary
                                        q.isMine -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${q.guesserName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (q.isMine) {
                                                PastelPill(
                                                    text = "Your Question",
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                            if (q.isRead) {
                                                PastelPill(
                                                    text = "Answered ✓",
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            }
                                            if (room.isHost) {
                                                TextButton(
                                                    onClick = { onSkipQuestion(q.guesserId) },
                                                    modifier = Modifier.testTag("room_aya_skip_q_${q.guesserId}")
                                                ) {
                                                    Text("Swap")
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = q.question,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }

                        if (room.isHost) {
                            Button(
                                onClick = onStartGuessing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_aya_start_guessing_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Start Secret Age Guesses")
                            }
                        }
                    }
                }
            }

            "SUBMIT_GUESSES" -> {
                if (aya.isActor) {
                    if (isAgeUnlocked) {
                        SecretAgeRevealedCard(
                            secretAge = aya.secretAge ?: 25,
                            bracketTitle = aya.ageBracketTitle.orEmpty(),
                            bracketTip = aya.ageBracketTip.orEmpty(),
                            onHide = onLockSecret
                        )
                    } else {
                        HoldToUnlockCard(
                            resetKey = "${ageSecretKey}_guess",
                            title = "Hold to Peek Your Secret Age",
                            subtitle = "Guessers are locking in 1–100 on their phones",
                            compact = true,
                            onUnlocked = { onUnlockSecret(ageSecretKey) },
                            testTag = "room_aya_hold_age_guess"
                        )
                    }
                } else {
                    var showRecap by remember(aya.turnNumber, aya.promptRevision) { mutableStateOf(false) }
                    if (aya.askedQuestionsThisTurn.isNotEmpty()) {
                        PastelCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showRecap = !showRecap },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Q&A Recap (${aya.askedQuestionsThisTurn.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (showRecap) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle Q&A recap"
                                    )
                                }
                                if (showRecap) {
                                    Spacer(Modifier.height(8.dp))
                                    aya.askedQuestionsThisTurn.forEach { q ->
                                        Text(
                                            text = "${q.guesserName}: ${q.question}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    var guessText by remember(aya.turnNumber, aya.promptRevision, aya.actorId, aya.mySubmittedGuess) {
                        mutableStateOf(aya.mySubmittedGuess?.toString().orEmpty())
                    }
                    val parsedAge = guessText.toIntOrNull()?.takeIf { it in MIN_ACT_YOUR_AGE..MAX_ACT_YOUR_AGE }

                    PastelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Guess ${aya.actorName}'s Age",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (aya.mySubmittedGuess != null) {
                                    PastelPill(
                                        text = "Locked: ${aya.mySubmittedGuess}",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            Text(
                                text = guessText.ifEmpty { "--" },
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(-5, -1, 1, 5).forEach { delta ->
                                    OutlinedButton(
                                        onClick = {
                                            val base = guessText.toIntOrNull() ?: 30
                                            guessText = (base + delta).coerceIn(MIN_ACT_YOUR_AGE, MAX_ACT_YOUR_AGE).toString()
                                        },
                                        modifier = Modifier.testTag("room_aya_nudge_$delta")
                                    ) {
                                        Text(if (delta > 0) "+$delta" else "$delta")
                                    }
                                }
                            }

                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("C", "0", "⌫")
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { key ->
                                            OutlinedButton(
                                                onClick = {
                                                    when (key) {
                                                        "C" -> guessText = ""
                                                        "⌫" -> if (guessText.isNotEmpty()) guessText = guessText.dropLast(1)
                                                        else -> {
                                                            if (!(guessText.isEmpty() && key == "0")) {
                                                                val cand = guessText + key
                                                                val n = cand.toIntOrNull()
                                                                if (n != null && n <= MAX_ACT_YOUR_AGE && cand.length <= 3) {
                                                                    guessText = cand
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("room_aya_key_$key"),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                if (key == "⌫") {
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.Backspace,
                                                        contentDescription = "Backspace",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    Text(key, style = MaterialTheme.typography.titleMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { parsedAge?.let(onSubmitGuess) },
                                enabled = parsedAge != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_aya_lock_guess_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (aya.mySubmittedGuess != null) "Update Guess" else "Lock In Age Guess")
                            }
                        }
                    }
                }

                // Guess Progress + Host Force Score
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Guess Status",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        aya.guessProgress.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.playerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PastelPill(
                                        text = when {
                                            p.skipped -> "Skipped"
                                            p.submitted -> "Locked In"
                                            else -> "Thinking…"
                                        },
                                        containerColor = if (p.submitted && !p.skipped) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (p.submitted && !p.skipped) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (room.isHost) {
                                        TextButton(
                                            onClick = {
                                                overrideTarget = Triple(p.playerId, p.playerName, null)
                                                overrideDraft = ""
                                            },
                                            modifier = Modifier.testTag("room_aya_override_g_${p.playerId}")
                                        ) {
                                            Text(if (p.submitted) "Edit" else "Set")
                                        }
                                        if (!p.submitted && !p.skipped) {
                                            TextButton(
                                                onClick = { onSkipPlayer(p.playerId) },
                                                modifier = Modifier.testTag("room_aya_skip_g_player_${p.playerId}")
                                            ) {
                                                Text("Skip")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (room.isHost) {
                            val hasAtLeastOne = aya.guessProgress.any { it.submitted }
                            OutlinedButton(
                                onClick = onForceScoreTurn,
                                enabled = hasAtLeastOne,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_aya_force_score_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Score Submitted Guesses Now")
                            }
                        }
                    }
                }
            }

            "TURN_RESULTS" -> {
                val res = aya.lastTurnResult
                val revealedAge = res?.secretAge ?: aya.secretAge
                LaunchedEffect(aya.turnNumber, aya.phase, revealedAge) {
                    if (revealedAge != null) {
                        val sting = when {
                            revealedAge <= 9 -> GameStingKind.AGE_CHILD
                            revealedAge <= 19 -> GameStingKind.AGE_TEEN
                            revealedAge <= 59 -> GameStingKind.AGE_ADULT
                            else -> GameStingKind.AGE_SENIOR
                        }
                        onPlaySting(sting)
                    }
                }
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${aya.actorName}'s Secret Age Was",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${revealedAge ?: "?"}",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (revealedAge != null) {
                                AgeBracketBadge(age = revealedAge)
                            }
                        }
                        val exactCount = res?.exactMatchCount ?: if (res?.exactMatchAwardedToActor == true) 1 else 0
                        val actorDelta = res?.actorPointsDelta ?: if (res?.exactMatchAwardedToActor == true) 1 else 0
                        if (exactCount > 0) {
                            PastelPill(
                                text = "Exact Hit${if (exactCount == 1) "" else "s"} (×$exactCount)! ${aya.actorName} +$actorDelta pt${if (actorDelta == 1) "" else "s"}",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        } else if (res?.actorMissedPenalty == true) {
                            PastelPill(
                                text = "Nobody within 10 years! ${aya.actorName} −1 pt",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val outcomeById = res?.guessOutcomes.orEmpty().associateBy { it.playerId }
                        res?.guessOutcomes.orEmpty().forEach { outcome ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${outcome.playerName} guessed ${outcome.guessedAge}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (outcome.distance == 0) "Exact age!" else "Off by ${outcome.distance}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (outcome.isClosestWinner || outcome.isExactHit) {
                                        PastelPill(
                                            text = if (outcome.isExactHit) "Exact +2" else "Closest +1",
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    } else {
                                        PastelPill(
                                            text = "0 pt",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (room.isHost) {
                                        TextButton(
                                            onClick = {
                                                overrideTarget = Triple(outcome.playerId, outcome.playerName, outcome.guessedAge)
                                                overrideDraft = outcome.guessedAge.toString()
                                            },
                                            modifier = Modifier.testTag("room_aya_edit_result_${outcome.playerId}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${outcome.playerName}'s guess", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                        // Allow Host to enter a missing/skipped guesser's answer and recalculate live
                        if (room.isHost) {
                            aya.guessProgress.filter { it.playerId !in outcomeById }.forEach { missing ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${missing.playerName} (no guess recorded)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            overrideTarget = Triple(missing.playerId, missing.playerName, null)
                                            overrideDraft = ""
                                        },
                                        modifier = Modifier.testTag("room_aya_add_missing_${missing.playerId}")
                                    ) {
                                        Text("Enter Guess")
                                    }
                                }
                            }
                            Button(
                                onClick = onNextTurn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("room_aya_next_turn_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(if (aya.turnNumber >= aya.totalTurns) "View Final Standings" else "Next Turn")
                            }
                        }
                    }
                }
                ActYourAgeRoomLeaderboardCard(aya)
            }

            "GAME_OVER" -> {
                LaunchedEffect(aya.phase, aya.turnNumber) {
                    onPlaySting(GameStingKind.GAME_OVER_FANFARE)
                }
                ActYourAgeRoomLeaderboardCard(aya, isFinal = true)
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
                                    .testTag("room_aya_play_again_button")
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
                                    .testTag("room_aya_end_room_button")
                            ) {
                                Text("End Room")
                            }
                        }
                        OutlinedButton(
                            onClick = onSwitchGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_aya_switch_game_button")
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

@Composable
private fun SecretAgeRevealedCard(
    secretAge: Int,
    bracketTitle: String,
    bracketTip: String,
    onHide: () -> Unit
) {
    PastelCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        borderColor = MaterialTheme.colorScheme.primary,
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
                PastelPill(text = "Your Secret Age")
                TextButton(onClick = onHide, modifier = Modifier.testTag("room_aya_hide_age_button")) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hide")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = secretAge.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                AgeBracketBadge(age = secretAge)
            }
            if (bracketTitle.isNotBlank()) {
                Text(
                    text = bracketTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (bracketTip.isNotBlank()) {
                Text(
                    text = bracketTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "+1 pt for each exact guess · −1 pt if nobody is within 10 years",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun ActYourAgeRoomLeaderboardCard(
    aya: ActYourAgeRoomProjection,
    isFinal: Boolean = false
) {
    PastelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isFinal) "Final Standings" else "Standings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            aya.leaderboard.forEachIndexed { idx, p ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${idx + 1} ${p.name}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                    )
                    PastelPill(
                        text = "${p.score} pts",
                        containerColor = if (idx == 0) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (idx == 0) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
