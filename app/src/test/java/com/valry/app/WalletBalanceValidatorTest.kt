package com.valry.app

import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.BalanceRejectionReason
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import com.valry.app.domain.wallet.WalletCloseDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletBalanceValidatorTest {

    private val cashWallet = Wallet(
        id = 1L,
        name = "Tunai",
        iconKey = "wallet",
        colorKey = "indigo",
        initialBalance = 200_000L,
    )
    private val bankWallet = Wallet(
        id = 2L,
        name = "Bank",
        iconKey = "bank",
        colorKey = "cobalt",
        initialBalance = 500_000L,
    )

    private val cashSummary = WalletSummary(
        wallet = cashWallet,
        totalIncome = 100_000L,
        totalExpense = 150_000L,
        currentBalance = 150_000L,
        transactionCount = 3,
    )
    private val bankSummary = WalletSummary(
        wallet = bankWallet,
        totalIncome = 0L,
        totalExpense = 100_000L,
        currentBalance = 400_000L,
        transactionCount = 1,
    )
    private val summaries = listOf(cashSummary, bankSummary)

    private val expenseCategory = Category(
        id = 10L,
        name = "Makan & Minum",
        type = TransactionType.EXPENSE,
        iconKey = "restaurant",
        colorKey = "amber",
    )
    private val incomeCategory = Category(
        id = 11L,
        name = "Gaji",
        type = TransactionType.INCOME,
        iconKey = "payments",
        colorKey = "jade",
    )

    @Test
    fun newExpenseExceedingBalance_returnsInsufficientBalanceWithShortfall() {
        val result = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = cashWallet.id,
            newAmount = 200_000L,
            newType = TransactionType.EXPENSE,
        )

        assertTrue(result is WalletBalanceCheck.InsufficientBalance)
        val err = result as WalletBalanceCheck.InsufficientBalance
        assertEquals("Tunai", err.walletName)
        assertEquals(150_000L, err.availableBalance)
        assertEquals(200_000L, err.requiredAmount)
        assertEquals(50_000L, err.shortfall)
        assertEquals(BalanceRejectionReason.TRANSACTION_OUTFLOW, err.reason)
    }

    @Test
    fun newExpenseEqualToBalance_andIncomeOnLowWallet_areValid() {
        val exactExpense = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = cashWallet.id,
            newAmount = 150_000L,
            newType = TransactionType.EXPENSE,
        )
        assertEquals(WalletBalanceCheck.Valid, exactExpense)

        val largeIncome = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = cashWallet.id,
            newAmount = 5_000_000L,
            newType = TransactionType.INCOME,
        )
        assertEquals(WalletBalanceCheck.Valid, largeIncome)
    }

    @Test
    fun editExistingExpenseSameWallet_creditsOriginalAmountFirst() {
        val existingExpense = Transaction(
            id = 50L,
            amount = 100_000L,
            type = TransactionType.EXPENSE,
            category = expenseCategory,
            wallet = cashWallet,
            note = "Makan",
            epochDay = 20_000L,
            createdAtMillis = 1L,
        )

        val allowedEdit = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = cashWallet.id,
            newAmount = 250_000L,
            newType = TransactionType.EXPENSE,
            editingTransaction = existingExpense,
        )
        assertEquals(WalletBalanceCheck.Valid, allowedEdit)

        val rejectedEdit = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = cashWallet.id,
            newAmount = 275_000L,
            newType = TransactionType.EXPENSE,
            editingTransaction = existingExpense,
        )
        assertTrue(rejectedEdit is WalletBalanceCheck.InsufficientBalance)
        val err = rejectedEdit as WalletBalanceCheck.InsufficientBalance
        assertEquals(250_000L, err.availableBalance)
        assertEquals(25_000L, err.shortfall)
    }

    @Test
    fun movingIncomeToAnotherWallet_thatTurnsOldWalletNegative_isRejected() {
        val oldIncome = Transaction(
            id = 51L,
            amount = 200_000L,
            type = TransactionType.INCOME,
            category = incomeCategory,
            wallet = cashWallet,
            note = "Bonus",
            epochDay = 20_000L,
            createdAtMillis = 2L,
        )

        val check = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = bankWallet.id,
            newAmount = 200_000L,
            newType = TransactionType.INCOME,
            editingTransaction = oldIncome,
        )

        assertTrue(check is WalletBalanceCheck.InsufficientBalance)
        val err = check as WalletBalanceCheck.InsufficientBalance
        assertEquals("Tunai", err.walletName)
        assertEquals(50_000L, err.shortfall)
        assertEquals(BalanceRejectionReason.SOURCE_WALLET_REVERSAL, err.reason)
    }

    @Test
    fun transferAndInitialBalanceLowering_enforceNonNegativeFloor() {
        val overTransfer = WalletBalanceValidator.validateTransfer(
            fromWalletSummary = cashSummary,
            toWalletId = bankWallet.id,
            amount = 175_000L,
        )
        assertTrue(overTransfer is WalletBalanceCheck.InsufficientBalance)
        val transferErr = overTransfer as WalletBalanceCheck.InsufficientBalance
        assertEquals(25_000L, transferErr.shortfall)
        assertEquals(BalanceRejectionReason.TRANSFER_OUTFLOW, transferErr.reason)

        assertEquals(50_000L, WalletBalanceValidator.minAllowedInitialBalance(cashSummary))
        val badInitialEdit = WalletBalanceValidator.validateInitialBalanceUpdate(
            summary = cashSummary,
            newInitialBalance = 20_000L,
        )
        assertTrue(badInitialEdit is WalletBalanceCheck.InsufficientBalance)
        assertEquals(BalanceRejectionReason.INITIAL_BALANCE_TOO_LOW, (badInitialEdit as WalletBalanceCheck.InsufficientBalance).reason)

        val legacyNegative = WalletSummary(
            wallet = cashWallet.copy(initialBalance = 0L),
            totalIncome = 0L,
            totalExpense = 250_000L,
            currentBalance = -250_000L,
            transactionCount = 2,
        )
        assertEquals(
            WalletBalanceCheck.Valid,
            WalletBalanceValidator.validateInitialBalanceUpdate(legacyNegative, newInitialBalance = 100_000L),
        )
    }

    @Test
    fun buildClosePlan_handlesTransferableZeroHistoryAndUnusedEmptyWallets() {
        val positivePlan = WalletBalanceValidator.buildClosePlan(
            targetSummary = cashSummary,
            allActiveSummaries = listOf(cashSummary, bankSummary),
        )
        assertEquals(WalletCloseDecision.OFFER_TRANSFER_OR_ARCHIVE, positivePlan.decision)
        assertEquals(150_000L, positivePlan.transferableBalance)
        assertEquals(listOf(bankSummary), positivePlan.destinationWallets)
        assertEquals(bankWallet.id, positivePlan.defaultDestinationWalletId)

        val zeroWithHistorySummary = WalletSummary(
            wallet = cashWallet.copy(initialBalance = 0L),
            totalIncome = 100_000L,
            totalExpense = 100_000L,
            currentBalance = 0L,
            transactionCount = 2,
        )
        val archiveHistoryPlan = WalletBalanceValidator.buildClosePlan(
            targetSummary = zeroWithHistorySummary,
            allActiveSummaries = listOf(zeroWithHistorySummary, bankSummary),
        )
        assertEquals(WalletCloseDecision.ARCHIVE_DIRECT, archiveHistoryPlan.decision)
        assertEquals(0L, archiveHistoryPlan.transferableBalance)
        assertNull(archiveHistoryPlan.defaultDestinationWalletId)

        val legacyNegativeSummary = WalletSummary(
            wallet = cashWallet.copy(initialBalance = 0L),
            totalIncome = 0L,
            totalExpense = 187_000L,
            currentBalance = -187_000L,
            transactionCount = 3,
        )
        val negativeArchivePlan = WalletBalanceValidator.buildClosePlan(
            targetSummary = legacyNegativeSummary,
            allActiveSummaries = listOf(legacyNegativeSummary, bankSummary),
        )
        assertEquals(WalletCloseDecision.ARCHIVE_DIRECT, negativeArchivePlan.decision)
        assertEquals(0L, negativeArchivePlan.transferableBalance)

        val unusedEmptyWallet = Wallet(id = 3L, name = "Dompet Baru", iconKey = "wallet", colorKey = "slate", initialBalance = 0L)
        val unusedEmptySummary = WalletSummary(
            wallet = unusedEmptyWallet,
            totalIncome = 0L,
            totalExpense = 0L,
            currentBalance = 0L,
            transactionCount = 0,
        )
        val deleteUnusedPlan = WalletBalanceValidator.buildClosePlan(
            targetSummary = unusedEmptySummary,
            allActiveSummaries = listOf(unusedEmptySummary, bankSummary),
        )
        assertEquals(WalletCloseDecision.DELETE_EMPTY_UNUSED, deleteUnusedPlan.decision)
        assertEquals(0L, deleteUnusedPlan.transferableBalance)
        assertNull(deleteUnusedPlan.defaultDestinationWalletId)
    }
}
