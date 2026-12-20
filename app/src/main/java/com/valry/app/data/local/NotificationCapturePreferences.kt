package com.valry.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.valry.app.domain.notifcapture.MonitoredAppConfig
import com.valry.app.domain.notifcapture.NotificationCaptureSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationCapturePreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _settings = MutableStateFlow(readFromPrefs())
    val settingsFlow: StateFlow<NotificationCaptureSettings> = _settings.asStateFlow()

    fun read(): NotificationCaptureSettings = readFromPrefs().also { _settings.value = it }

    fun setDisclosureAccepted(accepted: Boolean): NotificationCaptureSettings {
        prefs.edit { putBoolean(KEY_DISCLOSURE_ACCEPTED, accepted) }
        return read()
    }

    fun setMasterEnabled(enabled: Boolean): NotificationCaptureSettings {
        prefs.edit { putBoolean(KEY_MASTER_ENABLED, enabled) }
        return read()
    }

    fun setAppEnabled(
        appKey: String,
        enabled: Boolean,
        defaultWalletId: Long? = null,
    ): NotificationCaptureSettings {
        val current = readFromPrefs().appConfigs.toMutableMap()
        val existing = current[appKey] ?: MonitoredAppConfig(appKey = appKey)
        current[appKey] = existing.copy(
            enabled = enabled,
            mappedWalletId = existing.mappedWalletId ?: if (enabled) defaultWalletId else null,
            autoSave = if (enabled) existing.autoSave else false,
        )
        persistConfigs(current)
        return read()
    }

    fun setAppWallet(appKey: String, walletId: Long?): NotificationCaptureSettings {
        val current = readFromPrefs().appConfigs.toMutableMap()
        val existing = current[appKey] ?: MonitoredAppConfig(appKey = appKey)
        current[appKey] = existing.copy(mappedWalletId = walletId)
        persistConfigs(current)
        return read()
    }

    fun setAppAutoSave(appKey: String, autoSave: Boolean): NotificationCaptureSettings {
        val current = readFromPrefs().appConfigs.toMutableMap()
        val existing = current[appKey] ?: MonitoredAppConfig(appKey = appKey)
        current[appKey] = existing.copy(autoSave = autoSave && existing.enabled)
        persistConfigs(current)
        return read()
    }

    private fun persistConfigs(configs: Map<String, MonitoredAppConfig>) {
        val encoded = runCatching { json.encodeToString(configs) }.getOrDefault("{}")
        prefs.edit { putString(KEY_APP_CONFIGS, encoded) }
    }

    private fun readFromPrefs(): NotificationCaptureSettings {
        val rawConfigs = prefs.getString(KEY_APP_CONFIGS, "{}").orEmpty()
        val decodedConfigs = runCatching {
            json.decodeFromString<Map<String, MonitoredAppConfig>>(rawConfigs)
        }.getOrDefault(emptyMap())
        return NotificationCaptureSettings(
            masterEnabled = prefs.getBoolean(KEY_MASTER_ENABLED, false),
            disclosureAccepted = prefs.getBoolean(KEY_DISCLOSURE_ACCEPTED, false),
            appConfigs = decodedConfigs,
        )
    }

    companion object {
        private const val PREFS_NAME = "valry_notif_capture_prefs"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_DISCLOSURE_ACCEPTED = "disclosure_accepted"
        private const val KEY_APP_CONFIGS = "app_configs_json"
    }
}
