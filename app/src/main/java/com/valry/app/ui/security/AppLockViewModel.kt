package com.valry.app.ui.security

import androidx.lifecycle.ViewModel
import com.valry.app.data.local.AppLockPreferences
import com.valry.app.domain.security.AppLockSettings
import com.valry.app.domain.security.AppLockTimeout
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AppLockViewModel @Inject constructor(
    private val appLockPreferences: AppLockPreferences,
) : ViewModel() {
    val settings: StateFlow<AppLockSettings> = appLockPreferences.settingsFlow

    fun setupOrUpdatePin(pin: String, enableBiometric: Boolean? = null) {
        appLockPreferences.setupOrUpdatePin(pin, enableBiometric)
    }

    fun verifyPin(pin: String): Boolean = appLockPreferences.verifyPin(pin)

    fun setBiometricEnabled(enabled: Boolean) {
        appLockPreferences.setBiometricEnabled(enabled)
    }

    fun setTimeout(timeout: AppLockTimeout) {
        appLockPreferences.setTimeout(timeout)
    }

    fun disableLockAndClearPin() {
        appLockPreferences.disableLockAndClearPin()
    }
}
