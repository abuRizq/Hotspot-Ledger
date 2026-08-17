package com.hotspotledger.app.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Raw SVG path data ("d" attribute) copied verbatim from Hotspot Ledger.dc.html so the
 * recreated icons match the design pixel-for-pixel. All paths use a 24x24 viewBox.
 */
object LedgerIconPaths {
    const val chevron = "M9 6l6 6-6 6"
    const val plus = "M12 5v14M5 12h14"
    const val chevronDown = "M6 9l6 6 6-6"
    const val trash = "M4 7h16M9 7V5a2 2 0 012-2h2a2 2 0 012 2v2m2 0-1 13a2 2 0 01-2 2H8a2 2 0 01-2-2L5 7"
    const val arrowUp = "M12 4v13m0 0l-5-5m5 5l5-5M5 20h14"
    const val arrowDown = "M12 20V7m0 0l-5 5m5-5l5 5M5 4h14"
    const val upload = "M12 16V4m0 0L7 9m5-5l5 5M5 20h14"
    const val close = "M6 6l12 12M18 6L6 18"

    const val tabHome = "M4 11l8-7 8 7M6 10v9a1 1 0 001 1h3v-6h4v6h3a1 1 0 001-1v-9"
    const val tabCards = "M3 6h18v12H3zM3 10h18"
    const val tabMoney = "M3 7h18v11H3zM3 10h18M8 15h3"
    const val tabMore = "M5 12h.01M12 12h.01M19 12h.01"

    const val balanceCardBody =
        "M3.5 6.5h15A1.5 1.5 0 0120 8v10a1.5 1.5 0 01-1.5 1.5h-15A1.5 1.5 0 012 18V8a1.5 1.5 0 011.5-1.5z"
    const val balanceCardStripe = "M3.5 10.5h17"

    // Shortcuts grid (9 sections) — each string already encodes multiple subpaths
    // (space + "M"), same trick the prototype used to fan a compound path across
    // several stroked <path> elements; PathParser handles multi-subpath "d" strings directly.
    const val scPackages = "M3 8l9-5 9 5-9 5-9-5z M3 8v8l9 5 9-5V8 M12 13v8"
    const val scResellers = "M9 8m-3 0a3 3 0 106 0a3 3 0 10-6 0 M3.5 20c0-3.5 2.5-6 5.5-6s5.5 2.5 5.5 6 M17 9m-2.2 0a2.2 2.2 0 104.4 0a2.2 2.2 0 10-4.4 0 M15.5 14.2c2.6.4 4.3 2.4 4.3 5.8"
    const val scPartners = "M3 8.5h6l2 2h10v9a1.3 1.3 0 01-1.3 1.3H4.3A1.3 1.3 0 013 19.5v-11z M8 8.5V6.8A1.3 1.3 0 019.3 5.5h3.4A1.3 1.3 0 0114 6.8v1.7 M3 13.5h18"
    const val scExpenses = "M3.5 6.5h15A1.5 1.5 0 0120 8v10a1.5 1.5 0 01-1.5 1.5h-15A1.5 1.5 0 012 18V8a1.5 1.5 0 011.5-1.5z M3.5 10.5h17 M16.5 14.3m-1.2 0a1.2 1.2 0 102.4 0a1.2 1.2 0 10-2.4 0"
    const val scPurchases = "M6 3h12v18l-2.5-1.7L14 21l-2-1.7L10 21l-2.5-1.7L6 21V3z M9 8h6 M9 12.3h6"
    const val scAssets = "M3.5 9.5h17a1 1 0 011 1v6a1 1 0 01-1 1h-17a1 1 0 01-1-1v-6a1 1 0 011-1z M7 16v2.5 M12 16v2.5 M7 12.5m-.5 0a.5 .5 0 101 0a.5 .5 0 10-1 0"
    const val scStatement = "M7 3h6l4 4v14H7z M13 3v4h4 M9.5 12h5 M9.5 16h5"
    const val scBankImport = "M4 21h16 M5 21V10 M19 21V10 M3 10l9-6 9 6z M8 10v11 M12 10v11 M16 10v11"
    const val scAccounts = "M12 3l9 5-9 5-9-5 9-5z M3 13l9 5 9-5"
}

/** Outline (stroked) icon rendered from raw SVG path data, viewBox assumed 24x24. */
@Composable
fun LineIcon(
    path: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    strokeWidth: Float = 1.8f,
    viewBox: Float = 24f,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.width / viewBox
        scale(s, s, pivot = Offset.Zero) {
            drawPath(
                path = PathParser().parsePathString(path).toPath(),
                color = tint,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** The unified balance-card badge icon on Home: two accent strokes + a filled dot. */
@Composable
fun BalanceCardIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        scale(s, s, pivot = Offset.Zero) {
            drawPath(
                PathParser().parsePathString(LedgerIconPaths.balanceCardBody).toPath(),
                color = tint,
                style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                PathParser().parsePathString(LedgerIconPaths.balanceCardStripe).toPath(),
                color = tint,
                style = Stroke(width = 1.7f),
            )
            drawCircle(color = tint, radius = 1.2f, center = Offset(16.5f, 14.3f), style = Fill)
        }
    }
}
