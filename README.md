# Valry

Modern, offline-first Native Android daily personal finance tracker built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and real-time **Liquid Glass** surfaces.

---

## Features

- **Fast Daily Transaction Logging (`< 3s`)**
  - Custom tactile numeric keypad (`TactileAmountKeypad`) with instant tabular IDR currency formatting (`tnum`).
  - Switch effortlessly between **Expense** and **Income**, select a category chip, attach an optional note, and save.
  - Slide-to-edit or remove entries grouped cleanly by date (`DailyTransactionSection`).

- **Interactive Spending Analytics**
  - Switchable **7D**, **30D**, and **Monthly** views (`AnalyticsScreen`).
  - Smooth cubic Bezier **Spending Trend Chart** with touch scrubbing to inspect daily totals.
  - Interactive **Category Breakdown Donut Chart** with tap-to-highlight slices and percentage shares.

- **Customizable Categories**
  - Create, reorder, edit, or safely soft-archive categories without corrupting historical transactions (`CategoryManageScreen`).
  - Curated palette of **24 rounded icons** and **12 WCAG-balanced Material 3 color tokens** (`CategoryCatalog`).

- **100% Offline & Private**
  - Zero trackers, zero ads, and zero network permissions required.
  - All financial records live locally inside an on-device **Room** SQLite database.

---

## Material Design 3 + Liquid Glass Architecture

Valry implements a true two-sibling `GraphicsLayer` backdrop capture architecture (`LiquidGlassHost` + `LiquidGlassSurface`) without third-party blur hacks:

- **Android 13+ (API 33+):** Real-time hardware `BlurEffect` combined with an **AGSL `RuntimeShader`** for Fresnel edge refraction, subtle specular highlight rim, and translucent depth.
- **Android 12 (API 31–32):** Hardware `BlurEffect` backdrop refraction with Material 3 tonal glass overlay.
- **Android 8.0–11 (API 26–30):** Graceful high-contrast Material 3 tonal surface fallback for smooth 60–120 FPS performance.

Light and dark themes use a bespoke **Warm Alabaster & Deep Jade** / **Obsidian Slate & Sage-Jade** palette designed for clarity and financial legibility.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.0.21` (JVM `17`) |
| **UI & Motion** | Jetpack Compose (BOM `2024.10.01`), Material Design 3, AGSL Shaders |
| **Architecture** | Unidirectional Data Flow, `ViewModel` + `StateFlow`, Navigation Compose `2.8.3` |
| **Persistence** | Room `2.6.1` + KSP `2.0.21-1.0.28` |
| **Dependency Injection** | Hilt `2.52` |
| **Build System** | AGP `8.5.2`, Gradle `8.8`, `minSdk = 26`, `targetSdk = 35` |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Project Structure

```text
app/src/main/java/com/valry/app/
├── core/
│   ├── designsystem/
│   │   ├── glass/        # LiquidGlassHost & LiquidGlassSurface (BlurEffect + AGSL)
│   │   ├── icon/         # Curated CategoryCatalog (24 icons, 12 color tokens)
│   │   ├── motion/       # Spatial & gentle spring physics specs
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

## Download & Run

### Option 1: Install APK Directly on Android
1. Open the [**Releases**](../../releases) page (latest release `v1.0.0`).
2. Download **`valry-v1.0.0-debug.apk`** on your Android device (Android 8.0 / API 26 or newer).
3. Tap the downloaded APK and allow **Install unknown apps** if prompted.

### Option 2: Build from Source
1. Clone this repository:
   ```bash
   git clone https://github.com/ariefmohajerani/valry.git
   ```
2. Open the folder in **Android Studio** and wait for Gradle Sync to finish, then click **Run (`app`)**.
3. Or build and run unit tests from the command line:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   The compiled debug APK will be written to `app/build/outputs/apk/debug/app-debug.apk`.
