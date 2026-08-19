package com.hotspotledger.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.Ltr
import com.hotspotledger.app.ui.components.SectionCard
import com.hotspotledger.app.ui.components.topHairline
import com.hotspotledger.app.ui.components.toColor
import com.hotspotledger.app.ui.icons.BalanceCardIcon
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.CardsSeg
import com.hotspotledger.app.ui.nav.MoneySeg
import com.hotspotledger.app.ui.nav.MoreScreen
import com.hotspotledger.app.ui.nav.Tab
import com.hotspotledger.app.ui.theme.LedgerRadius
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

private data class Shortcut(val label: String, val path: androidx.compose.ui.graphics.vector.ImageVector, val onClick: AppViewModel.() -> Unit)

private val shortcuts = listOf(
    Shortcut("الباقات", LedgerIconPaths.scPackages) { tab = Tab.CARDS; cardsSeg = CardsSeg.PACKAGES },
    Shortcut("الموزعون", LedgerIconPaths.scResellers) { tab = Tab.CARDS; cardsSeg = CardsSeg.RESELLERS },
    Shortcut("الشركاء", LedgerIconPaths.scPartners) { tab = Tab.MORE; moreScreen = MoreScreen.PARTNERS },
    Shortcut("المصاريف", LedgerIconPaths.scExpenses) { tab = Tab.MONEY; moneySeg = MoneySeg.EXPENSES },
    Shortcut("المشتريات", LedgerIconPaths.scPurchases) { tab = Tab.MONEY; moneySeg = MoneySeg.PURCHASES },
    Shortcut("الأصول", LedgerIconPaths.scAssets) { tab = Tab.MONEY; moneySeg = MoneySeg.ASSETS },
    Shortcut("كشف حساب", LedgerIconPaths.scStatement) { tab = Tab.MORE; moreScreen = MoreScreen.STATEMENT },
    Shortcut("كشف بنكي", LedgerIconPaths.scBankImport) { tab = Tab.MORE; moreScreen = MoreScreen.BANK_IMPORT },
    Shortcut("الحسابات الافتراضية", LedgerIconPaths.scAccounts) { tab = Tab.MONEY; moneySeg = MoneySeg.ACCOUNTS },
)

@Composable
fun HomeScreen(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current

    BalanceHeroCard(state)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            Modifier.weight(1f),
            iconPath = LedgerIconPaths.arrowUp,
            iconBg = c.infoSoft,
            iconTint = c.info,
            value = state.totalReceivedQty.toString(),
            label = "بطاقات مستلمة",
        )
        StatTile(
            Modifier.weight(1f),
            iconPath = LedgerIconPaths.arrowDown,
            iconBg = c.successSoft,
            iconTint = c.successFg,
            value = state.totalDistQty.toString(),
            label = "بطاقات موزعة/مباعة",
        )
    }

    BreakdownCard(state, vm)

    RecentTxCard(state, vm)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OwedTile(
            Modifier
                .weight(1f)
                .clickable { vm.tab = Tab.MONEY; vm.moneySeg = MoneySeg.DEBTS },
            bg = c.successSoft,
            fg = c.successFg,
            label = "مستحقة لنا",
            amount = state.totalOwedToUs,
            currency = state.currency,
        )
        OwedTile(
            Modifier
                .weight(1f)
                .clickable { vm.tab = Tab.MONEY; vm.moneySeg = MoneySeg.DEBTS },
            bg = c.dangerSoft,
            fg = c.dangerFg,
            label = "مستحقة علينا",
            amount = state.totalOwedByUs,
            currency = state.currency,
        )
    }

    Column {
        Text("كل الأقسام", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1, modifier = Modifier.padding(bottom = 8.dp))
        ShortcutsGrid(vm)
    }
}

