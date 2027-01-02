# Changelog

All notable changes to **Valry** are documented in this file.

## [v1.9.17] - 2027-01-02

### Added
- **Responsive Multi-Size Home-Screen Widget (`valry_widget_info.xml`, `ValryWidgetSummary`, `ValryWidgetProvider`, 4 new layouts)**: Enabled free horizontal and vertical resizing (`minResizeWidth="110dp"`, `minResizeHeight="40dp"`) across 5 adaptive layouts (`2x1` compact, `4x1` horizontal strip, `2x2` square, `4x2` standard, and `4x3` expanded with up to 3 color-coded Top Wallets) using Android 12+ multi-size `RemoteViews` mapping and Android 8 to 11 `onAppWidgetOptionsChanged` fallback.
- **Recurring Bills & Local Due Reminders (`PlanningModels`, `BillRecurrenceCalculator`, `ValryDatabase` v4->v5, `CloudSyncManager`, `JsonBackupModels`, `PlanningRepository`, `BillReminderScheduler`, `PlanningSheets`, `PlanningScreen`)**: Added bill repeat cycles (`Once`, `Weekly`, `Monthly`, `Yearly`) with automatic deduplicated next-cycle creation when marked paid, plus optional local 09:00 due reminders (`Off`, `Due day`, `H-1`, `H-3`) synced with device timezone, Cloud Firestore, and backward-compatible JSON backups.
- **Split Bill / Patungan Calculator (`SplitBillCalculator`, `SplitBillSheet`, `PlanningScreen`, `AddEditTransactionSheet`, `TransactionSheetViewModel`, `ValryRootScreen`)**: Added an Option A concise Split Bill tool supporting `Equal` (2 to 20 people) and `By Person` (up to 12 people) modes, proportional Tax %, Service %, and Discount Rp with exact Rupiah remainder distribution, 1-tap plain-text WhatsApp summary copy, and 1-tap `Log My Share` prefilling Add Expense with smart category prediction.

### Changed
- **Transfer & Planning Sheets Liquid Glass Upgrade (`WalletTransferSheet`, `PlanningSheets`, `WalletScreen`, `ValryRootScreen`)**: Upgraded Transfer Between Wallets with live brand-colored route cards, an animated Swap button, colored MD3 Expressive wallet chips, a Material 3 transfer date picker, and a pinned Haze `2.2.0` Liquid Glass action button; unified `BudgetEditorSheet`, `BillEditorSheet`, `GoalEditorSheet`, and `GoalDepositSheet` with pinned Haze `2.2.0` Liquid Glass Save buttons; shortened Wallets header subtitle to prevent truncation and added the `ReceiptLong` icon to the `History` action.

### Tested
- **`ValryWidgetSummaryTest`, `RecurringBillAndReminderTest`, `SplitBillCalculatorTest`**: Added 9 unit tests covering responsive widget layout buckets, Top Wallets balance/localization, recurring date clamping, timezone-aware reminder batches, backward-compatible backup JSON serialization, and equal/proportional split bill invariants (164 unit tests passing per flavor).

## [v1.9.16] - 2026-12-31

### Added
- **In-Place Vertical Wallet Card Stack (`WalletScreen`, `WalletCardStackComponents`)**: Replaced flat wallet rows with an interactive overlapping vertical card stack using each wallet's brand palette and MD3 Expressive icon polygon. Tapping a card expands it in place without jumping to the top while neighboring cards above and below glide smoothly with Compose spring animations, staggered `Tutup` pill transitions, a collapse-all header action, smooth up/down reorder elevation, and full reduced-motion support.
- **Live Wallet Editor Preview & 2-Column Brand Color Grid (`WalletEditorSheet`, `WalletStylePickerSheets`)**: Added a live brand card preview at the top of the wallet editor that reflects color, MD3 Expressive shape, name, type, and starting balance in real time while preserving the centered `Saldo Awal` hero input and quick amount chips. Switched Bank & E-Wallet color options to a 2-column grid so brand labels (`ShopeePay`, `SeaBank`, `Mandiri`) stay readable without truncation.
- **Horizontal Centered Wallet Fan Deck & Haze 2.2.0 Liquid Glass CTAs (`AddEditTransactionSheet`, `TransactionPickerSheets`, `WalletCardStackComponents`, `ValryRootScreen`)**: Added a horizontal centered fan card picker for selecting wallets during transaction entry (active card centered with symmetric tilted side peeks, drag-to-scrub, tap-to-center, single current balance per card, and `Saldo kurang` warning pill only when an expense exceeds balance), upgraded the `Semua` wallet picker to an overlapping colored card stack, and added pinned Haze `2.2.0` Liquid Glass Save buttons that respect the user's glass intensity setting while preserving all existing animations.

### Tested
- **`WalletCardStackMathTest`**: Added 7 unit tests covering vertical card stack geometry, in-place expansion spacing, circular fan index wrapping, and fan deck card poses (155 unit tests passing per flavor).

## [v1.9.15] - 2026-12-25

### Added
- **AES-256-GCM Encrypted JSON Backups & 24-Char Recovery Key (`BackupEncryptionCodec`, `BackupEncryptionPreferences`, `JsonBackupRepository`, `SettingsViewModel`, `JsonBackupSheet`, `SettingsScreen`, `ValryRootScreen`)**: Added optional AES-256-GCM (`PBKDF2WithHmacSHA256`, 100,000 iterations, fresh random 16-byte salt and 12-byte IV, AAD-authenticated envelope) encryption for manual and scheduled local JSON backups using an app-generated 24-character unambiguous Recovery Key (`XXXX-XXXX-XXXX-XXXX-XXXX-XXXX`). Stores the Recovery Key locally wrapped with an `AndroidKeyStore` AES-256-GCM key so background `AutoBackupRunner` encrypts rolling snapshots automatically, supports 1-tap Copy (`EXTRA_IS_SENSITIVE` on Android 13+) and Paste, gates Reveal/Copy behind biometrics when App Lock biometric is enabled, supports key rotation and clean disable, keeps CSV exports plain text, and preserves full backward compatibility with unencrypted `valry-backup` files.

### Tested
- **`BackupEncryptionTest`**: Added 8 unit tests covering key generation format, normalization/rejection, masking, round-trip encryption and decryption, semantic security (fresh salt/IV/ciphertext), wrong-key errors, ciphertext/AAD tampering detection, and envelope validation (148 unit tests passing per flavor).

