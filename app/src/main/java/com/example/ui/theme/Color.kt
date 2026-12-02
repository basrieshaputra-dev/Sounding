package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================
// E - TXT Emerald Luxury Palette
// - Brand & Accents:
//   * NavyTeal (#123C35), NavyTealMid (#164C43), NavyTealLight (#206657)
//   * ForestGreen (#167A60), ForestGreenDeep (#0F5E4B), NeonEmerald (#19A783)
//   * ForestGreenRich (#48E0B2) for active indicators & luminous dark accents
//   * Sage / ChampagneGold (#D6B978) & HeaderSubtitleSage (#E9D6A5)
// - Light Mode:
//   * Canvas #F3F6F3, Cards #FFFFFF, Result/Inner #ECF2EE, Chip Container #E6F3ED
//   * Primary Ink #123C35, Secondary Ink #64756E, Borders #DCE6DF / #CAD8D0
// - Dark Mode:
//   * Canvas #0B1715, Cards #192B27, Elevated/Result #203832, Chip Container #1B453A
//   * Primary Ink #F0F5F2, Accent Ink #48E0B2, Secondary Ink #D6B978
//   * Borders #2B4039 / #34534A
// - Tank Visuals: Preserved palm oil yellow (#FACC15, #EAB308, #FEF08A, #CA8A04)
//   and industrial steel/support tones.
// =============================================================================

// Emerald Luxury Brand Core Tokens
val NavyTeal = Color(0xFF123C35)               // Primary brand deep emerald-teal
val NavyTealMid = Color(0xFF164C43)            // Mid brand gradient anchor
val NavyTealLight = Color(0xFF206657)          // Light brand gradient anchor
val ForestGreen = Color(0xFF167A60)            // Primary CTA & interactive emerald (Light)
val ForestGreenDeep = Color(0xFF0F5E4B)        // Deep emerald gradient / hover anchor
val NeonEmerald = Color(0xFF19A783)            // Luminous emerald accent & online indicator
val ForestGreenRich = Color(0xFF48E0B2)        // Active indicator & radiant dark accent
val ChampagneGold = Color(0xFFD6B978)          // Luxury champagne gold accent & dark secondary ink
val Sage = ChampagneGold                       // Named alias for ChampagneGold (#D6B978)
val HeaderSubtitleSage = Color(0xFFE9D6A5)     // Champagne subtitle ink on deep emerald header

// Warm Champagne / Gold Highlights (harmonized with Emerald Luxury)
val AmberGold = ChampagneGold                  // Champagne gold accent (Light / nav shimmer)
val AmberGoldBright = HeaderSubtitleSage       // Luminous champagne gold highlight (Dark)
val AmberReadableLight = Color(0xFF7C5E22)     // High-contrast bronze-gold ink on #FFFFFF cards
val OnAmberDeepInk = Color(0xFF12211C)         // Crisp dark ink on champagne gold pills
val AmberSoftContainerLight = Color(0xFFF6EFE0)
val AmberSoftContainerDark = Color(0xFF2B281B)

// Emerald / Teal Semantic Aliases
val EmeraldFresh = NeonEmerald                 // #19A783 status badges, active icons, nav
val TealFresh = ForestGreenRich                // #48E0B2 luminous emerald-mint highlight
val EmeraldDeepPrimary = ForestGreen           // #167A60 readable CTA / accent (Light)
val EmeraldDarker = ForestGreenDeep            // #0F5E4B deep emerald gradient anchor
val EmeraldHeaderStart = NavyTeal              // #123C35 header start
val EmeraldHeaderMid = NavyTealMid             // #164C43 header mid
val EmeraldHeaderEnd = NavyTealLight           // #206657 header end
val OnEmeraldWhite = Color(0xFFFFFFFF)         // Crisp white ink on Light Emerald CTAs
val OnEmeraldDarkInk = Color(0xFF0B1715)       // Sharp deep ink on bright #48E0B2 / #19A783 (Dark)

