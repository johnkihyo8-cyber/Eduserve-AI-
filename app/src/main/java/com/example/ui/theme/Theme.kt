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

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SavannaGold,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = TealAccent,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    background = IvoryBackground,
    onBackground = SlateInk,
    surface = IvorySurface,
    onSurface = SlateInk,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = OutlineSoft,
    outlineVariant = OutlineVariantSoft,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6CD9AD),
    onPrimary = Color(0xFF003826),
    primaryContainer = EmeraldDark,
    onPrimaryContainer = EmeraldContainer,
    secondary = SavannaGoldLight,
    onSecondary = Color(0xFF3E2A00),
    secondaryContainer = Color(0xFF5A3F00),
    onSecondaryContainer = GoldContainer,
    tertiary = Color(0xFF7AD6D3),
    onTertiary = Color(0xFF003736),
    tertiaryContainer = Color(0xFF0C4F4D),
    onTertiaryContainer = TealContainer,
    background = ForestBackground,
    onBackground = MintText,
    surface = ForestSurface,
    onSurface = MintText,
    surfaceVariant = ForestSurfaceVariant,
    onSurfaceVariant = MintMuted,
    outline = ForestOutline,
    outlineVariant = Color(0xFF243C33),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EduServeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
