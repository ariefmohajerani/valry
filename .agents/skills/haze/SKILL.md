---
name: haze
description: Implements real-time Liquid Glass refraction, depth blur, Fresnel lift, Material 3 styling, glass containers, and backdrop blur in Jetpack Compose and Compose Multiplatform using Chris Banes' official Haze 2.2.0+ library (dev.chrisbanes.haze). Use whenever adding, updating, or reviewing Glass or Blur surfaces, dock bars, or backdrop effects in Compose UI.
---

# Haze 2.2.0 (Liquid Glass & Backdrop Blur for Compose)

Authoritative guide for `dev.chrisbanes.haze` `2.2.0` (docs: https://chrisbanes.github.io/haze/latest/).

## Gradle Dependencies (Version Catalog)

```toml
[versions]
haze = "2.2.0"

[libraries]
haze = { group = "dev.chrisbanes.haze", name = "haze", version.ref = "haze" }
haze-glass = { group = "dev.chrisbanes.haze", name = "haze-glass", version.ref = "haze" }
haze-glass-material3 = { group = "dev.chrisbanes.haze", name = "haze-glass-material3", version.ref = "haze" }
haze-blur = { group = "dev.chrisbanes.haze", name = "haze-blur", version.ref = "haze" }
haze-blur-material3 = { group = "dev.chrisbanes.haze", name = "haze-blur-material3", version.ref = "haze" }
```

Android build requirements for `haze` `2.2.0`:
- `compileSdk = 37` (`minSdk = 23` or higher)
- Kotlin `2.4.21+`, Compose `1.12.2+` (Compose BOM `2026.12.00+`), JDK `21`

## Canonical Haze 2.2.0 Liquid Glass Workflow

1. Create `val hazeState = rememberHazeState()` at the shared parent container.
2. Mark scrollable or background content with `Modifier.hazeSource(state = hazeState)`.
3. Memoize the backdrop input:
   `val backdropInput = remember(hazeState) { HazeInput.Backdrop(hazeState) }`
4. Wrap adjacent Glass controls in `Modifier.hazeGlassContainer(mergeDistance = ...)` to share the retained stage render graph:
   - Use `mergeDistance = 0.dp` to share the GPU stage graph without bridging tints across dissimilar surfaces (e.g., neutral navigation capsule + accented FAB orb).
   - Use `mergeDistance = 16.dp` (or non-zero dp) when adjacent matching Glass surfaces should smoothly metaball-merge.
5. Apply `Modifier.hazeGlass(...)` **before** `.clip(...)` so edge outlines (`edgeOutline`) remain visible, or clip explicitly when inner content must be clipped.

```kotlin
val interactionSource = remember { MutableInteractionSource() }
val colorScheme = MaterialTheme.colorScheme
val shape = remember { ContinuousRoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 28.dp) }
val baseStyle = GlassStyle.regular.material3(
    containerColor = colorScheme.surface.copy(alpha = 0.56f),
    tint = colorScheme.surface.copy(alpha = 0.22f),
)
val glassStyle = remember(baseStyle, shape) {
    baseStyle.then {
        shape(shape)
        surfaceProfile(SurfaceProfile.Squircle)
        optics(GlassOptics.regular.copy(refractionStrength = 0.78f, refractionDisplacement = 28.dp))
        chromaticAberrationStrength(0.12f)
        pressed {
            lightingIntensity(0.95f)
            refractionMultiplier(1.08f)
            whitePointDelta(0.04f)
            scale(0.96f)
        }
    }
}

Box(
    modifier = Modifier
        .hazeGlass(
            input = backdropInput,
            style = glassStyle,
            interactionSource = interactionSource,
            interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
            interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
        )
        .clip(shape)
)
```

## Critical Haze 2.x Rules (Avoid Hallucinations)

- Never use removed Haze 1.x modifiers (`Modifier.haze(...)`, `Modifier.hazeChild(...)`). Haze 2 uses `hazeSource`, `hazeBlur`, `hazeGlass`, and `hazeGlassContainer`.
- Never construct raw `GlassOptics(...)` expecting `Regular` edge refraction; always start from `GlassOptics.regular.copy(...)` or `GlassOptics.clear.copy(...)`.
- Always `remember` custom `GlassStyle` instances because `Style` blocks compare by identity.
- Never pass `Color.Unspecified` as `tint` to `GlassStyle.material3(tint = ...)`; pass `null` to omit tint.
- Always pass an explicit `GlassReducedMotionPolicy.System` and share a single remembered `MutableInteractionSource` across `hazeGlass`, `focusable`, and `clickable`/`selectable` for accessible touch and keyboard/D-pad focus feedback.
- Keep `chromaticAberrationStrength` modest (`0.1f..0.2f`) to prevent rainbow artifacts.
- Respect `antislop` rule `R-10`: limit `hazeGlass` to 1-2 floating chrome elements per screen (e.g., navigation dock and quick-add orb); use tonal Material 3 surfaces for inline cards and controls.

## Bundled References

- Full Glass optics, Material 3 adapter, interaction, and fallback specification: [references/glass.md](./references/glass.md)
- Glass containers, merge rules, groups, and lazy layout behavior: [references/containers.md](./references/containers.md)
