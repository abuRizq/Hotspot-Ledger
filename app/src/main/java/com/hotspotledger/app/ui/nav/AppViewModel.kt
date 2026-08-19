package com.hotspotledger.app.ui.nav

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.hotspotledger.app.data.AssetEntity
import com.hotspotledger.app.data.BankRow
import com.hotspotledger.app.data.CardTransactionEntity
import com.hotspotledger.app.data.DebtEntity
import com.hotspotledger.app.data.ExpenseEntity
import com.hotspotledger.app.data.LedgerRepository
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.NetworkEntity
import com.hotspotledger.app.data.PackageEntity
import com.hotspotledger.app.data.PartnerEntity
import com.hotspotledger.app.data.PaymentMethodEntity
import com.hotspotledger.app.data.PurchaseEntity
import com.hotspotledger.app.data.ResellerEntity
import com.hotspotledger.app.data.ResellerOverrideEntity
import com.hotspotledger.app.data.VirtualAccountEntity
import com.hotspotledger.app.data.todayIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mirrors the prototype's flat Component.state (support.js): one place holding
 * which tab/segment/screen is active, the open sheet + its form fields, the
 * open detail overlay, and the toast — matched 1:1 against the design's state
 * shape so behaviour stays faithful to the click-through prototype.
 */
class AppViewModel(private val repo: LedgerRepository) : ViewModel() {

    val ledgerState: StateFlow<LedgerState?> = repo.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    var tab by mutableStateOf(Tab.HOME)
    var cardsSeg by mutableStateOf(CardsSeg.TX)
    var moneySeg by mutableStateOf(MoneySeg.EXPENSES)
    var moreScreen by mutableStateOf(MoreScreen.MENU)
    var debtsSeg by mutableStateOf(DebtsSeg.TO_US)
    var txFilter by mutableStateOf(TxFilter.ALL)
    var breakdownOpen by mutableStateOf(false)
    var bankReviewOpen by mutableStateOf(false)

    var sheet by mutableStateOf<SheetKind?>(null)
        private set
    val form = mutableStateMapOf<String, String>()

    /** Non-null while the open sheet is editing an existing record (vs. creating a new one). */
    var editingId by mutableStateOf<String?>(null)
        private set

    /** Composite-key equivalent of [editingId] for reseller per-package overrides. */
    var editingOverridePackageId by mutableStateOf<String?>(null)
        private set

    /** The asset being sold while [SheetKind.ASSET_SALE] is open — [detail] can't be reused here since a non-null [detail] triggers a full-screen overlay. */
    var sellingAssetId by mutableStateOf<String?>(null)
        private set

    var detail by mutableStateOf<DetailRef?>(null)
        private set

    data class ToastState(val message: String, val hasUndo: Boolean = false)

    var toast by mutableStateOf<ToastState?>(null)
        private set

    private var pendingUndo: (suspend () -> Unit)? = null

    var statementCp by mutableStateOf<String?>(null)

    fun goTab(t: Tab) {
        tab = t
        detail = null
    }

    fun setField(key: String, value: String) {
        form[key] = value
    }

    fun toggleBreakdown() {
        breakdownOpen = !breakdownOpen
    }

    fun openDetail(type: DetailType, id: String) {
        detail = DetailRef(type, id)
    }

    fun closeDetail() {
        detail = null
    }

    fun openSheet(kind: SheetKind, defaults: Map<String, String> = emptyMap(), editingId: String? = null) {
        sheet = kind
        form.clear()
        form.putAll(defaults)
        this.editingId = editingId
        this.editingOverridePackageId = null
    }

    fun closeSheet() {
        sheet = null
        form.clear()
        editingId = null
        editingOverridePackageId = null
        sellingAssetId = null
    }

