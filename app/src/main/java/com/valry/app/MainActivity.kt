package com.valry.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.valry.app.core.designsystem.theme.ValryTheme
import com.valry.app.core.designsystem.theme.rememberDynamicColorController
import com.valry.app.ui.ValryRootScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dynamicColorController = rememberDynamicColorController()
            ValryTheme(dynamicColor = dynamicColorController.enabled) {
                ValryRootScreen(
                    isDynamicColorEnabled = dynamicColorController.enabled,
                    onToggleDynamicColor = dynamicColorController.onToggle,
                )
            }
        }
    }
}
