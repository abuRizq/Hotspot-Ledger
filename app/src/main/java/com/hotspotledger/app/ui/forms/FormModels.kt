package com.hotspotledger.app.ui.forms

import androidx.annotation.StringRes
import com.hotspotledger.app.R
import com.hotspotledger.app.data.todayIso

/**
 * Typed form state.
 *
 * The previous implementation held every field of all fourteen sheets as a `String` in a
 * single shared `mutableStateMapOf<String, String>`, keyed by prefix convention
 * (`tx_qty`, `e_amount`, ...), and coerced them in one 130-line `when`. Nothing was
 * validated: a blank amount silently became 0.0 and a blank name silently became
 * "باقة جديدة", so an empty form saved a real row for zero money without complaint.
 *
 * Each form is now its own type that knows how to validate itself, and the save button
 * stays disabled until it does.
 */

/** A validation failure bound to a specific field. */
data class FieldError(val field: String, @StringRes val messageRes: Int, val arg: Any? = null)

/** Field-name constants, so a typo in a key is a compile error rather than a silent miss. */
object Field {
    const val NAME = "name"
    const val AMOUNT = "amount"
    const val QTY = "qty"
    const val PRICE = "price"
    const val PCT = "pct"
    const val DATE = "date"
    const val DESC = "desc"
    const val PACKAGE = "package"
    const val RESELLER = "reseller"
    const val COUNTERPARTY = "counterparty"
    const val VENDOR = "vendor"
    const val BUYER = "buyer"
    const val CATEGORY = "category"
    const val METHOD = "method"
    const val ACCOUNT = "account"
    const val PROVIDER_PCT = "providerPct"
}

/** Every form implements this so the sheet host can treat them uniformly. */
sealed interface LedgerForm {
    fun validate(): List<FieldError>
    val isValid: Boolean get() = validate().isEmpty()
}

// ---- shared validators ------------------------------------------------------

internal fun requireText(field: String, value: String): FieldError? =
    if (value.isBlank()) FieldError(field, R.string.error_required) else null

internal fun requirePositiveNumber(field: String, raw: String): FieldError? {
    if (raw.isBlank()) return FieldError(field, R.string.error_required)
    val n = raw.toDoubleOrNull() ?: return FieldError(field, R.string.error_invalid_number)
    return if (n <= 0.0) FieldError(field, R.string.error_must_be_positive) else null
}

internal fun requireNumber(field: String, raw: String): FieldError? {
    if (raw.isBlank()) return FieldError(field, R.string.error_required)
    raw.toDoubleOrNull() ?: return FieldError(field, R.string.error_invalid_number)
    return null
}

internal fun requirePositiveInt(field: String, raw: String): FieldError? {
    if (raw.isBlank()) return FieldError(field, R.string.error_required)
    val n = raw.toIntOrNull() ?: return FieldError(field, R.string.error_invalid_number)
    return if (n <= 0) FieldError(field, R.string.error_must_be_positive) else null
}

internal fun requirePercent(field: String, raw: String): FieldError? {
    if (raw.isBlank()) return FieldError(field, R.string.error_required)
    val n = raw.toDoubleOrNull() ?: return FieldError(field, R.string.error_invalid_number)
    return if (n < 0.0 || n > 100.0) FieldError(field, R.string.error_pct_range) else null
}

internal fun requireIsoDate(field: String, value: String): FieldError? {
    if (value.isBlank()) return FieldError(field, R.string.error_required)
    return runCatching { java.time.LocalDate.parse(value) }
        .fold(onSuccess = { null }, onFailure = { FieldError(field, R.string.error_invalid_date) })
}

internal fun requireSelection(field: String, id: String?): FieldError? =
    if (id.isNullOrBlank()) FieldError(field, R.string.error_select_option) else null

// ---- forms ------------------------------------------------------------------

data class CardTxForm(
    val type: String = "receive",
    val packageId: String? = null,
    val qty: String = "1",
    val resellerId: String? = null,
    val paid: Boolean = true,
    val methodId: String? = null,
    val note: String = "",
) : LedgerForm {
    val needsReseller: Boolean get() = type == "resell" || type == "return"

    override fun validate(): List<FieldError> = buildList {
        requireSelection(Field.PACKAGE, packageId)?.let(::add)
        requirePositiveInt(Field.QTY, qty)?.let(::add)
        if (needsReseller) requireSelection(Field.RESELLER, resellerId)?.let(::add)
    }
}

data class PackageForm(
    val name: String = "",
    val price: String = "",
    val providerPct: String = "",
    val networkId: String? = null,
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireText(Field.NAME, name)?.let(::add)
        requirePositiveNumber(Field.PRICE, price)?.let(::add)
        requirePercent(Field.PROVIDER_PCT, providerPct)?.let(::add)
    }
}

data class NetworkForm(val name: String = "") : LedgerForm {
    override fun validate(): List<FieldError> = listOfNotNull(requireText(Field.NAME, name))
}

