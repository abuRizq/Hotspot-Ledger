package com.hotspotledger.app.ui.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import com.hotspotledger.app.ui.components.FieldSectionLabel
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.PaymentMethodSelectField
import com.hotspotledger.app.ui.components.PillButton
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.components.SelectField
import com.hotspotledger.app.ui.components.SuggestTextField
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.SheetKind
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

private val sectionEnter = expandVertically(tween(200)) + fadeIn(tween(200))
private val sectionExit = shrinkVertically(tween(150)) + fadeOut(tween(150))

fun sheetTitle(kind: SheetKind, editing: Boolean = false): String = when (kind) {
    SheetKind.CARD_TX -> "حركة بطاقات جديدة"
    SheetKind.ASSET_SALE -> "بيع أصل"
    SheetKind.VA_MOVE -> "حركة على الحساب"
    SheetKind.PACKAGE -> if (editing) "تعديل باقة" else "باقة جديدة"
    SheetKind.RESELLER -> if (editing) "تعديل موزع" else "موزع جديد"
    SheetKind.PARTNER -> if (editing) "تعديل شريك" else "شريك جديد"
    SheetKind.EXPENSE -> if (editing) "تعديل مصروف" else "مصروف جديد"
    SheetKind.PURCHASE -> if (editing) "تعديل مشترى" else "مشترى جديد"
    SheetKind.ASSET -> if (editing) "تعديل أصل" else "أصل جديد"
    SheetKind.DEBT -> if (editing) "تعديل حركة دين" else "حركة دين"
    SheetKind.PM -> if (editing) "تعديل طريقة دفع" else "طريقة دفع جديدة"
    SheetKind.VA -> if (editing) "تعديل حساب افتراضي" else "حساب افتراضي جديد"
    SheetKind.RESELLER_OVERRIDE -> if (editing) "تعديل نسبة العمولة" else "نسبة عمولة جديدة"
    SheetKind.NETWORK -> if (editing) "تعديل شبكة" else "شبكة جديدة"
}

private val numberOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
private val decimalOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
fun AddSheetFields(state: LedgerState, vm: AppViewModel, kind: SheetKind) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (kind) {
            SheetKind.CARD_TX -> CardTxFields(state, vm)
            SheetKind.PACKAGE -> PackageFields(state, vm)
            SheetKind.RESELLER -> ResellerFields(vm)
            SheetKind.PARTNER -> PartnerFields(state, vm)
            SheetKind.NETWORK -> NetworkFields(vm)
            SheetKind.EXPENSE -> ExpenseFields(state, vm)
            SheetKind.PURCHASE -> PurchaseFields(state, vm)
            SheetKind.ASSET -> AssetFields(vm)
            SheetKind.ASSET_SALE -> AssetSaleFields(state, vm)
            SheetKind.DEBT -> DebtFields(state, vm)
            SheetKind.PM -> PmFields(vm)
            SheetKind.VA -> VaFields(vm)
            SheetKind.VA_MOVE -> VaMoveFields(state, vm)
            SheetKind.RESELLER_OVERRIDE -> ResellerOverrideFields(state, vm)
        }
    }
}

