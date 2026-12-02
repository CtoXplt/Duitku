package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Neobrutalism Signature Palette (inspired by reference)
val InkBlack = Color(0xFF141414)
val CharcoalNav = Color(0xFF232325)
val CreamCanvas = Color(0xFFFFF7E6)
val PureWhite = Color(0xFFFFFFFF)

val PastelYellow = Color(0xFFFCD074)
val PastelMint = Color(0xFFB9F06B)
val PastelLavender = Color(0xFFB197FC)
val PastelPink = Color(0xFFF9B4E8)
val PastelCoral = Color(0xFFFF7D5C)
val PastelSky = Color(0xFF82CFFF)

val IncomeEmerald = Color(0xFF0A8F63)
val ExpenseRed = Color(0xFFE02447)
val AccentGold = Color(0xFFFCD074)

// Dark Mode Ink Surfaces
val DarkCanvas = Color(0xFF131419)
val DarkCardSurface = Color(0xFF1E2029)
val DarkCardElevated = Color(0xFF282B36)
val DarkTextPrimary = Color(0xFFF8F6F0)
val DarkTextMuted = Color(0xFFA9AEBC)
val DarkOutline = Color(0xFFF2ECE1)

@Immutable
data class DuitkuSemanticColors(
    val primary: Color,
    val primaryDark: Color,
    val income: Color,
    val expense: Color,
    val accent: Color,
    val onAccent: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val text: Color,
    val textMuted: Color,
    val border: Color,
    val inkBorder: Color,
    val inkShadow: Color,
    val onPastel: Color,
    val cardYellow: Color,
    val cardMint: Color,
    val cardLavender: Color,
    val cardPink: Color,
    val cardCoral: Color,
    val cardSky: Color,
    val navCapsule: Color,
    val isDark: Boolean
)

val LightDuitkuColors = DuitkuSemanticColors(
    primary = InkBlack,
    primaryDark = InkBlack,
    income = IncomeEmerald,
    expense = ExpenseRed,
    accent = PastelYellow,
    onAccent = InkBlack,
    background = CreamCanvas,
    surface = PureWhite,
    surfaceElevated = Color(0xFFF4EFE4),
    text = InkBlack,
    textMuted = Color(0xFF52525C),
    border = InkBlack,
    inkBorder = InkBlack,
    inkShadow = InkBlack,
    onPastel = InkBlack,
    cardYellow = PastelYellow,
    cardMint = PastelMint,
    cardLavender = PastelLavender,
    cardPink = PastelPink,
    cardCoral = PastelCoral,
    cardSky = PastelSky,
    navCapsule = CharcoalNav,
    isDark = false
)

val DarkDuitkuColors = DuitkuSemanticColors(
    primary = PastelLavender,
    primaryDark = InkBlack,
    income = Color(0xFF34D399),
    expense = Color(0xFFFF6B82),
    accent = PastelYellow,
    onAccent = InkBlack,
    background = DarkCanvas,
    surface = DarkCardSurface,
    surfaceElevated = DarkCardElevated,
    text = DarkTextPrimary,
    textMuted = DarkTextMuted,
    border = DarkOutline,
    inkBorder = DarkOutline,
    inkShadow = Color(0xFF000000),
    onPastel = InkBlack,
    cardYellow = PastelYellow,
    cardMint = PastelMint,
    cardLavender = PastelLavender,
    cardPink = PastelPink,
    cardCoral = PastelCoral,
    cardSky = PastelSky,
    navCapsule = Color(0xFF0B0C10),
    isDark = true
)

val LocalDuitkuColors = staticCompositionLocalOf { LightDuitkuColors }
