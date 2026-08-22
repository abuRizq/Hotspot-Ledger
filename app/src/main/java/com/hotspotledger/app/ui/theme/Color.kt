package com.hotspotledger.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * The brand palette, expressed as full Material 3 colour schemes.
 *
 * Three families and one accent, ported from the design system's `tokens/colors.css`:
 * `paper` — warm neutral surfaces, never a cold grey; `ink` — a graphite ramp for text and
 * near-black panels; `plum` — the single brand hue, used for actions and selected brand
 * states and **never** for money or warnings. `brass` survives only as the warning ramp.
 *
 * This replaces the Material 3 blue (#0061CE) the app shipped with. Colour is now spent
 * almost entirely on saying which direction money moved — see [MoneyColors] — so the
 * chrome deliberately recedes to paper and ink.
 *
 * Every Material role is populated: the previous theme mapped only a handful, so stock
 * components that leaked through — dropdown menus, the sheet scrim, progress indicators —
 * rendered against untuned defaults.
 */

/**
 * The raw ramps, exactly as the design system's `tokens/colors.css` declares them.
 *
 * Components should reach for a semantic role — [LightColorScheme]'s slots, [MoneyColors],
 * [LedgerAccentColors] — rather than a ramp step. These are public only because a few
 * interaction states (a hover that darkens plum-500 to plum-600) name a step directly and
 * there is no Material role that means "one step darker".
 */
object LedgerPalette {
    // ink — text and near-black surfaces
    val Ink900 = Color(0xFF14161A)
    val Ink800 = Color(0xFF23262C)
    val Ink700 = Color(0xFF3A3F47)
    val Ink600 = Color(0xFF52585F)
    val Ink500 = Color(0xFF6E747E)
    val Ink400 = Color(0xFF8F959E)
    val Ink300 = Color(0xFFB3B8C0)
    val Ink200 = Color(0xFFD3D6DB)
    val Ink100 = Color(0xFFE8E9EC)

    // paper — warm neutral surfaces
    val Paper000 = Color(0xFFFFFFFF)
    val Paper050 = Color(0xFFFAF9F6)
    val Paper100 = Color(0xFFF5F3EF)
    val Paper200 = Color(0xFFEEEBE5)
    val Paper300 = Color(0xFFE4E1DA)
    val Paper400 = Color(0xFFD6D2C9)

    // plum — the brand hue
    val Plum700 = Color(0xFF5E2A52)
    val Plum600 = Color(0xFF763568)
    val Plum500 = Color(0xFF8A3E79)
    val Plum400 = Color(0xFFB378A5)
    val Plum200 = Color(0xFFE3C9DC)
    val Plum100 = Color(0xFFF0E0EB)
    val Plum050 = Color(0xFFF8EFF5)

    // clay — cost, and the error ramp: a failed field and a negative figure are the same red
    val Clay700 = Color(0xFF8E332C)
    val Clay500 = Color(0xFFB5453C)
    val Clay300 = Color(0xFFDD9B95)
    val Clay100 = Color(0xFFF8E5E2)
}

// ---- dark-theme surfaces ---------------------------------------------------

private val DarkPage = Color(0xFF0F1114)
private val DarkCard = Color(0xFF171A1F)
private val DarkSunken = Color(0xFF111418)
private val DarkRaised = Color(0xFF1D2126)
private val DarkTextStrong = Color(0xFFECEAE5)
private val DarkTextMuted = Color(0xFF9AA0A8)
private val DarkTextFaint = Color(0xFF7B8189)
private val DarkHairline = Color(0xFF262B31)
private val DarkHairlineStrong = Color(0xFF333941)
private val DarkBrand = Color(0xFFC179AC)
private val DarkBrandTint = Color(0xFF2B1F28)
private val DarkBrandText = Color(0xFFD9A8C9)
private val DarkOnBrand = Color(0xFF1A1408)

/**
 * The handful of design-system roles Material 3 has no slot for.
 *
 * Everything else maps onto a stock role — the hairline is `outlineVariant`, muted text is
 * `onSurfaceVariant`, sunken surfaces are `surfaceVariant` — so this stays deliberately
 * small rather than shadowing the scheme.
 */
@Immutable
data class LedgerAccentColors(
    /**
     * Plum for *text and icons on paper*.
     *
     * plum-500 against paper is 3.6:1, which fails 4.5:1 as small text. Filled surfaces
     * (buttons, the FAB) keep `colorScheme.primary` because white-on-plum clears easily,
     * but any plum lettering — links, text buttons, "عرض الكل" affordances — must use this
     * darker step instead.
     */
    val brandText: Color,
    /**
     * The lighter plum, for small *filled* brand marks — a section's leading dash, a
     * progress fill. Not for lettering: it is lighter than [brandText], not darker.
     */
    val brandAccent: Color,
    /** The quietest readable text: inactive tab labels, token captions under a specimen. */
    val textFaint: Color,
    /**
     * One step of emphasis away from a card — a group header banded inside one.
     *
     * There is no Material role for it, because the direction is not the same in both
     * themes: on paper a card is white and its header is *warmer*, while on ink a card is
     * dark and its header is *lighter*. Both are "raised" in the design system's sense, but
     * they land at opposite ends of the container scale, so no single slot holds them.
     */
    val surfaceRaised: Color,
)

private val LightAccents = LedgerAccentColors(
    brandText = LedgerPalette.Plum700,
    brandAccent = LedgerPalette.Plum400,
    textFaint = LedgerPalette.Ink500,
    surfaceRaised = LedgerPalette.Paper050,
)

private val DarkAccents = LedgerAccentColors(
    brandText = DarkBrandText,
    brandAccent = DarkBrand,
    textFaint = DarkTextFaint,
    surfaceRaised = DarkRaised,
)

fun ledgerAccents(dark: Boolean): LedgerAccentColors = if (dark) DarkAccents else LightAccents

val LocalLedgerAccents = staticCompositionLocalOf { LightAccents }

// ---- Light -----------------------------------------------------------------

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = LedgerPalette.Plum500,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = LedgerPalette.Plum100,
    onPrimaryContainer = LedgerPalette.Plum700,
    inversePrimary = LedgerPalette.Plum400,

    // No second brand hue exists, so "secondary" is the ink ramp — the design system's
    // `ink` variant, the high-contrast alternative to plum on paper.
    //
    // `secondaryContainer` is the *inverse* surface rather than a light one because that is
    // the role Material fills a selected chip with, and a selected chip in this system is
    // solid ink with the label knocked out of it. Mapping it to a pale grey instead would
    // leave every filter chip reading as barely-selected.
    secondary = LedgerPalette.Ink800,
    onSecondary = LedgerPalette.Paper050,
    secondaryContainer = LedgerPalette.Ink900,
    onSecondaryContainer = LedgerPalette.Paper050,

    // Nothing in the system is tertiary. Keeping it inside the plum family stops a stock
    // component from introducing an unsanctioned hue on its own initiative.
    tertiary = LedgerPalette.Plum700,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = LedgerPalette.Plum050,
    onTertiaryContainer = LedgerPalette.Plum700,

    // Errors share the clay ramp with "money out": an invalid field and a negative figure
    // are the same red, which is why the design system points --money-cost at both.
    error = LedgerPalette.Clay500,
    onError = Color(0xFFFFFFFF),
    errorContainer = LedgerPalette.Clay100,
    onErrorContainer = LedgerPalette.Clay700,

    background = LedgerPalette.Paper100,
    onBackground = LedgerPalette.Ink900,
    surface = LedgerPalette.Paper000,
    onSurface = LedgerPalette.Ink900,
    surfaceVariant = LedgerPalette.Paper200,
    onSurfaceVariant = LedgerPalette.Ink600,

    // Tonal elevation is switched off by pointing the tint at the surface it composites
    // over: the result is the surface, unchanged. Depth here is a hairline, not a tint —
    // nothing floats and nothing lifts on press.
    surfaceTint = LedgerPalette.Paper000,

    inverseSurface = LedgerPalette.Ink900,
    inverseOnSurface = LedgerPalette.Paper050,
    outline = LedgerPalette.Paper400,
    outlineVariant = LedgerPalette.Paper300,
    scrim = LedgerPalette.Ink900,
    surfaceBright = LedgerPalette.Paper000,
    surfaceDim = LedgerPalette.Paper300,
    surfaceContainerLowest = LedgerPalette.Paper000,
    surfaceContainerLow = LedgerPalette.Paper050,
    surfaceContainer = LedgerPalette.Paper100,
    surfaceContainerHigh = LedgerPalette.Paper200,
    surfaceContainerHighest = LedgerPalette.Paper300,
)

