package com.valry.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import com.valry.app.core.designsystem.theme.ValryTheme
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.rememberValryPreferencesController
import com.valry.app.core.util.AdaptiveRefreshRateManager
import com.valry.app.ui.ValryRootScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdaptiveRefreshRateManager.observeAdaptiveRefreshRate(this)
        AdaptiveRefreshRateManager.applyAdaptiveRefreshRate(this)
        setContent {
            val prefsController = rememberValryPreferencesController()
            val prefs = prefsController.preferences
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.themeMode) {
                ValryThemeMode.SYSTEM -> systemDark
                ValryThemeMode.LIGHT -> false
                ValryThemeMode.DARK -> true
            }
            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                window.decorView.setBackgroundColor(
                    if (isDark) 0xFF121318.toInt() else 0xFFF8F9FE.toInt(),
                )
            }
            ValryTheme(
                themeMode = prefs.themeMode,
                accentSeed = prefs.accentSeed,
                dynamicColor = prefs.dynamicColorEnabled,
                language = prefs.language,
            ) {
                ValryRootScreen(
                    preferencesController = prefsController,
                )
            }
        }
    }
}
