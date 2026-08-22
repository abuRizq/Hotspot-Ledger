package com.hotspotledger.app.ui.i18n

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.HandCoins
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Tag
import com.hotspotledger.app.R
import com.hotspotledger.app.data.DateRange
import com.hotspotledger.app.data.DayLabel
import com.hotspotledger.app.data.RegisterSort
import com.hotspotledger.app.data.StatementSource
import com.hotspotledger.app.data.TxSource

/**
 * Display names for the domain enums.
 *
 * `data/` carries its own `TxSource.label` / `RegisterSort.label` extension properties with
 * Arabic strings baked in. Those are covered by the golden-master tests and are deliberately
 * left alone -- this file gives the UI a resource-backed name for the same values, so the
 * presentation layer stops depending on literals that live in the data layer.
 *
 * If the two ever disagree, this one wins for anything the user sees.
 */

@get:StringRes
val TxSource.labelRes: Int
    get() = when (this) {
        TxSource.CARD -> R.string.source_card
        TxSource.EXPENSE -> R.string.source_expense
        TxSource.PURCHASE -> R.string.source_purchase
        TxSource.ASSET_SALE -> R.string.source_asset_sale
        TxSource.DEBT -> R.string.source_debt
        TxSource.BANK -> R.string.source_bank
    }

@Composable
fun TxSource.label(): String = stringResource(labelRes)

@get:StringRes
val RegisterSort.labelRes: Int
    get() = when (this) {
        RegisterSort.DateDesc -> R.string.sort_date_desc
        RegisterSort.DateAsc -> R.string.sort_date_asc
        RegisterSort.AmountDesc -> R.string.sort_amount_desc
        RegisterSort.AmountAsc -> R.string.sort_amount_asc
        RegisterSort.CounterpartyAsc -> R.string.sort_counterparty
        RegisterSort.CategoryAsc -> R.string.sort_category
    }

@Composable
fun RegisterSort.label(): String = stringResource(labelRes)

@get:StringRes
val StatementSource.labelRes: Int
    get() = when (this) {
        StatementSource.EXPENSE -> R.string.source_expense
        StatementSource.PURCHASE -> R.string.source_purchase
        StatementSource.DEBT -> R.string.source_debt
        StatementSource.BANK -> R.string.source_bank
        StatementSource.ASSET_SALE -> R.string.source_asset_sale
    }

@Composable
fun StatementSource.label(): String = stringResource(labelRes)

/**
 * The glyph that goes in front of a register row.
 *
 * The register merges seven tables into one column, so the row's own words no longer say
 * which ledger it came from — «كهرباء الموقع» and «تسليم لموزع» read alike at a glance. The
 * icon restores that, which is why it is keyed on the source rather than on the amount.
 *
 * Card rows are the exception: they are the one source that runs both ways, so stock
 * arriving from the provider is an `inbox` and stock leaving to a reseller is `send`.
 */
fun registerRowIcon(source: TxSource, amount: Double): ImageVector = when (source) {
    TxSource.EXPENSE -> Lucide.Receipt
    TxSource.PURCHASE -> Lucide.Package
    TxSource.DEBT -> Lucide.HandCoins
    TxSource.BANK -> Lucide.Landmark
    TxSource.ASSET_SALE -> Lucide.Tag
    TxSource.CARD -> if (amount < 0) Lucide.Inbox else Lucide.Send
}

/**
 * Spells a day heading.
 *
 * The calendar decision is made in `data/` — see [DayLabel] — because it is arithmetic, and
 * only the wording is done here, because only this layer has the strings.
 */
@Composable
fun DayLabel.title(): String = when (this) {
    DayLabel.Today -> stringResource(R.string.day_today)
    DayLabel.Yesterday -> stringResource(R.string.day_yesterday)
    // The array is written Monday-first to match java.time's numbering, so the index that
    // [DayLabel.Weekday] carries can be used directly.
    is DayLabel.Weekday -> stringResource(
        R.string.day_weekday_date,
        stringArrayResource(R.array.weekday_names)[mondayIndex],
        dmy,
    )
    is DayLabel.Raw -> text
}

/** The preset ranges offered in the activity filter, in display order. */
val presetDateRanges: List<DateRange> = listOf(
    DateRange.AllTime,
    DateRange.ThisMonth,
    DateRange.LastMonth,
    DateRange.ThisYear,
)

@Composable
fun DateRange.label(): String = when (this) {
    DateRange.AllTime -> stringResource(R.string.period_all_time)
    DateRange.ThisMonth -> stringResource(R.string.period_this_month)
    DateRange.LastMonth -> stringResource(R.string.period_last_month)
    DateRange.ThisYear -> stringResource(R.string.period_this_year)
    is DateRange.Custom -> stringResource(R.string.period_custom)
}

/** Card-transaction verbs. Stored as plain strings on the entity, not an enum. */
@Composable
fun cardTxTypeLabel(type: String): String = when (type) {
    "receive" -> stringResource(R.string.tx_receive)
    "resell" -> stringResource(R.string.tx_resell)
    "direct" -> stringResource(R.string.tx_direct)
    "return" -> stringResource(R.string.tx_return)
    else -> type
}

/**
 * The glyph that goes with each card-transaction verb.
 *
 * Lives beside [cardTxTypeLabel] because it answers the same question about the same
 * stringly-typed field: stock arriving is an `inbox`, stock going out to a reseller is
 * `send`, a direct sale is the `credit-card`, and a return comes back down and to the left.
 */
fun cardTxIcon(type: String): ImageVector = when (type) {
    "receive" -> Lucide.Inbox
    "resell" -> Lucide.Send
    "direct" -> Lucide.CreditCard
    "return" -> Lucide.ArrowDownLeft
    else -> Lucide.ArrowLeftRight
}

/** Partner profit-basis keys, as stored on `PartnerEntity.profitBasis`. */
@Composable
fun profitBasisLabel(basis: String): String = when (basis) {
    "gross" -> stringResource(R.string.basis_gross)
    "post_provider" -> stringResource(R.string.basis_post_provider)
    "post_distributor" -> stringResource(R.string.basis_post_distributor)
    "post_expenses" -> stringResource(R.string.basis_post_expenses)
    "full" -> stringResource(R.string.basis_full)
    else -> basis
}

@Composable
fun paymentMethodKindLabel(kind: String): String = when (kind) {
    "cash" -> stringResource(R.string.method_cash)
    else -> stringResource(R.string.method_electronic)
}
