package com.hotspotledger.app.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hotspotledger.app.R
import com.hotspotledger.app.data.AppDatabase
import com.hotspotledger.app.data.BackupTooNewException
import com.hotspotledger.app.data.LedgerRepository
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.RegisterQuery
import com.hotspotledger.app.data.RegisterResult
import com.hotspotledger.app.data.ResellerOverrideEntity
import com.hotspotledger.app.data.applyQuery
import com.hotspotledger.app.data.buildRegister
import com.hotspotledger.app.data.seedIfEmpty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The ledger's screen state. The old ViewModel exposed a bare `StateFlow<LedgerState?>`
 * where null meant "loading", which left no way to represent failure — a repository error
 * simply left the spinner turning forever.
 */
sealed interface LedgerUiState {
    data object Loading : LedgerUiState
    data class Content(val state: LedgerState) : LedgerUiState
    data class Error(val cause: Throwable) : LedgerUiState
}

/** A one-shot message. Delivered through a channel so it is consumed exactly once. */
data class UserMessage(
    @StringRes val messageRes: Int,
    val undo: (suspend () -> Unit)? = null,
)

/**
 * Owns the ledger stream and every write.
 *
 * Deliberately carried over from the old implementation: the delete-then-undo mechanism,
 * including the hand-written variants that snapshot linked rows (a card transaction and its
 * debt, a purchase with its asset and debt, an asset sale and the stock it restores). That
 * logic was correct, and it matches how deletes are meant to feel here — immediate, with a
 * way back, and no confirmation dialog.
 */
class LedgerViewModel(private val repo: LedgerRepository) : ViewModel() {

