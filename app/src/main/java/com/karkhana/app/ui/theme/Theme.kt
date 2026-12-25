package com.karkhana.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class KarkhanaPalette(
    val isDark: Boolean,
    val topBarBg: Color,
    val topBarChip: Color,
    val topBarSubtitle: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val borderStrong: Color,
    val borderSubtle: Color,
    val surfaceBg: Color,
    val cardBg: Color,
    val amberFill: Color,
    val amberText: Color,
    val amberBg: Color,
    val amberSoft: Color,
    val greenText: Color,
    val greenBg: Color,
    val blueText: Color,
    val blueBg: Color,
    val redText: Color,
    val redBg: Color,
    val grayText: Color,
    val grayBg: Color,
    val heroBg: Color,
    val heroText: Color,
    val heroSubText: Color,
    val heroBorder: Color,
    val onAmberFill: Color,
    val selectedChipBg: Color,
    val selectedChipText: Color,
)

private val LightPalette = KarkhanaPalette(
    isDark = false,
    topBarBg = Color(0xFF0F172A),
    topBarChip = Color(0xFF1E293B),
    topBarSubtitle = Color(0xFFCBD5E1),
    primaryText = Color(0xFF0F172A),
    secondaryText = Color(0xFF334155),
    mutedText = Color(0xFF475569),
    borderStrong = Color(0xFFCBD5E1),
    borderSubtle = Color(0xFFE2E8F0),
    surfaceBg = Color(0xFFF8F9FA),
    cardBg = Color(0xFFFFFFFF),
    amberFill = Color(0xFFD97706),   // Slate900 text = 5.60:1 WCAG AA
    amberText = Color(0xFFB45309),   // >= 5.02:1 on white
    amberBg = Color(0xFFFEF3C7),
    amberSoft = Color(0xFFFFFBEB),
    greenText = Color(0xFF15803D),
    greenBg = Color(0xFFDCFCE7),
    blueText = Color(0xFF1D4ED8),
    blueBg = Color(0xFFDBEAFE),
    redText = Color(0xFFB91C1C),
    redBg = Color(0xFFFEE2E2),
    grayText = Color(0xFF334155),
    grayBg = Color(0xFFF1F5F9),
    heroBg = Color(0xFF0F172A),
    heroText = Color(0xFFFFFFFF),
    heroSubText = Color(0xFFCBD5E1),
    heroBorder = Color(0xFF0F172A),
    onAmberFill = Color(0xFF0F172A),
    selectedChipBg = Color(0xFF0F172A),
    selectedChipText = Color(0xFFFFFFFF),
)

private val DarkPalette = KarkhanaPalette(
    isDark = true,
    topBarBg = Color(0xFF020617),
    topBarChip = Color(0xFF1E293B),
    topBarSubtitle = Color(0xFF94A3B8),
    primaryText = Color(0xFFF8FAFC),
    secondaryText = Color(0xFFCBD5E1),
    mutedText = Color(0xFF94A3B8),
    borderStrong = Color(0xFF475569),
    borderSubtle = Color(0xFF334155),
    surfaceBg = Color(0xFF0B1120),
    cardBg = Color(0xFF111827),
    amberFill = Color(0xFFF59E0B),   // Slate900 text = > 9:1 WCAG AAA
    amberText = Color(0xFFFBBF24),
    amberBg = Color(0xFF451A03),
    amberSoft = Color(0xFF291705),
    greenText = Color(0xFF4ADE80),
    greenBg = Color(0xFF052E16),
    blueText = Color(0xFF60A5FA),
    blueBg = Color(0xFF172554),
    redText = Color(0xFFF87171),
    redBg = Color(0xFF450A0A),
    grayText = Color(0xFFE2E8F0),
    grayBg = Color(0xFF1E293B),
    heroBg = Color(0xFF1E293B),
    heroText = Color(0xFFF8FAFC),
    heroSubText = Color(0xFFCBD5E1),
    heroBorder = Color(0xFF334155),
    onAmberFill = Color(0xFF0F172A),
    selectedChipBg = Color(0xFFF59E0B),
    selectedChipText = Color(0xFF0F172A),
)

val LocalKarkhanaPalette = staticCompositionLocalOf { LightPalette }

/**
 * Dynamic theme-aware palette facade. Reading any property inside a @Composable
 * automatically reacts to Light / Dark Mode toggles across all screens.
 */
object KarkhanaColors {
    val palette: KarkhanaPalette
        @Composable @ReadOnlyComposable get() = LocalKarkhanaPalette.current

