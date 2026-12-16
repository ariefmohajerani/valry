package com.valry.app.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

@Composable
fun ValryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ValryDarkColorScheme
        else -> ValryLightColorScheme
    }
    val extendedColors = if (darkTheme) DarkValryExtendedColors else LightValryExtendedColors
    val numericTypography = ValryNumericTypography()

    CompositionLocalProvider(
        LocalValryColors provides extendedColors,
        LocalValryNumericTypography provides numericTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ValryTypography,
            content = content,
        )
    }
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
