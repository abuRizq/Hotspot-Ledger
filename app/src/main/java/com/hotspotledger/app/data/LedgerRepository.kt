package com.hotspotledger.app.data

import androidx.room.withTransaction
import com.hotspotledger.app.data.report.ReportPeriod
import com.hotspotledger.app.data.report.aggregateWaterfall
import com.hotspotledger.app.data.report.breakdownSteps
import com.hotspotledger.app.data.report.computeCardTx
import com.hotspotledger.app.data.report.resellAmountOf
import com.hotspotledger.app.data.report.resellPctFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
        db.categoryDao().observeAll(),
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
            categories = array[15] as List<CategoryEntity>,
            settings = array[16] as SettingsEntity?,
        )
    }
        // combine runs its transform in the *collector's* context, and the collector is
        // stateIn(viewModelScope) — i.e. Dispatchers.Main. Without this, the entire
        // computeLedgerState waterfall recomputed on the UI thread after every single write.
        .flowOn(Dispatchers.Default)

    // ---- writes ----

    suspend fun addCardTx(type: String, packageId: String, qty: Int, resellerId: String?, note: String, methodId: String?) = db.withTransaction {
        val txId = uid("t")
        val now = System.currentTimeMillis()
        var linkedDebtId: String? = null
        if ((type == "resell" || type == "return") && methodId == null && resellerId != null) {
            val pkg = db.packageDao().findById(packageId)
            val resellers = db.resellerDao().getAll()
            val overrides = db.resellerDao().getAllOverrides()
            val pct = resellPctFor(resellers, overrides, resellerId, packageId)
            val amount = resellAmount(pkg, qty, pct)
            val resellerName = resellers.firstOrNull { it.id == resellerId }?.name ?: resellerId
            val debtId = uid("d")
            val debtAction = if (type == "return") "settle" else "increase"
            db.debtDao().insert(DebtEntity(debtId, todayIso(), "to_us", debtAction, resellerName, amount, null, "cardtx:$txId", now, now))
            linkedDebtId = debtId
        }
        db.cardTransactionDao().insert(
            CardTransactionEntity(txId, todayIso(), type, packageId, qty, resellerId, note, methodId, linkedDebtId, now, now)
        )
    }

    suspend fun deleteCardTx(id: String) = db.withTransaction {
        db.cardTransactionDao().findById(id)?.linkedDebtId?.let {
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

    suspend fun deleteReseller(id: String) = db.withTransaction {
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

    suspend fun addPartner(name: String, pct: Double, active: Boolean, networkScope: String, networkIds: List<String>, profitBasis: String) = db.withTransaction {
        val id = uid("pa")
        db.partnerDao().insert(PartnerEntity(id, name, pct, active, networkScope, profitBasis))
        networkIds.forEach { db.partnerDao().insertNetworkLink(PartnerNetworkEntity(id, it)) }
    }

    suspend fun updatePartner(id: String, name: String, pct: Double, active: Boolean, networkScope: String, networkIds: List<String>, profitBasis: String) = db.withTransaction {
        db.partnerDao().insert(PartnerEntity(id, name, pct, active, networkScope, profitBasis))
        db.partnerDao().deleteNetworkLinksByPartner(id)
        networkIds.forEach { db.partnerDao().insertNetworkLink(PartnerNetworkEntity(id, it)) }
    }

    suspend fun setPartnerActive(id: String, active: Boolean) = db.partnerDao().setActive(id, active)

    suspend fun deletePartner(id: String) = db.withTransaction {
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

    /**
     * [categoryId] is the user-facing category; the legacy `category` column is derived from it
     * rather than passed in, which is what keeps the two columns from drifting apart.
     */
    suspend fun addExpense(categoryId: String?, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) {
        val now = System.currentTimeMillis()
        db.expenseDao().insert(
            ExpenseEntity(uid("e"), date, bucketFor(categoryId), desc, amount, counterparty, methodId, now, now, categoryId),
        )
    }

    suspend fun updateExpense(id: String, categoryId: String?, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) {
        val created = db.expenseDao().findById(id)?.createdAt ?: System.currentTimeMillis()
        db.expenseDao().insert(
            ExpenseEntity(
                id, date, bucketFor(categoryId), desc, amount, counterparty, methodId,
                created, System.currentTimeMillis(), categoryId,
            ),
        )
    }

    suspend fun deleteExpense(id: String) = db.expenseDao().deleteById(id)
    suspend fun putBackExpense(item: ExpenseEntity) = db.expenseDao().insert(item)

    suspend fun addPurchase(date: String, vendor: String, desc: String, amount: Double, qty: Int, category: String, methodId: String?) = db.withTransaction {
        val purchaseId = uid("u")
        val now = System.currentTimeMillis()
        val linkedDebtId = if (methodId == null) {
            val debtId = uid("d")
            db.debtDao().insert(DebtEntity(debtId, date, "by_us", "increase", vendor, amount, null, "purchase:$purchaseId", now, now))
            debtId
        } else null
        val categoryId = resolveAssetCategory(category)
        db.purchaseDao().insert(
            PurchaseEntity(purchaseId, date, vendor, desc, amount, methodId, linkedDebtId, now, now, categoryId),
        )
        val unitPrice = if (qty > 0) amount / qty else amount
        db.assetDao().insert(
            AssetEntity(uid("as"), desc, category, date, qty, unitPrice, purchaseId, vendor, categoryId),
        )
    }

    suspend fun updatePurchase(id: String, date: String, vendor: String, desc: String, amount: Double, methodId: String?, qty: Int, category: String) = db.withTransaction {
        val existing = db.purchaseDao().findById(id)
        val now = System.currentTimeMillis()
        val linkedDebtId = when {
            existing?.linkedDebtId != null -> existing.linkedDebtId
            methodId != null -> null
            else -> {
                val debtId = uid("d")
                db.debtDao().insert(DebtEntity(debtId, date, "by_us", "increase", vendor, amount, null, "purchase:$id", now, now))
                debtId
            }
        }
        val categoryId = resolveAssetCategory(category)
        db.purchaseDao().insert(
            PurchaseEntity(id, date, vendor, desc, amount, methodId, linkedDebtId, existing?.createdAt ?: now, now, categoryId),
        )
        val unitPrice = if (qty > 0) amount / qty else amount
        val existingAsset = db.assetDao().findByPurchaseId(id)
        val hasSales = existingAsset != null && db.assetSaleDao().existsForAsset(existingAsset.id)
        when {
            existingAsset == null -> db.assetDao().insert(AssetEntity(uid("as"), desc, category, date, qty, unitPrice, id, vendor, categoryId))
            hasSales -> db.assetDao().insert(existingAsset.copy(name = desc, category = category, date = date, price = unitPrice, vendor = vendor, categoryId = categoryId))
            else -> db.assetDao().insert(existingAsset.copy(name = desc, category = category, date = date, qty = qty, price = unitPrice, vendor = vendor, categoryId = categoryId))
        }
    }

    suspend fun deletePurchase(id: String) = db.withTransaction {
        val purchase = db.purchaseDao().findById(id) ?: return@withTransaction
        val linkedAsset = db.assetDao().findByPurchaseId(id)
        if (linkedAsset != null && !db.assetSaleDao().existsForAsset(linkedAsset.id)) {
            db.assetDao().deleteById(linkedAsset.id)
        }
        purchase.linkedDebtId?.let { db.debtDao().deleteById(it) }
        db.purchaseDao().deleteById(id)
    }

    suspend fun putBackPurchase(item: PurchaseEntity) = db.purchaseDao().insert(item)

    suspend fun addAsset(name: String, category: String, qty: Int, price: Double) {
        db.assetDao().insert(
            AssetEntity(uid("as"), name, category, todayIso(), qty, price, categoryId = resolveAssetCategory(category)),
        )
    }

    suspend fun updateAsset(id: String, name: String, category: String, qty: Int, price: Double, date: String) {
        val existing = db.assetDao().findById(id)
        db.assetDao().insert(
            AssetEntity(id, name, category, date, qty, price, existing?.purchaseId, existing?.vendor, resolveAssetCategory(category)),
        )
    }

    suspend fun deleteAsset(id: String) = db.assetDao().deleteById(id)
    suspend fun putBackAsset(item: AssetEntity) = db.assetDao().insert(item)

    suspend fun sellAsset(assetId: String, qty: Int, salePrice: Double, buyer: String, date: String, methodId: String?) = db.withTransaction {
        val asset = db.assetDao().findById(assetId) ?: return@withTransaction
        val soldQty = qty.coerceIn(0, asset.qty)
        if (soldQty <= 0) return@withTransaction
        val saleId = uid("sa")
        val now = System.currentTimeMillis()
        val linkedDebtId = if (methodId == null) {
            val debtId = uid("d")
            db.debtDao().insert(DebtEntity(debtId, date, "to_us", "increase", buyer, salePrice, null, "assetsale:$saleId", now, now))
            debtId
        } else null
        db.assetSaleDao().insert(AssetSaleEntity(saleId, assetId, date, soldQty, salePrice, buyer, methodId, linkedDebtId, now, now))
        db.assetDao().insert(asset.copy(qty = asset.qty - soldQty))
    }

    suspend fun deleteAssetSale(id: String) = db.withTransaction {
        val sale = db.assetSaleDao().findById(id) ?: return@withTransaction
        db.assetDao().findById(sale.assetId)?.let { asset ->
            db.assetDao().insert(asset.copy(qty = asset.qty + sale.qty))
        }
        sale.linkedDebtId?.let { db.debtDao().deleteById(it) }
        db.assetSaleDao().deleteById(id)
    }

    suspend fun putBackAssetSale(item: AssetSaleEntity) = db.assetSaleDao().insert(item)

    suspend fun addDebt(direction: String, action: String, counterparty: String, amount: Double, methodId: String?, note: String) {
        val now = System.currentTimeMillis()
        db.debtDao().insert(DebtEntity(uid("d"), todayIso(), direction, action, counterparty, amount, methodId, note, now, now))
    }

    suspend fun updateDebt(id: String, direction: String, action: String, counterparty: String, amount: Double, date: String, methodId: String?, note: String) {
        val created = db.debtDao().findById(id)?.createdAt ?: System.currentTimeMillis()
        db.debtDao().insert(DebtEntity(id, date, direction, action, counterparty, amount, methodId, note, created, System.currentTimeMillis()))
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
        val current = db.virtualAccountDao().findById(id) ?: return
        db.virtualAccountDao().update(current.copy(name = name, note = note))
    }

    suspend fun deleteVirtualAccount(id: String) = db.virtualAccountDao().deleteById(id)
    suspend fun putBackVirtualAccount(item: VirtualAccountEntity) = db.virtualAccountDao().insert(item)

    suspend fun deleteBankTx(id: String) = db.bankTransactionDao().deleteById(id)
    suspend fun putBackBankTx(item: BankTransactionEntity) = db.bankTransactionDao().insert(item)

    suspend fun moveVirtualAccount(type: String, accountId: String, targetId: String?, amount: Double) = db.withTransaction {
        // Simple read-modify-write; fine at this data scale (a handful of accounts).
        // The transaction matters for "transfer", which debits one account and credits another.
        val current = db.virtualAccountDao().getAll()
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

    suspend fun addCategory(name: String, kind: String, bucket: String): String {
        val id = uid("cat")
        val order = db.categoryDao().getAll().count { it.kind == kind }
        db.categoryDao().insert(CategoryEntity(id, name, kind, bucket, null, order, false))
        return id
    }

    suspend fun updateCategory(id: String, name: String, bucket: String) {
        val existing = db.categoryDao().findById(id) ?: return
        db.categoryDao().insert(existing.copy(name = name, bucket = bucket))
    }

    /**
     * Archiving, not deleting — see [CategoryDao.archive]. Rows already filed under it keep
     * pointing at it, and the profit waterfall keeps working, because each expense also stores
     * the bucket this category resolved to at the time it was written.
     */
    suspend fun archiveCategory(id: String) = db.categoryDao().archive(id)

    suspend fun unarchiveCategory(id: String) = db.categoryDao().unarchive(id)

    /**
     * The legacy `expenses.category` value a category rolls up to.
     *
     * Falls back to "personal" so an expense can never silently land in the network bucket and
     * inflate a partner payout: the conservative direction is the one that does not pay out.
     */
    /**
     * Maps the free-text asset category the sheet still collects onto a real category row,
     * creating it the first time a name is seen. Keeps the two representations in step while
     * the asset form remains a text field.
     */
    private suspend fun resolveAssetCategory(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val existing = db.categoryDao().getAll().firstOrNull { it.kind == "asset" && it.name == trimmed }
        if (existing != null) return existing.id
        return addCategory(trimmed, "asset", "")
    }

    private suspend fun bucketFor(categoryId: String?): String =
        categoryId?.let { db.categoryDao().findById(it)?.bucket }?.ifBlank { null } ?: "personal"

    suspend fun setCurrency(currency: String) = db.settingsDao().upsert(SettingsEntity(0, currency))

    suspend fun exportBackupJson(): String = coroutineScope {
        val packages = async { db.packageDao().getAll() }
        val resellers = async { db.resellerDao().getAll() }
        val resellerOverrides = async { db.resellerDao().getAllOverrides() }
        val partners = async { db.partnerDao().getAll() }
        val partnerNetworks = async { db.partnerDao().getAllNetworkLinks() }
        val networks = async { db.networkDao().getAll() }
        val paymentMethods = async { db.paymentMethodDao().getAll() }
        val virtualAccounts = async { db.virtualAccountDao().getAll() }
        val cardTransactions = async { db.cardTransactionDao().getAll() }
        val expenses = async { db.expenseDao().getAll() }
        val purchases = async { db.purchaseDao().getAll() }
        val assets = async { db.assetDao().getAll() }
        val assetSales = async { db.assetSaleDao().getAll() }
        val debts = async { db.debtDao().getAll() }
        val bankTransactions = async { db.bankTransactionDao().getAll() }
        val categories = async { db.categoryDao().getAll() }
        val settings = async { db.settingsDao().get() }
        val payload = BackupPayload(
            schemaVersion = DB_VERSION,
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
            categories = categories.await(),
            settings = settings.await(),
        )
        backupJson.encodeToString(payload)
    }

    suspend fun restoreBackupJson(json: String) {
        val payload = backupJson.decodeFromString<BackupPayload>(json)
        // Checked before the transaction opens, so a rejected payload touches nothing.
        if (payload.schemaVersion > DB_VERSION) {
            throw BackupTooNewException(payload.schemaVersion, DB_VERSION)
        }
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
            db.categoryDao().deleteAll()
            db.settingsDao().deleteAll()

            db.packageDao().insertAll(payload.packages)
            db.resellerDao().insertAll(payload.resellers)
            db.resellerDao().insertAllOverrides(payload.resellerOverrides)
            db.partnerDao().insertAll(payload.partners)
            db.partnerDao().insertAllNetworkLinks(payload.partnerNetworks)
            db.networkDao().insertAll(payload.networks)
            db.paymentMethodDao().insertAll(payload.paymentMethods)
            db.virtualAccountDao().insertAll(payload.virtualAccounts)
            // Payloads written before v5 carry no ordering columns; kotlinx.serialization
            // defaults them to 0, which would collapse every restored row into a single tie.
            // Deriving from each row's own date matches what MIGRATION_4_5 does in place.
            db.cardTransactionDao().insertAll(
                payload.cardTransactions.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.expenseDao().insertAll(
                payload.expenses.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.purchaseDao().insertAll(
                payload.purchases.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.assetDao().insertAll(payload.assets)
            db.assetSaleDao().insertAll(
                payload.assetSales.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.debtDao().insertAll(
                payload.debts.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.bankTransactionDao().insertAll(
                payload.bankTransactions.map { it.copy(createdAt = it.createdAt.orFromDate(it.date), updatedAt = it.updatedAt.orFromDate(it.date)) },
            )
            db.categoryDao().insertAll(payload.categories)
            payload.settings?.let { db.settingsDao().upsert(it) }
        }
    }
}

/** Keeps an already-recorded timestamp, or derives a day-accurate one from the row's own date. */
private fun Long.orFromDate(date: String): Long = if (this != 0L) this else isoDateToEpochMillis(date)

/** Both delegate to LedgerMath so write-time and read-time cannot diverge. */
private fun resellAmount(pkg: PackageEntity?, qty: Int, pct: Double): Double = resellAmountOf(pkg, qty, pct)

/**
 * Internal rather than private so the golden-master test can call it directly. AGP compiles the
 * unit-test source set as a friend of main, so `internal` is visible there without opening this
 * up to the rest of the app.
 */
internal fun computeLedgerState(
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
    categories: List<CategoryEntity>,
    settings: SettingsEntity?,
): LedgerState {
    val currency = settings?.currency ?: "₪"
    val networkById = networks.associateBy { it.id }
    val packageNameById = packages.associateBy({ it.id }, { it.name })
    val overridesByReseller: Map<String, List<ResellerOverrideRow>> = overrides
        .groupBy { it.resellerId }
        .mapValues { (_, ov) ->
            ov.map { ResellerOverrideRow(it.packageId, packageNameById[it.packageId] ?: it.packageId, it.pct) }
        }

    // The live state is simply the all-time report. Every figure below comes from the same
    // period-aware core the dated reports use, so the two can never disagree -- see LedgerMath.
    val card = computeCardTx(cardTx, packages, resellers, overrides, ReportPeriod.AllTime)
    val allTx = card.rows
    val agg = card.aggregate
    val waterfall = aggregateWaterfall(
        card = agg,
        partners = partners,
        partnerNetworks = partnerNetworks,
        networks = networks,
        expenses = expenses,
        purchases = purchases,
        assetSales = assetSales,
        period = ReportPeriod.AllTime,
    )

    // Same computation, narrowed to this month. `receive` never contributes to revenue in
    // either pass, so this stays the like-for-like figure the home screen has always shown.
    val monthRevenue = computeCardTx(
        cardTx, packages, resellers, overrides, ReportPeriod.month(currentMonthPrefix()),
    ).aggregate.totalRevenue

    // Inventory and asset value are balances, not flows: they are always all-time.
    val assetsTotal = assets.sumOf { it.qty * it.price }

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
        val received = agg.receivedQtyByPackage[p.id] ?: 0
        val distributed = agg.distributedQtyByPackage[p.id] ?: 0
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
    val unallocated = waterfall.overallBalance - allocatedTotal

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

    val categoryById = categories.associateBy { it.id }
    val expenseRows = expenses.sortedByDescending { it.date }.map {
        ExpenseRow(
            id = it.id, date = it.date, dmy = isoToDmy(it.date), category = it.category,
            // Prefer the user's own category name; fall back to the bucket label for rows the
            // migration could not attribute, so a row is never left with a blank category.
            categoryLabel = it.categoryId?.let { id -> categoryById[id]?.name }
                ?: if (it.category == "network") "مصروف شبكة" else "مصروف شخصي",
            categoryId = it.categoryId,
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

    val breakdown = breakdownSteps(waterfall)

    return LedgerState(
        currency = currency,
        categories = categories,
        packages = packages, resellers = resellers, resellerOverrides = overridesByReseller,
        partners = partners, networks = networks, methods = methods, accounts = accounts,
        allTx = allTx, recentTx = allTx.take(4),
        totalRevenue = waterfall.totalRevenue, totalProviderCost = waterfall.totalProviderCost,
        totalReceivedQty = agg.totalReceivedQty, totalDistQty = agg.totalDistQty, monthRevenue = monthRevenue,
        baseProfit = waterfall.baseProfit, partnerRows = waterfall.partnerRows,
        partnerPctTotal = waterfall.partnerPctTotal,
        partnerShareTotal = waterfall.partnerShareTotal, networkExpenseTotal = waterfall.networkExpenseTotal,
        personalExpenseTotal = waterfall.personalExpenseTotal, purchaseTotal = waterfall.purchaseTotal,
        assetsTotal = assetsTotal,
        assetSaleTotal = waterfall.assetSaleTotal,
        networkProfit = waterfall.networkProfit, overallBalance = waterfall.overallBalance,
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
