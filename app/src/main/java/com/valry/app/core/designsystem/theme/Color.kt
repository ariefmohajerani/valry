package com.valry.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Curated Editorial Valry Palette — Light Mode
val ValryLightBackground = Color(0xFFF6F7F5)
val ValryLightSurface = Color(0xFFF6F7F5)
val ValryLightSurfaceLowest = Color(0xFFFFFFFF)
val ValryLightSurfaceLow = Color(0xFFF1F3F0)
val ValryLightSurfaceContainer = Color(0xFFEBECE8)
val ValryLightSurfaceHigh = Color(0xFFE4E6E1)
val ValryLightSurfaceHighest = Color(0xFFDDE0DA)

val ValryLightPrimary = Color(0xFF0D6B55)
val ValryLightOnPrimary = Color(0xFFFFFFFF)
val ValryLightPrimaryContainer = Color(0xFFC8EFE1)
val ValryLightOnPrimaryContainer = Color(0xFF032A20)

val ValryLightSecondary = Color(0xFF3E564E)
val ValryLightOnSecondary = Color(0xFFFFFFFF)
val ValryLightSecondaryContainer = Color(0xFFD5E6DF)
val ValryLightOnSecondaryContainer = Color(0xFF142620)

val ValryLightTertiary = Color(0xFF8C5A2B)
val ValryLightOnTertiary = Color(0xFFFFFFFF)
val ValryLightTertiaryContainer = Color(0xFFF9DFC7)
val ValryLightOnTertiaryContainer = Color(0xFF2F1905)

val ValryLightOnSurface = Color(0xFF111514)
val ValryLightOnSurfaceVariant = Color(0xFF4F5A56)
val ValryLightOutline = Color(0xFF77827E)
val ValryLightOutlineVariant = Color(0xFFD4DAD7)

val ValryLightError = Color(0xFFB33A2E)
val ValryLightOnError = Color(0xFFFFFFFF)
val ValryLightErrorContainer = Color(0xFFFADAD6)
val ValryLightOnErrorContainer = Color(0xFF3F0D09)

// Curated Editorial Valry Palette — Dark Mode
val ValryDarkBackground = Color(0xFF0C0F0E)
val ValryDarkSurface = Color(0xFF0C0F0E)
val ValryDarkSurfaceLowest = Color(0xFF070908)
val ValryDarkSurfaceLow = Color(0xFF141918)
val ValryDarkSurfaceContainer = Color(0xFF1A201E)
val ValryDarkSurfaceHigh = Color(0xFF222927)
val ValryDarkSurfaceHighest = Color(0xFF2C3431)

val ValryDarkPrimary = Color(0xFF63D6B7)
val ValryDarkOnPrimary = Color(0xFF00382B)
val ValryDarkPrimaryContainer = Color(0xFF095140)
val ValryDarkOnPrimaryContainer = Color(0xFFA9F4DC)

val ValryDarkSecondary = Color(0xFFA8C1B8)
val ValryDarkOnSecondary = Color(0xFF193029)
val ValryDarkSecondaryContainer = Color(0xFF2B413A)
val ValryDarkOnSecondaryContainer = Color(0xFFCDE2DA)

val ValryDarkTertiary = Color(0xFFE4B487)
val ValryDarkOnTertiary = Color(0xFF42260A)
val ValryDarkTertiaryContainer = Color(0xFF5D3A18)
val ValryDarkOnTertiaryContainer = Color(0xFFFFDFC3)

val ValryDarkOnSurface = Color(0xFFECF0EE)
val ValryDarkOnSurfaceVariant = Color(0xFFA2AEA9)
val ValryDarkOutline = Color(0xFF6B7773)
val ValryDarkOutlineVariant = Color(0xFF2B3330)

val ValryDarkError = Color(0xFFF08A7E)
val ValryDarkOnError = Color(0xFF55140E)
val ValryDarkErrorContainer = Color(0xFF70221A)
val ValryDarkOnErrorContainer = Color(0xFFFFDAD5)

