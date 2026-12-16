# Valry Design Direction (R-37)

## Identity and Character
- **Product:** Valry is an offline-first Native Android daily personal finance ledger for Rupiah cashflow logging, trend analysis, and custom categories.
- **Voice and Tone:** Calm editorial clarity modeled on physical paper ledgers and deep jade ink. Direct Indonesian UI copy with zero hype words, zero emoji in controls, and zero fabricated trust metrics.
- **Core Constraint:** Every transaction entry completes in under 3 seconds via an embedded tactile keypad without keyboard/modal jumps or decorative bloat.

## Liveliness Dials
- `ENERGY: 2` - Quiet paper-inspired surfaces anchored by a bold tabular hero balance and single deep jade accent.
- `RHYTHM: 2` - Asymmetric composition: weighted summary card at the top, interactive chart/donut mid-band, and compact daily ledger rows below.
- `MOTION: 2` - Functional spring feedback for thumb presses, sliding dock indicator, and chart scrubbing. All decorative scale/morph motion automatically yields when Android animator duration scale is disabled (`ValueAnimator.areAnimatorsEnabled() == false` and Haze `GlassReducedMotionPolicy.System`).

## Identity Motif and Typography
- **Tabular Numerals (`tnum`):** All currency totals, daily rows, KPI metrics, and keypad digits enforce `fontFeatureSettings = "tnum"` so amounts align cleanly across dates.
- **Palette:** Warm Alabaster (`#F6F7F5`) + Deep Jade (`#0D6B55`) in Light mode; Obsidian Slate (`#0C0F0E`) + Sage-Jade (`#63D6B7`) in Dark mode.
- **WCAG AA Compliance (R-25):** Every text/container token pair in `Color.kt` and `CategoryCatalog.kt` is verified at `>= 4.5:1` contrast via `.agents/skills/antislop-human/contrast-check.py`.

## Three-Tier Corner Radius Hierarchy (R-11)
- **Tier 1 (`22dp` to `30dp`):** Primary cards (`CashflowSummaryHeader`, `DailyTransactionSection`, `SpendingTrendChart`, `CategoryBreakdownCard`) and modal bottom sheets.
- **Tier 2 (`12dp` to `16dp`):** Primary/secondary action buttons, search inputs, inline segmented toggles, keypad keys, quick-increment chips, and reset chips.
- **Tier 3 (Full Capsule / Circle):** Reserved strictly for the floating bottom navigation dock (`GlassBottomDock` using `ContinuousRoundedCornerShape`) and compact filter/category selection pills.

## Purpose-Gate Written Reasons (Block 2)
- **R-01 (Color and Gradients):** Deep jade primary paired with semantic positive (`#0E7C5F` light / `#63D6B7` dark) and negative (`#B33A2E` light / `#F08A7E` dark) encodes cashflow direction immediately without generic blue/purple fintech gradients.
- **R-04 (Icons):** 24 concrete Material Rounded glyphs (`Restaurant`, `DirectionsCar`, `Payments`, `Home`, etc.) map 1:1 to real transaction categories. No decorative sparkles, stars, lightning bolts, or robots.
- **R-10 and R-12 (Liquid Glass and Elevation Cap):** Official **Chris Banes Haze `2.2.0`** (`dev.chrisbanes.haze:haze-glass` + `haze-glass-material3`, using `hazeGlassContainer`, `hazeGlass`, `GlassStyle.regular.material3`, optical edge refraction, and chromatic dispersion) is restricted strictly to the 2 floating dock elements (`GlassBottomDock` navigation capsule and quick-add orb) to establish spatial separation over scrolling ledger rows. All inline controls and cards use flat Material 3 tonal surfaces with `1dp` outline borders and zero floating shadows.
- **R-19 (Motion):** Spring physics serve touch press confirmation (`tactilePress`, Haze `pressed`/`focused`/`hovered` optics) and scrubbing feedback only.
