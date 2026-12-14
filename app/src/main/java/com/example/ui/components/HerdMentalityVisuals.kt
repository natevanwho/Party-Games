package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PinkCowMooStyle

data class HerdStandingDisplay(
    val id: String,
    val name: String,
    val cows: Int,
    val roundsWon: Int,
    val hasPinkCow: Boolean
)

@Composable
fun HerdMentalityGameBadge(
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
                SillyPinkCowIllustration(
                    isMooing = false,
                    modifier = Modifier.size(size * 0.56f),
                    contentDescription = "Herd Mentality game icon"
                )
            }
        }
    }
}

@Composable
fun HerdMentalityHowToPlaySheet(onDismiss: () -> Unit) {
    GameRulesBottomSheet(
        title = "Herd Mentality · How to Play",
        playerBadge = "3+ Players · QR Room & Pass",
        overviewTitle = "What Is Herd Mentality?",
        introText = "The hilarious party game where blending in is everything! Read a quick consensus prompt, lock in the first answer you think EVERYONE else will pick, and build a herd of 8 cows.",
        goalText = "Goal & Basic Rules: Match the strictly largest group of answers (2+ players) to earn +1 Cow token. If the top group is tied or nobody matches, 0 cows are awarded. If ONE sole player writes an odd-one-out answer nobody else wrote, they get cursed with the Silly Pink Cow (and you CANNOT win the game while holding it)!",
        flowSummary = "Read Prompt → Secret Answer → Auto-Match & Merge → Award Cows / Pink Cow → First Free Player to 8 Wins",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Think Like the Herd",
                body = "Everyone secretly submits a short 1–3 word answer to the prompt on their own phone (via QR Room) or in Pass & Play."
            ),
            RuleSection(
                icon = Icons.AutoMirrored.Rounded.MergeType,
                title = "2. Auto-Match & Host Merge",
                body = "Similar answers like \"Fries\" and \"French fries\" auto-group together! During Review, the Host can tap any two groups to merge them—or tap a chip to split an answer out—with a live scoring preview."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "3. The Silly Pink Cow Curse",
                body = "Only a SOLE odd-one-out answer (a single group of size 1) transfers the Pink Cow—and their phone belts out a loud funny Moo and keeps mooing randomly while they hold it! If 0 or 2+ solo answers happen, the Pink Cow stays put."
            ),
            RuleSection(
                icon = Icons.Rounded.EmojiEvents,
                title = "4. Reaching 8 Cows & Tiebreakers",
                body = "First Pink-Cow-free player to reach 8 cow tokens wins! If two or more eligible players hit 8+ in the same round, sudden-death raises the target (+1 cow) until one leader pulls ahead."
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun SillyPinkCowIllustration(
    isMooing: Boolean,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Silly Pink Cow"
) {
    val infinite = rememberInfiniteTransition(label = "pink_cow_bob")
    val idleBob by infinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pink_cow_bob_y"
    )
    val mooScale by animateFloatAsState(
        targetValue = if (isMooing) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 360f),
        label = "pink_cow_moo_scale"
    )
    val mooTilt by animateFloatAsState(
        targetValue = if (isMooing) -7f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 300f),
        label = "pink_cow_moo_tilt"
    )

    val pinkHide = Color(0xFFFFA8C8)
    val pinkSpot = Color(0xFFE0578A)
    val pinkSnout = Color(0xFFFFD3E2)
    val hornCream = Color(0xFFFFF3C8)
    val inkDark = Color(0xFF2B2028)
    val tonguePink = Color(0xFFFF4B7B)

    Canvas(
        modifier = modifier
            .graphicsLayer {
                translationY = idleBob
                scaleX = mooScale
                scaleY = mooScale
                rotationZ = mooTilt
            }
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.045f).coerceAtLeast(1.5f)

        // Horns
        val hornPathL = Path().apply {
            moveTo(w * 0.25f, h * 0.25f)
            quadraticTo(w * 0.14f, h * 0.08f, w * 0.24f, h * 0.05f)
            quadraticTo(w * 0.30f, h * 0.10f, w * 0.33f, h * 0.22f)
            close()
        }
        val hornPathR = Path().apply {
            moveTo(w * 0.75f, h * 0.25f)
            quadraticTo(w * 0.86f, h * 0.08f, w * 0.76f, h * 0.05f)
            quadraticTo(w * 0.70f, h * 0.10f, w * 0.67f, h * 0.22f)
            close()
        }
        drawPath(hornPathL, hornCream)
        drawPath(hornPathL, inkDark, style = Stroke(width = strokeW * 0.7f))
        drawPath(hornPathR, hornCream)
        drawPath(hornPathR, inkDark, style = Stroke(width = strokeW * 0.7f))

        // Floppy ears
        drawOval(
            color = pinkHide,
            topLeft = Offset(w * 0.04f, h * 0.25f),
            size = Size(w * 0.22f, h * 0.14f)
        )
        drawOval(
            color = inkDark,
            topLeft = Offset(w * 0.04f, h * 0.25f),
            size = Size(w * 0.22f, h * 0.14f),
            style = Stroke(width = strokeW * 0.7f)
        )
        drawOval(
            color = pinkHide,
            topLeft = Offset(w * 0.74f, h * 0.25f),
            size = Size(w * 0.22f, h * 0.14f)
        )
        drawOval(
            color = inkDark,
            topLeft = Offset(w * 0.74f, h * 0.25f),
            size = Size(w * 0.22f, h * 0.14f),
            style = Stroke(width = strokeW * 0.7f)
        )

        // Head base
        drawRoundRect(
            color = pinkHide,
            topLeft = Offset(w * 0.18f, h * 0.17f),
            size = Size(w * 0.64f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )
        // Silly cow spots
        drawOval(
            color = pinkSpot,
            topLeft = Offset(w * 0.23f, h * 0.21f),
            size = Size(w * 0.19f, h * 0.16f)
        )
        drawCircle(
            color = pinkSpot,
            radius = w * 0.075f,
            center = Offset(w * 0.70f, h * 0.36f)
        )
        drawRoundRect(
            color = inkDark,
            topLeft = Offset(w * 0.18f, h * 0.17f),
            size = Size(w * 0.64f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
            style = Stroke(width = strokeW)
        )

        // Googly eyes (asymmetric pupils for extra silliness!)
        drawCircle(color = Color.White, radius = w * 0.095f, center = Offset(w * 0.36f, h * 0.40f))
        drawCircle(color = inkDark, radius = w * 0.095f, center = Offset(w * 0.36f, h * 0.40f), style = Stroke(width = strokeW * 0.6f))
        drawCircle(color = inkDark, radius = w * 0.045f, center = Offset(w * 0.385f, h * 0.39f))

        drawCircle(color = Color.White, radius = w * 0.105f, center = Offset(w * 0.64f, h * 0.39f))
        drawCircle(color = inkDark, radius = w * 0.105f, center = Offset(w * 0.64f, h * 0.39f), style = Stroke(width = strokeW * 0.6f))
        drawCircle(color = inkDark, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.415f))

        // Snout
        drawRoundRect(
            color = pinkSnout,
            topLeft = Offset(w * 0.20f, h * 0.54f),
            size = Size(w * 0.60f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawRoundRect(
            color = inkDark,
            topLeft = Offset(w * 0.20f, h * 0.54f),
            size = Size(w * 0.60f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = strokeW * 0.85f)
        )
        // Nostrils
        drawOval(color = inkDark, topLeft = Offset(w * 0.32f, h * 0.61f), size = Size(w * 0.07f, h * 0.09f))
        drawOval(color = inkDark, topLeft = Offset(w * 0.61f, h * 0.61f), size = Size(w * 0.07f, h * 0.09f))

        // Mouth: big cheeky "MOOO!" open mouth when mooing, goofy smile + tongue otherwise
        if (isMooing) {
            drawOval(
                color = inkDark,
                topLeft = Offset(w * 0.38f, h * 0.72f),
                size = Size(w * 0.24f, h * 0.13f)
            )
            drawOval(
                color = tonguePink,
                topLeft = Offset(w * 0.43f, h * 0.77f),
                size = Size(w * 0.14f, h * 0.07f)
            )
        } else {
            val smile = Path().apply {
                moveTo(w * 0.37f, h * 0.75f)
                quadraticTo(w * 0.50f, h * 0.84f, w * 0.63f, h * 0.75f)
            }
            drawPath(smile, inkDark, style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))
            // Silly little tongue sticking out
            drawOval(
                color = tonguePink,
                topLeft = Offset(w * 0.50f, h * 0.77f),
                size = Size(w * 0.09f, h * 0.08f)
            )
        }
    }
}

