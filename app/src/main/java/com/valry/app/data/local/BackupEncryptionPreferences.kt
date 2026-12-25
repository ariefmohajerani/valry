package com.valry.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import com.valry.app.domain.backup.BackupEncryptionSettings
import com.valry.app.domain.backup.BackupRecoveryKey
import com.valry.app.domain.backup.InvalidBackupRecoveryKeyException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import java.util.Arrays
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupEncryptionPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readFromPrefs())
    val settingsFlow: StateFlow<BackupEncryptionSettings> = _settings.asStateFlow()

    fun readSettings(): BackupEncryptionSettings = readFromPrefs().also { _settings.value = it }

    fun saveRecoveryKey(
        recoveryKey: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<BackupEncryptionSettings> = runCatching {
        val normalized = BackupRecoveryKey.normalizeOrNull(recoveryKey)
            ?: throw InvalidBackupRecoveryKeyException(
                "Kunci pemulihan harus 24 karakter huruf/angka valid.",
            )

        val secretKey = getOrCreateWrapperKey()
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val plainBytes = normalized.toByteArray(Charsets.UTF_8)
        val encryptedBytes = try {
            cipher.doFinal(plainBytes)
        } finally {
            Arrays.fill(plainBytes, 0.toByte())
        }
        val ivBytes = cipher.iv
        val encoder = Base64.getEncoder()

        prefs.edit {
            putBoolean(KEY_ENABLED, true)
            putString(KEY_WRAPPED_IV, encoder.encodeToString(ivBytes))
            putString(KEY_WRAPPED_CT, encoder.encodeToString(encryptedBytes))
            putString(KEY_LAST4, normalized.takeLast(BackupRecoveryKey.GROUP_SIZE))
            putLong(KEY_UPDATED_AT, nowMillis)
        }
        readSettings()
    }

    fun readRecoveryKeyOrNull(): String? {
        if (!prefs.getBoolean(KEY_ENABLED, false)) return null
        val ivB64 = prefs.getString(KEY_WRAPPED_IV, null)?.takeIf { it.isNotBlank() } ?: return null
        val ctB64 = prefs.getString(KEY_WRAPPED_CT, null)?.takeIf { it.isNotBlank() } ?: return null

        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            val secretKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: return@runCatching null
            val decoder = Base64.getDecoder()
            val iv = decoder.decode(ivB64)
            val ct = decoder.decode(ctB64)
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ct)
            try {
                BackupRecoveryKey.format(String(plainBytes, Charsets.UTF_8))
            } finally {
                Arrays.fill(plainBytes, 0.toByte())
            }
        }.getOrNull()
    }

    fun disableAndClear(): BackupEncryptionSettings {
        prefs.edit { clear() }
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
        return readSettings()
    }

    private fun getOrCreateWrapperKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        // Keep accessible without user auth prompt so scheduled AutoBackupRunner works in background.
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun readFromPrefs(): BackupEncryptionSettings = BackupEncryptionSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        keyLast4 = prefs.getString(KEY_LAST4, "").orEmpty(),
        updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
    )

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "valry_backup_recovery_key_wrapper_v1"
        private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_BITS = 256
        private const val GCM_TAG_BITS = 128

        private const val PREFS_NAME = "valry_backup_encryption_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_WRAPPED_IV = "wrapped_iv"
        private const val KEY_WRAPPED_CT = "wrapped_ct"
        private const val KEY_LAST4 = "key_last4"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
