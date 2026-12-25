package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun PastelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun PastelPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

@Composable
fun CircleOrderBadge(
    number: Int,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddRecentPlayersSection(
    availableRecent: List<String>,
    onAddQuickPlayer: (String) -> Unit,
    onRemoveRecentPlayer: (String) -> Unit,
    onClearRecentPlayers: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTagPrefix: String = "recent"
) {
    if (availableRecent.isEmpty()) return
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Saved Names?") },
            text = {
                Text(
                    text = "Remove all saved quick-add player names from this device?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearRecentPlayers()
                    }
                ) {
                    Text("Clear Saved")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick Add Recent",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = { showClearConfirm = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("${testTagPrefix}_clear_saved_button")
            ) {
                Text(
                    text = "Clear saved",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableRecent.forEach { name ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50))
                                .clickable { onAddQuickPlayer(name) }
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(start = 12.dp, end = 8.dp)
                                .testTag("${testTagPrefix}_quick_add_$name"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50))
                                .clickable { onRemoveRecentPlayer(name) }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("${testTagPrefix}_quick_remove_$name"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove $name from saved names",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DEFAULT_HOLD_UNLOCK_MS = 260

@Composable
fun HoldToUnlockCard(
    resetKey: Any?,
    title: String,
    subtitle: String = "Keep pressing for a moment so nobody peeks accidentally",
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.TouchApp,
    testTag: String? = null,
    compact: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    pressingBorderColor: Color = MaterialTheme.colorScheme.primary,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    progressTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    var isPressing by remember(resetKey) { mutableStateOf(false) }
    var unlocked by remember(resetKey) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(resetKey, isPressing, unlocked) {
        if (isPressing && !unlocked) {
            delay(DEFAULT_HOLD_UNLOCK_MS.toLong())
            unlocked = true
            isPressing = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
        }
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isPressing && !unlocked) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hold_unlock_scale"
    )
    val holdProgress by animateFloatAsState(
        targetValue = if (isPressing || unlocked) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isPressing && !unlocked) DEFAULT_HOLD_UNLOCK_MS else 120,
            easing = LinearEasing
        ),
        label = "hold_unlock_progress"
    )

    val cardShape = RoundedCornerShape(if (compact) 20.dp else 24.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
            scaleX = cardScale
            scaleY = cardScale
        }
        .clip(cardShape)
        .pointerInput(resetKey, unlocked) {
            if (!unlocked) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressing = true
                    waitForUpOrCancellation()
                    isPressing = false
                }
            }
        }
    val taggedModifier = if (testTag != null) baseModifier.testTag(testTag) else baseModifier

    Surface(
        modifier = taggedModifier,
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (isPressing) 2.dp else 1.5.dp, if (isPressing) pressingBorderColor else borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (compact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 48.dp else 68.dp)
                    .clip(CircleShape)
                    .background(badgeContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(if (compact) 24.dp else 34.dp)
                )
            }
            Text(
                text = title,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
                textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = { holdProgress },
                modifier = Modifier
                    .width(if (compact) 160.dp else 180.dp)
                    .height(6.dp)
                    .clip(CircleShape),
                color = progressColor,
                trackColor = progressTrackColor
            )
        }
    }
}