@Composable
fun CowTokenIcon(
    isPink: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hide = if (isPink) Color(0xFFFFA8C8) else Color(0xFFFAF7F2)
    val spot = if (isPink) Color(0xFFE0578A) else Color(0xFF3A3542)
    val snout = if (isPink) Color(0xFFFFD3E2) else Color(0xFFF6D2CE)
    val border = Color(0xFF2B2028)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.08f).coerceAtLeast(1.2f)
        drawCircle(color = hide, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.52f))
        drawCircle(color = spot, radius = w * 0.12f, center = Offset(w * 0.34f, h * 0.34f))
        drawCircle(color = spot, radius = w * 0.10f, center = Offset(w * 0.66f, h * 0.40f))
        drawCircle(color = border, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(sw))
        drawRoundRect(
            color = snout,
            topLeft = Offset(w * 0.25f, h * 0.58f),
            size = Size(w * 0.50f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        drawCircle(color = border, radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.48f))
        drawCircle(color = border, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.48f))
    }
}

@Composable
fun PinkCowMooStyleSelector(
    selectedStyle: PinkCowMooStyle,
    onSelectStyle: (PinkCowMooStyle) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PinkCowMooStyle.entries.forEach { style ->
                val isSelected = style == selectedStyle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectStyle(style) }
                        .testTag("${testTagPrefix}_moo_style_${style.wireValue}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onTertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (!compact) {
            Text(
                text = selectedStyle.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HerdCowStackHud(
    myName: String?,
    myCows: Int,
    winTargetCows: Int,
    pinkCowHolderName: String?,
    isMePinkCowHolder: Boolean,
    playersCount: Int,
    isMooing: Boolean,
    mooEnabled: Boolean,
    onToggleMooSound: () -> Unit,
    onTapCowMoo: () -> Unit,
    onExpandStandings: () -> Unit,
    modifier: Modifier = Modifier,
    mooStyle: PinkCowMooStyle = PinkCowMooStyle.MIXED,
    onSelectMooStyle: ((PinkCowMooStyle) -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Non-blocking Silly Pink Cow Companion ONLY when THIS player holds it
        AnimatedVisibility(visible = isMePinkCowHolder) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.88f),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("herd_pink_cow_companion_banner")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    IconButton(
                        onClick = onToggleMooSound,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .testTag("herd_pink_cow_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (mooEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (mooEnabled) "Mute Pink Cow moos" else "Enable Pink Cow moos",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTapCowMoo)
                                .testTag("herd_pink_cow_tap_moo"),
                            contentAlignment = Alignment.Center
                        ) {
                            SillyPinkCowIllustration(
                                isMooing = isMooing,
                                modifier = Modifier.size(116.dp),
                                contentDescription = "Your Silly Pink Cow mascot — tap to moo"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isMooing) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Text(
                                text = if (isMooing) "MOOOOO!" else "You Have the Pink Cow!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isMooing) {
                                    MaterialTheme.colorScheme.onTertiary
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = "You can't win until someone else stands alone. Tap the big Pink Cow to moo!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                        )
                        if (mooEnabled && onSelectMooStyle != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            PinkCowMooStyleSelector(
                                selectedStyle = mooStyle,
                                onSelectStyle = onSelectMooStyle,
                                testTagPrefix = "herd_hud",
                                compact = true
                            )
                        }
                    }
                }
            }
        }

        // Personal Cow Stack HUD + Everyone-Else Pink Cow Holder Pill + Standings Expander
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onExpandStandings)
                .testTag("herd_cow_stack_hud")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!myName.isNullOrBlank()) "$myName's Herd Stack" else "Your Herd Stack",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$myCows / $winTargetCows cows to win",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Everyone else sees compact Pink Cow badge with current holder's name inside
                        if (!isMePinkCowHolder) {
                            PinkCowHolderPill(
                                holderName = pinkCowHolderName,
                                modifier = Modifier.testTag("herd_pink_cow_holder_pill")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "$playersCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = "View full herd standings",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Live visual cow token stack
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val slots = maxOf(winTargetCows, myCows)
                    for (idx in 0 until slots) {
                        val filled = idx < myCows
                        Surface(
                            shape = CircleShape,
                            color = if (filled) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (filled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (filled) {
                                    CowTokenIcon(modifier = Modifier.size(18.dp))
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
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

@Composable
fun PinkCowHolderPill(
    holderName: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (holderName != null) 0.9f else 0.45f),
        border = BorderStroke(
            1.dp,
            if (holderName != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CowTokenIcon(isPink = true, modifier = Modifier.size(16.dp))
            Text(
                text = holderName ?: "Barn",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HerdStandingsBottomSheet(
    players: List<HerdStandingDisplay>,
    winTargetCows: Int,
    pinkCowHolderId: String?,
    myPlayerId: String?,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Herd Standings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "First Pink-Cow-free player to $winTargetCows cows wins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("herd_standings_close_button")
                ) {
                    Text("Done")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(players, key = { _, p -> p.id }) { index, player ->
                    val isPinkHolder = player.id == pinkCowHolderId || player.hasPinkCow
                    val isMe = myPlayerId != null && player.id == myPlayerId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isPinkHolder -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                            isMe -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isPinkHolder || isMe) 1.5.dp else 1.dp,
                            color = when {
                                isPinkHolder -> MaterialTheme.colorScheme.tertiary
                                isMe -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Text(
                                        text = "#${index + 1} ${player.name}" + if (isMe) " (You)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isPinkHolder) {
                                        PinkCowHolderPill(holderName = "Pink Cow")
                                    }
                                }
                                PastelPill(
                                    text = "${player.cows} / $winTargetCows",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (player.cows.toFloat() / winTargetCows.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isPinkHolder) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
