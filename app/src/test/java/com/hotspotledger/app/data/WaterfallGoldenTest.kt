package com.hotspotledger.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The golden master guarding the profit waterfall.
 *
 * Extracting the waterfall into a period-aware core means editing the code that decides what
 * partners are paid. Every figure below was derived by hand from [WaterfallFixture] — see the
 * worked arithmetic in its KDoc — so this is an independent oracle rather than a snapshot of
 * whatever the code happened to produce.
 *
 * **If a test here fails after a refactor, the refactor changed money. Do not update the
 * expected value to match; find out why the number moved.**
 */
class WaterfallGoldenTest {

    private val state = WaterfallFixture.compute()

    @Test
    fun `revenue and provider cost`() {
        assertEquals(WaterfallFixture.TOTAL_REVENUE, state.totalRevenue, EPS)
        assertEquals(WaterfallFixture.PROVIDER_COST, state.totalProviderCost, EPS)
        assertEquals(WaterfallFixture.BASE_PROFIT, state.baseProfit, EPS)
    }

    @Test
    fun `the per-package reseller override is applied, not the reseller default`() {
        // t4 resells 20 of p1 to r2. r2's default is 20%, but the override says 25%.
        // At the default the amount would be 160; at the override it is 150.
        val t4 = state.allTx.first { it.id == "t4" }
        assertEquals(150.0, t4.amount, EPS)
    }

    @Test
    fun `a return is negative revenue`() {
        assertEquals(-45.0, state.allTx.first { it.id == "t6" }.amount, EPS)
    }

    @Test
    fun `expense buckets split by the legacy category column`() {
        assertEquals(WaterfallFixture.NETWORK_EXPENSE, state.networkExpenseTotal, EPS)
        assertEquals(WaterfallFixture.PERSONAL_EXPENSE, state.personalExpenseTotal, EPS)
    }

    @Test
    fun `partner share counts only active partners`() {
        assertEquals(WaterfallFixture.PARTNER_SHARE, state.partnerShareTotal, EPS)
        // pa2 holds 50% but is inactive, so it contributes nothing and is not in the pct total.
        assertEquals(10.0, state.partnerPctTotal, EPS)
        assertEquals(0.0, state.partnerRows.first { it.id == "pa2" }.earned, EPS)
        assertEquals(36.5, state.partnerRows.first { it.id == "pa1" }.earned, EPS)
    }

    @Test
    fun `the waterfall lands on the expected balance`() {
        assertEquals(WaterfallFixture.NETWORK_PROFIT, state.networkProfit, EPS)
        assertEquals(WaterfallFixture.OVERALL_BALANCE, state.overallBalance, EPS)
    }

    @Test
    fun `the breakdown steps carry the same numbers as the state fields`() {
        // The P&L report renders these ten steps, so they must agree with the scalars.
        val amounts = state.breakdown.map { it.amount }
        assertEquals(10, amounts.size)
        assertEquals(WaterfallFixture.TOTAL_REVENUE, amounts[0], EPS)
        assertEquals(WaterfallFixture.PROVIDER_COST, amounts[1], EPS)
        assertEquals(WaterfallFixture.BASE_PROFIT, amounts[2], EPS)
        assertEquals(WaterfallFixture.PARTNER_SHARE, amounts[3], EPS)
        assertEquals(WaterfallFixture.NETWORK_EXPENSE, amounts[4], EPS)
        assertEquals(WaterfallFixture.NETWORK_PROFIT, amounts[5], EPS)
        assertEquals(WaterfallFixture.PERSONAL_EXPENSE, amounts[6], EPS)
        assertEquals(WaterfallFixture.PURCHASE_TOTAL, amounts[7], EPS)
        assertEquals(WaterfallFixture.ASSET_SALE_TOTAL, amounts[8], EPS)
        assertEquals(WaterfallFixture.OVERALL_BALANCE, amounts[9], EPS)
    }

    @Test
    fun `monthRevenue counts only the current month`() {
        // Everything but the return sits in the current month, so this must exceed all-time
        // revenue rather than equal it.
        assertEquals(WaterfallFixture.MONTH_REVENUE, state.monthRevenue, EPS)
    }

    @Test
    fun `package inventory is all-time received minus distributed`() {
        assertEquals(WaterfallFixture.RECEIVED_QTY, state.totalReceivedQty)
        assertEquals(WaterfallFixture.DISTRIBUTED_QTY, state.totalDistQty)

        val p1 = state.pkgRows.first { it.id == "p1" }
        assertEquals(100, p1.received)
        assertEquals(55, p1.distributed) // 40 + 20 - 5
        assertEquals(45, p1.remaining)

        val p2 = state.pkgRows.first { it.id == "p2" }
        assertEquals(50, p2.received)
        assertEquals(10, p2.distributed)
        assertEquals(40, p2.remaining)
    }

    @Test
    fun `debt balances net increases against settlements per counterparty`() {
        assertEquals(300.0, state.totalOwedToUs, EPS) // 500 raised - 200 settled
        assertEquals(400.0, state.totalOwedByUs, EPS)
    }

    @Test
    fun `asset value reflects remaining quantity`() {
        // 2 bought for 200 (100 each), 1 sold, so 1 x 100 remains on the books.
        assertEquals(100.0, state.assetsTotal, EPS)
        assertEquals(WaterfallFixture.ASSET_SALE_TOTAL, state.assetSaleTotal, EPS)
    }

    private companion object {
        const val EPS = 0.0001
    }
}
