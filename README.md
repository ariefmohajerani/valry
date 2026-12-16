# Valry

Offline-first Native Android daily personal finance ledger built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Liquid Glass** navigation surfaces.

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

Valry uses a two-sibling `GraphicsLayer` backdrop capture architecture (`LiquidGlassHost` + `LiquidGlassSurface`) without third-party blur hacks, restricted to the floating bottom navigation dock:

- **Android 13+ (API 33+):** Hardware `BlurEffect` combined with an **AGSL `RuntimeShader`** for Fresnel edge refraction, specular rim, and translucent depth.
- **Android 12 (API 31 to 32):** Hardware `BlurEffect` backdrop refraction with Material 3 tonal glass overlay.
- **Android 8.0 to 11 (API 26 to 30):** High-contrast Material 3 tonal surface fallback at 60 to 120 FPS.

Light and dark themes use a **Warm Alabaster & Deep Jade** / **Obsidian Slate & Sage-Jade** palette checked for WCAG AA contrast (`>= 4.5:1`).

---

## Anti-Slop Design & Quality Gate

Design direction and anti-slop enforcement are integrated directly in this repository:

- [DESIGN.md](./DESIGN.md): Brand direction, Liveliness dials, three-tier corner radius hierarchy, and Purpose-Gate reasons.
- [AGENTS.md](./AGENTS.md): Agent routing rules and `.agents/skills/` pointers for `antislop` (`antislop-ui`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-code`, `antislop-pixel`).
- Automated verification includes WCAG 2.1 contrast checking (`contrast-check.py`), unit tests, Android Lint, and APK build verification.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.0.21` (JVM `17`) |
| **UI and Motion** | Jetpack Compose (BOM `2024.10.01`), Material Design 3, AGSL Shaders |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow`, Navigation Compose `2.8.3` |
| **Persistence** | Room `2.6.1` + KSP `2.0.21-1.0.28` |
| **Dependency Injection** | Hilt `2.52` |
| **Build System** | AGP `8.5.2`, Gradle `8.8`, `minSdk = 26`, `targetSdk = 35` |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Project Structure

```text
.agents/skills/           # Installed anti-slop rules & WCAG contrast checker
app/src/main/java/com/valry/app/
├── core/
│   ├── designsystem/
│   │   ├── glass/        # LiquidGlassHost & LiquidGlassSurface (BlurEffect + AGSL)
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
    ├── navigation/       # Destinations & floating Liquid Glass bottom dock
    └── transaction/      # Add/Edit bottom sheet & TactileAmountKeypad
```

---

## Download and Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release).
2. Download **`valry-v1.0.1-debug.apk`** (or newer) on your Android device (Android 8.0 / API 26 or newer).
3. Tap the downloaded APK and allow **Install unknown apps** if prompted.

### Option 2: Build from Source
1. Clone this repository:
   ```bash
   git clone https://github.com/ariefmohajerani/valry.git
   ```
2. Open the folder in **Android Studio**, wait for Gradle Sync, then click **Run (`app`)**.
3. Or build and run unit tests from the command line:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug lintDebug
   ```
   The compiled debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