## [v1.9.14] - 2026-12-23

### Added
- **Home-Screen Widget Live Preview & Fallback Image (`widget_valry_preview.xml`, `widget_valry_preview_image.png`, `valry_widget_info.xml`, `AndroidManifest.xml`, `strings.xml`)**: Added a native Android 12+ live Material You widget preview (`android:previewLayout`) with realistic sample figures and automatic light/dark adaptation, paired with a `900x440` static PNG fallback (`android:previewImage`) for Android 11 and below or launchers that use static previews. Updated the widget picker title to `Ringkasan Saldo` / `Balance Summary`.

## [v1.9.13] - 2026-12-22

### Added
- **First-Time Guest Mode Onboarding (`AuthRepository`, `MainActivity`, `ValryOnboardingScreen`)**: Enabled the 4-step interactive onboarding flow (nickname and language setup, live Theme/Accent/Liquid Glass Dock Haze `2.2.0` preview, optional opening wallet balances and auto-hide privacy toggle, and optional monthly budget target) once for fresh-install Guest Mode sessions using separate `guest_onboarding_done` and `guest_onboarding_pending` flags. Existing upgraded Guest users are unaffected, local Guest onboarding never triggers cloud profile sync, and linking a Google account later skips duplicate onboarding automatically.

### Tested
- **`GuestModeMigrationTest`**: Extended with first-time guest onboarding and duplicate-upgrade prevention assertions (140 unit tests passing per flavor).

## [v1.9.12] - 2026-12-22

### Added
- **Transfer Categories, Icons & 1x Legacy Backfill (`DefaultCategories`, `CategoryCatalog`, `Shape`, `ValryStrings`, `TransferCategoryResolver`, `CategoryRepository`)**: Added dedicated `Transfer Keluar` (`id=13`, `NorthEast`, `indigo`) and `Transfer Masuk` (`id=14`, `SouthWest`, `teal`) default categories, 3 reusable transfer icons (`transfer_out`, `transfer_in`, `transfer`) with MD3 Expressive shapes and English labels, plus a safe one-time startup backfill updating legacy `Transfer ke ...` / `Transfer dari ...` rows with Firestore outbox sync.

### Changed
- **Internal Transfer Exclusion & Separate Admin Fee Expense (`TransferCategoryResolver`, `WalletRepository`, `SpendingAnalyticsCalculator`, `HomeViewModel`, `PlanningRepository`, `PlanningViewModel`, `ValryWidgetSummary`, `ValryWidgetProvider`)**: Excluded internal transfer categories (`Transfer Keluar` / `Transfer Masuk`) from Home cashflow summary, `SpendingAnalyticsCalculator`, daily spending guardrail, Smart Insights and Gemini Advisor snapshots, monthly/category budgets, and widget today totals while keeping individual wallet balances and total widget balance exact. Positive transfer admin fees in `WalletRepository.transferBetweenWallets` are now recorded as a separate real expense row (`Biaya admin transfer ke ...` under `Lainnya`). Improved `SmartCategoryClassifier` and `PaymentNotificationParser` so ShopeePay top-ups map to transfer hints without misclassifying as `Belanja` or affecting salary/retail transfers.

### Tested
- **`TransferCategoryTest`, `SpendingAnalyticsCalculatorTest`, `ValryWidgetSummaryTest`**: Added `TransferCategoryTest` (8 tests) and extended `SpendingAnalyticsCalculatorTest` and `ValryWidgetSummaryTest` (139 unit tests passing per flavor).

## [v1.9.11] - 2026-12-22

### Added
- **Transfer Admin Fee with Auto-Detection & Per-Pair Memory (`TransferAdminFeeResolver`, `TransferFeePreferences`, `WalletTransferSheet`, `WalletViewModel`, `ValryRootScreen`, `CurrencyFormatter`)**: Added an editable **Biaya Admin** section to **Transfer Antar Dompet** with grouped Rupiah input, quick preset chips (`Gratis`, `Rp 500`, `Rp 1.000`, `Rp 2.500`, `Rp 6.500`), automatic Indonesian bank/e-wallet tariff and mode detection (defaulting to `Potong nominal` for bank-to-ShopeePay top-ups and `Di luar nominal` for standard bank/e-wallet transfers), 1-tap `ExpressiveSegmentedControl` mode switcher, real-time outflow/inflow summary, sender balance validation including fees, local per-wallet-pair memory (`valry_transfer_fee_prefs`), and automatic pre-fill from detected notification transfer pairs.

### Tested
- **`TransferAdminFeeResolverTest`**: Added 5 unit tests covering provider detection (`colorKey`, `name`, `iconKey`), built-in Indonesian tariff and mode suggestions, remembered pair overrides, breakdown math and invalid fee bounds, and transfer note formatting (129 tests passing per flavor).

## [v1.9.10] - 2026-12-21

### Added
- **Expressive Brand Badges in Notification Capture (`NotificationCaptureSheet`)**: Replaced uniform circular icons on the monitored apps list with deterministic MD3 Expressive shapes (`walletExpressiveShape`) and WCAG-AA-verified Indonesian bank & e-wallet brand colors (`CategoryCatalog.colorFor`).
- **Admin-Fee-Aware Top-Up & Transfer Pairing (`TransferPairDetector`, `WalletRepository`, `NotificationDraftRepository`, `DetectedDraftQueueCard`, `DraftNotificationNotifier`)**: Detects bank-to-e-wallet top-up and transfer pairs even when outflow and inflow differ by common admin fees (up to Rp 6.500), records exact outflow/inflow amounts with `(admin Rp X)` notes, and surfaces fee details on draft cards and notifications.

### Fixed
- **myBCA & ShopeePay Notification Parsing (`PaymentNotificationParser`)**: Added English and Indonesian expense/income signals (`you spent`, `spent `, `pembayaran sebesar`, `incoming transfer`, `menerima sebesar`, `masuk sebesar`), `EXPENSE_SUCCESS_PATTERN` for mid-sentence amounts (such as `Pembayaran sebesar Rp32.400 berhasil`), and generic title/possessive cleanup (`financial diary`, `mybca`, `isi saldo`, `ShopeePay-mu` -> `Top Up` / `Transfer Masuk`).

### Tested
- Added 6 unit tests in `NotificationCaptureTest` covering myBCA `Financial Diary` spent & `You Received`, ShopeePay standalone payment & `Isi Saldo Berhasil`, admin-fee top-up pairing (positive & negative cases), and brand color mapping across all 12 supported apps (124 tests passing per flavor).

