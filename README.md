# Valry

Offline-first Native Android daily personal finance ledger built with **Kotlin**, **Jetpack Compose**, **Android 17 Material Design 3 Expressive**, **Chris Banes Haze 2.2.0** interactive Liquid Glass navigation surfaces, **Firebase Auth**, and **Cloud Firestore** sync.

See [CHANGELOG.md](./CHANGELOG.md) for full version release history.

---

## Features

- **Guest Mode Trial & Gmail Firebase Auth (`ValryAuthScreen`, `GuestAuthSheets`, `ValryOnboardingScreen`)**
  - Clean minimalist welcome screen offering Gmail Sign In / Sign Up alongside **Masuk sebagai Tamu** (`GuestModeIntroSheet`), letting new users try every Valry feature immediately with an upfront disclaimer that Guest data stays locally on the current device and will not transfer when changing phones or uninstalling.
  - Smooth **Guest -> Google Cloud Upgrade (`GuestGoogleUpgradeSheet`)** inside **Tab `Me`** or `ValryAuthScreen`: when connecting a Gmail account while local Guest data exists, users choose whether to **Bawa Data Lokal ke Database** (merges safely into new or existing Firestore accounts) or **Mulai Bersih Tanpa Data Tamu** (`CARRY_OVER_LOCAL_DATA` vs `USE_CLOUD_OR_START_CLEAN`).
  - Strict login verification checks Cloud Firestore `users/{uid}` on the server before permitting login access, showing a localized prompt to sign up first if the Gmail address has not registered yet.
  - First-time Gmail sign-up (without Guest carry-over) flows through a 4-step introduction covering nickname confirmation & language, live Theme / Material You / interactive Haze `2.2.0` `LiquidGlassDockPreviewCard` presets, optional opening wallet balances + `Sembunyikan Saldo Saat Buka`, and optional monthly budget setup.
  - Automatically syncs Gmail profile photo into `HomeScreen`, Tab `Me`, onboarding, and profile editing with an offline-cached `UserProfileAvatar`, defaulting display names to the Gmail first nickname (editable anytime in `Me`).

- **Merged Beranda, Smart Insight & Deep Gemini Analysis (`HomeScreen`, `SmartInsightEngine`, `GeminiFinancialAdvisorRepository`)**
  - Enlarged personal `HomeGreetingCard` featuring time-aware bilingual greeting (`Selamat pagi/siang/sore/malam` or `Good morning/afternoon/evening`), formatted day & date (`DateRangeHelper.formatFullDate`), `52dp` synced Gmail profile avatar, 2-line full-width display name without truncation, animated `PrivacyEyeToggleButton`, and an interactive `Hari ini` / `Today` expense quick-pill with `+ Catat` / `+ Log` action.
  - Zero-cost on-device **Smart Insight** card (`0` API calls, works offline, respects `PrivacyEyeToggleButton`) highlighting urgent bills due within 3 days, Today Spending Brake status, budget thresholds, top dominant category share, 7-day pace changes, and monthly savings surplus.
  - Interactive **Deep Gemini Analysis** morphing sheet powered by **Firebase AI Logic (`firebase-ai`)** on the Spark free-tier **Gemini Developer API** (`GenerativeBackend.googleAI()`), sending pre-computed `< 280`-token financial summaries across 3 lenses (`Arus Kas | Audit Hemat | Strategi Tabung`), streaming tailored 3-paragraph advice through a 4-model free-tier cascade with SHA-256 fingerprint caching, 15s refresh cooldown, and deterministic `LocalDeepAdvisorFallback` when offline or rate-limited.
  - Scroll-reactive cashflow header (`CashflowSummaryHeader`) collapsing smoothly into `PinnedCashflowStickyHeader`, paired with 4 period switchers (**`Hari Ini | 7 Hari | Bulan Ini | 3 Bulan`** / **`Today | 7 Days | Month | 3 Months`**) and a 3-way focus switcher (**`Pengeluaran` | `Pemasukan` | `Total`**). Selecting `Hari Ini` shows 6 intraday 4-hour chart buckets (`00:00` to `20:00`) and a live **Today Spending Brake** (`TodaySpendingGuardrail`), while **`Total`** computes signed **Income minus Expenses** (`netBalance` / `netAmount`) alongside a dual-line chart & proportional 2-slice donut with history drill-down (`Transaksi`).
  - Morphing Speed-Dial `+` Glass FAB that springs staggered `Pemasukan` / `Pengeluaran` child FABs straight into `AddEditTransactionSheet` with native system numeric keyboard input (`NativeAmountInputCard` with `KeyboardType.Number`), live non-negative wallet balance guard (`InsufficientBalanceBanner`), quick-increment Rupiah chips, and compact Category/Wallet picker sheets.

