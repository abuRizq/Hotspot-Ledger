package com.hotspotledger.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Executable spec for the register's two rules that are easy to get wrong and invisible when
 * wrong: the sign convention, and the totality of the sort order.
 */
class RegisterTest {

    // --- sign convention ---------------------------------------------------

    @Test
    fun `expenses are negative and asset sales positive`() {
        val state = emptyLedgerState(
            expenseRows = listOf(expenseRow("e1", "2026-08-11", 340.0)),
            assetSaleRows = listOf(
                AssetSaleRow("sa1", "as1", "راوتر", "2026-08-09", "9/8/2026", 1, 300.0, "مشتري", null),
            ),
        )

        val bySource = buildRegister(state).associateBy { it.source }

        assertEquals(-340.0, bySource.getValue(TxSource.EXPENSE).amount, 0.001)
        assertEquals(300.0, bySource.getValue(TxSource.ASSET_SALE).amount, 0.001)
    }

    @Test
    fun `a card return is already negative and must not be negated twice`() {
        // computeLedgerState stores `return` as a negative amount. Re-signing it here would
        // flip a refund into revenue -- the exact bug the sign convention note warns about.
        val state = emptyLedgerState(
            allTx = listOf(
                cardTxRow("t1", "2026-08-12", "resell", 1200.0),
                cardTxRow("t2", "2026-08-12", "return", -200.0),
                cardTxRow("t3", "2026-08-12", "receive", 150.0),
            ),
        )

        val byId = buildRegister(state).associateBy { it.sourceId }

        assertEquals(1200.0, byId.getValue("t1").amount, 0.001)
        assertEquals(-200.0, byId.getValue("t2").amount, 0.001)
        // `receive` is a provider cost the card screen shows unsigned, so it gains a sign here.
        assertEquals(-150.0, byId.getValue("t3").amount, 0.001)
    }

    @Test
    fun `debt direction follows the same in-out rule as the statement screen`() {
        val state = emptyLedgerState(
            rawDebts = listOf(
                debtEntity("d1", "2026-08-12", "to_us", "increase", 500.0),
                debtEntity("d2", "2026-08-12", "to_us", "settle", 500.0),
                debtEntity("d3", "2026-08-12", "by_us", "increase", 700.0),
                debtEntity("d4", "2026-08-12", "by_us", "settle", 700.0),
            ),
        )

        val byId = buildRegister(state).associateBy { it.sourceId }

        assertEquals("lending out is money leaving", -500.0, byId.getValue("d1").amount, 0.001)
        assertEquals("being repaid is money arriving", 500.0, byId.getValue("d2").amount, 0.001)
        assertEquals("borrowing is money arriving", 700.0, byId.getValue("d3").amount, 0.001)
        assertEquals("repaying is money leaving", -700.0, byId.getValue("d4").amount, 0.001)
    }

    @Test
    fun `totals split inflow from outflow and net them`() {
        val rows = buildRegister(
            emptyLedgerState(
                expenseRows = listOf(expenseRow("e1", "2026-08-11", 340.0)),
                bankRows = listOf(bankRow("b1", "2026-08-10", 900.0, isOut = false)),
            ),
        )

        val result = applyQuery(rows, RegisterQuery())

        assertEquals(900.0, result.inTotal, 0.001)
        assertEquals(340.0, result.outTotal, 0.001)
        assertEquals(560.0, result.net, 0.001)
        assertEquals(2, result.count)
    }

    // --- ordering ----------------------------------------------------------

    @Test
    fun `same-day rows keep a total order under every sort`() {
        // All four share a date and an amount, so only the tiebreak chain can separate them.
        val rows = (1..4).map {
            RegisterRow(
                source = TxSource.EXPENSE, sourceId = "e$it", date = "2026-08-12",
                createdAt = 0L, title = "x", counterparty = "", categoryId = null,
                categoryLabel = "", amount = 100.0, color = AmountColor.DANGER, searchBlob = "x",
            )
        }

        RegisterSort.entries.forEach { sort ->
            val once = applyQuery(rows, RegisterQuery(sort = sort)).rows.map { it.key }
            val again = applyQuery(rows.reversed(), RegisterQuery(sort = sort)).rows.map { it.key }
            assertEquals("$sort is not stable against input order", once, again)
        }
    }

    @Test
    fun `createdAt orders rows recorded on the same day`() {
        val rows = listOf(
            RegisterRow(TxSource.EXPENSE, "early", "2026-08-12", 1_000L, "a", "", null, "", -1.0, AmountColor.DANGER, "a"),
            RegisterRow(TxSource.EXPENSE, "late", "2026-08-12", 9_000L, "b", "", null, "", -1.0, AmountColor.DANGER, "b"),
        )

        assertEquals(
            listOf("late", "early"),
            applyQuery(rows, RegisterQuery(sort = RegisterSort.DateDesc)).rows.map { it.sourceId },
        )
        assertEquals(
            listOf("early", "late"),
            applyQuery(rows, RegisterQuery(sort = RegisterSort.DateAsc)).rows.map { it.sourceId },
        )
    }