## [v1.9.9] - 2026-12-21

### Added
- **MD3 Expressive Wallet Shapes (`Shape.kt`, wallet screens & pickers)**: Deterministic 8-shape Material 3 Expressive polygon pool for wallets across Wallet screen, Wallet editor, transaction pickers/filters, wallet deletion sheet, and onboarding.
- **Transaction & Draft Timestamps (`DateRangeHelper`, `DetectedDraftQueueCard`, `DailyTransactionSection`, `TransactionSheetViewModel`)**: Local-time timestamps (`HH:mm`, tabular numerals) on detected drafts and daily transaction rows, preserving original `detectedAtMillis` on Edit -> Save and deduplicating repeated app/wallet labels on draft cards.
- **On-Device Smart Category Learning (`SmartCategoryClassifier`, `CategoryLearningStore`)**: Weighted keyword scoring plus local user-correction learning for automatic category suggestions across notification drafts and manual note entry.
- **Launcher App Shortcuts (`shortcuts.xml`, `ValryDeepLinkActions`, `MainActivity`, `ValryRootScreen`)**: Long-press launcher shortcuts for `+ Pengeluaran` and `+ Pemasukan`.
- **Biometric & 6-Digit PIN App Lock (`AppLockScreen`, `AppLockViewModel`, `AppLockPreferences`, `AppLockBiometricHelper`)**: Local salted PBKDF2-HMAC-SHA256 6-digit PIN + BiometricPrompt unlock with randomized MD3 Expressive PIN shapes, smooth spring animations, configurable lock timeout (`Langsung`, `1 menit`, `5 menit`), and `FLAG_SECURE` privacy protection.
- **Material You Home Screen Widget (`ValryWidgetProvider`, `ValryWidgetSummary`, `widget_valry_summary.xml`)**: 4x2 home screen summary widget showing total balance, monthly income/expense, privacy mask toggle, and `+ Pengeluaran` / `+ Pemasukan` quick actions with Material You Dynamic Color on Android 12+ and auto-refresh on transaction/sync/theme changes.

### Fixed
- **Cross-Device Notification Deduplication (`NotificationDeduplicator`, `TransactionDao`, `TransactionRepository`, `NotificationDraftRepository`)**: Deterministic 2-minute auto-save IDs plus ±3-minute similar-transaction check (`DraftApprovalResult.AlreadyRecorded`) to prevent duplicate entries when the same payment notification fires on multiple synced devices.

### Tested
- Added unit tests across `WalletExpressiveShapeTest`, `SmartCategoryClassifierTest`, `DateRangeHelperTest`, `NotificationCaptureTest`, `AppLockCryptoTest`, and `ValryWidgetSummaryTest` (118 tests passing per flavor).

## [v1.9.8] - 2026-12-21

### Added
- **Indonesian Bank & E-Wallet Wallet Brand Colors (`CategoryCatalog`, `WalletStylePickerSheets`)**: Added 12 WCAG-AA-verified brand colors (**GoPay**, **DANA**, **OVO**, **ShopeePay**, **BCA**, **Mandiri**, **BRI**, **BNI**, **BSI**, **Jago**, **SeaBank**, **blu**) exclusively to the wallet color picker in two sections (**Bank & E-Wallet** and **Warna Umum**), keeping Category and Goal pickers clean.
- **Exact Alarm Shortcut & Test Notification (`DailyReminderSheet`)**: Displays the active automatic device time zone label (such as `WIB (UTC+7)`), offers a 1-tap `Izinkan Alarm Tepat Waktu` shortcut on Android 12+ when not yet granted, and adds a `Kirim Notifikasi Tes` button to verify notifications immediately.

