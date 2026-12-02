package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val ExpressDarkColorScheme = darkColorScheme(
    primary = ExpressVioletPrimary,
    onPrimary = Color.White,
    primaryContainer = ExpressVioletDeep,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = ExpressLimeAccent,
    onSecondary = Color(0xFF0A1400),
    secondaryContainer = Color(0xFF1F3606),
    onSecondaryContainer = Color(0xFFD9FF9E),
    tertiary = NeonCyanPrimary,
    onTertiary = Color(0xFF002026),
    background = MidnightNavyBg,
    onBackground = TextPrimaryWhite,
    surface = MidnightCardSurface,
    onSurface = TextPrimaryWhite,
    surfaceVariant = MidnightCardElevated,
    onSurfaceVariant = TextSecondarySlate,
    outline = MidnightBorder,
    outlineVariant = Color(0xFF1B2440),
    error = StatusExpiredRed,
    onError = Color.White
)

private val ExpressShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ExpressLauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ExpressDarkColorScheme,
        typography = ExpressTypography,
        shapes = ExpressShapes,
        content = content
    )
}
