package com.hotspotledger.app.ui.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.LedgerViewModel
import com.hotspotledger.app.ui.forms.AssetForm
import com.hotspotledger.app.ui.forms.AssetSaleForm
import com.hotspotledger.app.ui.forms.CardTxForm
import com.hotspotledger.app.ui.forms.CategoryForm
import com.hotspotledger.app.ui.forms.DebtForm
import com.hotspotledger.app.ui.forms.ExpenseForm
import com.hotspotledger.app.ui.forms.NetworkForm
import com.hotspotledger.app.ui.forms.PackageForm
import com.hotspotledger.app.ui.forms.PartnerForm
import com.hotspotledger.app.ui.forms.PaymentMethodForm
import com.hotspotledger.app.ui.forms.PurchaseForm
import com.hotspotledger.app.ui.forms.ResellerForm
import com.hotspotledger.app.ui.forms.ResellerOverrideForm
import com.hotspotledger.app.ui.forms.VirtualAccountForm
import com.hotspotledger.app.ui.forms.VirtualAccountMoveForm

/** Which editing sheet is open, and what it was seeded with. */
sealed interface SheetRequest {
    data object NewCardTx : SheetRequest
    data object NewPackage : SheetRequest
    data class EditPackage(val id: String) : SheetRequest
    data object NewNetwork : SheetRequest
    data class EditNetwork(val id: String) : SheetRequest
    data object NewReseller : SheetRequest
    data class EditReseller(val id: String) : SheetRequest
    data object NewPartner : SheetRequest
    data class EditPartner(val id: String) : SheetRequest
    data object NewExpense : SheetRequest
    data class EditExpense(val id: String) : SheetRequest
    data object NewPurchase : SheetRequest
    data class EditPurchase(val id: String) : SheetRequest
    data object NewAsset : SheetRequest
    data class EditAsset(val id: String) : SheetRequest
    data class SellAsset(val form: AssetSaleForm) : SheetRequest
    data class NewDebt(val form: DebtForm = DebtForm()) : SheetRequest
    data class EditDebt(val id: String) : SheetRequest
    data object NewPaymentMethod : SheetRequest
    data class EditPaymentMethod(val id: String) : SheetRequest
    data object NewVirtualAccount : SheetRequest
    data class EditVirtualAccount(val id: String) : SheetRequest
    data class MoveAccount(val accountId: String, val type: String) : SheetRequest
    data class NewResellerOverride(val resellerId: String) : SheetRequest
    data object NewCategory : SheetRequest
    data class EditCategory(val id: String) : SheetRequest
}

/**
 * Turns a [SheetRequest] into the right form, body and save call.
 *
 * Each branch owns one form type, so the compiler checks that the fields a sheet edits are
 * the fields its save actually writes. The old version funnelled all fourteen through one
 * untyped string map and a 130-line `when`.
 */
