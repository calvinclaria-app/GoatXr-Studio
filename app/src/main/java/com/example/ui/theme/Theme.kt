package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GoatDarkColorScheme = darkColorScheme(
    primary = StudioAmber,
    onPrimary = StudioObsidian,
    primaryContainer = StudioAmberDim,
    onPrimaryContainer = StudioAmberGlow,
    secondary = StudioCyan,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioCyanDim,
    onSecondaryContainer = StudioCyan,
    tertiary = StudioEmerald,
    onTertiary = StudioObsidian,
    tertiaryContainer = StudioEmeraldDim,
    onTertiaryContainer = StudioEmerald,
    background = StudioObsidian,
    onBackground = InkPrimary,
    surface = StudioRack,
    onSurface = InkPrimary,
    surfaceVariant = StudioModule,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = StudioAbyss,
    surfaceContainerLow = StudioRack,
    surfaceContainer = StudioModule,
    surfaceContainerHigh = StudioElevated,
    surfaceContainerHighest = StudioBevel,
    outline = StudioBevel,
    outlineVariant = StudioHairline,
    error = StudioCoral,
    onError = StudioObsidian,
    errorContainer = StudioCoralDim,
    onErrorContainer = StudioCoral,
)

val GoatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GoatStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GoatDarkColorScheme,
        typography = GoatTypography,
        shapes = GoatShapes,
        content = content,
    )
}
