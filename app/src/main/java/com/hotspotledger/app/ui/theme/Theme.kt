package com.hotspotledger.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * The application theme, built on Material 3 Expressive.
 *
 * `MaterialExpressiveTheme` is the entry point that lets the motion scheme be chosen at
 * all, but the scheme installed here is the **standard** one, not the expressive one. The
 * expressive scheme drives every stock component from spatial springs that overshoot;
 * the design system rules out bounce and spring outright, so its curves would fight the
 * brand on every sheet, tab change and figure that updates. See [LedgerMotion].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HotspotLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalMoneyColors provides moneyColors(darkTheme),
        LocalLedgerAccents provides ledgerAccents(darkTheme),
        LocalSpacing provides Spacing(),
        // The ledger is a single-locale Arabic product: all of its strings ship in the
        // default resource set, so a device set to English would otherwise render Arabic
        // text in a left-to-right layout. Pinning the direction here keeps the mirroring
        // correct on every device rather than only on Arabic-locale ones. Money, dates,
        // percentages and phone numbers opt back out through `LtrText`.
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.standard(),
            shapes = LedgerShapes,
            typography = LedgerTypography,
            content = content,
        )
    }
}
