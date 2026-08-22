package com.hotspotledger.app.data.report

import com.hotspotledger.app.data.AmountColor
import com.hotspotledger.app.data.AssetSaleEntity
import com.hotspotledger.app.data.BreakdownStep
import com.hotspotledger.app.data.CardTransactionEntity
import com.hotspotledger.app.data.CardTxRow
import com.hotspotledger.app.data.ExpenseEntity
import com.hotspotledger.app.data.NetworkEntity
import com.hotspotledger.app.data.PackageEntity
import com.hotspotledger.app.data.PartnerEntity
import com.hotspotledger.app.data.PartnerNetworkEntity
import com.hotspotledger.app.data.PartnerRow
import com.hotspotledger.app.data.PurchaseEntity
import com.hotspotledger.app.data.ResellerEntity
import com.hotspotledger.app.data.ResellerOverrideEntity
import com.hotspotledger.app.data.isoToDmy

/**
 * The profit waterfall, as a period-aware core.
 *
 * Every figure the app reports — the live all-time state and any dated report — comes through
 * here. That is the whole point: card-transaction revenue depends on each reseller's
 * per-package commission override, and a second implementation of that formula in SQL or in a
 * separate report engine would be a second version of the number the business runs on.
 * `computeLedgerState` calls these with [ReportPeriod.AllTime]; reports call them with a range.
 *
 * Amounts here are gross magnitudes in the ledger's own convention (costs positive, a return
 * negative), matching what `LedgerState` has always exposed. The register's signed convention
 * is applied downstream in `Register.kt`, not here.
 */

/** An inclusive `yyyy-MM-dd` range. ISO dates compare correctly as strings. */
data class ReportPeriod(val from: String, val to: String) {

    private val isAllTime: Boolean get() = from == ALL_FROM && to == ALL_TO

    /**
     * [ReportPeriod.AllTime] short-circuits rather than relying on its bounds.
     *
     * A row whose date is malformed -- possible via a restored backup -- would fall outside
     * even the widest string range and silently vanish from the all-time totals. The live
     * ledger must show every row it holds, so "all time" means all rows, not all valid dates.
     */
    fun contains(date: String): Boolean = isAllTime || (date >= from && date <= to)

    companion object {
        private const val ALL_FROM = "0000-01-01"
        private const val ALL_TO = "9999-12-31"

        val AllTime = ReportPeriod(ALL_FROM, ALL_TO)

        /** [prefix] is `yyyy-MM`. Day 31 is a safe upper bound for every month under string comparison. */
        fun month(prefix: String) = ReportPeriod("$prefix-01", "$prefix-31")

        fun year(year: String) = ReportPeriod("$year-01-01", "$year-12-31")
    }
}

/** Card-transaction totals for one period. */
data class CardAggregate(
    val totalRevenue: Double,
    val totalProviderCost: Double,
    val grossRevenueTotal: Double,
    val revenueByNetwork: Map<String?, Double>,
    val costByNetwork: Map<String?, Double>,
    val grossRevenueByNetwork: Map<String?, Double>,
    val receivedQtyByPackage: Map<String, Int>,
    val distributedQtyByPackage: Map<String, Int>,
    val totalReceivedQty: Int,
    val totalDistQty: Int,
) {
    val baseProfit: Double get() = totalRevenue - totalProviderCost
}

/**
 * Display rows and totals from a single pass.
 *
 * They are returned together deliberately: computing the rows in one place and the totals in
 * another is exactly how the override formula would come to be written twice.
 */
data class CardTxComputation(val rows: List<CardTxRow>, val aggregate: CardAggregate)

/** The ten stages of the waterfall, scoped to a period. */
data class Waterfall(
    val totalRevenue: Double,
    val totalProviderCost: Double,
    val baseProfit: Double,
    val partnerRows: List<PartnerRow>,
    val partnerPctTotal: Double,
    val partnerShareTotal: Double,
    val networkExpenseTotal: Double,
    val personalExpenseTotal: Double,
    val purchaseTotal: Double,
    val assetSaleTotal: Double,
    val networkProfit: Double,
    val overallBalance: Double,
)

/**
 * Resolves the commission a reseller earns on a package: their per-package override if one
 * exists, otherwise their default rate.
 */
