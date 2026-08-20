package com.hotspotledger.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.hotspotledger.app.data.PaymentMethodEntity
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors
import com.hotspotledger.app.ui.theme.TajawalFontFamily

/** Mirrors the prototype's shared `inputStyle` (width:100%, padding:11px 12px, radius:8, border-subtle). */
@Composable
fun LedgerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textAlign: TextAlign = TextAlign.Start,
) {
    val c = LocalLedgerColors.current
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (focused) c.accent else c.borderSubtle, label = "fieldBorder")
    val style = TextStyle(fontFamily = TajawalFontFamily, fontSize = 14.sp, color = c.fg1, textAlign = textAlign)
    Box(
        modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(8.dp))
            .border(androidx.compose.foundation.BorderStroke(1.dp, borderColor), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = style,
            singleLine = true,
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = style.copy(color = c.fg3))
                    }
                    inner()
                }
            },
        )
    }
}

/**
 * A [LedgerTextField] paired with a horizontally scrollable bar of matching entries from
 * [suggestions] — tapping one fills the field, but typing anything else is always accepted too.
 * Unlike a dropdown, the bar sits inline so only a couple of chips show at once and the rest are
 * a swipe away, instead of covering the field or forcing a choice.
 */
@Composable
fun SuggestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    maxSuggestions: Int = 12,
) {
    val c = LocalLedgerColors.current
    val filtered = remember(value, suggestions) {
        val matches = if (value.isBlank()) suggestions else suggestions.filter { it.contains(value, ignoreCase = true) && it != value }
        matches.take(maxSuggestions)
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LedgerTextField(value, onValueChange, placeholder = placeholder, keyboardOptions = keyboardOptions)
        if (filtered.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filtered.forEach { s ->
                    Row(
                        Modifier
                            .background(c.bgTertiary, RoundedCornerShape(50))
                            .clickable { onValueChange(s) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(s, style = LedgerType.sm, color = c.fg2, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Mirrors the prototype's <select>: a bordered field that opens a dropdown of plain-string options. */
@Composable
fun SelectField(
    selected: String?,
    placeholder: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalLedgerColors.current
    var expanded by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (expanded) c.accent else c.borderSubtle, label = "selectBorder")
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevronRotation")
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(8.dp))
                .border(androidx.compose.foundation.BorderStroke(1.dp, borderColor), RoundedCornerShape(8.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selected ?: placeholder,
                fontFamily = TajawalFontFamily,
                fontSize = 14.sp,
                color = if (selected == null) c.fg3 else c.fg1,
            )
            LineIcon(LedgerIconPaths.chevronDown, c.fg3, size = 14.dp, strokeWidth = 2f, modifier = Modifier.rotate(chevronRotation))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                val isSelected = opt == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            opt,
                            fontFamily = TajawalFontFamily,
                            fontSize = 14.sp,
                            color = if (isSelected) c.accent else c.fg1,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        { LineIcon(LedgerIconPaths.check, c.accent, size = 16.dp, strokeWidth = 2.2f) }
                    } else null,
                    onClick = { onSelect(opt); expanded = false },
                )
            }
        }
    }
}

/** Shared "طريقة الدفع" method picker used across the add/edit sheets. */
@Composable
fun PaymentMethodSelectField(
    methods: List<PaymentMethodEntity>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "طريقة الدفع",
) {
    SelectField(
        selected = methods.firstOrNull { it.id == selectedId }?.name,
        placeholder = placeholder,
        options = methods.map { it.name },
        onSelect = { name -> methods.firstOrNull { it.name == name }?.let { onSelect(it.id) } },
        modifier = modifier,
    )
}

fun Modifier.dashedBorder(color: Color, radius: Dp, strokeWidth: Dp = 2.dp): Modifier = drawBehind {
    val stroke = Stroke(
        width = strokeWidth.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
    )
    drawRoundRect(
        color = color,
        size = Size(size.width, size.height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx(), radius.toPx()),
        style = stroke,
    )
}
