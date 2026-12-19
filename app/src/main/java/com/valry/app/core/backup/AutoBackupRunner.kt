package com.valry.app.core.backup

import android.content.Context
import com.valry.app.data.local.AutoBackupPreferences
import com.valry.app.data.repository.JsonBackupRepository
import com.valry.app.domain.backup.AutoBackupPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoBackupRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val jsonBackupRepository: JsonBackupRepository,
    private val autoBackupPreferences: AutoBackupPreferences,
    private val safWriter: AutoBackupSafWriter,
) {
    private val runMutex = Mutex()

    suspend fun runIfDue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = autoBackupPreferences.read()
        if (!AutoBackupPolicy.isBackupDue(current, nowMillis)) return false
        return runNow(nowMillis).isSuccess
    }

    suspend fun runNow(nowMillis: Long = System.currentTimeMillis()): Result<Int> =
        withContext(Dispatchers.IO) {
            runMutex.withLock {
                val settings = autoBackupPreferences.read()
                if (!settings.hasFolder) {
                    val err = IllegalStateException("Pilih folder backup terlebih dahulu.")
                    autoBackupPreferences.recordFailure(err.message.orEmpty())
                    return@withLock Result.failure(err)
                }

                val json = try {
                    jsonBackupRepository.exportBackupJson()
                } catch (err: Throwable) {
                    autoBackupPreferences.recordFailure(err.message ?: "Gagal menyiapkan data backup.")
                    return@withLock Result.failure(err)
                }

                val writeResult = safWriter.writeRollingBackup(settings.folderUriString, json)
                writeResult.onSuccess {
                    autoBackupPreferences.recordSuccess(nowMillis)
                }.onFailure { err ->
                    autoBackupPreferences.recordFailure(
                        err.message ?: "Gagal menulis backup ke folder yang dipilih.",
                    )
                }
                writeResult
            }
        }
}
