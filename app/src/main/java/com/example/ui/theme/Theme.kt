package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val EgoDarkColorScheme = darkColorScheme(
    primary = EgoCyan,
    onPrimary = PitchVoid,
    primaryContainer = PanelNavyElevated,
    onPrimaryContainer = EgoCyan,
    secondary = LockCobalt,
    onSecondary = PixelWhite,
    secondaryContainer = PanelNavy,
    onSecondaryContainer = PixelWhite,
    tertiary = FlowGold,
    onTertiary = PitchVoid,
    error = RivalCrimson,
    onError = PixelWhite,
    background = PitchVoid,
    onBackground = PixelWhite,
    surface = DeepNavy,
    onSurface = PixelWhite,
    surfaceVariant = PanelNavy,
    onSurfaceVariant = PixelSilver,
    outline = TurfGlowLine
)

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EgoDarkColorScheme,
        typography = AppTypography,
        shapes = PixelShapes,
        content = content
    )
}