### Fixed
- **Doze-Safe Daily Reminder Scheduling (`DailyReminderScheduler`, `DailyReminderReceiver`, `AndroidManifest.xml`)**: Replaced `AlarmManager.setInexactRepeating(...)` with one-shot `setExactAndAllowWhileIdle` (safe fallback to `setAndAllowWhileIdle`) driven by `ZoneId.systemDefault()` and `ZonedDateTime.plusDays(1)`. Added `SCHEDULE_EXACT_ALARM` permission (Play Store-safe), `POST_NOTIFICATIONS` check on Android 13+, `IMPORTANCE_HIGH` / `PRIORITY_HIGH` delivery, and automatic rescheduling on fire, `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.

### Tested
- **`DailyReminderSchedulerTest`**: Added 6 unit tests covering same-day `11:00` to `11:13` WIB scheduling, exact/past next-day rollover, WIB/WITA/WIT offset calculations, midnight wrapping, hour/minute clamping, and timezone label formatting (102 tests total per flavor).

## [v1.9.7] - 2026-12-20

### Added
- **On-Device Payment Notification Auto-Capture (`ValryNotificationListenerService`, `PaymentNotificationParser`, `NotificationDeduplicator`, `TransferPairDetector`, `NotificationDraftRepository`, `DraftNotificationNotifier`, `DraftNotificationActionReceiver`, `NotificationCaptureSheet`, `DetectedDraftQueueCard`)**:
  - Added 100% opt-in (default OFF) **Catat dari Notifikasi** in **Tab `Me` > Manajemen Data** with a Play Store Prominent Disclosure notice and whitelist-only monitoring for 12 Indonesian banks and e-wallets (GoPay/Gojek, DANA, OVO, ShopeePay/Shopee, BCA mobile/myBCA, Livin' by Mandiri, BRImo, wondr/BNI Mobile, BYOND/BSI Mobile, Bank Jago, SeaBank, blu by BCA Digital). Non-whitelisted apps (chats, SMS, social media) are discarded before reading extras.
  - Added pure-Kotlin on-device Rupiah parser with OTP/promo/failed-payment blocklist, remaining-balance lookbehind guard, Bank vs E-Wallet top-up direction disambiguation, 2-minute exact fingerprint + 45-second same-app/amount deduplication, and 3-minute outflow/inflow **Transfer Pair** detection.
  - Added local-only Room v4 table `detected_transaction_drafts` (`MIGRATION_3_4`, `DetectedDraftEntity`, `DetectedDraftDao`). Drafts stay local until approved/merged, respect `WalletBalanceValidator`, and support an optional per-app `Simpan otomatis tanpa konfirmasi` toggle (default OFF) that automatically pauses as a draft on transfer pairs or insufficient balance.
  - Added 1-tap Android notifications (`[Simpan]`, `[Edit]`, `[Abaikan]`, or `[Gabung Transfer]`), deep-link `[Edit]` into `AddEditTransactionSheet`, the `DetectedDraftQueueCard` inbox on `HomeScreen` and `TransactionsScreen`, plus 2 tester simulation buttons (`Simulasi QRIS`, `BCA ke GoPay`).
- **Updated Privacy Disclosures (`LegalDocumentSheet`, `docs/privacy-policy.html`)**: Disclosed optional, opt-in, 100% on-device `BIND_NOTIFICATION_LISTENER_SERVICE` processing in both Indonesian and English.

### Changed
- **Compact Tab `Me` Refactor (`SettingsScreen`, `SettingsSheets`, `JsonBackupSheet`, `LegalDocumentSheet`, `ValryRootScreen`)**: Consolidated Tab `Me` from 4 groups / 14 rows down to 3 cleaner groups / 10 rows (now 4 rows in `Manajemen Data` including `Catat dari Notifikasi`) with zero feature loss using unified modal sheets (`AppearanceSettingsSheet`, `JsonBackupSheet` with CSV export, `UpdatesAndChangelogSheet`, and tabbed `LegalDocumentSheet`).

### Tested
- **`NotificationCaptureTest`**: Added 13 unit tests covering Rupiah parsing, Bank vs E-Wallet top-up disambiguation, remaining-balance guard, OTP/promo/failed-payment rejection, deduplication fingerprints, transfer pair matching/rejection/greedy pairing, and whitelist-only defaults (96 tests total per flavor).

## [v1.9.6] - 2026-12-19

### Added
- **Manual JSON Backup & Restore (`JsonBackupModels`, `JsonBackupRepository`, `JsonBackupSheet`)**: Added full 6-table local JSON snapshot export and restore (`categories`, `wallets`, `transactions`, `budgets`, `plannedBills`, `savingGoals`) inside **Tab `Me` > Manajemen data > Backup & Pulihkan JSON** using Android SAF (`CreateDocument` / `OpenDocument`, 15 MB read cap, zero extra storage permissions). Includes unencrypted-file warning, pre-restore preview card, strict JSON/FK validation, and atomic `MERGE` (deduplication + FK remapping) or `REPLACE` (with Cloud Sync delete outbox tracking) modes.
- **Scheduled Local Rolling Auto-Backup (`AutoBackupModels`, `AutoBackupPreferences`, `AutoBackupSafWriter`, `AutoBackupRunner`, `AutoBackupScheduler`, `AutoBackupReceiver`)**: Added opt-in **Auto-Backup Lokal** (default OFF) inside `JsonBackupSheet` supporting **Harian** / **Mingguan** schedules via `AlarmManager` + `BOOT_COMPLETED` and silent due-check on app open. Persists user-selected SAF folder via `OpenDocumentTree` + `DocumentsContract` (zero new dependencies) and rotates atomically across at most 2 files (`valry-backup-latest.json` and `valry-backup-prev.json`) to protect against interrupted writes without bloating local storage.

### Tested
- **`JsonBackupTest` & `AutoBackupPolicyTest`**: Added unit test coverage for full 6-table JSON round-trips, corrupt/broken-FK rejection, `MERGE` deduplication and ID collision avoidance, `REPLACE` deletion tracking, scheduling due logic, rolling 2-file rotation planning, and SAF folder name decoding.

## [v1.9.5] - 2026-12-19

### Added
- **Play Store Update Routing & Update Notifications (`PlayStoreHelper`, `AppUpdateNotifier`, `AppUpdateRepository`, `SettingsViewModel`, `SettingsScreen`, `SettingsSheets`, `ValryRootScreen`)**:
  - Re-enabled **Periksa Pembaruan** in Tab `Me` on the `playstore` distribution flavor with read-only changelog fetching (no APK download or `REQUEST_INSTALL_PACKAGES`), routing users straight to Google Play via `market://details?id=com.valry.app` with web fallback.
  - Added Android system notifications on channel `valry_app_updates` (`POST_NOTIFICATIONS`-safe) displaying a changelog preview whenever a newer version is detected, deduplicated per tag on silent startup checks and forced on manual checks. Tapping opens Google Play on the `playstore` flavor or `MainActivity` on the `github` flavor.
  - Preserved in-place APK updates on the `github` flavor while adding a secondary **Buka di Google Play** action with a clear different-signing-key migration note.
- **Play Store Legal Docs & Submission Kit (`docs/`, `playstore/`)**: Added bilingual GitHub Pages legal hub (`privacy-policy.html`, `account-deletion.html`), `feature-graphic-1024x500.png`, and `PLAY_CONSOLE_GUIDE.md`.

### Tested
- **`AppUpdateVersionTest`**: Added regression coverage for APK-optional release parsing (`requireApkAsset = false`) and required-APK enforcement (`requireApkAsset = true`).

## [v1.9.4] - 2026-12-18

### Changed
- **Single Signed Daily Net Header (`DailyTransactionGroup`, `DailyTransactionSection`, `TransactionsViewModel`, `TransactionsScreen`)**: Replaced dual side-by-side per-day `+Income` and `-Expense` header readouts in Tab `Transaksi` (and on the active-filter summary strip) with a single signed net summary (`dailyIncomeTotal - dailyExpenseTotal`) formatted via `CurrencyFormatter.formatSignedNetRupiah`: green `+Rp ...` for net surplus days (such as `+Rp 4.975.000` from `+5.000.000` income and `-25.000` expense), coral-clay `-Rp ...` for net deficit days, and neutral `Rp 0` when balanced.
- **Unit Tests (`TransactionFilterEngineTest`)**: Added regression coverage verifying signed daily net calculation and Rupiah formatting across mixed income/expense days, expense-only days, and balanced days.

## [v1.9.3] - 2026-12-18

