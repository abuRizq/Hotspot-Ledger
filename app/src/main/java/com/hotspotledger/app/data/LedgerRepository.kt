package com.hotspotledger.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class LedgerRepository(private val db: AppDatabase) {

    val state: Flow<LedgerState> = combine(
        db.packageDao().observeAll(),
        db.resellerDao().observeAll(),
        db.resellerDao().observeAllOverrides(),
        db.partnerDao().observeAll(),
        db.paymentMethodDao().observeAll(),
        db.virtualAccountDao().observeAll(),
        db.cardTransactionDao().observeAll(),
        db.expenseDao().observeAll(),
        db.purchaseDao().observeAll(),
        db.assetDao().observeAll(),
        db.debtDao().observeAll(),
        db.bankTransactionDao().observeAll(),
        db.settingsDao().observe(),
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        computeLedgerState(
            packages = array[0] as List<PackageEntity>,
            resellers = array[1] as List<ResellerEntity>,
            overrides = array[2] as List<ResellerOverrideEntity>,
            partners = array[3] as List<PartnerEntity>,
            methods = array[4] as List<PaymentMethodEntity>,
            accounts = array[5] as List<VirtualAccountEntity>,
            cardTx = array[6] as List<CardTransactionEntity>,
            expenses = array[7] as List<ExpenseEntity>,
            purchases = array[8] as List<PurchaseEntity>,
            assets = array[9] as List<AssetEntity>,
            debts = array[10] as List<DebtEntity>,
            bankTx = array[11] as List<BankTransactionEntity>,
            settings = array[12] as SettingsEntity?,
        )
    }

    // ---- writes ----

    suspend fun addCardTx(type: String, packageId: String, qty: Int, resellerId: String?, note: String) {
        db.cardTransactionDao().insert(
            CardTransactionEntity(uid("t"), todayIso(), type, packageId, qty, resellerId, note)
        )
    }

    suspend fun deleteCardTx(id: String) = db.cardTransactionDao().deleteById(id)

    suspend fun addPackage(name: String, price: Double, providerPct: Double) {
        db.packageDao().insert(PackageEntity(uid("p"), name, price, providerPct))
    }

    suspend fun addReseller(name: String, phone: String, pct: Double) {
        db.resellerDao().insert(ResellerEntity(uid("r"), name, phone, pct))
    }

    suspend fun addPartner(name: String, pct: Double) {
        db.partnerDao().insert(PartnerEntity(uid("pa"), name, pct))
    }

    suspend fun addExpense(category: String, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) {
        db.expenseDao().insert(ExpenseEntity(uid("e"), date, category, desc, amount, counterparty, methodId))
    }

    suspend fun addPurchase(date: String, vendor: String, desc: String, amount: Double) {
        db.purchaseDao().insert(PurchaseEntity(uid("u"), date, vendor, desc, amount, null))
    }

    suspend fun addAsset(name: String, category: String, qty: Int, price: Double) {
        db.assetDao().insert(AssetEntity(uid("as"), name, category, todayIso(), qty, price))
    }

    suspend fun addDebt(direction: String, action: String, counterparty: String, amount: Double) {
        db.debtDao().insert(DebtEntity(uid("d"), todayIso(), direction, action, counterparty, amount, null, ""))
    }

    suspend fun addPaymentMethod(name: String, kind: String) {
        db.paymentMethodDao().insert(PaymentMethodEntity(uid("m"), name, kind))
    }

    suspend fun addVirtualAccount(name: String, note: String) {
        db.virtualAccountDao().insert(VirtualAccountEntity(uid("v"), name, note, 0.0))
    }

    suspend fun moveVirtualAccount(type: String, accountId: String, targetId: String?, amount: Double) {
        // Simple read-modify-write; fine at this data scale (a handful of accounts).
        val current = db.virtualAccountDao().observeAll().first()
        current.forEach { a ->
            when {
                type == "allocate" && a.id == accountId -> db.virtualAccountDao().update(a.copy(balance = a.balance + amount))
                type == "return" && a.id == accountId -> db.virtualAccountDao().update(a.copy(balance = a.balance - amount))
                type == "transfer" && a.id == accountId -> db.virtualAccountDao().update(a.copy(balance = a.balance - amount))
                type == "transfer" && a.id == targetId -> db.virtualAccountDao().update(a.copy(balance = a.balance + amount))
            }
        }
    }

    suspend fun setBankCounterparty(id: String, counterparty: String) =
        db.bankTransactionDao().updateCounterparty(id, counterparty)

    suspend fun setCurrency(currency: String) = db.settingsDao().upsert(SettingsEntity(0, currency))
}

