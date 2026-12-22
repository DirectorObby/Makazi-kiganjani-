package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MakaziLightColorScheme = lightColorScheme(
    primary = MakaziBlue,
    onPrimary = Color.White,
    primaryContainer = MakaziBlueContainer,
    onPrimaryContainer = MakaziOnBlueContainer,
    secondary = MakaziGreen,
    onSecondary = Color.White,
    secondaryContainer = MakaziGreenContainer,
    onSecondaryContainer = MakaziOnGreenContainer,
    tertiary = MakaziAmber,
    onTertiary = Color.White,
    tertiaryContainer = MakaziAmberContainer,
    onTertiaryContainer = MakaziOnAmberContainer,
    error = MakaziRed,
    onError = Color.White,
    errorContainer = MakaziRedContainer,
    onErrorContainer = MakaziOnRedContainer,
    background = SurfaceCanvas,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFFE7EDF5),
)

private val MakaziDarkColorScheme = darkColorScheme(
    primary = DarkBlue,
    onPrimary = Color(0xFF04224A),
    primaryContainer = Color(0xFF12366B),
    onPrimaryContainer = Color(0xFFDCEAFE),
    secondary = DarkGreen,
    onSecondary = Color(0xFF03301C),
    secondaryContainer = Color(0xFF0B462B),
    onSecondaryContainer = Color(0xFFD6F5E7),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF334155),
)

val MakaziShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MakaziKiganjaniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MakaziDarkColorScheme else MakaziLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MakaziTypography,
        shapes = MakaziShapes,
        content = content
    )
}
