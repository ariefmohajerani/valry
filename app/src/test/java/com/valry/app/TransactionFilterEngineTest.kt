package com.valry.app

import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionFilterCriteria
import com.valry.app.domain.transaction.TransactionFilterEngine
import com.valry.app.domain.transaction.TransactionHistoryScope
import com.valry.app.domain.transaction.TransactionSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class TransactionFilterEngineTest {

    private val catFood = Category(id = 1L, name = "Makan", type = TransactionType.EXPENSE, iconKey = "restaurant", colorKey = "amber")
    private val catSalary = Category(id = 2L, name = "Gaji", type = TransactionType.INCOME, iconKey = "payments", colorKey = "jade")
    private val walletCash = Wallet(id = 10L, name = "Tunai", iconKey = "wallet", colorKey = "indigo", initialBalance = 0L)
    private val walletBank = Wallet(id = 20L, name = "BCA", iconKey = "bank", colorKey = "cobalt", initialBalance = 0L)

    private val today = LocalDate.of(2026, 12, 17)
    private val txs = listOf(
        Transaction(
            id = 1L,
            amount = 45_000L,
            type = TransactionType.EXPENSE,
            category = catFood,
            wallet = walletCash,
            note = "Nasi padang",
            epochDay = today.toEpochDay(),
            createdAtMillis = 300L,
        ),
        Transaction(
            id = 2L,
            amount = 120_000L,
            type = TransactionType.EXPENSE,
            category = catFood,
            wallet = walletBank,
            note = "Makan malam",
            epochDay = today.minusDays(2).toEpochDay(),
            createdAtMillis = 200L,
        ),
        Transaction(
            id = 3L,
            amount = 5_000_000L,
            type = TransactionType.INCOME,
            category = catSalary,
            wallet = walletBank,
            note = "Gaji Desember",
            epochDay = today.minusDays(10).toEpochDay(),
            createdAtMillis = 100L,
        ),
    )

    @Test
    fun filtersByTypeWalletCategoryAndQueryAcrossFields() {
        val result = TransactionFilterEngine.filterAndSort(
            allTransactions = txs,
            criteria = TransactionFilterCriteria(
                scope = TransactionHistoryScope.ALL_TIME,
                selectedMonth = YearMonth.from(today),
                typeFilter = TransactionType.EXPENSE,
                walletId = walletBank.id,
                categoryId = catFood.id,
                searchQuery = "bca",
            ),
            today = today,
        )
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun sortsByAmountDescendingAndOldestFirst() {
        val highestFirst = TransactionFilterEngine.filterAndSort(
            allTransactions = txs,
            criteria = TransactionFilterCriteria(
                scope = TransactionHistoryScope.ALL_TIME,
                sortOrder = TransactionSortOrder.HIGHEST,
            ),
            today = today,
        )
        assertEquals(listOf(3L, 2L, 1L), highestFirst.map { it.id })

        val oldestFirst = TransactionFilterEngine.filterAndSort(
            allTransactions = txs,
            criteria = TransactionFilterCriteria(
                scope = TransactionHistoryScope.ALL_TIME,
                sortOrder = TransactionSortOrder.OLDEST,
            ),
            today = today,
        )
        assertEquals(listOf(3L, 2L, 1L), oldestFirst.map { it.id })
    }
}
