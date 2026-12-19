package com.valry.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.valry.app.domain.backup.AutoBackupFrequency
import com.valry.app.domain.backup.AutoBackupSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoBackupPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readFromPrefs())
    val settingsFlow: StateFlow<AutoBackupSettings> = _settings.asStateFlow()

    fun read(): AutoBackupSettings = readFromPrefs().also { _settings.value = it }

    fun setEnabled(enabled: Boolean): AutoBackupSettings {
        prefs.edit { putBoolean(KEY_ENABLED, enabled) }
        return read()
    }

    fun setFrequency(frequency: AutoBackupFrequency): AutoBackupSettings {
        prefs.edit { putString(KEY_FREQUENCY, frequency.code) }
        return read()
    }

    fun saveFolder(uriString: String, displayName: String): AutoBackupSettings {
        prefs.edit {
            putString(KEY_FOLDER_URI, uriString)
            putString(KEY_FOLDER_NAME, displayName)
            putString(KEY_LAST_ERROR, "")
        }
        return read()
    }

    fun clearFolder(): AutoBackupSettings {
        prefs.edit {
            putBoolean(KEY_ENABLED, false)
            putString(KEY_FOLDER_URI, "")
            putString(KEY_FOLDER_NAME, "")
        }
        return read()
    }

    fun recordSuccess(timestampMillis: Long): AutoBackupSettings {
        prefs.edit {
            putLong(KEY_LAST_AT, timestampMillis)
            putString(KEY_LAST_STATUS, STATUS_OK)
            putString(KEY_LAST_ERROR, "")
        }
        return read()
    }

    fun recordFailure(errorMessage: String): AutoBackupSettings {
        prefs.edit {
            putString(KEY_LAST_STATUS, STATUS_ERROR)
            putString(KEY_LAST_ERROR, errorMessage.take(240))
        }
        return read()
    }

    private fun readFromPrefs(): AutoBackupSettings = AutoBackupSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        frequency = AutoBackupFrequency.fromCode(prefs.getString(KEY_FREQUENCY, null)),
        folderUriString = prefs.getString(KEY_FOLDER_URI, "").orEmpty(),
        folderDisplayName = prefs.getString(KEY_FOLDER_NAME, "").orEmpty(),
        lastBackupAtMillis = prefs.getLong(KEY_LAST_AT, 0L),
        lastBackupStatus = prefs.getString(KEY_LAST_STATUS, "").orEmpty(),
        lastBackupError = prefs.getString(KEY_LAST_ERROR, "").orEmpty(),
    )

    companion object {
        const val STATUS_OK = "ok"
        const val STATUS_ERROR = "error"
        private const val PREFS_NAME = "valry_auto_backup_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_FREQUENCY = "frequency"
        private const val KEY_FOLDER_URI = "folder_uri"
        private const val KEY_FOLDER_NAME = "folder_name"
        private const val KEY_LAST_AT = "last_at"
        private const val KEY_LAST_STATUS = "last_status"
        private const val KEY_LAST_ERROR = "last_error"
    }
}