    /** Mirrors openSheetForCurrent(): picks which add-sheet the header "+" opens, based on tab/segment. */
    fun openSheetForCurrent(currentPackageId: String?) {
        val kind = when (tab) {
            Tab.HOME -> SheetKind.CARD_TX
            Tab.CARDS -> when (cardsSeg) {
                CardsSeg.TX -> SheetKind.CARD_TX
                CardsSeg.PACKAGES -> SheetKind.PACKAGE
                CardsSeg.RESELLERS -> SheetKind.RESELLER
                CardsSeg.NETWORKS -> SheetKind.NETWORK
            }
            Tab.MONEY -> when (moneySeg) {
                MoneySeg.EXPENSES -> SheetKind.EXPENSE
                MoneySeg.PURCHASES -> SheetKind.PURCHASE
                MoneySeg.ASSETS -> SheetKind.ASSET
                MoneySeg.DEBTS -> SheetKind.DEBT
                MoneySeg.METHODS -> SheetKind.PM
                MoneySeg.ACCOUNTS -> SheetKind.VA
            }
            Tab.MORE -> if (moreScreen == MoreScreen.PARTNERS) SheetKind.PARTNER else null
        } ?: return

        val defaults = when (kind) {
            SheetKind.CARD_TX -> buildMap {
                put("tx_type", "receive")
                put("tx_status", "paid")
                currentPackageId?.let { put("tx_pkg", it) }
            }
            SheetKind.DEBT -> mapOf("d_direction" to "to_us", "d_action" to "increase")
            SheetKind.EXPENSE -> mapOf("e_category" to "network", "e_date" to todayIso())
            SheetKind.PURCHASE -> mapOf("u_date" to todayIso(), "u_status" to "paid", "u_qty" to "1")
            SheetKind.PM -> mapOf("pm_kind" to "cash")
            else -> emptyMap()
        }
        openSheet(kind, defaults)
    }

    fun openSellAsset(asset: AssetEntity) {
        openSheet(
            SheetKind.ASSET_SALE,
            mapOf("sa_date" to todayIso(), "sa_qty" to asset.qty.toString(), "sa_status" to "paid"),
        )
        sellingAssetId = asset.id
    }

    fun openVaMove(type: String) {
        openSheet(SheetKind.VA_MOVE, mapOf("vm_type" to type))
    }

    fun openEditPackage(p: PackageEntity) {
        openSheet(
            SheetKind.PACKAGE,
            mapOf(
                "p_name" to p.name, "p_price" to p.price.toString(), "p_pct" to p.providerPct.toString(),
                "p_network" to (p.networkId ?: ""),
            ),
            editingId = p.id,
        )
    }

    fun openEditNetwork(n: NetworkEntity) {
        openSheet(SheetKind.NETWORK, mapOf("n_name" to n.name), editingId = n.id)
    }

    fun openEditReseller(r: ResellerEntity) {
        openSheet(
            SheetKind.RESELLER,
            mapOf("r_name" to r.name, "r_phone" to r.phone, "r_pct" to r.pct.toString()),
            editingId = r.id,
        )
    }

    fun openEditPartner(p: PartnerEntity) {
        val networkIds = ledgerState.value?.rawPartnerNetworks?.filter { it.partnerId == p.id }?.map { it.networkId }.orEmpty()
        openSheet(
            SheetKind.PARTNER,
            mapOf(
                "pa_name" to p.name, "pa_pct" to p.pct.toString(),
                "pa_scope" to p.networkScope, "pa_networks" to networkIds.joinToString(","),
                "pa_basis" to p.profitBasis,
            ),
            editingId = p.id,
        )
    }

    fun togglePartnerActive(id: String) {
        val current = ledgerState.value?.partners?.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { repo.setPartnerActive(id, !current.active) }
    }

    fun openEditExpense(e: ExpenseEntity) {
        openSheet(
            SheetKind.EXPENSE,
            mapOf(
                "e_category" to e.category, "e_date" to e.date, "e_desc" to e.desc,
                "e_amount" to e.amount.toString(), "e_counterparty" to e.counterparty,
                "e_method" to (e.methodId ?: ""),
            ),
            editingId = e.id,
        )
    }

    fun openEditPurchase(u: PurchaseEntity, linkedAsset: AssetEntity?) {
        openSheet(
            SheetKind.PURCHASE,
            mapOf(
                "u_date" to u.date, "u_vendor" to u.vendor, "u_desc" to u.desc,
                "u_amount" to u.amount.toString(), "u_method" to (u.methodId ?: ""),
                "u_status" to if (u.methodId != null) "paid" else "debt",
                "u_qty" to (linkedAsset?.qty?.toString() ?: "1"),
                "u_category" to (linkedAsset?.category ?: ""),
            ),
            editingId = u.id,
        )
    }