internal data class RuleSection(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GameRulesBottomSheet(
    title: String,
    playerBadge: String,
    overviewTitle: String = "What Is This Game? (Overview)",
    introText: String,
    goalText: String,
    flowSummary: String,
    rules: List<RuleSection>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                PastelPill(text = playerBadge)
            }

            PastelCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = overviewTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = introText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = goalText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PastelPill(
                        text = flowSummary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text(
                text = "Step-by-Step in This App",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            rules.forEach { section ->
                GuideRow(
                    icon = section.icon,
                    title = section.title,
                    body = section.body
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Got It")
            }
        }
    }
}

@Composable
fun HowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Imposter · How to Play",
        playerBadge = "3+ Players",
        overviewTitle = "What Is Imposter? (Game Overview)",
        introText = "Inspired by classic hidden-word deduction party games (like Spyfall and Undercover). Almost everyone shares the same secret word or prompt—except one or more hidden Imposters who don't know it and have to bluff their way through!",
        goalText = "Goal & Basic Rules: Crew players give short, clever clues to prove they know the secret without making it too obvious. Imposters listen carefully and try to blend in. Afterward, debate who sounded suspicious and vote to catch every Imposter.",
        flowSummary = "Setup → Pass & Hold Reveal → Circle Clues/Answers → Group Vote → Reveal",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Setup & Secret Pass-and-Hold",
                body = "Enter players in exact seating order, pick how many Imposters are hidden (even 0 Imposters for a surprise all-crew twist!), and choose Words Mode or Questions Mode. Pass the device around so each player taps their name and holds briefly to unlock their card."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Words Mode vs. Questions Mode",
                body = "Words Mode: Crew members see the Secret Word and Category; Imposters see only the Category. Questions Mode: Crew members quietly type their answer to the real prompt; Imposters get a subtly different prompt without knowing they are the Imposter!"
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Circle Clues & Speaking Order",
                body = "A random starting player is chosen, then turns proceed clockwise in seating order. In Words Mode, give a 1-word or short clue without saying the secret word directly. In Questions Mode, reveal the main question and share answers aloud."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Discussion Timer, Voting & Winning",
                body = "Debate freely before the discussion timer runs out, then lock in the group's accusation (or vote \"No Imposters\"). Crew wins ONLY if every Imposter is caught (or everyone correctly picks \"No Imposters\" when 0 exist); missing even 1 Imposter gives Evil the win!"
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
private fun GuideRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun JustOneHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Just One · How to Play",
        playerBadge = "3+ Players",
        overviewTitle = "What Is Just One? (Game Overview)",
        introText = "Based on the hit cooperative board game Just One. There are no traitors—everyone plays together on the same team to help one rotating Guesser identify a secret Mystery Word across a 13-card deck.",
        goalText = "Goal & Golden Rule: Each teammate writes only 1-word clues in secret—no spaces, no acronyms (like NASA, USA, or LOL), and no unnatural hyphenated words (like fast-food or fire-truck). Before the Guesser looks, duplicate, same-root, hyphenated, or invalid clues cancel out!",
        flowSummary = "Random Mystery Word → Secret 1-Word Clues → Cancel Duplicates → 1 Guess → Score",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Rotate Guesser & Deal Word",
                body = "The Guesser changes clockwise each card. A random Mystery Word is automatically assigned for everyone else—only the Guesser looks away!"
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Secret One-Word Clues (Pass & Play or Paper)",
                body = "Every other player holds to reveal the Mystery Word and submits only 1-word clues (no spaces, no acronyms, no unnatural hyphenated words, and no translations or variants of the word). Official 3-player rule: with 3 players, each clue writer submits 2 separate clues!"
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Auto-Cancel Matching, Hyphenated & Invalid Clues",
                body = "Identical words, plurals, same word roots, minor spelling variants, hyphenated compounds, and clues matching the Mystery Word cancel automatically. Writers review together and tap any borderline clue to toggle it off or back on."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Final Guess & Official Deck Scoring",
                body = "The Guesser sees only the surviving clues and gets 1 guess (or can skip safely). Correct scores +1! Wrong or Skipped loses only that card (no extra penalty). With 8+ players, Auto mode scales to 2 turns per player."
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun EndRoundConfirmDialog(
    onConfirmLeave: () -> Unit,
    onDismiss: () -> Unit,
    title: String = "Leave Current Round?",
    body: String = "Returning to Setup will end this round and clear the current role assignments."
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLeave) {
                Text("End Game")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay")
            }
        }
    )
}

@Composable
fun ImposterGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 10f
                    translationX = size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -6f
                    translationX = -size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.tertiary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_imposter_mask),
                    contentDescription = "Imposter icon",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@Composable
fun JustOneGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -10f
                    translationX = -size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 6f
                    translationX = size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "1",
                    fontSize = (size.value * 0.56f).sp,
                    lineHeight = (size.value * 0.58f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
    }
}

@Composable
fun EmpireGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 11f
                    translationX = size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -5f
                    translationX = -size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.tertiary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_empire_crown),
                    contentDescription = "Empire game icon",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@Composable
