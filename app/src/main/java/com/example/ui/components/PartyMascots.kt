package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Goofy Sus Spy mascot for Imposter ("investigate" | "caught" | "escaped").
 * Strictly visual character polish — NO background music in Imposter.
 */
@Composable
fun SusSpyMascot(
    variant: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val infinite = rememberInfiniteTransition(label = "sus_spy_anim")
    val bob by infinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sus_spy_bob"
    )
    val coatColor = when (variant) {
        "caught" -> Color(0xFFF39C7B)
        "escaped" -> Color(0xFFB58AE6)
        else -> Color(0xFF7B93E6)
    }
    val hatColor = Color(0xFF332E40)
    val brimColor = Color(0xFF474157)
    val skinColor = Color(0xFFFFE5D0)
    val ink = Color(0xFF231F2C)

    val desc = when (variant) {
        "caught" -> "Sus Spy mascot caught in spotlight"
        "escaped" -> "Sneaky Sus Spy mascot escaping"
        else -> "Sus Spy mascot investigating"
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bob
                rotationZ = if (variant == "escaped") -5f else if (variant == "caught") 4f else 0f
            }
            .semantics { contentDescription = desc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.042f).coerceAtLeast(1.5f)

        // Spotlight ring when caught
        if (variant == "caught") {
            drawCircle(
                color = Color(0x55FFD95A),
                radius = w * 0.47f,
                center = Offset(w * 0.5f, h * 0.52f)
            )
        }

        // Trench coat collar / body
        val coatPath = Path().apply {
            moveTo(w * 0.16f, h * 0.94f)
            lineTo(w * 0.25f, h * 0.56f)
            lineTo(w * 0.75f, h * 0.56f)
            lineTo(w * 0.84f, h * 0.94f)
            close()
        }
        drawPath(coatPath, coatColor)
        drawPath(coatPath, ink, style = Stroke(width = sw))

        // Face peeking between hat & coat
        drawRoundRect(
            color = skinColor,
            topLeft = Offset(w * 0.26f, h * 0.34f),
            size = Size(w * 0.48f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.26f, h * 0.34f),
            size = Size(w * 0.48f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = sw * 0.8f)
        )

        // Fedora hat
        val crownPath = Path().apply {
            moveTo(w * 0.25f, h * 0.34f)
            lineTo(w * 0.32f, h * 0.12f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.12f)
            lineTo(w * 0.75f, h * 0.34f)
            close()
        }
        drawPath(crownPath, hatColor)
        drawPath(crownPath, ink, style = Stroke(width = sw * 0.8f))
        drawRoundRect(
            color = brimColor,
            topLeft = Offset(w * 0.12f, h * 0.31f),
            size = Size(w * 0.76f, h * 0.08f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.12f, h * 0.31f),
            size = Size(w * 0.76f, h * 0.08f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = sw * 0.75f)
        )

        // Eyes & expression
        if (variant == "caught") {
            // Surprised wide googly eyes + sweat drop
            drawCircle(Color.White, w * 0.075f, Offset(w * 0.39f, h * 0.46f))
            drawCircle(ink, w * 0.075f, Offset(w * 0.39f, h * 0.46f), style = Stroke(sw * 0.6f))
            drawCircle(ink, w * 0.032f, Offset(w * 0.39f, h * 0.46f))

            drawCircle(Color.White, w * 0.075f, Offset(w * 0.61f, h * 0.46f))
            drawCircle(ink, w * 0.075f, Offset(w * 0.61f, h * 0.46f), style = Stroke(sw * 0.6f))
            drawCircle(ink, w * 0.032f, Offset(w * 0.61f, h * 0.46f))

            drawOval(Color(0xFF56CCF2), Offset(w * 0.74f, h * 0.38f), Size(w * 0.07f, h * 0.10f))
        } else if (variant == "escaped") {
            // Cool dark sunglasses + cheeky grin
            drawRoundRect(ink, Offset(w * 0.30f, h * 0.42f), Size(w * 0.18f, h * 0.09f), CornerRadius(w * 0.03f, w * 0.03f))
            drawRoundRect(ink, Offset(w * 0.52f, h * 0.42f), Size(w * 0.18f, h * 0.09f), CornerRadius(w * 0.03f, w * 0.03f))
            drawLine(ink, Offset(w * 0.48f, h * 0.45f), Offset(w * 0.52f, h * 0.45f), strokeWidth = sw * 0.8f)
            val smirk = Path().apply {
                moveTo(w * 0.42f, h * 0.56f)
                quadraticTo(w * 0.52f, h * 0.60f, w * 0.60f, h * 0.53f)
            }
            drawPath(smirk, ink, style = Stroke(width = sw * 0.75f, cap = StrokeCap.Round))
        } else {
            // Side-eye peeking + magnifying glass
            drawCircle(Color.White, w * 0.068f, Offset(w * 0.40f, h * 0.46f))
            drawCircle(ink, w * 0.068f, Offset(w * 0.40f, h * 0.46f), style = Stroke(sw * 0.55f))
            drawCircle(ink, w * 0.032f, Offset(w * 0.425f, h * 0.46f))

            drawCircle(Color.White, w * 0.068f, Offset(w * 0.60f, h * 0.46f))
            drawCircle(ink, w * 0.068f, Offset(w * 0.60f, h * 0.46f), style = Stroke(sw * 0.55f))
            drawCircle(ink, w * 0.032f, Offset(w * 0.625f, h * 0.46f))

            // Magnifying glass bottom right
            drawLine(
                color = Color(0xFF7B4F2B),
                start = Offset(w * 0.74f, h * 0.72f),
                end = Offset(w * 0.89f, h * 0.89f),
                strokeWidth = sw * 1.4f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0x88BEEBFF), w * 0.13f, Offset(w * 0.68f, h * 0.66f))
            drawCircle(ink, w * 0.13f, Offset(w * 0.68f, h * 0.66f), style = Stroke(sw * 0.9f))
        }
    }
}

/**
 * Bold rotated "CANCELED!" rubber stamp badge for canceled Just One clues.
 */
@Composable
fun CanceledRubberStamp(
    modifier: Modifier = Modifier,
    text: String = "CANCELED!"
) {
    Surface(
        modifier = modifier.graphicsLayer { rotationZ = -4f },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Age bracket character badge for Act Your Age (Kid 1-9, Teen 10-19, Adult 20-59, Senior 60+).
 */
@Composable
fun AgeBracketBadge(
    age: Int,
    modifier: Modifier = Modifier
) {
    val (emoji, label, bgColor, fgColor) = when {
        age <= 9 -> Tuple4("🧸", "Kid · $age", Color(0xFFFFF1C9), Color(0xFF6B4E00))
        age <= 19 -> Tuple4("🎧", "Teen · $age", Color(0xFFDDF3FF), Color(0xFF0B4E73))
        age <= 59 -> Tuple4("☕", "Adult · $age", Color(0xFFE7F5E9), Color(0xFF1A5B2A))
        else -> Tuple4("👓", "Senior · $age", Color(0xFFF3E7FF), Color(0xFF4F217A))
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(text = emoji, style = MaterialTheme.typography.labelLarge)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fgColor
            )
        }
    }
}

private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Sparkle badge for 2-player Exact Pair (+3 pts) cards in Blank Slate.
 */
@Composable
fun ExactPairSparkleBadge(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Exact pair sparkle",
                tint = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "+3 Exact Pair",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSecondary
            )
        }
    }
}
