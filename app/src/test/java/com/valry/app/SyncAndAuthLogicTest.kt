package com.valry.app

import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.dao.itemsToUpdateAfterIgnore
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.ui.settings.MeSnapshotCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SyncAndAuthLogicTest {

    @Test
    fun syncIdGenerator_producesOrderedSafeIdsAboveSeedRange() {
        val older = SyncIdGenerator.nextId(nowMillis = 1_700_000_000_000L, random12Bit = 4095)
        val newer = SyncIdGenerator.nextId(nowMillis = 1_700_000_000_001L, random12Bit = 0)

        assertTrue(older > SyncIdGenerator.SEED_MAX_ID)
        assertTrue(newer <= SyncIdGenerator.MAX_SAFE_ID)
        assertTrue(newer > older)

        val batch = (0 until 100).map { idx ->
            SyncIdGenerator.nextId(nowMillis = 1_765_900_000_000L + idx, random12Bit = idx)
        }
        assertEquals(100, batch.distinct().size)
    }

    @Test
    fun meSnapshotCalculator_returnsNullSavingsRateWhenNoIncome() {
        val today = LocalDate.of(2026, 12, 17)
        val expenseCat = Category(id = 1L, name = "Makan", type = TransactionType.EXPENSE, iconKey = "food", colorKey = "clay")
        val wallet = Wallet(id = 1L, name = "Tunai", iconKey = "wallet", colorKey = "emerald", initialBalance = 500_000L)
        val summary = WalletSummary(
            wallet = wallet,
            totalIncome = 0L,
            totalExpense = 120_000L,
            currentBalance = 380_000L,
            transactionCount = 1,
        )
        val tx = Transaction(
            id = 10L,
            amount = 120_000L,
            type = TransactionType.EXPENSE,
            category = expenseCat,
            wallet = wallet,
            note = "Lunch",
            epochDay = today.toEpochDay(),
            createdAtMillis = 1_000L,
        )

        val snapshot = MeSnapshotCalculator.calculate(
            walletSummaries = listOf(summary),
            transactions = listOf(tx),
            budgetOverview = BudgetOverview(),
            activeGoalsCount = 2,
            today = today,
        )

        assertEquals(380_000L, snapshot.netWorth)
        assertEquals(0L, snapshot.monthlyIncome)
        assertEquals(120_000L, snapshot.monthlyExpense)
        assertNull(snapshot.savingsRatePercent)
        assertEquals(1, snapshot.activeDaysThisMonth)
        assertEquals(1, snapshot.loggingStreakDays)
        assertEquals(2, snapshot.activeGoalsCount)
    }

    @Test
    fun meSnapshotCalculator_computesSavingsRateActiveDaysAndStreak() {
        val today = LocalDate.of(2026, 12, 17)
        val incomeCat = Category(id = 2L, name = "Gaji", type = TransactionType.INCOME, iconKey = "salary", colorKey = "emerald")
        val expenseCat = Category(id = 1L, name = "Makan", type = TransactionType.EXPENSE, iconKey = "food", colorKey = "clay")
        val wallet1 = Wallet(id = 1L, name = "Bank", iconKey = "bank", colorKey = "indigo", initialBalance = 1_000_000L)
        val wallet2 = Wallet(id = 2L, name = "Tunai", iconKey = "wallet", colorKey = "emerald", initialBalance = 200_000L)

        val summaries = listOf(
            WalletSummary(wallet1, 1_000_000L, 250_000L, 1_750_000L, 2),
            WalletSummary(wallet2, 0L, 0L, 200_000L, 0),
        )
        val txs = listOf(
            Transaction(1L, 1_000_000L, TransactionType.INCOME, incomeCat, wallet1, "Salary", today.toEpochDay(), 1L),
            Transaction(2L, 100_000L, TransactionType.EXPENSE, expenseCat, wallet1, "Coffee", today.toEpochDay(), 2L),
            Transaction(3L, 100_000L, TransactionType.EXPENSE, expenseCat, wallet1, "Dinner", today.minusDays(1).toEpochDay(), 3L),
            Transaction(4L, 50_000L, TransactionType.EXPENSE, expenseCat, wallet1, "Snack", today.minusDays(2).toEpochDay(), 4L),
            // Gap at minusDays(3), earlier entry on minusDays(5) is outside streak but in December
            Transaction(5L, 20_000L, TransactionType.EXPENSE, expenseCat, wallet1, "Bus", today.minusDays(5).toEpochDay(), 5L),
            // Previous month entry should not affect current month income/expense/activeDays
            Transaction(6L, 500_000L, TransactionType.INCOME, incomeCat, wallet1, "Old", today.minusMonths(1).toEpochDay(), 6L),
        )

        val snapshot = MeSnapshotCalculator.calculate(
            walletSummaries = summaries,
            transactions = txs,
            budgetOverview = BudgetOverview(totalBudget = 1_000_000L, totalSpent = 270_000L, remainingBudget = 730_000L, progress = 0.27f),
            activeGoalsCount = 1,
            today = today,
        )

        assertEquals(1_950_000L, snapshot.netWorth)
        assertEquals(1_000_000L, snapshot.monthlyIncome)
        assertEquals(270_000L, snapshot.monthlyExpense)
        assertEquals(73, snapshot.savingsRatePercent)
        assertEquals(4, snapshot.activeDaysThisMonth)
        assertEquals(3, snapshot.loggingStreakDays)
        assertEquals(1_000_000L, snapshot.monthlyBudgetLimit)
    }

    @Test
    fun itemsToUpdateAfterIgnore_selectsOnlyConflictedRowsForInPlaceUpdate() {
        val cats = listOf(
            Category(id = 1L, name = "Makan", type = TransactionType.EXPENSE, iconKey = "food", colorKey = "clay"),
            Category(id = 2L, name = "Gaji", type = TransactionType.INCOME, iconKey = "salary", colorKey = "sage"),
            Category(id = 3L, name = "Kopi", type = TransactionType.EXPENSE, iconKey = "coffee", colorKey = "amber"),
        )

        // Rows 1L and 3L already existed (-1L on IGNORE insert), while 2L was newly inserted (rowId = 2L)
        val toUpdate = itemsToUpdateAfterIgnore(cats, listOf(-1L, 2L, -1L))
        assertEquals(listOf(1L, 3L), toUpdate.map { it.id })

        // Empty or all-fresh inserts trigger zero updates
        assertTrue(itemsToUpdateAfterIgnore(cats, listOf(10L, 11L, 12L)).isEmpty())
        assertTrue(itemsToUpdateAfterIgnore(emptyList<Category>(), emptyList()).isEmpty())
    }
}