fun EmpireHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Empire · How to Play",
        playerBadge = "3+ Players + Host",
        overviewTitle = "What Is Empire? (Game Overview)",
        introText = "A classic spoken memory-and-deduction party game (sometimes played as Celebrities or Fishbowl) that needs nothing more than secret names and sharp memory.",
        goalText = "Goal & Basic Rules: Everyone privately submits a famous person or fictional character, and the host reads the full shuffled list aloud twice—no writing anything down! On your turn, guess who submitted a name. Guess right to capture them (and their whole team) into your Empire; guess wrong and your turn ends. Last Empire standing wins!",
        flowSummary = "Secret Names → +3 Host Fakes → Read Aloud Twice → Guess & Merge Empires",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Collect Secret Identities",
                body = "Each player privately tells the host one famous person or fictional character (anything everyone at the table will recognize). Use \"Mask List\" while typing so nobody else peeks at submitted names."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Add 3 Host Decoy Names",
                body = "Once all player names are added, the host secretly enters 3 extra fake decoy names that fit the group's vibe. The app shuffles all real and fake names together."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Read Aloud Twice (No Notes!)",
                body = "The host reads the entire shuffled board aloud two times in a row—players must rely purely on memory! On your turn, guess any uncaptured player's secret name."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Capture Empires & Cross Off Names",
                body = "Guess right and that player (plus their whole team!) joins your Empire, and you keep guessing. Guess a wrong person—or accidentally guess one of the 3 highlighted fakes—and your turn ends. Tap names on the board to cross them off: checked-off names move to the bottom while remaining names stay in their original read order at the top."
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun MafiaGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -10f
                    translationX = -size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 6f
                    translationX = size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_mafia_fedora),
                    contentDescription = "Mafia game icon",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@Composable
fun MafiaHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Mafia · How to Play",
        playerBadge = "4+ Players + Mod",
        overviewTitle = "What Is Mafia? (Game Overview)",
        introText = "The classic social-deduction party game where an uninformed majority (Town) tries to uncover a secret minority (Mafia), led by one neutral Moderator who keeps the Night and Day rounds flowing.",
        goalText = "Goal & Basic Rules: Everyone closes their eyes each Night while Mafia secretly choose someone to eliminate and Town specialists (Doctor, Detective) save or inspect players. Each Day, everyone wakes up, debates who is lying, and votes someone out. Town wins when all Mafia are out; Mafia win if they equal or outnumber Town.",
        flowSummary = "Setup → Secret Hold-Reveal → Hand to Moderator → Night / Morning / Day Vote Loop",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Roles, Moderator & Pass-and-Hold",
                body = "Pick Mafia count plus optional Doctor, Detective, Godfather, Jester, or Mayor. Pass the phone so players press & hold to learn their role (Mafia see fellow Mafia), then hand the device solely to the Moderator."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Night Phase (Moderator Guided)",
                body = "Everyone closes eyes. Mafia quietly point to 1 elimination target. Doctor chooses 1 living player to protect (cannot protect the same player two nights in a row). Detective inspects 1 player—Godfather reads as Innocent!"
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Morning News & Day Discussion",
                body = "Moderator reveals overnight news (who died and their role, or if Doctor saved them). Living players debate within the timer; an active Mayor can reveal their badge to count as 2 votes."
            ),
            RuleSection(
                icon = Icons.Rounded.Gavel,
                title = "4. Eliminations & Win Conditions",
                body = "Day ends with a majority vote elimination (or a Skip/Tie). Town wins when all Mafia are eliminated. Mafia win when living Mafia equal or outnumber remaining players. Jester wins solo immediately if Town votes them out during the Day!"
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun ActYourAgeGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 10f
                    translationX = size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -6f
                    translationX = -size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_act_your_age_cake),
                    contentDescription = "Act Your Age icon",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@Composable
