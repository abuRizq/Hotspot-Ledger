package com.hotspotledger.app.data

/** Semantic color intent for an amount/label — mapped to LedgerColors by the UI layer. */
enum class AmountColor { INFO, SUCCESS, DANGER, NEUTRAL, ACCENT }

data class CardTxRow(
    val id: String,
    val date: String,
    val dmy: String,
    val type: String,
    val packageId: String,
    val packageName: String,
    val qty: Int,
    val resellerId: String?,
    val note: String,
    val label: String,
    val counterpart: String,
    val amount: Double,
    val color: AmountColor,
)

data class PackageRow(
    val id: String,
    val name: String,
    val price: Double,
    val providerPct: Double,
    val received: Int,
    val distributed: Int,
    val remaining: Int,
    val remainingNegative: Boolean,
)

data class ResellerOverrideRow(val packageId: String, val packageName: String, val pct: Double)

data class PartnerRow(val id: String, val name: String, val pct: Double, val earned: Double)

data class MethodRow(val id: String, val name: String, val kindLabel: String, val net: Double)

data class DebtRow(val counterparty: String, val balance: Double, val color: AmountColor)

data class ExpenseRow(
    val id: String,
    val date: String,
    val dmy: String,
    val category: String,
    val categoryLabel: String,
    val desc: String,
    val amount: Double,
    val counterparty: String,
)

data class PurchaseRow(
    val id: String,
    val date: String,
    val dmy: String,
    val vendor: String,
    val desc: String,
    val amount: Double,
)

data class AssetRow(
    val id: String,
    val name: String,
    val category: String,
    val qty: Int,
    val price: Double,
    val total: Double,
)

data class BreakdownStep(
    val label: String,
    val amount: Double,
    val sign: String,
    val color: AmountColor,
    val bold: Boolean,
)

data class BankRow(
    val id: String,
    val date: String,
    val dmy: String,
    val desc: String,
    val amount: Double,
    val direction: String,
    val counterparty: String,
    val isOut: Boolean,
)

data class StatementRow(
    val label: String,
    val date: String,
    val dmy: String,
    val amount: Double,
    val sign: String,
    val color: AmountColor,
)

data class StatementResult(
    val rows: List<StatementRow>,
    val inTotal: Double,
    val outTotal: Double,
    val debtBalance: Double,
)

/**
 * The full computed view of the ledger — the Kotlin port of the prototype's
 * `computeAll()` (support.js). Recomputed reactively whenever any underlying
 * table changes.
 */
data class LedgerState(
    val currency: String,
    val packages: List<PackageEntity>,
    val resellers: List<ResellerEntity>,
    val resellerOverrides: Map<String, List<ResellerOverrideRow>>,
    val partners: List<PartnerEntity>,
    val methods: List<PaymentMethodEntity>,
    val accounts: List<VirtualAccountEntity>,
    val allTx: List<CardTxRow>,
    val recentTx: List<CardTxRow>,
    val totalRevenue: Double,
    val totalProviderCost: Double,
    val totalReceivedQty: Int,
    val totalDistQty: Int,
    val monthRevenue: Double,
    val baseProfit: Double,
    val partnerRows: List<PartnerRow>,
    val partnerPctTotal: Double,
    val partnerShareTotal: Double,
    val networkExpenseTotal: Double,
    val personalExpenseTotal: Double,
    val purchaseTotal: Double,
    val assetsTotal: Double,
    val networkProfit: Double,
    val overallBalance: Double,
    val totalOwedToUs: Double,
    val totalOwedByUs: Double,
    val debtRowsToUs: List<DebtRow>,
    val debtRowsByUs: List<DebtRow>,
    val pkgRows: List<PackageRow>,
    val pmRows: List<MethodRow>,
    val allocatedTotal: Double,
    val unallocated: Double,
    val counterpartyList: List<String>,
    val dupCount: Int,
    val bankRows: List<BankRow>,
    val bankIn: Double,
    val bankOut: Double,
    val expenseRows: List<ExpenseRow>,
    val purchaseRows: List<PurchaseRow>,
    val assetRows: List<AssetRow>,
    val breakdown: List<BreakdownStep>,
    val rawDebts: List<DebtEntity>,
    val rawBank: List<BankTransactionEntity>,
) {
    val overallBalanceColor: AmountColor get() = if (overallBalance >= 0) AmountColor.NEUTRAL else AmountColor.DANGER
    val networkProfitColor: AmountColor get() = if (networkProfit >= 0) AmountColor.SUCCESS else AmountColor.DANGER

    fun pctFor(resellerId: String, packageId: String): Double {
        val override = resellerOverrides[resellerId]?.firstOrNull { it.packageId == packageId }
        if (override != null) return override.pct
        return resellers.firstOrNull { it.id == resellerId }?.pct ?: 0.0
    }

    fun txForFilter(monthOnly: Boolean): List<CardTxRow> =
        if (!monthOnly) allTx else allTx.filter { it.date.startsWith(currentMonthPrefix()) }

    fun statementFor(counterparty: String?): StatementResult {
        if (counterparty.isNullOrEmpty()) return StatementResult(emptyList(), 0.0, 0.0, 0.0)
        val rows = mutableListOf<StatementRow>()
        var inTotal = 0.0
        var outTotal = 0.0

        expenseRows.filter { it.counterparty == counterparty }.forEach {
            outTotal += it.amount
            rows += StatementRow(it.desc, it.date, it.dmy, it.amount, "-", AmountColor.DANGER)
        }
        purchaseRows.filter { it.vendor == counterparty }.forEach {
            outTotal += it.amount
            rows += StatementRow(it.desc, it.date, it.dmy, it.amount, "-", AmountColor.DANGER)
        }
        rawDebts.filter { it.counterparty == counterparty }.forEach { d ->
            val inFlow = (d.direction == "to_us" && d.action == "settle") ||
                (d.direction == "by_us" && d.action == "increase")
            if (inFlow) inTotal += d.amount else outTotal += d.amount
            val label = if (d.action == "increase") "دين جديد" else "تسوية دين"
            rows += StatementRow(label, d.date, isoToDmy(d.date), d.amount, if (inFlow) "+" else "-", if (inFlow) AmountColor.SUCCESS else AmountColor.DANGER)
        }
        rawBank.filter { it.counterparty == counterparty }.forEach { b ->
            if (b.direction == "in") inTotal += b.amount else outTotal += b.amount
            rows += StatementRow(b.desc, b.date, isoToDmy(b.date), b.amount, if (b.direction == "in") "+" else "-", if (b.direction == "in") AmountColor.SUCCESS else AmountColor.DANGER)
        }

        val dm = debtRowsToUs.firstOrNull { it.counterparty == counterparty }
        val dmBy = debtRowsByUs.firstOrNull { it.counterparty == counterparty }
        val debtBalance = when {
            dm != null -> dm.balance
            dmBy != null -> -dmBy.balance
            else -> 0.0
        }

        return StatementResult(rows.sortedByDescending { it.date }, inTotal, outTotal, debtBalance)
    }
}