    val TopBarBg: Color @Composable @ReadOnlyComposable get() = palette.topBarBg
    val Slate900: Color @Composable @ReadOnlyComposable get() = palette.primaryText
    val Slate800: Color @Composable @ReadOnlyComposable get() = palette.topBarChip
    val Slate700: Color @Composable @ReadOnlyComposable get() = palette.secondaryText
    val Slate600: Color @Composable @ReadOnlyComposable get() = palette.mutedText
    val Slate500: Color @Composable @ReadOnlyComposable get() = palette.mutedText
    val Slate300: Color @Composable @ReadOnlyComposable get() = palette.borderStrong
    val Slate200: Color @Composable @ReadOnlyComposable get() = palette.borderSubtle
    val SurfaceBg: Color @Composable @ReadOnlyComposable get() = palette.surfaceBg
    val CardWhite: Color @Composable @ReadOnlyComposable get() = palette.cardBg

    val Amber600: Color @Composable @ReadOnlyComposable get() = palette.amberFill
    val Amber700: Color @Composable @ReadOnlyComposable get() = palette.amberText
    val Amber100: Color @Composable @ReadOnlyComposable get() = palette.amberBg
    val Amber50: Color @Composable @ReadOnlyComposable get() = palette.amberSoft
    val OnAmber: Color @Composable @ReadOnlyComposable get() = palette.onAmberFill

    val Green700: Color @Composable @ReadOnlyComposable get() = palette.greenText
    val Green100: Color @Composable @ReadOnlyComposable get() = palette.greenBg
    val Blue700: Color @Composable @ReadOnlyComposable get() = palette.blueText
    val Blue100: Color @Composable @ReadOnlyComposable get() = palette.blueBg
    val Red700: Color @Composable @ReadOnlyComposable get() = palette.redText
    val Red100: Color @Composable @ReadOnlyComposable get() = palette.redBg
    val Gray700: Color @Composable @ReadOnlyComposable get() = palette.grayText
    val Gray100: Color @Composable @ReadOnlyComposable get() = palette.grayBg

    val HeroBg: Color @Composable @ReadOnlyComposable get() = palette.heroBg
    val HeroText: Color @Composable @ReadOnlyComposable get() = palette.heroText
    val HeroSubText: Color @Composable @ReadOnlyComposable get() = palette.heroSubText
    val HeroBorder: Color @Composable @ReadOnlyComposable get() = palette.heroBorder
    val SelectedChipBg: Color @Composable @ReadOnlyComposable get() = palette.selectedChipBg
    val SelectedChipText: Color @Composable @ReadOnlyComposable get() = palette.selectedChipText
}

private val KarkhanaLightColorScheme = lightColorScheme(
    primary = LightPalette.amberFill,
    onPrimary = LightPalette.onAmberFill,
    primaryContainer = LightPalette.amberBg,
    onPrimaryContainer = LightPalette.primaryText,
    secondary = LightPalette.primaryText,
    onSecondary = Color.White,
    secondaryContainer = LightPalette.grayBg,
    onSecondaryContainer = LightPalette.primaryText,
    background = LightPalette.surfaceBg,
    onBackground = LightPalette.primaryText,
    surface = LightPalette.cardBg,
    onSurface = LightPalette.primaryText,
    surfaceVariant = LightPalette.grayBg,
    onSurfaceVariant = LightPalette.secondaryText,
    outline = LightPalette.borderStrong,
    outlineVariant = LightPalette.borderSubtle,
    error = LightPalette.redText,
    onError = Color.White,
    errorContainer = LightPalette.redBg,
    onErrorContainer = LightPalette.redText,
)

private val KarkhanaDarkColorScheme = darkColorScheme(
    primary = DarkPalette.amberFill,
    onPrimary = DarkPalette.onAmberFill,
    primaryContainer = DarkPalette.amberBg,
    onPrimaryContainer = DarkPalette.amberText,
    secondary = DarkPalette.amberFill,
    onSecondary = DarkPalette.onAmberFill,
    secondaryContainer = DarkPalette.grayBg,
    onSecondaryContainer = DarkPalette.primaryText,
    background = DarkPalette.surfaceBg,
    onBackground = DarkPalette.primaryText,
    surface = DarkPalette.cardBg,
    onSurface = DarkPalette.primaryText,
    surfaceVariant = DarkPalette.grayBg,
    onSurfaceVariant = DarkPalette.secondaryText,
    outline = DarkPalette.borderStrong,
    outlineVariant = DarkPalette.borderSubtle,
    error = DarkPalette.redText,
    onError = Color(0xFF0F172A),
    errorContainer = DarkPalette.redBg,
    onErrorContainer = DarkPalette.redText,
)

private fun buildTypography(p: KarkhanaPalette) = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 34.sp,
        color = p.primaryText
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 29.sp,
        color = p.primaryText
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        color = p.primaryText
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        color = p.primaryText
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = p.primaryText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = p.secondaryText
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
fun KarkhanaTheme(
    isDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (isDark) DarkPalette else LightPalette
    val scheme = if (isDark) KarkhanaDarkColorScheme else KarkhanaLightColorScheme
    CompositionLocalProvider(LocalKarkhanaPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = buildTypography(palette),
            content = content
        )
    }
}
