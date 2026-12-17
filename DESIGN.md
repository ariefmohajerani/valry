# Valry Design Direction (R-37)

## Identity and Character
- **Product:** Valry is an offline-first Native Android personal finance tracker for daily Rupiah cashflow logging, merged home analytics, filterable history, multi-wallet accounts, monthly planning, and customizable themes.
- **Voice and Tone:** Authentic Android 17 Material Design 3 Expressive craft paired with calm editorial paper-ledger clarity. Direct Indonesian UI copy with zero hype words, zero emoji in controls, and zero fabricated trust metrics.
- **Core Constraint:** Every transaction entry completes in under 3 seconds via an embedded tactile keypad with instant wallet and category selection.

## Liveliness Dials
- `ENERGY: 2` : Restrained Warm Alabaster-Paper (`#F8F9FE`) and Warm Charcoal-Slate (`#121318`) tonal surfaces anchored by a bold tabular hero balance and 5 WCAG-AA curated accent seeds (Slate Indigo default, Eucalyptus, Cobalt, Terracotta, Rose Plum), plus optional Android 12+ Material You Dynamic Color and Light/Dark/System override.
- `RHYTHM: 2` : Five-tab structure (`Beranda`, `Transaksi`, `Dompet`, `Perencanaan`, `Pengaturan`) pairing connected bento summaries, interactive chart/donut analytics, searchable history, wallet cards, and monthly budget/bill/goal progress.
- `MOTION: 2` : Expressive spring choreography (`MaterialExpressiveTheme` with `MotionScheme.expressive()`), pre-composed spatial `HorizontalPager` tab navigation paired with two-spring Liquid Glass dock tracking and thumb-scrubbing, container-transform `FluidMorphSheet` transitions from contextual FAB and row bounds with `PredictiveBackHandler`, draw-phase per-glyph odometer `FluidCurrencyDisplay`, and asymmetric tactile keypad springs. All non-essential motion yields automatically when `ValueAnimator.areAnimatorsEnabled()` is false (`R-39`, Haze `GlassReducedMotionPolicy.System`).

## Identity Motif, Palette, and Typography
- **Tabular Numerals (`tnum`):** All currency totals, daily rows, KPI metrics, wallet balances, planning progress, and keypad digits enforce `fontFeatureSettings = "tnum"` so amounts align cleanly across dates.
- **Default M3 Expressive Palette (Non-Neon):**
  - Light: Warm Alabaster-Paper (`#F8F9FE`), Slate-Indigo primary (`#44538F`), Eucalyptus-Sage positive (`#1F6A47`), Coral-Clay negative (`#AE362C`), Ochre warning (`#7D560E`).
  - Dark: Warm Charcoal-Slate (`#121318`), Pastel Periwinkle primary (`#B8C4FF`), Soft Eucalyptus positive (`#97CFA9`), Soft Coral-Clay negative (`#F2B2AA`), Warm Gold warning (`#E6C27A`).
- **Settings (`SettingsScreen`):** Theme Mode (`Sistem`, `Terang`, `Gelap`), Material You Dynamic Color (Android 12+), 5 accent color swatches, tunable `Efek Liquid Glass` intensity (`Frosted`, `Seimbang`, `Crystal`) persisted in `SharedPreferences("valry_ui_prefs")`, Category Manager, CSV Export, and on-demand `Periksa Pembaruan` in-app GitHub APK updater.
- **WCAG AA Compliance (R-25):** Every text/container token pair across all 5 accent schemes in `Color.kt` and `CategoryCatalog.kt` is verified at `>= 4.5:1` contrast via `.agents/skills/antislop-human/contrast-check.py`.

## Android 17 M3 Expressive Shape Architecture (R-11)
- **Tonal Layering Over Borders:** Cards and groups separate visually via Material 3 tonal surface steps (`surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`) instead of repetitive `1dp` outline borders.
- **Connected Group Geometry:** Stacked ledger entries, wallet details, planning lists, settings groups, and category lists use `22dp` to `28dp` outer radii paired with `6dp` to `8dp` inner seams and `2dp` to `3dp` gaps (`groupedItemShape`).
- **Expressive Polygon Accents:** Category badges, wallet marks, goal icons, and empty-state emblems use official `MaterialShapes` polygons (`Cookie9Sided`, `SoftBurst`, `Cookie6Sided`, `Clover4Leaf`, `Cookie4Sided`, `Sunny`, `Puffy`, `Pentagon`) via `.toShape()`.
- **Corner Morphing:** Interactive filter chips, wallet chips, accent swatches, and keypad keys morph smoothly between `12dp`/`18dp` squircles at rest and pill shapes on press/selection.

## Purpose-Gate Written Reasons (Block 2)
- **R-01 (Color and Gradients):** Slate-Indigo and the 4 alternate curated M3 accents paired with desaturated Eucalyptus positive and Coral-Clay negative communicate direction cleanly without AI neon mint/green glows or arbitrary gradients.
- **R-04 (Icons):** 29 concrete Material Rounded glyphs (`Restaurant`, `AccountBalanceWallet`, `Flag`, `AccountBalance`, etc.) map 1:1 to categories, wallets, and saving goals. No decorative sparkles, stars, lightning bolts, or robots.
- **R-10 and R-12 (Liquid Glass and Elevation Cap):** Official **Chris Banes Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`, using `hazeGlassContainer(mergeDistance = 0.dp)`, `hazeGlass`, tunable light/dark refraction and blur optics synced with `LocalConfiguration` night mode, and pointer-pivoted press lift) is restricted strictly to the floating 5-tab `GlassBottomDock` over `hazeSource` to establish spatial separation over scrolling content, paired cleanly with a solid M3 Expressive contextual FAB above the dock.
- **R-19 (Motion):** Spring motion clarifies spatial hierarchy across container-transform sheets, pre-composed tab paging, per-digit currency entry, chart scrubbing, intentional 68%-threshold swipe-into-trash dismissal, and list updates without endless loops or decorative bounce.
