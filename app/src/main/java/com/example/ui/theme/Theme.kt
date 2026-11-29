package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SoundingExtendedColors(
    val isDark: Boolean,
    val headerGradientStart: Color,
    val headerGradientMid: Color,
    val headerGradientEnd: Color,
    val headerSubtitleAccent: Color,
    val onlineIndicatorDot: Color,
    val executiveActionSurface: Color,
    val primaryCtaEnd: Color,
    val navSelectedIcon: Color,
    val navSelectedText: Color,
    val navIndicator: Color,
    val sagePrimary: Color,
    val onSagePrimary: Color,
    val sageContainer: Color,
    val onSageContainer: Color,
    val amberAccent: Color,
    val onAmberAccent: Color,
    val amberTextReadable: Color,
    val amberContainer: Color,
    val emeraldAccent: Color,
    val onEmeraldAccent: Color,
    val tealAccent: Color,
    val innerContainer: Color,
    val emptyValueInk: Color,
    val logoBadgeSurface: Color,
    val leafAccent: Color,
    val leafAccentReadable: Color,
    val leafContainer: Color,
    val onLeafContainer: Color,
    val limeAccent: Color,
    val limeBright: Color,
    val onLimeButton: Color,
    val glassCardSurface: Color,
    val glassSheetSurface: Color,
    val glassBorder: Color,
    val glassHighlightTop: Color,
    val progressTrack: Color,
    val interactiveAccent: Color,
    val elevatedSurface: Color,
    val resultSurface: Color,
    val resultBorder: Color,
    val metricCardSurface: Color,
    val metricCardBorder: Color,
    val metricValueInk: Color,
    val warningSurface: Color,
    val warningBorder: Color,
    val warningText: Color,
    val oilFillStart: Color,
    val oilFillEnd: Color,
    val oilSurfaceHighlight: Color,
    val oilSurfaceRim: Color,
    val tankShellStroke: Color,
    val tankShellInterior: Color,
    val tankSteelDark: Color,
    val tankSteelMid: Color,
    val tankSteelLight: Color,
    val tankSteelSheen: Color,
    val tankSupportSteel: Color,
    val tankRailingColor: Color,
    val tankRailingStroke: Color,
    val subtleTealTint: Color,
    val cardBorder: Color,
    val sectionActiveBg: Color,
    val sectionActiveBorder: Color,
    val sectionActiveBadgeBg: Color,
    val sectionActiveBadgeText: Color,
    val sectionActiveIconBg: Color,
    val sectionActiveIconTint: Color,
    val sectionInactiveBg: Color,
    val sectionInactiveBorder: Color,
    val sectionInactiveBadgeBg: Color,
    val sectionInactiveBadgeText: Color,
    val sectionInactiveIconBg: Color,
    val sectionInactiveIconTint: Color
)

