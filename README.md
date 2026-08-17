# Hotspot Ledger — Android

Native Android implementation (Kotlin + Jetpack Compose) of the `Hotspot Ledger.dc.html`
design prototype from the Claude Design handoff bundle. RTL Arabic, offline-first,
Room-backed local storage.

## Stack

- Kotlin + Jetpack Compose (Material3), no XML layouts
- Room for local persistence (`app/src/main/java/.../data`)
- Single-activity, state-based navigation mirroring the prototype's flat
  `Component.state` shape (`ui/nav/AppViewModel.kt`)
- Design tokens ported 1:1 from `colors_and_type.css` (`ui/theme/`)
- Icons are the prototype's original SVG path data, parsed at draw-time with
  `androidx.compose.ui.graphics.vector.PathParser` (`ui/icons/LedgerIcons.kt`)

## Building

This was written in a sandboxed environment with no Android SDK and no network
access to Google's Maven repo, so it could not be compiled or run here — the
source was reviewed carefully by hand instead (see the session transcript).
To build:

```
./gradlew assembleDebug   # or open in Android Studio and let it sync
```

If `gradlew` is missing the wrapper jar, open the project in Android Studio —
it will offer to regenerate the Gradle wrapper on sync — or run `gradle wrapper`
with a local Gradle install.

## Structure

```
app/src/main/java/com/hotspotledger/app/
  data/            Room entities, DAOs, database, seed data, repository
                    (computeLedgerState() is the Kotlin port of the
                    prototype's computeAll() waterfall calc)
  ui/theme/        Colors, type scale, Tajawal font, shapes
  ui/icons/        SVG path constants + Canvas-based icon renderer
  ui/components/   Shared chrome (top bar, tabs, cards, inputs)
  ui/nav/          App-level UI state + AppViewModel
  ui/screens/      One file per tab area (Home, Cards, Money, More, Detail)
  ui/sheet/        The "add new entry" bottom sheet (11 form variants)
  ui/App.kt        Root composable wiring everything together
  MainActivity.kt
```

## Known gaps vs. the prototype

- Date fields (expense/purchase date) are plain text inputs (`yyyy-mm-dd`)
  rather than a native date picker dialog.
- No app icon artwork beyond a simple placeholder adaptive icon.
