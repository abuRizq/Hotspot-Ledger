package com.hotspotledger.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween

/**
 * Motion, ported from the design system's `tokens/motion.css`.
 *
 * Short and flat. One easing curve does almost all the work — decelerate in, never
 * overshoot — and there is deliberately **no bounce, no spring, no attention animation and
 * nothing looping**. Money should never feel playful, so a figure that changes settles
 * rather than springs into place.
 *
 * This is why the theme installs `MotionScheme.standard()` rather than the expressive one:
 * the expressive scheme's spatial springs overshoot by design, which is exactly the
 * register the system rules out.
 */
object LedgerMotion {

    /** Decelerate in, no overshoot. The default for everything that moves. */
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** For something leaving toward its resting state. */
    val Out: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)

    /** For something accelerating away — a dismissal. */
    val In: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    /** 80ms. A state layer flicking on. */
    const val DurationInstant: Int = 80

    /** 140ms. Hover, press, chip selection. */
    const val DurationFast: Int = 140

    /** 220ms. Expand and collapse, tab changes. */
    const val DurationBase: Int = 220

    /** 320ms. Sheets in and out, screen transitions. */
    const val DurationSlow: Int = 320

    /**
     * The only press feedback in the system: a 1.5% shrink. Nothing lifts, nothing glows
     * and nothing changes shape on press.
     */
    const val PressScale: Float = 0.985f

    fun <T> fast() = tween<T>(durationMillis = DurationFast, easing = Standard)

    fun <T> base() = tween<T>(durationMillis = DurationBase, easing = Standard)

    fun <T> slow() = tween<T>(durationMillis = DurationSlow, easing = Standard)
}