- **Searchable Transaction History (`TransactionsScreen`)**
  - Daily grouped transaction list with symmetrical Emerald `positive` income and Coral-Clay `negative` expense nominals.
  - Clean single-row grouped filter bar (`Semua`, `Kategori`, `Periode`, `Dompet`) backed by Fluid Morph bottom sheets supporting transaction type + sorting, multi-category grid selection, 6-mode period picking (`Semua`, `Bulan Ini`, `Bulan-Tahun`, `Tahun`, `Tanggal`, `Rentang`), and multi-wallet selection.
  - Scroll-aware Liquid Glass floating `"Search"` pill anchored above the Liquid Glass dock (hides during scroll and reappears 0.8s after idle) that morphs into a focused search sheet.
  - Intentional 68%-threshold swipe-to-delete with hinged trash lid animation, card-into-bin swallow choreography, undo snackbar, and container-transform edit sheet (`AddEditTransactionSheet`).

- **Multi-Wallet Management & Non-Negative Balance Guard (`WalletScreen`)**
  - Track cash, bank accounts, and e-wallets (`Tunai`, `Rekening Bank`, `E-Wallet`, or custom wallets) with a `"Total Saldo"` hero card, animated balance privacy toggle (`PrivacyEyeToggleButton`, `AnimatedHeroAmount`, and `PrivacyAnimatedText`) matching `Beranda`, and `WalletBalanceValidator` preventing any transaction, transfer, bill payment, or initial balance edit from dropping a wallet below `Rp 0`.
  - Streamlined `WalletEditorSheet` and `WalletTransferSheet` featuring native system numeric keyboard input (`NativeAmountInputCard`), live shortfall banners, and grouped 2-column `Warna Dompet` & `Ikon Dompet` picker cards opening dedicated `FluidMorphSheet` pickers.
  - Interactive `WalletDeleteSheet` close workflow giving users the choice to atomically transfer remaining funds (full balance or custom amount) to another active wallet or archive directly into `Archived Wallets`, where archived cards retain icons, hidden-aware balances, and one-tap restore.

- **Financial Planning (`PlanningScreen`, `PlanningSheets`)**
  - Harmonized M3 + Liquid Glass Planning workspace with directional spring transitions between **Anggaran**, **Tagihan**, and **Tujuan**, tonal month selector, and synchronized global `PrivacyEyeToggleButton` masking across all budgets, bills, and savings goals.
  - Native system numeric keyboard input (`NativeAmountInputCard`) across all Planning modals (`BudgetEditorSheet`, `BillEditorSheet`, `GoalEditorSheet`, `GoalDepositSheet`), paired with `FluidMorphSheet` pickers for budget scope, bill categories, goal colors, and goal icons plus non-negative wallet guard when marking bills paid.

- **Upgraded Tab `Me` (`SettingsScreen`, `SettingsSheets`)**
  - Account & Cloud Sync status hero card displaying live sync state, offline queue count, manual Sync trigger, and editable nickname backed by Gmail photo.
  - **Ringkasan Finansialku**: Live Net Worth (respecting privacy mask), monthly Savings Rate, consecutive daily Logging Streak, monthly active logging days, and one-tap Planning shortcut.
  - **Kebiasaan & Privasi**: `Sembunyikan Saldo Saat Buka` auto-hide switch and daily logging reminder scheduler (`DailyReminderSheet` + `DailyReminderScheduler` supporting any custom 24-hour `HH:mm` time via dial/keyboard `TimePicker` plus 3 quick templates `08:00`, `13:00`, `20:30`).
  - Clean connected preference rows opening focused sheets for **Tema & Warna**, **Efek Liquid Glass**, live **Bahasa** switching (`Bahasa Indonesia` & `English`), **Kelola Kategori**, **Ekspor Transaksi ke CSV**, **Hapus Data Transaksi** (clear all local & Cloud Firestore transactions while keeping wallets, categories, budgets, and goals), **Periksa Pembaruan** (GitHub Releases APK updater), **Catatan Rilis**, **Terms of Use**, **Privacy Policy**, and **Sign Out**.

