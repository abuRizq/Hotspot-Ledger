package com.hotspotledger.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Whether a screen's chrome is at full size, driven by which way the user is scrolling.
 *
 * Reading raw scroll deltas would make the chrome flap: a finger never travels in one
 * direction cleanly, and a fling arrives as a burst of alternating small deltas. So deltas
 * are accumulated in the current direction and only tip the state once they pass the
 * threshold, and a reversal resets the accumulator rather than counting against it. That
 * hysteresis is the whole reason this is a state holder rather than a boolean derived from
 * a list's scroll offset.
 *
 * Expose [nestedScrollConnection] to a scrollable via `Modifier.nestedScroll`; it observes
 * only, consuming nothing, so the content scrolls exactly as it would without it.
 */
@Stable
class ScrollChromeState internal constructor(private val thresholdPx: Float) {

    /** True when the chrome should be at full size. */
    var expanded by mutableStateOf(true)
        private set

    private var travelled = 0f

    /**
     * Restore the chrome regardless of accumulated travel.
     *
     * Callers drive this from their content's "am I at the start" signal: the top of a list
     * is the one position where the chrome is unconditionally shown, so that a screen can
     * never be left scrolled to the top with its header still minimised.
     */
    fun expand() {
        travelled = 0f
        expanded = true
    }

    /**
     * @param delta a vertical scroll delta in pixels, in Compose's sign convention:
     *   negative when the content moves up — that is, when the user is scrolling *down* a
     *   list and wants the chrome out of the way.
     */
    private fun onScroll(delta: Float) {
        // A change of direction starts the count again, so a jitter of a few pixels the
        // other way does not eat into travel already accumulated.
        if (delta < 0f && travelled > 0f) travelled = 0f
        if (delta > 0f && travelled < 0f) travelled = 0f

        travelled += delta
        when {
            travelled <= -thresholdPx -> {
                expanded = false
                travelled = 0f
            }
            travelled >= thresholdPx -> {
                expanded = true
                travelled = 0f
            }
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        /**
         * Reacts to what the content actually *consumed*, not to what the finger offered.
         *
         * A drag at either end of a list offers plenty of delta and consumes none of it, so
         * reading the offered amount would let an overscroll bounce at the top of a screen
         * hide chrome that has nothing to get out of the way of.
         */
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f) onScroll(consumed.y)
            return Offset.Zero
        }
    }
}

/**
 * @param threshold how far the finger must travel in one direction before the chrome
 *   reacts. Roughly a thumb's worth of deliberate movement.
 */
@Composable
fun rememberScrollChromeState(threshold: Dp = 24.dp): ScrollChromeState {
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }
    return remember(thresholdPx) { ScrollChromeState(thresholdPx) }
}
