package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = LavenderPrimary,
    onPrimary = SoftWhite,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = OnLavenderContainer,
    secondary = SageMint,
    onSecondary = SoftWhite,
    secondaryContainer = MintContainer,
    onSecondaryContainer = OnMintContainer,
    tertiary = ApricotCoral,
    onTertiary = SoftWhite,
    tertiaryContainer = BlushPeachContainer,
    onTertiaryContainer = OnBlushPeachContainer,
    background = WarmCream,
    onBackground = InkText,
    surface = SoftWhite,
    onSurface = InkText,
    surfaceVariant = WarmLinen,
    onSurfaceVariant = MutedInk,
    surfaceContainerLow = WarmCream,
    surfaceContainer = WarmLinen,
    surfaceContainerHigh = SoftMist,
    outline = HairlineOutlineStrong,
    outlineVariant = HairlineOutline,
    error = ApricotCoral,
    onError = SoftWhite,
    errorContainer = BlushPeachContainer,
    onErrorContainer = OnBlushPeachContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkLavenderPrimary,
    onPrimary = DarkCanvas,
    primaryContainer = DarkLavenderContainer,
    onPrimaryContainer = DarkInkText,
    secondary = DarkSageMint,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkMintContainer,
    onSecondaryContainer = DarkInkText,
    tertiary = DarkApricotCoral,
    onTertiary = DarkCanvas,
    tertiaryContainer = DarkBlushContainer,
    onTertiaryContainer = DarkInkText,
    background = DarkCanvas,
    onBackground = DarkInkText,
    surface = DarkSurface,
    onSurface = DarkInkText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLow = DarkCanvas,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkApricotCoral,
    onError = DarkCanvas,
    errorContainer = DarkBlushContainer,
    onErrorContainer = DarkInkText
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ImposterPartyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
