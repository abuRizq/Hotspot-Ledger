package com.hotspotledger.app.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.PillButton
import com.hotspotledger.app.ui.components.SelectField
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.SheetKind
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

fun sheetTitle(kind: SheetKind): String = when (kind) {
    SheetKind.CARD_TX -> "حركة بطاقات جديدة"
    SheetKind.PACKAGE -> "باقة جديدة"
    SheetKind.RESELLER -> "موزع جديد"
    SheetKind.PARTNER -> "شريك جديد"
    SheetKind.EXPENSE -> "مصروف جديد"
    SheetKind.PURCHASE -> "مشترى جديد"
    SheetKind.ASSET -> "أصل جديد"
    SheetKind.DEBT -> "حركة دين"
    SheetKind.PM -> "طريقة دفع جديدة"
    SheetKind.VA -> "حساب افتراضي جديد"
    SheetKind.VA_MOVE -> "حركة على الحساب"
}

private val numberOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
private val decimalOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
fun AddSheetContent(state: LedgerState, vm: AppViewModel, kind: SheetKind) {
    val c = LocalLedgerColors.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (kind) {
            SheetKind.CARD_TX -> CardTxFields(state, vm)
            SheetKind.PACKAGE -> PackageFields(vm)
            SheetKind.RESELLER -> ResellerFields(vm)
            SheetKind.PARTNER -> PartnerFields(vm)
            SheetKind.EXPENSE -> ExpenseFields(state, vm)
            SheetKind.PURCHASE -> PurchaseFields(vm)
            SheetKind.ASSET -> AssetFields(vm)
            SheetKind.DEBT -> DebtFields(vm)
            SheetKind.PM -> PmFields(vm)
            SheetKind.VA -> VaFields(vm)
            SheetKind.VA_MOVE -> VaMoveFields(state, vm)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(c.accent, RoundedCornerShape(10.dp))
                .clickable { vm.submitSheet(state.packages.firstOrNull()?.id) }
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text("حفظ", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

@Composable
private fun PillRow(options: List<Pair<String, String>>, selected: String?, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            PillButton(label, selected == value, onClick = { onSelect(value) })
        }
    }
}

@Composable
private fun CardTxFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    val txType = f["tx_type"] ?: "receive"
    PillRow(
        listOf("receive" to "استلام من المزود", "resell" to "تسليم لموزع", "direct" to "بيع مباشر"),
        txType,
        onSelect = { vm.setField("tx_type", it) }
    )

    val pkgId = f["tx_pkg"] ?: state.packages.firstOrNull()?.id
    SelectField(
        selected = state.packages.firstOrNull { it.id == pkgId }?.name,
        placeholder = "اختر باقة…",
        options = state.packages.map { it.name },
        onSelect = { name -> state.packages.firstOrNull { it.name == name }?.let { vm.setField("tx_pkg", it.id) } }
    )

    LedgerTextField(f["tx_qty"] ?: "", { vm.setField("tx_qty", it) }, placeholder = "الكمية", keyboardOptions = numberOptions)

    if (txType == "resell") {
        val resellerId = f["tx_reseller"]
        SelectField(
            selected = state.resellers.firstOrNull { it.id == resellerId }?.name,
            placeholder = "اختر موزعاً…",
            options = state.resellers.map { it.name },
            onSelect = { name -> state.resellers.firstOrNull { it.name == name }?.let { vm.setField("tx_reseller", it.id) } }
        )
    }

    LedgerTextField(f["tx_note"] ?: "", { vm.setField("tx_note", it) }, placeholder = "ملاحظة (اختياري)")

    val pkg = state.packages.firstOrNull { it.id == (f["tx_pkg"] ?: state.packages.firstOrNull()?.id) }
    val qty = f["tx_qty"]?.toDoubleOrNull() ?: 0.0
    val (previewLabel, previewAmount) = when (txType) {
        "receive" -> "التكلفة المتوقعة" to (qty * (pkg?.price ?: 0.0) * ((pkg?.providerPct ?: 0.0) / 100.0))
        "resell" -> {
            val resellerId = f["tx_reseller"]
            val pct = if (resellerId != null && pkg != null) state.pctFor(resellerId, pkg.id) else 0.0
            val nominal = qty * (pkg?.price ?: 0.0)
            "الإيراد المتوقع" to (nominal - nominal * pct / 100.0)
        }
        else -> "الإيراد المتوقع" to (qty * (pkg?.price ?: 0.0))
    }
    val c = LocalLedgerColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.accentSoft, RoundedCornerShape(8.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(previewLabel, fontSize = 11.sp, color = c.accent)
        AmountText(previewAmount, state.currency, c.accent, LedgerType.sm, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PackageFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["p_name"] ?: "", { vm.setField("p_name", it) }, placeholder = "اسم الباقة")
    LedgerTextField(f["p_price"] ?: "", { vm.setField("p_price", it) }, placeholder = "سعر البيع للبطاقة", keyboardOptions = decimalOptions)
    LedgerTextField(f["p_pct"] ?: "", { vm.setField("p_pct", it) }, placeholder = "نسبة تكلفة المزود %", keyboardOptions = decimalOptions)
}

@Composable
private fun ResellerFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["r_name"] ?: "", { vm.setField("r_name", it) }, placeholder = "اسم الموزع")
    LedgerTextField(f["r_phone"] ?: "", { vm.setField("r_phone", it) }, placeholder = "رقم الهاتف (اختياري)")
    LedgerTextField(f["r_pct"] ?: "", { vm.setField("r_pct", it) }, placeholder = "نسبة العمولة الافتراضية %", keyboardOptions = decimalOptions)
}

