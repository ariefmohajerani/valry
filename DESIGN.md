# Valry Design Direction (R-37)

## Identity and Character
- **Product:** Valry is an offline-first Native Android daily personal finance ledger for Rupiah cashflow logging, trend analysis, and custom categories.
- **Voice and Tone:** Authentic Android 17 Material Design 3 Expressive craft paired with calm editorial paper-ledger clarity. Direct Indonesian UI copy with zero hype words, zero emoji in controls, and zero fabricated trust metrics.
- **Core Constraint:** Every transaction entry completes in under 3 seconds via an embedded tactile keypad without keyboard/modal jumps or decorative bloat.

## Liveliness Dials
- `ENERGY: 2` : Restrained Warm Alabaster-Paper (`#F8F9FE`) and Warm Charcoal-Slate (`#121318`) tonal surfaces anchored by a bold tabular hero balance and muted Slate-Indigo (`#44538F` light / `#B8C4FF` dark) accent, with optional Android 12+ Material You Dynamic Color sync.
- `RHYTHM: 2` : Asymmetric M3 Expressive composition: connected hero cashflow bento at top, fluid interactive chart/donut cards in mid-band, and tightly grouped connected daily ledger cards below.
- `MOTION: 2` : Expressive spring choreography (`MaterialExpressiveTheme` with `MotionScheme.expressive()`), pre-composed spatial `HorizontalPager` tab navigation paired with two-spring Liquid Glass dock tracking and thumb-scrubbing, container-transform `FluidMorphSheet` transitions from origin bounds with `PredictiveBackHandler`, draw-phase per-glyph odometer `FluidCurrencyDisplay`, and asymmetric tactile keypad springs. All non-essential motion yields automatically when `ValueAnimator.areAnimatorsEnabled()` is false (`R-39`, Haze `GlassReducedMotionPolicy.System`).

## Identity Motif, Palette, and Typography
- **Tabular Numerals (`tnum`):** All currency totals, daily rows, KPI metrics, and keypad digits enforce `fontFeatureSettings = "tnum"` so amounts align cleanly across dates.
- **Default M3 Expressive Palette (Non-Neon):**
  - Light: Warm Alabaster-Paper (`#F8F9FE`), Slate-Indigo primary (`#44538F`), Eucalyptus-Sage positive (`#1F6A47`), Coral-Clay negative (`#AE362C`).
  - Dark: Warm Charcoal-Slate (`#121318`), Pastel Periwinkle primary (`#B8C4FF`), Soft Eucalyptus positive (`#97CFA9`), Soft Coral-Clay negative (`#F2B2AA`).
- **Material You Dynamic Color:** Optional 1-tap palette toggle on Android 12+ (`dynamicDarkColorScheme` / `dynamicLightColorScheme`) persisted in local preferences with animated color interpolation.
- **WCAG AA Compliance (R-25):** Every text/container token pair in `Color.kt` and `CategoryCatalog.kt` is verified at `>= 4.5:1` contrast via `.agents/skills/antislop-human/contrast-check.py`.

## Android 17 M3 Expressive Shape Architecture (R-11)
- **Tonal Layering Over Borders:** Cards and groups separate visually via Material 3 tonal surface steps (`surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`) instead of repetitive `1dp` outline borders.
- **Connected Group Geometry:** Stacked ledger entries, KPI pairs, and category lists use `26dp` to `28dp` outer radii paired with `6dp` to `8dp` inner seams and `2dp` to `3dp` gaps (`groupedItemShape`).
- **Expressive Polygon Accents:** Category badges, empty-state emblems, and header marks use official `MaterialShapes` polygons (`Cookie9Sided`, `SoftBurst`, `Cookie6Sided`, `Clover4Leaf`, `Cookie4Sided`, `Sunny`, `Puffy`, `Pentagon`) via `.toShape()`.
- **Corner Morphing:** Interactive filter chips, editor swatches, and keypad keys morph smoothly between `12dp`/`18dp` squircles at rest and full capsule pills on press/selection.

## Purpose-Gate Written Reasons (Block 2)
- **R-01 (Color and Gradients):** Slate-Indigo primary paired with desaturated Eucalyptus positive and Coral-Clay negative communicates direction cleanly without AI neon mint/green glows or arbitrary gradients.
- **R-04 (Icons):** 24 concrete Material Rounded glyphs (`Restaurant`, `DirectionsCar`, `Payments`, `Home`, etc.) map 1:1 to real transaction categories. No decorative sparkles, stars, lightning bolts, or robots.
- **R-10 and R-12 (Liquid Glass and Elevation Cap):** Official **Chris Banes Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` and `haze-glass-material3`, using `hazeGlassContainer(mergeDistance = 20.dp)`, `hazeGlass`, `GlassStyle.regular.material3`, optical edge refraction, pointer-pivoted press growth, and subtle chromatic dispersion) is restricted strictly to the 2 floating dock controls (`GlassBottomDock` navigation capsule and quick-add orb) to establish spatial separation over scrolling content. All inline cards use flat borderless M3 tonal surfaces.
- **R-19 (Motion):** Spring motion clarifies spatial hierarchy across container-transform sheets, pre-composed tab paging, per-digit currency entry, chart scrubbing, and list updates without endless loops or decorative bounce.
