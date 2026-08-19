package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.ClickableRow
import com.hotspotledger.app.ui.components.Ltr
import com.hotspotledger.app.ui.components.PillButton
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.RowCard
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.components.toColor
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.DebtsSeg
import com.hotspotledger.app.ui.nav.DetailType
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

@Composable
fun MoneyExpensesScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatBox(Modifier.weight(1f), "مصاريف الشبكة", state.networkExpenseTotal, state.currency, c.dangerSoft, c.dangerFg)
        StatBox(Modifier.weight(1f), "مصاريف شخصية", state.personalExpenseTotal, state.currency, c.neutralSoft, c.neutralFg)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.expenseRows.forEach { e ->
            RowCard {
                Column {
                    Text(e.desc, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                    Text(
                        e.categoryLabel + if (e.counterparty.isNotEmpty()) " · ${e.counterparty}" else "",
                        fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp),
                    )
                    Ltr { Text(e.dmy, fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountText(e.amount, state.currency, c.dangerFg, LedgerType.sm, sign = "-", fontWeight = FontWeight.Bold)
                    RowActions(
                        onEdit = { state.rawExpenses.firstOrNull { it.id == e.id }?.let { vm.openEditExpense(it) } },
                        onDelete = { vm.deleteExpense(e.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun MoneyPurchasesScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.purchaseRows.forEach { u ->
            RowCard {
                Column {
                    Text(u.desc, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                    Text(u.vendor, fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp))
                    Ltr { Text(u.dmy, fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountText(u.amount, state.currency, c.dangerFg, LedgerType.sm, sign = "-", fontWeight = FontWeight.Bold)
                    RowActions(
                        onEdit = {
                            state.rawPurchases.firstOrNull { it.id == u.id }?.let { p ->
                                vm.openEditPurchase(p, state.rawAssets.firstOrNull { it.purchaseId == p.id })
                            }
                        },
                        onDelete = { vm.deletePurchase(u.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun MoneyAssetsScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("القيمة الإجمالية للأصول", fontSize = 11.sp, color = c.fg2)
            Ltr {
                Text(
                    "${state.currency} ${com.hotspotledger.app.data.formatAmount(state.assetsTotal)}",
                    style = LedgerType.xl,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.fg1,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.assetRows.forEach { a ->
            RowCard {
                Column {
                    Text(a.name, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                    Ltr {
                        Text(
                            "${a.category} · ${a.qty} × ${a.price.toInt()}",
                            fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountText(a.total, state.currency, c.fg1, LedgerType.sm, fontWeight = FontWeight.Bold)
                    if (a.qty > 0) {
                        Box(
                            Modifier
                                .clickable { state.rawAssets.firstOrNull { it.id == a.id }?.let { vm.openSellAsset(it) } }
                                .padding(2.dp),
                        ) {
                            Text("بيع", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.accent)
                        }
                    }
                    RowActions(
                        onEdit = { state.rawAssets.firstOrNull { it.id == a.id }?.let { vm.openEditAsset(it) } },
                        onDelete = { vm.deleteAsset(a.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun MoneyDebtsScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton("مستحقة لنا", vm.debtsSeg == DebtsSeg.TO_US, onClick = { vm.debtsSeg = DebtsSeg.TO_US })
        PillButton("مستحقة علينا", vm.debtsSeg == DebtsSeg.BY_US, onClick = { vm.debtsSeg = DebtsSeg.BY_US })
    }
    val rows = if (vm.debtsSeg == DebtsSeg.TO_US) state.debtRowsToUs else state.debtRowsByUs
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { d ->
            RowCard {
                Text(d.counterparty, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                AmountText(d.balance, state.currency, d.color.toColor(c), LedgerType.sm, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MoneyMethodsScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.pmRows.forEach { m ->
            RowCard {
                Column {
                    Text(m.name, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                    Text(m.kindLabel, fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountText(m.net, state.currency, c.fg1, LedgerType.sm, fontWeight = FontWeight.Bold)
                    RowActions(
                        onEdit = { state.methods.firstOrNull { it.id == m.id }?.let { vm.openEditPaymentMethod(it) } },
                        onDelete = { vm.deletePaymentMethod(m.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun MoneyAccountsScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    SectionCard {
        SummaryRow("الرصيد الفعلي", state.overallBalance, state.currency, c.fg1)
        SummaryRow("مخصص للحسابات", state.allocatedTotal, state.currency, c.fg1)
        SummaryRow("غير مخصص", state.unallocated, state.currency, c.accent)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.accounts.forEach { a ->
            ClickableRow(onClick = { vm.openDetail(DetailType.ACCOUNT, a.id) }) {
                Column {
                    Text(a.name, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
                    if (a.note.isNotEmpty()) {
                        Text(a.note, fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountText(a.balance, state.currency, c.fg1, LedgerType.sm, fontWeight = FontWeight.Bold)
                    RowActions(onEdit = { vm.openEditVirtualAccount(a) }, onDelete = { vm.deleteVirtualAccount(a.id) })
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, amount: Double, currency: String, valueColor: Color) {
    val c = LocalLedgerColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.sp, color = c.fg2)
        AmountText(amount, currency, valueColor, LedgerType.sm, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatBox(modifier: Modifier, label: String, amount: Double, currency: String, bg: Color, fg: Color) {
    Column(
        modifier
            .background(bg, RoundedCornerShape(com.hotspotledger.app.ui.theme.LedgerRadius.md.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 10.sp, color = fg)
        AmountText(amount, currency, fg, LedgerType.md, fontWeight = FontWeight.Bold)
    }
}
