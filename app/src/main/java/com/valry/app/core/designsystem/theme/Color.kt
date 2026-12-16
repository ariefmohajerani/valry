package com.valry.app.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val ValryLightBackground = Color(0xFFF8F9FE)
val ValryLightSurface = Color(0xFFF8F9FE)
val ValryLightSurfaceLowest = Color(0xFFFFFFFF)
val ValryLightSurfaceLow = Color(0xFFF2F3F9)
val ValryLightSurfaceContainer = Color(0xFFECEEF5)
val ValryLightSurfaceHigh = Color(0xFFE6E8EF)
val ValryLightSurfaceHighest = Color(0xFFE0E2EA)

val ValryLightPrimary = Color(0xFF44538F)
val ValryLightOnPrimary = Color(0xFFFFFFFF)
val ValryLightPrimaryContainer = Color(0xFFDCE1FF)
val ValryLightOnPrimaryContainer = Color(0xFF0E1B54)
val ValryLightInversePrimary = Color(0xFFB8C4FF)

val ValryLightSecondary = Color(0xFF585E74)
val ValryLightOnSecondary = Color(0xFFFFFFFF)
val ValryLightSecondaryContainer = Color(0xFFDCE2F9)
val ValryLightOnSecondaryContainer = Color(0xFF151B2E)

val ValryLightTertiary = Color(0xFF765165)
val ValryLightOnTertiary = Color(0xFFFFFFFF)
val ValryLightTertiaryContainer = Color(0xFFFFD8EA)
val ValryLightOnTertiaryContainer = Color(0xFF2C1121)

val ValryLightOnSurface = Color(0xFF17181E)
val ValryLightOnSurfaceVariant = Color(0xFF464954)
val ValryLightOutline = Color(0xFF757783)
val ValryLightOutlineVariant = Color(0xFFC6C8D4)
val ValryLightInverseSurface = Color(0xFF2C2E36)
val ValryLightInverseOnSurface = Color(0xFFF1F2F8)

val ValryLightError = Color(0xFFAE362C)
val ValryLightOnError = Color(0xFFFFFFFF)
val ValryLightErrorContainer = Color(0xFFFFDAD5)
val ValryLightOnErrorContainer = Color(0xFF3E0905)

val ValryDarkBackground = Color(0xFF121318)
val ValryDarkSurface = Color(0xFF121318)
val ValryDarkSurfaceLowest = Color(0xFF0D0E13)
val ValryDarkSurfaceLow = Color(0xFF1A1B21)
val ValryDarkSurfaceContainer = Color(0xFF1E2027)
val ValryDarkSurfaceHigh = Color(0xFF282A32)
val ValryDarkSurfaceHighest = Color(0xFF33353E)

val ValryDarkPrimary = Color(0xFFB8C4FF)
val ValryDarkOnPrimary = Color(0xFF16235C)
val ValryDarkPrimaryContainer = Color(0xFF2D3B76)
val ValryDarkOnPrimaryContainer = Color(0xFFDEE1FF)
val ValryDarkInversePrimary = Color(0xFF44538F)

val ValryDarkSecondary = Color(0xFFC0C6DD)
val ValryDarkOnSecondary = Color(0xFF2A3044)
val ValryDarkSecondaryContainer = Color(0xFF40465B)
val ValryDarkOnSecondaryContainer = Color(0xFFDCE2F9)

val ValryDarkTertiary = Color(0xFFE6B7CE)
val ValryDarkOnTertiary = Color(0xFF452437)
val ValryDarkTertiaryContainer = Color(0xFF5D3A4D)
val ValryDarkOnTertiaryContainer = Color(0xFFFFD8EA)

val ValryDarkOnSurface = Color(0xFFE4E5EE)
val ValryDarkOnSurfaceVariant = Color(0xFFA2A5B4)
val ValryDarkOutline = Color(0xFF6E7180)
val ValryDarkOutlineVariant = Color(0xFF2E303A)
val ValryDarkInverseSurface = Color(0xFFE4E5EE)
val ValryDarkInverseOnSurface = Color(0xFF1B1C22)

val ValryDarkError = Color(0xFFFFB4AB)
val ValryDarkOnError = Color(0xFF56140E)
val ValryDarkErrorContainer = Color(0xFF73231B)
val ValryDarkOnErrorContainer = Color(0xFFFFDAD5)

val ValryLightColorScheme = lightColorScheme(
    primary = ValryLightPrimary,
    onPrimary = ValryLightOnPrimary,
    primaryContainer = ValryLightPrimaryContainer,
    onPrimaryContainer = ValryLightOnPrimaryContainer,
    inversePrimary = ValryLightInversePrimary,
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
    inverseSurface = ValryLightInverseSurface,
    inverseOnSurface = ValryLightInverseOnSurface,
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
    inversePrimary = ValryDarkInversePrimary,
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
    inverseSurface = ValryDarkInverseSurface,
    inverseOnSurface = ValryDarkInverseOnSurface,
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
    val chartGrid: Color,
    val chartBarMuted: Color,
)

fun valryExtendedColorsFor(
    colorScheme: ColorScheme,
    isDark: Boolean,
): ValryExtendedColors {
    return if (isDark) {
        ValryExtendedColors(
            isDark = true,
            positive = Color(0xFF97CFA9),
            positiveContainer = Color(0xFF1E3E2B),
            negative = Color(0xFFF2B2AA),
            negativeContainer = Color(0xFF4E201B),
            glassTint = colorScheme.surfaceContainerHigh.copy(alpha = 0.24f),
            chartGrid = colorScheme.outlineVariant.copy(alpha = 0.55f),
            chartBarMuted = colorScheme.surfaceContainerHighest,
        )
    } else {
        ValryExtendedColors(
            isDark = false,
            positive = Color(0xFF1F6A47),
            positiveContainer = Color(0xFFDAF3E4),
            negative = Color(0xFFAE362C),
            negativeContainer = Color(0xFFFCE3DF),
            glassTint = colorScheme.surfaceContainerHigh.copy(alpha = 0.32f),
            chartGrid = colorScheme.outlineVariant.copy(alpha = 0.6f),
            chartBarMuted = colorScheme.surfaceContainerHighest,
        )
    }
}

val LightValryExtendedColors = valryExtendedColorsFor(ValryLightColorScheme, isDark = false)

val DarkValryExtendedColors = valryExtendedColorsFor(ValryDarkColorScheme, isDark = true)

val LocalValryColors = staticCompositionLocalOf { LightValryExtendedColors }
