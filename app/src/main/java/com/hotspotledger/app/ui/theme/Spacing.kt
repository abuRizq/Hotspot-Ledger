package com.hotspotledger.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The spacing scale. The previous UI had no spacing tokens at all, so gaps drifted to
 * 3/6/8/10/12/14dp with 8 and 10 used interchangeably for the same list pattern, and the
 * three card composables defaulted to three different paddings.
 *
 * Everything is a multiple of 4. Reach for a token, never a literal `.dp`.
 */
@Immutable
data class Spacing(
    /** Hairline gaps inside a single control (icon to its label). */
    val xs: Dp = 4.dp,
    /** Between tightly related elements — a row's label and its value. */
    val sm: Dp = 8.dp,
    /** Between rows in a list. The default list rhythm. */
    val md: Dp = 12.dp,
    /** Card interior padding, and the screen's horizontal gutter. */
    val lg: Dp = 16.dp,
    /** Between distinct sections of a screen. */
    val xl: Dp = 24.dp,
    /** Around a screen's hero block, and above a first-run empty state. */
    val xxl: Dp = 32.dp,
) {
    /** Minimum interactive size. Row actions previously shipped at 15dp with 2dp slop. */
    val minTouchTarget: Dp = 48.dp

    /** Horizontal screen gutter — the one value every screen's content aligns to. */
    val gutter: Dp get() = lg
}

val LocalSpacing = staticCompositionLocalOf { Spacing() }
