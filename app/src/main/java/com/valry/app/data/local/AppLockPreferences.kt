package com.valry.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.valry.app.domain.security.AppLockCrypto
import com.valry.app.domain.security.AppLockSettings
import com.valry.app.domain.security.AppLockTimeout
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLockPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readFromPrefs())
    val settingsFlow: StateFlow<AppLockSettings> = _settings.asStateFlow()

    fun read(): AppLockSettings = readFromPrefs().also { _settings.value = it }

    fun setupOrUpdatePin(
        pin: String,
        enableBiometric: Boolean? = null,
    ): AppLockSettings {
        require(AppLockCrypto.isValidPinFormat(pin)) { "PIN must be 6 digits" }
        val saltHex = AppLockCrypto.generateSaltHex()
        val hashHex = AppLockCrypto.hashPin(pin, saltHex)
        val nextBiometric = enableBiometric ?: prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        prefs.edit {
            putBoolean(KEY_LOCK_ENABLED, true)
            putString(KEY_PIN_SALT, saltHex)
            putString(KEY_PIN_HASH, hashHex)
            putBoolean(KEY_BIOMETRIC_ENABLED, nextBiometric)
        }
        return read()
    }

    fun verifyPin(pin: String): Boolean {
        val saltHex = prefs.getString(KEY_PIN_SALT, "").orEmpty()
        val hashHex = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        return AppLockCrypto.verifyPin(pin, saltHex, hashHex)
    }

    fun setBiometricEnabled(enabled: Boolean): AppLockSettings {
        prefs.edit { putBoolean(KEY_BIOMETRIC_ENABLED, enabled) }
        return read()
    }

    fun setTimeout(timeout: AppLockTimeout): AppLockSettings {
        prefs.edit { putString(KEY_TIMEOUT, timeout.key) }
        return read()
    }

    fun disableLockAndClearPin(): AppLockSettings {
        prefs.edit {
            putBoolean(KEY_LOCK_ENABLED, false)
            putBoolean(KEY_BIOMETRIC_ENABLED, false)
            remove(KEY_PIN_SALT)
            remove(KEY_PIN_HASH)
        }
        return read()
    }

    private fun readFromPrefs(): AppLockSettings {
        val salt = prefs.getString(KEY_PIN_SALT, "").orEmpty()
        val hash = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        val hasPin = salt.isNotBlank() && hash.isNotBlank()
        val enabled = hasPin && prefs.getBoolean(KEY_LOCK_ENABLED, false)
        return AppLockSettings(
            enabled = enabled,
            hasPin = hasPin,
            biometricEnabled = enabled && prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            timeout = AppLockTimeout.fromKey(prefs.getString(KEY_TIMEOUT, null)),
        )
    }

    companion object {
        private const val PREFS_NAME = "valry_app_lock_prefs"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_TIMEOUT = "lock_timeout"
    }
}
