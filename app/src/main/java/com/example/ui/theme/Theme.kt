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

private val DarkColorScheme = darkColorScheme(
    primary = KineticCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0C3B5E),
    onPrimaryContainer = KineticCobaltSoft,
    secondary = CrimsonStrike,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5A1025),
    onSecondaryContainer = CrimsonStrikeSoft,
    tertiary = ChampionshipGold,
    onTertiary = DojoNavyDeep,
    tertiaryContainer = Color(0xFF4D3408),
    onTertiaryContainer = ChampionshipGoldSoft,
    background = StudioDarkBackground,
    onBackground = StudioOnDark,
    surface = StudioDarkSurface,
    onSurface = StudioOnDark,
    surfaceVariant = StudioDarkSurfaceVariant,
    onSurfaceVariant = StudioOnDarkMuted,
    outline = StudioDarkOutline,
    error = Color(0xFFF87171),
    onError = DojoNavyDeep,
)

private val LightColorScheme = lightColorScheme(
    primary = KineticCobaltDark,
    onPrimary = Color.White,
    primaryContainer = KineticCobaltSoft,
    onPrimaryContainer = Color(0xFF082F49),
    secondary = CrimsonStrike,
    onSecondary = Color.White,
    secondaryContainer = CrimsonStrikeSoft,
    onSecondaryContainer = Color(0xFF881337),
    tertiary = ChampionshipGold,
    onTertiary = DojoNavyDeep,
    tertiaryContainer = ChampionshipGoldSoft,
    onTertiaryContainer = Color(0xFF78350F),
    background = StudioLightBackground,
    onBackground = StudioOnLight,
    surface = StudioLightSurface,
    onSurface = StudioOnLight,
    surfaceVariant = StudioLightSurfaceVariant,
    onSurfaceVariant = StudioOnLightMuted,
    outline = StudioLightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val DojoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun StrikersDojoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DojoShapes,
        content = content,
    )
}