    fun openEditAsset(a: AssetEntity) {
        openSheet(
            SheetKind.ASSET,
            mapOf(
                "as_name" to a.name, "as_category" to a.category,
                "as_qty" to a.qty.toString(), "as_price" to a.price.toString(), "as_date" to a.date,
            ),
            editingId = a.id,
        )
    }

    fun openEditDebt(d: DebtEntity) {
        openSheet(
            SheetKind.DEBT,
            mapOf(
                "d_direction" to d.direction, "d_action" to d.action, "d_counterparty" to d.counterparty,
                "d_amount" to d.amount.toString(), "d_date" to d.date,
                "d_method" to (d.methodId ?: ""), "d_note" to d.note,
            ),
            editingId = d.id,
        )
    }

    fun openEditPaymentMethod(m: PaymentMethodEntity) {
        openSheet(SheetKind.PM, mapOf("pm_name" to m.name, "pm_kind" to m.kind), editingId = m.id)
    }

    fun openEditVirtualAccount(a: VirtualAccountEntity) {
        openSheet(SheetKind.VA, mapOf("va_name" to a.name, "va_note" to a.note), editingId = a.id)
    }

    fun openAddResellerOverride() {
        openSheet(SheetKind.RESELLER_OVERRIDE)
    }

    fun openEditResellerOverride(packageId: String, pct: Double) {
        openSheet(SheetKind.RESELLER_OVERRIDE, mapOf("ro_package" to packageId, "ro_pct" to pct.toString()))
        editingOverridePackageId = packageId
    }

    fun convertBankToExpense(row: BankRow) {
        openSheet(
            SheetKind.EXPENSE,
            mapOf(
                "e_category" to "network",
                "e_date" to row.date,
                "e_desc" to row.desc,
                "e_amount" to row.amount.toString(),
                "e_counterparty" to row.counterparty,
            ),
        )
    }

    fun startBankImport() {
        bankReviewOpen = true
    }

    fun deleteCardTx(id: String) {
        val state = ledgerState.value ?: return
        val entity = state.rawCardTx.firstOrNull { it.id == id } ?: return
        val debt = entity.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        viewModelScope.launch {
            repo.deleteCardTx(id)
            flashUndoToast("تم الحذف") {
                repo.putBackCardTx(entity)
                debt?.let { repo.putBackDebt(it) }
            }
        }
    }

    /** Looks up the entity, deletes it, and arms the undo toast to reinsert it — shared by every single-entity delete below. */
    private fun <T> deleteWithUndo(id: String, lookup: (LedgerState) -> T?, delete: suspend (String) -> Unit, putBack: suspend (T) -> Unit) {
        val entity = ledgerState.value?.let(lookup) ?: return
        viewModelScope.launch {
            delete(id)
            flashUndoToast("تم الحذف") { putBack(entity) }
        }
    }

    fun deletePackage(id: String) =
        deleteWithUndo(id, { it.packages.firstOrNull { p -> p.id == id } }, repo::deletePackage, repo::putBackPackage)

    fun deleteNetwork(id: String) =
        deleteWithUndo(id, { it.networks.firstOrNull { n -> n.id == id } }, repo::deleteNetwork, repo::putBackNetwork)

    fun deleteReseller(id: String) {
        val state = ledgerState.value ?: return
        val entity = state.resellers.firstOrNull { it.id == id } ?: return
        val overrides = state.resellerOverrides[id]?.map { ResellerOverrideEntity(id, it.packageId, it.pct) }.orEmpty()
        viewModelScope.launch {
            repo.deleteReseller(id)
            flashUndoToast("تم الحذف") { repo.putBackReseller(entity, overrides) }
        }
    }

