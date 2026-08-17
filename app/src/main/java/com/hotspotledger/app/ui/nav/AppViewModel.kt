package com.hotspotledger.app.ui.nav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.hotspotledger.app.data.BankRow
import com.hotspotledger.app.data.LedgerRepository
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.todayIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    var detail by mutableStateOf<DetailRef?>(null)
        private set

    var toast by mutableStateOf<String?>(null)
        private set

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

    fun openSheet(kind: SheetKind, defaults: Map<String, String> = emptyMap()) {
        sheet = kind
        form.clear()
        form.putAll(defaults)
    }

    fun closeSheet() {
        sheet = null
        form.clear()
    }

    /** Mirrors openSheetForCurrent(): picks which add-sheet the header "+" opens, based on tab/segment. */
    fun openSheetForCurrent(currentPackageId: String?) {
        val kind = when (tab) {
            Tab.HOME -> SheetKind.CARD_TX
            Tab.CARDS -> when (cardsSeg) {
                CardsSeg.TX -> SheetKind.CARD_TX
                CardsSeg.PACKAGES -> SheetKind.PACKAGE
                CardsSeg.RESELLERS -> SheetKind.RESELLER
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
                currentPackageId?.let { put("tx_pkg", it) }
            }
            SheetKind.DEBT -> mapOf("d_direction" to "to_us", "d_action" to "increase")
            SheetKind.EXPENSE -> mapOf("e_category" to "network", "e_date" to todayIso())
            SheetKind.PURCHASE -> mapOf("u_date" to todayIso())
            SheetKind.PM -> mapOf("pm_kind" to "cash")
            else -> emptyMap()
        }
        openSheet(kind, defaults)
    }

    fun openVaMove(type: String) {
        openSheet(SheetKind.VA_MOVE, mapOf("vm_type" to type))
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
        viewModelScope.launch {
            repo.deleteCardTx(id)
            flashToast("تم الحذف")
        }
    }

    fun setBankCounterparty(id: String, counterparty: String) {
        viewModelScope.launch { repo.setBankCounterparty(id, counterparty) }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch { repo.setCurrency(currency) }
    }

    fun submitSheet(defaultPackageId: String?) {
        val kind = sheet ?: return
        val f = form
        viewModelScope.launch {
            when (kind) {
                SheetKind.CARD_TX -> repo.addCardTx(
                    type = f["tx_type"] ?: "receive",
                    packageId = f["tx_pkg"] ?: defaultPackageId ?: "",
                    qty = f["tx_qty"]?.toIntOrNull() ?: 0,
                    resellerId = f["tx_reseller"],
                    note = f["tx_note"] ?: "",
                )
                SheetKind.PACKAGE -> repo.addPackage(
                    name = f["p_name"]?.ifBlank { null } ?: "باقة جديدة",
                    price = f["p_price"]?.toDoubleOrNull() ?: 0.0,
                    providerPct = f["p_pct"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.RESELLER -> repo.addReseller(
                    name = f["r_name"]?.ifBlank { null } ?: "موزع جديد",
                    phone = f["r_phone"] ?: "",
                    pct = f["r_pct"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.PARTNER -> repo.addPartner(
                    name = f["pa_name"]?.ifBlank { null } ?: "شريك جديد",
                    pct = f["pa_pct"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.EXPENSE -> repo.addExpense(
                    category = f["e_category"] ?: "network",
                    date = f["e_date"]?.ifBlank { null } ?: todayIso(),
                    desc = f["e_desc"]?.ifBlank { null } ?: "مصروف",
                    amount = f["e_amount"]?.toDoubleOrNull() ?: 0.0,
                    counterparty = f["e_counterparty"] ?: "",
                    methodId = f["e_method"]?.ifBlank { null },
                )
                SheetKind.PURCHASE -> repo.addPurchase(
                    date = f["u_date"]?.ifBlank { null } ?: todayIso(),
                    vendor = f["u_vendor"]?.ifBlank { null } ?: "مورد",
                    desc = f["u_desc"] ?: "",
                    amount = f["u_amount"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.ASSET -> repo.addAsset(
                    name = f["as_name"]?.ifBlank { null } ?: "أصل جديد",
                    category = f["as_category"]?.ifBlank { null } ?: "عام",
                    qty = f["as_qty"]?.toIntOrNull() ?: 1,
                    price = f["as_price"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.DEBT -> repo.addDebt(
                    direction = f["d_direction"] ?: "to_us",
                    action = f["d_action"] ?: "increase",
                    counterparty = f["d_counterparty"]?.ifBlank { null } ?: "طرف",
                    amount = f["d_amount"]?.toDoubleOrNull() ?: 0.0,
                )
                SheetKind.PM -> repo.addPaymentMethod(
                    name = f["pm_name"]?.ifBlank { null } ?: "طريقة جديدة",
                    kind = f["pm_kind"] ?: "cash",
                )
                SheetKind.VA -> repo.addVirtualAccount(
                    name = f["va_name"]?.ifBlank { null } ?: "حساب جديد",
                    note = f["va_note"] ?: "",
                )
                SheetKind.VA_MOVE -> {
                    val accId = detail?.id ?: return@launch
                    repo.moveVirtualAccount(
                        type = f["vm_type"] ?: "allocate",
                        accountId = accId,
                        targetId = f["vm_target"],
                        amount = f["vm_amount"]?.toDoubleOrNull() ?: 0.0,
                    )
                }
            }
            closeSheet()
            flashToast("تم الحفظ")
        }
    }

    private var toastJob: kotlinx.coroutines.Job? = null
    private fun flashToast(message: String) {
        toastJob?.cancel()
        toast = message
        toastJob = viewModelScope.launch {
            delay(2000)
            toast = null
        }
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