    val uiState: StateFlow<LedgerUiState> = repo.state
        .map<LedgerState, LedgerUiState> { LedgerUiState.Content(it) }
        .catch { emit(LedgerUiState.Error(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerUiState.Loading)

    private val _messages = Channel<UserMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /**
     * The latest ledger snapshot, or null before the first emission.
     *
     * Undo snapshots come from here rather than from a fresh database read: LedgerState
     * already carries every raw entity list, so the row being deleted is in memory at the
     * moment the user taps delete. Reading it back afterwards would race the delete.
     */
    private fun currentState(): LedgerState? = (uiState.value as? LedgerUiState.Content)?.state

    // ---- activity register ---------------------------------------------------

    private val _registerQuery = MutableStateFlow(RegisterQuery())
    val registerQuery: StateFlow<RegisterQuery> = _registerQuery.asStateFlow()

    /**
     * The filtered register.
     *
     * The old screen ran `buildRegister` + `applyQuery` inside `remember` on the **main
     * thread**, re-sorting the whole list on every keystroke. Here that work happens on
     * [Dispatchers.Default], and typing is debounced so it does not re-sort per character.
     */
    @OptIn(FlowPreview::class)
    val registerResult: StateFlow<RegisterResult?> =
        combine(
            repo.state,
            _registerQuery.debounce { if (it.search.isBlank()) 0L else 200L },
        ) { state, query -> buildRegister(state) to query }
            .map { (rows, query) -> applyQuery(rows, query) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRegisterQuery(query: RegisterQuery) {
        _registerQuery.value = query
    }

    fun clearRegisterFilters() {
        _registerQuery.value = RegisterQuery()
    }

    // ---- write plumbing ------------------------------------------------------

    /**
     * Every write goes through here. The old ViewModel wrapped only `importBackup` in a
     * try/catch, so an exception anywhere else escaped `viewModelScope.launch` and took the
     * process down.
     */
    private fun write(
        @StringRes successRes: Int? = R.string.toast_saved,
        @StringRes failureRes: Int = R.string.toast_save_failed,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { successRes?.let { _messages.send(UserMessage(it)) } }
                .onFailure { _messages.send(UserMessage(failureRes)) }
        }
    }

    /** Delete now, offer a way back. No confirmation dialog, by design. */
    private fun deleteWithUndo(restore: suspend () -> Unit, delete: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { delete() }
                .onSuccess { _messages.send(UserMessage(R.string.toast_deleted, undo = restore)) }
                .onFailure { _messages.send(UserMessage(R.string.toast_delete_failed)) }
        }
    }

    // ---- card transactions ---------------------------------------------------

    fun addCardTx(type: String, packageId: String, qty: Int, resellerId: String?, note: String, methodId: String?) =
        write { repo.addCardTx(type, packageId, qty, resellerId, note, methodId) }

    fun deleteCardTx(id: String) {
        val state = currentState() ?: return
        val entity = state.rawCardTx.firstOrNull { it.id == id } ?: return
        val debt = entity.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        deleteWithUndo(
            restore = {
                repo.putBackCardTx(entity)
                debt?.let { repo.putBackDebt(it) }
            },
            delete = { repo.deleteCardTx(id) },
        )
    }

    // ---- packages / networks / resellers -------------------------------------

    fun addPackage(name: String, price: Double, providerPct: Double, networkId: String?) =
        write { repo.addPackage(name, price, providerPct, networkId) }

    fun updatePackage(id: String, name: String, price: Double, providerPct: Double, networkId: String?) =
        write { repo.updatePackage(id, name, price, providerPct, networkId) }

    fun deletePackage(id: String) {
        val entity = currentState()?.packages?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackPackage(entity) }, { repo.deletePackage(id) })
    }

    fun addNetwork(name: String) = write { repo.addNetwork(name) }

    fun updateNetwork(id: String, name: String) = write { repo.updateNetwork(id, name) }

    fun deleteNetwork(id: String) {
        val entity = currentState()?.networks?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackNetwork(entity) }, { repo.deleteNetwork(id) })
    }

    fun addReseller(name: String, phone: String, pct: Double) =
        write { repo.addReseller(name, phone, pct) }

    fun updateReseller(id: String, name: String, phone: String, pct: Double) =
        write { repo.updateReseller(id, name, phone, pct) }

    fun deleteReseller(id: String) {
        val state = currentState() ?: return
        val entity = state.resellers.firstOrNull { it.id == id } ?: return
        // A reseller's per-package commission overrides must come back with it.
        val overrides = state.resellerOverrides[id]
            ?.map { ResellerOverrideEntity(id, it.packageId, it.pct) }
            .orEmpty()
        deleteWithUndo({ repo.putBackReseller(entity, overrides) }, { repo.deleteReseller(id) })
    }

    fun addResellerOverride(resellerId: String, packageId: String, pct: Double) =
        write { repo.addResellerOverride(resellerId, packageId, pct) }

    fun deleteResellerOverride(resellerId: String, packageId: String) {
        val row = currentState()?.resellerOverrides?.get(resellerId)
            ?.firstOrNull { it.packageId == packageId } ?: return
        deleteWithUndo(
            { repo.addResellerOverride(resellerId, packageId, row.pct) },
            { repo.deleteResellerOverride(resellerId, packageId) },
        )
    }

    // ---- partners ------------------------------------------------------------

    fun addPartner(name: String, pct: Double, active: Boolean, scope: String, networkIds: List<String>, basis: String) =
        write { repo.addPartner(name, pct, active, scope, networkIds, basis) }

    fun updatePartner(id: String, name: String, pct: Double, active: Boolean, scope: String, networkIds: List<String>, basis: String) =
        write { repo.updatePartner(id, name, pct, active, scope, networkIds, basis) }

    fun setPartnerActive(id: String, active: Boolean) =
        write(successRes = null) { repo.setPartnerActive(id, active) }

    fun deletePartner(id: String) {
        val state = currentState() ?: return
        val entity = state.partners.firstOrNull { it.id == id } ?: return
        val networkIds = state.rawPartnerNetworks.filter { it.partnerId == id }.map { it.networkId }
        deleteWithUndo({ repo.putBackPartner(entity, networkIds) }, { repo.deletePartner(id) })
    }

    // ---- expenses / purchases / assets ---------------------------------------

    fun addExpense(categoryId: String?, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) =
        write { repo.addExpense(categoryId, date, desc, amount, counterparty, methodId) }

    fun updateExpense(id: String, categoryId: String?, date: String, desc: String, amount: Double, counterparty: String, methodId: String?) =
        write { repo.updateExpense(id, categoryId, date, desc, amount, counterparty, methodId) }

    fun deleteExpense(id: String) {
        val entity = currentState()?.rawExpenses?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackExpense(entity) }, { repo.deleteExpense(id) })
    }

    fun addPurchase(date: String, vendor: String, desc: String, amount: Double, qty: Int, category: String, methodId: String?) =
        write { repo.addPurchase(date, vendor, desc, amount, qty, category, methodId) }

    fun updatePurchase(id: String, date: String, vendor: String, desc: String, amount: Double, methodId: String?, qty: Int, category: String) =
        write { repo.updatePurchase(id, date, vendor, desc, amount, methodId, qty, category) }

    fun deletePurchase(id: String) {
        val state = currentState() ?: return
        val entity = state.rawPurchases.firstOrNull { it.id == id } ?: return
        // A purchase owns the asset it created, and a debt too if it was bought on credit.
        val asset = state.rawAssets.firstOrNull { it.purchaseId == id }
        val debt = entity.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        deleteWithUndo(
            {
                repo.putBackPurchase(entity)
                asset?.let { repo.putBackAsset(it) }
                debt?.let { repo.putBackDebt(it) }
            },
            { repo.deletePurchase(id) },
        )
    }

    fun addAsset(name: String, category: String, qty: Int, price: Double) =
        write { repo.addAsset(name, category, qty, price) }

    fun updateAsset(id: String, name: String, category: String, qty: Int, price: Double, date: String) =
        write { repo.updateAsset(id, name, category, qty, price, date) }

    fun deleteAsset(id: String) {
        val entity = currentState()?.rawAssets?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackAsset(entity) }, { repo.deleteAsset(id) })
    }

    fun sellAsset(assetId: String, qty: Int, salePrice: Double, buyer: String, date: String, methodId: String?) =
        write { repo.sellAsset(assetId, qty, salePrice, buyer, date, methodId) }

    fun deleteAssetSale(id: String) {
        val state = currentState() ?: return
        val sale = state.rawAssetSales.firstOrNull { it.id == id } ?: return
        // Putting the asset row back restores the stock the sale decremented.
        val asset = state.rawAssets.firstOrNull { it.id == sale.assetId }
        val debt = sale.linkedDebtId?.let { did -> state.rawDebts.firstOrNull { it.id == did } }
        deleteWithUndo(
            {
                repo.putBackAssetSale(sale)
                asset?.let { repo.putBackAsset(it) }
                debt?.let { repo.putBackDebt(it) }
            },
            { repo.deleteAssetSale(id) },
        )
    }

    // ---- debts / methods / accounts ------------------------------------------

    fun addDebt(direction: String, action: String, counterparty: String, amount: Double, methodId: String?, note: String) =
        write { repo.addDebt(direction, action, counterparty, amount, methodId, note) }

    fun updateDebt(id: String, direction: String, action: String, counterparty: String, amount: Double, date: String, methodId: String?, note: String) =
        write { repo.updateDebt(id, direction, action, counterparty, amount, date, methodId, note) }

    fun deleteDebt(id: String) {
        val entity = currentState()?.rawDebts?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackDebt(entity) }, { repo.deleteDebt(id) })
    }

    fun addPaymentMethod(name: String, kind: String) = write { repo.addPaymentMethod(name, kind) }

    fun updatePaymentMethod(id: String, name: String, kind: String) =
        write { repo.updatePaymentMethod(id, name, kind) }

    fun deletePaymentMethod(id: String) {
        val entity = currentState()?.methods?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackPaymentMethod(entity) }, { repo.deletePaymentMethod(id) })
    }

    fun addVirtualAccount(name: String, note: String) = write { repo.addVirtualAccount(name, note) }

    fun updateVirtualAccount(id: String, name: String, note: String) =
        write { repo.updateVirtualAccount(id, name, note) }

    fun deleteVirtualAccount(id: String) {
        val entity = currentState()?.accounts?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackVirtualAccount(entity) }, { repo.deleteVirtualAccount(id) })
    }

    fun moveVirtualAccount(type: String, accountId: String, targetId: String?, amount: Double) =
        write { repo.moveVirtualAccount(type, accountId, targetId, amount) }

    // ---- categories ----------------------------------------------------------
    // These have existed in the repository from the start with no UI caller at all, which
    // is why categories could not be created, renamed or archived from inside the app.

    fun addCategory(name: String, kind: String, bucket: String) =
        write { repo.addCategory(name, kind, bucket) }

    fun updateCategory(id: String, name: String, bucket: String) =
        write { repo.updateCategory(id, name, bucket) }

    fun archiveCategory(id: String) = write(successRes = null) { repo.archiveCategory(id) }

    fun unarchiveCategory(id: String) = write(successRes = null) { repo.unarchiveCategory(id) }

    // ---- bank ----------------------------------------------------------------

    fun setBankCounterparty(id: String, counterparty: String) =
        write(successRes = null) { repo.setBankCounterparty(id, counterparty) }

    fun deleteBankTx(id: String) {
        val entity = currentState()?.rawBank?.firstOrNull { it.id == id } ?: return
        deleteWithUndo({ repo.putBackBankTx(entity) }, { repo.deleteBankTx(id) })
    }

    // ---- settings / backup ---------------------------------------------------

    fun setCurrency(currency: String) = write(successRes = null) { repo.setCurrency(currency) }

    /**
     * Loads the demo ledger. `seedIfEmpty` has been in data/Seed.kt from the beginning and
     * was never called by anything, which is why a fresh install opened onto empty screens.
     */
    fun seedSampleData(db: AppDatabase) =
        write(successRes = R.string.onboarding_sample_loaded) { seedIfEmpty(db) }

    fun exportBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val json = repo.exportBackupJson()
                withContext(Dispatchers.IO) {
                    // The old version used `?.use { }` and then reported success
                    // unconditionally, so a null stream looked like a completed backup.
                    val stream = resolver.openOutputStream(uri)
                        ?: error("openOutputStream returned null for $uri")
                    stream.use { it.write(json.toByteArray()) }
                }
            }
            _messages.send(
                if (result.isSuccess) {
                    UserMessage(R.string.toast_backup_saved)
                } else {
                    UserMessage(R.string.toast_backup_export_failed)
                },
            )
        }
    }

    fun importBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            // Snapshot the current ledger first, so an unwanted import can be undone.
            val previous = runCatching { repo.exportBackupJson() }.getOrNull()
            val result = runCatching {
                val json = withContext(Dispatchers.IO) {
                    val stream = resolver.openInputStream(uri)
                        ?: error("openInputStream returned null for $uri")
                    stream.use { it.readBytes().decodeToString() }
                }
                repo.restoreBackupJson(json)
            }
            result.fold(
                onSuccess = {
                    _messages.send(
                        UserMessage(
                            R.string.toast_backup_imported,
                            undo = previous?.let { snapshot -> { repo.restoreBackupJson(snapshot) } },
                        ),
                    )
                },
                onFailure = { error ->
                    _messages.send(
                        UserMessage(
                            if (error is BackupTooNewException) {
                                R.string.toast_backup_too_new
                            } else {
                                R.string.toast_backup_import_failed
                            },
                        ),
                    )
                },
            )
        }
    }

    fun runUndo(undo: suspend () -> Unit) {
        viewModelScope.launch { runCatching { undo() } }
    }

    companion object {
        fun factory(repo: LedgerRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = LedgerViewModel(repo) as T
        }
    }
}
