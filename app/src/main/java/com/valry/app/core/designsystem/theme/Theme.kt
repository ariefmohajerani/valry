package com.valry.app.core.designsystem.theme

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.i18n.LocalValryLanguage
import com.valry.app.core.i18n.ValryLanguage

private const val PREFS_NAME = "valry_ui_prefs"
private const val KEY_DYNAMIC_COLOR = "dynamic_color"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ACCENT_SEED = "accent_seed"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_HIDE_WALLET_BALANCE = "hide_wallet_balance"
private const val KEY_GLASS_INTENSITY = "glass_intensity"
private const val KEY_APP_LANGUAGE = "app_language"

const val DEFAULT_GLASS_INTENSITY = 0.78f

@Immutable
data class ValryUiPreferences(
    val dynamicColorEnabled: Boolean = false,
    val themeMode: ValryThemeMode = ValryThemeMode.SYSTEM,
    val accentSeed: ValryAccentSeed = ValryAccentSeed.INDIGO,
    val displayName: String = "",
    val hideWalletBalance: Boolean = false,
    val glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    val language: ValryLanguage = ValryLanguage.INDONESIAN,
)

@Immutable
data class ValryPreferencesController(
    val preferences: ValryUiPreferences,
    val onToggleDynamicColor: (Boolean) -> Unit,
    val onSelectThemeMode: (ValryThemeMode) -> Unit,
    val onSelectAccentSeed: (ValryAccentSeed) -> Unit,
    val onUpdateDisplayName: (String) -> Unit,
    val onToggleHideWalletBalance: (Boolean) -> Unit,
    val onUpdateGlassIntensity: (Float) -> Unit,
    val onSelectLanguage: (ValryLanguage) -> Unit,
)

@Composable
fun rememberValryPreferencesController(): ValryPreferencesController {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var state by remember(prefs) {
        mutableStateOf(
            ValryUiPreferences(
                dynamicColorEnabled = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
                themeMode = ValryThemeMode.entries.firstOrNull {
                    it.name == prefs.getString(KEY_THEME_MODE, null)
                } ?: ValryThemeMode.SYSTEM,
                accentSeed = ValryAccentSeed.fromKey(prefs.getString(KEY_ACCENT_SEED, null)),
                displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
                hideWalletBalance = prefs.getBoolean(KEY_HIDE_WALLET_BALANCE, false),
                glassIntensity = prefs.getFloat(KEY_GLASS_INTENSITY, DEFAULT_GLASS_INTENSITY).coerceIn(0f, 1f),
                language = ValryLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, null)),
            ),
        )
    }
    return remember(state, prefs) {
        ValryPreferencesController(
            preferences = state,
            onToggleDynamicColor = { next ->
                state = state.copy(dynamicColorEnabled = next)
                prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, next) }
            },
            onSelectThemeMode = { next ->
                state = state.copy(themeMode = next)
                prefs.edit { putString(KEY_THEME_MODE, next.name) }
            },
            onSelectAccentSeed = { next ->
                state = state.copy(accentSeed = next)
                prefs.edit { putString(KEY_ACCENT_SEED, next.key) }
            },
            onUpdateDisplayName = { next ->
                val sanitized = next.trim().take(40)
                state = state.copy(displayName = sanitized)
                prefs.edit { putString(KEY_DISPLAY_NAME, sanitized) }
            },
            onToggleHideWalletBalance = { next ->
                state = state.copy(hideWalletBalance = next)
                prefs.edit { putBoolean(KEY_HIDE_WALLET_BALANCE, next) }
            },
            onUpdateGlassIntensity = { next ->
                val clamped = next.coerceIn(0f, 1f)
                state = state.copy(glassIntensity = clamped)
                prefs.edit { putFloat(KEY_GLASS_INTENSITY, clamped) }
            },
            onSelectLanguage = { next ->
                state = state.copy(language = next)
                prefs.edit { putString(KEY_APP_LANGUAGE, next.code) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ValryTheme(
    themeMode: ValryThemeMode = ValryThemeMode.SYSTEM,
    accentSeed: ValryAccentSeed = ValryAccentSeed.INDIGO,
    dynamicColor: Boolean = false,
    language: ValryLanguage = ValryLanguage.INDONESIAN,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val themedConfiguration = remember(baseConfig, darkTheme) {
        Configuration(baseConfig).apply {
            val nightMask = if (darkTheme) {
                Configuration.UI_MODE_NIGHT_YES
            } else {
                Configuration.UI_MODE_NIGHT_NO
            }
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMask
        }
    }
    val rawColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> valryColorSchemeFor(accentSeed = accentSeed, isDark = darkTheme)
    }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animatedColorScheme = if (animationsEnabled) {
        animateColorScheme(rawColorScheme)
    } else {
        rawColorScheme
    }

    val extendedColors = remember(animatedColorScheme, darkTheme) {
        valryExtendedColorsFor(animatedColorScheme, isDark = darkTheme)
    }
    val numericTypography = ValryNumericTypography()

    CompositionLocalProvider(
        LocalConfiguration provides themedConfiguration,
        LocalValryColors provides extendedColors,
        LocalValryNumericTypography provides numericTypography,
        LocalValryLanguage provides language,
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedColorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = ValryShapes,
            typography = ValryTypography,
            content = content,
        )
    }
}