// Light Mode Core Tokens — Emerald Luxury Light
val LightCleanCanvas = Color(0xFFF3F6F3)       // Main background canvas (#F3F6F3)
val LightPureWhiteCard = Color(0xFFFFFFFF)     // Primary card surface (#FFFFFF)
val LightInputSurface = Color(0xFFECF2EE)      // Result surface, input fields & inner containers (#ECF2EE)
val LightBorderCrisp = Color(0xFFDCE6DF)       // Subtle card & divider border (#DCE6DF)
val LightOutlineStrong = Color(0xFFCAD8D0)     // Stronger border for inputs & chips (#CAD8D0)
val LightEmeraldContainer = Color(0xFFE6F3ED)  // Chip / pill / nav indicator container (#E6F3ED)
val LightOnEmeraldContainer = NavyTeal         // Deep emerald ink on #E6F3ED (#123C35)
val LightInkCrisp = NavyTeal                   // Primary text & numbers (#123C35)
val LightInkMuted = Color(0xFF64756E)          // Secondary / supporting text (#64756E)
val LightInkEmpty = Color(0xFF8E9F98)          // Dimmed empty / "-" value ink

// Dark Mode Core Tokens — Emerald Luxury Dark
val DarkDeepCanvas = Color(0xFF0B1715)         // Main background canvas (#0B1715)
val DarkAltCanvas = Color(0xFF10201D)          // Secondary canvas / bottom sheets / nav bar
val DarkElevatedCard = Color(0xFF192B27)       // Card surface (#192B27)
val DarkInputSurface = Color(0xFF203832)       // Elevated / result / input surface (#203832)
val DarkBorderCrisp = Color(0xFF2B4039)        // Subtle card & box border (#2B4039)
val DarkOutlineStrong = Color(0xFF34534A)      // Stronger outline for inputs & results (#34534A)
val DarkHeaderStart = NavyTeal                 // Deep emerald header start (#123C35)
val DarkHeaderMid = NavyTealMid                // Deep emerald header mid (#164C43)
val DarkHeaderEnd = NavyTealLight              // Deep emerald header end (#206657)
val DarkEmeraldContainer = Color(0xFF1B453A)   // Chip / pill / nav indicator container (#1B453A)
val DarkOnEmeraldContainer = ForestGreenRich   // Radiant emerald accent ink (#48E0B2)
val DarkInkCrisp = Color(0xFFF0F5F2)           // Primary text & numeric values (#F0F5F2)
val DarkInkMuted = ChampagneGold               // Secondary luxury champagne ink (#D6B978)
val DarkInkEmpty = Color(0xFF6C847C)           // Dimmed empty / "-" ink

// Named Aliases (kept for backward compatibility across existing screens & JPG generators)
val WarmSandCanvas = LightCleanCanvas
val WarmOffWhiteCard = LightPureWhiteCard
val SoftSandContainer = LightInputSurface
val WarmBorderSubtle = LightBorderCrisp
val SagePrimary = ForestGreen
val SagePrimaryDeep = NavyTeal
val SagePrimarySoft = NeonEmerald
val OnSageWhite = OnEmeraldWhite
val SageHighlightContainer = LightEmeraldContainer
val SageOnHighlight = LightOnEmeraldContainer
val WarmInkPrimary = LightInkCrisp
val WarmInkSecondary = LightInkMuted
val WarmInkEmpty = LightInkEmpty

val CharcoalCanvas = DarkDeepCanvas
val CharcoalSurface = DarkElevatedCard
val CharcoalInnerContainer = DarkInputSurface
val CharcoalBorderSubtle = DarkBorderCrisp
val SageMintPrimary = ForestGreenRich
val OnSageMintInk = OnEmeraldDarkInk
val SageMintHeaderStart = DarkHeaderStart
val SageMintHeaderMid = DarkHeaderMid
val SageMintHeaderEnd = DarkHeaderEnd
val DarkSageHighlight = DarkEmeraldContainer
val DarkSageOnHighlight = DarkOnEmeraldContainer
val CharcoalInkPrimary = DarkInkCrisp
val CharcoalInkSecondary = DarkInkMuted
val CharcoalInkEmpty = DarkInkEmpty

val SageSoftContainer = LightEmeraldContainer
val SageDarkContainer = DarkEmeraldContainer
val SoftGrey = LightBorderCrisp