// ---- Dark ------------------------------------------------------------------

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkBrand,
    onPrimary = DarkOnBrand,
    primaryContainer = DarkBrandTint,
    onPrimaryContainer = DarkBrandText,
    inversePrimary = LedgerPalette.Plum500,

    // The dark theme's inverse surface is the light one, so a selected chip inverts too.
    secondary = LedgerPalette.Ink200,
    onSecondary = LedgerPalette.Ink900,
    secondaryContainer = LedgerPalette.Paper050,
    onSecondaryContainer = LedgerPalette.Ink900,

    tertiary = DarkBrandText,
    onTertiary = DarkOnBrand,
    tertiaryContainer = Color(0xFF20181D),
    onTertiaryContainer = DarkBrandText,

    error = Color(0xFFE79A92),
    onError = Color(0xFF3A1A17),
    errorContainer = Color(0xFF3A1A17),
    onErrorContainer = Color(0xFFF2BDB7),

    background = DarkPage,
    onBackground = DarkTextStrong,
    surface = DarkCard,
    onSurface = DarkTextStrong,
    surfaceVariant = DarkSunken,
    onSurfaceVariant = DarkTextMuted,

    surfaceTint = DarkCard,

    inverseSurface = LedgerPalette.Paper050,
    inverseOnSurface = LedgerPalette.Ink900,
    outline = DarkHairlineStrong,
    outlineVariant = DarkHairline,
    scrim = Color(0xFF000000),
    surfaceBright = DarkRaised,
    surfaceDim = DarkPage,
    surfaceContainerLowest = Color(0xFF0B0D10),
    surfaceContainerLow = DarkSunken,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkRaised,
    surfaceContainerHighest = Color(0xFF23272D),
)