@Composable
private fun animateSchemeColor(target: Color): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "theme_color_transition",
    )
    return color
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animateSchemeColor(target.primary),
        onPrimary = animateSchemeColor(target.onPrimary),
        primaryContainer = animateSchemeColor(target.primaryContainer),
        onPrimaryContainer = animateSchemeColor(target.onPrimaryContainer),
        inversePrimary = animateSchemeColor(target.inversePrimary),
        secondary = animateSchemeColor(target.secondary),
        onSecondary = animateSchemeColor(target.onSecondary),
        secondaryContainer = animateSchemeColor(target.secondaryContainer),
        onSecondaryContainer = animateSchemeColor(target.onSecondaryContainer),
        tertiary = animateSchemeColor(target.tertiary),
        onTertiary = animateSchemeColor(target.onTertiary),
        tertiaryContainer = animateSchemeColor(target.tertiaryContainer),
        onTertiaryContainer = animateSchemeColor(target.onTertiaryContainer),
        background = animateSchemeColor(target.background),
        onBackground = animateSchemeColor(target.onBackground),
        surface = animateSchemeColor(target.surface),
        onSurface = animateSchemeColor(target.onSurface),
        surfaceVariant = animateSchemeColor(target.surfaceVariant),
        onSurfaceVariant = animateSchemeColor(target.onSurfaceVariant),
        surfaceContainerLowest = animateSchemeColor(target.surfaceContainerLowest),
        surfaceContainerLow = animateSchemeColor(target.surfaceContainerLow),
        surfaceContainer = animateSchemeColor(target.surfaceContainer),
        surfaceContainerHigh = animateSchemeColor(target.surfaceContainerHigh),
        surfaceContainerHighest = animateSchemeColor(target.surfaceContainerHighest),
        inverseSurface = animateSchemeColor(target.inverseSurface),
        inverseOnSurface = animateSchemeColor(target.inverseOnSurface),
        outline = animateSchemeColor(target.outline),
        outlineVariant = animateSchemeColor(target.outlineVariant),
        error = animateSchemeColor(target.error),
        onError = animateSchemeColor(target.onError),
        errorContainer = animateSchemeColor(target.errorContainer),
        onErrorContainer = animateSchemeColor(target.onErrorContainer),
    )
}

object ValryThemeTokens {
    val colors: ValryExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalValryColors.current

    val numeric: ValryNumericTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalValryNumericTypography.current

    val language: ValryLanguage
        @Composable
        @ReadOnlyComposable
        get() = LocalValryLanguage.current
}