private val LightExtendedColors = SoundingExtendedColors(
    isDark = false,
    headerGradientStart = NavyTeal,
    headerGradientMid = NavyTealMid,
    headerGradientEnd = NavyTealLight,
    headerSubtitleAccent = HeaderSubtitleSage,
    onlineIndicatorDot = ForestGreenRich,
    executiveActionSurface = ForestGreen,
    primaryCtaEnd = NeonEmerald,
    navSelectedIcon = NavyTeal,
    navSelectedText = ForestGreen,
    navIndicator = LightEmeraldContainer,
    sagePrimary = ForestGreen,
    onSagePrimary = OnEmeraldWhite,
    sageContainer = LightEmeraldContainer,
    onSageContainer = NavyTeal,
    amberAccent = ChampagneGold,
    onAmberAccent = OnAmberDeepInk,
    amberTextReadable = AmberReadableLight,
    amberContainer = AmberSoftContainerLight,
    emeraldAccent = NeonEmerald,
    onEmeraldAccent = OnEmeraldWhite,
    tealAccent = NavyTealLight,
    innerContainer = LightInputSurface,
    emptyValueInk = LightInkEmpty,
    logoBadgeSurface = LightPureWhiteCard,
    leafAccent = NeonEmerald,
    leafAccentReadable = ForestGreen,
    leafContainer = LightEmeraldContainer,
    onLeafContainer = ForestGreenDeep,
    limeAccent = NeonEmerald,
    limeBright = ForestGreenRich,
    onLimeButton = OnEmeraldWhite,
    glassCardSurface = LightPureWhiteCard,
    glassSheetSurface = LightCleanCanvas,
    glassBorder = LightBorderCrisp,
    glassHighlightTop = Color.White.copy(alpha = 0.92f),
    progressTrack = LightInputSurface,
    interactiveAccent = ForestGreen,
    elevatedSurface = LightInputSurface,
    resultSurface = LightResultSurface,
    resultBorder = LightResultBorder,
    metricCardSurface = LightPureWhiteCard,
    metricCardBorder = LightBorderCrisp,
    metricValueInk = NavyTeal,
    warningSurface = LightWarnSurface,
    warningBorder = LightWarnBorder,
    warningText = LightWarnText,
    oilFillStart = OilYellowBright,
    oilFillEnd = OilYellowDeep,
    oilSurfaceHighlight = OilYellowHighlight,
    oilSurfaceRim = OilYellowRim,
    tankShellStroke = TankSteelOutlineLight,
    tankShellInterior = TankSteelLightTone,
    tankSteelDark = TankSteelDarkLight,
    tankSteelMid = TankSteelMidLight,
    tankSteelLight = TankSteelLightTone,
    tankSteelSheen = TankSteelSheenLight,
    tankSupportSteel = TankSupportBlueLight,
    tankRailingColor = TankRailingSafetyYellow,
    tankRailingStroke = TankRailingOutline,
    subtleTealTint = LightInputSurface,
    cardBorder = LightBorderCrisp,
    sectionActiveBg = SectionActiveBgLight,
    sectionActiveBorder = SectionActiveBorderLight,
    sectionActiveBadgeBg = SectionActiveBadgeBgLight,
    sectionActiveBadgeText = SectionActiveBadgeTextLight,
    sectionActiveIconBg = SectionActiveIconBgLight,
    sectionActiveIconTint = SectionActiveIconTintLight,
    sectionInactiveBg = SectionInactiveBgLight,
    sectionInactiveBorder = SectionInactiveBorderLight,
    sectionInactiveBadgeBg = SectionInactiveBadgeBgLight,
    sectionInactiveBadgeText = SectionInactiveBadgeTextLight,
    sectionInactiveIconBg = SectionInactiveIconBgLight,
    sectionInactiveIconTint = SectionInactiveIconTintLight
)