- **Offline-First Storage, Outbox Cloud Sync & Adaptive High Refresh Rate**
  - Signed-in sessions launch immediately (0ms wait) from **Room** SQLite (`Schema v3` + `MIGRATION_2_3`) and Firestore offline cache (`PersistentCacheSettings`) using non-deleting upserts that keep local foreign keys intact.
  - Any creates, updates, or deletes made offline enqueue safely in `PendingSyncEntity` and flush automatically in foreign-key order (with `WriteBatch` delete batching) to Cloud Firestore on project `valry-9ea7c` as soon as connectivity returns.
  - Zero third-party ads or analytics trackers.
  - `AdaptiveRefreshRateManager` dynamically unlocks 90Hz / 120Hz / 144Hz / LTPO display modes matching device settings and Android 15+ touch frame-rate boost while stepping down cleanly when Battery Saver or a 60Hz cap is active.

---

## Material Design 3 Expressive + Liquid Glass Architecture

Valry combines authentic Android 17 Material 3 Expressive geometry with official **Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`):

- `MaterialExpressiveTheme` powered by `MotionScheme.expressive()` paired with `AdaptiveRefreshRateManager`, pre-composed 5-tab `HorizontalPager` navigation (`ValryRootScreen`), and eager state flows (`SharingStarted.Eagerly`).
- Borderless tonal surface layering (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`), Connected Group Geometry (`groupedItemShape`), and press/selection corner morphing (`Shape.kt`, `MotionSpecs.kt`).
- Full-width 5-tab floating `GlassBottomDock` (`Beranda`, `Transaksi`, `Dompet`, `Perencanaan`, `Me`) using `hazeGlassContainer` + `hazeGlass` over `hazeSource(hazeState)` synced with `LocalConfiguration` night mode, tunable optical refraction intensity, two-spring velocity-stretching tab pills, and horizontal thumb-scrubbing, topped by Accent-Tinted Liquid Glass floating controls (`ContextualDockFab`, Speed-Dial child FABs, and the floating `Search` pill).

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` (JVM `17`) |
| **UI and Motion** | Jetpack Compose (BOM `2026.12.00`), Material 3 Expressive `1.5.0`, `graphics-shapes 1.0.1`, Haze Glass `2.2.0` |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow` (`SharingStarted.Eagerly`), Compose `HorizontalPager` |
| **Persistence & AI** | Room `2.8.5` (Schema v3 + `MIGRATION_1_2` / `MIGRATION_2_3`), Firebase BoM `35.3.0` (`firebase-auth`, `firebase-firestore`, `firebase-ai`, `firebase-appcheck-playintegrity`), Credential Manager `1.6.0` |
| **Dependency Injection** | Hilt `2.61` + KSP `2.3.15` |
| **Build System** | AGP `9.5.3`, Gradle `9.9.3`, `minSdk = 26`, `compileSdk = 37` (`minor = 2`) |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Download and Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release) or update directly in-app via **Me > Periksa Pembaruan** (available in `v1.4.2+`).
2. Download **`valry-v1.9.0.apk`** (or newer) on your Android device (Android 8.0 / API 26 or newer).
3. **Note for v1.4.1 and older builds:** Perform one final uninstall before installing `v1.4.2` or newer (you can export your transactions via **Me > Ekspor Transaksi ke CSV** first), because earlier CI builds used ephemeral debug certificates. All releases from **`v1.4.2`** onwards (including `v1.5.x`, `v1.6.x`, and `v1.8.x`) are signed with the same permanent release certificate and update in-place cleanly without losing local data.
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
