package com.foliopress.magazine.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object FolioColors {
    val Paper = Color(0xFFF7F5F0)
    val PaperElevated = Color(0xFFFFFFFF)
    val Ink = Color(0xFF121212)
    val Muted = Color(0xFF66635E)
    val Hairline = Color(0xFFE2DED5)
    val Accent = Color(0xFFB83A2D)
    val Obsidian = Color(0xFF0B0C10)
    val HoloCyan = Color(0xFF38BDF8)
    val AmberSoft = Color(0xFFFEF3C7)
    val AmberInk = Color(0xFF78350F)
}

fun parseHexColor(hex: String, fallback: Color = FolioColors.Accent): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}

private val FolioColorScheme = lightColorScheme(
    primary = FolioColors.Ink,
    onPrimary = FolioColors.Paper,
    secondary = FolioColors.Accent,
    onSecondary = Color.White,
    background = FolioColors.Paper,
    onBackground = FolioColors.Ink,
    surface = FolioColors.PaperElevated,
    onSurface = FolioColors.Ink,
    outline = FolioColors.Hairline
)

val FolioTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.1.sp
    )
)

@Composable
fun FolioPressTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioColorScheme,
        typography = FolioTypography,
        content = content
    )
}
