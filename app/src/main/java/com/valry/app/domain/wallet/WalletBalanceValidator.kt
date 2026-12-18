package com.valry.app.domain.wallet

import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.WalletSummary

enum class BalanceRejectionReason {
    TRANSACTION_OUTFLOW,
    SOURCE_WALLET_REVERSAL,
    TRANSFER_OUTFLOW,
    BILL_PAYMENT_OUTFLOW,
    INITIAL_BALANCE_TOO_LOW,
}

sealed interface WalletBalanceCheck {
    data object Valid : WalletBalanceCheck

    data class InsufficientBalance(
        val walletName: String,
        val availableBalance: Long,
        val requiredAmount: Long,
        val shortfall: Long,
        val reason: BalanceRejectionReason = BalanceRejectionReason.TRANSACTION_OUTFLOW,
    ) : WalletBalanceCheck
}

enum class WalletCloseDecision {
    OFFER_TRANSFER_OR_ARCHIVE,
    ARCHIVE_DIRECT,
    DELETE_EMPTY_UNUSED,
}

data class WalletClosePlan(
    val decision: WalletCloseDecision,
    val transferableBalance: Long,
    val destinationWallets: List<WalletSummary>,
    val defaultDestinationWalletId: Long?,
)

object WalletBalanceValidator {

    fun validateTransactionUpsert(
        walletSummaries: List<WalletSummary>,
        targetWalletId: Long?,
        newAmount: Long,
        newType: TransactionType,
        editingTransaction: Transaction? = null,
    ): WalletBalanceCheck {
        if (newAmount <= 0L) return WalletBalanceCheck.Valid

        val targetSummary = targetWalletId?.let { id ->
            walletSummaries.firstOrNull { it.wallet.id == id }
        }
        val oldWalletId = editingTransaction?.wallet?.id

        if (editingTransaction != null && oldWalletId != null && oldWalletId == targetWalletId && targetSummary != null) {
            val oldDelta = signedDelta(editingTransaction.amount, editingTransaction.type)
            val newDelta = signedDelta(newAmount, newType)
            val netDelta = newDelta - oldDelta
            val effectiveAvailable = (targetSummary.currentBalance - oldDelta).coerceAtLeast(0L)
            val projectedBalance = targetSummary.currentBalance + netDelta
            if (netDelta < 0L && projectedBalance < 0L) {
                return WalletBalanceCheck.InsufficientBalance(
                    walletName = targetSummary.wallet.name,
                    availableBalance = effectiveAvailable,
                    requiredAmount = if (newType == TransactionType.EXPENSE) newAmount else -netDelta,
                    shortfall = -projectedBalance,
                    reason = BalanceRejectionReason.TRANSACTION_OUTFLOW,
                )
            }
            return WalletBalanceCheck.Valid
        }

        if (editingTransaction != null && oldWalletId != null) {
            val oldSummary = walletSummaries.firstOrNull { it.wallet.id == oldWalletId }
            val oldDelta = signedDelta(editingTransaction.amount, editingTransaction.type)
            if (oldSummary != null && -oldDelta < 0L) {
                val projectedOld = oldSummary.currentBalance - oldDelta
                if (projectedOld < 0L) {
                    return WalletBalanceCheck.InsufficientBalance(
                        walletName = oldSummary.wallet.name,
                        availableBalance = oldSummary.currentBalance.coerceAtLeast(0L),
                        requiredAmount = editingTransaction.amount,
                        shortfall = -projectedOld,
                        reason = BalanceRejectionReason.SOURCE_WALLET_REVERSAL,
                    )
                }
            }
        }

        if (targetSummary != null) {
            val newDelta = signedDelta(newAmount, newType)
            if (newDelta < 0L) {
                val projectedTarget = targetSummary.currentBalance + newDelta
                if (projectedTarget < 0L) {
                    return WalletBalanceCheck.InsufficientBalance(
                        walletName = targetSummary.wallet.name,
                        availableBalance = targetSummary.currentBalance.coerceAtLeast(0L),
                        requiredAmount = newAmount,
                        shortfall = -projectedTarget,
                        reason = BalanceRejectionReason.TRANSACTION_OUTFLOW,
                    )
                }
            }
        }

        return WalletBalanceCheck.Valid
    }

