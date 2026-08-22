package com.hotspotledger.app.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerSelectField
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.forms.CardTxForm
import com.hotspotledger.app.ui.forms.CategoryForm
import com.hotspotledger.app.ui.forms.DebtForm
import com.hotspotledger.app.ui.forms.ExpenseForm
import com.hotspotledger.app.ui.forms.AssetForm
import com.hotspotledger.app.ui.forms.AssetSaleForm
import com.hotspotledger.app.ui.forms.Field
import com.hotspotledger.app.ui.forms.FieldError
import com.hotspotledger.app.ui.forms.NetworkForm
import com.hotspotledger.app.ui.forms.PackageForm
import com.hotspotledger.app.ui.forms.PartnerForm
import com.hotspotledger.app.ui.forms.PaymentMethodForm
import com.hotspotledger.app.ui.forms.PurchaseForm
import com.hotspotledger.app.ui.forms.ResellerForm
import com.hotspotledger.app.ui.forms.ResellerOverrideForm
import com.hotspotledger.app.ui.forms.VirtualAccountForm
import com.hotspotledger.app.ui.forms.VirtualAccountMoveForm
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone

@Composable
fun CardTxSheetBody(
    state: LedgerState,
    form: CardTxForm,
    errors: List<FieldError>,
    onChange: (CardTxForm) -> Unit,
) {
    val spacing = LocalSpacing.current
    val selectedPackage = state.packages.firstOrNull { it.id == form.packageId }
    val selectedReseller = state.resellers.firstOrNull { it.id == form.resellerId }

    ChoiceRow(
        label = stringResource(R.string.tx_type),
        options = listOf(
            "receive" to stringResource(R.string.tx_receive),
            "resell" to stringResource(R.string.tx_resell),
            "direct" to stringResource(R.string.tx_direct),
            "return" to stringResource(R.string.tx_return),
        ),
        selected = form.type,
        onSelect = { onChange(form.copy(type = it)) },
    )

    LedgerSelectField(
        selected = selectedPackage,
        options = state.packages,
        label = stringResource(R.string.field_package),
        itemLabel = { it.name },
        onSelect = { onChange(form.copy(packageId = it.id)) },
        placeholder = stringResource(R.string.select_package),
        error = errors.forFieldMessage(Field.PACKAGE),
    )

    FormNumberField(
        value = form.qty,
        onValueChange = { onChange(form.copy(qty = it)) },
        label = stringResource(R.string.field_quantity),
        field = Field.QTY,
        errors = errors,
    )

    Reveal(form.needsReseller) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            LedgerSelectField(
                selected = selectedReseller,
                options = state.resellers,
                label = stringResource(R.string.field_reseller),
                itemLabel = { it.name },
                onSelect = { onChange(form.copy(resellerId = it.id)) },
                placeholder = stringResource(R.string.select_reseller),
                error = errors.forFieldMessage(Field.RESELLER),
            )
            ChoiceRow(
                label = stringResource(R.string.field_payment_method),
                options = listOf(
                    "paid" to stringResource(R.string.paid_upfront),
                    "credit" to stringResource(R.string.paid_on_credit),
                ),
                selected = if (form.paid) "paid" else "credit",
                onSelect = { onChange(form.copy(paid = it == "paid", methodId = null)) },
            )
            Reveal(form.paid) {
                MethodPicker(
                    state = state,
                    selectedId = form.methodId,
                    onSelect = { onChange(form.copy(methodId = it)) },
                )
            }
        }
    }

    FormTextField(
        value = form.note,
        onValueChange = { onChange(form.copy(note = it)) },
        label = stringResource(R.string.field_note),
        field = Field.DESC,
        errors = emptyList(),
    )

    // Live preview of what this movement is worth, using the same commission resolution the
    // ledger itself uses, so the number shown is the number that will be recorded.
    val qty = form.qty.toIntOrNull() ?: 0
    if (selectedPackage != null && qty > 0) {
        val preview = when (form.type) {
            "receive" -> qty * selectedPackage.price * selectedPackage.providerPct / 100.0
            "direct" -> qty * selectedPackage.price
            else -> selectedReseller?.let {
                val pct = state.pctFor(it.id, selectedPackage.id)
                val nominal = qty * selectedPackage.price
                nominal - nominal * pct / 100.0
            } ?: 0.0
        }
        LedgerCard {
            SectionLabel(
                stringResource(
                    when (form.type) {
                        "receive" -> R.string.tx_expected_cost
                        "return" -> R.string.tx_refund_amount
                        else -> R.string.tx_expected_revenue
                    },
                ),
            )
            AmountText(
                amount = preview,
                currency = state.currency,
                tone = if (form.type == "receive") MoneyTone.Cost else MoneyTone.Revenue,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
fun PackageSheetBody(
    state: LedgerState,
    form: PackageForm,
    errors: List<FieldError>,
    onChange: (PackageForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    FormNumberField(
        value = form.price,
        onValueChange = { onChange(form.copy(price = it)) },
        label = stringResource(R.string.field_card_price),
        field = Field.PRICE,
        errors = errors,
    )
    FormNumberField(
        value = form.providerPct,
        onValueChange = { onChange(form.copy(providerPct = it)) },
        label = stringResource(R.string.field_provider_pct),
        field = Field.PROVIDER_PCT,
        errors = errors,
    )
    LedgerSelectField(
        selected = state.networks.firstOrNull { it.id == form.networkId },
        options = state.networks,
        label = stringResource(R.string.field_network_optional),
        itemLabel = { it.name },
        onSelect = { onChange(form.copy(networkId = it.id)) },
    )
}

@Composable
fun NetworkSheetBody(
    form: NetworkForm,
    errors: List<FieldError>,
    onChange: (NetworkForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
}

@Composable
fun ResellerSheetBody(
    form: ResellerForm,
    errors: List<FieldError>,
    onChange: (ResellerForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    FormTextField(
        value = form.phone,
        onValueChange = { onChange(form.copy(phone = it)) },
        label = stringResource(R.string.field_phone),
        field = Field.NAME,
        errors = emptyList(),
    )
    FormNumberField(
        value = form.pct,
        onValueChange = { onChange(form.copy(pct = it)) },
        label = stringResource(R.string.field_default_commission_pct),
        field = Field.PCT,
        errors = errors,
    )
}

@Composable
fun PartnerSheetBody(
    state: LedgerState,
    form: PartnerForm,
    errors: List<FieldError>,
    onChange: (PartnerForm) -> Unit,
) {
    val spacing = LocalSpacing.current

    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    FormNumberField(
        value = form.pct,
        onValueChange = { onChange(form.copy(pct = it)) },
        label = stringResource(R.string.field_partner_pct),
        field = Field.PCT,
        errors = errors,
    )

    ChoiceRow(
        label = stringResource(R.string.basis_scope),
        options = listOf(
            "all" to stringResource(R.string.basis_all_networks),
            "specific" to stringResource(R.string.basis_specific_networks),
        ),
        selected = form.networkScope,
        onSelect = { onChange(form.copy(networkScope = it)) },
    )

    Reveal(form.networkScope == "specific") {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            SectionLabel(stringResource(R.string.field_network))
            state.networks.forEach { network ->
                val selected = network.id in form.networkIds
                LedgerFilterChip(
                    selected = selected,
                    onClick = {
                        val next = form.networkIds.toMutableSet()
                        if (selected) next.remove(network.id) else next.add(network.id)
                        onChange(form.copy(networkIds = next))
                    },
                    label = network.name,
                )
            }
        }
    }

    // Which line of the waterfall the share is taken from. This materially changes what a
    // partner is paid, so all five options are spelled out rather than hidden behind a key.
    ChoiceRow(
        label = stringResource(R.string.basis_title),
        options = listOf(
            "gross" to stringResource(R.string.basis_gross),
            "post_provider" to stringResource(R.string.basis_post_provider),
            "post_distributor" to stringResource(R.string.basis_post_distributor),
            "post_expenses" to stringResource(R.string.basis_post_expenses),
            "full" to stringResource(R.string.basis_full),
        ),
        selected = form.profitBasis,
        onSelect = { onChange(form.copy(profitBasis = it)) },
    )
}

@Composable
fun ExpenseSheetBody(
    state: LedgerState,
    form: ExpenseForm,
    errors: List<FieldError>,
    onChange: (ExpenseForm) -> Unit,
) {
    val expenseCategories = state.categories.filter { it.kind == "expense" && !it.archived }

    LedgerSelectField(
        selected = expenseCategories.firstOrNull { it.id == form.categoryId },
        options = expenseCategories,
        label = stringResource(R.string.field_category),
        itemLabel = { it.name },
        onSelect = { onChange(form.copy(categoryId = it.id)) },
        placeholder = stringResource(R.string.select_category),
        error = errors.forFieldMessage(Field.CATEGORY),
    )
    FormDateField(
        value = form.date,
        onValueChange = { onChange(form.copy(date = it)) },
        errors = errors,
    )
    FormTextField(
        value = form.desc,
        onValueChange = { onChange(form.copy(desc = it)) },
        label = stringResource(R.string.field_description),
        field = Field.DESC,
        errors = errors,
    )
    FormNumberField(
        value = form.amount,
        onValueChange = { onChange(form.copy(amount = it)) },
        label = stringResource(R.string.field_amount),
        field = Field.AMOUNT,
        errors = errors,
    )
    FormSuggestField(
        value = form.counterparty,
        onValueChange = { onChange(form.copy(counterparty = it)) },
        label = stringResource(R.string.field_counterparty_optional),
        suggestions = state.counterpartyList,
        field = Field.COUNTERPARTY,
        errors = emptyList(),
    )
    MethodPicker(
        state = state,
        selectedId = form.methodId,
        onSelect = { onChange(form.copy(methodId = it)) },
    )
}

@Composable
fun PurchaseSheetBody(
    state: LedgerState,
    form: PurchaseForm,
    errors: List<FieldError>,
    onChange: (PurchaseForm) -> Unit,
) {
    FormDateField(
        value = form.date,
        onValueChange = { onChange(form.copy(date = it)) },
        errors = errors,
    )
    FormSuggestField(
        value = form.vendor,
        onValueChange = { onChange(form.copy(vendor = it)) },
        label = stringResource(R.string.field_vendor),
        suggestions = state.counterpartyList,
        field = Field.VENDOR,
        errors = errors,
    )
    FormTextField(
        value = form.desc,
        onValueChange = { onChange(form.copy(desc = it)) },
        label = stringResource(R.string.field_description),
        field = Field.DESC,
        errors = errors,
    )
    FormNumberField(
        value = form.amount,
        onValueChange = { onChange(form.copy(amount = it)) },
        label = stringResource(R.string.field_amount),
        field = Field.AMOUNT,
        errors = errors,
    )
    FormNumberField(
        value = form.qty,
        onValueChange = { onChange(form.copy(qty = it)) },
        label = stringResource(R.string.field_qty_to_assets),
        field = Field.QTY,
        errors = errors,
    )
    FormSuggestField(
        value = form.assetCategory,
        onValueChange = { onChange(form.copy(assetCategory = it)) },
        label = stringResource(R.string.field_asset_category),
        suggestions = state.assetCategoryList,
        field = Field.CATEGORY,
        errors = emptyList(),
    )
    ChoiceRow(
        label = stringResource(R.string.field_payment_method),
        options = listOf(
            "paid" to stringResource(R.string.paid_yes),
            "credit" to stringResource(R.string.paid_debt),
        ),
        selected = if (form.paid) "paid" else "credit",
        onSelect = { onChange(form.copy(paid = it == "paid", methodId = null)) },
    )
    Reveal(form.paid) {
        MethodPicker(
            state = state,
            selectedId = form.methodId,
            onSelect = { onChange(form.copy(methodId = it)) },
        )
    }
}

@Composable
fun AssetSheetBody(
    state: LedgerState,
    form: AssetForm,
    errors: List<FieldError>,
    onChange: (AssetForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    FormSuggestField(
        value = form.category,
        onValueChange = { onChange(form.copy(category = it)) },
        label = stringResource(R.string.field_category),
        suggestions = state.assetCategoryList,
        field = Field.CATEGORY,
        errors = emptyList(),
    )
    FormNumberField(
        value = form.qty,
        onValueChange = { onChange(form.copy(qty = it)) },
        label = stringResource(R.string.field_quantity),
        field = Field.QTY,
        errors = errors,
    )
    FormNumberField(
        value = form.price,
        onValueChange = { onChange(form.copy(price = it)) },
        label = stringResource(R.string.field_unit_price),
        field = Field.PRICE,
        errors = errors,
    )
}

@Composable
fun AssetSaleSheetBody(
    state: LedgerState,
    form: AssetSaleForm,
    errors: List<FieldError>,
    onChange: (AssetSaleForm) -> Unit,
) {
    LedgerCard {
        SectionLabel(form.assetName)
        Text(
            "${form.availableQty}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    FormDateField(
        value = form.date,
        onValueChange = { onChange(form.copy(date = it)) },
        errors = errors,
    )
    FormSuggestField(
        value = form.buyer,
        onValueChange = { onChange(form.copy(buyer = it)) },
        label = stringResource(R.string.field_buyer),
        suggestions = state.counterpartyList,
        field = Field.BUYER,
        errors = errors,
    )
    FormNumberField(
        value = form.qty,
        onValueChange = { onChange(form.copy(qty = it)) },
        label = stringResource(R.string.field_qty_sold),
        field = Field.QTY,
        errors = errors,
    )
    FormNumberField(
        value = form.salePrice,
        onValueChange = { onChange(form.copy(salePrice = it)) },
        label = stringResource(R.string.field_sale_price_total),
        field = Field.PRICE,
        errors = errors,
    )
    ChoiceRow(
        label = stringResource(R.string.field_payment_method),
        options = listOf(
            "paid" to stringResource(R.string.paid_yes),
            "credit" to stringResource(R.string.paid_debt),
        ),
        selected = if (form.paid) "paid" else "credit",
        onSelect = { onChange(form.copy(paid = it == "paid", methodId = null)) },
    )
    Reveal(form.paid) {
        MethodPicker(
            state = state,
            selectedId = form.methodId,
            onSelect = { onChange(form.copy(methodId = it)) },
        )
    }
}

@Composable
fun DebtSheetBody(
    state: LedgerState,
    form: DebtForm,
    errors: List<FieldError>,
    onChange: (DebtForm) -> Unit,
) {
    ChoiceRow(
        label = stringResource(R.string.debt_direction),
        options = listOf(
            "to_us" to stringResource(R.string.debt_to_us),
            "by_us" to stringResource(R.string.debt_by_us),
        ),
        selected = form.direction,
        onSelect = { onChange(form.copy(direction = it)) },
    )
    ChoiceRow(
        label = stringResource(R.string.field_amount),
        options = listOf(
            "increase" to stringResource(R.string.debt_increase),
            "settle" to stringResource(R.string.debt_settle),
        ),
        selected = form.action,
        onSelect = { onChange(form.copy(action = it)) },
    )
    FormSuggestField(
        value = form.counterparty,
        onValueChange = { onChange(form.copy(counterparty = it)) },
        label = stringResource(R.string.field_counterparty),
        suggestions = state.counterpartyList,
        field = Field.COUNTERPARTY,
        errors = errors,
    )
    FormNumberField(
        value = form.amount,
        onValueChange = { onChange(form.copy(amount = it)) },
        label = stringResource(R.string.field_amount),
        field = Field.AMOUNT,
        errors = errors,
    )
    Reveal(form.isSettlement) {
        MethodPicker(
            state = state,
            selectedId = form.methodId,
            onSelect = { onChange(form.copy(methodId = it)) },
        )
    }
}

@Composable
fun PaymentMethodSheetBody(
    form: PaymentMethodForm,
    errors: List<FieldError>,
    onChange: (PaymentMethodForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    ChoiceRow(
        label = stringResource(R.string.field_payment_method),
        options = listOf(
            "cash" to stringResource(R.string.method_cash),
            "electronic" to stringResource(R.string.method_electronic),
        ),
        selected = form.kind,
        onSelect = { onChange(form.copy(kind = it)) },
    )
}

@Composable
fun VirtualAccountSheetBody(
    form: VirtualAccountForm,
    errors: List<FieldError>,
    onChange: (VirtualAccountForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    FormTextField(
        value = form.note,
        onValueChange = { onChange(form.copy(note = it)) },
        label = stringResource(R.string.field_note),
        field = Field.DESC,
        errors = emptyList(),
    )
}

@Composable
fun VirtualAccountMoveSheetBody(
    state: LedgerState,
    form: VirtualAccountMoveForm,
    errors: List<FieldError>,
    onChange: (VirtualAccountMoveForm) -> Unit,
) {
    ChoiceRow(
        label = stringResource(R.string.sheet_account_move),
        options = listOf(
            "allocate" to stringResource(R.string.va_allocate),
            "return" to stringResource(R.string.va_return),
            "transfer" to stringResource(R.string.va_transfer),
        ),
        selected = form.type,
        onSelect = { onChange(form.copy(type = it)) },
    )
    Reveal(form.isTransfer) {
        LedgerSelectField(
            selected = state.accounts.firstOrNull { it.id == form.targetAccountId },
            options = state.accounts.filter { it.id != form.accountId },
            label = stringResource(R.string.field_to_account),
            itemLabel = { it.name },
            onSelect = { onChange(form.copy(targetAccountId = it.id)) },
            error = errors.forFieldMessage(Field.ACCOUNT),
        )
    }
    FormNumberField(
        value = form.amount,
        onValueChange = { onChange(form.copy(amount = it)) },
        label = stringResource(R.string.field_amount),
        field = Field.AMOUNT,
        errors = errors,
    )
}

@Composable
fun ResellerOverrideSheetBody(
    state: LedgerState,
    form: ResellerOverrideForm,
    errors: List<FieldError>,
    onChange: (ResellerOverrideForm) -> Unit,
) {
    // Only packages without an override yet: adding a second one for the same package
    // would just overwrite the first.
    val taken = state.resellerOverrides[form.resellerId].orEmpty().map { it.packageId }.toSet()
    val available = state.packages.filter { it.id !in taken || it.id == form.packageId }

    LedgerSelectField(
        selected = state.packages.firstOrNull { it.id == form.packageId },
        options = available,
        label = stringResource(R.string.field_package),
        itemLabel = { it.name },
        onSelect = { onChange(form.copy(packageId = it.id)) },
        placeholder = stringResource(R.string.select_package),
        error = errors.forFieldMessage(Field.PACKAGE),
    )
    FormNumberField(
        value = form.pct,
        onValueChange = { onChange(form.copy(pct = it)) },
        label = stringResource(R.string.field_commission_pct),
        field = Field.PCT,
        errors = errors,
    )
}

@Composable
fun CategorySheetBody(
    form: CategoryForm,
    errors: List<FieldError>,
    onChange: (CategoryForm) -> Unit,
) {
    FormTextField(
        value = form.name,
        onValueChange = { onChange(form.copy(name = it)) },
        label = stringResource(R.string.field_name),
        field = Field.NAME,
        errors = errors,
    )
    ChoiceRow(
        label = stringResource(R.string.field_category),
        options = listOf(
            "expense" to stringResource(R.string.title_expenses),
            "purchase" to stringResource(R.string.title_purchases),
            "asset" to stringResource(R.string.title_assets),
        ),
        selected = form.kind,
        onSelect = { onChange(form.copy(kind = it)) },
    )
    // The bucket drives the waterfall: a "network" expense reduces partner-shareable
    // profit, a "personal" one does not.
    Reveal(form.kind == "expense") {
        ChoiceRow(
            label = stringResource(R.string.label_network_expenses),
            options = listOf(
                "network" to stringResource(R.string.label_network_expenses),
                "personal" to stringResource(R.string.label_personal_expenses),
            ),
            selected = form.bucket,
            onSelect = { onChange(form.copy(bucket = it)) },
        )
    }
}

/** Resolves a field's error to a display string, or null when the field is fine. */
@Composable
private fun List<FieldError>.forFieldMessage(field: String): String? =
    firstOrNull { it.field == field }?.let { error ->
        error.arg?.let { stringResource(error.messageRes, it) }
            ?: stringResource(error.messageRes)
    }
