package com.hotspotledger.app.data

/**
 * A small but complete ledger whose every figure can be worked out by hand.
 *
 * This is the input to the golden-master test that guards the extraction of the profit
 * waterfall into a period-aware core. The numbers below are chosen so each stage of the
 * waterfall lands on a distinct, round value — if two stages shared a value, a test could pass
 * while the two were transposed.
 *
 * ## Worked expectations (all-time)
 *
 * ```
 * provider cost   receive p1 100 x 10 x 20%        200
 *                 receive p2  50 x 20 x 10%        100   = 300
 *
 * revenue         resell p1 40 @ r1 10%   400 - 40  360
 *                 resell p1 20 @ r2 25%   200 - 50  150   (per-package override)
 *                 direct p2 10            10 x 20   200
 *                 return p1  5 @ r1 10%  -(50 - 5)  -45   = 665
 *
 * gross revenue   400 + 200 + 200 - 50                    = 750
 * base profit     665 - 300                               = 365
 * partner share   pa1 10% of 365 (pa2 inactive)           = 36.5
 * network profit  365 - 36.5 - 100                        = 228.5
 * overall balance 228.5 - 30 - 200 + 80                   = 78.5
 * ```
 *
 * Dates straddle the month boundary on purpose: everything sits in the current month except the
 * return, so `monthRevenue` (710) differs from all-time revenue (665) and the two cannot be
 * confused. Using [currentMonthPrefix] rather than fixed dates keeps that deterministic
 * whenever the suite happens to run.
 */
object WaterfallFixture {

    val cm: String get() = currentMonthPrefix()
    val pm: String get() = previousMonthPrefix()

    // --- expected values, derived by hand above -----------------------------
    const val PROVIDER_COST = 300.0
    const val TOTAL_REVENUE = 665.0
    const val GROSS_REVENUE = 750.0
    const val BASE_PROFIT = 365.0
    const val NETWORK_EXPENSE = 100.0
    const val PERSONAL_EXPENSE = 30.0
    const val PURCHASE_TOTAL = 200.0
    const val ASSET_SALE_TOTAL = 80.0
    const val PARTNER_SHARE = 36.5
    const val NETWORK_PROFIT = 228.5
    const val OVERALL_BALANCE = 78.5
    const val MONTH_REVENUE = 710.0 // current-month rows only: 360 + 150 + 200

    const val RECEIVED_QTY = 150
    const val DISTRIBUTED_QTY = 65 // 40 + 20 + 10 - 5

    val networks = listOf(
        NetworkEntity("n1", "شبكة أ"),
        NetworkEntity("n2", "شبكة ب"),
    )

    val packages = listOf(
        PackageEntity("p1", "بطاقة يومية", price = 10.0, providerPct = 20.0, networkId = "n1"),
        PackageEntity("p2", "بطاقة أسبوعية", price = 20.0, providerPct = 10.0, networkId = "n2"),
    )

    val resellers = listOf(
        ResellerEntity("r1", "أبو خالد", "", pct = 10.0),
        ResellerEntity("r2", "أم يوسف", "", pct = 20.0),
    )

    /** r2 gets 25% on p1 rather than their default 20% — the formula that must not drift. */
    val overrides = listOf(ResellerOverrideEntity("r2", "p1", 25.0))

    val partners = listOf(
        PartnerEntity("pa1", "سامر", pct = 10.0, active = true, networkScope = "all", profitBasis = "post_distributor"),
        PartnerEntity("pa2", "ياسمين", pct = 50.0, active = false, networkScope = "all", profitBasis = "post_distributor"),
    )

    val methods = listOf(PaymentMethodEntity("m1", "نقدي", "cash"))

    val cardTx: List<CardTransactionEntity>
        get() = listOf(
            card("t1", "$cm-02", "receive", "p1", 100, null),
            card("t2", "$cm-03", "receive", "p2", 50, null),
            card("t3", "$cm-05", "resell", "p1", 40, "r1"),
            card("t4", "$cm-06", "resell", "p1", 20, "r2"),
            card("t5", "$cm-07", "direct", "p2", 10, null),
            // Previous month, so it lands outside monthRevenue but inside all-time revenue.
            card("t6", "$pm-20", "return", "p1", 5, "r1"),
        )

    val expenses: List<ExpenseEntity>
        get() = listOf(
            ExpenseEntity("e1", "$cm-04", "network", "كهرباء", 100.0, "شركة الكهرباء", "m1", 0, 0, CATEGORY_NETWORK),
            ExpenseEntity("e2", "$cm-09", "personal", "قهوة", 30.0, "", null, 0, 0, CATEGORY_PERSONAL),
        )

    val purchases: List<PurchaseEntity>
        get() = listOf(
            PurchaseEntity("u1", "$cm-08", "مورد", "راوتر", 200.0, "m1", null, 0, 0, null),
        )

    /**
     * Two routers bought for 200 (so 100 each, as `addPurchase` derives it), one already sold.
     *
     * The quantity here is 1, not 2: `sellAsset` decrements the stored asset when a sale is
     * recorded, so an asset row of 2 alongside a sale of 1 is a state the app cannot produce.
     */
    val assets: List<AssetEntity>
        get() = listOf(
            AssetEntity("as1", "راوتر", "معدات", "$cm-08", qty = 1, price = 100.0, purchaseId = "u1", vendor = "مورد"),
        )

    val assetSales: List<AssetSaleEntity>
        get() = listOf(
            AssetSaleEntity("sa1", "as1", "$cm-10", qty = 1, salePrice = 80.0, buyer = "مشتري", methodId = "m1"),
        )

    val debts: List<DebtEntity>
        get() = listOf(
            DebtEntity("d1", "$cm-05", "to_us", "increase", "أبو خالد", 500.0, null, "", 0, 0),
            DebtEntity("d2", "$cm-11", "to_us", "settle", "أبو خالد", 200.0, "m1", "", 0, 0),
            DebtEntity("d3", "$pm-15", "by_us", "increase", "مورد", 400.0, null, "", 0, 0),
        )

    val categories = listOf(
        CategoryEntity(CATEGORY_NETWORK, "مصاريف الشبكة", "expense", "network", null, 0, false),
        CategoryEntity(CATEGORY_PERSONAL, "مصاريف شخصية", "expense", "personal", null, 1, false),
    )

    val settings = SettingsEntity(0, "₪")

    private fun card(id: String, date: String, type: String, pkg: String, qty: Int, reseller: String?) =
        CardTransactionEntity(
            id = id, date = date, type = type, packageId = pkg, qty = qty,
            resellerId = reseller, note = "", methodId = null, linkedDebtId = null,
            createdAt = isoDateToEpochMillis(date), updatedAt = isoDateToEpochMillis(date),
        )

    /** Runs the fixture through the live computation exactly as the app does. */
    fun compute(): LedgerState = computeLedgerState(
        packages = packages,
        resellers = resellers,
        overrides = overrides,
        partners = partners,
        partnerNetworks = emptyList(),
        networks = networks,
        methods = methods,
        accounts = emptyList(),
        cardTx = cardTx,
        expenses = expenses,
        purchases = purchases,
        assets = assets,
        assetSales = assetSales,
        debts = debts,
        bankTx = emptyList(),
        categories = categories,
        settings = settings,
    )
}