    fun validateExpense(
        walletSummary: WalletSummary?,
        amount: Long,
        reason: BalanceRejectionReason = BalanceRejectionReason.TRANSACTION_OUTFLOW,
    ): WalletBalanceCheck {
        if (walletSummary == null || amount <= 0L) return WalletBalanceCheck.Valid
        val projected = walletSummary.currentBalance - amount
        return if (projected < 0L) {
            WalletBalanceCheck.InsufficientBalance(
                walletName = walletSummary.wallet.name,
                availableBalance = walletSummary.currentBalance.coerceAtLeast(0L),
                requiredAmount = amount,
                shortfall = -projected,
                reason = reason,
            )
        } else {
            WalletBalanceCheck.Valid
        }
    }

    fun validateTransfer(
        fromWalletSummary: WalletSummary?,
        toWalletId: Long?,
        amount: Long,
    ): WalletBalanceCheck {
        if (fromWalletSummary == null || toWalletId == null || fromWalletSummary.wallet.id == toWalletId || amount <= 0L) {
            return WalletBalanceCheck.Valid
        }
        return validateExpense(
            walletSummary = fromWalletSummary,
            amount = amount,
            reason = BalanceRejectionReason.TRANSFER_OUTFLOW,
        )
    }

    fun minAllowedInitialBalance(summary: WalletSummary): Long =
        (summary.totalExpense - summary.totalIncome).coerceAtLeast(0L)

    fun validateInitialBalanceUpdate(
        summary: WalletSummary?,
        newInitialBalance: Long,
    ): WalletBalanceCheck {
        if (summary == null) return WalletBalanceCheck.Valid
        if (newInitialBalance >= summary.wallet.initialBalance) {
            return WalletBalanceCheck.Valid
        }
        val projected = newInitialBalance + summary.totalIncome - summary.totalExpense
        return if (projected < 0L) {
            val minAllowed = minAllowedInitialBalance(summary)
            WalletBalanceCheck.InsufficientBalance(
                walletName = summary.wallet.name,
                availableBalance = summary.currentBalance.coerceAtLeast(0L),
                requiredAmount = minAllowed,
                shortfall = -projected,
                reason = BalanceRejectionReason.INITIAL_BALANCE_TOO_LOW,
            )
        } else {
            WalletBalanceCheck.Valid
        }
    }

    fun buildClosePlan(
        targetSummary: WalletSummary,
        allActiveSummaries: List<WalletSummary>,
    ): WalletClosePlan {
        val destinations = allActiveSummaries.filter { it.wallet.id != targetSummary.wallet.id }
        return when {
            targetSummary.currentBalance > 0L && destinations.isNotEmpty() -> WalletClosePlan(
                decision = WalletCloseDecision.OFFER_TRANSFER_OR_ARCHIVE,
                transferableBalance = targetSummary.currentBalance,
                destinationWallets = destinations,
                defaultDestinationWalletId = destinations.first().wallet.id,
            )
            targetSummary.currentBalance == 0L &&
                targetSummary.transactionCount == 0 &&
                targetSummary.wallet.initialBalance == 0L -> WalletClosePlan(
                decision = WalletCloseDecision.DELETE_EMPTY_UNUSED,
                transferableBalance = 0L,
                destinationWallets = destinations,
                defaultDestinationWalletId = null,
            )
            else -> WalletClosePlan(
                decision = WalletCloseDecision.ARCHIVE_DIRECT,
                transferableBalance = 0L,
                destinationWallets = destinations,
                defaultDestinationWalletId = null,
            )
        }
    }

    private fun signedDelta(amount: Long, type: TransactionType): Long =
        if (type == TransactionType.INCOME) amount else -amount
}
