package com.hotspotledger.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Mirrors the --sh-* custom properties from colors_and_type.css (SmartHotspot design system).
 * Kept as a flat token set (not Material3 ColorScheme) since the source design is token-driven,
 * not Material-role-driven.
 */
data class LedgerColors(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val bgTertiary: Color,
    val surface: Color,
    val borderSubtle: Color,
    val borderHairline: Color,
    val fg1: Color,
    val fg2: Color,
    val fg3: Color,
    val fgOnAccent: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSoft: Color,
    val success: Color,
    val successSoft: Color,
    val successFg: Color,
    val warning: Color,
    val warningSoft: Color,
    val warningFg: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerFg: Color,
    val info: Color,
    val infoSoft: Color,
    val infoFg: Color,
    val neutralSoft: Color,
    val neutralFg: Color,
    val overlay: Color,
)

val LightLedgerColors = LedgerColors(
    bgPrimary = Color(0xFFFFFFFF),
    bgSecondary = Color(0xFFF5F5F7),
    bgTertiary = Color(0xFFE8E8ED),
    surface = Color(0xFFFFFFFF),
    borderSubtle = Color(0xFFD2D2D7),
    borderHairline = Color(0x0F000000),
    fg1 = Color(0xFF1D1D1F),
    fg2 = Color(0xFF6E6E73),
    fg3 = Color(0xFF98989D),
    fgOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFF0071E3),
    accentHover = Color(0xFF0077ED),
    accentSoft = Color(0x1A0071E3),
    success = Color(0xFF34C759),
    successSoft = Color(0x1F34C759),
    successFg = Color(0xFF1E7F36),
    warning = Color(0xFFFF9500),
    warningSoft = Color(0x24FF9500),
    warningFg = Color(0xFFB45309),
    danger = Color(0xFFFF3B30),
    dangerSoft = Color(0x1FFF3B30),
    dangerFg = Color(0xFFB71C1C),
    info = Color(0xFF007AFF),
    infoSoft = Color(0x1F007AFF),
    infoFg = Color(0xFF0050A0),
    neutralSoft = Color(0x1A3C3C43),
    neutralFg = Color(0xFF3C3C43),
    overlay = Color(0x52000000),
)

val DarkLedgerColors = LedgerColors(
    bgPrimary = Color(0xFF1C1C1E),
    bgSecondary = Color(0xFF2C2C2E),
    bgTertiary = Color(0xFF3A3A3C),
    surface = Color(0xFF2C2C2E),
    borderSubtle = Color(0xFF38383A),
    borderHairline = Color(0x14FFFFFF),
    fg1 = Color(0xFFF5F5F7),
    fg2 = Color(0xFF98989D),
    fg3 = Color(0xFF636366),
    fgOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFF0A84FF),
    accentHover = Color(0xFF409CFF),
    accentSoft = Color(0x290A84FF),
    success = Color(0xFF34C759),
    successSoft = Color(0x2E34C759),
    successFg = Color(0xFF65D27F),
    warning = Color(0xFFFF9500),
    warningSoft = Color(0x2EFF9500),
    warningFg = Color(0xFFFFB454),
    danger = Color(0xFFFF3B30),
    dangerSoft = Color(0x2EFF3B30),
    dangerFg = Color(0xFFFF6B61),
    info = Color(0xFF0A84FF),
    infoSoft = Color(0x2E0A84FF),
    infoFg = Color(0xFF5CADFF),
    neutralSoft = Color(0x24EBEBF5),
    neutralFg = Color(0xFFC7C7CC),
    overlay = Color(0x8F000000),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

object LedgerRadius {
    const val sm = 6
    const val md = 10
    const val lg = 14
    const val xl = 20
}
