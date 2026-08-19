package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.ResellerOverrideRow
import com.hotspotledger.app.data.VirtualAccountEntity
import com.hotspotledger.app.data.formatAmount
import com.hotspotledger.app.ui.components.Ltr
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.RowCard
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.theme.LedgerRadius
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

@Composable
fun ResellerDetailContent(state: LedgerState, resellerId: String, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val reseller = state.resellers.firstOrNull { it.id == resellerId } ?: return
    val overrides: List<ResellerOverrideRow> = state.resellerOverrides[resellerId].orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard {
            Text("العمولة الافتراضية", fontSize = 11.sp, color = c.fg2)
            Ltr {
                Text(
                    "${reseller.pct.toInt()}%",
                    style = LedgerType.lg,
                    fontWeight = FontWeight.Bold,
                    color = c.accent,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Text("استثناءات حسب الباقة", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
        if (overrides.isNotEmpty()) {
            overrides.forEach { o ->
                RowCard {
                    Text(o.packageName, style = LedgerType.sm, color = c.fg1)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Ltr { Text("${o.pct.toInt()}%", style = LedgerType.sm, fontWeight = FontWeight.Bold, color = c.accent) }
                        RowActions(
                            onEdit = { vm.openEditResellerOverride(o.packageId, o.pct) },
                            onDelete = { vm.deleteResellerOverride(resellerId, o.packageId) },
                        )
                    }
                }
            }
        } else {
            Text(
                "لا يوجد استثناءات — يُطبق المعدل الافتراضي على كل الباقات",
                fontSize = 11.sp,
                color = c.fg3,
            )
        }
    }
}

@Composable
fun AccountDetailContent(
    account: VirtualAccountEntity,
    currency: String,
    onAllocate: () -> Unit,
    onReturn: () -> Unit,
    onTransfer: () -> Unit,
) {
    val c = LocalLedgerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الرصيد الحالي", fontSize = 11.sp, color = c.fg2)
                Ltr {
                    Text(
                        "$currency ${formatAmount(account.balance)}",
                        style = LedgerType.xl,
                        fontWeight = FontWeight.ExtraBold,
                        color = c.fg1,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailActionButton(Modifier.weight(1f), "تخصيص", c.accentSoft, c.accent, onAllocate)
            DetailActionButton(Modifier.weight(1f), "إرجاع", c.neutralSoft, c.neutralFg, onReturn)
            DetailActionButton(Modifier.weight(1f), "تحويل", c.neutralSoft, c.neutralFg, onTransfer)
        }
    }
}

@Composable
private fun DetailActionButton(modifier: Modifier, label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Row(
        modifier
            .background(bg, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(label, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = fg, textAlign = TextAlign.Center)
    }
}
