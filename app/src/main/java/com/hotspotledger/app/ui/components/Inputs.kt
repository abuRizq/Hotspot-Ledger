package com.hotspotledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val style = TextStyle(fontFamily = TajawalFontFamily, fontSize = 14.sp, color = c.fg1, textAlign = textAlign)
    Box(
        modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(8.dp))
            .border(androidx.compose.foundation.BorderStroke(1.dp, c.borderSubtle), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = style,
            singleLine = true,
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth(),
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
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(8.dp))
                .border(androidx.compose.foundation.BorderStroke(1.dp, c.borderSubtle), RoundedCornerShape(8.dp))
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
            LineIcon(LedgerIconPaths.chevronDown, c.fg3, size = 14.dp, strokeWidth = 2f)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt, fontFamily = TajawalFontFamily) }, onClick = { onSelect(opt); expanded = false })
            }
        }
    }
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
