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
    val subtleBg: Color,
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
    val heroCellBg: Color,
    val heroPositive: Color,
    val heroNegative: Color,
    val heroWarning: Color,
    val heroFutureCellBg: Color,
    val heroFutureText: Color,
    val heroDisabledIcon: Color,
    val brandTileBg: Color,
    val brandTileBorder: Color,
    val lime: Color,
    val onLime: Color,
    val limeSoft: Color,
    val limeText: Color,
    val vermilion: Color,
    val mint: Color,
    val onAmberFill: Color,
    val selectedChipBg: Color,
    val selectedChipText: Color,
)

private val LightPalette = KarkhanaPalette(
    isDark = false,
    topBarBg = Color(0xFFF1F1F1),
    topBarChip = Color(0xFFFFFFFF),
    topBarSubtitle = Color(0xFF595959),
    primaryText = Color(0xFF141414),
    secondaryText = Color(0xFF525252),
    mutedText = Color(0xFF595959),
    borderStrong = Color(0xFFD1D1D1),
    borderSubtle = Color(0xFFE6E6E6),
    surfaceBg = Color(0xFFF1F1F1),
    cardBg = Color(0xFFFFFFFF),
    subtleBg = Color(0xFFF7F7F7),
    amberFill = Color(0xFFC6F432),   // Volt Lime primary action fill (onLime #141414 > 12:1 contrast)
    amberText = Color(0xFF92400E),   // Accessible warm amber text for Half-Day / On-Hold
    amberBg = Color(0xFFFEF3C7),
    amberSoft = Color(0xFFFFFBEB),
    greenText = Color(0xFF0E7D38),   // Fresh Mint accessible text
    greenBg = Color(0xFFE6F9ED),
    blueText = Color(0xFF0E5EC4),    // Utility Sky accessible text
    blueBg = Color(0xFFE8F2FF),
    redText = Color(0xFFC92A0B),     // Signal Vermilion accessible text
    redBg = Color(0xFFFFEBE6),
    grayText = Color(0xFF525252),
    grayBg = Color(0xFFF4F4F4),
    heroBg = Color(0xFF191919),      // Matte Carbon inverted hero tile
    heroText = Color(0xFFFFFFFF),
    heroSubText = Color(0xFF9A9A9A),
    heroBorder = Color(0xFF191919),
    heroCellBg = Color(0xFF2A2A2A),
    heroPositive = Color(0xFF4ADE80),
    heroNegative = Color(0xFFFF6E50),
    heroWarning = Color(0xFFFCD34D),
    heroFutureCellBg = Color(0xFF141414),
    heroFutureText = Color(0xFF737373),
    heroDisabledIcon = Color(0xFF666666),
    brandTileBg = Color(0xFF111111),
    brandTileBorder = Color(0xFF111111),
    lime = Color(0xFFC6F432),
    onLime = Color(0xFF141414),
    limeSoft = Color(0xFFF2FCD0),
    limeText = Color(0xFF4D6B00),
    vermilion = Color(0xFFFF4520),
    mint = Color(0xFF19C35A),
    onAmberFill = Color(0xFF141414),
    selectedChipBg = Color(0xFF141414),
    selectedChipText = Color(0xFFFFFFFF),
)

