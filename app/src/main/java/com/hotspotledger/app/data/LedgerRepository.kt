package com.hotspotledger.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class LedgerRepository(private val db: AppDatabase) {

    val state: Flow<LedgerState> = combine(
        db.packageDao().observeAll(),
        db.resellerDao().observeAll(),
        db.resellerDao().observeAllOverrides(),
        db.partnerDao().observeAll(),
        db.partnerDao().observeAllNetworkLinks(),
        db.networkDao().observeAll(),
        db.paymentMethodDao().observeAll(),
        db.virtualAccountDao().observeAll(),
        db.cardTransactionDao().observeAll(),
        db.expenseDao().observeAll(),
        db.purchaseDao().observeAll(),
        db.assetDao().observeAll(),
        db.assetSaleDao().observeAll(),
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
            partnerNetworks = array[4] as List<PartnerNetworkEntity>,
            networks = array[5] as List<NetworkEntity>,
            methods = array[6] as List<PaymentMethodEntity>,
            accounts = array[7] as List<VirtualAccountEntity>,
            cardTx = array[8] as List<CardTransactionEntity>,
            expenses = array[9] as List<ExpenseEntity>,
            purchases = array[10] as List<PurchaseEntity>,
            assets = array[11] as List<AssetEntity>,
            assetSales = array[12] as List<AssetSaleEntity>,
            debts = array[13] as List<DebtEntity>,
            bankTx = array[14] as List<BankTransactionEntity>,
            settings = array[15] as SettingsEntity?,
        )
    }

    // ---- writes ----

    suspend fun addCardTx(type: String, packageId: String, qty: Int, resellerId: String?, note: String, methodId: String?) {
        val txId = uid("t")
        var linkedDebtId: String? = null
        if ((type == "resell" || type == "return") && methodId == null && resellerId != null) {
            val pkg = db.packageDao().observeAll().first().firstOrNull { it.id == packageId }
            val resellers = db.resellerDao().observeAll().first()
            val overrides = db.resellerDao().observeAllOverrides().first()
            val pct = resellPctFor(resellers, overrides, resellerId, packageId)
            val amount = resellAmount(pkg, qty, pct)
            val resellerName = resellers.firstOrNull { it.id == resellerId }?.name ?: resellerId
            val debtId = uid("d")
            val debtAction = if (type == "return") "settle" else "increase"
            db.debtDao().insert(DebtEntity(debtId, todayIso(), "to_us", debtAction, resellerName, amount, null, "cardtx:$txId"))
            linkedDebtId = debtId
        }
        db.cardTransactionDao().insert(
            CardTransactionEntity(txId, todayIso(), type, packageId, qty, resellerId, note, methodId, linkedDebtId)
        )
    }

    suspend fun deleteCardTx(id: String) {
        db.cardTransactionDao().observeAll().first().firstOrNull { it.id == id }?.linkedDebtId?.let {
            db.debtDao().deleteById(it)
        }
        db.cardTransactionDao().deleteById(id)
    }

    suspend fun putBackCardTx(item: CardTransactionEntity) = db.cardTransactionDao().insert(item)

    suspend fun addPackage(name: String, price: Double, providerPct: Double, networkId: String?) {
        db.packageDao().insert(PackageEntity(uid("p"), name, price, providerPct, networkId))
    }

    suspend fun updatePackage(id: String, name: String, price: Double, providerPct: Double, networkId: String?) {
        db.packageDao().insert(PackageEntity(id, name, price, providerPct, networkId))
    }

    suspend fun deletePackage(id: String) = db.packageDao().deleteById(id)
    suspend fun putBackPackage(item: PackageEntity) = db.packageDao().insert(item)

    suspend fun addReseller(name: String, phone: String, pct: Double) {
        db.resellerDao().insert(ResellerEntity(uid("r"), name, phone, pct))
    }

    suspend fun updateReseller(id: String, name: String, phone: String, pct: Double) {
        db.resellerDao().insert(ResellerEntity(id, name, phone, pct))
    }

    suspend fun deleteReseller(id: String) {
        db.resellerDao().deleteOverridesByReseller(id)
        db.resellerDao().deleteById(id)
    }

    suspend fun putBackReseller(item: ResellerEntity, overrides: List<ResellerOverrideEntity>) {
        db.resellerDao().insert(item)
        overrides.forEach { db.resellerDao().insertOverride(it) }
    }

    suspend fun addResellerOverride(resellerId: String, packageId: String, pct: Double) {
        db.resellerDao().insertOverride(ResellerOverrideEntity(resellerId, packageId, pct))
    }

    suspend fun deleteResellerOverride(resellerId: String, packageId: String) =
        db.resellerDao().deleteOverride(resellerId, packageId)

    suspend fun addPartner(name: String, pct: Double, active: Boolean, networkScope: String, networkIds: List<String>, profitBasis: String) {
        val id = uid("pa")
        db.partnerDao().insert(PartnerEntity(id, name, pct, active, networkScope, profitBasis))
        networkIds.forEach { db.partnerDao().insertNetworkLink(PartnerNetworkEntity(id, it)) }
    }

    suspend fun updatePartner(id: String, name: String, pct: Double, active: Boolean, networkScope: String, networkIds: List<String>, profitBasis: String) {
        db.partnerDao().insert(PartnerEntity(id, name, pct, active, networkScope, profitBasis))
        db.partnerDao().deleteNetworkLinksByPartner(id)
        networkIds.forEach { db.partnerDao().insertNetworkLink(PartnerNetworkEntity(id, it)) }
    }

    suspend fun setPartnerActive(id: String, active: Boolean) {
        val current = db.partnerDao().observeAll().first().firstOrNull { it.id == id } ?: return
        db.partnerDao().insert(current.copy(active = active))
    }

    suspend fun deletePartner(id: String) {
        db.partnerDao().deleteNetworkLinksByPartner(id)
        db.partnerDao().deleteById(id)
    }

    suspend fun putBackPartner(item: PartnerEntity, networkIds: List<String>) {
        db.partnerDao().insert(item)
        networkIds.forEach { db.partnerDao().insertNetworkLink(PartnerNetworkEntity(item.id, it)) }
    }

    suspend fun addNetwork(name: String) {
        db.networkDao().insert(NetworkEntity(uid("n"), name))
    }

    suspend fun updateNetwork(id: String, name: String) {
        db.networkDao().insert(NetworkEntity(id, name))
    }

    suspend fun deleteNetwork(id: String) = db.networkDao().deleteById(id)
    suspend fun putBackNetwork(item: NetworkEntity) = db.networkDao().insert(item)

    suspend fun addExpense(category: String, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) {
        db.expenseDao().insert(ExpenseEntity(uid("e"), date, category, desc, amount, counterparty, methodId))
    }

    suspend fun updateExpense(id: String, category: String, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) {
        db.expenseDao().insert(ExpenseEntity(id, date, category, desc, amount, counterparty, methodId))
    }

    suspend fun deleteExpense(id: String) = db.expenseDao().deleteById(id)
    suspend fun putBackExpense(item: ExpenseEntity) = db.expenseDao().insert(item)

    suspend fun addPurchase(date: String, vendor: String, desc: String, amount: Double, qty: Int, category: String, methodId: String?) {
        val purchaseId = uid("u")
        val linkedDebtId = if (methodId == null) {
            val debtId = uid("d")
            db.debtDao().insert(DebtEntity(debtId, date, "by_us", "increase", vendor, amount, null, "purchase:$purchaseId"))
            debtId
        } else null
        db.purchaseDao().insert(PurchaseEntity(purchaseId, date, vendor, desc, amount, methodId, linkedDebtId))
        val unitPrice = if (qty > 0) amount / qty else amount
        db.assetDao().insert(AssetEntity(uid("as"), desc, category, date, qty, unitPrice, purchaseId, vendor))
    }

    suspend fun updatePurchase(id: String, date: String, vendor: String, desc: String, amount: Double, methodId: String?, qty: Int, category: String) {
        val existing = db.purchaseDao().observeAll().first().firstOrNull { it.id == id }
        val linkedDebtId = when {
            existing?.linkedDebtId != null -> existing.linkedDebtId
            methodId != null -> null
            else -> {
                val debtId = uid("d")
                db.debtDao().insert(DebtEntity(debtId, date, "by_us", "increase", vendor, amount, null, "purchase:$id"))
                debtId
            }
        }
        db.purchaseDao().insert(PurchaseEntity(id, date, vendor, desc, amount, methodId, linkedDebtId))
        val unitPrice = if (qty > 0) amount / qty else amount
        val existingAsset = db.assetDao().observeAll().first().firstOrNull { it.purchaseId == id }
        val hasSales = existingAsset != null && db.assetSaleDao().observeAll().first().any { it.assetId == existingAsset.id }
        when {
            existingAsset == null -> db.assetDao().insert(AssetEntity(uid("as"), desc, category, date, qty, unitPrice, id, vendor))
            hasSales -> db.assetDao().insert(existingAsset.copy(name = desc, category = category, date = date, price = unitPrice, vendor = vendor))
            else -> db.assetDao().insert(existingAsset.copy(name = desc, category = category, date = date, qty = qty, price = unitPrice, vendor = vendor))
        }
    }

    suspend fun deletePurchase(id: String) {
        val purchase = db.purchaseDao().observeAll().first().firstOrNull { it.id == id } ?: return
        val linkedAsset = db.assetDao().observeAll().first().firstOrNull { it.purchaseId == id }
        if (linkedAsset != null) {
            val hasSales = db.assetSaleDao().observeAll().first().any { it.assetId == linkedAsset.id }
            if (!hasSales) db.assetDao().deleteById(linkedAsset.id)
        }
        purchase.linkedDebtId?.let { db.debtDao().deleteById(it) }
        db.purchaseDao().deleteById(id)
    }

    suspend fun putBackPurchase(item: PurchaseEntity) = db.purchaseDao().insert(item)

    suspend fun addAsset(name: String, category: String, qty: Int, price: Double) {
        db.assetDao().insert(AssetEntity(uid("as"), name, category, todayIso(), qty, price))
    }

    suspend fun updateAsset(id: String, name: String, category: String, qty: Int, price: Double, date: String) {
        val existing = db.assetDao().observeAll().first().firstOrNull { it.id == id }
        db.assetDao().insert(AssetEntity(id, name, category, date, qty, price, existing?.purchaseId, existing?.vendor))
    }

    suspend fun deleteAsset(id: String) = db.assetDao().deleteById(id)
    suspend fun putBackAsset(item: AssetEntity) = db.assetDao().insert(item)

    suspend fun sellAsset(assetId: String, qty: Int, salePrice: Double, buyer: String, date: String, methodId: String?) {
        val asset = db.assetDao().observeAll().first().firstOrNull { it.id == assetId } ?: return
        val soldQty = qty.coerceIn(0, asset.qty)
        if (soldQty <= 0) return
        val saleId = uid("sa")
        val linkedDebtId = if (methodId == null) {
            val debtId = uid("d")
            db.debtDao().insert(DebtEntity(debtId, date, "to_us", "increase", buyer, salePrice, null, "assetsale:$saleId"))
            debtId
        } else null
        db.assetSaleDao().insert(AssetSaleEntity(saleId, assetId, date, soldQty, salePrice, buyer, methodId, linkedDebtId))
        db.assetDao().insert(asset.copy(qty = asset.qty - soldQty))
    }

    suspend fun deleteAssetSale(id: String) {
        val sale = db.assetSaleDao().observeAll().first().firstOrNull { it.id == id } ?: return
        db.assetDao().observeAll().first().firstOrNull { it.id == sale.assetId }?.let { asset ->
            db.assetDao().insert(asset.copy(qty = asset.qty + sale.qty))
        }
        sale.linkedDebtId?.let { db.debtDao().deleteById(it) }
        db.assetSaleDao().deleteById(id)
    }

    suspend fun putBackAssetSale(item: AssetSaleEntity) = db.assetSaleDao().insert(item)

    suspend fun addDebt(direction: String, action: String, counterparty: String, amount: Double, methodId: String?, note: String) {
        db.debtDao().insert(DebtEntity(uid("d"), todayIso(), direction, action, counterparty, amount, methodId, note))
    }

    suspend fun updateDebt(id: String, direction: String, action: String, counterparty: String, amount: Double, date: String, methodId: String?, note: String) {
        db.debtDao().insert(DebtEntity(id, date, direction, action, counterparty, amount, methodId, note))
    }

    suspend fun deleteDebt(id: String) = db.debtDao().deleteById(id)
    suspend fun putBackDebt(item: DebtEntity) = db.debtDao().insert(item)

    suspend fun addPaymentMethod(name: String, kind: String) {
        db.paymentMethodDao().insert(PaymentMethodEntity(uid("m"), name, kind))
    }

    suspend fun updatePaymentMethod(id: String, name: String, kind: String) {
        db.paymentMethodDao().insert(PaymentMethodEntity(id, name, kind))
    }

    suspend fun deletePaymentMethod(id: String) = db.paymentMethodDao().deleteById(id)
    suspend fun putBackPaymentMethod(item: PaymentMethodEntity) = db.paymentMethodDao().insert(item)

    suspend fun addVirtualAccount(name: String, note: String) {
        db.virtualAccountDao().insert(VirtualAccountEntity(uid("v"), name, note, 0.0))
    }

    suspend fun updateVirtualAccount(id: String, name: String, note: String) {
        val current = db.virtualAccountDao().observeAll().first().firstOrNull { it.id == id } ?: return
        db.virtualAccountDao().update(current.copy(name = name, note = note))
    }

    suspend fun deleteVirtualAccount(id: String) = db.virtualAccountDao().deleteById(id)
    suspend fun putBackVirtualAccount(item: VirtualAccountEntity) = db.virtualAccountDao().insert(item)

    suspend fun deleteBankTx(id: String) = db.bankTransactionDao().deleteById(id)
    suspend fun putBackBankTx(item: BankTransactionEntity) = db.bankTransactionDao().insert(item)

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

    suspend fun exportBackupJson(): String = coroutineScope {
        val packages = async { db.packageDao().observeAll().first() }
        val resellers = async { db.resellerDao().observeAll().first() }
        val resellerOverrides = async { db.resellerDao().observeAllOverrides().first() }
        val partners = async { db.partnerDao().observeAll().first() }
        val partnerNetworks = async { db.partnerDao().observeAllNetworkLinks().first() }
        val networks = async { db.networkDao().observeAll().first() }
        val paymentMethods = async { db.paymentMethodDao().observeAll().first() }
        val virtualAccounts = async { db.virtualAccountDao().observeAll().first() }
        val cardTransactions = async { db.cardTransactionDao().observeAll().first() }
        val expenses = async { db.expenseDao().observeAll().first() }
        val purchases = async { db.purchaseDao().observeAll().first() }
        val assets = async { db.assetDao().observeAll().first() }
        val assetSales = async { db.assetSaleDao().observeAll().first() }
        val debts = async { db.debtDao().observeAll().first() }
        val bankTransactions = async { db.bankTransactionDao().observeAll().first() }
        val settings = async { db.settingsDao().observe().first() }
        val payload = BackupPayload(
            schemaVersion = 3,
            exportedAt = todayIso(),
            packages = packages.await(),
            resellers = resellers.await(),
            resellerOverrides = resellerOverrides.await(),
            partners = partners.await(),
            partnerNetworks = partnerNetworks.await(),
            networks = networks.await(),
            paymentMethods = paymentMethods.await(),
            virtualAccounts = virtualAccounts.await(),
            cardTransactions = cardTransactions.await(),
            expenses = expenses.await(),
            purchases = purchases.await(),
            assets = assets.await(),
            assetSales = assetSales.await(),
            debts = debts.await(),
            bankTransactions = bankTransactions.await(),
            settings = settings.await(),
        )
        backupJson.encodeToString(payload)
    }

    suspend fun restoreBackupJson(json: String) {
        val payload = backupJson.decodeFromString<BackupPayload>(json)
        db.withTransaction {
            db.packageDao().deleteAll()
            db.resellerDao().deleteAllOverrides()
            db.resellerDao().deleteAll()
            db.partnerDao().deleteAllNetworkLinks()
            db.partnerDao().deleteAll()
            db.networkDao().deleteAll()
            db.paymentMethodDao().deleteAll()
            db.virtualAccountDao().deleteAll()
            db.cardTransactionDao().deleteAll()
            db.expenseDao().deleteAll()
            db.purchaseDao().deleteAll()
            db.assetDao().deleteAll()
            db.assetSaleDao().deleteAll()
            db.debtDao().deleteAll()
            db.bankTransactionDao().deleteAll()
            db.settingsDao().deleteAll()

            db.packageDao().insertAll(payload.packages)
            db.resellerDao().insertAll(payload.resellers)
            db.resellerDao().insertAllOverrides(payload.resellerOverrides)
            db.partnerDao().insertAll(payload.partners)
            db.partnerDao().insertAllNetworkLinks(payload.partnerNetworks)
            db.networkDao().insertAll(payload.networks)
            db.paymentMethodDao().insertAll(payload.paymentMethods)
            db.virtualAccountDao().insertAll(payload.virtualAccounts)
            db.cardTransactionDao().insertAll(payload.cardTransactions)
            db.expenseDao().insertAll(payload.expenses)
            db.purchaseDao().insertAll(payload.purchases)
            db.assetDao().insertAll(payload.assets)
            db.assetSaleDao().insertAll(payload.assetSales)
            db.debtDao().insertAll(payload.debts)
            db.bankTransactionDao().insertAll(payload.bankTransactions)
            payload.settings?.let { db.settingsDao().upsert(it) }
        }
    }
}

