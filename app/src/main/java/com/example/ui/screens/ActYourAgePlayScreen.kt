package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActYourAgeAskedLog
import com.example.data.model.ActYourAgePhase
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.ageBracketLabelAndTip
import com.example.ui.components.ActYourAgeHowToPlaySheet
import com.example.ui.components.AgeBracketBadge
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.ActYourAgeRoundState
import kotlinx.coroutines.delay

private const val AYA_HOLD_TO_REVEAL_MS = 260

@Composable
fun ActYourAgePlayScreen(
    roundState: ActYourAgeRoundState,
    onReadyForQuestions: () -> Unit,
    onSkipActor: () -> Unit,
    onOpenGuesserHand: () -> Unit,
    onSelectQuestionCard: (String) -> Unit,
    onConfirmQuestionAsked: () -> Unit,
    onSkipActiveGuesser: () -> Unit,
    onSkipAndRedrawQuestions: () -> Unit = {},
    onSwapAskedQuestion: (String) -> Unit = {},
    onToggleReadoutChecked: (String) -> Unit,
    onStartGuessing: () -> Unit,
    onOpenGuesserInput: () -> Unit,
    onAppendDigit: (Char) -> Unit,
    onBackspaceDigit: () -> Unit,
    onClearGuess: () -> Unit,
    onNudgeGuess: (Int) -> Unit,
    onSubmitGuess: () -> Unit,
    onConfirmExitGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    BackHandler { showExitDialog = true }

    if (showGuideSheet) {
        ActYourAgeHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    if (showExitDialog) {
        EndRoundConfirmDialog(
            title = "Leave Act Your Age?",
            body = "Returning to Setup will end the current game and clear everyone's scores and hands.",
            onConfirmLeave = {
                showExitDialog = false
                onConfirmExitGame()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Top bar with Rotation & Turn indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PastelPill(
                        text = "Rotation ${roundState.currentRotation}/${roundState.rotationsTotal}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    PastelPill(
                        text = "Turn ${roundState.currentTurnIndex + 1}/${roundState.totalTurns}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showGuideSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("aya_play_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "How to play Act Your Age"
                        )
                    }
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("aya_exit_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Leave game"
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = roundState.phase,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "aya_play_phase"
            ) { phase ->
                when (phase) {
                    ActYourAgePhase.ACTOR_REVEAL -> ActorAgeRevealView(
                        turnKey = "${roundState.currentTurnIndex}-${roundState.promptRevision}-${roundState.actorPlayer?.id.orEmpty()}",
                        actorName = roundState.actorPlayer?.name.orEmpty(),
                        secretAge = roundState.currentSecretAge,
                        onReadyForQuestions = onReadyForQuestions,
                        onSkipActor = onSkipActor
                    )
                    ActYourAgePhase.QUESTION_HANDOFF -> GuesserHandoffView(
                        badgeText = "Secret Pick ${roundState.questionQueueIndex + 1} of ${roundState.questionQueueIds.size}",
                        targetPlayerName = roundState.activeQuestionPlayer?.name.orEmpty(),
                        title = "Pass Phone to ${roundState.activeQuestionPlayer?.name.orEmpty()}",
                        subtitle = "Secretly view your 5 question cards and lock in 1 for ${roundState.actorPlayer?.name.orEmpty()} without telling anyone yet. You'll keep your other 4 cards and draw 1 new card.",
                        buttonText = "View My 5 Question Cards",
                        askedQuestions = emptyList(),
                        resetRevision = roundState.promptRevision,
                        onContinue = onOpenGuesserHand,
                        onSkipPlayer = onSkipActiveGuesser,
                        onSkipAndRedrawQuestions = onSkipAndRedrawQuestions,
                        buttonTag = "aya_open_hand_button"
                    )
                    ActYourAgePhase.QUESTION_PICK -> QuestionHandPickerView(
                        guesserName = roundState.activeQuestionPlayer?.name.orEmpty(),
                        actorName = roundState.actorPlayer?.name.orEmpty(),
                        hand = roundState.activeQuestionHand,
                        newCardId = roundState.activeQuestionNewCardId,
                        selectedCardId = roundState.selectedQuestionCardId,
                        drawPileRemaining = roundState.drawPile.size,
                        onSelectCard = onSelectQuestionCard,
                        onConfirmAsked = onConfirmQuestionAsked,
                        onSkipPlayer = onSkipActiveGuesser,
                        onSkipAndRedrawQuestions = onSkipAndRedrawQuestions
                    )
                    ActYourAgePhase.QUESTION_READOUT -> QuestionReadoutView(
                        actorName = roundState.actorPlayer?.name.orEmpty(),
                        askedQuestions = roundState.askedQuestionsThisTurn,
                        checkedPlayerIds = roundState.readoutCheckedPlayerIds,
                        onToggleChecked = onToggleReadoutChecked,
                        onSwapAskedQuestion = onSwapAskedQuestion,
                        onSkipAndRedrawQuestions = onSkipAndRedrawQuestions,
                        onStartGuessing = onStartGuessing
                    )
                    ActYourAgePhase.GUESS_HANDOFF -> GuesserHandoffView(
                        badgeText = "Guess ${roundState.guessQueueIndex + 1} of ${roundState.guessQueueIds.size}",
                        targetPlayerName = roundState.activeGuessPlayer?.name.orEmpty(),
                        title = "Pass Phone to ${roundState.activeGuessPlayer?.name.orEmpty()}",
                        subtitle = "Everyone heard ${roundState.actorPlayer?.name.orEmpty()}'s answers! Secretly enter the age (1–100) you think they are acting.",
                        buttonText = "Enter Secret Age Guess",
                        askedQuestions = roundState.askedQuestionsThisTurn,
                        resetRevision = roundState.promptRevision,
                        onContinue = onOpenGuesserInput,
                        onSkipPlayer = onSkipActiveGuesser,
                        buttonTag = "aya_open_guess_button"
                    )
                    ActYourAgePhase.GUESS_INPUT -> SecretAgeGuessView(
                        guesserName = roundState.activeGuessPlayer?.name.orEmpty(),
                        actorName = roundState.actorPlayer?.name.orEmpty(),
                        guessInput = roundState.currentGuessInput,
                        parsedAge = roundState.parsedGuessAge,
                        onAppendDigit = onAppendDigit,
                        onBackspace = onBackspaceDigit,
                        onClear = onClearGuess,
                        onNudge = onNudgeGuess,
                        onSubmit = onSubmitGuess,
                        onSkipPlayer = onSkipActiveGuesser
                    )
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun ActorAgeRevealView(
    turnKey: String,
    actorName: String,
    secretAge: Int,
    onReadyForQuestions: () -> Unit,
    onSkipActor: () -> Unit
) {
    var isPressing by remember(turnKey) { mutableStateOf(false) }
    var isRevealed by remember(turnKey) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(turnKey, isPressing, isRevealed) {
        if (isPressing && !isRevealed) {
            delay(AYA_HOLD_TO_REVEAL_MS.toLong())
            isRevealed = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !isRevealed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "aya_hold_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = if (isRevealed || isPressing) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isPressing && !isRevealed) AYA_HOLD_TO_REVEAL_MS else 120,
            easing = LinearEasing
        ),
        label = "aya_hold_progress"
    )

    val (bracketLabel, bracketTip) = remember(secretAge) {
        ageBracketLabelAndTip(secretAge)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PastelPill(
                text = "Actor This Turn",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = actorName,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Only $actorName should hold the card below to peek at their secret age.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onSkipActor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("aya_skip_actor_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Skip Actor (This Round)")
            }
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .pointerInput(turnKey, isRevealed) {
                        if (!isRevealed) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isPressing = true
                                waitForUpOrCancellation()
                                isPressing = false
                            }
                        }
                    }
                    .testTag("aya_hold_age_card"),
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
                        isPressing -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                AnimatedContent(
                    targetState = isRevealed,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "aya_age_card_content"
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
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "Press & Hold to Peek Age",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ages are drawn from 1–100 and never repeat during a game.",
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 320.dp)
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PastelPill(
                                text = "Your Secret Age",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = secretAge.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 72.sp,
                                    lineHeight = 76.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AgeBracketBadge(age = secretAge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = bracketLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = bracketTip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Stay in character! +1 pt for each person who guesses $secretAge exactly, or −1 pt if nobody is within 10 years.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                isPressing = false
                onReadyForQuestions()
            },
            enabled = isRevealed,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("aya_actor_ready_button"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                imageVector = if (isRevealed) Icons.Rounded.Check else Icons.Rounded.Lock,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Hide Age & Start Questions",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun GuesserHandoffView(
    badgeText: String,
    targetPlayerName: String,
    title: String,
    subtitle: String,
    buttonText: String,
    askedQuestions: List<ActYourAgeAskedLog>,
    resetRevision: Int = 1,
    onContinue: () -> Unit,
    onSkipPlayer: () -> Unit,
    onSkipAndRedrawQuestions: (() -> Unit)? = null,
    buttonTag: String
) {
    var showRecap by remember(targetPlayerName, askedQuestions.size, resetRevision) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSkipPlayer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("aya_skip_player_handoff_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Skip Player")
                }
                if (onSkipAndRedrawQuestions != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onSkipAndRedrawQuestions,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("aya_redraw_all_handoff_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Redraw Questions")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            PastelCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    PastelPill(
                        text = badgeText,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = targetPlayerName,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (askedQuestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                PastelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRecap = !showRecap }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Questions Asked This Turn (${askedQuestions.size})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Icon(
                                imageVector = if (showRecap) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showRecap) "Hide recap" else "Show recap"
                            )
                        }
                        if (showRecap) {
                            askedQuestions.forEach { entry ->
                                Text(
                                    text = "• ${entry.guesserName}: ${entry.question}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        com.example.ui.components.HoldToUnlockCard(
            resetKey = "$badgeText-$targetPlayerName-$buttonTag-$resetRevision",
            title = "Press & Hold: $buttonText",
            subtitle = "Confirm you are $targetPlayerName before unlocking",
            onUnlocked = onContinue,
            testTag = buttonTag,
            compact = true
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun QuestionHandPickerView(
    guesserName: String,
    actorName: String,
    hand: List<ActYourAgeQuestionCard>,
    newCardId: String?,
    selectedCardId: String?,
    drawPileRemaining: Int,
    onSelectCard: (String) -> Unit,
    onConfirmAsked: () -> Unit,
    onSkipPlayer: () -> Unit,
    onSkipAndRedrawQuestions: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = guesserName,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                PastelPill(
                    text = "Deck: $drawPileRemaining left",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Pick 1 card from your 5-card hand to ask $actorName (don't read it aloud yet). You'll keep 4 and draw 1 fresh card.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSkipPlayer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("aya_skip_player_question_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Skip Player")
                }
                TextButton(
                    onClick = onSkipAndRedrawQuestions,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("aya_redraw_all_questions_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Redraw All")
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(hand, key = { _, item -> item.id }) { idx, card ->
                val isSelected = card.id == selectedCardId
                val isNew = card.id == newCardId
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectCard(card.id) }
                        .testTag("aya_hand_card_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Selected" else "Select card ${idx + 1}",
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Card ${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (isNew) {
                                    PastelPill(
                                        text = "New Draw",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = card.question,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onConfirmAsked,
                    enabled = selectedCardId != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("aya_confirm_asked_button"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Style, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedCardId != null) {
                            "Lock In Secret Question — Keep 4 & Draw 1"
                        } else {
                            "Select 1 Secret Question Above"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionReadoutView(
    actorName: String,
    askedQuestions: List<ActYourAgeAskedLog>,
    checkedPlayerIds: Set<String>,
    onToggleChecked: (String) -> Unit,
    onSwapAskedQuestion: (String) -> Unit,
    onSkipAndRedrawQuestions: () -> Unit,
    onStartGuessing: () -> Unit
) {
    val answeredCount = askedQuestions.count { it.guesserId in checkedPlayerIds }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelPill(
                    text = "Group Q&A Read-Out",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                PastelPill(
                    text = "$answeredCount/${askedQuestions.size} read",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Actor: $actorName",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Go around the circle reading each question aloud so $actorName answers in character—tap a card to mark it off as you go.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onSkipAndRedrawQuestions,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("aya_readout_redraw_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Style,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Redraw All Questions")
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(askedQuestions, key = { _, log -> log.guesserId }) { idx, log ->
                val isChecked = log.guesserId in checkedPlayerIds
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isChecked) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isChecked) 1.5.dp else 1.dp,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onToggleChecked(log.guesserId) }
                        .testTag("aya_readout_item_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircleOrderBadge(
                            number = idx + 1,
                            containerColor = if (isChecked) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (isChecked) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = log.guesserName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = log.question,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = { onSwapAskedQuestion(log.guesserId) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("aya_swap_question_$idx")
                        ) {
                            Text("Swap")
                        }
                        Icon(
                            imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isChecked) "Marked read" else "Mark read",
                            tint = if (isChecked) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onStartGuessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("aya_start_guessing_button"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Forum, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Everyone Answered — Start Secret Guesses",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SecretAgeGuessView(
    guesserName: String,
    actorName: String,
    guessInput: String,
    parsedAge: Int?,
    onAppendDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onNudge: (Int) -> Unit,
    onSubmit: () -> Unit,
    onSkipPlayer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PastelPill(
                text = "Secret Guess (1–100)",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = guesserName,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "How old is $actorName acting?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(
                onClick = onSkipPlayer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("aya_skip_player_guess_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Skip Player (This Round)")
            }

            // Big Tabular Number Display
            PastelCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (parsedAge != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = guessInput.ifEmpty { "—" },
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 56.sp,
                            lineHeight = 60.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (parsedAge != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.testTag("aya_guess_display")
                    )
                    Text(
                        text = if (parsedAge != null) "years old" else "Tap digits 1–100",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Nudge Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-5 to "-5", -1 to "-1", 1 to "+1", 5 to "+5").forEach { (delta, label) ->
                    OutlinedButton(
                        onClick = { onNudge(delta) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            // 3x4 Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { digitStr ->
                            KeypadDigitButton(
                                label = digitStr,
                                onClick = { onAppendDigit(digitStr.first()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("aya_key_$digitStr")
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("aya_key_clear"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.titleSmall)
                    }
                    KeypadDigitButton(
                        label = "0",
                        onClick = { onAppendDigit('0') },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("aya_key_0")
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onBackspace)
                            .testTag("aya_key_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onSubmit,
            enabled = parsedAge != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("aya_lock_guess_button"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Cake, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (parsedAge != null) {
                    "Lock In Guess ($parsedAge)"
                } else {
                    "Enter Age 1–100"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun KeypadDigitButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