/** The pinned "حفظ" (Save) CTA — hosted separately from [AddSheetFields] so the caller can pin it above the keyboard. */
@Composable
fun SheetSaveButton(onClick: () -> Unit) {
    val c = LocalLedgerColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.accent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text("حفظ", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = Color.White)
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldSectionLabel("نوع الحركة")
        PillRow(
            listOf("receive" to "استلام من المزود", "resell" to "تسليم لموزع", "direct" to "بيع مباشر", "return" to "إرجاع من موزع"),
            txType,
            onSelect = { vm.setField("tx_type", it) }
        )
    }

    val pkgId = f["tx_pkg"] ?: state.packages.firstOrNull()?.id
    SelectField(
        selected = state.packages.firstOrNull { it.id == pkgId }?.name,
        placeholder = "اختر باقة…",
        options = state.packages.map { it.name },
        onSelect = { name -> state.packages.firstOrNull { it.name == name }?.let { vm.setField("tx_pkg", it.id) } }
    )

    LedgerTextField(f["tx_qty"] ?: "", { vm.setField("tx_qty", it) }, placeholder = "الكمية", keyboardOptions = numberOptions)

    AnimatedVisibility(visible = txType == "resell" || txType == "return", enter = sectionEnter, exit = sectionExit) {
        val resellerId = f["tx_reseller"]
        val txStatus = f["tx_status"] ?: if (txType == "resell") "paid" else "settle"
        val statusOptions = if (txType == "resell") {
            listOf("paid" to "دفع مقدم", "credit" to "بالدين")
        } else {
            listOf("settle" to "تسوية دين", "refund" to "استرجاع نقدي")
        }
        val showMethod = (txType == "resell" && txStatus == "paid") || (txType == "return" && txStatus == "refund")
        SectionCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldSectionLabel("تفاصيل موزع الحركة")
                SelectField(
                    selected = state.resellers.firstOrNull { it.id == resellerId }?.name,
                    placeholder = "اختر موزعاً…",
                    options = state.resellers.map { it.name },
                    onSelect = { name -> state.resellers.firstOrNull { it.name == name }?.let { vm.setField("tx_reseller", it.id) } }
                )
                PillRow(statusOptions, txStatus, onSelect = { vm.setField("tx_status", it) })
                AnimatedVisibility(visible = showMethod, enter = sectionEnter, exit = sectionExit) {
                    PaymentMethodSelectField(state.methods, f["tx_method"], onSelect = { vm.setField("tx_method", it) })
                }
            }
        }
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
        "return" -> {
            val resellerId = f["tx_reseller"]
            val pct = if (resellerId != null && pkg != null) state.pctFor(resellerId, pkg.id) else 0.0
            val nominal = qty * (pkg?.price ?: 0.0)
            "المبلغ المسترجَع" to -(nominal - nominal * pct / 100.0)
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
private fun PackageFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["p_name"] ?: "", { vm.setField("p_name", it) }, placeholder = "اسم الباقة")
    LedgerTextField(f["p_price"] ?: "", { vm.setField("p_price", it) }, placeholder = "سعر البيع للبطاقة", keyboardOptions = decimalOptions)
    LedgerTextField(f["p_pct"] ?: "", { vm.setField("p_pct", it) }, placeholder = "نسبة تكلفة المزود %", keyboardOptions = decimalOptions)
    val networkId = f["p_network"]
    SelectField(
        selected = state.networks.firstOrNull { it.id == networkId }?.name,
        placeholder = "الشبكة (اختياري)",
        options = state.networks.map { it.name },
        onSelect = { name -> state.networks.firstOrNull { it.name == name }?.let { vm.setField("p_network", it.id) } }
    )
}

@Composable
private fun NetworkFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["n_name"] ?: "", { vm.setField("n_name", it) }, placeholder = "اسم الشبكة")
}

@Composable
private fun ResellerFields(vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["r_name"] ?: "", { vm.setField("r_name", it) }, placeholder = "اسم الموزع")
    LedgerTextField(f["r_phone"] ?: "", { vm.setField("r_phone", it) }, placeholder = "رقم الهاتف (اختياري)")
    LedgerTextField(f["r_pct"] ?: "", { vm.setField("r_pct", it) }, placeholder = "نسبة العمولة الافتراضية %", keyboardOptions = decimalOptions)
}

@Composable
private fun PartnerFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["pa_name"] ?: "", { vm.setField("pa_name", it) }, placeholder = "اسم الشريك")
    LedgerTextField(f["pa_pct"] ?: "", { vm.setField("pa_pct", it) }, placeholder = "نسبة الحصة من الربح الأساسي %", keyboardOptions = decimalOptions)
    val scope = f["pa_scope"] ?: "all"
    val basis = f["pa_basis"] ?: "post_distributor"
    val basisOptions = listOf(
        "gross" to "من السعر الإجمالي",
        "post_provider" to "بعد خصم المزود",
        "post_distributor" to "بعد خصم المزود والموزع",
        "post_expenses" to "بعد خصم المزود والموزع ومصاريف الشبكة",
        "full" to "شريك كامل (+ المشتريات، وحصة من بيع الأصول)",
    )
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldSectionLabel("نطاق الشبكة")
            PillRow(listOf("all" to "كل الشبكات", "specific" to "شبكات محددة"), scope, onSelect = { vm.setField("pa_scope", it) })
            AnimatedVisibility(visible = scope == "specific", enter = sectionEnter, exit = sectionExit) {
                val selectedIds = (f["pa_networks"] ?: "").split(",").filter { it.isNotBlank() }.toSet()
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.networks.forEach { n ->
                        PillButton(n.name, n.id in selectedIds, onClick = {
                            val next = if (n.id in selectedIds) selectedIds - n.id else selectedIds + n.id
                            vm.setField("pa_networks", next.joinToString(","))
                        })
                    }
                }
            }
            FieldSectionLabel("أساس احتساب الحصة")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                basisOptions.forEach { (value, label) ->
                    PillButton(label, basis == value, onClick = { vm.setField("pa_basis", value) })
                }
            }
        }
    }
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
    SuggestTextField(f["e_counterparty"] ?: "", { vm.setField("e_counterparty", it) }, suggestions = state.counterpartyList, placeholder = "الطرف المقابل (اختياري)")
    PaymentMethodSelectField(state.methods, f["e_method"], onSelect = { vm.setField("e_method", it) }, placeholder = "طريقة الدفع (اختياري)")
}

