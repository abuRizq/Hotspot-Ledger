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
    val methodId: String? = null,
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
    val networkId: String?,
    val networkName: String,
)

data class ResellerOverrideRow(val packageId: String, val packageName: String, val pct: Double)

data class PartnerRow(
    val id: String,
    val name: String,
    val pct: Double,
    val earned: Double,
    val active: Boolean,
    val networkLabel: String,
    val profitBasisLabel: String,
)

data class MethodRow(val id: String, val name: String, val kindLabel: String, val net: Double)

data class DebtRow(val counterparty: String, val balance: Double, val color: AmountColor)

data class ExpenseRow(
    val id: String,
    val date: String,
    val dmy: String,
    /** The legacy waterfall bucket, "network" or "personal". */
    val category: String,
    /** The user-facing category name, falling back to the bucket's label for un-migrated rows. */
    val categoryLabel: String,
    val categoryId: String?,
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

data class AssetSaleRow(
    val id: String,
    val assetId: String,
    val assetName: String,
    val date: String,
    val dmy: String,
    val qty: Int,
    val salePrice: Double,
    val buyer: String,
    val methodId: String?,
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

enum class StatementSource { EXPENSE, PURCHASE, DEBT, BANK, ASSET_SALE }

data class StatementRow(
    val sourceType: StatementSource,
    val sourceId: String,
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
    val categories: List<CategoryEntity>,
    val packages: List<PackageEntity>,
    val resellers: List<ResellerEntity>,
    val resellerOverrides: Map<String, List<ResellerOverrideRow>>,
    val partners: List<PartnerEntity>,
    val networks: List<NetworkEntity>,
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
    val assetSaleTotal: Double,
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
    val assetCategoryList: List<String>,
    val dupCount: Int,
    val bankRows: List<BankRow>,
    val bankIn: Double,
    val bankOut: Double,
    val expenseRows: List<ExpenseRow>,
    val purchaseRows: List<PurchaseRow>,
    val assetRows: List<AssetRow>,
    val assetSaleRows: List<AssetSaleRow>,
    val breakdown: List<BreakdownStep>,
    val rawDebts: List<DebtEntity>,
    val rawBank: List<BankTransactionEntity>,
    val rawCardTx: List<CardTransactionEntity>,
    val rawExpenses: List<ExpenseEntity>,
    val rawPurchases: List<PurchaseEntity>,
    val rawAssets: List<AssetEntity>,
    val rawAssetSales: List<AssetSaleEntity>,
    val rawPartnerNetworks: List<PartnerNetworkEntity>,
) {
    val overallBalanceColor: AmountColor get() = if (overallBalance >= 0) AmountColor.NEUTRAL else AmountColor.DANGER
    val networkProfitColor: AmountColor get() = if (networkProfit >= 0) AmountColor.SUCCESS else AmountColor.DANGER

    fun pctFor(resellerId: String, packageId: String): Double {
        val override = resellerOverrides[resellerId]?.firstOrNull { it.packageId == packageId }
        if (override != null) return override.pct
        return resellers.firstOrNull { it.id == resellerId }?.pct ?: 0.0
    }

    fun statementFor(counterparty: String?): StatementResult {
        if (counterparty.isNullOrEmpty()) return StatementResult(emptyList(), 0.0, 0.0, 0.0)
        val rows = mutableListOf<StatementRow>()
        var inTotal = 0.0
        var outTotal = 0.0

        expenseRows.filter { it.counterparty == counterparty }.forEach {
            outTotal += it.amount
            rows += StatementRow(StatementSource.EXPENSE, it.id, it.desc, it.date, it.dmy, it.amount, "-", AmountColor.DANGER)
        }
        purchaseRows.filter { it.vendor == counterparty }.forEach {
            outTotal += it.amount
            rows += StatementRow(StatementSource.PURCHASE, it.id, it.desc, it.date, it.dmy, it.amount, "-", AmountColor.DANGER)
        }
        assetSaleRows.filter { it.buyer == counterparty }.forEach {
            inTotal += it.salePrice
            rows += StatementRow(StatementSource.ASSET_SALE, it.id, "بيع: ${it.assetName}", it.date, it.dmy, it.salePrice, "+", AmountColor.SUCCESS)
        }
        rawDebts.filter { it.counterparty == counterparty }.forEach { d ->
            val inFlow = (d.direction == "to_us" && d.action == "settle") ||
                (d.direction == "by_us" && d.action == "increase")
            // Debts auto-created alongside a Purchase/CardTx/AssetSale are already reflected by that
            // source row above — counting both here would double the in/out totals for the counterparty.
            val isAutoLinked = d.note.startsWith("purchase:") || d.note.startsWith("cardtx:") || d.note.startsWith("assetsale:")
            if (!isAutoLinked) {
                if (inFlow) inTotal += d.amount else outTotal += d.amount
            }
            val label = if (d.action == "increase") "دين جديد" else "تسوية دين"
            rows += StatementRow(StatementSource.DEBT, d.id, label, d.date, isoToDmy(d.date), d.amount, if (inFlow) "+" else "-", if (inFlow) AmountColor.SUCCESS else AmountColor.DANGER)
        }
        rawBank.filter { it.counterparty == counterparty }.forEach { b ->
            if (b.direction == "in") inTotal += b.amount else outTotal += b.amount
            rows += StatementRow(StatementSource.BANK, b.id, b.desc, b.date, isoToDmy(b.date), b.amount, if (b.direction == "in") "+" else "-", if (b.direction == "in") AmountColor.SUCCESS else AmountColor.DANGER)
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
