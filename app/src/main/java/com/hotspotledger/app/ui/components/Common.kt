package com.hotspotledger.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hotspotledger.app.data.AmountColor
import com.hotspotledger.app.data.formatAmount
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.theme.LedgerColors
import com.hotspotledger.app.ui.theme.LedgerRadius
import com.hotspotledger.app.ui.theme.LedgerType

fun Modifier.bottomHairline(color: Color, strokeWidthDp: androidx.compose.ui.unit.Dp = 1.dp): Modifier = drawBehind {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), strokeWidthDp.toPx())
}

fun Modifier.topHairline(color: Color, strokeWidthDp: androidx.compose.ui.unit.Dp = 1.dp): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), strokeWidthDp.toPx())
}

/** Money, dates, phone numbers, percentages stay LTR inside the RTL app — mirrors dir="ltr" in the design. */
@Composable
fun Ltr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

fun AmountColor.toColor(c: LedgerColors): Color = when (this) {
    AmountColor.INFO -> c.info
    AmountColor.SUCCESS -> c.successFg
    AmountColor.DANGER -> c.dangerFg
    AmountColor.NEUTRAL -> c.fg1
    AmountColor.ACCENT -> c.accent
}

@Composable
fun AmountText(
    amount: Double,
    currency: String,
    color: Color,
    style: TextStyle,
    sign: String = "",
    fontWeight: FontWeight? = null,
) {
    Ltr {
        Text(
            "$sign$currency ${formatAmount(amount)}",
            style = style,
            color = color,
            fontWeight = fontWeight,
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    padding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(14.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    androidx.compose.foundation.layout.Column(
        modifier
            .background(c.surface, RoundedCornerShape(LedgerRadius.md.dp))
            .border(BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.md.dp))
            .padding(padding),
        content = content,
    )
}

/** Muted caption above a group of related form controls — formalizes the fontSize=11.sp/c.fg2 pattern used across screens. */
@Composable
fun FieldSectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    Text(text, style = LedgerType.xs, color = c.fg2, modifier = modifier)
}

@Composable
fun PillButton(text: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    Row(
        modifier
            .background(if (active) c.accent else c.bgTertiary, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = LedgerType.sm,
            color = if (active) Color.White else c.fg2,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun RowCard(
    modifier: Modifier = Modifier.fillMaxWidth(),
    padding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(12.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    Row(
        modifier
            .background(c.surface, RoundedCornerShape(LedgerRadius.md.dp))
            .border(BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.md.dp))
            .padding(padding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The pencil-then-trash icon pair repeated on every editable/deletable row. [onEdit] is omitted for rows without an edit action. */
@Composable
fun RowActions(onDelete: () -> Unit, onEdit: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onEdit != null) {
            Box(Modifier.clickable(onClick = onEdit).padding(2.dp)) {
                LineIcon(LedgerIconPaths.pencil, c.fg3, size = 15.dp, strokeWidth = 1.6f)
            }
        }
        Box(Modifier.clickable(onClick = onDelete).padding(2.dp)) {
            LineIcon(LedgerIconPaths.trash, c.fg3, size = 15.dp, strokeWidth = 1.6f)
        }
    }
}

@Composable
fun ClickableRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    padding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(14.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = com.hotspotledger.app.ui.theme.LocalLedgerColors.current
    Row(
        modifier
            .background(c.surface, RoundedCornerShape(LedgerRadius.md.dp))
            .border(BorderStroke(1.dp, c.borderHairline), RoundedCornerShape(LedgerRadius.md.dp))
            .clickable(onClick = onClick)
            .padding(padding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
