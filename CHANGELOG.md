# Changelog

All notable changes to **Valry** are documented in this file.

## [v1.4.3] - 2026-12-17

### Fixed
- **Dark Mode `TransactionsScreen` & Window Canvas**: Added explicit theme background fills to `TransactionsScreen`, `ValryRootScreen`, and `MainActivity`'s `decorView`, plus stronger dark-mode surface contrast for grouped filter chips (`surfaceContainer` / `onSurface`).
- **True Dark & Light Haze `GlassBottomDock` Sync**: Synchronized `LocalConfiguration.uiMode` night bits in `ValryTheme` with Valry's in-app Theme Mode (`Sistem`, `Terang`, `Gelap`) so Haze 2.2.0 applies true dark obsidian glass physics in Dark Mode even when the Android OS is in Light Mode.
- **Accidental Swipe-to-Delete Sensitivity**: Replaced M3 `SwipeToDismissBox` with an intentional horizontal drag handler requiring a 68% swipe threshold before arming deletion.

### Added
- **Configurable Liquid Glass Intensity (`SettingsScreen` & `GlassBottomDock`)**: Added `"Efek Liquid Glass"` slider and quick presets (`Frosted`, `Seimbang`, `Crystal`) persisted via `SharedPreferences` to control refraction, blur radius, specular rim highlights, edge dispersion, and tint depth live.
- **Swipe-Into-Trash Choreography (`DailyTransactionSection`)**: Added a custom hinged `AnimatedTrashBin` canvas whose lid pops open as you drag, swings wide on release, pulls the shrinking card smoothly along an arc into the open bin, snaps shut with a gulp bounce, and collapses cleanly before Undo Snackbar delivery.

## [v1.4.2] - 2026-12-17

### Added
- **In-App Updater in `SettingsScreen`**: Added `"Periksa Pembaruan"` under `Tentang` (`AppUpdateRepository`, `SettingsViewModel`, `AppUpdateSheet`) that queries GitHub Releases, displays release notes and file size, streams APK downloads with live progress and SHA-256 verification, guides one-time `"Install unknown apps"` permission (`ACTION_MANAGE_UNKNOWN_APP_SOURCES`), and launches Android's PackageInstaller directly via `FileProvider`.
- **Permanent Release Signing Keystore**: Configured `signingConfigs.release` in Gradle backed by GitHub Actions Secrets (`VALRY_KEYSTORE_BASE64`, `VALRY_KEYSTORE_PASSWORD`, `VALRY_KEYSTORE_ALIAS`, `VALRY_KEYSTORE_PASSWORD`) and verified via `apksigner` in CI so every release from `v1.4.2` onwards updates cleanly in-place without uninstalling or losing Room data.

### Changed
- **Network & Manifest Permissions**: Added `INTERNET`, `REQUEST_INSTALL_PACKAGES`, and an internal cache `FileProvider` strictly for user-initiated on-demand GitHub Release updates while keeping financial data 100% offline with zero analytics or background requests.

## [v1.4.1] - 2026-12-17

### Changed
- **Grouped Transaction Filter Bar (`TransactionsScreen`)**: Replaced the stacked search box, segmented type/scope controls, month switcher, and inline filter row with a clean `"Transaksi"` header (plus conditional `"Reset"`) and 1 horizontal row of 4 grouped filter pills (`Semua`, `Kategori`, `Periode`, `Dompet`).
- **Bottom Sheet Filters (`TransactionFilterSheets`)**:
  - `Semua` opens `TransactionTypeSortSheet` for transaction type (`Semua`, `Pengeluaran`, `Pemasukan`) and sort order (`Terbaru`, `Terlama`, `Nominal Terbesar`, `Nominal Terkecil`).
  - `Kategori` opens `TransactionCategoryFilterSheet` with a 4-column circular icon grid supporting multi-category selection, `"Reset"`, and `"Terapkan"`.
  - `Periode` opens `TransactionPeriodFilterSheet` with 6 single-choice modes (`Semua`, `Bulan Ini`, `Bulan-Tahun`, `Tahun`, `Tanggal`, `Rentang`) and inline month/year/date pickers.
  - `Dompet` opens `TransactionWalletFilterSheet` for multi-wallet selection.

### Added
- **Floating Search Pill (`ValryRootScreen` & `TransactionSearchSheet`)**: Added a compact floating `"Search"` pill centered above the Liquid Glass dock on `Tab Transaksi` that appears immediately on tab entry, hides while scrolling, reappears `0.8s` after scrolling stops, and morphs into a focused search sheet with quick category/wallet shortcuts and live result count.

## [v1.4.0] - 2026-12-17

