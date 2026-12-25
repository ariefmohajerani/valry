package com.valry.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.BuildConfig
import com.valry.app.core.backup.AutoBackupRunner
import com.valry.app.core.backup.AutoBackupSafWriter
import com.valry.app.core.backup.AutoBackupScheduler
import com.valry.app.core.reminder.AppUpdateNotifier
import com.valry.app.core.util.PlayStoreHelper
import com.valry.app.data.local.AutoBackupPreferences
import com.valry.app.data.local.BackupEncryptionPreferences
import com.valry.app.data.remote.CloudSyncManager
import com.valry.app.data.remote.CloudSyncUiState
import com.valry.app.data.repository.AppUpdateRepository
import com.valry.app.data.repository.AuthRepository
import com.valry.app.data.repository.AuthStage
import com.valry.app.data.repository.JsonBackupRepository
import com.valry.app.data.repository.PlanningRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.backup.AutoBackupFrequency
import com.valry.app.domain.backup.AutoBackupPolicy
import com.valry.app.domain.backup.AutoBackupSettings
import com.valry.app.domain.backup.BackupEncryptionSettings
import com.valry.app.domain.backup.BackupRecoveryKey
import com.valry.app.domain.backup.JsonRestoreMode
import com.valry.app.domain.backup.ValryBackupPayload
import com.valry.app.domain.backup.ValryBackupSummary
import com.valry.app.domain.backup.ValryJsonBackupCodec
import com.valry.app.domain.backup.ValryRestoreResult
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt

@Immutable
data class MeFinancialSnapshot(
    val netWorth: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val savingsRatePercent: Int? = null,
    val activeDaysThisMonth: Int = 0,
    val loggingStreakDays: Int = 0,
    val monthlyBudgetLimit: Long = 0L,
    val monthlyBudgetProgress: Float? = null,
    val activeGoalsCount: Int = 0,
    val totalTransactionsCount: Int = 0,
)

object MeSnapshotCalculator {
    fun calculate(
        walletSummaries: List<WalletSummary>,
        transactions: List<Transaction>,
        budgetOverview: BudgetOverview,
        activeGoalsCount: Int,
        today: LocalDate = LocalDate.now(),
    ): MeFinancialSnapshot {
        val netWorth = walletSummaries.sumOf { it.currentBalance }
        val currentMonth = YearMonth.from(today)
        val monthStart = currentMonth.atDay(1).toEpochDay()
        val monthEnd = currentMonth.atEndOfMonth().toEpochDay()

        val monthTxs = transactions.filter { it.epochDay in monthStart..monthEnd }
        val monthlyIncome = monthTxs
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val monthlyExpense = monthTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val savingsRatePercent = if (monthlyIncome > 0L) {
            val pct = (((monthlyIncome - monthlyExpense).toDouble() / monthlyIncome.toDouble()) * 100.0).roundToInt()
            pct.coerceIn(-999, 100)
        } else {
            null
        }

        val activeDaysThisMonth = monthTxs.map { it.epochDay }.distinct().size
        val distinctDays = transactions.map { it.epochDay }.toHashSet()
        val todayEpoch = today.toEpochDay()
        var streakCursor = when {
            todayEpoch in distinctDays -> todayEpoch
            (todayEpoch - 1L) in distinctDays -> todayEpoch - 1L
            else -> Long.MIN_VALUE
        }
        var streak = 0
        if (streakCursor != Long.MIN_VALUE) {
            while (streakCursor in distinctDays) {
                streak++
                streakCursor--
            }
        }

        return MeFinancialSnapshot(
            netWorth = netWorth,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            savingsRatePercent = savingsRatePercent,
            activeDaysThisMonth = activeDaysThisMonth,
            loggingStreakDays = streak,
            monthlyBudgetLimit = budgetOverview.totalBudget,
            monthlyBudgetProgress = if (budgetOverview.totalBudget > 0L) budgetOverview.progress else null,
            activeGoalsCount = activeGoalsCount,
            totalTransactionsCount = transactions.size,
        )
    }
}

@Immutable
sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState

    data class UpToDate(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo,
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val release: AppReleaseInfo,
    ) : AppUpdateUiState

    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File,
        val installTriggerId: Int,
    ) : AppUpdateUiState

    data class Error(
        val message: String,
        val fallbackUrl: String,
        val retryRelease: AppReleaseInfo?,
    ) : AppUpdateUiState
}

sealed interface JsonBackupUiState {
    data object Idle : JsonBackupUiState
    data object Working : JsonBackupUiState

    data class RecoveryKeyRequired(
        val fileName: String,
        val rawEncryptedJson: String,
        val errorMessage: String? = null,
    ) : JsonBackupUiState

