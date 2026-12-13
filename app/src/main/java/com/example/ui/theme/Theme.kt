package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TrackFloatColorScheme =
  darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = StudioObsidian,
    primaryContainer = EmeraldLive.copy(alpha = 0.18f),
    onPrimaryContainer = EmeraldGlow,
    secondary = CyanAccent,
    onSecondary = StudioObsidian,
    secondaryContainer = CyanAccent.copy(alpha = 0.16f),
    onSecondaryContainer = CyanAccent,
    tertiary = AmberPaused,
    background = StudioObsidian,
    onBackground = PureWhite,
    surface = StudioSurface,
    onSurface = SoftWhite,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = MutedSlate,
    outline = StudioBorder,
    outlineVariant = StudioBorder.copy(alpha = 0.6f),
    error = ErrorCoral,
    onError = PureWhite,
  )

private val TrackFloatShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun TrackFloatTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TrackFloatColorScheme,
    typography = TrackFloatTypography,
    shapes = TrackFloatShapes,
    content = content,
  )
}
