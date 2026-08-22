package com.hotspotledger.app.data

/**
 * The unified transaction register: every money movement in the ledger, in one queryable list.
 *
 * The app stores money movements in seven tables surfaced as seven separate tabs, which makes a
 * question like "everything involving أبو خالد last month, largest first" unanswerable. This
 * file flattens them into a single row type that can be sorted, filtered and searched together.
 *
 * ## Sign convention
 *
 * [RegisterRow.amount] is **signed** — positive is money in, negative is money out — and the UI
 * renders the sign from the value. This differs from the per-tab screens, which store a
 * magnitude and prepend a literal `"-"` (see `MoneyScreens.kt`). Mixing the two conventions
 * double-negates, so a row's amount is signed exactly once, here.
 */

enum class TxSource { CARD, EXPENSE, PURCHASE, ASSET_SALE, DEBT, BANK }

val TxSource.label: String
    get() = when (this) {
        TxSource.CARD -> "بطاقات"
        TxSource.EXPENSE -> "مصاريف"
        TxSource.PURCHASE -> "مشتريات"
        TxSource.ASSET_SALE -> "بيع أصول"
        TxSource.DEBT -> "ديون"
        TxSource.BANK -> "بنك"
    }

/**
 * Whether a row of this source can be reopened in a form.
 *
 * Half the register is not editable, and the screen has to know that *before* it offers the
 * action: a row that shows an edit affordance which then does nothing is worse than one
 * that never offered it. Card transactions have no update path in the repository (create
 * and delete only), bank rows are imported rather than authored here, and an asset sale is
 * recorded by the sell flow, which has no edit counterpart.
 *
 * Kept in step with the navigation graph's `toEditRequest`, which maps the editable sources
 * to the sheet that owns each one.
 */
val TxSource.isEditable: Boolean
    get() = when (this) {
        TxSource.EXPENSE, TxSource.PURCHASE, TxSource.DEBT -> true
        TxSource.CARD, TxSource.BANK, TxSource.ASSET_SALE -> false
    }

data class RegisterRow(
    val source: TxSource,
    val sourceId: String,
    val date: String,
    /** Epoch millis; the tiebreak that makes ordering total for same-day rows. */
    val createdAt: Long,
    val title: String,
    val counterparty: String,
    val categoryId: String?,
    val categoryLabel: String,
    /** Signed: positive in, negative out. See the sign convention note above. */
    val amount: Double,
    val color: AmountColor,
    /** Pre-normalised haystack for search, built once per row rather than per keystroke. */
    val searchBlob: String,
) {
    /** Stable across sources, unlike [sourceId], which is only unique within its own table. */
    val key: String get() = "$source:$sourceId"
}

enum class RegisterSort { DateDesc, DateAsc, AmountDesc, AmountAsc, CounterpartyAsc, CategoryAsc }

val RegisterSort.label: String
    get() = when (this) {
        RegisterSort.DateDesc -> "الأحدث أولاً"
        RegisterSort.DateAsc -> "الأقدم أولاً"
        RegisterSort.AmountDesc -> "المبلغ: الأعلى أولاً"
        RegisterSort.AmountAsc -> "المبلغ: الأدنى أولاً"
        RegisterSort.CounterpartyAsc -> "الطرف (أ-ي)"
        RegisterSort.CategoryAsc -> "التصنيف (أ-ي)"
    }

sealed interface DateRange {
    data object AllTime : DateRange
    data object ThisMonth : DateRange
    data object LastMonth : DateRange
    data object ThisYear : DateRange
    data class Custom(val from: String, val to: String) : DateRange
}

data class RegisterQuery(
    /** Empty means every source — an explicit "all" avoids a filter that silently matches nothing. */
    val sources: Set<TxSource> = emptySet(),
    val search: String = "",
    val dateRange: DateRange = DateRange.AllTime,
    val categoryIds: Set<String> = emptySet(),
    val counterparties: Set<String> = emptySet(),
    val amountMin: Double? = null,
    val amountMax: Double? = null,
    val sort: RegisterSort = RegisterSort.DateDesc,
) {
    /** Drives the "clear filters" affordance and the empty-state wording. */
    val hasActiveFilters: Boolean
        get() = search.isNotBlank() || hasFacetFilters

    /**
     * Everything the filter panel owns — that is, every filter except the search term.
     *
     * Both the panel and the search box are collapsed by default, so when either is shut
     * the list can be narrowed with nothing on screen saying so. The control that reopens
     * each one is therefore the only place its being active can be shown, and this is what
     * marks the filter one. Search is excluded because it has its own button, and because
     * closing that panel clears the term rather than hiding it.
     */
    val hasFacetFilters: Boolean
        get() = sources.isNotEmpty() || dateRange != DateRange.AllTime || hasAdvancedFilters

    /**
     * The filters that live behind the sheet rather than on the screen's own chip rows.
     *
     * Split out from [hasActiveFilters] because sources and period are chips whose selected
     * state already says whether they are on. These four have no visible representation once
     * the sheet closes, so the control that reopens it is the only place their being active
     * can be shown — which is the whole reason the distinction exists.
     */
    val hasAdvancedFilters: Boolean
        get() = categoryIds.isNotEmpty() || counterparties.isNotEmpty() ||
            amountMin != null || amountMax != null
}

