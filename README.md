# Valry

Offline-first Native Android daily personal finance ledger built with **Kotlin**, **Jetpack Compose**, **Android 17 Material Design 3 Expressive**, and **Chris Banes Haze 2.2.0** interactive Liquid Glass navigation surfaces.

See [CHANGELOG.md](./CHANGELOG.md) for full version release history.

---

## Features

- **Merged Beranda & Analytics (`HomeScreen`)**
  - Time-aware bilingual greeting (`Selamat pagi/siang/sore/malam` or `Good morning/afternoon/evening`) paired with an animated `PrivacyEyeToggleButton` that blinks and rolls every Rupiah metric and chart figure (`CashflowSummaryHeader`, `WalletOverviewBanner`, `SpendingTrendChart`, `CategoryBreakdownCard`) behind crisp masked dots, plus a default local profile avatar shortcut to Settings.
  - Scroll-reactive monthly cashflow header (`CashflowSummaryHeader`) that collapses smoothly as you scroll and pins a compact solid tonal `PinnedCashflowStickyHeader` beneath the status bar, paired with period switchers (`7 Hari / Bulan Ini / 3 Bulan`), Cubic Bezier **Spending Trend Chart** with scrubbing bead, and **Category Breakdown Donut** with quick drill-down to `Transaksi`.
  - Morphing Speed-Dial `+` Glass FAB that springs staggered `Pemasukan` / `Pengeluaran` child FABs straight into `AddEditTransactionSheet` with a contextual Expense/Income state badge (no redundant switcher) and compact Category/Wallet picker sheets.

- **Searchable Transaction History (`TransactionsScreen`)**
  - Daily grouped transaction list with symmetrical Emerald `positive` income and Coral-Clay `negative` expense nominals.
  - Clean single-row grouped filter bar (`Semua`, `Kategori`, `Periode`, `Dompet`) backed by Fluid Morph bottom sheets supporting transaction type + sorting, multi-category grid selection, 6-mode period picking (`Semua`, `Bulan Ini`, `Bulan-Tahun`, `Tahun`, `Tanggal`, `Rentang`), and multi-wallet selection.
  - Scroll-aware Liquid Glass floating `"Search"` pill anchored above the Liquid Glass dock (hides during scroll and reappears 0.8s after idle) that morphs into a focused search sheet.
  - Intentional 68%-threshold swipe-to-delete with hinged trash lid animation, card-into-bin swallow choreography, undo snackbar, and container-transform edit sheet (`AddEditTransactionSheet`).

- **Multi-Wallet Management (`WalletScreen`)**
  - Track cash, bank accounts, and e-wallets (`Tunai`, `Rekening Bank`, `E-Wallet`, or custom wallets) with a `"Total Saldo"` hero card and animated balance privacy toggle (`PrivacyEyeToggleButton`, `AnimatedHeroAmount`, and `PrivacyAnimatedText`) matching `Beranda`.
  - Expandable wallet cards showing initial balance, income, and expense totals, wallet ordering, `WalletEditorSheet`, and `WalletTransferSheet` for transfers between wallets.

- **Financial Planning (`PlanningScreen`)**
  - **Anggaran**: Overall monthly and per-category expense budgets tracked live against transactions (`BudgetEditorSheet`).
  - **Tagihan**: Scheduled monthly bills with one-tap `"Tandai Lunas"` logging directly into your active wallet (`BillEditorSheet`).
  - **Tujuan**: Savings goals with live progress tracking and quick contribution deposits (`GoalEditorSheet`, `GoalDepositSheet`).

- **Grouped Settings, Bilingual UI, Categories, CSV Export & In-App Updates (`SettingsScreen`)**
  - Clean connected preference rows opening focused sheets for **Tema & Warna** (Theme Mode `Sistem`/`Terang`/`Gelap`, Material You Dynamic Color, 5 WCAG-AA accent palettes), **Efek Liquid Glass** slider (`Frosted`, `Seimbang`, `Crystal`), and live **Bahasa** switching (`Bahasa Indonesia` & `English`).
  - Full customizable category manager (`Kelola Kategori`) with 29 icons, 12 color tokens, and soft archiving.
  - Export all recorded transactions to a UTF-8 `.csv` spreadsheet via Android's document picker.
  - **Periksa Pembaruan**: On-demand updater connected directly to GitHub Releases with SHA-256 verification, download progress bar, and direct `FileProvider` installer handoff.