val BrandDeepTeal = NavyTeal
val BrandDeepTealHover = ForestGreen
val BrandEmeraldMid = NavyTealLight
val BrandLeafGreen = NeonEmerald
val BrandLeafGreenBright = ForestGreenRich
val BrandLeafGreenLightTint = NeonEmerald
val BrandLeafGreenSoftBg = LightEmeraldContainer
val BrandLeafGreenDarkBg = DarkEmeraldContainer

// Action & Header Status Tokens
val LimeAccent = NeonEmerald
val LimeBright = ForestGreenRich
val LimeDeepReadable = ForestGreen
val OnLimeInk = OnEmeraldWhite
val SaveGradientGreen = ForestGreenDeep
val OnlineActiveDot = ForestGreenRich

// Light Mode Surface Aliases
val LightPageCanvas = LightCleanCanvas
val LightCardSurface = LightPureWhiteCard
val LightCardPureWhite = LightPureWhiteCard
val LightSurfaceVariant = LightInputSurface
val LightTextPrimary = LightInkCrisp
val LightTextMuted = LightInkMuted
val LightOutline = LightOutlineStrong
val LightCardBorder = LightBorderCrisp
val LightProgressTrack = LightInputSurface

// Light Mode Result & Warning
val LightResultSurface = Color(0xFFECF2EE)
val LightResultBorder = Color(0xFFCAD8D0)
val LightMetricBorder = LightBorderCrisp
val LightWarnSurface = Color(0xFFFEF3C7)
val LightWarnBorder = Color(0xFFD6B978)
val LightWarnText = Color(0xFF7C5E22)

// Dark Mode Surface Aliases
val DarkPageCanvas = DarkDeepCanvas
val DarkCardSurface = DarkElevatedCard
val DarkCardElevated = DarkInputSurface
val DarkGlassSurface = DarkElevatedCard
val DarkGlassSheetSurface = DarkAltCanvas
val DarkTextPrimary = DarkInkCrisp
val DarkTextMuted = DarkInkMuted
val DarkOutline = DarkOutlineStrong
val DarkCardBorder = DarkBorderCrisp
val DarkProgressTrack = DarkInputSurface

// Dark Mode Readable Accents & Result
val DarkReadableTeal = ForestGreenRich
val DarkResultSurface = Color(0xFF203832)
val DarkResultBorder = Color(0xFF34534A)
val DarkMetricBorder = DarkBorderCrisp
val DarkWarnSurface = Color(0xFF2F2816)
val DarkWarnBorder = ChampagneGold
val DarkWarnText = HeaderSubtitleSage

// Error / Destructive Accents
val RedErrorLight = Color(0xFFDC2626)
val RedErrorContainerLight = Color(0xFFFEE2E2)
val RedOnErrorContainerLight = Color(0xFF991B1B)
val RedErrorDark = Color(0xFFFCA5A5)
val RedErrorContainerDark = Color(0xFF450A0A)
val RedOnErrorContainerDark = Color(0xFFFECACA)

// Real Industrial Tank Visual & Bright Palm Oil Yellow (#FACC15 / #EAB308 / #FEF08A / #CA8A04) — Preserved
val OilYellowBright = Color(0xFFFACC15)
val OilYellowDeep = Color(0xFFEAB308)
val OilYellowHighlight = Color(0xFFFEF08A)
val OilYellowRim = Color(0xFFCA8A04)

val TankSteelDarkLight = Color(0xFF64748B)
val TankSteelMidLight = Color(0xFF94A3B8)
val TankSteelLightTone = Color(0xFFCBD5E1)
val TankSteelSheenLight = Color(0xFFF1F5F9)
val TankSteelOutlineLight = Color(0xFF475569)

val TankSteelDarkDark = Color(0xFF475569)
val TankSteelMidDark = Color(0xFF7B8FA3)
val TankSteelLightDark = Color(0xFFB4C2D0)
val TankSteelSheenDark = Color(0xFFE2E8F0)
val TankSteelOutlineDark = Color(0xFF94A3B8)

val TankSupportBlueLight = Color(0xFF1D6296)
val TankSupportBlueDark = Color(0xFF3889C4)
val TankRailingSafetyYellow = Color(0xFFEAB308)
val TankRailingOutline = Color(0xFF713F12)

