package com.valry.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.valry.app.domain.wallet.SavedTransferFeePreference
import com.valry.app.domain.wallet.TransferAdminFeeResolver
import com.valry.app.domain.wallet.TransferFeeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransferFeePreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val state = MutableStateFlow(readFromDisk())

    fun observeAll(): StateFlow<Map<String, SavedTransferFeePreference>> = state.asStateFlow()

    fun savePreference(
        fromWalletId: Long,
        toWalletId: Long,
        fee: Long,
        mode: TransferFeeMode,
    ) {
        val key = TransferAdminFeeResolver.pairKey(fromWalletId, toWalletId)
        val sanitized = SavedTransferFeePreference(
            fee = fee.coerceIn(0L, TransferAdminFeeResolver.MAX_ADMIN_FEE),
            mode = mode,
        )
        val updated = state.value.toMutableMap().apply {
            put(key, sanitized)
        }.toMap()
        persist(updated)
    }

    fun clearPreference(
        fromWalletId: Long,
        toWalletId: Long,
    ) {
        val key = TransferAdminFeeResolver.pairKey(fromWalletId, toWalletId)
        if (key !in state.value) return
        val updated = state.value.toMutableMap().apply {
            remove(key)
        }.toMap()
        persist(updated)
    }

    private fun readFromDisk(): Map<String, SavedTransferFeePreference> {
        val raw = prefs.getString(KEY_PREFERENCES_JSON, "{}").orEmpty()
        return runCatching {
            json.decodeFromString<Map<String, SavedTransferFeePreference>>(raw)
        }.getOrDefault(emptyMap())
    }

    private fun persist(updated: Map<String, SavedTransferFeePreference>) {
        state.value = updated
        val encoded = runCatching { json.encodeToString(updated) }.getOrDefault("{}")
        prefs.edit { putString(KEY_PREFERENCES_JSON, encoded) }
    }

    companion object {
        private const val PREFS_NAME = "valry_transfer_fee_prefs"
        private const val KEY_PREFERENCES_JSON = "preferences_json"
    }
}
