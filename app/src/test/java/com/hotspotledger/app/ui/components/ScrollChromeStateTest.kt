package com.hotspotledger.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The chrome's hide/show rule is the sort of thing that reads as obviously correct and is
 * not: the interesting cases are all about what should *not* move it. These pin the
 * hysteresis down on the JVM, where the alternative is scrolling the app by hand.
 *
 * Everything goes through the real nested-scroll connection rather than the private
 * accumulator, so the "only react to what the content consumed" guard is under test too.
 */
class ScrollChromeStateTest {

    private val threshold = 100f

    private fun state() = ScrollChromeState(threshold)

    /**
     * Feed a scroll the content actually consumed. Compose's convention is that a negative
     * delta means the content moved up — the user scrolling *down* a list.
     */
    private fun ScrollChromeState.scroll(consumedY: Float) {
        nestedScrollConnection.onPostScroll(
            consumed = Offset(0f, consumedY),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
    }

    /** A drag the content could not act on, as at either end of a list. */
    private fun ScrollChromeState.overscroll(availableY: Float) {
        nestedScrollConnection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, availableY),
            source = NestedScrollSource.UserInput,
        )
    }

    @Test
    fun `starts expanded`() {
        assertTrue(state().expanded)
    }

    @Test
    fun `a scroll shorter than the threshold does not collapse`() {
        val chrome = state()
        chrome.scroll(-99f)
        assertTrue(chrome.expanded)
    }

    @Test
    fun `sustained downward travel past the threshold collapses`() {
        val chrome = state()
        repeat(10) { chrome.scroll(-10f) }
        assertFalse(chrome.expanded)
    }

    @Test
    fun `sustained upward travel expands again`() {
        val chrome = state()
        repeat(10) { chrome.scroll(-10f) }
        assertFalse(chrome.expanded)

        repeat(10) { chrome.scroll(10f) }
        assertTrue(chrome.expanded)
    }

    /**
     * Why the accumulator resets on a reversal rather than netting off: a finger that
     * wobbles must not be able to bank travel in one direction and spend it in the other,
     * which is what makes a naive running total flap during a fling.
     */
    @Test
    fun `a wobble cannot accumulate its way past the threshold`() {
        val chrome = state()
        repeat(40) {
            chrome.scroll(-40f)
            chrome.scroll(40f)
        }
        assertTrue(chrome.expanded)
    }

    @Test
    fun `reversing direction discards travel already banked`() {
        val chrome = state()
        chrome.scroll(-90f) // most of the way to collapsing
        chrome.scroll(10f) // a reversal: the 90 is discarded, not netted to 80
        chrome.scroll(-90f) // so this alone must still not be enough
        assertTrue(chrome.expanded)
    }

    @Test
    fun `an overscroll at the end of a list leaves the chrome alone`() {
        val chrome = state()
        // A long pull with nothing consumed: the list had nowhere left to go.
        repeat(10) { chrome.overscroll(-100f) }
        assertTrue(chrome.expanded)
    }

    @Test
    fun `expand overrides travel accumulated toward a collapse`() {
        val chrome = state()
        repeat(10) { chrome.scroll(-10f) }
        assertFalse(chrome.expanded)

        chrome.expand()
        assertTrue(chrome.expanded)

        // The accumulator was reset too, so a sub-threshold scroll cannot re-collapse.
        chrome.scroll(-99f)
        assertTrue(chrome.expanded)
    }

    @Test
    fun `crossing the threshold restarts the count for the next crossing`() {
        val chrome = state()
        chrome.scroll(-100f)
        assertFalse(chrome.expanded)

        // Half a threshold back up must not be enough to re-expand.
        chrome.scroll(50f)
        assertFalse(chrome.expanded)

        chrome.scroll(50f)
        assertTrue(chrome.expanded)
    }
}
