package com.hotspotledger.app.data

/**
 * An empty [LedgerState] that tests fill in one field at a time.
 *
 * [LedgerState] has fifty-odd fields because it is the whole computed ledger. Rather than give
 * production defaults purely for testing, the emptiness lives here, in the test source set.
 */
fun emptyLedgerState(
    currency: String = "₪",
    categories: List<CategoryEntity> = emptyList(),
    allTx: List<CardTxRow> = emptyList(),
    expenseRows: List<ExpenseRow> = emptyList(),
    purchaseRows: List<PurchaseRow> = emptyList(),
    assetSaleRows: List<AssetSaleRow> = emptyList(),
    bankRows: List<BankRow> = emptyList(),
    rawDebts: List<DebtEntity> = emptyList(),
    rawCardTx: List<CardTransactionEntity> = emptyList(),
    rawExpenses: List<ExpenseEntity> = emptyList(),
    rawPurchases: List<PurchaseEntity> = emptyList(),
    rawAssetSales: List<AssetSaleEntity> = emptyList(),
    rawBank: List<BankTransactionEntity> = emptyList(),
) = LedgerState(
    currency = currency,
    categories = categories,
    packages = emptyList(),
    resellers = emptyList(),
    resellerOverrides = emptyMap(),
    partners = emptyList(),
    networks = emptyList(),
    methods = emptyList(),
    accounts = emptyList(),
    allTx = allTx,
    recentTx = emptyList(),
    totalRevenue = 0.0,
    totalProviderCost = 0.0,
    totalReceivedQty = 0,
    totalDistQty = 0,
    monthRevenue = 0.0,
    baseProfit = 0.0,
    partnerRows = emptyList(),
    partnerPctTotal = 0.0,
    partnerShareTotal = 0.0,
    networkExpenseTotal = 0.0,
    personalExpenseTotal = 0.0,
    purchaseTotal = 0.0,
    assetsTotal = 0.0,
    assetSaleTotal = 0.0,
    networkProfit = 0.0,
    overallBalance = 0.0,
    totalOwedToUs = 0.0,
    totalOwedByUs = 0.0,
    debtRowsToUs = emptyList(),
    debtRowsByUs = emptyList(),
    pkgRows = emptyList(),
    pmRows = emptyList(),
    allocatedTotal = 0.0,
    unallocated = 0.0,
    counterpartyList = emptyList(),
    assetCategoryList = emptyList(),
    dupCount = 0,
    bankRows = bankRows,
    bankIn = 0.0,
    bankOut = 0.0,
    expenseRows = expenseRows,
    purchaseRows = purchaseRows,
    assetRows = emptyList(),
    assetSaleRows = assetSaleRows,
    breakdown = emptyList(),
    rawDebts = rawDebts,
    rawBank = rawBank,
    rawCardTx = rawCardTx,
    rawExpenses = rawExpenses,
    rawPurchases = rawPurchases,
    rawAssets = emptyList(),
    rawAssetSales = rawAssetSales,
    rawPartnerNetworks = emptyList(),
)

fun cardTxRow(
    id: String,
    date: String,
    type: String,
    amount: Double,
    counterpart: String = "",
    packageName: String = "باقة",
    note: String = "",
) = CardTxRow(
    id = id, date = date, dmy = isoToDmy(date), type = type,
    packageId = "p1", packageName = packageName, qty = 1, resellerId = null,
    note = note, label = type, counterpart = counterpart, amount = amount,
    color = AmountColor.NEUTRAL, methodId = null,
)

fun expenseRow(
    id: String,
    date: String,
    amount: Double,
    desc: String = "مصروف",
    counterparty: String = "",
    categoryId: String? = null,
    categoryLabel: String = "مصروف شبكة",
) = ExpenseRow(
    id = id, date = date, dmy = isoToDmy(date), category = "network",
    categoryLabel = categoryLabel, categoryId = categoryId,
    desc = desc, amount = amount, counterparty = counterparty,
)

fun debtEntity(
    id: String,
    date: String,
    direction: String,
    action: String,
    amount: Double,
    counterparty: String = "طرف",
) = DebtEntity(
    id = id, date = date, direction = direction, action = action,
    counterparty = counterparty, amount = amount, methodId = null, note = "",
    createdAt = isoDateToEpochMillis(date), updatedAt = isoDateToEpochMillis(date),
)

fun bankRow(id: String, date: String, amount: Double, isOut: Boolean, desc: String = "حركة") = BankRow(
    id = id, date = date, dmy = isoToDmy(date), desc = desc, amount = amount,
    direction = if (isOut) "out" else "in", counterparty = "", isOut = isOut,
)