### Changed
- **4-Block Consolidated `Beranda` Layout (`HomeScreen`, `HomeViewModel`, `CashflowSummaryHeader`, `GeminiInsightsComponents`, `SpendingTrendChart`, `CategoryBreakdownCard`)**: Eliminated nested container clutter across the home feed while retaining every control and metric:
  - Replaced the outer box around `HomeGreetingCard` and the duplicate `+ Catat` / `Hari ini Aktif` pills with an open, unboxed `HomeGreetingHeader` carrying avatar, greeting, date, privacy eye toggle, 2-line display name, and an inline clickable **Total Saldo Dompet** pill.
  - Merged period tabs (`Hari Ini | 7 Hari | Bulan Ini | 3 Bulan`), monthly navigator (`< Bulan >`), hero expense amount, net pill, Today Spending Brake bar, and the 2-column `Pemasukan | Sisa Aman` hairline footer into a single `CashflowSummaryHeader` card (`summaryItemIndex = 1` for sticky header collapse).
  - Compacted `SmartInsightAndGeminiCard` into a single card combining the rotating insight message and an inline `Bedah dengan Gemini` 3-lens launch row.
  - Added `HomeAnalyticsTab` (`TREND`, `CATEGORY`) and `embedded` surface mode on `SpendingTrendChart` and `CategoryBreakdownCard` so trend lines and category donut + breakdown share one tabbed `UnifiedAnalyticsCard`.

## [v1.9.2] - 2026-12-18

### Added
- **Official `Crisp B2-A` V-Fold Wallet App Icon & Auth Brand Emblem (`drawable-*`, `mipmap-*`, `ValryAuthScreen`, `playstore/valry-playstore-icon-512.png`)**: Replaced the placeholder diagonal prism icon with the official symmetrical dual-layer `V`-fold wallet emblem (`#687EE8` Periwinkle-Indigo transitioning through the bottom `V` hinge into frosted Liquid Glass with a right-edge clasp over `#101320` Deep Obsidian Navy), including circumcircle-centered Adaptive Icon layers, legacy mipmaps, `ic_launcher_monochrome.xml` for Android 13 through 17 Themed Icons + reminders, centered hero emblem on `ValryAuthScreen`, and an opaque `512x512` Play Store icon asset.
- **Google Play Store Distribution Flavor (`app/build.gradle.kts`, `app/src/github/AndroidManifest.xml`, `.github/workflows/release.yml`)**: Added `distribution` product flavors (`github` default with `ENABLE_SELF_UPDATE = true` and `playstore` with `ENABLE_SELF_UPDATE = false`), bumped `targetSdk` to `36` (`versionCode = 22`, `versionName = "1.9.2"`), moved `REQUEST_INSTALL_PACKAGES` strictly into `src/github/AndroidManifest.xml`, guarded `Periksa Pembaruan` in `SettingsViewModel` / `SettingsScreen` / `ValryRootScreen`, and configured GitHub Releases to publish both signed `valry-v1.9.2.apk` and signed `valry-v1.9.2-playstore.aab`.

## [v1.9.1] - 2026-12-18

### Changed
- **Guest-Only Sample Data Action (`HomeScreen`, `AuthRepository`, `ValryRootScreen`)**: Restricted the `Muat Contoh Data` (`Load Sample Data`) button on `HomeEmptyOnboardingCard` exclusively to local Guest Mode sessions via `shouldOfferSampleDataForStage(authStage)` so users signed in with Google see a clean `Mulai catat arus kasmu` (`Start logging your cashflow`) onboarding card.
- **Centered MD3 Expressive Empty States (`TransactionsScreen`)**: Vertically centered `EmptyLedgerStateCard` and `FilteredEmptyStateCard` inside the clear viewport between the top filter bar and the bottom floating `Search` pill (scrollable on compact heights), and wrapped empty icons inside `MaterialShapes.Cookie9Sided` / `SoftBurst` / `Cookie6Sided` layered emblems matching `Beranda`.

## [v1.9.0] - 2026-12-18

### Added
- **Guest Mode Entry & Local-Only Disclaimer (`ValryAuthScreen`, `GuestAuthSheets`, `AuthRepository`, `SettingsScreen`)**: Added a clean **Masuk sebagai Tamu** (`Continue as Guest`) option directly on the welcome/auth screen opening `GuestModeIntroSheet` via `FluidMorphSheet`:
  - Explains clearly before starting that Guest Mode stores records locally on the current phone only (`valryColors.warningContainer` disclaimer banner with `PhonelinkErase`) and will not automatically carry over when switching phones, resetting, or uninstalling prior to linking Google.
  - Displays a persistent local-only status & reminder card inside **Tab `Me`** alongside a primary **Hubungkan Akun Google** (`Connect Google Account`) CTA and a clean **Ke Halaman Login** row.
- **Smooth Guest-to-Google Account Upgrade & Data Carry-Over (`GuestCloudMergePlanner`, `CloudSyncManager`, `GuestGoogleUpgradeSheet`, `AuthRepository`, `AuthViewModel`)**:
  - When connecting a Google account (either directly inside **Tab `Me`** or from `ValryAuthScreen`) while local Guest records exist, presents `GuestGoogleUpgradeSheet` with real local counts (`transactions`, `wallets`, `categories`, `planning items`), Sign Up / Log In mode switch, and an explicit choice between **Bawa Data Lokal ke Database** (`CARRY_OVER_LOCAL_DATA`) or **Mulai Bersih Tanpa Data Tamu** (`USE_CLOUD_OR_START_CLEAN`).
  - Handles both first-time Gmail Sign Up (seeds cloud profile, preserves Guest custom nickname, skips redundant onboarding overwrite) and existing registered Google accounts (safely reconciles seed wallets additively, deduplicates monthly `(yearMonth, categoryId)` budgets, unarchives wallets referenced by Guest transactions, and queues all Guest records in FK-safe outbox order).
- **Legal Transparency & Unit Coverage (`LegalDocumentSheet`, `SyncAndAuthLogicTest`)**: Updated `Terms of Use` and `Privacy Policy` for Guest Mode local storage and Cloud migration control, plus unit tests covering `GuestCloudMergePlanner` local summarization, nickname resolution, and cloud merge planning.

## [v1.8.3] - 2026-12-18

### Fixed
- **Expanded Wallet Action Row Wrapping (`WalletScreen`, `WalletDeleteSheet`)**: Overrode M3's default `ButtonDefaults.ContentPadding` (`24dp` per side) with balanced `PaddingValues(horizontal = 10.dp, vertical = 10.dp)` and proportional row weights (`0.92f` for `Ubah`/`Edit`, `1.18f` for `Transfer`, `softWrap = false`, `maxLines = 1`) in `WalletExpandedDetails`, and applied `PaddingValues(horizontal = 14.dp, vertical = 10.dp)` with single-line protection across `WalletDeleteSheet` footer buttons so labels never wrap mid-word.

## [v1.8.2] - 2026-12-18