data class RegisterResult(
    val rows: List<RegisterRow>,
    val inTotal: Double,
    val outTotal: Double,
) {
    val count: Int get() = rows.size
    val net: Double get() = inTotal - outTotal
}

// ---------------------------------------------------------------------------
// Building
// ---------------------------------------------------------------------------

/**
 * Flattens the computed ledger into register rows.
 *
 * Amounts are taken from the projections [LedgerState] has already computed rather than
 * recalculated from entities. That matters most for card transactions: their value depends on
 * the reseller's per-package commission override, and `computeLedgerState` is the one place
 * that resolves it. Recomputing it here would be a second implementation of a formula the code
 * already warns must not drift.
 */
fun buildRegister(state: LedgerState): List<RegisterRow> {
    val rows = ArrayList<RegisterRow>(
        state.allTx.size + state.expenseRows.size + state.purchaseRows.size +
            state.assetSaleRows.size + state.rawDebts.size + state.bankRows.size,
    )
    val createdAt = state.createdAtIndex()
    val categoryById = state.categories.associateBy { it.id }

    state.allTx.forEach { t ->
        // `resell` and `direct` are already positive and `return` already negative; only
        // `receive` needs a sign, being a provider cost the card screen shows unsigned.
        val signed = if (t.type == "receive") -t.amount else t.amount
        rows += RegisterRow(
            source = TxSource.CARD,
            sourceId = t.id,
            date = t.date,
            createdAt = createdAt[t.id] ?: isoDateToEpochMillis(t.date),
            title = t.label,
            counterparty = t.counterpart,
            categoryId = null,
            categoryLabel = t.packageName,
            amount = signed,
            color = t.color,
            searchBlob = searchBlob(t.label, t.counterpart, t.packageName, t.note),
        )
    }

    state.expenseRows.forEach { e ->
        rows += RegisterRow(
            source = TxSource.EXPENSE,
            sourceId = e.id,
            date = e.date,
            createdAt = createdAt[e.id] ?: isoDateToEpochMillis(e.date),
            title = e.desc,
            counterparty = e.counterparty,
            categoryId = e.categoryId,
            categoryLabel = e.categoryLabel,
            amount = -e.amount,
            color = AmountColor.DANGER,
            searchBlob = searchBlob(e.desc, e.counterparty, e.categoryLabel),
        )
    }

    val purchaseCategory = state.rawPurchases.associate { it.id to it.categoryId }
    state.purchaseRows.forEach { u ->
        val catId = purchaseCategory[u.id]
        rows += RegisterRow(
            source = TxSource.PURCHASE,
            sourceId = u.id,
            date = u.date,
            createdAt = createdAt[u.id] ?: isoDateToEpochMillis(u.date),
            title = u.desc,
            counterparty = u.vendor,
            categoryId = catId,
            categoryLabel = catId?.let { categoryById[it]?.name }.orEmpty(),
            amount = -u.amount,
            color = AmountColor.DANGER,
            searchBlob = searchBlob(u.desc, u.vendor),
        )
    }

    state.assetSaleRows.forEach { sale ->
        rows += RegisterRow(
            source = TxSource.ASSET_SALE,
            sourceId = sale.id,
            date = sale.date,
            createdAt = createdAt[sale.id] ?: isoDateToEpochMillis(sale.date),
            title = "بيع: ${sale.assetName}",
            counterparty = sale.buyer,
            categoryId = null,
            categoryLabel = "",
            amount = sale.salePrice,
            color = AmountColor.SUCCESS,
            searchBlob = searchBlob(sale.assetName, sale.buyer),
        )
    }

    state.rawDebts.forEach { d ->
        // The same in/out rule LedgerState.statementFor applies, kept identical on purpose:
        // taking on a debt brings money in, settling one sends money out, and vice versa.
        val inFlow = (d.direction == "to_us" && d.action == "settle") ||
            (d.direction == "by_us" && d.action == "increase")
        rows += RegisterRow(
            source = TxSource.DEBT,
            sourceId = d.id,
            date = d.date,
            createdAt = if (d.createdAt != 0L) d.createdAt else isoDateToEpochMillis(d.date),
            title = if (d.action == "increase") "دين جديد" else "تسوية دين",
            counterparty = d.counterparty,
            categoryId = null,
            categoryLabel = if (d.direction == "to_us") "مستحق لنا" else "مستحق علينا",
            amount = if (inFlow) d.amount else -d.amount,
            color = if (inFlow) AmountColor.SUCCESS else AmountColor.DANGER,
            searchBlob = searchBlob(d.counterparty, d.note),
        )
    }

    // bankRows is already free of rows flagged as duplicate imports.
    state.bankRows.forEach { b ->
        rows += RegisterRow(
            source = TxSource.BANK,
            sourceId = b.id,
            date = b.date,
            createdAt = createdAt[b.id] ?: isoDateToEpochMillis(b.date),
            title = b.desc,
            counterparty = b.counterparty,
            categoryId = null,
            categoryLabel = "",
            amount = if (b.isOut) -b.amount else b.amount,
            color = if (b.isOut) AmountColor.DANGER else AmountColor.SUCCESS,
            searchBlob = searchBlob(b.desc, b.counterparty),
        )
    }

    return rows
}

