package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = Color.White,
    primaryContainer = PastelYellow,
    onPrimaryContainer = InkBlack,
    secondary = PastelLavender,
    onSecondary = InkBlack,
    secondaryContainer = PastelMint,
    onSecondaryContainer = InkBlack,
    tertiary = IncomeEmerald,
    onTertiary = Color.White,
    error = ExpenseRed,
    onError = Color.White,
    background = CreamCanvas,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFF4EFE4),
    onSurfaceVariant = Color(0xFF52525C),
    outline = InkBlack,
    outlineVariant = Color(0xFFD9D2C5)
)

private val DarkColorScheme = darkColorScheme(
    primary = PastelYellow,
    onPrimary = InkBlack,
    primaryContainer = DarkCardElevated,
    onPrimaryContainer = DarkTextPrimary,
    secondary = PastelLavender,
    onSecondary = InkBlack,
    secondaryContainer = PastelMint,
    onSecondaryContainer = InkBlack,
    tertiary = Color(0xFF34D399),
    onTertiary = InkBlack,
    error = Color(0xFFFF6B82),
    onError = InkBlack,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkCardSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF393D4D)
)

private val DuitkuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

object DuitkuTheme {
    val colors: DuitkuSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDuitkuColors.current
}

@Composable
fun DuitkuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (useDark) DarkDuitkuColors else LightDuitkuColors

    CompositionLocalProvider(LocalDuitkuColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DuitkuTypography,
            shapes = DuitkuShapes,
            content = content
        )
    }
}
