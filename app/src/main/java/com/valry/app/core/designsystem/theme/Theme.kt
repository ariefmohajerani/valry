package com.valry.app.core.designsystem.theme

import android.animation.ValueAnimator
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.valry.app.core.designsystem.motion.MotionSpecs

private const val PREFS_NAME = "valry_ui_prefs"
private const val KEY_DYNAMIC_COLOR = "dynamic_color"

@Immutable
data class DynamicColorController(
    val enabled: Boolean,
    val onToggle: (Boolean) -> Unit,
)

@Composable
fun rememberDynamicColorController(): DynamicColorController {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var enabled by remember(prefs) {
        mutableStateOf(prefs.getBoolean(KEY_DYNAMIC_COLOR, false))
    }
    return remember(enabled, prefs) {
        DynamicColorController(
            enabled = enabled,
            onToggle = { next ->
                enabled = next
                prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, next) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ValryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val rawColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ValryDarkColorScheme
        else -> ValryLightColorScheme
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
        LocalValryColors provides extendedColors,
        LocalValryNumericTypography provides numericTypography,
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
}