/** Shared with `addCardTx`'s linked-debt snapshot so the resell revenue formula never drifts between write-time and read-time. */
private fun resellPctFor(resellers: List<ResellerEntity>, overrides: List<ResellerOverrideEntity>, resellerId: String, packageId: String): Double {
    val override = overrides.firstOrNull { it.resellerId == resellerId && it.packageId == packageId }
    return override?.pct ?: (resellers.firstOrNull { it.id == resellerId }?.pct ?: 0.0)
}

private fun resellAmount(pkg: PackageEntity?, qty: Int, pct: Double): Double {
    val nominal = qty * (pkg?.price ?: 0.0)
    return nominal - nominal * pct / 100.0
}

private fun computeLedgerState(
    packages: List<PackageEntity>,
    resellers: List<ResellerEntity>,
    overrides: List<ResellerOverrideEntity>,
    partners: List<PartnerEntity>,
    partnerNetworks: List<PartnerNetworkEntity>,
    networks: List<NetworkEntity>,
    methods: List<PaymentMethodEntity>,
    accounts: List<VirtualAccountEntity>,
    cardTx: List<CardTransactionEntity>,
    expenses: List<ExpenseEntity>,
    purchases: List<PurchaseEntity>,
    assets: List<AssetEntity>,
    assetSales: List<AssetSaleEntity>,
    debts: List<DebtEntity>,
    bankTx: List<BankTransactionEntity>,
    settings: SettingsEntity?,
): LedgerState {
    val currency = settings?.currency ?: "₪"
    val pkgById = packages.associateBy { it.id }
    val resById = resellers.associateBy { it.id }
    val networkById = networks.associateBy { it.id }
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
    val revenueByNetwork = HashMap<String?, Double>()
    val costByNetwork = HashMap<String?, Double>()
    var grossRevenueTotal = 0.0
    val grossRevenueByNetwork = HashMap<String?, Double>()
    val monthPrefix = currentMonthPrefix()

    val allTx = cardTx.map { t ->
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
                pkgReceived[t.packageId] = (pkgReceived[t.packageId] ?: 0) + t.qty
                totalReceivedQty += t.qty
                label = "استلام من المزود"
                color = AmountColor.INFO
            }
            "resell" -> {
                val pct = t.resellerId?.let { pctFor(it, t.packageId) } ?: 0.0
                amount = resellAmount(pkg, t.qty, pct)
                totalRevenue += amount
                revenueByNetwork[netId] = (revenueByNetwork[netId] ?: 0.0) + amount
                val nominal = t.qty * pkgPrice
                grossRevenueTotal += nominal
                grossRevenueByNetwork[netId] = (grossRevenueByNetwork[netId] ?: 0.0) + nominal
                if (t.date.startsWith(monthPrefix)) monthRevenue += amount
                pkgDist[t.packageId] = (pkgDist[t.packageId] ?: 0) + t.qty
                totalDistQty += t.qty
                label = "تسليم لموزع"
                counterpart = t.resellerId?.let { resById[it]?.name } ?: ""
                color = AmountColor.SUCCESS
            }
            "return" -> {
                val pct = t.resellerId?.let { pctFor(it, t.packageId) } ?: 0.0
                amount = -resellAmount(pkg, t.qty, pct)
                totalRevenue += amount
                revenueByNetwork[netId] = (revenueByNetwork[netId] ?: 0.0) + amount
                val nominal = -(t.qty * pkgPrice)
                grossRevenueTotal += nominal
                grossRevenueByNetwork[netId] = (grossRevenueByNetwork[netId] ?: 0.0) + nominal
                if (t.date.startsWith(monthPrefix)) monthRevenue += amount
                pkgDist[t.packageId] = (pkgDist[t.packageId] ?: 0) - t.qty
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
            amount = amount, color = color, methodId = t.methodId,
        )
    }.sortedByDescending { it.date }

    val baseProfit = totalRevenue - totalProviderCost
    val networkExpenseTotal = expenses.filter { it.category == "network" }.sumOf { it.amount }
    val personalExpenseTotal = expenses.filter { it.category == "personal" }.sumOf { it.amount }
    val purchaseTotal = purchases.sumOf { it.amount }
    val assetsTotal = assets.sumOf { it.qty * it.price }
    val assetSaleTotal = assetSales.sumOf { it.salePrice }

    val partnerNetworksByPartner: Map<String, Set<String>> = partnerNetworks
        .groupBy { it.partnerId }
        .mapValues { (_, links) -> links.map { it.networkId }.toSet() }

    fun networkBaseProfit(ids: Set<String>): Double =
        ids.sumOf { (revenueByNetwork[it] ?: 0.0) - (costByNetwork[it] ?: 0.0) }

    fun globalBase(basis: String): Double = when (basis) {
        "gross" -> grossRevenueTotal
        "post_provider" -> grossRevenueTotal - totalProviderCost
        "post_expenses" -> baseProfit - networkExpenseTotal
        "full" -> baseProfit - networkExpenseTotal - purchaseTotal + assetSaleTotal
        else -> baseProfit // "post_distributor"
    }

    fun scopedBase(ids: Set<String>, basis: String): Double = when (basis) {
        "gross" -> ids.sumOf { grossRevenueByNetwork[it] ?: 0.0 }
        "post_provider" -> ids.sumOf { (grossRevenueByNetwork[it] ?: 0.0) - (costByNetwork[it] ?: 0.0) }
        "post_expenses" -> networkBaseProfit(ids) - networkExpenseTotal
        "full" -> networkBaseProfit(ids) - networkExpenseTotal - purchaseTotal + assetSaleTotal
        else -> networkBaseProfit(ids)
    }

    fun profitBasisLabel(basis: String): String = when (basis) {
        "gross" -> "من السعر الإجمالي"
        "post_provider" -> "بعد خصم المزود"
        "post_expenses" -> "بعد خصم المزود والموزع ومصاريف الشبكة"
        "full" -> "شريك كامل — بعد خصم المزود والموزع والمصاريف والمشتريات، وحصة من بيع الأصول"
        else -> "بعد خصم المزود والموزع"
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
    val partnerPctTotal = partners.filter { it.active }.sumOf { it.pct }
    val partnerShareTotal = partnerRows.sumOf { it.earned }

    val networkProfit = baseProfit - partnerShareTotal - networkExpenseTotal
    val overallBalance = networkProfit - personalExpenseTotal - purchaseTotal + assetSaleTotal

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
        PackageRow(
            p.id, p.name, p.price, p.providerPct, received, distributed, remaining, remaining < 0,
            p.networkId, p.networkId?.let { networkById[it]?.name } ?: "",
        )
    }

    val pmRows = methods.map { m ->
        val net = expenses.filter { it.methodId == m.id }.sumOf { it.amount } +
            purchases.filter { it.methodId == m.id }.sumOf { it.amount } +
            debts.filter { it.action == "settle" && it.methodId == m.id }.sumOf { it.amount } +
            allTx.filter { (it.type == "resell" || it.type == "return") && it.methodId == m.id }.sumOf { it.amount } +
            assetSales.filter { it.methodId == m.id }.sumOf { it.salePrice }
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
    assetSales.forEach { if (it.buyer.isNotEmpty()) counterpartySet.add(it.buyer) }
    val counterpartyList = counterpartySet.sorted()
    val assetCategoryList = assets.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()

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
    val assetById = assets.associateBy { it.id }
    val assetSaleRows = assetSales.map { s ->
        AssetSaleRow(s.id, s.assetId, assetById[s.assetId]?.name ?: "", s.date, isoToDmy(s.date), s.qty, s.salePrice, s.buyer, s.methodId)
    }

    val breakdown = listOf(
        BreakdownStep("إجمالي الإيرادات (بعد عمولات الموزعين)", totalRevenue, "", AmountColor.NEUTRAL, false),
        BreakdownStep("ناقص تكلفة المزود", totalProviderCost, "-", AmountColor.DANGER, false),
        BreakdownStep("= الربح الأساسي", baseProfit, "", AmountColor.NEUTRAL, true),
        BreakdownStep("ناقص حصص الشركاء", partnerShareTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("ناقص مصاريف تشغيل الشبكة", networkExpenseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("= ربح الشبكة", networkProfit, "", AmountColor.SUCCESS, true),
        BreakdownStep("ناقص المصاريف الشخصية", personalExpenseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("ناقص المشتريات", purchaseTotal, "-", AmountColor.DANGER, false),
        BreakdownStep("زائد عائد بيع أصول", assetSaleTotal, "+", AmountColor.SUCCESS, false),
        BreakdownStep("= الرصيد الفعلي", overallBalance, "", AmountColor.ACCENT, true),
    )

    return LedgerState(
        currency = currency,
        packages = packages, resellers = resellers, resellerOverrides = overridesByReseller,
        partners = partners, networks = networks, methods = methods, accounts = accounts,
        allTx = allTx, recentTx = allTx.take(4),
        totalRevenue = totalRevenue, totalProviderCost = totalProviderCost,
        totalReceivedQty = totalReceivedQty, totalDistQty = totalDistQty, monthRevenue = monthRevenue,
        baseProfit = baseProfit, partnerRows = partnerRows, partnerPctTotal = partnerPctTotal,
        partnerShareTotal = partnerShareTotal, networkExpenseTotal = networkExpenseTotal,
        personalExpenseTotal = personalExpenseTotal, purchaseTotal = purchaseTotal, assetsTotal = assetsTotal,
        assetSaleTotal = assetSaleTotal,
        networkProfit = networkProfit, overallBalance = overallBalance,
        totalOwedToUs = totalOwedToUs, totalOwedByUs = totalOwedByUs,
        debtRowsToUs = debtRowsToUs, debtRowsByUs = debtRowsByUs,
        pkgRows = pkgRows, pmRows = pmRows, allocatedTotal = allocatedTotal, unallocated = unallocated,
        counterpartyList = counterpartyList, assetCategoryList = assetCategoryList, dupCount = dupCount, bankRows = bankRows,
        bankIn = bankIn, bankOut = bankOut, expenseRows = expenseRows, purchaseRows = purchaseRows,
        assetRows = assetRows, assetSaleRows = assetSaleRows, breakdown = breakdown, rawDebts = debts, rawBank = bankTx,
        rawCardTx = cardTx, rawExpenses = expenses, rawPurchases = purchases, rawAssets = assets, rawAssetSales = assetSales,
        rawPartnerNetworks = partnerNetworks,
    )
}
