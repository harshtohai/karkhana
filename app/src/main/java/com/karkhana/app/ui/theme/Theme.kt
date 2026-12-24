package com.karkhana.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// High-contrast Safety Amber + Deep Slate industrial light palette (sunlight readable)
object KarkhanaColors {
    val Slate900 = Color(0xFF0F172A)   // Primary ink & top bar
    val Slate800 = Color(0xFF1E293B)
    val Slate700 = Color(0xFF334155)   // High-contrast secondary text
    val Slate600 = Color(0xFF475569)   // Secondary text (>7:1 on white)
    val Slate500 = Color(0xFF64748B)
    val Slate300 = Color(0xFFCBD5E1)
    val Slate200 = Color(0xFFE2E8F0)   // Hairline borders
    val SurfaceBg = Color(0xFFF8F9FA)  // Cool anti-glare off-white
    val CardWhite = Color(0xFFFFFFFF)

    val Amber600 = Color(0xFFD97706)   // Primary CTA fill (use Slate900 ink = 5.60:1)
    val Amber700 = Color(0xFFB45309)   // Accessible amber text on light bg (>=5.02:1)
    val Amber100 = Color(0xFFFEF3C7)
    val Amber50  = Color(0xFFFFFBEB)

    // Semantic status colors (always paired with icon + text)
    val Green700 = Color(0xFF15803D)   // Working / Present / Income
    val Green100 = Color(0xFFDCFCE7)
    val Blue700  = Color(0xFF1D4ED8)   // Under Repair / Info
    val Blue100  = Color(0xFFDBEAFE)
    val Red700   = Color(0xFFB91C1C)   // Absent / Out of Order / Expense
    val Red100   = Color(0xFFFEE2E2)
    val Gray700  = Color(0xFF334155)
    val Gray100  = Color(0xFFF1F5F9)
}

private val KarkhanaColorScheme = lightColorScheme(
    primary = KarkhanaColors.Amber600,
    onPrimary = KarkhanaColors.Slate900,
    primaryContainer = KarkhanaColors.Amber100,
    onPrimaryContainer = KarkhanaColors.Slate900,
    secondary = KarkhanaColors.Slate900,
    onSecondary = Color.White,
    secondaryContainer = KarkhanaColors.Gray100,
    onSecondaryContainer = KarkhanaColors.Slate900,
    background = KarkhanaColors.SurfaceBg,
    onBackground = KarkhanaColors.Slate900,
    surface = KarkhanaColors.CardWhite,
    onSurface = KarkhanaColors.Slate900,
    surfaceVariant = KarkhanaColors.Gray100,
    onSurfaceVariant = KarkhanaColors.Slate700,
    outline = KarkhanaColors.Slate300,
    outlineVariant = KarkhanaColors.Slate200,
    error = KarkhanaColors.Red700,
    onError = Color.White,
    errorContainer = KarkhanaColors.Red100,
    onErrorContainer = KarkhanaColors.Red700,
)

private val KarkhanaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 34.sp,
        color = KarkhanaColors.Slate900
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 29.sp,
        color = KarkhanaColors.Slate900
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        color = KarkhanaColors.Slate900
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        color = KarkhanaColors.Slate900
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = KarkhanaColors.Slate900
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = KarkhanaColors.Slate700
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp
    )
)

@Composable
fun KarkhanaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KarkhanaColorScheme,
        typography = KarkhanaTypography,
        content = content
    )
}