private fun resellPct(
    overrideByKey: Map<Pair<String, String>, ResellerOverrideEntity>,
    resellerById: Map<String, ResellerEntity>,
    resellerId: String,
    packageId: String,
): Double = overrideByKey[resellerId to packageId]?.pct ?: (resellerById[resellerId]?.pct ?: 0.0)

/**
 * The same rule, for write paths that hold the raw tables rather than lookups.
 *
 * A thin adapter on purpose: `addCardTx` snapshots the commission when it records a linked
 * debt, and that snapshot has to agree with what the reader later computes.
 */
fun resellPctFor(
    resellers: List<ResellerEntity>,
    overrides: List<ResellerOverrideEntity>,
    resellerId: String,
    packageId: String,
): Double = resellPct(
    overrideByKey = overrides.associateBy { it.resellerId to it.packageId },
    resellerById = resellers.associateBy { it.id },
    resellerId = resellerId,
    packageId = packageId,
)

/** Revenue on a resell: the nominal value less the reseller's cut. */
internal fun resellAmountOf(pkg: PackageEntity?, qty: Int, pct: Double): Double {
    val nominal = qty * (pkg?.price ?: 0.0)
    return nominal - nominal * pct / 100.0
}

/**
 * Walks the card transactions falling inside [period], producing display rows and totals.
 *
 * Rows come out newest-first, matching what the Cards and register screens have always shown.
 */
fun computeCardTx(
    cardTx: List<CardTransactionEntity>,
    packages: List<PackageEntity>,
    resellers: List<ResellerEntity>,
    overrides: List<ResellerOverrideEntity>,
    period: ReportPeriod,
): CardTxComputation {
    val pkgById = packages.associateBy { it.id }
    val resById = resellers.associateBy { it.id }
    val overrideByKey = overrides.associateBy { it.resellerId to it.packageId }

    var totalProviderCost = 0.0
    var totalRevenue = 0.0
    var grossRevenueTotal = 0.0
    var totalReceivedQty = 0
    var totalDistQty = 0
    val revenueByNetwork = HashMap<String?, Double>()
    val costByNetwork = HashMap<String?, Double>()
    val grossRevenueByNetwork = HashMap<String?, Double>()
    val receivedQtyByPackage = HashMap<String, Int>()
    val distributedQtyByPackage = HashMap<String, Int>()

    val rows = cardTx.filter { period.contains(it.date) }.map { t ->
        val pkg = pkgById[t.packageId]
        val pkgPrice = pkg?.price ?: 0.0
        val netId = pkg?.networkId
        var amount = 0.0
        var label = ""
        var counterpart = ""
        var color = AmountColor.NEUTRAL
        when (t.type) {
            "receive" -> {
                amount = t.qty * pkgPrice * ((pkg?.providerPct ?: 0.0) / 100.0)
                totalProviderCost += amount
                costByNetwork[netId] = (costByNetwork[netId] ?: 0.0) + amount
                receivedQtyByPackage[t.packageId] = (receivedQtyByPackage[t.packageId] ?: 0) + t.qty
                totalReceivedQty += t.qty
                label = "استلام من المزود"
                color = AmountColor.INFO
            }
            "resell" -> {
                val pct = t.resellerId?.let { resellPct(overrideByKey, resById, it, t.packageId) } ?: 0.0
                amount = resellAmountOf(pkg, t.qty, pct)
                totalRevenue += amount
                revenueByNetwork[netId] = (revenueByNetwork[netId] ?: 0.0) + amount
                val nominal = t.qty * pkgPrice
                grossRevenueTotal += nominal
                grossRevenueByNetwork[netId] = (grossRevenueByNetwork[netId] ?: 0.0) + nominal
                distributedQtyByPackage[t.packageId] = (distributedQtyByPackage[t.packageId] ?: 0) + t.qty
                totalDistQty += t.qty
                label = "تسليم لموزع"
                counterpart = t.resellerId?.let { resById[it]?.name } ?: ""
                color = AmountColor.SUCCESS
            }
            "return" -> {
                val pct = t.resellerId?.let { resellPct(overrideByKey, resById, it, t.packageId) } ?: 0.0
                amount = -resellAmountOf(pkg, t.qty, pct)
                totalRevenue += amount
                revenueByNetwork[netId] = (revenueByNetwork[netId] ?: 0.0) + amount
                val nominal = -(t.qty * pkgPrice)
                grossRevenueTotal += nominal
                grossRevenueByNetwork[netId] = (grossRevenueByNetwork[netId] ?: 0.0) + nominal
                distributedQtyByPackage[t.packageId] = (distributedQtyByPackage[t.packageId] ?: 0) - t.qty
                totalDistQty -= t.qty
                label = "إرجاع من موزع"
                counterpart = t.resellerId?.let { resById[it]?.name } ?: ""
                color = AmountColor.DANGER
            }
            else -> { // direct
                amount = t.qty * pkgPrice
                totalRevenue += amount
                revenueByNetwork[netId] = (revenueByNetwork[netId] ?: 0.0) + amount
                grossRevenueTotal += amount
                grossRevenueByNetwork[netId] = (grossRevenueByNetwork[netId] ?: 0.0) + amount
                distributedQtyByPackage[t.packageId] = (distributedQtyByPackage[t.packageId] ?: 0) + t.qty
                totalDistQty += t.qty
                label = "بيع مباشر"
                color = AmountColor.SUCCESS
            }
        }
        CardTxRow(
            id = t.id, date = t.date, dmy = isoToDmy(t.date), type = t.type,
            packageId = t.packageId, packageName = pkg?.name ?: "", qty = t.qty,
            resellerId = t.resellerId, note = t.note, label = label, counterpart = counterpart,
            amount = amount, color = color, methodId = t.methodId,
        )
    }.sortedByDescending { it.date }

    return CardTxComputation(
        rows = rows,
        aggregate = CardAggregate(
            totalRevenue = totalRevenue,
            totalProviderCost = totalProviderCost,
            grossRevenueTotal = grossRevenueTotal,
            revenueByNetwork = revenueByNetwork,
            costByNetwork = costByNetwork,
            grossRevenueByNetwork = grossRevenueByNetwork,
            receivedQtyByPackage = receivedQtyByPackage,
            distributedQtyByPackage = distributedQtyByPackage,
            totalReceivedQty = totalReceivedQty,
            totalDistQty = totalDistQty,
        ),
    )
}

