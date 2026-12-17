package com.valry.app.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.BuildConfig
import com.valry.app.data.repository.AppUpdateRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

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

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val appUpdateRepository: AppUpdateRepository,
) : ViewModel() {

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private var activeUpdateJob: Job? = null
    private var installTriggerCounter = 0

    init {
        viewModelScope.launch(Dispatchers.IO) {
            appUpdateRepository.purgeStaleCachedApks(BuildConfig.VERSION_NAME)
        }
    }

    suspend fun exportTransactionsCsv(): String {
        return transactionRepository.exportCsvContent()
    }

    fun onUpdateSheetOpened() {
        val current = _updateState.value
        if (current is AppUpdateUiState.Idle || current is AppUpdateUiState.Error) {
            checkForUpdates()
        }
    }

    fun checkForUpdates() {
        if (_updateState.value is AppUpdateUiState.Downloading) return
        activeUpdateJob?.cancel()
        _updateState.value = AppUpdateUiState.Checking
        activeUpdateJob = viewModelScope.launch {
            try {
                val release = appUpdateRepository.fetchLatestRelease()
                if (AppVersionHelper.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)) {
                    val cached = appUpdateRepository.getCachedVerifiedApk(release)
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
                    fallbackUrl = AppUpdateRepository.RELEASES_PAGE_URL,
                    retryRelease = null,
                )
            }
        }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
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

    private fun mapUpdateErrorMessage(error: Throwable, isDownload: Boolean): String {
        return when (error) {
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException,
            -> "Koneksi ke GitHub gagal atau timeout. Pastikan internet aktif lalu coba lagi."
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: if (isDownload) {
                    "Gagal mengunduh berkas APK pembaruan."
                } else {
                    "Gagal memeriksa pembaruan dari GitHub."
                }
        }
    }
}
