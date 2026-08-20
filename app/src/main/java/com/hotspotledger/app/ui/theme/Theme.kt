package com.hotspotledger.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Matches DropdownMenu's popup corner radius (MaterialTheme.shapes.extraSmall) to LedgerRadius.md,
 * since that's the only stock-shape token any Material3 component in this app reads. */
private val LedgerShapes = Shapes(extraSmall = RoundedCornerShape(LedgerRadius.md.dp))

/** Every Material3 typography slot defaults to Tajawal, so a plain Text() without an
 * explicit style still renders in the app's Arabic font instead of falling back to Roboto. */
private val baseTypography = Typography()
private val LedgerTypography = Typography(
    displayLarge = baseTypography.displayLarge.copy(fontFamily = TajawalFontFamily),
    displayMedium = baseTypography.displayMedium.copy(fontFamily = TajawalFontFamily),
    displaySmall = baseTypography.displaySmall.copy(fontFamily = TajawalFontFamily),
    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = TajawalFontFamily),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = TajawalFontFamily),
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = TajawalFontFamily),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = TajawalFontFamily),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = TajawalFontFamily),
    titleSmall = baseTypography.titleSmall.copy(fontFamily = TajawalFontFamily),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = TajawalFontFamily),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = TajawalFontFamily),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = TajawalFontFamily),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = TajawalFontFamily),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = TajawalFontFamily),
    labelSmall = baseTypography.labelSmall.copy(fontFamily = TajawalFontFamily),
)

@Composable
fun HotspotLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors
    val materialScheme = if (darkTheme) {
        darkColorScheme(primary = ledgerColors.accent, background = ledgerColors.bgSecondary, surface = ledgerColors.surface)
    } else {
        lightColorScheme(primary = ledgerColors.accent, background = ledgerColors.bgSecondary, surface = ledgerColors.surface)
    }

    CompositionLocalProvider(
        LocalLedgerColors provides ledgerColors,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}