// Operator Section Home Cards (Light & Dark)
val SectionActiveBgLight = Color(0xFFEBF5EE)
val SectionActiveBorderLight = Color(0xFFB7DFC5)
val SectionActiveBadgeBgLight = Color(0xFFD1F0DB)
val SectionActiveBadgeTextLight = Color(0xFF0D6E43)
val SectionActiveIconBgLight = Color(0xFFD7EFE0)
val SectionActiveIconTintLight = Color(0xFF0A6A3F)

val SectionActiveBgDark = Color(0xFF162E22)
val SectionActiveBorderDark = Color(0xFF255940)
val SectionActiveBadgeBgDark = Color(0xFF1F4A35)
val SectionActiveBadgeTextDark = Color(0xFF48E0B2)
val SectionActiveIconBgDark = Color(0xFF1E4432)
val SectionActiveIconTintDark = Color(0xFF48E0B2)

val SectionInactiveBgLight = Color(0xFFF3F4F6)
val SectionInactiveBorderLight = Color(0xFFE2E5EA)
val SectionInactiveBadgeBgLight = Color(0xFFE5E7EB)
val SectionInactiveBadgeTextLight = Color(0xFF5F6874)
val SectionInactiveIconBgLight = Color(0xFFE7E9ED)
val SectionInactiveIconTintLight = Color(0xFF64707D)

val SectionInactiveBgDark = Color(0xFF1E2422)
val SectionInactiveBorderDark = Color(0xFF2F3935)
val SectionInactiveBadgeBgDark = Color(0xFF2B3330)
val SectionInactiveBadgeTextDark = Color(0xFF9CA8A4)
val SectionInactiveIconBgDark = Color(0xFF28302D)
val SectionInactiveIconTintDark = Color(0xFF8E9B96)

// Tank Picker Group Card Tokens — Preblend (Emerald / Forest) vs Towertank (Champagne Gold / Warm Amber)
val PreblendCardSurfaceLight = Color(0xFFECFDF5)
val PreblendCardSelectedSurfaceLight = Color(0xFFD1FAE5)
val PreblendCardBorderLight = Color(0xFF167A60)
val PreblendCardSelectedBorderLight = Color(0xFF0F5E4B)
val PreblendBadgeBgLight = Color(0xFFD1FAE5)
val PreblendAccentLight = Color(0xFF167A60)
val PreblendAccentReadableLight = Color(0xFF0F5E4B)
val PreblendProgressTrackLight = Color(0xFFD1FAE5)

val PreblendCardSurfaceDark = Color(0xFF142E27)
val PreblendCardSelectedSurfaceDark = Color(0xFF1A3E34)
val PreblendCardBorderDark = Color(0xFF235A4A)
val PreblendCardSelectedBorderDark = Color(0xFF48E0B2)
val PreblendBadgeBgDark = Color(0xFF1A463A)
val PreblendAccentDark = Color(0xFF167A60)
val PreblendAccentReadableDark = Color(0xFF48E0B2)
val PreblendProgressTrackDark = Color(0xFF0C1E19)

val TowertankCardSurfaceLight = Color(0xFFFFFBEB)
val TowertankCardSelectedSurfaceLight = Color(0xFFFEF3C7)
val TowertankCardBorderLight = Color(0xFFD6B978)
val TowertankCardSelectedBorderLight = Color(0xFF9A6E12)
val TowertankBadgeBgLight = Color(0xFFFEF3C7)
val TowertankAccentLight = Color(0xFFD6B978)
val TowertankAccentReadableLight = Color(0xFF7C5E22)
val TowertankProgressTrackLight = Color(0xFFF5E7BA)

val TowertankCardSurfaceDark = Color(0xFF2A2314)
val TowertankCardSelectedSurfaceDark = Color(0xFF382E19)
val TowertankCardBorderDark = Color(0xFF5C4A22)
val TowertankCardSelectedBorderDark = Color(0xFFE9D6A5)
val TowertankBadgeBgDark = Color(0xFF3D321A)
val TowertankAccentDark = Color(0xFFD6B978)
val TowertankAccentReadableDark = Color(0xFFE9D6A5)
val TowertankProgressTrackDark = Color(0xFF1B160C)
