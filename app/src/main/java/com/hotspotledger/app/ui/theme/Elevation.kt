package com.hotspotledger.app.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Depth, ported from the design system's `tokens/elevation.css`.
 *
 * The house rule is that **a hairline carries the depth and the shadow only separates a
 * card from the paper behind it** — hence values far below Material's defaults. A stock M3
 * `Card` sits at 1dp with a tonal overlay on top; here the overlay is switched off entirely
 * (`surfaceTint` points at the surface) and the border does the work.
 *
 * Nothing floats and nothing lifts on press, so there is no "pressed" step: press is the
 * 1.5% shrink in [LedgerMotion.PressScale] and nothing else.
 */
object LedgerElevation {

    /** Flat on the page. Cards, the app bar, the tab bar. */
    val None: Dp = 0.dp

    /** A card against paper — visible only if you look for it. */
    val Card: Dp = 1.dp

    /** Hover on a clickable card. */
    val Raised: Dp = 2.dp

    /** Menus and dialogs, which must read as detached from the page. */
    val Overlay: Dp = 8.dp

    /** The single hairline weight in the system. There is no 2dp rule anywhere. */
    val Hairline: Dp = 1.dp
}
