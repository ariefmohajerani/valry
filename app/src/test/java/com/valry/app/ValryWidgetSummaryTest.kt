package com.valry.app

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.widget.computeWidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValryWidgetSummaryTest {

    @Test
    fun computeWidgetSnapshotExcludesArchivedWalletsAndFiltersTodayTotals() {
        val today = 20_400L
        val wallets = listOf(
            WalletEntity(1L, "Tunai", "wallet", "indigo", 100_000L, isArchived = false, sortOrder = 1),
            WalletEntity(2L, "BCA", "bank", "bca", 500_000L, isArchived = false, sortOrder = 2),
            WalletEntity(3L, "Lama", "wallet", "slate", 900_000L, isArchived = true, sortOrder = 3),
        )
        val transactions = listOf(
            TransactionEntity(10L, 50_000L, TransactionType.EXPENSE, 1L, 1L, "Kopi", today, 1_000L),
            TransactionEntity(11L, 200_000L, TransactionType.INCOME, 9L, 2L, "Bonus", today, 2_000L),
            TransactionEntity(12L, 75_000L, TransactionType.EXPENSE, 1L, 2L, "Kemarin", today - 1L, 3_000L),
            // Archived wallet transaction should not inflate active total balance.
            TransactionEntity(13L, 300_000L, TransactionType.INCOME, 9L, 3L, "Arsip", today - 2L, 4_000L),
        )

        val snapshot = computeWidgetSnapshot(
            wallets = wallets,
            transactions = transactions,
            todayEpochDay = today,
            hideBalance = true,
            language = ValryLanguage.ENGLISH,
        )

        // Active initial = 600_000; active net tx = -50_000 + 200_000 - 75_000 = +75_000.
        assertEquals(675_000L, snapshot.totalBalance)
        assertEquals(200_000L, snapshot.todayIncome)
        assertEquals(50_000L, snapshot.todayExpense)
        assertTrue(snapshot.hideBalance)
        assertEquals(ValryLanguage.ENGLISH, snapshot.language)
    }
}
