package com.hotspotledger.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.R

/**
 * Tajawal, with four *real* weight files.
 *
 * The previous theme mapped one `tajawal_regular.ttf` onto five FontWeights, so every
 * bold in the app — including the 48sp balance on the home screen — was a synthetic
 * faux-bold smeared by the platform. These are the genuine cuts from the upstream
 * OFL release (see TAJAWAL-OFL-LICENSE.txt).
 */
val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold),
)

/**
 * Arabic sits taller than Latin at the same point size, so line heights run generous
 * and `trim = None` keeps diacritics from clipping. The old scale used fixed line
 * heights that clipped outright at large accessibility font scales.
 */
private val ArabicLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun ledgerStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = TajawalFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    lineHeightStyle = ArabicLineHeight,
)

/**
 * Semantic slots only. The previous `LedgerType.xs..xxxl` scale invited screens to pick
 * raw sizes, and 54 call sites went further and hardcoded `fontSize = N.sp` — including
 * 9sp and 10sp values below the scale's own floor. There is deliberately no way to ask
 * for "size 13" here.
 */
val LedgerTypography = Typography(
    displayLarge = ledgerStyle(48, 58, FontWeight.ExtraBold, (-0.5)),
    displayMedium = ledgerStyle(40, 50, FontWeight.ExtraBold, (-0.25)),
    displaySmall = ledgerStyle(34, 44, FontWeight.Bold),

    headlineLarge = ledgerStyle(30, 40, FontWeight.Bold),
    headlineMedium = ledgerStyle(26, 34, FontWeight.Bold),
    headlineSmall = ledgerStyle(22, 30, FontWeight.Bold),

    titleLarge = ledgerStyle(20, 28, FontWeight.Bold),
    titleMedium = ledgerStyle(17, 24, FontWeight.Medium, 0.15),
    titleSmall = ledgerStyle(15, 22, FontWeight.Medium, 0.1),

    bodyLarge = ledgerStyle(16, 24, FontWeight.Normal, 0.15),
    bodyMedium = ledgerStyle(14, 21, FontWeight.Normal, 0.25),
    bodySmall = ledgerStyle(13, 19, FontWeight.Normal, 0.4),

    labelLarge = ledgerStyle(14, 20, FontWeight.Medium, 0.1),
    labelMedium = ledgerStyle(12, 17, FontWeight.Medium, 0.5),
    labelSmall = ledgerStyle(11, 16, FontWeight.Medium, 0.5),
)

/**
 * Tabular figures, so money in a column lines up digit-for-digit instead of shifting as
 * values change. Applied by `AmountText`; use it anywhere numbers stack vertically.
 */
val TabularFigures = TextStyle(fontFeatureSettings = "tnum, lnum")
