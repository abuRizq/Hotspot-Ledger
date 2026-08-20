package com.hotspotledger.app.ui.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.Boxes
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Handshake
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Trash
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.X

/** Real Lucide icons (via `icons-lucide-android`) used across the app. */
object LedgerIconPaths {
    val chevron = Lucide.ChevronRight
    val plus = Lucide.Plus
    val chevronDown = Lucide.ChevronDown
    val check = Lucide.Check
    val trash = Lucide.Trash
    val arrowUp = Lucide.ArrowUp
    val arrowDown = Lucide.ArrowDown
    val upload = Lucide.Upload
    val close = Lucide.X
    val pencil = Lucide.Pencil

    val tabHome = Lucide.House
    val tabCards = Lucide.CreditCard
    val tabMoney = Lucide.Wallet
    val tabMore = Lucide.Ellipsis

    // Shortcuts grid (9 sections on Home)
    val scPackages = Lucide.Package
    val scResellers = Lucide.Users
    val scPartners = Lucide.Handshake
    val scExpenses = Lucide.Receipt
    val scPurchases = Lucide.ShoppingCart
    val scAssets = Lucide.Boxes
    val scStatement = Lucide.FileText
    val scBankImport = Lucide.Landmark
    val scAccounts = Lucide.Layers
}

/** Tinted icon rendered from a Lucide [ImageVector]. */
@Composable
fun LineIcon(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    strokeWidth: Float = 1.8f,
    viewBox: Float = 24f,
) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** The balance-card badge icon on Home — the Lucide credit-card glyph. */
@Composable
fun BalanceCardIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Icon(imageVector = Lucide.CreditCard, contentDescription = null, tint = tint, modifier = modifier.size(size))
}
