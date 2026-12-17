package com.valry.app.ui.wallet

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.data.repository.DeleteWalletResult
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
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
    val totalBalance: Long = 0L,
    val expandedWalletId: Long? = null,
    val isLoading: Boolean = true,
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val expandedWalletId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            walletRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<WalletUiState> = combine(
        walletRepository.observeWalletSummaries(),
        walletRepository.observeAllWallets(),
        expandedWalletId,
    ) { summaries, allWallets, expandedId ->
        val total = summaries.sumOf { it.currentBalance }
        val archived = allWallets.filter { it.isArchived }
        WalletUiState(
            walletSummaries = summaries,
            archivedWallets = archived,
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
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val msg = when (walletRepository.deleteOrArchiveWallet(wallet.id)) {
                is DeleteWalletResult.Deleted -> "Dompet \"${wallet.name}\" dihapus"
                is DeleteWalletResult.Archived -> "Dompet \"${wallet.name}\" diarsipkan agar riwayat transaksi aman"
            }
            if (expandedWalletId.value == wallet.id) {
                expandedWalletId.value = null
            }
            onMessage(msg)
        }
    }

    fun restoreWallet(
        wallet: Wallet,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            walletRepository.restoreWallet(wallet.id)
            onMessage("Dompet \"${wallet.name}\" dipulihkan")
        }
    }

    fun transferBetweenWallets(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
        onSuccess: () -> Unit,
        onRejected: (WalletBalanceCheck.InsufficientBalance) -> Unit = {},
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
            walletRepository.transferBetweenWallets(
                fromWallet = fromWallet,
                toWallet = toWallet,
                amount = amount,
                note = note,
                epochDay = epochDay,
            )
            onSuccess()
        }
    }
}
