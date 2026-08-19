package com.hotspotledger.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.todayIso
import com.hotspotledger.app.data.BankRow
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.StatementSource
import com.hotspotledger.app.data.formatAmount
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.ClickableRow
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.Ltr
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.RowCard
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.components.SelectField
import com.hotspotledger.app.ui.components.dashedBorder
import com.hotspotledger.app.ui.components.toColor
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.MoreScreen
import com.hotspotledger.app.ui.nav.Tab
import com.hotspotledger.app.ui.theme.LedgerRadius
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

private data class MoreMenuItem(val label: String, val onClick: AppViewModel.() -> Unit)

private val moreMenuItems = listOf(
    MoreMenuItem("الشركاء") { moreScreen = MoreScreen.PARTNERS },
    MoreMenuItem("كشف حساب الأطراف") { moreScreen = MoreScreen.STATEMENT },
    MoreMenuItem("استيراد كشف بنكي") { moreScreen = MoreScreen.BANK_IMPORT },
    MoreMenuItem("طرق الدفع") { tab = Tab.MONEY; moneySeg = com.hotspotledger.app.ui.nav.MoneySeg.METHODS },
    MoreMenuItem("الإعدادات") { moreScreen = MoreScreen.SETTINGS },
)

@Composable
fun MoreMenuScreen(vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        moreMenuItems.forEach { item ->
            ClickableRow(onClick = { item.onClick(vm) }) {
                Text(item.label, style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1)
                LineIcon(LedgerIconPaths.chevron, c.fg3, size = 16.dp, strokeWidth = 2f)
            }
        }
    }
}