/**
 * Runs the waterfall from card totals down to the closing balance for [period].
 *
 * Expenses, purchases and asset sales are filtered here rather than by the caller so that a
 * report and the live state cannot disagree about which rows a period contains.
 */
fun aggregateWaterfall(
    card: CardAggregate,
    partners: List<PartnerEntity>,
    partnerNetworks: List<PartnerNetworkEntity>,
    networks: List<NetworkEntity>,
    expenses: List<ExpenseEntity>,
    purchases: List<PurchaseEntity>,
    assetSales: List<AssetSaleEntity>,
    period: ReportPeriod,
): Waterfall {
    val networkById = networks.associateBy { it.id }
    val baseProfit = card.baseProfit

    val periodExpenses = expenses.filter { period.contains(it.date) }
    val networkExpenseTotal = periodExpenses.filter { it.category == "network" }.sumOf { it.amount }
    val personalExpenseTotal = periodExpenses.filter { it.category == "personal" }.sumOf { it.amount }
    val purchaseTotal = purchases.filter { period.contains(it.date) }.sumOf { it.amount }
    val assetSaleTotal = assetSales.filter { period.contains(it.date) }.sumOf { it.salePrice }

    val partnerNetworksByPartner: Map<String, Set<String>> = partnerNetworks
        .groupBy { it.partnerId }
        .mapValues { (_, links) -> links.map { it.networkId }.toSet() }

    fun networkBaseProfit(ids: Set<String>): Double =
        ids.sumOf { (card.revenueByNetwork[it] ?: 0.0) - (card.costByNetwork[it] ?: 0.0) }

    fun globalBase(basis: String): Double = when (basis) {
        "gross" -> card.grossRevenueTotal
        "post_provider" -> card.grossRevenueTotal - card.totalProviderCost
        "post_expenses" -> baseProfit - networkExpenseTotal
        "full" -> baseProfit - networkExpenseTotal - purchaseTotal + assetSaleTotal
        else -> baseProfit // "post_distributor"
    }

    fun scopedBase(ids: Set<String>, basis: String): Double = when (basis) {
        "gross" -> ids.sumOf { card.grossRevenueByNetwork[it] ?: 0.0 }
        "post_provider" -> ids.sumOf { (card.grossRevenueByNetwork[it] ?: 0.0) - (card.costByNetwork[it] ?: 0.0) }
        "post_expenses" -> networkBaseProfit(ids) - networkExpenseTotal
        "full" -> networkBaseProfit(ids) - networkExpenseTotal - purchaseTotal + assetSaleTotal
        else -> networkBaseProfit(ids)
    }

    val partnerRows = partners.map { p ->
        val scopeIds = partnerNetworksByPartner[p.id].orEmpty()
        val base = if (p.networkScope == "specific") scopedBase(scopeIds, p.profitBasis) else globalBase(p.profitBasis)
        val earned = if (p.active) base * p.pct / 100.0 else 0.0
        val networkLabel = when {
            p.networkScope != "specific" -> "كل الشبكات"
            scopeIds.isEmpty() -> "لا توجد شبكات محددة"
            else -> scopeIds.mapNotNull { networkById[it]?.name }.sorted().joinToString("، ")
        }
        PartnerRow(p.id, p.name, p.pct, earned, p.active, networkLabel, profitBasisLabel(p.profitBasis))
    }
    val partnerShareTotal = partnerRows.sumOf { it.earned }
    val networkProfit = baseProfit - partnerShareTotal - networkExpenseTotal

    return Waterfall(
        totalRevenue = card.totalRevenue,
        totalProviderCost = card.totalProviderCost,
        baseProfit = baseProfit,
        partnerRows = partnerRows,
        partnerPctTotal = partners.filter { it.active }.sumOf { it.pct },
        partnerShareTotal = partnerShareTotal,
        networkExpenseTotal = networkExpenseTotal,
        personalExpenseTotal = personalExpenseTotal,
        purchaseTotal = purchaseTotal,
        assetSaleTotal = assetSaleTotal,
        networkProfit = networkProfit,
        overallBalance = networkProfit - personalExpenseTotal - purchaseTotal + assetSaleTotal,
    )
}

