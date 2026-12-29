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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.model.PlayerRole
import com.example.data.model.SelectedPrompt
import com.example.ui.components.PastelPill
import kotlinx.coroutines.delay

private const val HOLD_TO_REVEAL_MS = 260

@Composable
fun HoldRevealScreen(
    player: PlayerRole,
    prompt: SelectedPrompt,
    promptRevision: Int = 1,
    onDoneAndPass: (String?) -> Unit,
    onSkipPlayer: () -> Unit,
    onSkipPrompt: (() -> Unit)? = null,
    onBackWithoutDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressing by remember(player.id, promptRevision) { mutableStateOf(false) }
    var isRevealed by remember(player.id, promptRevision) { mutableStateOf(false) }
    var answerText by remember(player.id, promptRevision) { mutableStateOf(player.submittedAnswer) }

    val isQuestionMode = prompt is SelectedPrompt.Question
    val hasValidAnswer = !isQuestionMode || answerText.trim().isNotEmpty()
    val canComplete = isRevealed && hasValidAnswer

    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Press & hold briefly to unlock; once unlocked, it stays revealed until Done is tapped.
    LaunchedEffect(isPressing, isRevealed) {
        if (isPressing && !isRevealed) {
            delay(HOLD_TO_REVEAL_MS.toLong())
            isRevealed = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BackHandler {
        isPressing = false
        onBackWithoutDone()
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !isRevealed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hold_card_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = when {
            isRevealed -> 1f
            isPressing -> 1f
            else -> 0f
        },
        animationSpec = tween(
            durationMillis = if (isPressing && !isRevealed) HOLD_TO_REVEAL_MS else 120,
            easing = LinearEasing
        ),
        label = "hold_progress"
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
            // Top bar
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        isPressing = false
                        onBackWithoutDone()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to player list"
                    )
                }
                PastelPill(
                    text = "Seat #${player.circleIndex + 1}",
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
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Hand device to",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            isPressing = false
                            keyboardController?.hide()
                            onSkipPlayer()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hold_reveal_skip_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Skip Player")
                    }
                    if (onSkipPrompt != null) {
                        TextButton(
                            onClick = {
                                isPressing = false
                                keyboardController?.hide()
                                onSkipPrompt()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hold_reveal_skip_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isQuestionMode) "Skip Question" else "Skip Word")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Press & Hold Card (unlocks on hold and stays visible until Done)
                val revealedSurfaceColor = when {
                    !isRevealed -> MaterialTheme.colorScheme.surface
                    prompt is SelectedPrompt.Word && player.isImposter ->
                        MaterialTheme.colorScheme.tertiaryContainer
                    prompt is SelectedPrompt.Word && !player.isImposter ->
                        MaterialTheme.colorScheme.secondaryContainer
                    // Questions mode: IDENTICAL appearance for regular players and imposters!
                    else -> MaterialTheme.colorScheme.primaryContainer
                }

                val revealedBorderColor = when {
                    !isRevealed && isPressing -> MaterialTheme.colorScheme.primary
                    !isRevealed -> MaterialTheme.colorScheme.outlineVariant
                    prompt is SelectedPrompt.Word && player.isImposter ->
                        MaterialTheme.colorScheme.tertiary
                    prompt is SelectedPrompt.Word && !player.isImposter ->
                        MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isQuestionMode && isRevealed) 230.dp else 320.dp)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .pointerInput(player.id, promptRevision, isRevealed) {
                            if (!isRevealed) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isPressing = true
                                    waitForUpOrCancellation()
                                    isPressing = false
                                }
                            }
                        }
                        .testTag("hold_to_peek_card"),
                    shape = RoundedCornerShape(28.dp),
                    color = revealedSurfaceColor,
                    border = BorderStroke(if (isRevealed || isPressing) 2.dp else 1.dp, revealedBorderColor)
                ) {
                    AnimatedContent(
                        targetState = isRevealed,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "hold_reveal_content"
                    ) { unlocked ->
                        if (!unlocked) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 320.dp)
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = stringResource(R.string.hold_to_peek),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.hold_release_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (isPressing || holdProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { holdProgress },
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
                            SecretCardContent(player = player, prompt = prompt)
                        }
                    }
                }

                // Questions Mode: Private Answer Input revealed only after holding to unlock
                AnimatedVisibility(
                    visible = isQuestionMode && isRevealed,
                    enter = fadeIn() + expandVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Your Answer",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("question_answer_input"),
                            placeholder = {
                                Text("Type your answer to read aloud later...")
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    if (canComplete) {
                                        onDoneAndPass(answerText.trim())
                                    }
                                }
                            ),
                            trailingIcon = {
                                if (answerText.isNotEmpty()) {
                                    IconButton(onClick = { answerText = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Clear answer"
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                        Text(
                            text = "Your answer stays hidden until everyone finishes checking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bottom helper + Done button
            if (!isRevealed) {
                Text(
                    text = "Press & hold the card above to unlock your prompt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else if (isQuestionMode && answerText.trim().isEmpty()) {
                Text(
                    text = "Enter your answer above to save and pass the device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    isPressing = false
                    keyboardController?.hide()
                    onDoneAndPass(if (isQuestionMode) answerText.trim() else null)
                },
                enabled = canComplete,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("done_hide_pass_button"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = if (canComplete) Icons.Rounded.Check else Icons.Rounded.Lock,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isQuestionMode) {
                        stringResource(R.string.hold_save_answer_pass)
                    } else {
                        stringResource(R.string.hold_done_pass)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SecretCardContent(
    player: PlayerRole,
    prompt: SelectedPrompt
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (prompt) {
            is SelectedPrompt.Word -> {
                if (player.isImposter) {
                    PastelPill(
                        text = stringResource(R.string.imposter_badge),
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.category_hint_label).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = prompt.category,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "You don't know the secret word. Listen carefully and blend in!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            text = "Category: ${prompt.category}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.secret_word_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = prompt.word,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Give a clean clue without making it too obvious.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is SelectedPrompt.Question -> {
                // Questions Mode: Imposter does NOT know they are the imposter!
                // Card design is 100% identical for all players.
                val displayedQuestion = if (player.isImposter) {
                    prompt.imposterQuestion
                } else {
                    prompt.mainQuestion
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = prompt.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.your_question_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = displayedQuestion,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Type your answer below, then save & pass!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