@Composable
fun SheetRouter(
    request: SheetRequest,
    state: LedgerState,
    viewModel: LedgerViewModel,
    onDismiss: () -> Unit,
) {
    when (request) {
        is SheetRequest.NewCardTx -> {
            var form by remember {
                mutableStateOf(CardTxForm(packageId = state.packages.firstOrNull()?.id))
            }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_card_tx_new),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.addCardTx(
                        type = form.type,
                        packageId = form.packageId.orEmpty(),
                        qty = form.qty.toIntOrNull() ?: 0,
                        resellerId = form.resellerId.takeIf { form.needsReseller },
                        note = form.note,
                        methodId = if (form.needsReseller && form.paid) form.methodId else null,
                    )
                    onDismiss()
                },
            ) { errors -> CardTxSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewPackage, is SheetRequest.EditPackage -> {
            val editing = request as? SheetRequest.EditPackage
            val existing = editing?.let { e -> state.packages.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        PackageForm(
                            name = it.name,
                            price = it.price.toLong().toString(),
                            providerPct = it.providerPct.toLong().toString(),
                            networkId = it.networkId,
                        )
                    } ?: PackageForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_package_edit else R.string.sheet_package_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val price = form.price.toDoubleOrNull() ?: 0.0
                    val pct = form.providerPct.toDoubleOrNull() ?: 0.0
                    if (editing != null) {
                        viewModel.updatePackage(editing.id, form.name, price, pct, form.networkId)
                    } else {
                        viewModel.addPackage(form.name, price, pct, form.networkId)
                    }
                    onDismiss()
                },
            ) { errors -> PackageSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewNetwork, is SheetRequest.EditNetwork -> {
            val editing = request as? SheetRequest.EditNetwork
            val existing = editing?.let { e -> state.networks.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(NetworkForm(name = existing?.name.orEmpty()))
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_network_edit else R.string.sheet_network_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    if (editing != null) {
                        viewModel.updateNetwork(editing.id, form.name)
                    } else {
                        viewModel.addNetwork(form.name)
                    }
                    onDismiss()
                },
            ) { errors -> NetworkSheetBody(form, errors) { form = it } }
        }

        is SheetRequest.NewReseller, is SheetRequest.EditReseller -> {
            val editing = request as? SheetRequest.EditReseller
            val existing = editing?.let { e -> state.resellers.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        ResellerForm(it.name, it.phone, it.pct.toLong().toString())
                    } ?: ResellerForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_reseller_edit else R.string.sheet_reseller_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val pct = form.pct.toDoubleOrNull() ?: 0.0
                    if (editing != null) {
                        viewModel.updateReseller(editing.id, form.name, form.phone, pct)
                    } else {
                        viewModel.addReseller(form.name, form.phone, pct)
                    }
                    onDismiss()
                },
            ) { errors -> ResellerSheetBody(form, errors) { form = it } }
        }

        is SheetRequest.NewPartner, is SheetRequest.EditPartner -> {
            val editing = request as? SheetRequest.EditPartner
            val existing = editing?.let { e -> state.partners.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let { partner ->
                        PartnerForm(
                            name = partner.name,
                            pct = partner.pct.toLong().toString(),
                            active = partner.active,
                            networkScope = partner.networkScope,
                            networkIds = state.rawPartnerNetworks
                                .filter { it.partnerId == partner.id }
                                .map { it.networkId }
                                .toSet(),
                            profitBasis = partner.profitBasis,
                        )
                    } ?: PartnerForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_partner_edit else R.string.sheet_partner_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val pct = form.pct.toDoubleOrNull() ?: 0.0
                    if (editing != null) {
                        viewModel.updatePartner(
                            editing.id, form.name, pct, form.active,
                            form.networkScope, form.networkIds.toList(), form.profitBasis,
                        )
                    } else {
                        viewModel.addPartner(
                            form.name, pct, form.active,
                            form.networkScope, form.networkIds.toList(), form.profitBasis,
                        )
                    }
                    onDismiss()
                },
            ) { errors -> PartnerSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewExpense, is SheetRequest.EditExpense -> {
            val editing = request as? SheetRequest.EditExpense
            val existing = editing?.let { e -> state.rawExpenses.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        ExpenseForm(
                            date = it.date,
                            categoryId = it.categoryId,
                            desc = it.desc,
                            amount = it.amount.toLong().toString(),
                            counterparty = it.counterparty,
                            methodId = it.methodId,
                        )
                    } ?: ExpenseForm(
                        categoryId = state.categories
                            .firstOrNull { it.kind == "expense" && !it.archived }?.id,
                    ),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_expense_edit else R.string.sheet_expense_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val amount = form.amount.toDoubleOrNull() ?: 0.0
                    if (editing != null) {
                        viewModel.updateExpense(
                            editing.id, form.categoryId, form.date, form.desc,
                            amount, form.counterparty, form.methodId,
                        )
                    } else {
                        viewModel.addExpense(
                            form.categoryId, form.date, form.desc,
                            amount, form.counterparty, form.methodId,
                        )
                    }
                    onDismiss()
                },
            ) { errors -> ExpenseSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewPurchase, is SheetRequest.EditPurchase -> {
            val editing = request as? SheetRequest.EditPurchase
            val existing = editing?.let { e -> state.rawPurchases.firstOrNull { it.id == e.id } }
            val linkedAsset = existing?.let { p ->
                state.rawAssets.firstOrNull { it.purchaseId == p.id }
            }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        PurchaseForm(
                            date = it.date,
                            vendor = it.vendor,
                            desc = it.desc,
                            amount = it.amount.toLong().toString(),
                            qty = (linkedAsset?.qty ?: 1).toString(),
                            assetCategory = linkedAsset?.category.orEmpty(),
                            paid = it.methodId != null,
                            methodId = it.methodId,
                            categoryId = it.categoryId,
                        )
                    } ?: PurchaseForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_purchase_edit else R.string.sheet_purchase_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val amount = form.amount.toDoubleOrNull() ?: 0.0
                    val qty = form.qty.toIntOrNull() ?: 1
                    val method = if (form.paid) form.methodId else null
                    if (editing != null) {
                        viewModel.updatePurchase(
                            editing.id, form.date, form.vendor, form.desc,
                            amount, method, qty, form.assetCategory,
                        )
                    } else {
                        viewModel.addPurchase(
                            form.date, form.vendor, form.desc,
                            amount, qty, form.assetCategory, method,
                        )
                    }
                    onDismiss()
                },
            ) { errors -> PurchaseSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewAsset, is SheetRequest.EditAsset -> {
            val editing = request as? SheetRequest.EditAsset
            val existing = editing?.let { e -> state.rawAssets.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        AssetForm(
                            name = it.name,
                            category = it.category,
                            date = it.date,
                            qty = it.qty.toString(),
                            price = it.price.toLong().toString(),
                        )
                    } ?: AssetForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_asset_edit else R.string.sheet_asset_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    val qty = form.qty.toIntOrNull() ?: 0
                    val price = form.price.toDoubleOrNull() ?: 0.0
                    if (editing != null) {
                        viewModel.updateAsset(
                            editing.id, form.name, form.category, qty, price, form.date,
                        )
                    } else {
                        viewModel.addAsset(form.name, form.category, qty, price)
                    }
                    onDismiss()
                },
            ) { errors -> AssetSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.SellAsset -> {
            var form by remember(request) { mutableStateOf(request.form) }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_asset_sale),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.sellAsset(
                        assetId = form.assetId,
                        qty = form.qty.toIntOrNull() ?: 0,
                        salePrice = form.salePrice.toDoubleOrNull() ?: 0.0,
                        buyer = form.buyer,
                        date = form.date,
                        methodId = if (form.paid) form.methodId else null,
                    )
                    onDismiss()
                },
            ) { errors -> AssetSaleSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewDebt -> {
            var form by remember(request) { mutableStateOf(request.form) }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_debt_new),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.addDebt(
                        direction = form.direction,
                        action = form.action,
                        counterparty = form.counterparty,
                        amount = form.amount.toDoubleOrNull() ?: 0.0,
                        methodId = if (form.isSettlement) form.methodId else null,
                        note = form.note,
                    )
                    onDismiss()
                },
            ) { errors -> DebtSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.EditDebt -> {
            val existing = state.rawDebts.firstOrNull { it.id == request.id }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        DebtForm(
                            date = it.date,
                            direction = it.direction,
                            action = it.action,
                            counterparty = it.counterparty,
                            amount = it.amount.toLong().toString(),
                            methodId = it.methodId,
                            note = it.note,
                        )
                    } ?: DebtForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_debt_edit),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.updateDebt(
                        id = request.id,
                        direction = form.direction,
                        action = form.action,
                        counterparty = form.counterparty,
                        amount = form.amount.toDoubleOrNull() ?: 0.0,
                        date = form.date,
                        methodId = if (form.isSettlement) form.methodId else null,
                        note = form.note,
                    )
                    onDismiss()
                },
            ) { errors -> DebtSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewPaymentMethod, is SheetRequest.EditPaymentMethod -> {
            val editing = request as? SheetRequest.EditPaymentMethod
            val existing = editing?.let { e -> state.methods.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let { PaymentMethodForm(it.name, it.kind) } ?: PaymentMethodForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_method_edit else R.string.sheet_method_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    if (editing != null) {
                        viewModel.updatePaymentMethod(editing.id, form.name, form.kind)
                    } else {
                        viewModel.addPaymentMethod(form.name, form.kind)
                    }
                    onDismiss()
                },
            ) { errors -> PaymentMethodSheetBody(form, errors) { form = it } }
        }

        is SheetRequest.NewVirtualAccount, is SheetRequest.EditVirtualAccount -> {
            val editing = request as? SheetRequest.EditVirtualAccount
            val existing = editing?.let { e -> state.accounts.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let { VirtualAccountForm(it.name, it.note) } ?: VirtualAccountForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_account_edit else R.string.sheet_account_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    if (editing != null) {
                        viewModel.updateVirtualAccount(editing.id, form.name, form.note)
                    } else {
                        viewModel.addVirtualAccount(form.name, form.note)
                    }
                    onDismiss()
                },
            ) { errors -> VirtualAccountSheetBody(form, errors) { form = it } }
        }

        is SheetRequest.MoveAccount -> {
            var form by remember(request) {
                mutableStateOf(
                    VirtualAccountMoveForm(accountId = request.accountId, type = request.type),
                )
            }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_account_move),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.moveVirtualAccount(
                        type = form.type,
                        accountId = form.accountId,
                        targetId = form.targetAccountId.takeIf { form.isTransfer },
                        amount = form.amount.toDoubleOrNull() ?: 0.0,
                    )
                    onDismiss()
                },
            ) { errors -> VirtualAccountMoveSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewResellerOverride -> {
            var form by remember(request) {
                mutableStateOf(ResellerOverrideForm(resellerId = request.resellerId))
            }
            LedgerFormSheet(
                title = stringResource(R.string.sheet_override_new),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    viewModel.addResellerOverride(
                        resellerId = form.resellerId,
                        packageId = form.packageId.orEmpty(),
                        pct = form.pct.toDoubleOrNull() ?: 0.0,
                    )
                    onDismiss()
                },
            ) { errors -> ResellerOverrideSheetBody(state, form, errors) { form = it } }
        }

        is SheetRequest.NewCategory, is SheetRequest.EditCategory -> {
            val editing = request as? SheetRequest.EditCategory
            val existing = editing?.let { e -> state.categories.firstOrNull { it.id == e.id } }
            var form by remember(existing) {
                mutableStateOf(
                    existing?.let {
                        CategoryForm(
                            name = it.name,
                            kind = it.kind,
                            bucket = it.bucket.ifBlank { "network" },
                        )
                    } ?: CategoryForm(),
                )
            }
            LedgerFormSheet(
                title = stringResource(
                    if (editing != null) R.string.sheet_category_edit else R.string.sheet_category_new,
                ),
                form = form,
                onDismiss = onDismiss,
                onSave = {
                    if (editing != null) {
                        viewModel.updateCategory(editing.id, form.name, form.bucket)
                    } else {
                        viewModel.addCategory(form.name, form.kind, form.bucket)
                    }
                    onDismiss()
                },
            ) { errors -> CategorySheetBody(form, errors) { form = it } }
        }
    }
}