@Composable
fun MorePartnersScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.partnerPctTotal > 100) {
            Text(
                "مجموع نسب الشركاء يتجاوز 100% (${state.partnerPctTotal.toInt()}%)",
                fontSize = 11.sp,
                color = c.warningFg,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.warningSoft, RoundedCornerShape(LedgerRadius.md.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        state.partnerRows.forEach { p ->
            SectionCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text(
                            p.name, style = LedgerType.base, fontWeight = FontWeight.Bold,
                            color = if (p.active) c.fg1 else c.fg3,
                        )
                        Text(
                            "${p.networkLabel} · ${p.profitBasisLabel}",
                            fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .clickable { vm.togglePartnerActive(p.id) }
                                .background(if (p.active) c.successSoft else c.bgTertiary, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                if (p.active) "نشط" else "غير نشط",
                                fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                color = if (p.active) c.successFg else c.fg3,
                            )
                        }
                        Ltr { Text("${p.pct.toInt()}%", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.accent) }
                        RowActions(
                            onEdit = { state.partners.firstOrNull { it.id == p.id }?.let { vm.openEditPartner(it) } },
                            onDelete = { vm.deletePartner(p.id) },
                        )
                    }
                }
                Text("إجمالي المكتسب حتى الآن", fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 6.dp))
                AmountText(p.earned, state.currency, if (p.active) c.fg1 else c.fg3, LedgerType.md, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MoreStatementScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectField(
            selected = vm.statementCp,
            placeholder = "اختر طرفاً…",
            options = state.counterpartyList,
            onSelect = { vm.statementCp = it },
        )
        val cp = vm.statementCp
        if (!cp.isNullOrEmpty()) {
            val result = state.statementFor(cp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatementTile(Modifier.weight(1f), "وارد", result.inTotal, state.currency, c.successSoft, c.successFg)
                StatementTile(Modifier.weight(1f), "صادر", result.outTotal, state.currency, c.dangerSoft, c.dangerFg)
                StatementTile(Modifier.weight(1f), "رصيد الدين", result.debtBalance, state.currency, c.bgTertiary, c.fg1)
            }
            result.rows.forEach { row ->
                RowCard {
                    Column {
                        Text(row.label, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                        Ltr { Text(row.dmy, fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmountText(row.amount, state.currency, row.color.toColor(c), LedgerType.sm, sign = row.sign, fontWeight = FontWeight.Bold)
                        RowActions(
                            onEdit = if (row.sourceType != StatementSource.BANK && row.sourceType != StatementSource.ASSET_SALE) {
                                {
                                    when (row.sourceType) {
                                        StatementSource.EXPENSE -> state.rawExpenses.firstOrNull { it.id == row.sourceId }?.let { vm.openEditExpense(it) }
                                        StatementSource.PURCHASE -> state.rawPurchases.firstOrNull { it.id == row.sourceId }?.let { p ->
                                            vm.openEditPurchase(p, state.rawAssets.firstOrNull { it.purchaseId == p.id })
                                        }
                                        StatementSource.DEBT -> state.rawDebts.firstOrNull { it.id == row.sourceId }?.let { vm.openEditDebt(it) }
                                        StatementSource.BANK -> {}
                                        StatementSource.ASSET_SALE -> {}
                                    }
                                }
                            } else null,
                            onDelete = {
                                when (row.sourceType) {
                                    StatementSource.EXPENSE -> vm.deleteExpense(row.sourceId)
                                    StatementSource.PURCHASE -> vm.deletePurchase(row.sourceId)
                                    StatementSource.DEBT -> vm.deleteDebt(row.sourceId)
                                    StatementSource.BANK -> vm.deleteBankTx(row.sourceId)
                                    StatementSource.ASSET_SALE -> vm.deleteAssetSale(row.sourceId)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementTile(modifier: Modifier, label: String, amount: Double, currency: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Column(
        modifier.background(bg, RoundedCornerShape(LedgerRadius.md.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 10.sp, color = fg)
        AmountText(amount, currency, fg, LedgerType.sm, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MoreBankImportScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    if (!vm.bankReviewOpen) {
        Column(
            Modifier
                .fillMaxWidth()
                .dashedBorder(c.borderSubtle, LedgerRadius.md.dp)
                .padding(vertical = 28.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LineIcon(LedgerIconPaths.upload, c.fg3, size = 28.dp, strokeWidth = 1.6f)
            Text("ارفع كشف حساب Excel / CSV / PDF", style = LedgerType.sm, color = c.fg2)
            Row(
                Modifier
                    .background(c.accent, RoundedCornerShape(8.dp))
                    .clickable { vm.startBankImport() }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text("اختيار ملف", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "تم العثور على ${state.dupCount} حركة مكررة مسبقاً — تم استبعادها تلقائياً",
            fontSize = 11.sp,
            color = c.infoFg,
            modifier = Modifier
                .fillMaxWidth()
                .background(c.infoSoft, RoundedCornerShape(LedgerRadius.md.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatementTile(Modifier.weight(1f), "وارد", state.bankIn, state.currency, c.successSoft, c.successFg)
            StatementTile(Modifier.weight(1f), "صادر", state.bankOut, state.currency, c.dangerSoft, c.dangerFg)
        }
        state.bankRows.forEach { b -> BankRowCard(b, state.currency, vm) }
    }
}

@Composable
private fun BankRowCard(b: BankRow, currency: String, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    SectionCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(b.desc, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                Ltr { Text(b.dmy, fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountText(
                    b.amount, currency,
                    if (b.direction == "in") c.successFg else c.dangerFg,
                    LedgerType.sm,
                    sign = if (b.direction == "in") "+" else "-",
                    fontWeight = FontWeight.Bold,
                )
                RowActions(onDelete = { vm.deleteBankTx(b.id) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LedgerTextField(
                value = b.counterparty,
                onValueChange = { vm.setBankCounterparty(b.id, it) },
                placeholder = "الطرف المقابل",
                modifier = Modifier.weight(1f),
            )
            if (b.isOut) {
                Row(
                    Modifier
                        .background(c.accentSoft, RoundedCornerShape(6.dp))
                        .clickable { vm.convertBankToExpense(b) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    Text("تحويل لمصروف", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.accent)
                }
            }
        }
    }
}

@Composable
fun MoreSettingsScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportBackup(context.contentResolver, it) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importBackup(context.contentResolver, it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard {
            Text("رمز العملة", fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(bottom = 6.dp))
            LedgerTextField(
                value = state.currency,
                onValueChange = { vm.setCurrency(it) },
                modifier = Modifier.width(60.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        SectionCard {
            Text("نسخة احتياطية", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1, modifier = Modifier.padding(bottom = 8.dp))
            Text(
                "احفظ نسخة من كل بياناتك في ملف تختاره، أو استعد بياناتك من نسخة محفوظة مسبقاً.",
                fontSize = 11.sp,
                color = c.fg2,
                lineHeight = 18.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier
                        .weight(1f)
                        .background(c.accent, RoundedCornerShape(8.dp))
                        .clickable { exportLauncher.launch("hotspot-ledger-backup-${todayIso()}.json") }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("تصدير نسخة احتياطية", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .background(c.bgTertiary, RoundedCornerShape(8.dp))
                        .clickable {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("استيراد نسخة احتياطية", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.fg1)
                }
            }
        }
        SectionCard {
            Text("الخصوصية", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1, modifier = Modifier.padding(bottom = 4.dp))
            Text(
                "كل بياناتك محفوظة محلياً على جهازك فقط. لا يتم إرسال أي شيء لأي طرف خارجي.",
                fontSize = 11.sp,
                color = c.fg2,
                lineHeight = 18.sp,
            )
        }
    }
}
