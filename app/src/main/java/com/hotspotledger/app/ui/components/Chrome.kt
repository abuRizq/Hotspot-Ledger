package com.hotspotledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

@Composable
fun LedgerTopBar(
    title: String,
    showBack: Boolean,
    showAdd: Boolean,
    onBack: () -> Unit,
    onAdd: () -> Unit,
) {
    val c = LocalLedgerColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .bottomHairline(c.borderHairline)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            Box(
                Modifier
                    .size(32.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                LineIcon(LedgerIconPaths.chevron, c.fg1, size = 20.dp, strokeWidth = 2f)
            }
        }
        Text(
            title,
            style = LedgerType.lg,
            fontWeight = FontWeight.Bold,
            color = c.fg1,
            modifier = Modifier.weight(1f),
        )
        if (showAdd) {
            Box(
                Modifier
                    .size(32.dp)
                    .background(c.accentSoft, RoundedCornerShape(8.dp))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                LineIcon(LedgerIconPaths.plus, c.accent, size = 18.dp, strokeWidth = 2.2f)
            }
        }
    }
}

@Composable
fun SegmentRow(items: List<Pair<String, Boolean>>, onSelect: (Int) -> Unit) {
    val c = LocalLedgerColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .bottomHairline(c.borderHairline)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { i, (label, active) ->
            PillButton(label, active, onClick = { onSelect(i) })
        }
    }
}

data class TabDef(val label: String, val iconPath: androidx.compose.ui.graphics.vector.ImageVector)

val bottomTabDefs = listOf(
    TabDef("الرئيسية", LedgerIconPaths.tabHome),
    TabDef("البطاقات", LedgerIconPaths.tabCards),
    TabDef("المال", LedgerIconPaths.tabMoney),
    TabDef("المزيد", LedgerIconPaths.tabMore),
)

@Composable
fun BottomTabBar(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val c = LocalLedgerColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .topHairline(c.borderHairline)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .padding(bottom = 2.dp),
    ) {
        bottomTabDefs.forEachIndexed { i, def ->
            val active = i == selectedIndex
            val tint = if (active) c.accent else c.fg3
            Box(
                Modifier
                    .weight(1f)
                    .clickable { onSelect(i) }
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    LineIcon(def.iconPath, tint, size = 22.dp, strokeWidth = 1.8f)
                    Text(
                        def.label,
                        fontSize = 10.sp,
                        fontFamily = com.hotspotledger.app.ui.theme.TajawalFontFamily,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = tint,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
