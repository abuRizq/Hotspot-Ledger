package com.hotspotledger.app.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.times
import com.hotspotledger.app.data.formatAmount
import com.hotspotledger.app.data.isoToDmy
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.MoneyToneDefaults
import com.hotspotledger.app.ui.theme.TabularFigures

/**
 * Forces left-to-right inside the right-to-left app.
 *
 * Numbers, dates, phone numbers and percentages are read left-to-right even in Arabic
 * text; without this a figure like "1,240" renders with its sign and grouping in the
 * wrong place. This is the one escape hatch from the global RTL direction.
 */
@Composable
fun LtrText(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

/**
 * The money renderer. Every currency figure in the app goes through here, so formatting,
 * direction, tabular alignment and the accessible reading are decided in exactly one place.
 *
 * A figure is **one indivisible token**. Three things enforce that, and all three exist
 * because a negative amount is the case that breaks a naive implementation:
 *
 * - The glyph is joined to its digits by a non-breaking space. An ordinary space is a legal
 *   line-break opportunity, so as soon as a minus sign made the string wide enough, the
 *   layout took it and left «₪» stranded on a line of its own above the number.
 * - The whole run is wrapped in a directional isolate. This is a right-to-left app, and the
 *   bidi algorithm classifies a leading "-" as neutral: with the digits resolving
 *   left-to-right and the paragraph resolving right-to-left, the minus is free to migrate to
 *   the far side of the number it negates. Isolating the run pins it where it was written.
 * - It never wraps and never breaks mid-number; instead it shrinks to fit. Clipping is the
 *   wrong failure mode for a ledger, because a truncated figure is still a readable number —
 *   just the wrong one.
 *
 * @param signed prefix an explicit "+"/"-". Off by default: most rows carry their sign in
 *   their tone and label instead, and a bare "-" next to an already-negative figure reads
 *   as a double negative.
 * @param color overrides [tone] outright. For the handful of figures whose colour is
 *   decided by the surface rather than by the money — a value banded on a tinted row, or a
 *   figure on the ink hero, where the ambient money set is the wrong ground.
 * @param autoSize how far the figure may shrink before it would overflow. Defaults to
 *   [shrinkToFit]; pass `null` to forbid shrinking and accept clipping instead.
 */
@Composable
fun AmountText(
    amount: Double,
    currency: String,
    modifier: Modifier = Modifier,
    tone: MoneyTone = MoneyTone.Neutral,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    signed: Boolean = false,
    fontWeight: FontWeight? = null,
    color: Color? = null,
    autoSize: TextAutoSize? = shrinkToFit(style),
) {
    Text(
        text = amountDisplay(amount, currency, signed),
        style = style.merge(TabularFigures),
        color = color ?: MoneyToneDefaults.content(tone, amount),
        fontWeight = fontWeight,
        autoSize = autoSize,
        maxLines = 1,
        softWrap = false,
        // TalkBack reads the figure once, as a unit, rather than announcing the currency
        // glyph and each digit group separately. It gets the plain string: the non-breaking
        // space and the isolate marks are typesetting, not something to pronounce.
        modifier = modifier.clearAndSetSemantics {
            contentDescription = amountSpoken(amount, currency, signed)
        },
    )
}

private fun signPrefix(amount: Double, signed: Boolean): String = when {
    !signed -> ""
    amount > 0 -> "+"
    else -> "" // formatAmount already emits "-" for negatives
}

/**
 * The exact glyphs a currency figure is drawn from: an LTR-isolated run whose currency
 * symbol is bound to its digits.
 *
 * Split out from the composable so these rules are checkable without a device. They are
 * built from invisible characters, and the bug they fix only appears at a particular width,
 * which makes them exactly the sort of thing that silently regresses.
 */
internal fun amountDisplay(amount: Double, currency: String, signed: Boolean = false): String =
    "$LTR_ISOLATE${signPrefix(amount, signed)}$currency$NBSP${formatAmount(amount)}$POP_ISOLATE"

/** The same figure as [amountDisplay], spelled for a screen reader rather than a line box. */
internal fun amountSpoken(amount: Double, currency: String, signed: Boolean = false): String =
    "${signPrefix(amount, signed)}$currency ${formatAmount(amount)}"

/** Binds the currency glyph to its digits so a line break can never fall between them. */
private const val NBSP = '\u00A0'

/**
 * Unicode directional isolates — the same job as the design system's
 * `.hl-figure { direction: ltr; unicode-bidi: isolate }`.
 *
 * Preferred over flipping `LocalLayoutDirection` for the subtree, which would also flip how
 * the figure aligns inside any box wider than itself.
 */
private const val LTR_ISOLATE = '\u2066'
private const val POP_ISOLATE = '\u2069'

/** A figure may lose this much of its size before it is allowed to overflow. */
private const val MinShrinkRatio = 0.7f

/**
 * Lets a figure step down in size rather than be cut off in a container too narrow for it —
 * a third-width stat tile, or the hero balance once a minus sign and a millions separator
 * have both been added.
 *
 * Line height is deliberately left at the style's own value, so a figure that shrinks does
 * not change the height of the row it sits in.
 */
fun shrinkToFit(style: TextStyle): TextAutoSize? {
    val max = style.fontSize
    if (max == TextUnit.Unspecified) return null
    return TextAutoSize.StepBased(minFontSize = max * MinShrinkRatio, maxFontSize = max)
}

/** A date, rendered `dd/mm/yyyy` and pinned left-to-right. */
@Composable
fun DateText(
    isoDate: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    LtrText {
        Text(
            text = isoToDmy(isoDate),
            style = style.merge(TabularFigures),
            color = color,
            modifier = modifier,
        )
    }
}

/** A percentage, e.g. "12%". Left-to-right, tabular. */
@Composable
fun PercentText(
    pct: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    LtrText {
        Text(
            text = "${formatPct(pct)}%",
            style = style.merge(TabularFigures),
            color = color,
            modifier = modifier,
        )
    }
}

/** Drops a trailing ".0" so whole percentages read "12%" rather than "12.0%". */
fun formatPct(pct: Double): String =
    if (pct == pct.toLong().toDouble()) pct.toLong().toString() else pct.toString()

/** Plain left-to-right text — phone numbers, quantities, IDs. */
@Composable
fun MonoText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    LtrText {
        Text(text = text, style = style.merge(TabularFigures), color = color, modifier = modifier)
    }
}
