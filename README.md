# Valry

Offline-first Native Android daily personal finance ledger built with **Kotlin**, **Jetpack Compose**, **Android 17 Material Design 3 Expressive**, and **Chris Banes Haze 2.2.0** interactive Liquid Glass navigation surfaces.

---

## Features

- **Fast Daily Transaction Logging (`< 3s`)**
  - Container-transform bottom sheets (`FluidMorphSheet`) morphing smoothly from the dock `+` orb, empty-state CTA, ledger rows, or category chips with isolated top handle drag dismiss and `PredictiveBackHandler`.
  - Tactile numeric keypad (`TactileAmountKeypad`) with asymmetric fast-press / elastic-release springs, draw-phase per-glyph odometer IDR display (`FluidCurrencyDisplay`), and tabular figures (`tnum`).
  - Switch between **Expense** and **Income** with fluid directional motion, pick shape-badged categories, attach an optional note, and save.
  - Connected grouped daily ledger rows (`DailyTransactionSection`) with swipe-to-delete and undo snackbar.

- **Interactive Spending Analytics**
  - Smooth spring-sliding segmented controls for **Keluar/Masuk** and **7 Hari / Bulan Ini / 3 Bulan** (`AnalyticsScreen`).
  - Cubic Bezier **Spending Trend Chart** with one-time reveal and `ScrubBeadSpring` mercury indicator glide.
  - Interactive **Category Breakdown Donut Chart** with animated slice stroke selection and connected breakdown rows.

- **Customizable Categories & Material You**
  - Create, edit, or soft-archive categories without altering historical transactions (`CategoryManageScreen`).
  - 24 Material Rounded glyphs rendered in expressive `MaterialShapes` containers (`Cookie9Sided`, `SoftBurst`, `Clover4Leaf`, etc.) paired with 12 desaturated WCAG AA tokens (`CategoryCatalog`).
  - 1-tap toggle to switch between Valry's Warm Slate-Indigo M3 Expressive palette and **Android Material You Dynamic Color** (Android 12+).

- **100% Offline and Private**
  - Zero trackers, zero ads, and zero network permissions.
  - All financial records live locally inside an on-device **Room** SQLite database.

---

## Material Design 3 Expressive + Liquid Glass Architecture

Valry combines authentic Android 17 Material 3 Expressive geometry with official **Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`):

- `MaterialExpressiveTheme` powered by `MotionScheme.expressive()` paired with pre-composed spatial `HorizontalPager` tab navigation (`ValryRootScreen`) and eager state flows (`SharingStarted.Eagerly`).
- Borderless tonal surface layering (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`), Connected Group Geometry (`groupedItemShape`), and press/selection corner morphing (`Shape.kt`, `MotionSpecs.kt`).
- Floating `GlassBottomDock` inside `hazeGlassContainer(mergeDistance = 0.dp)` over `hazeSource(hazeState)`, featuring shared optical refraction, horizontal thumb-scrubbing across tabs, and a draw-phase two-spring velocity-stretching tab indicator.

---

## Design Direction & Quality Gate

Design direction, library usage, and anti-slop enforcement are stored in the repository:

- [DESIGN.md](./DESIGN.md): Brand direction, Liveliness dials, M3 Expressive shape architecture, and Purpose-Gate reasons.
- [AGENTS.md](./AGENTS.md): Agent routing rules plus installed `.agents/skills/haze` and `.agents/skills/antislop*` skills.
- Automated checks cover WCAG 2.1 contrast verification (`contrast-check.py`), unit tests, Android Lint, and APK build verification.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` (JVM `17`) |
| **UI and Motion** | Jetpack Compose (BOM `2026.12.00`), Material 3 Expressive `1.5.0`, `graphics-shapes 1.0.1`, Haze Glass `2.2.0` |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow` (`SharingStarted.Eagerly`), Compose `HorizontalPager` |
| **Persistence** | Room `2.8.5` + KSP `2.3.15` |
| **Dependency Injection** | Hilt `2.61` |
| **Build System** | AGP `9.5.3`, Gradle `9.9.3`, `minSdk = 26`, `compileSdk = 37` (`minor = 2`) |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Project Structure

```text
.agents/skills/           # Installed Haze 2.2.0 & anti-slop rules + contrast checker
app/src/main/java/com/valry/app/
├── core/
│   ├── designsystem/
│   │   ├── component/    # ExpressiveSegmentedControl, FluidCurrencyDisplay & FluidMorphSheet
│   │   ├── icon/         # CategoryCatalog (24 icons, 12 WCAG AA color tokens)
│   │   ├── motion/       # Expressive springs, liquid pill & press-morph modifiers
│   │   └── theme/        # M3 Expressive Color, Shape, Typography (tnum), Theme
│   └── util/             # CurrencyFormatter, DateRangeHelper
├── data/
│   ├── local/            # ValryDatabase, DAOs, Entities, DefaultCategories
│   └── repository/       # CategoryRepository, TransactionRepository
├── di/                   # Hilt DatabaseModule
├── domain/
│   ├── analytics/        # SpendingAnalyticsCalculator
│   └── model/            # Domain models (Transaction, Category, SpendingAnalytics)
└── ui/
    ├── analytics/        # Trend chart, Category breakdown donut & AnalyticsScreen
    ├── category/         # Category management & CategoryEditorSheet
    ├── home/             # Connected bento hero, daily ledger & HomeScreen
    ├── navigation/       # Destinations & Haze 2.2.0 interactive GlassBottomDock
    └── transaction/      # Morph-hosted Add/Edit sheet & asymmetric TactileAmountKeypad
```

---

## Download and Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release).
2. Download **`valry-v1.3.1.apk`** (or newer) on your Android device (Android 8.0 / API 26 or newer).
3. If upgrading from an older debug APK, uninstall the previous debug app if Android prompts a signature mismatch.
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
