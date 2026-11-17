package com.asad.routines.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.asad.routines.R

/** Calm, warm and high-contrast: easy on tired or distracted eyes. */
object Palette {
    val Cream = Color(0xFFFBF7F0)
    val Ink = Color(0xFF22233A)
    val Muted = Color(0xFF6E6F86)
    val Line = Color(0xFFECE6DC)
    val Card = Color(0xFFFFFFFF)

    val Iris = Color(0xFF5B5BD6)
    val IrisDeep = Color(0xFF3F3FB0)
    val IrisSoft = Color(0xFFE8E7FB)

    val Sun = Color(0xFFF5A524)
    val SunSoft = Color(0xFFFFF0D4)
    val SunDeep = Color(0xFF9A5B00)

    val Mint = Color(0xFF2FA97F)
    val MintSoft = Color(0xFFDDF4EA)

    val Danger = Color(0xFFC8473B)
}

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

private fun style(size: Int, weight: Int, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Jakarta,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    lineHeight = line.sp,
    letterSpacing = spacing.em,
)

private val AppTypography = Typography(
    displayLarge = style(64, 800, 68, -0.03),
    displayMedium = style(44, 800, 48, -0.03),
    headlineLarge = style(32, 800, 38, -0.02),
    headlineMedium = style(26, 800, 32, -0.02),
    headlineSmall = style(22, 700, 28, -0.01),
    titleLarge = style(20, 700, 26, -0.01),
    titleMedium = style(16, 700, 22),
    titleSmall = style(14, 700, 20),
    bodyLarge = style(16, 500, 24),
    bodyMedium = style(14, 500, 20),
    bodySmall = style(12, 500, 17),
    labelLarge = style(16, 700, 20),
    labelMedium = style(13, 600, 16),
    labelSmall = style(11, 700, 14, 0.08),
)

private val Scheme = lightColorScheme(
    primary = Palette.Iris,
    onPrimary = Color.White,
    primaryContainer = Palette.IrisSoft,
    onPrimaryContainer = Palette.IrisDeep,
    secondary = Palette.Sun,
    secondaryContainer = Palette.SunSoft,
    onSecondaryContainer = Palette.SunDeep,
    background = Palette.Cream,
    onBackground = Palette.Ink,
    surface = Palette.Cream,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.IrisSoft,
    onSurfaceVariant = Palette.Muted,
    surfaceContainerHigh = Palette.Card,
    surfaceContainer = Palette.Card,
    outline = Palette.Line,
    outlineVariant = Palette.Line,
    error = Palette.Danger,
)

@Composable
fun RoutinesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}
