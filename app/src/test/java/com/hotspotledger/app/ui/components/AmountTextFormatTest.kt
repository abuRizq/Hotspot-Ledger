package com.hotspotledger.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A currency figure is one indivisible token, and everything that makes it so is an
 * invisible character. That combination regresses silently — the symptom only appears at a
 * width where the string happens not to fit — so the rules are pinned here.
 *
 * The bug these were written for: a negative balance rendered the currency symbol on one
 * line and the digits on the next.
 */
class AmountTextFormatTest {

    private val nbsp = '\u00A0'
    private val lri = '\u2066'
    private val pdi = '\u2069'
    private val shekel = "₪"

    @Test
    fun `currency symbol is bound to its digits by a non-breaking space`() {
        val text = amountDisplay(128_400.0, shekel)
        assertTrue("expected a non-breaking space", text.contains("$shekel$nbsp"))
    }

    /**
     * The regression itself: an ordinary space is a line-break opportunity, and it was the
     * extra width of the minus sign that made the layout take it.
     */
    @Test
    fun `a negative figure contains no break opportunity`() {
        val text = amountDisplay(-128_400.0, shekel)
        assertFalse("a plain space would let the figure split across lines", text.contains(' '))
        assertFalse(text.contains('\t'))
        assertFalse(text.contains('\n'))
    }

    @Test
    fun `positive figures contain no break opportunity either`() {
        assertFalse(amountDisplay(128_400.0, shekel).contains(' '))
        assertFalse(amountDisplay(0.0, shekel).contains(' '))
    }

    @Test
    fun `the run is wrapped in a directional isolate`() {
        val text = amountDisplay(-128_400.0, shekel)
        assertEquals(lri, text.first())
        assertEquals(pdi, text.last())
    }

    /**
     * Inside the isolate the minus must sit immediately before the digits. Without it the
     * bidi algorithm is free to resolve a leading neutral against the right-to-left
     * paragraph and move the sign to the far end of the number it negates.
     */
    @Test
    fun `the minus sign stays immediately before the digits`() {
        val text = amountDisplay(-128_400.0, shekel)
        assertEquals("$lri$shekel$nbsp-128,400$pdi", text)
    }

    @Test
    fun `the currency symbol leads the figure`() {
        assertEquals("$lri$shekel${nbsp}128,400$pdi", amountDisplay(128_400.0, shekel))
    }

    @Test
    fun `signed positives take an explicit plus before the symbol`() {
        assertEquals("$lri+$shekel${nbsp}480$pdi", amountDisplay(480.0, shekel, signed = true))
    }

    @Test
    fun `signed negatives do not gain a second sign`() {
        val text = amountDisplay(-480.0, shekel, signed = true)
        assertEquals("$lri$shekel$nbsp-480$pdi", text)
        assertEquals(1, text.count { it == '-' })
    }

    @Test
    fun `a multi word currency code still cannot split`() {
        // The currency is a user setting and need not be a single glyph.
        assertFalse(amountDisplay(-1_500.0, "USD").contains(' '))
    }

    @Test
    fun `the spoken form is plain text with an ordinary space`() {
        val spoken = amountSpoken(-128_400.0, shekel)
        assertEquals("$shekel -128,400", spoken)
        assertFalse("screen readers should not receive typesetting marks", spoken.contains(nbsp))
        assertFalse(spoken.contains(lri))
        assertFalse(spoken.contains(pdi))
    }

    @Test
    fun `display and spoken forms carry the same digits`() {
        for (amount in listOf(-9_600.0, -1.0, 0.0, 1.0, 128_400.0, 12_845_300.0)) {
            val display = amountDisplay(amount, shekel).filter { it.isDigit() || it == '-' }
            val spoken = amountSpoken(amount, shekel).filter { it.isDigit() || it == '-' }
            assertEquals("mismatch at $amount", spoken, display)
        }
    }
}