@Composable
private fun PurchaseFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    LedgerTextField(f["u_date"] ?: "", { vm.setField("u_date", it) }, placeholder = "التاريخ (yyyy-mm-dd)")
    SuggestTextField(f["u_vendor"] ?: "", { vm.setField("u_vendor", it) }, suggestions = state.counterpartyList, placeholder = "المورد")
    LedgerTextField(f["u_desc"] ?: "", { vm.setField("u_desc", it) }, placeholder = "الوصف")
    LedgerTextField(f["u_amount"] ?: "", { vm.setField("u_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
    LedgerTextField(f["u_qty"] ?: "", { vm.setField("u_qty", it) }, placeholder = "الكمية (تُضاف للأصول)", keyboardOptions = numberOptions)
    SuggestTextField(f["u_category"] ?: "", { vm.setField("u_category", it) }, suggestions = state.assetCategoryList, placeholder = "فئة الأصل")
    val status = f["u_status"] ?: "paid"
    PillRow(listOf("paid" to "تم الدفع", "debt" to "دين"), status, onSelect = { vm.setField("u_status", it) })
    AnimatedVisibility(visible = status == "paid", enter = sectionEnter, exit = sectionExit) {
        PaymentMethodSelectField(state.methods, f["u_method"], onSelect = { vm.setField("u_method", it) })
    }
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
private fun AssetSaleFields(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val f = vm.form
    val asset = state.assetRows.firstOrNull { it.id == vm.sellingAssetId }
    if (asset != null) {
        SectionCard(padding = PaddingValues(12.dp)) {
            Text("${asset.name} — المتوفر: ${asset.qty}", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1)
        }
    }
    LedgerTextField(f["sa_date"] ?: "", { vm.setField("sa_date", it) }, placeholder = "التاريخ (yyyy-mm-dd)")
    SuggestTextField(f["sa_buyer"] ?: "", { vm.setField("sa_buyer", it) }, suggestions = state.counterpartyList, placeholder = "المشتري")
    LedgerTextField(f["sa_qty"] ?: "", { vm.setField("sa_qty", it) }, placeholder = "الكمية المباعة", keyboardOptions = numberOptions)
    LedgerTextField(f["sa_price"] ?: "", { vm.setField("sa_price", it) }, placeholder = "سعر البيع (إجمالي)", keyboardOptions = decimalOptions)
    val status = f["sa_status"] ?: "paid"
    PillRow(listOf("paid" to "تم الدفع", "debt" to "دين"), status, onSelect = { vm.setField("sa_status", it) })
    AnimatedVisibility(visible = status == "paid", enter = sectionEnter, exit = sectionExit) {
        PaymentMethodSelectField(state.methods, f["sa_method"], onSelect = { vm.setField("sa_method", it) })
    }
}

@Composable
private fun DebtFields(state: LedgerState, vm: AppViewModel) {
    val f = vm.form
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldSectionLabel("اتجاه الدين")
        PillRow(listOf("to_us" to "مستحقة لنا", "by_us" to "مستحقة علينا"), f["d_direction"] ?: "to_us", onSelect = {
            vm.setField("d_direction", it)
        })
    }
    val action = f["d_action"] ?: "increase"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldSectionLabel("نوع الحركة")
        PillRow(listOf("increase" to "زيادة", "settle" to "تسوية"), action, onSelect = {
            vm.setField("d_action", it)
        })
    }
    SuggestTextField(f["d_counterparty"] ?: "", { vm.setField("d_counterparty", it) }, suggestions = state.counterpartyList, placeholder = "الطرف المقابل")
    LedgerTextField(f["d_amount"] ?: "", { vm.setField("d_amount", it) }, placeholder = "المبلغ", keyboardOptions = decimalOptions)
    AnimatedVisibility(visible = action == "settle", enter = sectionEnter, exit = sectionExit) {
        PaymentMethodSelectField(state.methods, f["d_method"], onSelect = { vm.setField("d_method", it) })
    }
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
    AnimatedVisibility(visible = vmType == "transfer", enter = sectionEnter, exit = sectionExit) {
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

@Composable
private fun ResellerOverrideFields(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val f = vm.form
    val editingPackageId = vm.editingOverridePackageId
    if (editingPackageId != null) {
        val pkgName = state.packages.firstOrNull { it.id == editingPackageId }?.name ?: editingPackageId
        SectionCard(padding = PaddingValues(12.dp)) {
            Text(pkgName, style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1)
        }
    } else {
        val resellerId = vm.detail?.id
        val overriddenIds = resellerId?.let { rid -> state.resellerOverrides[rid]?.map { it.packageId }?.toSet() }.orEmpty()
        val available = state.packages.filter { it.id !in overriddenIds }
        val pkgId = f["ro_package"]
        SelectField(
            selected = available.firstOrNull { it.id == pkgId }?.name,
            placeholder = "اختر باقة…",
            options = available.map { it.name },
            onSelect = { name -> available.firstOrNull { it.name == name }?.let { vm.setField("ro_package", it.id) } }
        )
    }
    LedgerTextField(f["ro_pct"] ?: "", { vm.setField("ro_pct", it) }, placeholder = "نسبة العمولة %", keyboardOptions = decimalOptions)
}