private val DarkPalette = KarkhanaPalette(
    isDark = true,
    topBarBg = Color(0xFF0E0E0E),
    topBarChip = Color(0xFF1F1F1F),
    topBarSubtitle = Color(0xFF949494),
    primaryText = Color(0xFFF5F5F5),
    secondaryText = Color(0xFFB5B5B5),
    mutedText = Color(0xFF949494),
    borderStrong = Color(0xFF3F3F3F),
    borderSubtle = Color(0xFF2B2B2B),
    surfaceBg = Color(0xFF0E0E0E),
    cardBg = Color(0xFF1B1B1B),
    subtleBg = Color(0xFF242424),
    amberFill = Color(0xFFC6F432),   // Volt Lime primary action fill
    amberText = Color(0xFFFCD34D),
    amberBg = Color(0xFF35280A),
    amberSoft = Color(0xFF292008),
    greenText = Color(0xFF4ADE80),
    greenBg = Color(0xFF0F2E1A),
    blueText = Color(0xFF6EB5FF),
    blueBg = Color(0xFF102642),
    redText = Color(0xFFFF6E50),
    redBg = Color(0xFF361710),
    grayText = Color(0xFFD4D4D4),
    grayBg = Color(0xFF262626),
    heroBg = Color(0xFF232323),
    heroText = Color(0xFFF5F5F5),
    heroSubText = Color(0xFFA3A3A3),
    heroBorder = Color(0xFF2E2E2E),
    heroCellBg = Color(0xFF2E2E2E),
    heroPositive = Color(0xFF4ADE80),
    heroNegative = Color(0xFFFF6E50),
    heroWarning = Color(0xFFFCD34D),
    heroFutureCellBg = Color(0xFF1A1A1A),
    heroFutureText = Color(0xFF7A7A7A),
    heroDisabledIcon = Color(0xFF737373),
    brandTileBg = Color(0xFF1B1B1B),
    brandTileBorder = Color(0xFF333333),
    lime = Color(0xFFC6F432),
    onLime = Color(0xFF141414),
    limeSoft = Color(0xFF2A3310),
    limeText = Color(0xFFC6F432),
    vermilion = Color(0xFFFF4D2A),
    mint = Color(0xFF25D366),
    onAmberFill = Color(0xFF141414),
    selectedChipBg = Color(0xFFC6F432),
    selectedChipText = Color(0xFF141414),
)

private val SunlightPalette = KarkhanaPalette(
    isDark = false,
    topBarBg = Color(0xFFFFFFFF),
    topBarChip = Color(0xFFFFFFFF),
    topBarSubtitle = Color(0xFF262626),
    primaryText = Color(0xFF000000),
    secondaryText = Color(0xFF171717),
    mutedText = Color(0xFF333333),
    borderStrong = Color(0xFF000000),
    borderSubtle = Color(0xFF525252),
    surfaceBg = Color(0xFFFFFFFF),
    cardBg = Color(0xFFFFFFFF),
    subtleBg = Color(0xFFEDEDED),
    amberFill = Color(0xFFB3E600),
    amberText = Color(0xFF6B2A00),
    amberBg = Color(0xFFFDE68A),
    amberSoft = Color(0xFFFEF3C7),
    greenText = Color(0xFF005C24),
    greenBg = Color(0xFFCFFCE0),
    blueText = Color(0xFF003D99),
    blueBg = Color(0xFFD6E7FF),
    redText = Color(0xFF9E1500),
    redBg = Color(0xFFFFD8D0),
    grayText = Color(0xFF171717),
    grayBg = Color(0xFFE5E5E5),
    heroBg = Color(0xFF000000),
    heroText = Color(0xFFFFFFFF),
    heroSubText = Color(0xFFD4D4D4),
    heroBorder = Color(0xFF000000),
    heroCellBg = Color(0xFF262626),
    heroPositive = Color(0xFF86EFAC),
    heroNegative = Color(0xFFFF8A70),
    heroWarning = Color(0xFFFDE68A),
    heroFutureCellBg = Color(0xFF0D0D0D),
    heroFutureText = Color(0xFF8C8C8C),
    heroDisabledIcon = Color(0xFF808080),
    brandTileBg = Color(0xFF000000),
    brandTileBorder = Color(0xFF000000),
    lime = Color(0xFFC6F432),
    onLime = Color(0xFF000000),
    limeSoft = Color(0xFFE8FA9E),
    limeText = Color(0xFF2F4A00),
    vermilion = Color(0xFFD92B00),
    mint = Color(0xFF008A38),
    onAmberFill = Color(0xFF000000),
    selectedChipBg = Color(0xFF000000),
    selectedChipText = Color(0xFFFFFFFF),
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
    val SubtleBg: Color @Composable @ReadOnlyComposable get() = palette.subtleBg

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
    val HeroCellBg: Color @Composable @ReadOnlyComposable get() = palette.heroCellBg
    val HeroPositive: Color @Composable @ReadOnlyComposable get() = palette.heroPositive
    val HeroNegative: Color @Composable @ReadOnlyComposable get() = palette.heroNegative
    val HeroWarning: Color @Composable @ReadOnlyComposable get() = palette.heroWarning
    val HeroFutureCellBg: Color @Composable @ReadOnlyComposable get() = palette.heroFutureCellBg
    val HeroFutureText: Color @Composable @ReadOnlyComposable get() = palette.heroFutureText
    val HeroDisabledIcon: Color @Composable @ReadOnlyComposable get() = palette.heroDisabledIcon
    val BrandTileBg: Color @Composable @ReadOnlyComposable get() = palette.brandTileBg
    val BrandTileBorder: Color @Composable @ReadOnlyComposable get() = palette.brandTileBorder

    val Lime: Color @Composable @ReadOnlyComposable get() = palette.lime
    val OnLime: Color @Composable @ReadOnlyComposable get() = palette.onLime
    val LimeSoft: Color @Composable @ReadOnlyComposable get() = palette.limeSoft
    val LimeText: Color @Composable @ReadOnlyComposable get() = palette.limeText
    val Vermilion: Color @Composable @ReadOnlyComposable get() = palette.vermilion
    val Mint: Color @Composable @ReadOnlyComposable get() = palette.mint

    val SelectedChipBg: Color @Composable @ReadOnlyComposable get() = palette.selectedChipBg
    val SelectedChipText: Color @Composable @ReadOnlyComposable get() = palette.selectedChipText
}

