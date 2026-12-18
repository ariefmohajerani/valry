package com.valry.app.ui.auth

import android.app.Activity
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.data.remote.CloudSyncManager
import com.valry.app.data.remote.CloudSyncUiState
import com.valry.app.data.remote.GoogleSignInCredentialResult
import com.valry.app.data.remote.GoogleSignInHelper
import com.valry.app.data.remote.GuestDataMigrationChoice
import com.valry.app.data.remote.GuestLocalDataSummary
import com.valry.app.data.repository.AuthError
import com.valry.app.data.repository.AuthMode
import com.valry.app.data.repository.AuthOperationResult
import com.valry.app.data.repository.AuthRepository
import com.valry.app.data.repository.AuthStage
import com.valry.app.data.repository.PlanningRepository
import com.valry.app.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

@Immutable
data class AuthScreenUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val isLoading: Boolean = false,
    val error: AuthError? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val cloudSyncManager: CloudSyncManager,
    private val walletRepository: WalletRepository,
    private val planningRepository: PlanningRepository,
) : ViewModel() {

    val authStage: StateFlow<AuthStage> = authRepository.authStage
    val syncUiState: StateFlow<CloudSyncUiState> = cloudSyncManager.syncUiState
    val guestDataSummary: StateFlow<GuestLocalDataSummary> = authRepository.guestLocalDataSummary

    private val authMode = MutableStateFlow(AuthMode.LOGIN)
    private val isLoading = MutableStateFlow(false)
    private val authError = MutableStateFlow<AuthError?>(null)

    val authUiState: StateFlow<AuthScreenUiState> = combine(
        authMode,
        isLoading,
        authError,
    ) { mode, loading, error ->
        AuthScreenUiState(
            mode = mode,
            isLoading = loading,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthScreenUiState(),
    )

    fun switchMode(nextMode: AuthMode) {
        if (isLoading.value) return
        authMode.value = nextMode
        authError.value = null
    }

    fun clearError() {
        authError.value = null
    }

    fun setBusy(busy: Boolean) {
        isLoading.value = busy
        if (busy) {
            authError.value = null
        }
    }

    fun onGoogleSignInCancelled() {
        isLoading.value = false
    }

    fun onGoogleSignInFailed(message: String) {
        isLoading.value = false
        authError.value = AuthError.Generic(message)
    }

    fun submitGoogleCredential(
        credential: GoogleSignInCredentialResult,
        preferencesController: ValryPreferencesController,
        modeOverride: AuthMode? = null,
        migrationChoice: GuestDataMigrationChoice = GuestDataMigrationChoice.CARRY_OVER_LOCAL_DATA,
        onSuccess: ((AuthOperationResult.Success) -> Unit)? = null,
    ) {
        val currentMode = modeOverride ?: authMode.value
        val localDisplayName = preferencesController.preferences.displayName
        viewModelScope.launch {
            isLoading.value = true
            authError.value = null
            when (
                val result = authRepository.authenticateWithGoogle(
                    credential = credential,
                    mode = currentMode,
                    migrationChoice = migrationChoice,
                    currentLocalDisplayName = localDisplayName,
                )
            ) {
                is AuthOperationResult.Success -> {
                    preferencesController.onUpdateAccountIdentity(
                        result.profile.email,
                        result.profile.photoUrl,
                        result.profile.googleDefaultNickname,
                        result.profile.displayName,
                    )
                    isLoading.value = false
                    onSuccess?.invoke(result)
                }
                is AuthOperationResult.Failure -> {
                    isLoading.value = false
                    authError.value = result.error
                }
            }
        }
    }

    fun startGuestSession(
        optionalNickname: String,
        preferencesController: ValryPreferencesController,
    ) {
        if (isLoading.value) return
        viewModelScope.launch {
            isLoading.value = true
            authError.value = null
            walletRepository.ensureSeeded()
            val cleaned = optionalNickname.trim().take(40)
            if (cleaned.isNotEmpty()) {
                preferencesController.onUpdateDisplayName(cleaned)
            }
            authRepository.startOrContinueLocalGuest()
            isLoading.value = false
        }
    }

    fun completeOnboarding(
        displayName: String,
        walletInitialBalances: Map<Long, Long>,
        monthlyBudgetLimit: Long?,
        preferencesController: ValryPreferencesController,
    ) {
        viewModelScope.launch {
            isLoading.value = true
            walletRepository.ensureSeeded()
            walletRepository.updateWalletInitialBalances(walletInitialBalances)
            if (monthlyBudgetLimit != null && monthlyBudgetLimit > 0L) {
                planningRepository.upsertBudget(
                    yearMonth = YearMonth.now(),
                    categoryId = null,
                    limitAmount = monthlyBudgetLimit,
                )
            }
            val stage = authRepository.authStage.value
            val fallbackNick = (stage as? AuthStage.Onboarding)?.profile?.googleDefaultNickname.orEmpty()
            val cleanedName = displayName.trim().take(40).ifBlank { fallbackNick }
            preferencesController.onUpdateDisplayName(cleanedName)
            authRepository.markOnboardingCompleted(cleanedName)
            isLoading.value = false
        }
    }

    fun updateProfileDisplayName(
        newDisplayName: String,
        preferencesController: ValryPreferencesController,
    ) {
        viewModelScope.launch {
            val stage = authRepository.authStage.value
            val profile = (stage as? AuthStage.Authenticated)?.profile
            val cleaned = newDisplayName.trim().take(40).ifBlank {
                profile?.googleDefaultNickname.orEmpty()
            }
            preferencesController.onUpdateDisplayName(cleaned)
            if (profile != null) {
                authRepository.updateDisplayName(cleaned)
            }
        }
    }

    fun continueLocalOffline() {
        viewModelScope.launch {
            authError.value = null
            walletRepository.ensureSeeded()
            authRepository.startOrContinueLocalGuest()
        }
    }

    fun openAuthFromGuestMode() {
        viewModelScope.launch {
            authMode.value = AuthMode.LOGIN
            authError.value = null
            authRepository.openAuthScreenFromGuestMode()
        }
    }

    fun signOut(
        activity: Activity?,
        preferencesController: ValryPreferencesController,
    ) {
        viewModelScope.launch {
            isLoading.value = true
            if (activity != null) {
                GoogleSignInHelper.signOutClients(activity)
            }
            authRepository.signOut()
            preferencesController.onClearAccountIdentity()
            authMode.value = AuthMode.LOGIN
            authError.value = null
            isLoading.value = false
        }
    }
}