/** id -> createdAt across the entity lists, so rows can order within a day. */
private fun LedgerState.createdAtIndex(): Map<String, Long> {
    val index = HashMap<String, Long>()
    rawCardTx.forEach { index[it.id] = it.createdAt }
    rawExpenses.forEach { index[it.id] = it.createdAt }
    rawPurchases.forEach { index[it.id] = it.createdAt }
    rawAssetSales.forEach { index[it.id] = it.createdAt }
    rawBank.forEach { index[it.id] = it.createdAt }
    return index
}

// ---------------------------------------------------------------------------
// Querying
// ---------------------------------------------------------------------------

/** Filters then sorts. Separate from [buildRegister] so typing in the search box re-filters without rebuilding. */
fun applyQuery(rows: List<RegisterRow>, query: RegisterQuery): RegisterResult {
    val needle = normalizeArabic(query.search.trim())
    val bounds = query.dateRange.bounds()

    val filtered = rows.filter { row ->
        (query.sources.isEmpty() || row.source in query.sources) &&
            (bounds == null || (row.date >= bounds.first && row.date <= bounds.second)) &&
            (query.categoryIds.isEmpty() || row.categoryId in query.categoryIds) &&
            (query.counterparties.isEmpty() || row.counterparty in query.counterparties) &&
            (query.amountMin == null || row.amount >= query.amountMin) &&
            (query.amountMax == null || row.amount <= query.amountMax) &&
            (needle.isEmpty() || row.searchBlob.contains(needle))
    }

    var inTotal = 0.0
    var outTotal = 0.0
    filtered.forEach { if (it.amount >= 0) inTotal += it.amount else outTotal -= it.amount }

    return RegisterResult(filtered.sortedWith(query.sort.comparator()), inTotal, outTotal)
}

/**
 * Every comparator ends in the same tiebreak chain, so the order is *total*: no two rows ever
 * compare equal, and the list cannot reshuffle between recompositions.
 */
private fun RegisterSort.comparator(): Comparator<RegisterRow> = when (this) {
    RegisterSort.DateDesc ->
        compareByDescending<RegisterRow> { it.date }.thenByDescending { it.createdAt }.thenBy { it.sourceId }
    RegisterSort.DateAsc ->
        compareBy<RegisterRow> { it.date }.thenBy { it.createdAt }.thenBy { it.sourceId }
    RegisterSort.AmountDesc ->
        compareByDescending<RegisterRow> { it.amount }.thenLatest()
    RegisterSort.AmountAsc ->
        compareBy<RegisterRow> { it.amount }.thenLatest()
    RegisterSort.CounterpartyAsc ->
        compareBy<RegisterRow> { normalizeArabic(it.counterparty) }.thenLatest()
    RegisterSort.CategoryAsc ->
        compareBy<RegisterRow> { normalizeArabic(it.categoryLabel) }.thenLatest()
}

/** Newest first within a group, then id — the tiebreak for the non-date sorts. */
private fun Comparator<RegisterRow>.thenLatest(): Comparator<RegisterRow> =
    thenByDescending { it.createdAt }.thenBy { it.sourceId }

/** Inclusive `yyyy-MM-dd` bounds, or null for [DateRange.AllTime]. String comparison is valid for ISO dates. */
private fun DateRange.bounds(): Pair<String, String>? = when (this) {
    DateRange.AllTime -> null
    DateRange.ThisMonth -> currentMonthPrefix().let { "$it-01" to "$it-31" }
    DateRange.LastMonth -> previousMonthPrefix().let { "$it-01" to "$it-31" }
    DateRange.ThisYear -> todayIso().substring(0, 4).let { "$it-01-01" to "$it-12-31" }
    is DateRange.Custom -> from to to
}

private fun searchBlob(vararg parts: String): String =
    normalizeArabic(parts.filter { it.isNotBlank() }.joinToString(" "))

/**
 * Folds the orthographic variation that makes Arabic search frustrating: harakat and tatweel
 * are dropped, the hamza-carrying alef forms collapse to bare alef, ta marbuta to ha, and alef
 * maqsura to ya. Without this, searching "احمد" fails to find "أحمد".
 */
internal fun normalizeArabic(input: String): String {
    val sb = StringBuilder(input.length)
    input.forEach { ch ->
        when {
            ch in 'ً'..'ْ' -> Unit // harakat
            ch == 'ـ' -> Unit // tatweel
            ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> sb.append('ا')
            ch == 'ة' -> sb.append('ه')
            ch == 'ى' -> sb.append('ي')
            else -> sb.append(ch)
        }
    }
    return sb.toString().lowercase()
}