    data class PreviewReady(
        val fileName: String,
        val payload: ValryBackupPayload,
        val summary: ValryBackupSummary,
        val wasEncrypted: Boolean = false,
    ) : JsonBackupUiState

    data class Completed(
        val result: ValryRestoreResult,
    ) : JsonBackupUiState

    data class Error(
        val message: String,
    ) : JsonBackupUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val transactionRepository: TransactionRepository,
    private val jsonBackupRepository: JsonBackupRepository,
    private val autoBackupPreferences: AutoBackupPreferences,
    private val backupEncryptionPreferences: BackupEncryptionPreferences,
    private val autoBackupRunner: AutoBackupRunner,
    private val autoBackupSafWriter: AutoBackupSafWriter,
    private val appUpdateRepository: AppUpdateRepository,
    walletRepository: WalletRepository,
    planningRepository: PlanningRepository,
    private val cloudSyncManager: CloudSyncManager,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _backupState = MutableStateFlow<JsonBackupUiState>(JsonBackupUiState.Idle)
    val backupState: StateFlow<JsonBackupUiState> = _backupState.asStateFlow()

    private val _localBackupSummary = MutableStateFlow(ValryBackupSummary())
    val localBackupSummary: StateFlow<ValryBackupSummary> = _localBackupSummary.asStateFlow()

    val autoBackupSettings: StateFlow<AutoBackupSettings> = autoBackupPreferences.settingsFlow
    val backupEncryptionSettings: StateFlow<BackupEncryptionSettings> = backupEncryptionPreferences.settingsFlow

    private val _isRunningAutoBackup = MutableStateFlow(false)
    val isRunningAutoBackup: StateFlow<Boolean> = _isRunningAutoBackup.asStateFlow()

    private val _isClearingTransactions = MutableStateFlow(false)
    val isClearingTransactions: StateFlow<Boolean> = _isClearingTransactions.asStateFlow()

    val cloudSyncState: StateFlow<CloudSyncUiState> = cloudSyncManager.syncUiState
    val authStage: StateFlow<AuthStage> = authRepository.authStage

    val meSnapshotState: StateFlow<MeFinancialSnapshot> = combine(
        walletRepository.observeWalletSummaries(),
        transactionRepository.observeAllTransactions(),
        planningRepository.observeBudgetOverview(YearMonth.now()),
        planningRepository.observeSavingGoals(),
    ) { summaries, txs, budget, goals ->
        MeSnapshotCalculator.calculate(
            walletSummaries = summaries,
            transactions = txs,
            budgetOverview = budget,
            activeGoalsCount = goals.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MeFinancialSnapshot(),
    )

    private var activeUpdateJob: Job? = null
    private var installTriggerCounter = 0

    init {
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            viewModelScope.launch(Dispatchers.IO) {
                appUpdateRepository.purgeStaleCachedApks(BuildConfig.VERSION_NAME)
            }
        }
        checkForUpdatesSilently()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { autoBackupRunner.runIfDue() }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        val updated = autoBackupPreferences.setEnabled(enabled)
        AutoBackupScheduler.scheduleOrCancel(
            context = appContext,
            enabled = updated.enabled,
            frequency = updated.frequency,
            hasFolder = updated.hasFolder,
        )
    }

    fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        val updated = autoBackupPreferences.setFrequency(frequency)
        AutoBackupScheduler.scheduleOrCancel(
            context = appContext,
            enabled = updated.enabled,
            frequency = updated.frequency,
            hasFolder = updated.hasFolder,
        )
    }

    fun onAutoBackupFolderPicked(uri: Uri, onComplete: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            runCatching {
                autoBackupSafWriter.persistFolderPermission(uri)
            }.onFailure { err ->
                val msg = err.message ?: "Gagal menyimpan izin folder backup."
                autoBackupPreferences.recordFailure(msg)
                onComplete(Result.failure(err))
                return@launch
            }
            val displayName = AutoBackupPolicy.formatFolderDisplayName(uri.toString())
            val saved = autoBackupPreferences.saveFolder(uri.toString(), displayName)
            val enabled = if (!saved.enabled) autoBackupPreferences.setEnabled(true) else saved
            AutoBackupScheduler.scheduleOrCancel(
                context = appContext,
                enabled = enabled.enabled,
                frequency = enabled.frequency,
                hasFolder = enabled.hasFolder,
            )
            runAutoBackupNow(onComplete)
        }
    }

    fun runAutoBackupNow(onComplete: ((Result<Int>) -> Unit)? = null) {
        if (_isRunningAutoBackup.value) return
        viewModelScope.launch {
            _isRunningAutoBackup.value = true
            try {
                val result = autoBackupRunner.runNow()
                onComplete?.invoke(result)
            } finally {
                _isRunningAutoBackup.value = false
            }
        }
    }

    fun triggerCloudSync() {
        cloudSyncManager.triggerManualSync()
    }

    suspend fun exportTransactionsCsv(): String {
        return transactionRepository.exportCsvContent()
    }

    fun onJsonBackupSheetOpened() {
        _backupState.value = JsonBackupUiState.Idle
        refreshLocalBackupSummary()
    }

    fun refreshLocalBackupSummary() {
        viewModelScope.launch {
            runCatching {
                jsonBackupRepository.getCurrentSnapshotSummary()
            }.onSuccess { summary ->
                _localBackupSummary.value = summary
            }
        }
    }

    suspend fun exportBackupJson(): String {
        return jsonBackupRepository.exportBackupJson()
    }

    fun generateCandidateRecoveryKey(): String {
        return BackupRecoveryKey.generate()
    }

    fun enableOrRotateBackupEncryption(recoveryKey: String): Result<BackupEncryptionSettings> {
        return backupEncryptionPreferences.saveRecoveryKey(recoveryKey)
    }

    fun disableBackupEncryption() {
        backupEncryptionPreferences.disableAndClear()
    }

    fun readActiveRecoveryKey(): String? {
        return backupEncryptionPreferences.readRecoveryKeyOrNull()
    }

    fun loadBackupPreview(rawJson: String, fileName: String) {
        val resolvedName = fileName.ifBlank { "backup.json" }
        _backupState.value = JsonBackupUiState.Working
        viewModelScope.launch(Dispatchers.Default) {
            if (jsonBackupRepository.isEncryptedBackup(rawJson)) {
                _backupState.value = JsonBackupUiState.RecoveryKeyRequired(
                    fileName = resolvedName,
                    rawEncryptedJson = rawJson,
                )
                return@launch
            }
            val result = jsonBackupRepository.parseBackupJson(rawJson)
            result.onSuccess { payload ->
                _backupState.value = JsonBackupUiState.PreviewReady(
                    fileName = resolvedName,
                    payload = payload,
                    summary = ValryJsonBackupCodec.summarize(payload),
                    wasEncrypted = false,
                )
            }.onFailure { err ->
                _backupState.value = JsonBackupUiState.Error(
                    err.message ?: "Berkas backup JSON tidak dapat dibaca.",
                )
            }
        }
    }

    fun decryptAndPreviewBackup(recoveryKey: String) {
        val current = _backupState.value as? JsonBackupUiState.RecoveryKeyRequired ?: return
        _backupState.value = JsonBackupUiState.Working
        viewModelScope.launch(Dispatchers.Default) {
            val result = jsonBackupRepository.parseEncryptedBackupJson(
                rawJson = current.rawEncryptedJson,
                recoveryKey = recoveryKey,
            )
            result.onSuccess { payload ->
                _backupState.value = JsonBackupUiState.PreviewReady(
                    fileName = current.fileName,
                    payload = payload,
                    summary = ValryJsonBackupCodec.summarize(payload),
                    wasEncrypted = true,
                )
            }.onFailure { err ->
                _backupState.value = JsonBackupUiState.RecoveryKeyRequired(
                    fileName = current.fileName,
                    rawEncryptedJson = current.rawEncryptedJson,
                    errorMessage = err.message ?: "Kunci pemulihan salah atau berkas backup rusak.",
                )
            }
        }
    }

    fun confirmRestoreBackup(mode: JsonRestoreMode) {
        val current = _backupState.value as? JsonBackupUiState.PreviewReady ?: return
        _backupState.value = JsonBackupUiState.Working
        viewModelScope.launch {
            try {
                val result = jsonBackupRepository.restoreBackup(current.payload, mode)
                _backupState.value = JsonBackupUiState.Completed(result)
                refreshLocalBackupSummary()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Throwable) {
                _backupState.value = JsonBackupUiState.Error(
                    err.message ?: "Gagal memulihkan data dari berkas JSON.",
                )
            }
        }
    }

    fun resetBackupState() {
        _backupState.value = JsonBackupUiState.Idle
    }

    fun reportBackupError(message: String) {
        _backupState.value = JsonBackupUiState.Error(message)
    }

    fun clearAllTransactions(
        onCleared: (Int) -> Unit,
        onError: () -> Unit,
    ) {
        if (_isClearingTransactions.value) return
        viewModelScope.launch {
            _isClearingTransactions.value = true
            try {
                val count = transactionRepository.clearAllTransactions()
                onCleared(count)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                onError()
            } finally {
                _isClearingTransactions.value = false
            }
        }
    }

    fun onUpdateSheetOpened() {
        val current = _updateState.value
        if (current is AppUpdateUiState.Idle || current is AppUpdateUiState.Error) {
            checkForUpdates(forceNotify = true)
        }
    }

    fun checkForUpdates(forceNotify: Boolean = true) {
        if (_updateState.value is AppUpdateUiState.Downloading) return
        activeUpdateJob?.cancel()
        _updateState.value = AppUpdateUiState.Checking
        activeUpdateJob = viewModelScope.launch {
            try {
                val release = appUpdateRepository.fetchLatestRelease()
                if (AppVersionHelper.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)) {
                    AppUpdateNotifier.showUpdateAvailableNotification(
                        context = appContext,
                        release = release,
                        force = forceNotify,
                    )
                    val cached = if (BuildConfig.ENABLE_SELF_UPDATE) {
                        appUpdateRepository.getCachedVerifiedApk(release)
                    } else {
                        null
                    }
                    _updateState.value = if (cached != null) {
                        AppUpdateUiState.ReadyToInstall(
                            release = release,
                            apkFile = cached,
                            installTriggerId = 0,
                        )
                    } else {
                        AppUpdateUiState.UpdateAvailable(release = release)
                    }
                } else {
                    _updateState.value = AppUpdateUiState.UpToDate(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestRelease = release,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _updateState.value = AppUpdateUiState.Error(
                    message = mapUpdateErrorMessage(error, isDownload = false),
                    fallbackUrl = defaultFallbackUrl(),
                    retryRelease = null,
                )
            }
        }
    }

    private fun checkForUpdatesSilently() {
        viewModelScope.launch {
            try {
                val release = appUpdateRepository.fetchLatestRelease()
                if (_updateState.value !is AppUpdateUiState.Idle) return@launch
                if (AppVersionHelper.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)) {
                    AppUpdateNotifier.showUpdateAvailableNotification(
                        context = appContext,
                        release = release,
                        force = false,
                    )
                    val cached = if (BuildConfig.ENABLE_SELF_UPDATE) {
                        appUpdateRepository.getCachedVerifiedApk(release)
                    } else {
                        null
                    }
                    _updateState.value = if (cached != null) {
                        AppUpdateUiState.ReadyToInstall(
                            release = release,
                            apkFile = cached,
                            installTriggerId = 0,
                        )
                    } else {
                        AppUpdateUiState.UpdateAvailable(release = release)
                    }
                } else {
                    _updateState.value = AppUpdateUiState.UpToDate(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestRelease = release,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Silent check stays Idle offline so users never see unsolicited error alerts.
            }
        }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (_updateState.value is AppUpdateUiState.Downloading) return
        activeUpdateJob?.cancel()
        _updateState.value = AppUpdateUiState.Downloading(
            release = release,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes.takeIf { it > 0L } ?: -1L,
        )
        activeUpdateJob = viewModelScope.launch {
            try {
                val apkFile = appUpdateRepository.downloadReleaseApk(release) { downloaded, total ->
                    _updateState.value = AppUpdateUiState.Downloading(
                        release = release,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                    )
                }
                installTriggerCounter++
                _updateState.value = AppUpdateUiState.ReadyToInstall(
                    release = release,
                    apkFile = apkFile,
                    installTriggerId = installTriggerCounter,
                )
            } catch (cancelled: CancellationException) {
                val state = _updateState.value
                if (state is AppUpdateUiState.Downloading) {
                    _updateState.value = AppUpdateUiState.UpdateAvailable(release = state.release)
                }
                throw cancelled
            } catch (error: Throwable) {
                _updateState.value = AppUpdateUiState.Error(
                    message = mapUpdateErrorMessage(error, isDownload = true),
                    fallbackUrl = release.htmlUrl,
                    retryRelease = release,
                )
            }
        }
    }

    fun cancelDownload() {
        val current = _updateState.value
        if (current is AppUpdateUiState.Downloading) {
            activeUpdateJob?.cancel()
            activeUpdateJob = null
            _updateState.value = AppUpdateUiState.UpdateAvailable(release = current.release)
        }
    }

    private fun defaultFallbackUrl(): String {
        return if (BuildConfig.ENABLE_SELF_UPDATE) {
            AppUpdateRepository.RELEASES_PAGE_URL
        } else {
            PlayStoreHelper.WEB_URL
        }
    }

    private fun mapUpdateErrorMessage(error: Throwable, isDownload: Boolean): String {
        return when (error) {
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException,
            -> "Koneksi ke server pembaruan gagal atau timeout. Pastikan internet aktif lalu coba lagi."
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: if (isDownload) {
                    "Gagal mengunduh berkas APK pembaruan."
                } else {
                    "Gagal memeriksa info versi terbaru."
                }
        }
    }
}