private val KarkhanaLightColorScheme = lightColorScheme(
    primary = LightPalette.limeText,
    onPrimary = Color.White,
    primaryContainer = LightPalette.limeSoft,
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
    primary = DarkPalette.lime,
    onPrimary = DarkPalette.onLime,
    primaryContainer = DarkPalette.limeSoft,
    onPrimaryContainer = DarkPalette.lime,
    secondary = DarkPalette.lime,
    onSecondary = DarkPalette.onLime,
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
    onError = Color(0xFF141414),
    errorContainer = DarkPalette.redBg,
    onErrorContainer = DarkPalette.redText,
)

private fun buildTypography(p: KarkhanaPalette) = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
        color = p.primaryText
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
        color = p.primaryText
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        color = p.primaryText
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
        color = p.primaryText
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = p.primaryText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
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

private val KarkhanaSunlightColorScheme = lightColorScheme(
    primary = SunlightPalette.primaryText,
    onPrimary = Color.White,
    primaryContainer = SunlightPalette.limeSoft,
    onPrimaryContainer = SunlightPalette.primaryText,
    secondary = SunlightPalette.primaryText,
    onSecondary = Color.White,
    secondaryContainer = SunlightPalette.grayBg,
    onSecondaryContainer = SunlightPalette.primaryText,
    background = SunlightPalette.surfaceBg,
    onBackground = SunlightPalette.primaryText,
    surface = SunlightPalette.cardBg,
    onSurface = SunlightPalette.primaryText,
    surfaceVariant = SunlightPalette.grayBg,
    onSurfaceVariant = SunlightPalette.secondaryText,
    outline = SunlightPalette.borderStrong,
    outlineVariant = SunlightPalette.borderSubtle,
    error = SunlightPalette.redText,
    onError = Color.White,
    errorContainer = SunlightPalette.redBg,
    onErrorContainer = SunlightPalette.redText,
)

@Composable
fun KarkhanaTheme(
    isDark: Boolean = false,
    isSunlight: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = when {
        isSunlight -> SunlightPalette
        isDark -> DarkPalette
        else -> LightPalette
    }
    val scheme = when {
        isSunlight -> KarkhanaSunlightColorScheme
        isDark -> KarkhanaDarkColorScheme
        else -> KarkhanaLightColorScheme
    }
    CompositionLocalProvider(LocalKarkhanaPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = buildTypography(palette),
            content = content
        )
    }
}