val ValryLightColorScheme = lightColorScheme(
    primary = ValryLightPrimary,
    onPrimary = ValryLightOnPrimary,
    primaryContainer = ValryLightPrimaryContainer,
    onPrimaryContainer = ValryLightOnPrimaryContainer,
    secondary = ValryLightSecondary,
    onSecondary = ValryLightOnSecondary,
    secondaryContainer = ValryLightSecondaryContainer,
    onSecondaryContainer = ValryLightOnSecondaryContainer,
    tertiary = ValryLightTertiary,
    onTertiary = ValryLightOnTertiary,
    tertiaryContainer = ValryLightTertiaryContainer,
    onTertiaryContainer = ValryLightOnTertiaryContainer,
    background = ValryLightBackground,
    onBackground = ValryLightOnSurface,
    surface = ValryLightSurface,
    onSurface = ValryLightOnSurface,
    surfaceVariant = ValryLightSurfaceHigh,
    onSurfaceVariant = ValryLightOnSurfaceVariant,
    surfaceContainerLowest = ValryLightSurfaceLowest,
    surfaceContainerLow = ValryLightSurfaceLow,
    surfaceContainer = ValryLightSurfaceContainer,
    surfaceContainerHigh = ValryLightSurfaceHigh,
    surfaceContainerHighest = ValryLightSurfaceHighest,
    outline = ValryLightOutline,
    outlineVariant = ValryLightOutlineVariant,
    error = ValryLightError,
    onError = ValryLightOnError,
    errorContainer = ValryLightErrorContainer,
    onErrorContainer = ValryLightOnErrorContainer,
)

val ValryDarkColorScheme = darkColorScheme(
    primary = ValryDarkPrimary,
    onPrimary = ValryDarkOnPrimary,
    primaryContainer = ValryDarkPrimaryContainer,
    onPrimaryContainer = ValryDarkOnPrimaryContainer,
    secondary = ValryDarkSecondary,
    onSecondary = ValryDarkOnSecondary,
    secondaryContainer = ValryDarkSecondaryContainer,
    onSecondaryContainer = ValryDarkOnSecondaryContainer,
    tertiary = ValryDarkTertiary,
    onTertiary = ValryDarkOnTertiary,
    tertiaryContainer = ValryDarkTertiaryContainer,
    onTertiaryContainer = ValryDarkOnTertiaryContainer,
    background = ValryDarkBackground,
    onBackground = ValryDarkOnSurface,
    surface = ValryDarkSurface,
    onSurface = ValryDarkOnSurface,
    surfaceVariant = ValryDarkSurfaceHigh,
    onSurfaceVariant = ValryDarkOnSurfaceVariant,
    surfaceContainerLowest = ValryDarkSurfaceLowest,
    surfaceContainerLow = ValryDarkSurfaceLow,
    surfaceContainer = ValryDarkSurfaceContainer,
    surfaceContainerHigh = ValryDarkSurfaceHigh,
    surfaceContainerHighest = ValryDarkSurfaceHighest,
    outline = ValryDarkOutline,
    outlineVariant = ValryDarkOutlineVariant,
    error = ValryDarkError,
    onError = ValryDarkOnError,
    errorContainer = ValryDarkErrorContainer,
    onErrorContainer = ValryDarkOnErrorContainer,
)

@Immutable
data class ValryExtendedColors(
    val isDark: Boolean,
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val glassTint: Color,
    val glassFallbackTint: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassShadow: Color,
    val chartGrid: Color,
    val chartBarMuted: Color,
)

val LightValryExtendedColors = ValryExtendedColors(
    isDark = false,
    positive = Color(0xFF0E7C5F),
    positiveContainer = Color(0xFFDDF5EC),
    negative = Color(0xFFC24438),
    negativeContainer = Color(0xFFFCE6E3),
    glassTint = Color(0xC8FFFFFF),
    glassFallbackTint = Color(0xEBFAFBFA),
    glassBorderTop = Color(0xF5FFFFFF),
    glassBorderBottom = Color(0x47B4C2BC),
    glassShadow = Color(0x1C0E1C17),
    chartGrid = Color(0xFFE3E7E4),
    chartBarMuted = Color(0xFFCED8D3),
)

val DarkValryExtendedColors = ValryExtendedColors(
    isDark = true,
    positive = Color(0xFF63D6B7),
    positiveContainer = Color(0xFF0D3D30),
    negative = Color(0xFFF08A7E),
    negativeContainer = Color(0xFF4A1B16),
    glassTint = Color(0xB419211F),
    glassFallbackTint = Color(0xEB181F1D),
    glassBorderTop = Color(0x52FFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    glassShadow = Color(0x66000000),
    chartGrid = Color(0xFF242B29),
    chartBarMuted = Color(0xFF2E3A36),
)

val LocalValryColors = staticCompositionLocalOf { LightValryExtendedColors }