private val DarkExtendedColors = SoundingExtendedColors(
    isDark = true,
    headerGradientStart = DarkHeaderStart,
    headerGradientMid = DarkHeaderMid,
    headerGradientEnd = DarkHeaderEnd,
    headerSubtitleAccent = HeaderSubtitleSage,
    onlineIndicatorDot = ForestGreenRich,
    executiveActionSurface = NeonEmerald,
    primaryCtaEnd = ForestGreenRich,
    navSelectedIcon = ForestGreenRich,
    navSelectedText = ForestGreenRich,
    navIndicator = DarkEmeraldContainer,
    sagePrimary = ForestGreenRich,
    onSagePrimary = OnEmeraldDarkInk,
    sageContainer = DarkEmeraldContainer,
    onSageContainer = ForestGreenRich,
    amberAccent = ChampagneGold,
    onAmberAccent = OnAmberDeepInk,
    amberTextReadable = ChampagneGold,
    amberContainer = AmberSoftContainerDark,
    emeraldAccent = ForestGreenRich,
    onEmeraldAccent = OnEmeraldDarkInk,
    tealAccent = NeonEmerald,
    innerContainer = DarkInputSurface,
    emptyValueInk = DarkInkEmpty,
    logoBadgeSurface = LightPureWhiteCard,
    leafAccent = NeonEmerald,
    leafAccentReadable = ForestGreenRich,
    leafContainer = DarkEmeraldContainer,
    onLeafContainer = ForestGreenRich,
    limeAccent = NeonEmerald,
    limeBright = ForestGreenRich,
    onLimeButton = OnEmeraldDarkInk,
    glassCardSurface = DarkElevatedCard,
    glassSheetSurface = DarkAltCanvas,
    glassBorder = DarkBorderCrisp,
    glassHighlightTop = ForestGreenRich.copy(alpha = 0.08f),
    progressTrack = DarkInputSurface,
    interactiveAccent = ForestGreenRich,
    elevatedSurface = DarkInputSurface,
    resultSurface = DarkResultSurface,
    resultBorder = DarkResultBorder,
    metricCardSurface = DarkElevatedCard,
    metricCardBorder = DarkOutlineStrong,
    metricValueInk = ForestGreenRich,
    warningSurface = DarkWarnSurface,
    warningBorder = DarkWarnBorder,
    warningText = DarkWarnText,
    oilFillStart = OilYellowBright,
    oilFillEnd = OilYellowDeep,
    oilSurfaceHighlight = OilYellowHighlight,
    oilSurfaceRim = OilYellowRim,
    tankShellStroke = TankSteelOutlineDark,
    tankShellInterior = TankSteelMidDark,
    tankSteelDark = TankSteelDarkDark,
    tankSteelMid = TankSteelMidDark,
    tankSteelLight = TankSteelLightDark,
    tankSteelSheen = TankSteelSheenDark,
    tankSupportSteel = TankSupportBlueDark,
    tankRailingColor = OilYellowBright,
    tankRailingStroke = TankRailingOutline,
    subtleTealTint = DarkInputSurface,
    cardBorder = DarkBorderCrisp,
    sectionActiveBg = SectionActiveBgDark,
    sectionActiveBorder = SectionActiveBorderDark,
    sectionActiveBadgeBg = SectionActiveBadgeBgDark,
    sectionActiveBadgeText = SectionActiveBadgeTextDark,
    sectionActiveIconBg = SectionActiveIconBgDark,
    sectionActiveIconTint = SectionActiveIconTintDark,
    sectionInactiveBg = SectionInactiveBgDark,
    sectionInactiveBorder = SectionInactiveBorderDark,
    sectionInactiveBadgeBg = SectionInactiveBadgeBgDark,
    sectionInactiveBadgeText = SectionInactiveBadgeTextDark,
    sectionInactiveIconBg = SectionInactiveIconBgDark,
    sectionInactiveIconTint = SectionInactiveIconTintDark
)

val LocalSoundingExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalDisplaySettings = staticCompositionLocalOf { com.example.data.local.DisplaySettingsState() }

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = OnEmeraldWhite,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = NavyTeal,
    secondary = NeonEmerald,
    onSecondary = OnEmeraldWhite,
    secondaryContainer = LightEmeraldContainer,
    onSecondaryContainer = ForestGreenDeep,
    tertiary = ChampagneGold,
    onTertiary = OnAmberDeepInk,
    tertiaryContainer = AmberSoftContainerLight,
    onTertiaryContainer = AmberReadableLight,
    background = LightCleanCanvas,
    onBackground = LightInkCrisp,
    surface = LightPureWhiteCard,
    onSurface = LightInkCrisp,
    surfaceVariant = LightInputSurface,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutlineStrong,
    outlineVariant = LightBorderCrisp,
    error = RedErrorLight,
    onError = Color.White,
    errorContainer = RedErrorContainerLight,
    onErrorContainer = RedOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = ForestGreenRich,
    onPrimary = OnEmeraldDarkInk,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = ForestGreenRich,
    secondary = NeonEmerald,
    onSecondary = OnEmeraldDarkInk,
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = ForestGreenRich,
    tertiary = ChampagneGold,
    onTertiary = OnAmberDeepInk,
    tertiaryContainer = AmberSoftContainerDark,
    onTertiaryContainer = HeaderSubtitleSage,
    background = DarkDeepCanvas,
    onBackground = DarkInkCrisp,
    surface = DarkElevatedCard,
    onSurface = DarkInkCrisp,
    surfaceVariant = DarkInputSurface,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutlineStrong,
    outlineVariant = DarkBorderCrisp,
    error = RedErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = RedErrorContainerDark,
    onErrorContainer = RedOnErrorContainerDark
)

// High-Contrast Field (Outdoor Sun Visibility) — sharper text & stronger borders
private val HighContrastLightColorScheme = LightColorScheme.copy(
    primary = Color(0xFF0B5D47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFE4),
    onPrimaryContainer = Color(0xFF041C17),
    secondary = Color(0xFF0F7A5E),
    background = Color(0xFFF6F9F7),
    onBackground = Color(0xFF061B17),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF061B17),
    surfaceVariant = Color(0xFFE5EFE9),
    onSurfaceVariant = Color(0xFF283F38),
    outline = Color(0xFF5D7A70),
    outlineVariant = Color(0xFF8AA49A)
)