### Added
- **5-Tab Architecture (`Beranda`, `Transaksi`, `Dompet`, `Perencanaan`, `Pengaturan`)**: Full-width Chris Banes Haze `2.2.0` Liquid Glass bottom dock paired with a contextual M3 Expressive action button above the dock that morphs smoothly into sheets via `FluidMorphSheet`.
- **Tab Dompet (`WalletScreen`)**: Multi-wallet tracking (`Tunai`, `Rekening Bank`, `E-Wallet`, and custom wallets) with a `"Total Saldo"` hero card, persisted Eye privacy toggle, expandable per-wallet cashflow details, wallet ordering, `WalletEditorSheet`, `WalletTransferSheet` (inter-wallet transfers), and wallet selection inside `AddEditTransactionSheet`.
- **Tab Perencanaan (`PlanningScreen`)**: Monthly planning workspace with `< Bulan Tahun >` switcher and three sub-tabs:
  - `Anggaran`: Monthly total and per-category spending limits evaluated live against recorded expenses (`BudgetEditorSheet`).
  - `Tagihan`: Monthly scheduled bills with due dates and one-tap `"Tandai Lunas"` that logs an expense directly to the active wallet (`BillEditorSheet`).
  - `Tujuan`: Savings goals with target progress tracking and quick deposits (`GoalEditorSheet`, `GoalDepositSheet`).
- **Tab Pengaturan (`SettingsScreen`)**: Local profile placeholder card (`ProfileEditorSheet`), Theme Mode (`Sistem`, `Terang`, `Gelap`), Material You Dynamic Color toggle, 5 WCAG-AA curated Accent Palettes (`Slate Indigo`, `Eucalyptus`, `Cobalt`, `Terracotta`, `Rose Plum`), Category Management sheet (`Kelola Kategori`), real Storage Access Framework CSV transaction export (`Ekspor Transaksi ke CSV`), and in-app `Catatan Rilis`.
- **Greeting & Default Profile Avatar**: Time-of-day Indonesian greeting (`Selamat pagi`, `siang`, `sore`, `malam`) and default circular profile avatar shortcut on `Beranda`.
- **Room Schema v2 & Non-Destructive Migration (`MIGRATION_1_2`)**: Preserves existing user transactions safely while introducing `wallets`, `budgets`, `planned_bills`, and `saving_goals`.

### Changed
- **Merged `Beranda` + `Analitik`**: Consolidated hero cashflow summary, total wallet balance strip, period controls (`7 Hari`, `Bulan Ini`, `3 Bulan`), `SpendingTrendChart`, and `CategoryBreakdownCard` into `HomeScreen`.
- **Dedicated `Transaksi` History Tab (`TransactionsScreen`)**: Moved daily grouped transaction history out of `Beranda` into `Transaksi` with live search (note, category, wallet), time scope selector, type segmented control, wallet filter, category filter, sort order (`Terbaru`, `Terlama`, `Nominal Terbesar`, `Nominal Terkecil`), and filtered summary totals.
- **Automated Release Notes**: GitHub Actions release workflow now extracts matching version notes directly from `CHANGELOG.md`.

## [v1.3.1] - 2026-12-17

### Fixed
- Fixed `GlassBottomDock` indicator pill getting stuck mid-drag by keying `.pointerInput(tabs.size)`, keeping callbacks updated with `rememberUpdatedState`, using `try/finally`, and rendering the two-spring pill directly in `drawBehind`.
- Fixed `AnalyticsScreen` adjacent page edge bleed onto `HomeScreen` inside `HorizontalPager` using `.clipToBounds()`, zero horizontal parallax translation, and zero alpha for off-screen pages.
- Upgraded `ExpressiveSegmentedControl` to draw-phase two-spring pill animation with horizontal finger-scrubbing and directional slide animations on filtered lists.
- Refactored `FluidMorphSheet` to zero-relayout GPU `graphicsLayer` + `drawBehind` transforms and enabled R8 release minification (`2.05 MB` APK).

## [v1.3.0] - 2026-12-17

### Added
- Added draw-phase per-glyph odometer `FluidCurrencyDisplay` engine, in-window container-transform `FluidMorphSheet` with `PredictiveBackHandler`, and `HorizontalPager` navigation transitions.

## [v1.2.0] - 2026-12-16

### Changed
- Redesigned Valry with Android 17 Material Design 3 Expressive Slate-Indigo + optional Material You Dynamic Color palette, Connected Group Geometry (`groupedItemShape`), and `MaterialShapes` polygons.

## [v1.1.0] - 2026-12-16

### Changed
- Migrated Liquid Glass dock surfaces to official Chris Banes Haze `2.2.0` (`hazeSource`, `hazeGlassContainer`, `hazeGlass`, `GlassStyle.regular.material3`).

## [v1.0.1] - 2026-12-16

### Fixed
- Integrated `antislop` contrast checks, 44dp minimum touch targets, accessible semantics, and borderless tonal layering.

## [v1.0.0] - 2026-12-16

### Added
- Initial release of Valry offline-first Native Android personal finance tracker with Room local persistence, daily transaction keypad, spending analytics, and customizable categories.
