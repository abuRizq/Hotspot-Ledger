package com.hotspotledger.app.data

import com.hotspotledger.app.data.report.ReportPeriod
import com.hotspotledger.app.data.report.aggregateWaterfall
import com.hotspotledger.app.data.report.computeCardTx
import com.hotspotledger.app.data.report.resellPctFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The period-aware core: what the all-time path could never express.
 *
 * The golden master in `WaterfallGoldenTest` proves the extraction did not change the all-time
 * numbers. These prove the new capability actually scopes.
 */
class LedgerMathTest {

    private val f = WaterfallFixture

    private fun cards(period: ReportPeriod) =
        computeCardTx(f.cardTx, f.packages, f.resellers, f.overrides, period)

    // --- period boundaries -------------------------------------------------

    @Test
    fun `bounds are inclusive at both ends`() {
        // t3 is dated cm-05 and t5 cm-07. A range of exactly those two days must hold both.
        val ids = cards(ReportPeriod("${f.cm}-05", "${f.cm}-07")).rows.map { it.id }.toSet()
        assertTrue("cm-05 should be included at the lower bound", "t3" in ids)
        assertTrue("cm-07 should be included at the upper bound", "t5" in ids)
        assertTrue("cm-03 is a day below the range", "t2" !in ids)
    }

    @Test
    fun `a day outside either edge is excluded`() {
        val ids = cards(ReportPeriod("${f.cm}-06", "${f.cm}-06")).rows.map { it.id }.toSet()
        assertEquals(setOf("t4"), ids)
    }

    @Test
    fun `AllTime keeps rows whose date is malformed`() {
        // A restored backup can carry anything. All-time totals must still show every row, so
        // AllTime short-circuits rather than relying on string bounds.
        val broken = f.cardTx + f.cardTx.first().copy(id = "tX", date = "not-a-date")
        val all = computeCardTx(broken, f.packages, f.resellers, f.overrides, ReportPeriod.AllTime)
        assertTrue("tX" in all.rows.map { it.id })

        // A real range legitimately excludes it — there is no sensible date to place it on.
        val ranged = computeCardTx(broken, f.packages, f.resellers, f.overrides, ReportPeriod.month(f.cm))
        assertTrue("tX" !in ranged.rows.map { it.id })
    }

    // --- scoped aggregation ------------------------------------------------

    @Test
    fun `this month excludes the previous month's return`() {
        val month = cards(ReportPeriod.month(f.cm)).aggregate
        // 360 + 150 + 200, with the -45 return sitting in the previous month.
        assertEquals(WaterfallFixture.MONTH_REVENUE, month.totalRevenue, EPS)

        val allTime = cards(ReportPeriod.AllTime).aggregate
        assertEquals(WaterfallFixture.TOTAL_REVENUE, allTime.totalRevenue, EPS)
    }

    @Test
    fun `the per-package override still applies inside a narrow period`() {
        // The formula must not depend on how wide the window is: t4 alone is still 150, not the
        // 160 that r2's default 20% would give.
        val justT4 = cards(ReportPeriod("${f.cm}-06", "${f.cm}-06"))
        assertEquals(150.0, justT4.aggregate.totalRevenue, EPS)
        assertEquals(150.0, justT4.rows.single().amount, EPS)
    }

    @Test
    fun `a period with no card activity yields zeroes, not nulls`() {
        val empty = cards(ReportPeriod("1999-01-01", "1999-12-31")).aggregate
        assertEquals(0.0, empty.totalRevenue, EPS)
        assertEquals(0.0, empty.totalProviderCost, EPS)
        assertEquals(0.0, empty.baseProfit, EPS)
        assertEquals(0, empty.totalReceivedQty)
    }

    // --- the waterfall, scoped --------------------------------------------

    @Test
    fun `the all-time waterfall matches the live state exactly`() {
        val w = aggregateWaterfall(
            card = cards(ReportPeriod.AllTime).aggregate,
            partners = f.partners,
            partnerNetworks = emptyList(),
            networks = f.networks,
            expenses = f.expenses,
            purchases = f.purchases,
            assetSales = f.assetSales,
            period = ReportPeriod.AllTime,
        )
        val live = f.compute()

        assertEquals(live.totalRevenue, w.totalRevenue, EPS)
        assertEquals(live.baseProfit, w.baseProfit, EPS)
        assertEquals(live.partnerShareTotal, w.partnerShareTotal, EPS)
        assertEquals(live.networkProfit, w.networkProfit, EPS)
        assertEquals(live.overallBalance, w.overallBalance, EPS)
    }

    @Test
    fun `expenses and purchases are scoped by the same period as revenue`() {
        // A window holding the network expense (cm-04) but not the personal one (cm-09).
        val w = aggregateWaterfall(
            card = cards(ReportPeriod("${f.cm}-01", "${f.cm}-05")).aggregate,
            partners = f.partners,
            partnerNetworks = emptyList(),
            networks = f.networks,
            expenses = f.expenses,
            purchases = f.purchases,
            assetSales = f.assetSales,
            period = ReportPeriod("${f.cm}-01", "${f.cm}-05"),
        )
        assertEquals(100.0, w.networkExpenseTotal, EPS)
        assertEquals(0.0, w.personalExpenseTotal, EPS)
        assertEquals(0.0, w.purchaseTotal, EPS) // cm-08, outside
        assertEquals(0.0, w.assetSaleTotal, EPS) // cm-10, outside
    }

    @Test
    fun `partner share follows the scoped base, not the all-time one`() {
        val period = ReportPeriod.month(f.cm)
        val w = aggregateWaterfall(
            card = cards(period).aggregate,
            partners = f.partners,
            partnerNetworks = emptyList(),
            networks = f.networks,
            expenses = f.expenses,
            purchases = f.purchases,
            assetSales = f.assetSales,
            period = period,
        )
        // Month base profit = 710 revenue - 300 provider cost = 410; pa1 takes 10%.
        assertEquals(410.0, w.baseProfit, EPS)
        assertEquals(41.0, w.partnerShareTotal, EPS)
        // ...and that differs from the all-time 36.5, which is the whole point.
        assertTrue(w.partnerShareTotal != WaterfallFixture.PARTNER_SHARE)
    }

    // --- the commission lookup adapter ------------------------------------

    @Test
    fun `the list-based lookup agrees with what the reader computes`() {
        // addCardTx snapshots the commission through this adapter; if it disagreed with the
        // reader, a credit sale's debt would not match the revenue it recorded.
        assertEquals(25.0, resellPctFor(f.resellers, f.overrides, "r2", "p1"), EPS)
        assertEquals(20.0, resellPctFor(f.resellers, f.overrides, "r2", "p2"), EPS) // no override
        assertEquals(10.0, resellPctFor(f.resellers, f.overrides, "r1", "p1"), EPS)
        assertEquals(0.0, resellPctFor(f.resellers, f.overrides, "unknown", "p1"), EPS)
    }

    private companion object {
        const val EPS = 0.0001
    }
}