private fun computeLedgerState(
    packages: List<PackageEntity>,
    resellers: List<ResellerEntity>,
    overrides: List<ResellerOverrideEntity>,
    partners: List<PartnerEntity>,
    methods: List<PaymentMethodEntity>,
    accounts: List<VirtualAccountEntity>,
    cardTx: List<CardTransactionEntity>,
    expenses: List<ExpenseEntity>,
    purchases: List<PurchaseEntity>,
    assets: List<AssetEntity>,
    debts: List<DebtEntity>,
    bankTx: List<BankTransactionEntity>,
    settings: SettingsEntity?,
): LedgerState {
    val currency = settings?.currency ?: "₪"
    val pkgById = packages.associateBy { it.id }
    val resById = resellers.associateBy { it.id }
    val overridesByReseller: Map<String, List<ResellerOverrideRow>> = overrides
        .groupBy { it.resellerId }
        .mapValues { (_, ov) -> ov.map { ResellerOverrideRow(it.packageId, pkgById[it.packageId]?.name ?: it.packageId, it.pct) } }

    fun pctFor(resellerId: String, packageId: String): Double {
        val override = overridesByReseller[resellerId]?.firstOrNull { it.packageId == packageId }
        return override?.pct ?: (resById[resellerId]?.pct ?: 0.0)
    }

    var totalProviderCost = 0.0
    var totalRevenue = 0.0
    var totalReceivedQty = 0
    var totalDistQty = 0
    var monthRevenue = 0.0
    val pkgReceived = HashMap<String, Int>()
    val pkgDist = HashMap<String, Int>()
    val monthPrefix = currentMonthPrefix()

    val allTx = cardTx.map { t ->
        val pkg = pkgById[t.packageId]
        val pkgPrice = pkg?.price ?: 0.0
        var amount = 0.0
        var label = ""
        var counterpart = ""
        var color = AmountColor.NEUTRAL
        when (t.type) {
            "receive" -> {
                amount = t.qty * pkgPrice * ((pkg?.providerPct ?: 0.0) / 100.0)
                totalProviderCost += amount
                pkgReceived[t.packageId] = (pkgReceived[t.packageId] ?: 0) + t.qty
                totalReceivedQty += t.qty
                label = "استلام من المزود"
                color = AmountColor.INFO
            }
            "resell" -> {
                val nominal = t.qty * pkgPrice
                val pct = t.resellerId?.let { pctFor(it, t.packageId) } ?: 0.0
                amount = nominal - nominal * pct / 100.0
                totalRevenue += amount
                if (t.date.startsWith(monthPrefix)) monthRevenue += amount
                pkgDist[t.packageId] = (pkgDist[t.packageId] ?: 0) + t.qty
                totalDistQty += t.qty
                label = "تسليم لموزع"
                counterpart = t.resellerId?.let { resById[it]?.name } ?: ""
                color = AmountColor.SUCCESS
            }
            else -> { // direct
                amount = t.qty * pkgPrice
                totalRevenue += amount
                if (t.date.startsWith(monthPrefix)) monthRevenue += amount
                pkgDist[t.packageId] = (pkgDist[t.packageId] ?: 0) + t.qty
                totalDistQty += t.qty
                label = "بيع مباشر"
                color = AmountColor.SUCCESS
            }
        }
        CardTxRow(
            id = t.id, date = t.date, dmy = isoToDmy(t.date), type = t.type,
            packageId = t.packageId, packageName = pkg?.name ?: "", qty = t.qty,
            resellerId = t.resellerId, note = t.note, label = label, counterpart = counterpart,
            amount = amount, color = color,
        )
    }.sortedByDescending { it.date }

    val baseProfit = totalRevenue - totalProviderCost
    val partnerPctTotal = partners.sumOf { it.pct }
    val partnerShareTotal = partners.sumOf { baseProfit * it.pct / 100.0 }
    val partnerRows = partners.map { PartnerRow(it.id, it.name, it.pct, baseProfit * it.pct / 100.0) }

    val networkExpenseTotal = expenses.filter { it.category == "network" }.sumOf { it.amount }
    val personalExpenseTotal = expenses.filter { it.category == "personal" }.sumOf { it.amount }
    val purchaseTotal = purchases.sumOf { it.amount }
    val assetsTotal = assets.sumOf { it.qty * it.price }
    val networkProfit = baseProfit - partnerShareTotal - networkExpenseTotal - purchaseTotal
    val overallBalance = networkProfit - personalExpenseTotal - assetsTotal

    data class DebtAgg(var toUs: Double = 0.0, var byUs: Double = 0.0)
    val debtMap = LinkedHashMap<String, DebtAgg>()
    debts.forEach { d ->
        val agg = debtMap.getOrPut(d.counterparty) { DebtAgg() }
        val sign = if (d.action == "increase") 1.0 else -1.0
        if (d.direction == "to_us") agg.toUs += sign * d.amount else agg.byUs += sign * d.amount
    }
    val totalOwedToUs = debtMap.values.sumOf { maxOf(it.toUs, 0.0) }
    val totalOwedByUs = debtMap.values.sumOf { maxOf(it.byUs, 0.0) }
    val debtRowsToUs = debtMap.entries.filter { it.value.toUs > 0 }
        .map { DebtRow(it.key, it.value.toUs, AmountColor.SUCCESS) }
    val debtRowsByUs = debtMap.entries.filter { it.value.byUs > 0 }
        .map { DebtRow(it.key, it.value.byUs, AmountColor.DANGER) }

    val pkgRows = packages.map { p ->
        val received = pkgReceived[p.id] ?: 0
        val distributed = pkgDist[p.id] ?: 0
        val remaining = received - distributed
        PackageRow(p.id, p.name, p.price, p.providerPct, received, distributed, remaining, remaining < 0)
    }

    val pmRows = methods.map { m ->
        val net = expenses.filter { it.methodId == m.id }.sumOf { it.amount } +
            purchases.filter { it.methodId == m.id }.sumOf { it.amount } +
            debts.filter { it.action == "settle" && it.methodId == m.id }.sumOf { it.amount }
        MethodRow(m.id, m.name, if (m.kind == "cash") "نقدي" else "إلكتروني", net)
    }

    val allocatedTotal = accounts.sumOf { it.balance }
    val unallocated = overallBalance - allocatedTotal

    val counterpartySet = LinkedHashSet<String>()
    resellers.forEach { counterpartySet.add(it.name) }
    partners.forEach { counterpartySet.add(it.name) }
    expenses.forEach { if (it.counterparty.isNotEmpty()) counterpartySet.add(it.counterparty) }
    purchases.forEach { counterpartySet.add(it.vendor) }
    debts.forEach { counterpartySet.add(it.counterparty) }
    bankTx.forEach { if (it.counterparty.isNotEmpty()) counterpartySet.add(it.counterparty) }
    val counterpartyList = counterpartySet.sorted()

    val dupCount = bankTx.count { it.dup }
    val bankRows = bankTx.filter { !it.dup }.map {
        BankRow(
            id = it.id, date = it.date, dmy = isoToDmy(it.date), desc = it.desc, amount = it.amount,
            direction = it.direction, counterparty = it.counterparty, isOut = it.direction == "out",
        )
    }
    val bankIn = bankTx.filter { !it.dup && it.direction == "in" }.sumOf { it.amount }
    val bankOut = bankTx.filter { !it.dup && it.direction == "out" }.sumOf { it.amount }

    val expenseRows = expenses.sortedByDescending { it.date }.map {
        ExpenseRow(
            id = it.id, date = it.date, dmy = isoToDmy(it.date), category = it.category,
            categoryLabel = if (it.category == "network") "مصروف شبكة" else "مصروف شخصي",
            desc = it.desc, amount = it.amount, counterparty = it.counterparty,
        )
    }
    val purchaseRows = purchases.sortedByDescending { it.date }.map {
        PurchaseRow(it.id, it.date, isoToDmy(it.date), it.vendor, it.desc, it.amount)
    }
    val assetRows = assets.map { AssetRow(it.id, it.name, it.category, it.qty, it.price, it.qty * it.price) }

    val breakdown = listOf(
        BreakdownStep("إجمالي الإيرادات (بعد عمولات الموزعين)", totalRevenue, "", AmountColor.NEUTRAL, false),
        BreakdownStep("ناقص تكلفة المزود", totalProviderCost, "-", AmountColor.DANGER, false),
        BreakdownStep("= الربح الأساسي", baseProfit, "", AmountColor.NEUTRAL, true),
        BreakdownStep("ناقص حصص الشركاء", partnerShareTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("ناقص مصاريف تشغيل الشبكة", networkExpenseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("ناقص المشتريات", purchaseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("= ربح الشبكة", networkProfit, "", AmountColor.SUCCESS, true),
        BreakdownStep("ناقص المصاريف الشخصية", personalExpenseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("ناقص شراء أصول رأسمالية", assetsTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("= الرصيد الفعلي", overallBalance, "", AmountColor.ACCENT, true),
    )

    return LedgerState(
        currency = currency,
        packages = packages, resellers = resellers, resellerOverrides = overridesByReseller,
        partners = partners, methods = methods, accounts = accounts,
        allTx = allTx, recentTx = allTx.take(4),
        totalRevenue = totalRevenue, totalProviderCost = totalProviderCost,
        totalReceivedQty = totalReceivedQty, totalDistQty = totalDistQty, monthRevenue = monthRevenue,
        baseProfit = baseProfit, partnerRows = partnerRows, partnerPctTotal = partnerPctTotal,
        partnerShareTotal = partnerShareTotal, networkExpenseTotal = networkExpenseTotal,
        personalExpenseTotal = personalExpenseTotal, purchaseTotal = purchaseTotal, assetsTotal = assetsTotal,
        networkProfit = networkProfit, overallBalance = overallBalance,
        totalOwedToUs = totalOwedToUs, totalOwedByUs = totalOwedByUs,
        debtRowsToUs = debtRowsToUs, debtRowsByUs = debtRowsByUs,
        pkgRows = pkgRows, pmRows = pmRows, allocatedTotal = allocatedTotal, unallocated = unallocated,
        counterpartyList = counterpartyList, dupCount = dupCount, bankRows = bankRows,
        bankIn = bankIn, bankOut = bankOut, expenseRows = expenseRows, purchaseRows = purchaseRows,
        assetRows = assetRows, breakdown = breakdown, rawDebts = debts, rawBank = bankTx,
    )
}