    fun deleteResellerOverride(resellerId: String, packageId: String) {
        val row = ledgerState.value?.resellerOverrides?.get(resellerId)?.firstOrNull { it.packageId == packageId } ?: return
        viewModelScope.launch {
            repo.deleteResellerOverride(resellerId, packageId)
            flashUndoToast("تم الحذف") { repo.addResellerOverride(resellerId, packageId, row.pct) }
        }
    }

    fun deletePartner(id: String) {
        val entity = ledgerState.value?.partners?.firstOrNull { it.id == id } ?: return
        val networkIds = ledgerState.value?.rawPartnerNetworks?.filter { it.partnerId == id }?.map { it.networkId }.orEmpty()
        viewModelScope.launch {
            repo.deletePartner(id)
            flashUndoToast("تم الحذف") { repo.putBackPartner(entity, networkIds) }
        }
    }

    fun deletePaymentMethod(id: String) =
        deleteWithUndo(id, { it.methods.firstOrNull { m -> m.id == id } }, repo::deletePaymentMethod, repo::putBackPaymentMethod)

    fun deleteVirtualAccount(id: String) =
        deleteWithUndo(id, { it.accounts.firstOrNull { a -> a.id == id } }, repo::deleteVirtualAccount, repo::putBackVirtualAccount)

    fun deleteExpense(id: String) =
        deleteWithUndo(id, { it.rawExpenses.firstOrNull { e -> e.id == id } }, repo::deleteExpense, repo::putBackExpense)

    fun deletePurchase(id: String) {
        val state = ledgerState.value ?: return
        val entity = state.rawPurchases.firstOrNull { it.id == id } ?: return
        val asset = state.rawAssets.firstOrNull { it.purchaseId == id }
        val debt = entity.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        viewModelScope.launch {
            repo.deletePurchase(id)
            flashUndoToast("تم الحذف") {
                repo.putBackPurchase(entity)
                asset?.let { repo.putBackAsset(it) }
                debt?.let { repo.putBackDebt(it) }
            }
        }
    }

    fun deleteAsset(id: String) =
        deleteWithUndo(id, { it.rawAssets.firstOrNull { a -> a.id == id } }, repo::deleteAsset, repo::putBackAsset)

    fun deleteAssetSale(id: String) {
        val state = ledgerState.value ?: return
        val sale = state.rawAssetSales.firstOrNull { it.id == id } ?: return
        val asset = state.rawAssets.firstOrNull { it.id == sale.assetId }
        val debt = sale.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        viewModelScope.launch {
            repo.deleteAssetSale(id)
            flashUndoToast("تم الحذف") {
                repo.putBackAssetSale(sale)
                asset?.let { repo.putBackAsset(it) }
                debt?.let { repo.putBackDebt(it) }
            }
        }
    }

    fun deleteDebt(id: String) =
        deleteWithUndo(id, { it.rawDebts.firstOrNull { d -> d.id == id } }, repo::deleteDebt, repo::putBackDebt)

    fun deleteBankTx(id: String) =
        deleteWithUndo(id, { it.rawBank.firstOrNull { b -> b.id == id } }, repo::deleteBankTx, repo::putBackBankTx)

    fun setBankCounterparty(id: String, counterparty: String) {
        viewModelScope.launch { repo.setBankCounterparty(id, counterparty) }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch { repo.setCurrency(currency) }
    }

