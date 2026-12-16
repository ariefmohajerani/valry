# Valry

Offline-first Native Android daily personal finance ledger built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Chris Banes Haze 2.2.0** Liquid Glass navigation surfaces.

---

## Features

- **Fast Daily Transaction Logging (`< 3s`)**
  - Custom tactile numeric keypad (`TactileAmountKeypad`) with instant tabular IDR currency formatting (`tnum`).
  - Switch between **Expense** and **Income**, pick a category chip, attach an optional note, and save.
  - Slide-to-edit or remove entries grouped by date (`DailyTransactionSection`).

- **Interactive Spending Analytics**
  - Switchable **7D**, **30D**, and **Monthly** views (`AnalyticsScreen`).
  - Cubic Bezier **Spending Trend Chart** with touch scrubbing to inspect daily totals.
  - Interactive **Category Breakdown Donut Chart** with tap-to-highlight slices and percentage shares.

- **Customizable Categories**
  - Create, edit, or soft-archive categories without altering historical transactions (`CategoryManageScreen`).
  - 24 Material Rounded icons and 12 WCAG AA verified Material 3 color tokens (`CategoryCatalog`).

- **100% Offline and Private**
  - Zero trackers, zero ads, and zero network permissions.
  - All financial records live locally inside an on-device **Room** SQLite database.

---

## Material Design 3 + Liquid Glass Architecture

Valry powers its floating bottom navigation dock (`GlassBottomDock`) with Chris Banes' official **Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`):

- Shared retained stage graph (`hazeGlassContainer`) over `hazeSource(hazeState)` captured from `NavHost`.
- Optical edge refraction, depth blur, Fresnel ambient lift, continuous corners (`ContinuousRoundedCornerShape`), and subtle chromatic dispersion via `GlassStyle.regular.material3(...)`.
- Interactive press, focus, and hover optics with `GlassReducedMotionPolicy.System` and graceful platform fallbacks across Android 8.0+ (API 26+).

Light and dark themes use a **Warm Alabaster & Deep Jade** / **Obsidian Slate & Sage-Jade** palette checked for WCAG AA contrast (`>= 4.5:1`).

---

## Design Direction & Quality Gate

Design direction, library usage, and anti-slop enforcement are stored in the repository:

- [DESIGN.md](./DESIGN.md): Brand direction, Liveliness dials, three-tier corner radius hierarchy, and Purpose-Gate reasons.
- [AGENTS.md](./AGENTS.md): Agent routing rules plus installed `.agents/skills/haze` and `.agents/skills/antislop*` skills.
- Automated checks cover WCAG 2.1 contrast verification (`contrast-check.py`), unit tests, Android Lint, and APK build verification.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` (JVM `17`) |
| **UI and Motion** | Jetpack Compose (BOM `2026.12.00`), Material Design 3, Haze Glass `2.2.0` |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow`, Navigation Compose `2.9.8` |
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
│   │   ├── icon/         # CategoryCatalog (24 icons, 12 WCAG AA color tokens)
│   │   ├── motion/       # Spring specs, tactilePress & reduced-motion support
│   │   └── theme/        # Color, Typography (tnum), Theme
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
    ├── home/             # Cashflow header, grouped daily feed & HomeScreen
    ├── navigation/       # Destinations & official Haze 2.2.0 GlassBottomDock
    └── transaction/      # Add/Edit bottom sheet & TactileAmountKeypad
```

---

## Download and Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release).
2. Download **`valry-v1.1.0-debug.apk`** (or newer) on your Android device (Android 8.0 / API 26 or newer).
3. Tap the downloaded APK and allow **Install unknown apps** if prompted.

### Option 2: Build from Source
1. Clone this repository:
   ```bash
   git clone https://github.com/ariefmohajerani/valry.git
   ```
2. Ensure Android SDK Platform 37.2 (`platforms;android-37.2`) and JDK 21 are installed in **Android Studio**, wait for Gradle Sync, then click **Run (`app`)**.
3. Or build and run unit tests from the command line:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug lintDebug
   ```
   The compiled debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