fun profitBasisLabel(basis: String): String = when (basis) {
    "gross" -> "من السعر الإجمالي"
    "post_provider" -> "بعد خصم المزود"
    "post_expenses" -> "بعد خصم المزود والموزع ومصاريف الشبكة"
    "full" -> "شريك كامل — بعد خصم المزود والموزع والمصاريف والمشتريات، وحصة من بيع الأصول"
    else -> "بعد خصم المزود والموزع"
}

/** The waterfall rendered as the ten display steps the home screen and the P&L report share. */
fun breakdownSteps(w: Waterfall): List<BreakdownStep> = listOf(
    BreakdownStep("إجمالي الإيرادات (بعد عمولات الموزعين)", w.totalRevenue, "", AmountColor.NEUTRAL, false),
    BreakdownStep("ناقص تكلفة المزود", w.totalProviderCost, "-", AmountColor.DANGER, false),
    BreakdownStep("= الربح الأساسي", w.baseProfit, "", AmountColor.NEUTRAL, true),
    BreakdownStep("ناقص حصص الشركاء", w.partnerShareTotal, "-", AmountColor.DANGER, false),
    BreakdownStep("ناقص مصاريف تشغيل الشبكة", w.networkExpenseTotal, "-", AmountColor.DANGER, false),
    BreakdownStep("= ربح الشبكة", w.networkProfit, "", AmountColor.SUCCESS, true),
    BreakdownStep("ناقص المصاريف الشخصية", w.personalExpenseTotal, "-", AmountColor.DANGER, false),
    BreakdownStep("ناقص المشتريات", w.purchaseTotal, "-", AmountColor.DANGER, false),
    BreakdownStep("زائد عائد بيع أصول", w.assetSaleTotal, "+", AmountColor.SUCCESS, false),
    BreakdownStep("= الرصيد الفعلي", w.overallBalance, "", AmountColor.ACCENT, true),
)