    fun exportBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val json = repo.exportBackupJson()
            withContext(Dispatchers.IO) {
                resolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
            flashToast("تم حفظ النسخة الاحتياطية")
        }
    }

    fun importBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) {
                resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            } ?: return@launch
            try {
                val previousJson = repo.exportBackupJson()
                repo.restoreBackupJson(json)
                flashUndoToast("تم استيراد النسخة الاحتياطية") { repo.restoreBackupJson(previousJson) }
            } catch (e: Exception) {
                flashToast("فشل الاستيراد — تأكد من اختيار ملف نسخة احتياطية صالح")
            }
        }
    }

    fun submitSheet(defaultPackageId: String?) {
        val kind = sheet ?: return
        val f = form
        val id = editingId
        viewModelScope.launch {
            when (kind) {
                SheetKind.CARD_TX -> {
                    val type = f["tx_type"] ?: "receive"
                    val status = f["tx_status"] ?: "paid"
                    val methodId = if ((type == "resell" && status == "paid") || (type == "return" && status == "refund")) {
                        f["tx_method"]?.ifBlank { null }
                    } else null
                    repo.addCardTx(
                        type = type,
                        packageId = f["tx_pkg"] ?: defaultPackageId ?: "",
                        qty = f["tx_qty"]?.toIntOrNull() ?: 0,
                        resellerId = f["tx_reseller"],
                        note = f["tx_note"] ?: "",
                        methodId = methodId,
                    )
                }
                SheetKind.PACKAGE -> {
                    val name = f["p_name"]?.ifBlank { null } ?: "باقة جديدة"
                    val price = f["p_price"]?.toDoubleOrNull() ?: 0.0
                    val pct = f["p_pct"]?.toDoubleOrNull() ?: 0.0
                    val networkId = f["p_network"]?.ifBlank { null }
                    if (id != null) repo.updatePackage(id, name, price, pct, networkId) else repo.addPackage(name, price, pct, networkId)
                }
                SheetKind.RESELLER -> {
                    val name = f["r_name"]?.ifBlank { null } ?: "موزع جديد"
                    val phone = f["r_phone"] ?: ""
                    val pct = f["r_pct"]?.toDoubleOrNull() ?: 0.0
                    if (id != null) repo.updateReseller(id, name, phone, pct) else repo.addReseller(name, phone, pct)
                }
                SheetKind.PARTNER -> {
                    val name = f["pa_name"]?.ifBlank { null } ?: "شريك جديد"
                    val pct = f["pa_pct"]?.toDoubleOrNull() ?: 0.0
                    val scope = f["pa_scope"] ?: "all"
                    val networkIds = (f["pa_networks"] ?: "").split(",").filter { it.isNotBlank() }
                    val basis = f["pa_basis"] ?: "post_distributor"
                    val active = id?.let { existingId -> ledgerState.value?.partners?.firstOrNull { it.id == existingId }?.active } ?: true
                    if (id != null) repo.updatePartner(id, name, pct, active, scope, networkIds, basis)
                    else repo.addPartner(name, pct, active, scope, networkIds, basis)
                }
                SheetKind.NETWORK -> {
                    val name = f["n_name"]?.ifBlank { null } ?: "شبكة جديدة"
                    if (id != null) repo.updateNetwork(id, name) else repo.addNetwork(name)
                }
                SheetKind.EXPENSE -> {
                    val category = f["e_category"] ?: "network"
                    val date = f["e_date"]?.ifBlank { null } ?: todayIso()
                    val desc = f["e_desc"]?.ifBlank { null } ?: "مصروف"
                    val amount = f["e_amount"]?.toDoubleOrNull() ?: 0.0
                    val counterparty = f["e_counterparty"] ?: ""
                    val methodId = f["e_method"]?.ifBlank { null }
                    if (id != null) repo.updateExpense(id, category, date, desc, amount, counterparty, methodId)
                    else repo.addExpense(category, date, desc, amount, counterparty, methodId)
                }
                SheetKind.PURCHASE -> {
                    val date = f["u_date"]?.ifBlank { null } ?: todayIso()
                    val vendor = f["u_vendor"]?.ifBlank { null } ?: "مورد"
                    val desc = f["u_desc"] ?: ""
                    val amount = f["u_amount"]?.toDoubleOrNull() ?: 0.0
                    val qty = (f["u_qty"]?.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val category = f["u_category"]?.ifBlank { null } ?: "عام"
                    val status = f["u_status"] ?: "paid"
                    val methodId = if (status == "debt") null else f["u_method"]?.ifBlank { null }
                    if (id != null) repo.updatePurchase(id, date, vendor, desc, amount, methodId, qty, category)
                    else repo.addPurchase(date, vendor, desc, amount, qty, category, methodId)
                }
                SheetKind.ASSET -> {
                    val name = f["as_name"]?.ifBlank { null } ?: "أصل جديد"
                    val category = f["as_category"]?.ifBlank { null } ?: "عام"
                    val qty = f["as_qty"]?.toIntOrNull() ?: 1
                    val price = f["as_price"]?.toDoubleOrNull() ?: 0.0
                    if (id != null) repo.updateAsset(id, name, category, qty, price, f["as_date"]?.ifBlank { null } ?: todayIso())
                    else repo.addAsset(name, category, qty, price)
                }
                SheetKind.ASSET_SALE -> {
                    val assetId = sellingAssetId ?: return@launch
                    val status = f["sa_status"] ?: "paid"
                    repo.sellAsset(
                        assetId = assetId,
                        qty = f["sa_qty"]?.toIntOrNull() ?: 1,
                        salePrice = f["sa_price"]?.toDoubleOrNull() ?: 0.0,
                        buyer = f["sa_buyer"]?.ifBlank { null } ?: "مشترٍ",
                        date = f["sa_date"]?.ifBlank { null } ?: todayIso(),
                        methodId = if (status == "debt") null else f["sa_method"]?.ifBlank { null },
                    )
                }
                SheetKind.DEBT -> {
                    val direction = f["d_direction"] ?: "to_us"
                    val action = f["d_action"] ?: "increase"
                    val counterparty = f["d_counterparty"]?.ifBlank { null } ?: "طرف"
                    val amount = f["d_amount"]?.toDoubleOrNull() ?: 0.0
                    val methodId = if (action == "settle") f["d_method"]?.ifBlank { null } else null
                    if (id != null) {
                        repo.updateDebt(
                            id, direction, action, counterparty, amount,
                            date = f["d_date"]?.ifBlank { null } ?: todayIso(),
                            methodId = methodId,
                            note = f["d_note"] ?: "",
                        )
                    } else repo.addDebt(direction, action, counterparty, amount, methodId, note = f["d_note"] ?: "")
                }
                SheetKind.PM -> {
                    val name = f["pm_name"]?.ifBlank { null } ?: "طريقة جديدة"
                    val pmKind = f["pm_kind"] ?: "cash"
                    if (id != null) repo.updatePaymentMethod(id, name, pmKind) else repo.addPaymentMethod(name, pmKind)
                }
                SheetKind.VA -> {
                    val name = f["va_name"]?.ifBlank { null } ?: "حساب جديد"
                    val note = f["va_note"] ?: ""
                    if (id != null) repo.updateVirtualAccount(id, name, note) else repo.addVirtualAccount(name, note)
                }
                SheetKind.VA_MOVE -> {
                    val accId = detail?.id ?: return@launch
                    repo.moveVirtualAccount(
                        type = f["vm_type"] ?: "allocate",
                        accountId = accId,
                        targetId = f["vm_target"],
                        amount = f["vm_amount"]?.toDoubleOrNull() ?: 0.0,
                    )
                }
                SheetKind.RESELLER_OVERRIDE -> {
                    val resellerId = detail?.id ?: return@launch
                    val packageId = editingOverridePackageId ?: f["ro_package"] ?: return@launch
                    repo.addResellerOverride(resellerId, packageId, f["ro_pct"]?.toDoubleOrNull() ?: 0.0)
                }
            }
            closeSheet()
            flashToast("تم الحفظ")
        }
    }

    private var toastJob: kotlinx.coroutines.Job? = null
    private fun flashToast(message: String, durationMs: Long = 2000, hasUndo: Boolean = false) {
        toastJob?.cancel()
        if (!hasUndo) pendingUndo = null
        toast = ToastState(message, hasUndo)
        toastJob = viewModelScope.launch {
            delay(durationMs)
            toast = null
            if (hasUndo) pendingUndo = null
        }
    }

    private fun flashUndoToast(message: String, restore: suspend () -> Unit) {
        pendingUndo = restore
        flashToast(message, durationMs = 5000, hasUndo = true)
    }

    fun performUndo() {
        val undo = pendingUndo ?: return
        pendingUndo = null
        toastJob?.cancel()
        toast = null
        viewModelScope.launch { undo() }
    }

    companion object {
        fun factory(repo: LedgerRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    @Suppress("UNCHECKED_CAST")
                    return AppViewModel(repo) as T
                }
            }
    }
}
