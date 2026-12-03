package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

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

private data class RuleSection(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameRulesBottomSheet(
    title: String,
    playerBadge: String,
    introText: String,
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            text = "Introduction",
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
                }
            }

            Text(
                text = "Official Rules",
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
        title = "Imposter · Rules",
        playerBadge = "3+ Players",
        introText = "A fast social-deduction party game on one shared device. Crew members know the real prompt while secret Imposters bluff their way through—unless the table sets 0 Imposters as a twist!",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Setup & Secret Pass-and-Hold",
                body = "Add players in exact seating order, pick the Imposter count (even 0 for a sneaky all-crew round), and choose Words or Questions mode. Pass the phone around—each player taps their name and presses & holds briefly to unlock their card."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Words Mode vs. Questions Mode",
                body = "Words Mode: Crew see the Secret Word and Category; Imposters see only the Category. Questions Mode: Crew answer the real prompt privately; Imposters receive a subtly altered prompt without knowing it."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Circle Speaking Order",
                body = "One player is randomly spotlighted to go first, and clues or read-out answers continue clockwise in seating order. Never say the exact secret word directly."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Discussion, Voting & Winning",
                body = "Debate before the discussion timer runs out, then accuse every suspect together (or vote \"No Imposters\"). Crew win only if every Imposter is caught cleanly; any missed Imposter lets the Imposters escape!"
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
        title = "Just One · Rules",
        playerBadge = "3+ Players",
        introText = "A cooperative word-guessing game where the whole table teams up to help one Guesser per card—but duplicate clues cancel out before the Guesser ever sees them!",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Pick a Number (1–5)",
                body = "Each card rotates the Guesser clockwise. Without peeking at the words, the Guesser chooses slot 1 to 5 to pick that round's mystery word."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Secret One-Word Clues",
                body = "Everyone else holds to reveal the word and enters one single word (no spaces or translations). Official 3-player rule: with 3 players, each writer submits 2 separate clues! Paper Mode is also available."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Cancel Duplicate & Invalid Clues",
                body = "Matching clues—including plurals, root forms, slight misspellings, and direct matches to the mystery word—are auto-canceled. Writers review together and tap any borderline clue to toggle it."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Guessing & Deck Scoring",
                body = "The Guesser makes 1 guess from the surviving clues (or skips if all were canceled). Classic decks have 13 cards (scaling to 2 turns each with 8+ players); score +1 per Correct word."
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
        title = "Empire · Rules",
        playerBadge = "3+ Players + Host",
        introText = "A hilarious memory-and-bluffing party game where everyone hides behind a famous or fictional identity—and tries to deduce who chose which name to build the biggest empire!",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Gather Secret Names",
                body = "Each player privately gives the host one famous or fictional name. Toggle \"Mask List\" anytime so nearby players cannot peek at the screen."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Host Adds 3 Fake Decoy Names",
                body = "Once all player names are locked in, the host adds 3 extra decoy names. All real and fake names are shuffled together into one pool."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Read Aloud Twice & Deduce",
                body = "The host reads the complete shuffled list aloud twice—no writing down! Players take turns guessing which name belongs to which person; a right guess captures that player's team, while a wrong guess passes the turn."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Track Eliminations & Fakes",
                body = "Fake names stay highlighted for the host so they are never accused by mistake. Tap any name to cross it off as empires merge until one empire captures everyone!"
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
        title = "Mafia · Rules",
        playerBadge = "4+ Players + Mod",
        introText = "The classic hidden-roles showdown between the uninformed Town and the coordinated Mafia, guided by one neutral Dedicated Moderator.",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Roles & Pass-and-Hold Reveal",
                body = "Set Mafia count plus optional Doctor, Detective, Godfather, Jester, or Mayor. Pass the phone so every player holds to see their role (Mafia also learn their teammates), then hand the phone exclusively to the Moderator."
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Night Actions (Moderator Scripted)",
                body = "Everyone closes eyes. Mafia agree on a target. Doctor protects 1 living player (never the same player two nights in a row). Detective checks 1 player—the Godfather reads Innocent to the Detective!"
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Morning News & Day Discussion",
                body = "Moderator announces who was saved or eliminated (and reveals eliminated roles). Living players debate within the timer; if Mayor is active, they may claim a 2× Day vote."
            ),
            RuleSection(
                icon = Icons.Rounded.Gavel,
                title = "4. Official Win Conditions",
                body = "Town wins when all Mafia are eliminated. Mafia win when living Mafia equal or outnumber remaining players. Jester wins solo immediately if Town votes them out during a Day vote!"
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
        title = "Act Your Age · Rules",
        playerBadge = "3+ Players",
        introText = "Can your friends guess whether you're acting 6, 37, or 84? One player adopts a secret age from 1 to 100 while everyone else grills them with question cards.",
        rules = listOf(
            RuleSection(
                icon = Icons.Rounded.TouchApp,
                title = "1. Rotations & Secret Age (1–100)",
                body = "Choose 1, 2, or 3 full circle rotations (everyone acts once per rotation using a non-repeating 1–100 deck). The active Actor holds to peek at their secret age—stay in character and never say the number!"
            ),
            RuleSection(
                icon = Icons.Rounded.AutoAwesome,
                title = "2. Secret 5-Card Hand Selection",
                body = "Every player holds a persistent 5-card hand. Pass the phone so each guesser secretly locks in 1 question without knowing what others chose, keeps their other 4 cards, and immediately draws 1 new card."
            ),
            RuleSection(
                icon = Icons.Rounded.Forum,
                title = "3. Group Q&A Read-Out & Secret Guesses",
                body = "Once all guessers have picked, go around the circle reading every chosen question aloud while the Actor answers in character. Then pass the phone around for private 1–100 guesses."
            ),
            RuleSection(
                icon = Icons.Rounded.HowToVote,
                title = "4. Official Scoring & Ties",
                body = "The closest guesser earns +1 point. If two or more guessers tie for closest, ALL tied closest players earn +1 point! If anyone guesses the exact age, the Actor ALSO earns +1 bonus point."
            )
        ),
        onDismiss = onDismiss
    )
}