fun ActYourAgeHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Act Your Age · How to Play",
        playerBadge = "3+ Players",
        overviewTitle = "What Is Act Your Age? (Game Overview)",
        introText = "A fast, hilarious improv-and-guessing game where one player takes the hot seat as the Actor and receives a secret random age from 1 to 100.",
        goalText = "Goal & Basic Rules: Everyone else asks everyday lifestyle questions (\"What's in your fridge?\" or \"How was your Friday night?\"), and the Actor answers completely in character without ever saying the number. Players secretly lock in an age guess 1–100—the closest guesser(s) score points, and an exact guess scores a bonus for the Actor!",
        flowSummary = "Secret Age → Pick 1 Question From Hand → Group Q&A → Secret Guesses → Score",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Rotations & Secret Age (1–100)",
                body = "Choose 1, 2, or 3 full circle rotations (everyone acts once per rotation using a non-repeating 1–100 deck). The active Actor holds to see their secret age and responds in character without ever stating the number."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Private 5-Card Question Hands",
                body = "Every player holds a persistent 5-card hand. Pass the phone so each guesser secretly chooses 1 question card to ask (keeping their other 4 cards and drawing 1 new replacement card immediately)."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Group Read-Out & Secret Guesses",
                body = "All chosen questions appear in a shared list—read them aloud while the Actor answers in character! Next, pass the phone around for private 1–100 guesses via the keypad."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Official Scoring & Exact Bonus",
                body = "Closest guesser(s) to the Actor's secret age earn +1 point (if tied for closest, every tied player scores +1!). If any player nails the exact age, the Actor ALSO receives +1 bonus point!"
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun WerewolfGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -10f
                    translationX = -size.value * 0.14f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 6f
                    translationX = size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.tertiary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_werewolf_moon),
                    contentDescription = "One Night Ultimate Werewolf icon",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(size * 0.58f)
                )
            }
        }
    }
}

@Composable
fun WerewolfHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "One Night Ultimate Werewolf · How to Play",
        playerBadge = "3–10 Players · Charon Voice Host",
        overviewTitle = "What Is One Night Werewolf? (Game Overview)",
        introText = "Based on the hit 10-minute card game One Night Ultimate Werewolf. Unlike classic Mafia/Werewolf, nobody gets eliminated early and there is no Moderator—everyone plays through one chaotic Night followed by one quick Day debate and single final vote!",
        goalText = "Goal & Basic Rules: Deal 1 secret role per player plus 3 extra cards face-down in the Center. During Night, special roles secretly peek at or swap cards—meaning your team can change while you sleep! After a brief debate, vote all at once: Village wins if a Werewolf dies (or if no Werewolves are in players' hands & nobody dies); Werewolves win if they survive.",
        flowSummary = "Setup (N+3 Deck) → Role Reveal → Pass-Around Night (With Decoys) → Day Debate → Private Vote",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Setup (N + 3 Role Deck)",
                body = "Add 3 to 10 players and pick exactly Player Count + 3 role cards (use a Recommended Preset or customize freely). Three cards sit face-down in the Center (Center 1, 2, 3). Pass the phone so everyone secretly views their starting role."
            ),
            RuleSection(
                icon = Icons.Rounded.NightsStay,
                title = "2. Blind Pass-Around Night & Decoys",
                body = "The Charon voice host introduces Night with a brief pause before each player takes a private turn in circle order. Active roles peek or swap (swaps still resolve strictly in canonical order: Werewolves → Minion → Seer → Robber → Troublemaker → Drunk → Insomniac), while passive roles tap 2 Night Watch decoy seals so nobody hears who has an ability! If Insomniac is in play, everyone does a quick 1-tap Morning Check right before dawn."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Day Debate & Night Swap Secrets",
                body = "Charon announces dawn with a brief settle pause before the Day timer begins. Discuss claims (use View Role Reference anytime to see which cards started in play). Watch out: Robber, Troublemaker, and Drunk swaps change your true team—and you win or lose by your FINAL card!"
            ),
            RuleSection(
                icon = Icons.Rounded.Gavel,
                title = "4. Pass-and-Play Voting & Win Conditions",
                body = "Vote privately (you cannot vote for yourself). Highest votes (2+ required) are eliminated; tied top players all die, and if everyone gets 1 vote, nobody dies. Hunter takes their vote target down with them! Village wins if a Werewolf dies (or if no Werewolves are in players' hands & nobody dies). Tanner wins if killed (sharing with Village if a Wolf also dies). Otherwise Werewolves win!"
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun ScorecardGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -9f
                    translationX = -size.value * 0.13f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 6f
                    translationX = size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.secondary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Scoreboard,
                    contentDescription = "Scorecard icon",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(size * 0.50f)
                )
            }
        }
    }
}

@Composable
fun GroupingToolGameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val cardWidth = size * 0.72f
    val cardHeight = size * 0.88f
    val corner = (size.value * 0.22f).dp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 10f
                    translationX = size.value * 0.13f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {}
        Surface(
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -6f
                    translationX = -size.value * 0.06f
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Grouping Tool icon",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(size * 0.50f)
                )
            }
        }
    }
}





