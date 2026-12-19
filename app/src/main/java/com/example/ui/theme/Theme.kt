package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RosPinasarapColorScheme = darkColorScheme(
    primary = SunGold,
    onPrimary = OliveVoid,
    primaryContainer = SunGoldDark,
    onPrimaryContainer = TextPrimary,
    secondary = ZoneCyan,
    onSecondary = OliveVoid,
    secondaryContainer = OliveSurfaceHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = HealGreen,
    onTertiary = OliveVoid,
    background = OliveBg,
    onBackground = TextPrimary,
    surface = OliveSurface,
    onSurface = TextPrimary,
    surfaceVariant = OliveSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = OliveBorder,
    error = DangerRed,
    onError = TextPrimary,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RosPinasarapTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RosPinasarapColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
