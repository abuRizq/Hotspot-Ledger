package com.hotspotledger.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.hotspotledger.app.data.AmountColor

/**
 * Material 3 has no colour role for "money came in" versus "money went out", so the
 * ledger's semantics ride alongside the scheme as an extended set rather than being
 * forced onto `primary`/`error`.
 *
 * Each tone is a triple — a foreground for text on the page, plus a container/on-container
 * pair for chips and tiles — so a tone can be used anywhere without hand-picking colours.
 * Every pair is chosen to clear 4.5:1 against its background in both themes.
 *
 * The hues are the design system's money signals rather than Material derivations: `moss`
 * for revenue in, `clay` for cost out, `slate` for movement with no direction (stock
 * received, bank rows), graphite `ink` for balances that carry none, and `brass` — the only
 * surviving use of that ramp — for warnings. The brand plum is deliberately absent: it means
 * "this is an action", never "this is money".
 */
@Immutable
data class MoneyToneColors(
    val content: Color,
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class MoneyColors(
    /** Revenue, sales, money owed to us, settlements received. */
    val revenue: MoneyToneColors,
    /** Expenses, purchases, provider cost, money we owe. */
    val cost: MoneyToneColors,
    /** Informational movements — stock received from the provider. */
    val info: MoneyToneColors,
    /** Balances and counts that carry no directional meaning. */
    val neutral: MoneyToneColors,
    /** Warnings — partner percentages over 100, negative stock. */
    val warning: MoneyToneColors,
)

private val LightMoneyColors = MoneyColors(
    // moss — revenue, money in
    revenue = MoneyToneColors(
        content = Color(0xFF2E7D52),
        container = Color(0xFFE2EFE7),
        onContainer = Color(0xFF1F5B3C),
    ),
    // clay — cost, money out
    cost = MoneyToneColors(
        content = Color(0xFFB5453C),
        container = Color(0xFFF8E5E2),
        onContainer = Color(0xFF8E332C),
    ),
    // slate — informational, non-directional movement
    info = MoneyToneColors(
        content = Color(0xFF3E6C8F),
        container = Color(0xFFE4EDF3),
        onContainer = Color(0xFF2C5573),
    ),
    // ink over paper — a balance that carries no direction
    neutral = MoneyToneColors(
        content = Color(0xFF52585F),
        container = Color(0xFFEEEBE5),
        onContainer = Color(0xFF14161A),
    ),
    // brass — the ramp's only surviving job
    warning = MoneyToneColors(
        content = Color(0xFF9C7027),
        container = Color(0xFFF4ECDB),
        onContainer = Color(0xFF7F5B1D),
    ),
)

private val DarkMoneyColors = MoneyColors(
    revenue = MoneyToneColors(
        content = Color(0xFF79C39A),
        container = Color(0xFF16311F),
        onContainer = Color(0xFFA9DCC0),
    ),
    cost = MoneyToneColors(
        content = Color(0xFFE79A92),
        container = Color(0xFF3A1A17),
        onContainer = Color(0xFFF2BDB7),
    ),
    info = MoneyToneColors(
        content = Color(0xFF8FB9D6),
        container = Color(0xFF14293A),
        onContainer = Color(0xFFB8D5E8),
    ),
    neutral = MoneyToneColors(
        content = Color(0xFFA8AEB6),
        container = Color(0xFF20242A),
        onContainer = Color(0xFFE2E2E6),
    ),
    warning = MoneyToneColors(
        content = Color(0xFFD9B271),
        container = Color(0xFF2B2415),
        onContainer = Color(0xFFE8CD9C),
    ),
)

fun moneyColors(dark: Boolean): MoneyColors = if (dark) DarkMoneyColors else LightMoneyColors

val LocalMoneyColors = staticCompositionLocalOf { LightMoneyColors }

/**
 * The semantic tone of a figure. `Auto` defers to the sign of the amount, which is what
 * most list rows want: the register stores signed amounts, so positive reads as revenue.
 */
enum class MoneyTone {
    Revenue, Cost, Info, Neutral, Warning, Accent, Auto,

    /**
     * Take the colour of whatever this sits in.
     *
     * For figures on a full-bleed ink panel, where the surrounding surface — not the
     * direction of the money — decides the colour. Directional figures on such a panel
     * still use [Revenue] or [Cost]; those tones are read from the *dark* set, because an
     * ink panel is a dark ground no matter which theme the device is in.
     */
    Inherit,
}

/**
 * The single translation point from the data layer's [AmountColor] to the palette.
 * Keeping it in one place is why the old UI's `toColor` was worth preserving.
 */
fun AmountColor.toTone(): MoneyTone = when (this) {
    AmountColor.SUCCESS -> MoneyTone.Revenue
    AmountColor.DANGER -> MoneyTone.Cost
    AmountColor.INFO -> MoneyTone.Info
    AmountColor.NEUTRAL -> MoneyTone.Neutral
    AmountColor.ACCENT -> MoneyTone.Accent
}

object MoneyToneDefaults {
    /** Foreground colour for a tone. [amount] resolves [MoneyTone.Auto]. */
    @Composable
    @ReadOnlyComposable
    fun content(tone: MoneyTone, amount: Double = 0.0): Color {
        val m = LocalMoneyColors.current
        return when (tone) {
            MoneyTone.Revenue -> m.revenue.content
            MoneyTone.Cost -> m.cost.content
            MoneyTone.Info -> m.info.content
            MoneyTone.Neutral -> m.neutral.content
            MoneyTone.Warning -> m.warning.content
            // Not `colorScheme.primary`: plum-500 as lettering on paper is 3.6:1 and fails
            // as small text. Brand *text* is always the darker step.
            MoneyTone.Accent -> LocalLedgerAccents.current.brandText
            MoneyTone.Inherit -> LocalContentColor.current
            MoneyTone.Auto -> if (amount < 0) m.cost.content else m.revenue.content
        }
    }

    @Composable
    @ReadOnlyComposable
    fun colors(tone: MoneyTone, amount: Double = 0.0): MoneyToneColors {
        val m = LocalMoneyColors.current
        val scheme = androidx.compose.material3.MaterialTheme.colorScheme
        return when (tone) {
            MoneyTone.Revenue -> m.revenue
            MoneyTone.Cost -> m.cost
            MoneyTone.Info -> m.info
            MoneyTone.Neutral -> m.neutral
            MoneyTone.Warning -> m.warning
            MoneyTone.Accent -> MoneyToneColors(
                content = LocalLedgerAccents.current.brandText,
                container = scheme.primaryContainer,
                onContainer = scheme.onPrimaryContainer,
            )
            MoneyTone.Inherit -> LocalContentColor.current.let {
                MoneyToneColors(content = it, container = Color.Transparent, onContainer = it)
            }
            MoneyTone.Auto -> if (amount < 0) m.cost else m.revenue
        }
    }
}