### Added
- **Transfer Balance Before Closing or Archiving Wallets (`WalletDeleteSheet`, `WalletBalanceValidator`, `WalletRepository`, `WalletScreen`)**: Deleting an active wallet with remaining positive funds now opens a smooth container-transform sheet offering an explicit choice between **Pindahkan Saldo** (`Transfer Balance`) to another active wallet or **Arsipkan Saja** (`Archive Only`):
  - Displays connected destination wallet cards with live post-transfer projected balance previews (`PrivacyAnimatedText` aware) and an optional custom transfer amount field (`NativeAmountInputCard` + `InsufficientBalanceBanner`).
  - Executes the two transfer ledger rows, wallet archive state update, and sync outbox queue atomically inside `database.withTransaction` via `WalletRepository.transferAndArchiveWallet`.
  - Upgrades `Archived Wallets` cards in `WalletScreen` to show each archived wallet's tinted icon badge and current balance alongside localized bilingual delete/archive/restore snackbar notifications.
- **Unit Tests (`WalletBalanceValidatorTest`)**: Added unit tests verifying `WalletBalanceValidator.buildClosePlan` across positive transferable balances, zero-balance/negative archived wallets, and unused empty `Rp 0` wallets.

## [v1.8.1] - 2026-12-18

### Fixed
- **Firebase App Check Play Integrity Integration (`ValryApp`, `ValryAppCheckInitializer`, `GeminiFinancialAdvisorRepository`)**: Integrated `firebase-appcheck` + `firebase-appcheck-playintegrity` (release) and `firebase-appcheck-debug` (debug) so Firebase AI Logic requests carry valid App Check tokens (`X-Firebase-AppCheck`), satisfying Firebase's mandatory App Check enforcement.
- **Replay Protection & Fast Project-Error Fallback (`GeminiFinancialAdvisorRepository`, `SmartInsightAndAdvisorTest`)**: Automatically retries with `useLimitedUseAppCheckTokens = true` if App Check Replay Protection rejects session tokens, short-circuits the 4-model cascade on fatal project/App Check/offline errors after the first failure, and surfaces an explicit bilingual Firebase App Check status notice alongside `LocalDeepAdvisorFallback`.

## [v1.8.0] - 2026-12-18

