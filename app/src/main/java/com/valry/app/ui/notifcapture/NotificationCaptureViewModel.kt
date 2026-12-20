package com.valry.app.ui.notifcapture

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.notifcapture.DraftNotificationNotifier
import com.valry.app.core.notifcapture.NotificationListenerHelper
import com.valry.app.data.local.NotificationCapturePreferences
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.DraftApprovalResult
import com.valry.app.data.repository.IngestResult
import com.valry.app.data.repository.NotificationDraftRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.NotificationCaptureSettings
import com.valry.app.domain.notifcapture.PaymentAppCatalog
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.domain.notifcapture.TransferPairDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class NotificationCaptureUiState(
    val settings: NotificationCaptureSettings = NotificationCaptureSettings(),
    val isSystemAccessGranted: Boolean = false,
    val pendingDrafts: List<DetectedTransactionDraft> = emptyList(),
    val transferPairs: List<TransferPairCandidate> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val walletSummaries: List<WalletSummary> = emptyList(),
    val categories: List<Category> = emptyList(),
)

@HiltViewModel
class NotificationCaptureViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferences: NotificationCapturePreferences,
    private val draftRepository: NotificationDraftRepository,
    walletRepository: WalletRepository,
    categoryRepository: CategoryRepository,
) : ViewModel() {

    private val systemAccessGranted = MutableStateFlow(
        NotificationListenerHelper.isNotificationListenerGranted(appContext),
    )

    val uiState: StateFlow<NotificationCaptureUiState> = combine(
        preferences.settingsFlow,
        systemAccessGranted,
        draftRepository.observePendingDrafts(),
        walletRepository.observeActiveWallets(),
        walletRepository.observeWalletSummaries(),
        categoryRepository.observeActiveCategories(),
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val settings = args[0] as NotificationCaptureSettings
        val accessGranted = args[1] as Boolean
        @Suppress("UNCHECKED_CAST")
        val drafts = args[2] as List<DetectedTransactionDraft>
        @Suppress("UNCHECKED_CAST")
        val wallets = args[3] as List<Wallet>
        @Suppress("UNCHECKED_CAST")
        val summaries = args[4] as List<WalletSummary>
        @Suppress("UNCHECKED_CAST")
        val categories = args[5] as List<Category>

        NotificationCaptureUiState(
            settings = settings,
            isSystemAccessGranted = accessGranted,
            pendingDrafts = drafts,
            transferPairs = TransferPairDetector.detectTransferPairs(drafts),
            wallets = wallets,
            walletSummaries = summaries,
            categories = categories,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NotificationCaptureUiState(
            settings = preferences.read(),
            isSystemAccessGranted = systemAccessGranted.value,
        ),
    )

    fun refreshSystemAccess() {
        systemAccessGranted.value = NotificationListenerHelper.isNotificationListenerGranted(appContext)
    }

    fun acceptDisclosureAndEnable() {
        preferences.setDisclosureAccepted(true)
        preferences.setMasterEnabled(true)
    }

    fun setMasterEnabled(enabled: Boolean) {
        if (enabled && !preferences.read().disclosureAccepted) {
            return
        }
        preferences.setMasterEnabled(enabled)
    }

    fun toggleApp(appKey: String, enabled: Boolean) {
        val wallets = uiState.value.wallets
        val app = PaymentAppCatalog.findByKey(appKey)
        val smartDefaultWalletId = if (enabled && app != null) {
            wallets.firstOrNull { it.name.contains(app.defaultWalletHint, ignoreCase = true) }?.id
                ?: wallets.firstOrNull()?.id
        } else {
            null
        }
        preferences.setAppEnabled(appKey, enabled, smartDefaultWalletId)
    }

    fun setAppWallet(appKey: String, walletId: Long?) {
        preferences.setAppWallet(appKey, walletId)
    }

    fun setAppAutoSave(appKey: String, autoSave: Boolean) {
        preferences.setAppAutoSave(appKey, autoSave)
    }

    fun approveDraft(
        draft: DetectedTransactionDraft,
        onResult: (DraftApprovalResult) -> Unit,
    ) {
        viewModelScope.launch {
            val result = draftRepository.approveDraft(draft.id)
            if (result is DraftApprovalResult.Saved || result is DraftApprovalResult.NotFound) {
                DraftNotificationNotifier.cancelDraftNotification(appContext, draft.id)
            }
            onResult(result)
        }
    }

    fun dismissDraft(draftId: Long) {
        viewModelScope.launch {
            draftRepository.dismissDraft(draftId)
            DraftNotificationNotifier.cancelDraftNotification(appContext, draftId)
        }
    }

    fun dismissAllDrafts() {
        val ids = uiState.value.pendingDrafts.map { it.id }
        viewModelScope.launch {
            draftRepository.dismissAllPending()
            ids.forEach { DraftNotificationNotifier.cancelDraftNotification(appContext, it) }
        }
    }

    fun mergeTransferPair(
        pair: TransferPairCandidate,
        onResult: (DraftApprovalResult) -> Unit,
    ) {
        viewModelScope.launch {
            val result = draftRepository.mergeTransferPair(
                outflowDraftId = pair.outflowDraft.id,
                inflowDraftId = pair.inflowDraft.id,
            )
            if (result is DraftApprovalResult.Saved) {
                DraftNotificationNotifier.cancelDraftNotification(appContext, pair.outflowDraft.id)
                DraftNotificationNotifier.cancelDraftNotification(appContext, pair.inflowDraft.id)
            }
            onResult(result)
        }
    }

    fun markTransferPairMerged(outflowId: Long, inflowId: Long) {
        viewModelScope.launch {
            draftRepository.markTransferPairMerged(outflowId, inflowId)
            DraftNotificationNotifier.cancelDraftNotification(appContext, outflowId)
            DraftNotificationNotifier.cancelDraftNotification(appContext, inflowId)
        }
    }

    suspend fun getDraftById(draftId: Long): DetectedTransactionDraft? =
        draftRepository.getDraftById(draftId)

    fun runSimulationSingle(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val result = draftRepository.ingestNotification(
                packageName = "com.gojek.gopay",
                title = "Pembayaran Berhasil",
                text = "Pembayaran QRIS di Kopi Kenangan sebesar Rp35.000 berhasil",
                postedAtMillis = now,
                isSimulation = true,
            )
            if (result is IngestResult.QueuedDraft) {
                val posted = DraftNotificationNotifier.showDetectedDraftNotification(
                    context = appContext,
                    draft = result.draft,
                    transferPair = result.transferPair,
                )
                onResult(posted)
            } else {
                onResult(false)
            }
        }
    }

    fun runSimulationTransferPair(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val outResult = draftRepository.ingestNotification(
                packageName = "com.bca.mybca.omni.android",
                title = "Transfer Berhasil",
                text = "Top up GoPay sebesar Rp100.000 berhasil",
                postedAtMillis = now,
                isSimulation = true,
            )
            val inResult = draftRepository.ingestNotification(
                packageName = "com.gojek.gopay",
                title = "Top up berhasil",
                text = "Top up Rp100.000 berhasil masuk ke saldo GoPay",
                postedAtMillis = now + 2_000L,
                isSimulation = true,
            )
            val posted = when (inResult) {
                is IngestResult.QueuedDraft -> DraftNotificationNotifier.showDetectedDraftNotification(
                    context = appContext,
                    draft = inResult.draft,
                    transferPair = inResult.transferPair,
                )
                else -> outResult is IngestResult.QueuedDraft
            }
            onResult(posted)
        }
    }
}