private val HighContrastDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFF66FFD2),
    onPrimary = Color(0xFF02110E),
    primaryContainer = Color(0xFF154E3E),
    onPrimaryContainer = Color(0xFF9BFFDF),
    secondary = Color(0xFF33E2B2),
    tertiary = Color(0xFFFFDE8A),
    background = Color(0xFF040A09),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF10201C),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1A332C),
    onSurfaceVariant = Color(0xFFE7D39C),
    outline = Color(0xFF568A7B),
    outlineVariant = Color(0xFF3B665A)
)

private val HighContrastLightExtendedColors = LightExtendedColors.copy(
    headerGradientStart = Color(0xFF0A2B25),
    headerGradientMid = Color(0xFF0F3E35),
    headerGradientEnd = Color(0xFF155749),
    sagePrimary = Color(0xFF0B5D47),
    onSagePrimary = Color.White,
    sageContainer = Color(0xFFD5EFE4),
    onSageContainer = Color(0xFF041C17),
    interactiveAccent = Color(0xFF0B5D47),
    innerContainer = Color(0xFFE7F0EB),
    resultSurface = Color(0xFFE1EFE8),
    resultBorder = Color(0xFF6B8B7F),
    metricCardBorder = Color(0xFF7D9C90),
    metricValueInk = Color(0xFF041C17),
    cardBorder = Color(0xFF7D9C90),
    glassBorder = Color(0xFF7D9C90),
    amberTextReadable = Color(0xFF5A400D)
)

private val HighContrastDarkExtendedColors = DarkExtendedColors.copy(
    headerGradientStart = Color(0xFF08241F),
    headerGradientMid = Color(0xFF0E372F),
    headerGradientEnd = Color(0xFF154F42),
    sagePrimary = Color(0xFF66FFD2),
    onSagePrimary = Color(0xFF02110E),
    sageContainer = Color(0xFF154E3E),
    onSageContainer = Color(0xFF9BFFDF),
    interactiveAccent = Color(0xFF66FFD2),
    innerContainer = Color(0xFF1A332C),
    resultSurface = Color(0xFF17352D),
    resultBorder = Color(0xFF5E9686),
    metricCardSurface = Color(0xFF10201C),
    metricCardBorder = Color(0xFF568A7B),
    metricValueInk = Color(0xFF78FFDA),
    cardBorder = Color(0xFF4C7C6E),
    glassBorder = Color(0xFF4C7C6E),
    amberTextReadable = Color(0xFFFFE08A)
)

// Dim Night Shift (Low-Glare Soft Palette) — gentle tones to prevent eye strain on night shift
private val DimNightLightColorScheme = LightColorScheme.copy(
    primary = Color(0xFF28725E),
    onPrimary = Color(0xFFF4F8F6),
    primaryContainer = Color(0xFFDCEBE4),
    onPrimaryContainer = Color(0xFF1D3E37),
    secondary = Color(0xFF358A72),
    tertiary = Color(0xFFC2A96F),
    background = Color(0xFFE7EEEA),
    onBackground = Color(0xFF203D37),
    surface = Color(0xFFF3F7F4),
    onSurface = Color(0xFF203D37),
    surfaceVariant = Color(0xFFE2EBE6),
    onSurfaceVariant = Color(0xFF566A63),
    outline = Color(0xFFB7C7BF),
    outlineVariant = Color(0xFFCBD8D2)
)

private val DimNightDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFF3CB592),
    onPrimary = Color(0xFF0B1412),
    primaryContainer = Color(0xFF18362E),
    onPrimaryContainer = Color(0xFF8FD9C1),
    secondary = Color(0xFF2D9678),
    tertiary = Color(0xFFC0A76E),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFD2DDD8),
    surface = Color(0xFF172220),
    onSurface = Color(0xFFD2DDD8),
    surfaceVariant = Color(0xFF1D2B28),
    onSurfaceVariant = Color(0xFFB5A47A),
    outline = Color(0xFF2D413B),
    outlineVariant = Color(0xFF23332E)
)