### Added
- **On-Device Smart Insight (`SmartInsightEngine`, `SmartInsightAndGeminiCard`, `HomeScreen`)**: Added a zero-cost, offline-ready Smart Insight card on `Beranda` analyzing pre-computed cashflow facts (upcoming unpaid bills within 3 days, Today Spending Brake alerts, `>=85%` / exceeded monthly budgets, #1 spending category share, 7-day rolling expense delta, savings rate & goals, and empty-period guidance) while respecting global `PrivacyEyeToggleButton` masking (`Rp ••••••`).
- **Deep Gemini Analysis via Free-Tier Firebase AI Logic (`GeminiFinancialAdvisorRepository`, `FinancialPromptBuilder`, `LocalDeepAdvisorFallback`, `DeepGeminiAnalysisSheet`)**: Integrated `com.google.firebase:firebase-ai:18.3.0` (`Firebase.ai(backend = GenerativeBackend.googleAI())`) without Spark billing upgrades:
  - Kotlin computes all Rupiah totals, percentages, bills, and goal metrics upfront into compact `< 280`-token prompts to minimize quota usage and prevent arithmetic hallucination.
  - Streams personalized 3-paragraph advice across 3 analytical lenses (`Arus Kas | Audit Hemat | Strategi Tabung` / `Cashflow | Trim Spend | Savings`) inside a morphing `FluidMorphSheet`, using concrete Material Rounded icons (`Insights`, `QueryStats`, `MaterialShapes.Cookie9Sided` / `Cookie6Sided`), tabular figure highlighting (`highlightFinancialFigures`), per-sheet privacy masking, and 15-second refresh cooldown protection.
  - Cascades automatically across 4 free-tier Gemini models (`gemini-3.5-flash-lite` -> `gemini-3.8-flash` -> `gemini-4-hydrogen` -> `gemini-2.5-flash-lite`), persists the last 12 reports in `SharedPreferences` keyed by SHA-256 `FinancialAdvisorSnapshot.fingerprint(lens)` for zero-quota re-opens, and falls back seamlessly to `LocalDeepAdvisorFallback` (`LOCAL_DIAGNOSTIC`) with a gentle retry banner if offline or HTTP 429 occurs.
- **Unit Coverage (`SmartInsightAndAdvisorTest`)**: Added tests for Smart Insight prioritization & privacy masking, snapshot fingerprinting & language separation, repository model cascade & zero-call cache hits, 15s manual refresh cooldown, quota fallback, and non-dash response sanitization (`R-02`).

## [v1.7.1] - 2026-12-18

### Fixed
- **Net `Total = Income - Expenses` Calculation (`SpendingAnalytics`, `SpendingAnalyticsCalculator`, `SpendingTrendChart`, `CategoryBreakdownCard`, `CurrencyFormatter`)**: Corrected `Total` mode so summary tiles, peak readout (`formatSignedCompactRupiah`), scrub tooltip (`Selisih` / `Net`), unscrubbed net banner, and donut center display signed **Income minus Expenses** (`netBalance` / `netAmount`) colored green when positive and red when negative, while retaining proportional Income vs Expenses arc weights on the 2-slice donut.

### Added
- **`Hari Ini` (`Today`) Period & Spending Brake (`AnalyticsPeriod.TODAY`, `DateRangeHelper`, `HomeViewModel`, `CashflowSummaryHeader`)**: Added `Hari Ini` / `Today` as the first period filter (`Hari Ini | 7 Hari | Bulan Ini | 3 Bulan`) with 6 intraday 4-hour chart buckets (`00:00` through `20:00`) and a live **Today Spending Brake** (`TodaySpendingGuardrail`: daily safe limit computed from remaining monthly budget divided by remaining days or rolling 7-day average expense fallback).
- **Interactive Live Liquid Glass Dock Preview (`LiquidGlassDockPreviewCard`, `ValryOnboardingScreen`, `SettingsSheets`)**: Added a live Haze `2.2.0` mini financial card backdrop with clickable 5-tab Glass dock + morphing `+` Glass FAB above the `Frosted | Seimbang | Crystal` presets on onboarding Step 2 and inside `LiquidGlassSettingsSheet`.

### Changed
- **Enlarged Personal `HomeGreetingCard` (`HomeScreen`)**: Replaced the single-line `HomeTopBar` with a full-width tonal greeting card featuring a `52dp` clickable profile avatar, time greeting + formatted date (`DateRangeHelper.formatFullDayAndDate`), two-line personal display name without cramped ellipsis truncation, privacy eye toggle, and a `Hari ini` quick-summary pill with `+ Catat` / `+ Log` shortcut.

## [v1.7.0] - 2026-12-17

### Added
- **Non-Negative Wallet Balance Guard (`WalletBalanceValidator`, `InsufficientBalanceBanner`, `TransactionSheetViewModel`, `WalletViewModel`, `PlanningViewModel`)**: Enforces a zero-floor balance rule across new/edited transactions (`validateTransactionUpsert`), inter-wallet transfers (`validateTransfer`), scheduled bill payments (`toggleBillPaid`), and lowered wallet starting balances (`validateInitialBalanceUpdate`). Forms disable submission live and surface a localized shortfall warning card explaining available funds and deficit.
- **`Total = Income + Expenses` Mode in `Beranda` Analytics (`AnalyticsFocusMode`, `SpendingAnalyticsCalculator`, `SpendingTrendChart`, `CategoryBreakdownCard`, `HomeScreen`)**: Added a 3-way focus switcher (`Pengeluaran | Pemasukan | Total` / `Expenses | Income | Total`) rendering **2 smooth daily curves (`Income` + `Expense`)** with dual animated scrubbing beads and a combined daily summary pill in `SpendingTrendChart`, plus a **2-slice Income vs Expenses Donut** with center combined Total in `CategoryBreakdownCard` and quick history drill-down (`TransactionsViewModel.openWithTypeFilter`).
- **Custom `HH:mm` Daily Reminder Picker & Quick Presets (`Theme.kt`, `DailyReminderScheduler`, `SettingsScreen`, `SettingsSheets`)**: Widened reminder scheduling to all 24 hours + 0..59 minutes (`dailyReminderMinute`), adding a Material 3 `TimePicker` / `TimeInput` modal dialog alongside **3 quick presets (`08:00`, `13:00`, `20:30`)**.
- **Clear Transaction Data Option in Tab `Me` (`SettingsScreen`, `SettingsSheets`, `SettingsViewModel`, `TransactionRepository`)**: Added `Hapus Data Transaksi` / `Clear Transaction Data` under `Manajemen data` (`Data management`) in Tab `Me` with a live transaction count subtitle and container-transform confirmation sheet (`ClearTransactionsConfirmSheet`), clearing all transactions locally and queueing batched Cloud Firestore deletes + paid-bill unlinking while preserving wallets, custom categories, budgets, and saving goals.

### Changed
- **Harmonized Tab `Perencanaan` (`PlanningScreen`, `PlanningSheets`)**: Upgraded all 4 Planning modal sheets (`BudgetEditorSheet`, `BillEditorSheet`, `GoalEditorSheet`, `GoalDepositSheet`) plus `WalletTransferSheet` from embedded custom keypads to native system `KeyboardType.Number` input cards (`NativeAmountInputCard`), grouped scope/category/color/icon selectors into `FluidMorphSheet` pickers (`BudgetScopePickerSheet`, `PlanningCategoryPickerSheet`, `GoalColorPickerSheet`, `GoalIconPickerSheet`), added directional spring `AnimatedContent` section transitions across `Budgets | Bills | Goals`, and wired global `hideWalletBalance` privacy eye masking across all Planning amounts.

### Improved
- **Atomic Sync Outbox Deletes & Pull Locking (`CloudSyncManager`, `TransactionRepository`)**: Batched Firestore document deletes via `WriteBatch` chunks (up to 400 per commit) inside `flushPendingLocked` and moved `pendingSyncDao` lookups inside `database.withTransaction` in `pullAllFromCloudLocked` and snapshot listeners to avoid outbox races during bulk clears.

## [v1.6.1] - 2026-12-17

### Fixed
- **Post-Login Force-Close Crash on Local Data Upgrades (`CategoryDao`, `WalletDao`, `TransactionDao`, `PlanningDao`, `CloudSyncManager`, `AuthRepository`, `DatabaseModule`)**: Replaced SQLite `OnConflictStrategy.REPLACE` (which executed `DELETE` + `INSERT` internally and tripped `ON DELETE RESTRICT` / `ON DELETE CASCADE` / `ON DELETE SET NULL` foreign keys on existing local transactions, budgets, and bills) with non-deleting `@Insert(onConflict = OnConflictStrategy.IGNORE)` + `@Update` inside `@Transaction`. Added `CoroutineExceptionHandler` + `launchGuarded` wrappers across `CloudSyncManager` and `AuthRepository`, guarded `FirebaseFirestore.firestoreSettings` initialization with `runCatching`, ran `flushAndSyncInternal` inside `try/finally` before attaching listeners, and restricted snapshot delete reconciliation to server snapshots (`!snap.metadata.isFromCache`).

### Changed
- **Minimalist Centered Login & Sign Up (`ValryAuthScreen`)**: Redesigned the Login and Sign Up screen to remove top-heavy layout clutter and showcase centered Valry branding (`84dp` `Cookie9Sided` wallet emblem, prominent `Valry` display wordmark, clean 1-line subtitle), quiet top-right language switcher, full-width Google CTA, offline local ledger entry option when local data exists, bottom Sign Up / Log In switch, and `Terms of Use` / `Privacy Policy` sheet triggers inside a responsive `BoxWithConstraints` + `verticalScroll` layout.

## [v1.6.0] - 2026-12-17

### Added
- **Gmail-Only Firebase Auth & Cloud Firestore Sync (`valry-9ea7c`)**: Added clean login and sign-up flows (`ValryAuthScreen`, `AuthRepository`, `GoogleSignInHelper`, `CloudSyncManager`) restricted to `@gmail.com` and `@googlemail.com` accounts, verifying account registration strictly against server-side Firestore `users/{uid}` records before permitting login and prompting unregistered users to sign up first.
- **Post-Sign-Up Interactive Onboarding (`ValryOnboardingScreen`)**: Added a 4-step introduction flow immediately after Gmail sign-up covering nickname & language confirmation, live Theme Mode + Material You + Liquid Glass intensity preview, optional opening wallet balances + `Sembunyikan Saldo Saat Buka` toggle, and optional monthly budget limit setup.
- **Offline-First Local Cache & Automatic Sync Outbox (`Room v3`, `PendingSyncEntity`, `SyncOutboxHelper`)**: Signed-in users open instantly from Room SQLite + Firestore persistent local cache even without internet, queue offline creates/updates/deletes/profile edits safely in Room outbox, and flush automatically in foreign-key order when `ConnectivityManager` restores connectivity.
- **Google Profile Photo & Editable Nickname (`UserProfileAvatar`, `AvatarImageCache`, `ProfileEditorSheet`)**: Automatically displays the user's Gmail photo in `Beranda`, `Me`, onboarding, and profile editor using an in-memory + disk avatar cache, defaulting display name to the Gmail first nickname with full editing or reset in `Me`.
- **Upgraded Tab `Me` (`SettingsScreen`, `SettingsViewModel`, `DailyReminderScheduler`)**: Renamed `Pengaturan` / `Settings` to **Me** (`Icons.Rounded.Person`), featuring a Cloud Sync hero card with manual sync trigger, **Ringkasan Finansialku** (Net Worth, Savings Rate, Logging Streak, monthly active days, and Planning shortcut), `Sembunyikan Saldo Saat Buka`, daily recording reminder alarms (`DailyReminderSheet`), **Terms of Use**, **Privacy Policy** (`LegalDocumentSheet`), and **Sign Out** confirmation (`SignOutConfirmSheet`).

### Changed
- **Device Numeric Keyboard Input (`NativeAmountInputCard`)**: Replaced embedded custom amount keypads inside `AddEditTransactionSheet` and `WalletEditorSheet` with native system `KeyboardType.Number` input fields styled with blinking carets, clear controls, and quick-increment Rupiah chips so forms stay uncluttered.
- **Grouped Wallet Color & Icon Pickers (`WalletEditorSheet` & `WalletStylePickerSheets`)**: Grouped `Warna Dompet` and `Ikon Dompet` into a clean 2-column selector row opening focused `FluidMorphSheet` pickers instead of rendering full swatch and icon grids inline.

## [v1.5.1] - 2026-12-17

### Added
- **Sticky Collapsing Cashflow Summary Header (`HomeScreen` & `CashflowSummaryHeader`)**: Scrolling down `Beranda` smoothly scales and fades the hero `Pengeluaran` & `Pemasukan` summary card while revealing a pinned solid M3 tonal `PinnedCashflowStickyHeader` below the status bar with a quick-toggle privacy eye button.
- **Beranda & Wallet Animated Privacy Controls (`PrivacyControls` & `FluidCurrencyDisplay`)**: Added `PrivacyEyeToggleButton` to `HomeTopBar` and `PinnedCashflowStickyHeader`, masking and un-masking every figure across `CashflowSummaryHeader`, `WalletOverviewBanner`, `SpendingTrendChart` (peak, daily average, scrub readout, Y-axis), and `CategoryBreakdownCard` (donut center & category breakdowns), while upgrading `WalletScreen` (`Total Saldo`, wallet balances, and detail tiles) to the same blinking eye morph and staggered shutter/roll digit animations.
- **Adaptive High Refresh Rate (`AdaptiveRefreshRateManager`)**: Dynamically selects the highest same-resolution refresh rate mode (90Hz / 120Hz / 144Hz / LTPO) matching display settings (`peak_refresh_rate`, `user_refresh_rate`, `miui_refresh_rate`) while backing off under Battery Saver or 60Hz user caps, plus Android 15+ (`API 35+`) touch frame-rate boost and `REQUESTED_FRAME_RATE_CATEGORY_HIGH`.

### Changed
- **Contextual Transaction Type State Header (`AddEditTransactionSheet`, `TransactionPickerSheets`, `CategoryEditorSheet`)**: Removed the redundant top `[ Expense | Income ]` segmented switcher and inline category group switcher in favor of semantic Expense/Income state badges matching the Speed-Dial child FAB choice, locking category type when creating categories inline from a transaction and expanding Speed-Dial options directly from the empty-state CTA.

## [v1.5.0] - 2026-12-17

### Added
- **Bilingual Localization (`Bahasa Indonesia` & `English`)**: Added live language switching in `Pengaturan > Bahasa` (`ValryLanguage`, `ValryStrings.kt`, `Theme.kt`) covering all 5 tabs, modals, greetings, relative day headers, date pickers, bilingual search matching in `TransactionFilterEngine`, and non-destructive English display aliases for default categories and wallets.
- **Morphing Speed-Dial Add-Transaction FAB (`GlassBottomDock` & `ValryRootScreen`)**: Tapping `+` on `Beranda` or `Transaksi` now rotates and morphs the primary Glass FAB (`22dp` to `28dp` corner, `135 deg` rotation) and springs two staggered Glass child FABs (`Pemasukan` / `Income` emerald and `Pengeluaran` / `Expense` coral) above a soft scrim, opening `AddEditTransactionSheet` with the selected transaction type pre-filled.
- **Compact Category & Wallet Picker Sheets (`AddEditTransactionSheet` & `TransactionPickerSheets`)**: Replaced horizontal scrolling category and wallet chip rows with a single 2-column selector row (`Kategori` & `Dompet`) that opens dedicated `FluidMorphSheet` pickers with Expense/Income grouping (plus `"+ Baru"` quick creation) and live wallet balances so the main entry form fits comfortably on one screen.

### Changed
- **Red Expense Nominal Parity (`DailyTransactionSection` & `AddEditTransactionSheet`)**: Daily expense group headers, expense ledger nominals, and active Expense displays now render in desaturated Coral-Clay `ValryThemeTokens.colors.negative` (`#AE362C` light / `#F2B2AA` dark), matching `positive` green income nominals.
- **Accent-Tinted Liquid Glass Floating Controls**: Upgraded floating action buttons (`Add Transaksi`, `Add Dompet`, `Add Perencanaan`, Speed-Dial children, and the `Transaksi` floating `Search` pill) to official Haze `2.2.0` `.hazeGlass(...)` synced live with `Efek Liquid Glass` intensity while keeping inline cards and bottom sheets solid Material 3 tonal surfaces.
- **Grouped Settings Screen (`SettingsScreen` & `SettingsSheets`)**: Consolidated Preferences into clean connected rows (`Tema & Warna`, `Efek Liquid Glass`, `Bahasa`, `Kelola Kategori`, `Ekspor Transaksi ke CSV`, `Periksa Pembaruan`, `Catatan Rilis`) that open focused bottom sheets.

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
