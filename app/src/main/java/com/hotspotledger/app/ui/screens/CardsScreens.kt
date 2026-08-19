package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.CardTxRow
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.PackageRow
import com.hotspotledger.app.data.ResellerEntity
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.ClickableRow
import com.hotspotledger.app.ui.components.Ltr
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.RowCard
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.components.toColor
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.DetailType
import com.hotspotledger.app.ui.nav.TxFilter
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

@Composable
fun CardsTxScreen(state: LedgerState, vm: AppViewModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        com.hotspotledger.app.ui.components.PillButton("كل الفترات", vm.txFilter == TxFilter.ALL, onClick = { vm.txFilter = TxFilter.ALL })
        com.hotspotledger.app.ui.components.PillButton("هذا الشهر", vm.txFilter == TxFilter.MONTH, onClick = { vm.txFilter = TxFilter.MONTH })
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.txForFilter(vm.txFilter == TxFilter.MONTH).forEach { t ->
            CardTxRowItem(t, state.currency, onDelete = { vm.deleteCardTx(t.id) })
        }
    }
}

@Composable
private fun CardTxRowItem(t: CardTxRow, currency: String, onDelete: () -> Unit) {
    val c = LocalLedgerColors.current
    RowCard {
        Column {
            Text(t.label, style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.fg1)
            Text(
                t.packageName + if (t.counterpart.isNotEmpty()) " · ${t.counterpart}" else "",
                fontSize = 11.sp,
                color = c.fg2,
                modifier = Modifier.padding(top = 2.dp),
            )
            Ltr {
                Text(
                    "${t.dmy} · ${t.qty} بطاقة",
                    fontSize = 11.sp,
                    color = c.fg3,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AmountText(t.amount, currency, t.color.toColor(c), LedgerType.sm, fontWeight = FontWeight.Bold)
            RowActions(onDelete = onDelete)
        }
    }
}

@Composable
fun CardsPackagesScreen(state: LedgerState, vm: AppViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        state.pkgRows.forEach { p -> PackageCard(p, state, vm) }
    }
}

@Composable
private fun PackageCard(p: PackageRow, state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    SectionCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column {
                Text(p.name, style = LedgerType.base, fontWeight = FontWeight.Bold, color = c.fg1)
                if (p.networkName.isNotEmpty()) {
                    Text(p.networkName, fontSize = 11.sp, color = c.fg3, modifier = Modifier.padding(top = 2.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ltr {
                    Text("${state.currency} ${p.price.toInt()} · ${p.providerPct.toInt()}%", style = LedgerType.sm, color = c.fg2)
                }
                RowActions(
                    onEdit = { state.packages.firstOrNull { it.id == p.id }?.let { vm.openEditPackage(it) } },
                    onDelete = { vm.deletePackage(p.id) },
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PkgStat(Modifier.weight(1f), p.received.toString(), "مستلمة", c.bgTertiary, c.fg1)
            PkgStat(Modifier.weight(1f), p.distributed.toString(), "موزعة", c.bgTertiary, c.fg1)
            PkgStat(
                Modifier.weight(1f),
                p.remaining.toString(),
                "متبقية",
                if (p.remainingNegative) c.dangerSoft else c.bgTertiary,
                if (p.remainingNegative) c.dangerFg else c.fg1,
            )
        }
    }
}

@Composable
private fun PkgStat(modifier: Modifier, value: String, label: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Column(
        modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Ltr { Text(value, style = LedgerType.md, fontWeight = FontWeight.Bold, color = fg) }
        Text(label, fontSize = 10.sp, color = fg)
    }
}

@Composable
fun CardsResellersScreen(state: LedgerState, vm: AppViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.resellers.forEach { r -> ResellerRow(r, vm, onClick = { vm.openDetail(DetailType.RESELLER, r.id) }) }
    }
}

@Composable
fun CardsNetworksScreen(state: LedgerState, vm: AppViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.networks.forEach { n -> NetworkRow(n, state, vm) }
    }
}

@Composable
private fun NetworkRow(n: com.hotspotledger.app.data.NetworkEntity, state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val pkgCount = state.packages.count { it.networkId == n.id }
    RowCard {
        Text(n.name, style = LedgerType.base, fontWeight = FontWeight.Bold, color = c.fg1)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ltr { Text("$pkgCount باقة", fontSize = 11.sp, color = c.fg3) }
            RowActions(onEdit = { vm.openEditNetwork(n) }, onDelete = { vm.deleteNetwork(n.id) })
        }
    }
}

@Composable
private fun ResellerRow(r: ResellerEntity, vm: AppViewModel, onClick: () -> Unit) {
    val c = LocalLedgerColors.current
    ClickableRow(onClick) {
        Column {
            Text(r.name, style = LedgerType.base, fontWeight = FontWeight.Bold, color = c.fg1)
            Ltr { Text(r.phone, fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(top = 2.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Ltr { Text("${r.pct.toInt()}%", style = LedgerType.sm, fontWeight = FontWeight.SemiBold, color = c.accent) }
            RowActions(onEdit = { vm.openEditReseller(r) }, onDelete = { vm.deleteReseller(r.id) })
            LineIcon(LedgerIconPaths.chevron, c.fg3, size = 16.dp, strokeWidth = 2f)
        }
    }
}
