# Hotspot Ledger — Android

Native Android implementation (Kotlin + Jetpack Compose) of the `Hotspot Ledger.dc.html`
design prototype from the Claude Design handoff bundle. RTL Arabic, offline-first,
Room-backed local storage.

## Stack

- Kotlin + Jetpack Compose, **Material 3 Expressive** (`MaterialExpressiveTheme`), no XML layouts
- Room for local persistence (`app/src/main/java/.../data`)
- **Navigation-Compose with type-safe `@Serializable` routes** (`ui/navigation/`) — a real
  back stack, so system back works everywhere and state survives process death
- A token-driven design system (`ui/theme/`): full M3 colour schemes for light and dark,
  an extended `MoneyColors` set for revenue/cost semantics, a spacing scale, and Tajawal
  in four real weight files
- Icons from `com.composables:icons-lucide-android`
- All user-facing strings live in `res/values/strings.xml`

## Building

```
./gradlew assembleDebug     # or open in Android Studio and let it sync
./gradlew test              # the money tests — see "The profit waterfall" below
```

Toolchain: AGP 8.13.2, Kotlin 2.3.21, Gradle 8.14.3, compileSdk 36, minSdk 26.

`material3` is pinned to `1.5.0-alpha14` in `gradle/libs.versions.toml` rather than taken
from the Compose BOM. Material 3 Expressive is not public API in material3 1.4.0 stable —
`MaterialExpressiveTheme` and `ExperimentalMaterial3ExpressiveApi` are `internal` there.
alpha14 is the newest alpha that builds on this toolchain; alpha20+ require compileSdk 37
and AGP 9.x. Everything else in the UI is stable API, so dropping back to 1.4.0 would cost
only the expressive theme entry point.

## Structure

```
app/src/main/java/com/hotspotledger/app/
  data/            Room entities, DAOs, database, seed data, repository
                    (computeLedgerState() is the Kotlin port of the
                    prototype's computeAll() waterfall calc)
                    Register.kt      unified cross-table transaction model
                    Migrations.kt    every schema migration, additive only
                    DbSafetyBackup.kt  pre-migration snapshot of the db files
  data/report/     LedgerMath.kt    the period-aware profit waterfall
  ui/theme/        Color, MoneyColors, Type, Shape, Spacing, Theme
  ui/components/   Money text, cards, stat tiles, inputs, empty/error states
  ui/navigation/   Routes, LedgerNavHost, LedgerScaffold
  ui/forms/        Typed per-sheet form models with validation
  ui/sheets/       The editing sheets and the router that dispatches them
  ui/screens/      Home, Activity, Cards, Money, More, Reports, Detail, Onboarding
  ui/i18n/         Resource-backed display names for the domain enums
  ui/LedgerViewModel.kt   The ledger stream, every write, undo
  MainActivity.kt
```

## The profit waterfall

Every reported figure — the live all-time state and any dated report — is computed by
`data/report/LedgerMath.kt`. `computeLedgerState()` is simply the all-time caller:
it invokes `computeCardTx()` and `aggregateWaterfall()` with `ReportPeriod.AllTime`.

This matters because card-transaction revenue is *derived*, not stored: it depends on
each reseller's per-package commission override. Aggregating it a second time — in SQL,
or in a separate reporting engine — would create a second version of the number the
business runs on. Simple stored amounts (expenses, purchases, debts, bank rows) can
safely be summed in SQL; card revenue cannot.

`WaterfallGoldenTest` guards this. Its expected values were derived by hand from
`WaterfallFixture` rather than captured from a run, so it is an independent oracle.
**If it fails after a change, the change moved money — find out why rather than
updating the expectation.**

## Database migrations

The database is **additive only**: columns are added, never dropped, renamed or
re-typed. `fallbackToDestructiveMigration()` was removed — it silently deleted
the entire ledger on any version mismatch — and must not come back. The full
policy is documented on `AppDatabase`.

`exportSchema` is on, so every version's schema JSON lands in `app/schemas/` and
must be committed: Room validates each migration against it, and a version whose
schema was never exported can never be migrated *from*.

Before running the migration tests, recover the v4 baseline once. It predates
`exportSchema` being enabled and cannot be regenerated from current source:

```
git stash                       # back to the v4 entity definitions
./gradlew :app:kspDebugKotlin    # writes app/schemas/.../4.json
git stash pop
```

Then:

```
./gradlew test                   # register logic (pure JVM, no device)
./gradlew connectedAndroidTest   # migration tests (needs a device/emulator)
```

`MigrationTest` is the guarantee that no user loses a row on upgrade. Treat a
failure there as a release blocker.

## Known gaps

- **No runtime verification yet.** The rebuilt UI compiles and the money tests pass, but
  it has not been launched on a device or emulator — none was available on the build
  machine. Everything under "Verifying the UI" below still needs a real run.
- Card transactions have no update path in the repository (create and delete only), so the
  register offers edit on expense/purchase/debt rows and delete on all of them.
- `addCardTx` and `addDebt` hard-code `todayIso()`, so card movements and new debts cannot
  be backdated.
- Bank import is still a stub: there is no file picker and no parser, because the
  repository has no `addBankTx`. The screen renders rows that are already in the table.
- `MethodRow.net` sums inflows and outflows with the same sign, so it is throughput rather
  than a balance. The UI labels it "حركة الأموال" instead of calling it a net figure.
- Counterparties are free-text strings duplicated across six tables, so a typo creates a
  second party. Suggestion chips in the forms mitigate this but do not prevent it.
- Card transaction amounts are recomputed from the *current* package price, so editing a
  package retroactively changes historical revenue. Changing this would alter reported
  figures and needs its own migration.
- No app icon artwork beyond a simple placeholder adaptive icon.

## Verifying the UI

The unit tests cover the money math, not the interface. After a build, check on a device:

- **Back navigation** from every screen and detail route, including predictive back.
- **Process death**: enable "Don't keep activities", navigate deep, background, return.
- **First run**: clear app data — onboarding should appear, not a wall of zeroes.
- **Dark mode cold start**: no white flash, system bars follow the theme.
- **Delete + undo** for each entity, especially the linked ones (a card transaction and its
  debt; a purchase with its asset and debt; an asset sale and the stock it restores).
- **Accessibility**: a TalkBack pass, and the layout at 200% font scale.