- **Offline-First Storage, Privacy & Adaptive High Refresh Rate**
  - Zero trackers, zero ads, and zero background telemetry. Internet access is used strictly on-demand when you check or download app updates in `Pengaturan > Periksa Pembaruan`.
  - All financial data is stored locally on-device in **Room** SQLite with non-destructive migrations (`MIGRATION_1_2`).
  - `AdaptiveRefreshRateManager` dynamically unlocks 90Hz / 120Hz / 144Hz / LTPO display modes matching device settings and Android 15+ touch frame-rate boost while stepping down cleanly when Battery Saver or a 60Hz cap is active.

---

## Material Design 3 Expressive + Liquid Glass Architecture

Valry combines authentic Android 17 Material 3 Expressive geometry with official **Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`):

- `MaterialExpressiveTheme` powered by `MotionScheme.expressive()` paired with `AdaptiveRefreshRateManager`, pre-composed 5-tab `HorizontalPager` navigation (`ValryRootScreen`), and eager state flows (`SharingStarted.Eagerly`).
- Borderless tonal surface layering (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`), Connected Group Geometry (`groupedItemShape`), and press/selection corner morphing (`Shape.kt`, `MotionSpecs.kt`).
- Full-width 5-tab floating `GlassBottomDock` using `hazeGlassContainer` + `hazeGlass` over `hazeSource(hazeState)` synced with `LocalConfiguration` night mode, tunable optical refraction intensity, two-spring velocity-stretching tab pills, and horizontal thumb-scrubbing, topped by Accent-Tinted Liquid Glass floating controls (`ContextualDockFab`, Speed-Dial child FABs, and the floating `Search` pill).

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` (JVM `17`) |
| **UI and Motion** | Jetpack Compose (BOM `2026.12.00`), Material 3 Expressive `1.5.0`, `graphics-shapes 1.0.1`, Haze Glass `2.2.0` |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow` (`SharingStarted.Eagerly`), Compose `HorizontalPager` |
| **Persistence** | Room `2.8.5` (Schema v2 + `MIGRATION_1_2`) + KSP `2.3.15` |
| **Dependency Injection** | Hilt `2.61` |
| **Build System** | AGP `9.5.3`, Gradle `9.9.3`, `minSdk = 26`, `compileSdk = 37` (`minor = 2`) |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Download and Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release) or update directly in-app via **Pengaturan > Periksa Pembaruan** (available in `v1.4.2+`).
2. Download **`valry-v1.5.1.apk`** (or newer) on your Android device (Android 8.0 / API 26 or newer).
3. **Note for v1.4.1 and older builds:** Perform one final uninstall before installing `v1.4.2` or newer (you can export your transactions via **Pengaturan > Ekspor Transaksi ke CSV** first), because earlier CI builds used ephemeral debug certificates. All releases from **`v1.4.2`** onwards are signed with the same permanent release certificate and update in-place cleanly via **Pengaturan > Periksa Pembaruan**.
4. Tap the downloaded APK and allow **Install unknown apps** if prompted.

### Option 2: Build from Source
1. Clone this repository:
   ```bash
   git clone https://github.com/ariefmohajerani/valry.git
   ```
2. Ensure Android SDK Platform 37.2 (`platforms;android-37.2`) and JDK 21 are installed in **Android Studio**, wait for Gradle Sync, then click **Run (`app`)**.
3. Or build the R8-optimized release APK and run tests from the command line:
   ```bash
   ./gradlew testDebugUnitTest assembleRelease lintDebug
   ```
   The compiled APK is written to `app/build/outputs/apk/release/app-release.apk`.