private val DimNightLightExtendedColors = LightExtendedColors.copy(
    headerGradientStart = Color(0xFF1B443C),
    headerGradientMid = Color(0xFF215249),
    headerGradientEnd = Color(0xFF2B655A),
    headerSubtitleAccent = Color(0xFFD9CA9F),
    sagePrimary = Color(0xFF28725E),
    onSagePrimary = Color(0xFFF4F8F6),
    sageContainer = Color(0xFFDCEBE4),
    onSageContainer = Color(0xFF1D3E37),
    interactiveAccent = Color(0xFF28725E),
    innerContainer = Color(0xFFE2EBE6),
    glassCardSurface = Color(0xFFF3F7F4),
    resultSurface = Color(0xFFE3ECE7),
    resultBorder = Color(0xFFB7C7BF),
    metricCardSurface = Color(0xFFF3F7F4),
    metricCardBorder = Color(0xFFCBD8D2),
    metricValueInk = Color(0xFF1D3E37),
    cardBorder = Color(0xFFCBD8D2),
    glassBorder = Color(0xFFCBD8D2)
)

private val DimNightDarkExtendedColors = DarkExtendedColors.copy(
    headerGradientStart = Color(0xFF122C27),
    headerGradientMid = Color(0xFF163630),
    headerGradientEnd = Color(0xFF1C433B),
    headerSubtitleAccent = Color(0xFFCBB98B),
    onlineIndicatorDot = Color(0xFF3CB592),
    sagePrimary = Color(0xFF3CB592),
    onSagePrimary = Color(0xFF0B1412),
    sageContainer = Color(0xFF18362E),
    onSageContainer = Color(0xFF8FD9C1),
    emeraldAccent = Color(0xFF3CB592),
    interactiveAccent = Color(0xFF3CB592),
    innerContainer = Color(0xFF1D2B28),
    glassCardSurface = Color(0xFF172220),
    glassSheetSurface = Color(0xFF111A18),
    resultSurface = Color(0xFF1B2B27),
    resultBorder = Color(0xFF2D413B),
    metricCardSurface = Color(0xFF172220),
    metricCardBorder = Color(0xFF2B3E38),
    metricValueInk = Color(0xFF7DD4B8),
    cardBorder = Color(0xFF23332E),
    glassBorder = Color(0xFF23332E),
    amberAccent = Color(0xFFC0A76E),
    amberTextReadable = Color(0xFFC8B484)
)

private val SoundingShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object SoundingThemeExtras {
    val colors: SoundingExtendedColors
        @Composable
        get() = LocalSoundingExtendedColors.current

    val display: com.example.data.local.DisplaySettingsState
        @Composable
        get() = LocalDisplaySettings.current
}

@Composable
fun SoundingTangkiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    displaySettings: com.example.data.local.DisplaySettingsState = com.example.data.local.DisplaySettingsState(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (displaySettings.accentScheme) {
        com.example.data.local.AccentColorScheme.EMERALD_LUXURY ->
            if (darkTheme) DarkColorScheme else LightColorScheme
        com.example.data.local.AccentColorScheme.HIGH_CONTRAST_FIELD ->
            if (darkTheme) HighContrastDarkColorScheme else HighContrastLightColorScheme
        com.example.data.local.AccentColorScheme.DIM_NIGHT_SHIFT ->
            if (darkTheme) DimNightDarkColorScheme else DimNightLightColorScheme
    }
    val extendedColors = when (displaySettings.accentScheme) {
        com.example.data.local.AccentColorScheme.EMERALD_LUXURY ->
            if (darkTheme) DarkExtendedColors else LightExtendedColors
        com.example.data.local.AccentColorScheme.HIGH_CONTRAST_FIELD ->
            if (darkTheme) HighContrastDarkExtendedColors else HighContrastLightExtendedColors
        com.example.data.local.AccentColorScheme.DIM_NIGHT_SHIFT ->
            if (darkTheme) DimNightDarkExtendedColors else DimNightLightExtendedColors
    }
    val scaledTypography = androidx.compose.runtime.remember(displaySettings.textScale) {
        buildScaledTypography(displaySettings.textScale.scaleFactor)
    }

    CompositionLocalProvider(
        LocalSoundingExtendedColors provides extendedColors,
        LocalDisplaySettings provides displaySettings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            shapes = SoundingShapes,
            content = content
        )
    }
}