@Composable
private fun BalanceHeroCard(state: LedgerState) {
    val c = LocalLedgerColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LedgerRadius.lg.dp))
            .background(c.surface)
            .border(androidx.compose.foundation.BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.lg.dp)),
    ) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .size(180.dp)
                .offset((-50).dp, (-50).dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(c.accentSoft, Color.Transparent),
                    ),
                    CircleShape,
                ),
        )

        Column {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .background(c.accentSoft, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BalanceCardIcon(c.accent, size = 14.dp)
                    }
                    Text("الرصيد الفعلي", style = LedgerType.sm, color = c.fg2, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(12.dp))
                Ltr {
                    Text(
                        "${state.currency} ${com.hotspotledger.app.data.formatAmount(state.overallBalance)}",
                        style = LedgerType.xxxl,
                        fontWeight = FontWeight.ExtraBold,
                        color = state.overallBalanceColor.toColor(c),
                    )
                }
                Text(
                    "صافي وضعك المالي الحقيقي بعد كل المصاريف الشخصية والأصول",
                    style = LedgerType.xs,
                    color = c.fg3,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(Modifier.fillMaxWidth().topHairline(c.borderHairline)) {
                Column(Modifier.weight(1f).padding(vertical = 13.dp, horizontal = 20.dp)) {
                    Text("ربح الشبكة", fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(bottom = 3.dp))
                    AmountText(state.networkProfit, state.currency, state.networkProfitColor.toColor(c), LedgerType.md, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(1.dp, 40.dp).background(c.borderHairline))
                Column(Modifier.weight(1f).padding(vertical = 13.dp, horizontal = 20.dp)) {
                    Text("إيرادات الشهر", fontSize = 11.sp, color = c.fg2, modifier = Modifier.padding(bottom = 3.dp))
                    AmountText(state.monthRevenue, state.currency, c.fg1, LedgerType.md, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    iconPath: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    value: String,
    label: String,
) {
    val c = LocalLedgerColors.current
    Row(
        modifier
            .background(c.surface, RoundedCornerShape(LedgerRadius.md.dp))
            .border(androidx.compose.foundation.BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.md.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).background(iconBg, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            LineIcon(iconPath, iconTint, size = 15.dp, strokeWidth = 1.8f)
        }
        Column {
            Ltr { Text(value, style = LedgerType.md, fontWeight = FontWeight.Bold, color = c.fg1) }
            Text(label, fontSize = 11.sp, color = c.fg2)
        }
    }
}

@Composable
private fun BreakdownCard(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val rotation by animateFloatAsState(if (vm.breakdownOpen) 180f else 0f, label = "chevron")
    SectionCard(padding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { vm.toggleBreakdown() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("خطوات الاحتساب الكاملة", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1)
            Box(Modifier.graphicsLayer { rotationZ = rotation }) {
                LineIcon(LedgerIconPaths.chevronDown, c.fg2, size = 16.dp, strokeWidth = 2f)
            }
        }
        if (vm.breakdownOpen) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.breakdown.forEach { step ->
                    Row(
                        Modifier.fillMaxWidth().topHairline(c.borderHairline).padding(top = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        val weight = if (step.bold) FontWeight.Bold else FontWeight.Medium
                        Text(step.label, style = LedgerType.sm, color = step.color.toColor(c), fontWeight = weight)
                        AmountText(step.amount, state.currency, step.color.toColor(c), LedgerType.sm, sign = step.sign, fontWeight = weight)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTxCard(state: LedgerState, vm: AppViewModel) {
    val c = LocalLedgerColors.current
    SectionCard {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("أحدث الحركات", style = LedgerType.base, fontWeight = FontWeight.SemiBold, color = c.fg1)
            Text(
                "عرض الكل",
                style = LedgerType.sm,
                color = c.accent,
                modifier = Modifier.clickable { vm.tab = Tab.CARDS; vm.cardsSeg = CardsSeg.TX },
            )
        }
        state.recentTx.forEach { t ->
            Row(
                Modifier.fillMaxWidth().topHairline(c.borderHairline).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        t.label + if (t.counterpart.isNotEmpty()) " — ${t.counterpart}" else "",
                        style = LedgerType.sm,
                        fontWeight = FontWeight.Medium,
                        color = c.fg1,
                    )
                    Ltr { Text(t.dmy, fontSize = 11.sp, color = c.fg3) }
                }
                AmountText(t.amount, state.currency, t.color.toColor(c), LedgerType.sm, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OwedTile(modifier: Modifier, bg: Color, fg: Color, label: String, amount: Double, currency: String) {
    Column(
        modifier
            .background(bg, RoundedCornerShape(LedgerRadius.md.dp))
            .padding(12.dp),
    ) {
        Text(label, fontSize = 11.sp, color = fg)
        AmountText(amount, currency, fg, LedgerType.md, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ShortcutsGrid(vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val chunks = shortcuts.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        chunks.forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { s ->
                    Column(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(c.surface, RoundedCornerShape(LedgerRadius.md.dp))
                            .border(androidx.compose.foundation.BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.md.dp))
                            .clickable { s.onClick(vm) }
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(36.dp).background(c.accentSoft, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            LineIcon(s.path, c.accent, size = 18.dp, strokeWidth = 1.6f)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            s.label,
                            fontSize = 11.sp,
                            color = c.fg1,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 14.sp,
                        )
                    }
                }
                // Fill remaining space if the last row has fewer than 3 items
                repeat(3 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