    // --- filtering ---------------------------------------------------------

    @Test
    fun `ThisMonth reproduces what the old month toggle returned`() {
        val thisMonth = "${currentMonthPrefix()}-05"
        val state = emptyLedgerState(
            allTx = listOf(
                cardTxRow("t1", thisMonth, "resell", 100.0),
                cardTxRow("t2", "2020-01-15", "resell", 100.0),
            ),
        )
        // The predicate LedgerState.txForFilter(true) uses.
        val legacy = state.allTx.filter { it.date.startsWith(currentMonthPrefix()) }.map { it.id }

        val filtered = applyQuery(
            buildRegister(state),
            RegisterQuery(dateRange = DateRange.ThisMonth),
        ).rows.map { it.sourceId }

        assertEquals(legacy, filtered)
    }

    @Test
    fun `source filter narrows to the chosen tables`() {
        val rows = buildRegister(
            emptyLedgerState(
                allTx = listOf(cardTxRow("t1", "2026-08-12", "resell", 100.0)),
                expenseRows = listOf(expenseRow("e1", "2026-08-12", 50.0)),
                bankRows = listOf(bankRow("b1", "2026-08-12", 20.0, isOut = true)),
            ),
        )

        val result = applyQuery(rows, RegisterQuery(sources = setOf(TxSource.EXPENSE, TxSource.BANK)))

        assertEquals(setOf(TxSource.EXPENSE, TxSource.BANK), result.rows.map { it.source }.toSet())
        assertEquals(2, result.count)
    }

    @Test
    fun `an empty source set means all sources, not none`() {
        val rows = buildRegister(
            emptyLedgerState(expenseRows = listOf(expenseRow("e1", "2026-08-12", 50.0))),
        )
        assertEquals(1, applyQuery(rows, RegisterQuery(sources = emptySet())).count)
    }

    // --- search ------------------------------------------------------------

    @Test
    fun `search folds Arabic orthography`() {
        val state = emptyLedgerState(
            expenseRows = listOf(expenseRow("e1", "2026-08-12", 10.0, counterparty = "أحمد")),
        )
        val rows = buildRegister(state)

        listOf("أحمد", "احمد", "أحــمد").forEach { term ->
            assertEquals(
                "searching '$term' should find أحمد",
                1,
                applyQuery(rows, RegisterQuery(search = term)).count,
            )
        }
        assertEquals(0, applyQuery(rows, RegisterQuery(search = "سعيد")).count)
    }

    @Test
    fun `normalizeArabic strips harakat and folds alef forms`() {
        assertEquals(normalizeArabic("احمد"), normalizeArabic("أَحْمَد"))
        assertEquals(normalizeArabic("مدرسه"), normalizeArabic("مدرسة"))
        assertEquals(normalizeArabic("علي"), normalizeArabic("علی".replace('ی', 'ى')))
    }

    @Test
    fun `search matches the description as well as the counterparty`() {
        val rows = buildRegister(
            emptyLedgerState(
                expenseRows = listOf(expenseRow("e1", "2026-08-12", 10.0, desc = "فاتورة كهرباء")),
            ),
        )
        assertEquals(1, applyQuery(rows, RegisterQuery(search = "كهرباء")).count)
    }

    // --- query state -------------------------------------------------------

    @Test
    fun `hasActiveFilters distinguishes a default query from a filtered one`() {
        assertTrue(!RegisterQuery().hasActiveFilters)
        assertTrue(RegisterQuery(search = "x").hasActiveFilters)
        assertTrue(RegisterQuery(dateRange = DateRange.ThisMonth).hasActiveFilters)
        assertTrue(RegisterQuery(sources = setOf(TxSource.BANK)).hasActiveFilters)
        // Sorting is not filtering -- changing it must not offer to "clear filters".
        assertTrue(!RegisterQuery(sort = RegisterSort.AmountAsc).hasActiveFilters)
    }

    @Test
    fun `hasFacetFilters is everything the filter panel owns, and not the search term`() {
        // The panel and the search box collapse independently, so each control has to know
        // whether its own filters are on. A search term showing up here would light the
        // filter button for a filter it does not hold.
        assertTrue(!RegisterQuery(search = "x").hasFacetFilters)
        assertTrue(RegisterQuery(sources = setOf(TxSource.BANK)).hasFacetFilters)
        assertTrue(RegisterQuery(dateRange = DateRange.ThisMonth).hasFacetFilters)
        assertTrue(RegisterQuery(counterparties = setOf("أبو خالد")).hasFacetFilters)
        assertTrue(RegisterQuery(amountMin = 100.0).hasFacetFilters)
    }

    @Test
    fun `only the sources with an edit form report as editable`() {
        // The register offers "edit" on a row exactly when this is true. It used to offer it
        // on every row, and on half of them the action did nothing at all.
        val editable = TxSource.entries.filter { it.isEditable }.toSet()

        assertEquals(setOf(TxSource.EXPENSE, TxSource.PURCHASE, TxSource.DEBT), editable)
    }
}
