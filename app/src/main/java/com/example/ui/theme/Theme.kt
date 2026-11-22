package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AtuExtendedColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundDeep: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val input: Color,
    val border: Color,
    val gold: Color,
    val goldAccent: Color,
    val goldContainer: Color,
    val blue: Color,
    val blueContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val error: Color,
    val whatsAppGreen: Color
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(backgroundTop, backgroundDeep, backgroundBottom))
}

private val DarkExtendedColors = AtuExtendedColors(
    isDark = true,
    backgroundTop = AtuNavySurface,
    backgroundDeep = AtuNavyDeep,
    backgroundBottom = AtuNavyBottom,
    surface = AtuNavySurface,
    card = AtuNavyCard,
    cardElevated = AtuNavyCardElevated,
    input = AtuNavyInput,
    border = AtuNavyBorder,
    gold = AtuGold,
    goldAccent = AtuGoldBright,
    goldContainer = AtuGoldContainer,
    blue = AtuBlueBright,
    blueContainer = AtuBlueContainer,
    textPrimary = AtuTextPrimary,
    textSecondary = AtuTextSecondary,
    textMuted = AtuTextMuted,
    success = AtuSuccessDark,
    error = AtuErrorDark,
    whatsAppGreen = AtuWhatsAppGreen
)

private val LightExtendedColors = AtuExtendedColors(
    isDark = false,
    backgroundTop = AtuLightBgTop,
    backgroundDeep = AtuLightBgMid,
    backgroundBottom = AtuLightBgBottom,
    surface = AtuLightSurface,
    card = AtuLightCard,
    cardElevated = AtuLightCardElevated,
    input = AtuLightInput,
    border = AtuLightBorder,
    gold = AtuLightGold,
    goldAccent = AtuLightGoldText,
    goldContainer = AtuLightGoldContainer,
    blue = AtuLightBlue,
    blueContainer = AtuLightBlueContainer,
    textPrimary = AtuLightTextPrimary,
    textSecondary = AtuLightTextSecondary,
    textMuted = AtuLightTextMuted,
    success = AtuSuccessLight,
    error = AtuErrorLight,
    whatsAppGreen = AtuWhatsAppGreen
)

val LocalAtuColors = staticCompositionLocalOf { DarkExtendedColors }

object AtuTheme {
    val colors: AtuExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAtuColors.current
}

private val AtuDarkColorScheme = darkColorScheme(
    primary = AtuBlueBright,
    onPrimary = Color.White,
    primaryContainer = AtuBlueContainer,
    onPrimaryContainer = AtuTextPrimary,
    secondary = AtuGold,
    onSecondary = AtuNavyDeep,
    secondaryContainer = AtuGoldContainer,
    onSecondaryContainer = AtuGoldBright,
    tertiary = AtuGoldBright,
    onTertiary = AtuNavyDeep,
    background = AtuNavyDeep,
    onBackground = AtuTextPrimary,
    surface = AtuNavySurface,
    onSurface = AtuTextPrimary,
    surfaceVariant = AtuNavyCard,
    onSurfaceVariant = AtuTextSecondary,
    surfaceContainerLowest = AtuNavyDeep,
    surfaceContainerLow = AtuNavySurface,
    surfaceContainer = AtuNavyCard,
    surfaceContainerHigh = AtuNavyCardElevated,
    outline = AtuNavyBorder,
    outlineVariant = AtuNavyBorder.copy(alpha = 0.55f),
    error = AtuErrorDark,
    onError = Color.White
)

private val AtuLightColorScheme = lightColorScheme(
    primary = AtuLightBlue,
    onPrimary = Color.White,
    primaryContainer = AtuLightBlueContainer,
    onPrimaryContainer = AtuLightTextPrimary,
    secondary = AtuGold,
    onSecondary = AtuNavyDeep,
    secondaryContainer = AtuLightGoldContainer,
    onSecondaryContainer = AtuLightGoldText,
    tertiary = AtuLightGold,
    onTertiary = Color.White,
    background = AtuLightBgMid,
    onBackground = AtuLightTextPrimary,
    surface = AtuLightSurface,
    onSurface = AtuLightTextPrimary,
    surfaceVariant = AtuLightCardElevated,
    onSurfaceVariant = AtuLightTextSecondary,
    surfaceContainerLowest = AtuLightSurface,
    surfaceContainerLow = AtuLightBgTop,
    surfaceContainer = AtuLightCard,
    surfaceContainerHigh = AtuLightCardElevated,
    outline = AtuLightBorder,
    outlineVariant = AtuLightBorder.copy(alpha = 0.7f),
    error = AtuErrorLight,
    onError = Color.White
)

val AtuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtuOneTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) AtuDarkColorScheme else AtuLightColorScheme

    CompositionLocalProvider(LocalAtuColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AtuTypography,
            shapes = AtuShapes,
            content = content
        )
    }
}
