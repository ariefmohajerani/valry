package com.valry.app.ui.wallet

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.data.local.TransferFeePreferences
import com.valry.app.data.repository.DeleteWalletResult
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.SavedTransferFeePreference
import com.valry.app.domain.wallet.TransferAdminFeeResolver
import com.valry.app.domain.wallet.TransferFeeMode
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class WalletUiState(
    val walletSummaries: List<WalletSummary> = emptyList(),
    val archivedWallets: List<Wallet> = emptyList(),
    val archivedWalletSummaries: List<WalletSummary> = emptyList(),
    val savedTransferFees: Map<String, SavedTransferFeePreference> = emptyMap(),
    val totalBalance: Long = 0L,
    val expandedWalletId: Long? = null,
    val isLoading: Boolean = true,
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val transferFeePreferences: TransferFeePreferences,
) : ViewModel() {

    private val expandedWalletId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            walletRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<WalletUiState> = combine(
        walletRepository.observeWalletSummaries(),
        walletRepository.observeArchivedWalletSummaries(),
        expandedWalletId,
        transferFeePreferences.observeAll(),
    ) { summaries, archivedSummaries, expandedId, savedFees ->
        val total = summaries.sumOf { it.currentBalance }
        WalletUiState(
            walletSummaries = summaries,
            archivedWallets = archivedSummaries.map { it.wallet },
            archivedWalletSummaries = archivedSummaries,
            savedTransferFees = savedFees,
            totalBalance = total,
            expandedWalletId = expandedId,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WalletUiState(),
    )

    fun toggleExpanded(walletId: Long) {
        expandedWalletId.value = if (expandedWalletId.value == walletId) null else walletId
    }

    fun moveWallet(index: Int, delta: Int) {
        val current = uiState.value.walletSummaries.map { it.wallet }.toMutableList()
        val targetIndex = index + delta
        if (index !in current.indices || targetIndex !in current.indices) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        viewModelScope.launch {
            walletRepository.reorderWallets(current)
        }
    }

    fun saveWallet(
        editingWallet: Wallet?,
        name: String,
        iconKey: String,
        colorKey: String,
        initialBalance: Long,
        onSaved: () -> Unit,
        onRejected: (WalletBalanceCheck.InsufficientBalance) -> Unit = {},
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (editingWallet == null) {
                walletRepository.createWallet(
                    name = trimmed,
                    iconKey = iconKey,
                    colorKey = colorKey,
                    initialBalance = initialBalance,
                )
            } else {
                val summary = walletRepository.observeWalletSummaries()
                    .first()
                    .firstOrNull { it.wallet.id == editingWallet.id }
                val check = WalletBalanceValidator.validateInitialBalanceUpdate(
                    summary = summary,
                    newInitialBalance = initialBalance,
                )
                if (check is WalletBalanceCheck.InsufficientBalance) {
                    onRejected(check)
                    return@launch
                }
                walletRepository.updateWallet(
                    editingWallet.copy(
                        name = trimmed,
                        iconKey = iconKey,
                        colorKey = colorKey,
                        initialBalance = initialBalance,
                    ),
                )
            }
            onSaved()
        }
    }

    fun deleteOrArchiveWallet(
        wallet: Wallet,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
        forceArchive: Boolean = false,
        onCompleted: () -> Unit = {},
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val displayName = wallet.localizedName(language)
            val msg = when (walletRepository.deleteOrArchiveWallet(wallet.id, forceArchive = forceArchive)) {
                is DeleteWalletResult.Deleted -> language.pick(
                    "Dompet \"$displayName\" dihapus",
                    "Wallet \"$displayName\" deleted",
                )
                is DeleteWalletResult.Archived -> language.pick(
                    "Dompet \"$displayName\" diarsipkan agar riwayat transaksi aman",
                    "Wallet \"$displayName\" archived to keep transaction history safe",
                )
            }
            if (expandedWalletId.value == wallet.id) {
                expandedWalletId.value = null
            }
            onCompleted()
            onMessage(msg)
        }
    }

    fun transferAndArchiveWallet(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
        language: ValryLanguage,
        hideBalance: Boolean,
        onSuccess: () -> Unit,
        onRejected: (WalletBalanceCheck.InsufficientBalance) -> Unit = {},
        onMessage: (String) -> Unit,
    ) {
        if (amount <= 0L || fromWallet.id == toWallet.id) return
        viewModelScope.launch {
            val summaries = walletRepository.observeWalletSummaries().first()
            val fromSummary = summaries.firstOrNull { it.wallet.id == fromWallet.id }
            val check = WalletBalanceValidator.validateTransfer(
                fromWalletSummary = fromSummary,
                toWalletId = toWallet.id,
                amount = amount,
            )
            if (check is WalletBalanceCheck.InsufficientBalance) {
                onRejected(check)
                return@launch
            }
            walletRepository.transferAndArchiveWallet(
                fromWallet = fromWallet,
                toWallet = toWallet,
                amount = amount,
                note = note,
                epochDay = epochDay,
            )
            if (expandedWalletId.value == fromWallet.id) {
                expandedWalletId.value = null
            }
            val amountText = if (hideBalance) "Rp \u2022\u2022\u2022\u2022\u2022\u2022" else CurrencyFormatter.formatRupiah(amount)
            val fromName = fromWallet.localizedName(language)
            val toName = toWallet.localizedName(language)
            onSuccess()
            onMessage(
                language.pick(
                    "Saldo $amountText dipindahkan ke $toName & dompet \"$fromName\" diarsipkan",
                    "Moved $amountText to $toName & archived \"$fromName\"",
                ),
            )
        }
    }

    fun restoreWallet(
        wallet: Wallet,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            walletRepository.restoreWallet(wallet.id)
            val displayName = wallet.localizedName(language)
            onMessage(
                language.pick(
                    "Dompet \"$displayName\" dipulihkan",
                    "Wallet \"$displayName\" restored",
                ),
            )
        }
    }

    fun transferBetweenWallets(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
        adminFee: Long = 0L,
        feeMode: TransferFeeMode = TransferFeeMode.ADD_TO_OUTFLOW,
        rememberFeePreference: Boolean = false,
        onSuccess: () -> Unit,
        onRejected: (WalletBalanceCheck.InsufficientBalance) -> Unit = {},
    ) {
        val breakdown = TransferAdminFeeResolver.calculateBreakdown(amount, adminFee, feeMode)
        if (!breakdown.isValid || fromWallet.id == toWallet.id) return
        viewModelScope.launch {
            val summaries = walletRepository.observeWalletSummaries().first()
            val fromSummary = summaries.firstOrNull { it.wallet.id == fromWallet.id }
            val check = WalletBalanceValidator.validateTransfer(
                fromWalletSummary = fromSummary,
                toWalletId = toWallet.id,
                amount = breakdown.outflowAmount,
            )
            if (check is WalletBalanceCheck.InsufficientBalance) {
                onRejected(check)
                return@launch
            }
            val formattedNote = TransferAdminFeeResolver.formatTransferNote(note, breakdown.adminFee)
            walletRepository.transferBetweenWallets(
                fromWallet = fromWallet,
                toWallet = toWallet,
                amount = breakdown.outflowAmount,
                inflowAmount = breakdown.inflowAmount,
                note = formattedNote,
                epochDay = epochDay,
            )
            if (rememberFeePreference) {
                val builtIn = TransferAdminFeeResolver.suggestBuiltIn(fromWallet, toWallet)
                if (breakdown.adminFee == builtIn.fee && feeMode == builtIn.mode) {
                    transferFeePreferences.clearPreference(fromWallet.id, toWallet.id)
                } else {
                    transferFeePreferences.savePreference(
                        fromWalletId = fromWallet.id,
                        toWalletId = toWallet.id,
                        fee = breakdown.adminFee,
                        mode = feeMode,
                    )
                }
            }
            onSuccess()
        }
    }
}