@Composable
private fun PartnerFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["pa_name"] ?: "", { vm.setField("pa_name", it) }, placeholder = "اسم الشريك")
    LedgerTextField(f["pa_pct"] ?: "", { vm.setField("pa_pct", it) }, placeholder = "نسبة الحصة من الربح الأساسي %", keyboardOptions = decimalOptions)
}

@Composable
private fun ExpenseFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    PillRow(listOf("network" to "مصروف شبكة", "personal" to "مصروف شخصي"), f["e_category"] ?: "network", onSelect = {
        vm.setField("e_category", it)
    })
    LedgerTextField(f["e_date"] ?: "", { vm.setField("e_date", it) }, placeholder = "التاريخ (yyyy-mm-dd)")
    LedgerTextField(f["e_desc"] ?: "", { vm.setField("e_desc", it) }, placeholder = "الوصف")
    LedgerTextField(f["e_amount"] ?: "", { vm.setField("e_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
    LedgerTextField(f["e_counterparty"] ?: "", { vm.setField("e_counterparty", it) }, placeholder = "الطرف المقابل (اختياري)")
    val methodId = f["e_method"]
    SelectField(
        selected = state.methods.firstOrNull { it.id == methodId }?.name,
        placeholder = "طريقة الدفع (اختياري)",
        options = state.methods.map { it.name },
        onSelect = { name -> state.methods.firstOrNull { it.name == name }?.let { vm.setField("e_method", it.id) } }
    )
}

@Composable
private fun PurchaseFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["u_date"] ?: "", { vm.setField("u_date", it) }, placeholder = "التاريخ (yyyy-mm-dd)")
    LedgerTextField(f["u_vendor"] ?: "", { vm.setField("u_vendor", it) }, placeholder = "المورد")
    LedgerTextField(f["u_desc"] ?: "", { vm.setField("u_desc", it) }, placeholder = "الوصف")
    LedgerTextField(f["u_amount"] ?: "", { vm.setField("u_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
}

@Composable
private fun AssetFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["as_name"] ?: "", { vm.setField("as_name", it) }, placeholder = "اسم الأصل")
    LedgerTextField(f["as_category"] ?: "", { vm.setField("as_category", it) }, placeholder = "الفئة")
    LedgerTextField(f["as_qty"] ?: "", { vm.setField("as_qty", it) }, placeholder = "الكمية", keyboardOptions = numberOptions)
    LedgerTextField(f["as_price"] ?: "", { vm.setField("as_price", it) }, placeholder = "سعر الوحدة", keyboardOptions = decimalOptions)
}

@Composable
private fun DebtFields(vm: AppViewModel) {
    val f = vm.form
    PillRow(listOf("to_us" to "مستحقة لنا", "by_us" to "مستحقة علينا"), f["d_direction"] ?: "to_us", onSelect = {
        vm.setField("d_direction", it)
    })
    PillRow(listOf("increase" to "زيادة", "settle" to "تسوية"), f["d_action"] ?: "increase", onSelect = {
        vm.setField("d_action", it)
    })
    LedgerTextField(f["d_counterparty"] ?: "", { vm.setField("d_counterparty", it) }, placeholder = "الطرف المقابل")
    LedgerTextField(f["d_amount"] ?: "", { vm.setField("d_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
}

@Composable
private fun PmFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["pm_name"] ?: "", { vm.setField("pm_name", it) }, placeholder = "اسم طريقة الدفع")
    PillRow(listOf("cash" to "نقدي", "electronic" to "إلكتروني"), f["pm_kind"] ?: "cash", onSelect = {
        vm.setField("pm_kind", it)
    })
}

@Composable
private fun VaFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["va_name"] ?: "", { vm.setField("va_name", it) }, placeholder = "اسم الحساب")
    LedgerTextField(f["va_note"] ?: "", { vm.setField("va_note", it) }, placeholder = "ملاحظة (اختياري)")
}

@Composable
private fun VaMoveFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    val vmType = f["vm_type"] ?: "allocate"
    PillRow(listOf("allocate" to "تخصيص", "return" to "إرجاع", "transfer" to "تحويل"), vmType, onSelect = {
        vm.setField("vm_type", it)
    })
    if (vmType == "transfer") {
        val currentAccountId = vm.detail?.id
        val targets = state.accounts.filter { it.id != currentAccountId }
        val targetId = f["vm_target"]
        SelectField(
            selected = targets.firstOrNull { it.id == targetId }?.name,
            placeholder = "إلى حساب…",
            options = targets.map { it.name },
            onSelect = { name -> targets.firstOrNull { it.name == name }?.let { vm.setField("vm_target", it.id) } }
        )
    }
    LedgerTextField(f["vm_amount"] ?: "", { vm.setField("vm_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
}