data class ResellerForm(
    val name: String = "",
    val phone: String = "",
    val pct: String = "",
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireText(Field.NAME, name)?.let(::add)
        requirePercent(Field.PCT, pct)?.let(::add)
    }
}

data class PartnerForm(
    val name: String = "",
    val pct: String = "",
    val active: Boolean = true,
    val networkScope: String = "all",
    val networkIds: Set<String> = emptySet(),
    val profitBasis: String = "post_distributor",
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireText(Field.NAME, name)?.let(::add)
        requirePercent(Field.PCT, pct)?.let(::add)
    }
}

data class ExpenseForm(
    val date: String = todayIso(),
    val categoryId: String? = null,
    val desc: String = "",
    val amount: String = "",
    val counterparty: String = "",
    val methodId: String? = null,
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireIsoDate(Field.DATE, date)?.let(::add)
        requireText(Field.DESC, desc)?.let(::add)
        requirePositiveNumber(Field.AMOUNT, amount)?.let(::add)
        requireSelection(Field.CATEGORY, categoryId)?.let(::add)
    }
}

data class PurchaseForm(
    val date: String = todayIso(),
    val vendor: String = "",
    val desc: String = "",
    val amount: String = "",
    val qty: String = "1",
    val assetCategory: String = "",
    val paid: Boolean = true,
    val methodId: String? = null,
    val categoryId: String? = null,
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireIsoDate(Field.DATE, date)?.let(::add)
        requireText(Field.VENDOR, vendor)?.let(::add)
        requireText(Field.DESC, desc)?.let(::add)
        requirePositiveNumber(Field.AMOUNT, amount)?.let(::add)
        requirePositiveInt(Field.QTY, qty)?.let(::add)
    }
}

data class AssetForm(
    val name: String = "",
    val category: String = "",
    val date: String = todayIso(),
    val qty: String = "1",
    val price: String = "",
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireText(Field.NAME, name)?.let(::add)
        requirePositiveInt(Field.QTY, qty)?.let(::add)
        requirePositiveNumber(Field.PRICE, price)?.let(::add)
    }
}

data class AssetSaleForm(
    val assetId: String = "",
    val assetName: String = "",
    val availableQty: Int = 0,
    val date: String = todayIso(),
    val buyer: String = "",
    val qty: String = "1",
    val salePrice: String = "",
    val paid: Boolean = true,
    val methodId: String? = null,
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireIsoDate(Field.DATE, date)?.let(::add)
        requireText(Field.BUYER, buyer)?.let(::add)
        requirePositiveNumber(Field.PRICE, salePrice)?.let(::add)
        val qtyError = requirePositiveInt(Field.QTY, qty)
        if (qtyError != null) {
            add(qtyError)
        } else if ((qty.toIntOrNull() ?: 0) > availableQty) {
            // The repository decrements stock on sale; selling more than exists would
            // drive the asset negative.
            add(FieldError(Field.QTY, R.string.error_qty_exceeds_stock, availableQty))
        }
    }
}

data class DebtForm(
    val date: String = todayIso(),
    val direction: String = "to_us",
    val action: String = "increase",
    val counterparty: String = "",
    val amount: String = "",
    val methodId: String? = null,
    val note: String = "",
) : LedgerForm {
    val isSettlement: Boolean get() = action == "settle"

    override fun validate(): List<FieldError> = buildList {
        requireText(Field.COUNTERPARTY, counterparty)?.let(::add)
        requirePositiveNumber(Field.AMOUNT, amount)?.let(::add)
    }
}

data class PaymentMethodForm(
    val name: String = "",
    val kind: String = "cash",
) : LedgerForm {
    override fun validate(): List<FieldError> = listOfNotNull(requireText(Field.NAME, name))
}

data class VirtualAccountForm(
    val name: String = "",
    val note: String = "",
) : LedgerForm {
    override fun validate(): List<FieldError> = listOfNotNull(requireText(Field.NAME, name))
}

data class VirtualAccountMoveForm(
    val accountId: String = "",
    val type: String = "allocate",
    val amount: String = "",
    val targetAccountId: String? = null,
) : LedgerForm {
    val isTransfer: Boolean get() = type == "transfer"

    override fun validate(): List<FieldError> = buildList {
        requirePositiveNumber(Field.AMOUNT, amount)?.let(::add)
        if (isTransfer) requireSelection(Field.ACCOUNT, targetAccountId)?.let(::add)
    }
}

data class ResellerOverrideForm(
    val resellerId: String = "",
    val packageId: String? = null,
    val pct: String = "",
) : LedgerForm {
    override fun validate(): List<FieldError> = buildList {
        requireSelection(Field.PACKAGE, packageId)?.let(::add)
        requirePercent(Field.PCT, pct)?.let(::add)
    }
}

data class CategoryForm(
    val name: String = "",
    val kind: String = "expense",
    val bucket: String = "network",
) : LedgerForm {
    override fun validate(): List<FieldError> = listOfNotNull(requireText(Field.NAME, name))
}

/** Convenience: the error for one field, or null. */
fun List<FieldError>.forField(field: String): FieldError? = firstOrNull { it.field == field }
