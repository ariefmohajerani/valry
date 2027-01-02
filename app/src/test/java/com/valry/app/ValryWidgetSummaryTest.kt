package com.valry.app

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.widget.WidgetLayoutMode
import com.valry.app.domain.widget.computeWidgetSnapshot
import com.valry.app.domain.widget.resolveWidgetLayoutMode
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

    @Test
    fun computeWidgetSnapshotExcludesInternalTransfersFromTodayTotalsWhileKeepingBalanceExact() {
        val today = 20_400L
        val recreatedTransferOutId = 2001L
        val wallets = listOf(
            WalletEntity(1L, "BCA", "bank", "bca", 1_000_000L, isArchived = false, sortOrder = 1),
            WalletEntity(2L, "GoPay", "ewallet", "gopay", 100_000L, isArchived = false, sortOrder = 2),
        )
        val categories = DefaultCategories.initialSeeds + CategoryEntity(
            id = recreatedTransferOutId,
            name = "Transfer Keluar",
            type = TransactionType.EXPENSE,
            iconKey = "other",
            colorKey = "indigo",
            isDefault = false,
            sortOrder = 50,
        )
        val transactions = listOf(
            // Seeded transfer pair + separate admin fee expense
            TransactionEntity(1L, 200_000L, TransactionType.EXPENSE, DefaultCategories.TRANSFER_OUT_ID, 1L, "Transfer ke GoPay", today, 1_000L),
            TransactionEntity(2L, 200_000L, TransactionType.INCOME, DefaultCategories.TRANSFER_IN_ID, 2L, "Transfer dari BCA", today, 1_001L),
            TransactionEntity(3L, 1_000L, TransactionType.EXPENSE, 8L, 1L, "Biaya admin transfer ke GoPay", today, 1_002L),
            // Recreated transfer out category
            TransactionEntity(4L, 50_000L, TransactionType.EXPENSE, recreatedTransferOutId, 1L, "Transfer ke Tunai", today, 1_003L),
            // Real income and expense
            TransactionEntity(5L, 300_000L, TransactionType.INCOME, 9L, 1L, "Freelance", today, 1_004L),
            TransactionEntity(6L, 25_000L, TransactionType.EXPENSE, 1L, 2L, "Makan siang", today, 1_005L),
        )

        val snapshot = computeWidgetSnapshot(
            wallets = wallets,
            transactions = transactions,
            todayEpochDay = today,
            hideBalance = false,
            language = ValryLanguage.INDONESIAN,
            categories = categories,
        )

        // Initial = 1_100_000; active net = (-200k + 200k - 1k - 50k + 300k - 25k) = +224_000
        assertEquals(1_324_000L, snapshot.totalBalance)
        assertEquals(300_000L, snapshot.todayIncome)
        assertEquals(26_000L, snapshot.todayExpense)
    }

    @Test
    fun computeWidgetSnapshotBuildsOrderedTopThreeWalletsWithLocalizedNames() {
        val today = 20_400L
        val wallets = listOf(
            WalletEntity(4L, "DANA", "ewallet", "dana", 80_000L, isArchived = false, sortOrder = 4),
            WalletEntity(1L, "Tunai", "wallet", "indigo", 200_000L, isArchived = false, sortOrder = 2),
            WalletEntity(2L, "BCA", "bank", "bca", 1_000_000L, isArchived = false, sortOrder = 1),
            WalletEntity(3L, "Arsip", "wallet", "slate", 5_000_000L, isArchived = true, sortOrder = 0),
            WalletEntity(5L, "GoPay", "ewallet", "gopay", 150_000L, isArchived = false, sortOrder = 3),
        )
        val transactions = listOf(
            TransactionEntity(1L, 100_000L, TransactionType.EXPENSE, 1L, 2L, "Belanja", today, 1_000L),
            TransactionEntity(2L, 50_000L, TransactionType.INCOME, 9L, 1L, "Refund", today, 2_000L),
            TransactionEntity(3L, 20_000L, TransactionType.EXPENSE, 1L, 5L, "Ojek", today, 3_000L),
        )

        val snapshot = computeWidgetSnapshot(
            wallets = wallets,
            transactions = transactions,
            todayEpochDay = today,
            hideBalance = false,
            language = ValryLanguage.ENGLISH,
        )

        assertEquals(3, snapshot.topWallets.size)
        assertEquals(listOf("BCA", "Cash", "GoPay"), snapshot.topWallets.map { it.name })
        assertEquals(listOf(900_000L, 250_000L, 130_000L), snapshot.topWallets.map { it.balance })
        assertEquals(listOf("bca", "indigo", "gopay"), snapshot.topWallets.map { it.colorKey })
    }

    @Test
    fun resolveWidgetLayoutModeMapsAllSizeBuckets() {
        assertEquals(WidgetLayoutMode.COMPACT_2X1, resolveWidgetLayoutMode(110, 50))
        assertEquals(WidgetLayoutMode.WIDE_4X1, resolveWidgetLayoutMode(260, 60))
        assertEquals(WidgetLayoutMode.SQUARE_2X2, resolveWidgetLayoutMode(140, 140))
        assertEquals(WidgetLayoutMode.SQUARE_2X2, resolveWidgetLayoutMode(140, 240))
        assertEquals(WidgetLayoutMode.STANDARD_4X2, resolveWidgetLayoutMode(280, 140))
        assertEquals(WidgetLayoutMode.EXPANDED_4X3, resolveWidgetLayoutMode(280, 220))
    }
}
