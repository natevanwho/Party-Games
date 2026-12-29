package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.areJustOneWordsSimilar
import com.example.data.model.cluesMatchMysteryWord
import com.example.data.model.getJustOneClueValidationError
import com.example.data.model.isSingleWordClueValid
import com.example.ui.components.PastelPill
import kotlinx.coroutines.delay

private const val CLUE_HOLD_TO_REVEAL_MS = 260

@Composable
fun JustOneClueEntryScreen(
    writerName: String,
    seatIndex: Int,
    guesserName: String,
    cardNumber: Int,
    promptRevision: Int = 1,
    chosenSlotNumber: Int,
    mysteryWord: String,
    mysteryCategory: String,
    cluesRequired: Int,
    existingClues: List<String>,
    onSubmitClues: (List<String>) -> Unit,
    onBackWithoutSaving: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressing by remember(seatIndex, cardNumber, promptRevision) { mutableStateOf(false) }
    var isRevealed by remember(seatIndex, cardNumber, promptRevision) { mutableStateOf(false) }
    var clue1 by remember(seatIndex, cardNumber, promptRevision) { mutableStateOf(existingClues.getOrElse(0) { "" }) }
    var clue2 by remember(seatIndex, cardNumber, promptRevision) { mutableStateOf(existingClues.getOrElse(1) { "" }) }

    val clue1Trim = clue1.trim()
    val clue2Trim = clue2.trim()

    val clue1Error = if (clue1Trim.isNotEmpty()) getJustOneClueValidationError(clue1Trim, mysteryWord) else null
    val clue2Error = if (cluesRequired >= 2 && clue2Trim.isNotEmpty()) {
        getJustOneClueValidationError(clue2Trim, mysteryWord)
    } else {
        null
    }
    val clue1Valid = clue1Trim.isNotEmpty() && clue1Error == null
    val clue2Valid = cluesRequired < 2 || (clue2Trim.isNotEmpty() && clue2Error == null)
    val twoCluesSameStem = cluesRequired >= 2 &&
        clue1Valid && clue2Valid &&
        areJustOneWordsSimilar(clue1Trim, clue2Trim)

    val clue1MatchesMystery = clue1Valid && cluesMatchMysteryWord(clue1Trim, mysteryWord)
    val clue2MatchesMystery = cluesRequired >= 2 && clue2Valid && cluesMatchMysteryWord(clue2Trim, mysteryWord)

    val canSubmit = isRevealed && clue1Valid && clue2Valid && !twoCluesSameStem

    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isPressing, isRevealed) {
        if (isPressing && !isRevealed) {
            delay(CLUE_HOLD_TO_REVEAL_MS.toLong())
            isRevealed = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BackHandler {
        isPressing = false
        onBackWithoutSaving()
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !isRevealed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "just_one_clue_hold_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = when {
            isRevealed -> 1f
            isPressing -> 1f
            else -> 0f
        },
        animationSpec = tween(
            durationMillis = if (isPressing && !isRevealed) CLUE_HOLD_TO_REVEAL_MS else 120,
            easing = LinearEasing
        ),
        label = "just_one_clue_hold_progress"
    )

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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        isPressing = false
                        onBackWithoutSaving()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to writers list"
                    )
                }
                PastelPill(
                    text = "Card #$cardNumber",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Clue Writer",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = writerName,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Helping $guesserName guess — make sure they aren't looking!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isRevealed) 200.dp else 280.dp)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .pointerInput(seatIndex, cardNumber, promptRevision, isRevealed) {
                            if (!isRevealed) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isPressing = true
                                    waitForUpOrCancellation()
                                    isPressing = false
                                }
                            }
                        }
                        .testTag("just_one_hold_word_card"),
                    shape = RoundedCornerShape(28.dp),
                    color = if (isRevealed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isRevealed || isPressing) 2.dp else 1.dp,
                        color = when {
                            isRevealed -> MaterialTheme.colorScheme.secondary
                            isPressing -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    AnimatedContent(
                        targetState = isRevealed,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "just_one_hold_reveal"
                    ) { unlocked ->
                        if (!unlocked) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 280.dp)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.hold_to_peek),
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.hold_release_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                if (isPressing || holdProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { holdProgress },
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .width(160.dp)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                PastelPill(
                                    text = mysteryCategory,
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "MYSTERY WORD",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = mysteryWord,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (cluesRequired >= 2) {
                                        "3-Player Rule: Enter 2 distinct 1-word clues below (no spaces, acronyms, or unnatural hyphenated words)."
                                    } else {
                                        "Rules: Only 1-word clues · No spaces, acronyms, or unnatural hyphenated words."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isRevealed,
                    enter = fadeIn() + expandVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClueInputField(
                            label = if (cluesRequired >= 2) "Clue #1 (1 word)" else "Your Clue (1 word)",
                            value = clue1,
                            onValueChange = { clue1 = it },
                            imeAction = if (cluesRequired >= 2) ImeAction.Next else ImeAction.Done,
                            onImeDone = {
                                keyboardController?.hide()
                                if (canSubmit) {
                                    onSubmitClues(listOf(clue1Trim))
                                }
                            },
                            errorText = clue1Error,
                            matchesMysteryWarning = clue1MatchesMystery,
                            testTag = "just_one_clue_input_1"
                        )

                        if (cluesRequired >= 2) {
                            ClueInputField(
                                label = "Clue #2 (1 word)",
                                value = clue2,
                                onValueChange = { clue2 = it },
                                imeAction = ImeAction.Done,
                                onImeDone = {
                                    keyboardController?.hide()
                                    if (canSubmit) {
                                        onSubmitClues(listOf(clue1Trim, clue2Trim))
                                    }
                                },
                                errorText = clue2Error,
                                matchesMysteryWarning = clue2MatchesMystery,
                                testTag = "just_one_clue_input_2"
                            )
                            if (twoCluesSameStem) {
                                Text(
                                    text = "Your two clues match each other! Make them different words.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = {
                    isPressing = false
                    keyboardController?.hide()
                    val payload = if (cluesRequired >= 2) {
                        listOf(clue1Trim, clue2Trim)
                    } else {
                        listOf(clue1Trim)
                    }
                    onSubmitClues(payload)
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("just_one_save_clue_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    imageVector = if (canSubmit) Icons.Rounded.Check else Icons.Rounded.Lock,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (cluesRequired >= 2) "Save 2 Clues & Hide" else "Save Clue & Hide",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun ClueInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    onImeDone: () -> Unit,
    errorText: String?,
    matchesMysteryWarning: Boolean,
    testTag: String
) {
    val hasError = errorText != null
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            placeholder = { Text("Type 1 legal word (no acronyms/hyphens)...") },
            singleLine = true,
            isError = hasError,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(onDone = { onImeDone() }),
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear clue"
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        } else if (matchesMysteryWarning) {
            Text(
                text = "Heads up: matches the mystery word and will be auto-canceled! Enter a different legal clue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}
