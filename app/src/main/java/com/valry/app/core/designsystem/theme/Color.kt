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

enum class ValryThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
}

enum class ValryAccentSeed(
    val key: String,
    val label: String,
    val previewLight: Color,
    val previewDark: Color,
) {
    INDIGO("indigo", "Slate Indigo", Color(0xFF44538F), Color(0xFFB8C4FF)),
    SAGE("sage", "Eucalyptus", Color(0xFF236A4B), Color(0xFF93D5B2)),
    COBALT("cobalt", "Cobalt", Color(0xFF265B96), Color(0xFF9EC4F8)),
    TERRACOTTA("terracotta", "Terracotta", Color(0xFF8F4836), Color(0xFFFFB4A2)),
    PLUM("plum", "Rose Plum", Color(0xFF7A466B), Color(0xFFE7B2D5)),
    ;

    companion object {
        fun fromKey(key: String?): ValryAccentSeed =
            entries.firstOrNull { it.key == key } ?: INDIGO
    }
}

fun valryColorSchemeFor(
    accentSeed: ValryAccentSeed,
    isDark: Boolean,
): ColorScheme {
    if (!isDark) {
        return when (accentSeed) {
            ValryAccentSeed.INDIGO -> ValryLightColorScheme
            ValryAccentSeed.SAGE -> ValryLightColorScheme.copy(
                primary = Color(0xFF236A4B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFBEEAD0),
                onPrimaryContainer = Color(0xFF062115),
                inversePrimary = Color(0xFF93D5B2),
                secondary = Color(0xFF4D6357),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFD0E8D9),
                onSecondaryContainer = Color(0xFF0B1F16),
                tertiary = Color(0xFF3E6374),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFC2E8FC),
                onTertiaryContainer = Color(0xFF001F2A),
            )
            ValryAccentSeed.COBALT -> ValryLightColorScheme.copy(
                primary = Color(0xFF265B96),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFD7E3FF),
                onPrimaryContainer = Color(0xFF0A203F),
                inversePrimary = Color(0xFF9EC4F8),
                secondary = Color(0xFF535E73),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFD6E2F9),
                onSecondaryContainer = Color(0xFF101B2D),
                tertiary = Color(0xFF6B5578),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFF3DAFF),
                onTertiaryContainer = Color(0xFF251431),
            )
            ValryAccentSeed.TERRACOTTA -> ValryLightColorScheme.copy(
                primary = Color(0xFF8F4836),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFDBD1),
                onPrimaryContainer = Color(0xFF380D04),
                inversePrimary = Color(0xFFFFB4A2),
                secondary = Color(0xFF76564E),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFDAD1),
                onSecondaryContainer = Color(0xFF2C150F),
                tertiary = Color(0xFF6C5D2F),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFF6E1A7),
                onTertiaryContainer = Color(0xFF231A00),
            )
            ValryAccentSeed.PLUM -> ValryLightColorScheme.copy(
                primary = Color(0xFF7A466B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFD7F0),
                onPrimaryContainer = Color(0xFF2E0C24),
                inversePrimary = Color(0xFFE7B2D5),
                secondary = Color(0xFF6C5866),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFF5DBEB),
                onSecondaryContainer = Color(0xFF251621),
                tertiary = Color(0xFF7F5243),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFFFDBD0),
                onTertiaryContainer = Color(0xFF311108),
            )
        }
    }

    return when (accentSeed) {
        ValryAccentSeed.INDIGO -> ValryDarkColorScheme
        ValryAccentSeed.SAGE -> ValryDarkColorScheme.copy(
            primary = Color(0xFF93D5B2),
            onPrimary = Color(0xFF073822),
            primaryContainer = Color(0xFF1B5138),
            onPrimaryContainer = Color(0xFFD4F5E1),
            inversePrimary = Color(0xFF236A4B),
            secondary = Color(0xFFB5CCBE),
            onSecondary = Color(0xFF20352A),
            secondaryContainer = Color(0xFF364B40),
            onSecondaryContainer = Color(0xFFD0E8D9),
            tertiary = Color(0xFFA6CCE0),
            onTertiary = Color(0xFF083544),
            tertiaryContainer = Color(0xFF254B5B),
            onTertiaryContainer = Color(0xFFC2E8FC),
        )
        ValryAccentSeed.COBALT -> ValryDarkColorScheme.copy(
            primary = Color(0xFF9EC4F8),
            onPrimary = Color(0xFF0F2F58),
            primaryContainer = Color(0xFF204777),
            onPrimaryContainer = Color(0xFFDAE6FF),
            inversePrimary = Color(0xFF265B96),
            secondary = Color(0xFFBAC6DC),
            onSecondary = Color(0xFF253043),
            secondaryContainer = Color(0xFF3C475A),
            onSecondaryContainer = Color(0xFFD6E2F9),
            tertiary = Color(0xFFD7BEE4),
            onTertiary = Color(0xFF3B2848),
            tertiaryContainer = Color(0xFF533E60),
            onTertiaryContainer = Color(0xFFF3DAFF),
        )
        ValryAccentSeed.TERRACOTTA -> ValryDarkColorScheme.copy(
            primary = Color(0xFFFFB4A2),
            onPrimary = Color(0xFF561F12),
            primaryContainer = Color(0xFF733324),
            onPrimaryContainer = Color(0xFFFFE0D7),
            inversePrimary = Color(0xFF8F4836),
            secondary = Color(0xFFE6BDB3),
            onSecondary = Color(0xFF442A23),
            secondaryContainer = Color(0xFF5D3F38),
            onSecondaryContainer = Color(0xFFFFDAD1),
            tertiary = Color(0xFFD9C58D),
            onTertiary = Color(0xFF3B2F06),
            tertiaryContainer = Color(0xFF53451A),
            onTertiaryContainer = Color(0xFFF6E1A7),
        )
        ValryAccentSeed.PLUM -> ValryDarkColorScheme.copy(
            primary = Color(0xFFE7B2D5),
            onPrimary = Color(0xFF481B3B),
            primaryContainer = Color(0xFF623053),
            onPrimaryContainer = Color(0xFFFFE0F4),
            inversePrimary = Color(0xFF7A466B),
            secondary = Color(0xFFD8BFCE),
            onSecondary = Color(0xFF3B2B36),
            secondaryContainer = Color(0xFF53414D),
            onSecondaryContainer = Color(0xFFF5DBEB),
            tertiary = Color(0xFFF2B8A6),
            onTertiary = Color(0xFF4A251A),
            tertiaryContainer = Color(0xFF643B2E),
            onTertiaryContainer = Color(0xFFFFDBD0),
        )
    }
}

@Immutable
data class ValryExtendedColors(
    val isDark: Boolean,
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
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
            warning = Color(0xFFE6C27A),
            warningContainer = Color(0xFF443514),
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
            warning = Color(0xFF7D560E),
            warningContainer = Color(0xFFF8E8C7),
            glassTint = colorScheme.surfaceContainerHigh.copy(alpha = 0.32f),
            chartGrid = colorScheme.outlineVariant.copy(alpha = 0.6f),
            chartBarMuted = colorScheme.surfaceContainerHighest,
        )
    }
}

val LightValryExtendedColors = valryExtendedColorsFor(ValryLightColorScheme, isDark = false)

val DarkValryExtendedColors = valryExtendedColorsFor(ValryDarkColorScheme, isDark = true)

val LocalValryColors = staticCompositionLocalOf { LightValryExtendedColors }
