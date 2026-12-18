package com.valry.app

import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionFilterCriteria
import com.valry.app.domain.transaction.TransactionFilterEngine
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class TransactionFilterEngineTest {

    private val catFood = Category(id = 1L, name = "Makan", type = TransactionType.EXPENSE, iconKey = "restaurant", colorKey = "amber")
    private val catCoffee = Category(id = 2L, name = "Kopi", type = TransactionType.EXPENSE, iconKey = "coffee", colorKey = "rose")
    private val catSalary = Category(id = 3L, name = "Gaji", type = TransactionType.INCOME, iconKey = "payments", colorKey = "jade")

    private val walletCash = Wallet(id = 10L, name = "Tunai", iconKey = "wallet", colorKey = "slate", initialBalance = 100_000L)
    private val walletBank = Wallet(id = 11L, name = "Bank BCA", iconKey = "account_balance", colorKey = "cobalt", initialBalance = 500_000L)

    private val today = LocalDate.of(2026, 12, 17)

    private val sampleTransactions = listOf(
        Transaction(
            id = 1L,
            amount = 25_000L,
            type = TransactionType.EXPENSE,
            category = catFood,
            wallet = walletCash,
            note = "Nasi goreng",
            epochDay = LocalDate.of(2026, 12, 17).toEpochDay(),
            createdAtMillis = 500L,
        ),
        Transaction(
            id = 2L,
            amount = 45_000L,
            type = TransactionType.EXPENSE,
            category = catCoffee,
            wallet = walletBank,
            note = "Latte pagi",
            epochDay = LocalDate.of(2026, 12, 10).toEpochDay(),
            createdAtMillis = 400L,
        ),
        Transaction(
            id = 3L,
            amount = 6_000_000L,
            type = TransactionType.INCOME,
            category = catSalary,
            wallet = walletBank,
            note = "Gaji Desember",
            epochDay = LocalDate.of(2026, 11, 25).toEpochDay(),
            createdAtMillis = 300L,
        ),
        Transaction(
            id = 4L,
            amount = 150_000L,
            type = TransactionType.EXPENSE,
            category = catFood,
            wallet = walletCash,
            note = "Belanja akhir tahun",
            epochDay = LocalDate.of(2025, 12, 30).toEpochDay(),
            createdAtMillis = 200L,
        ),
    )

    @Test
    fun periodFiltersCoverAllSixModesAccurately() {
        assertEquals(
            listOf(1L, 2L, 3L, 4L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(period = TransactionPeriodFilter.All),
                today = today,
            ).map { it.id },
        )

        assertEquals(
            listOf(1L, 2L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(period = TransactionPeriodFilter.CurrentMonth),
                today = today,
            ).map { it.id },
        )

        assertEquals(
            listOf(3L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(
                    period = TransactionPeriodFilter.MonthYear(YearMonth.of(2026, 11)),
                ),
                today = today,
            ).map { it.id },
        )

        assertEquals(
            listOf(4L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(period = TransactionPeriodFilter.Year(2025)),
                today = today,
            ).map { it.id },
        )

        assertEquals(
            listOf(2L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(
                    period = TransactionPeriodFilter.SingleDate(LocalDate.of(2026, 12, 10).toEpochDay()),
                ),
                today = today,
            ).map { it.id },
        )

        assertEquals(
            listOf(2L, 3L),
            TransactionFilterEngine.filterAndSort(
                allTransactions = sampleTransactions,
                criteria = TransactionFilterCriteria(
                    period = TransactionPeriodFilter.DateRange(
                        startEpochDay = LocalDate.of(2026, 12, 12).toEpochDay(),
                        endEpochDay = LocalDate.of(2026, 11, 20).toEpochDay(),
                    ),
                ),
                today = today,
            ).map { it.id },
        )
    }

    @Test
    fun multiCategoryAndMultiWalletFiltersCombineProperly() {
        val multiCatResult = TransactionFilterEngine.filterAndSort(
            allTransactions = sampleTransactions,
            criteria = TransactionFilterCriteria(categoryIds = setOf(1L, 2L)),
            today = today,
        )
        assertEquals(listOf(1L, 2L, 4L), multiCatResult.map { it.id })

        val multiWalletResult = TransactionFilterEngine.filterAndSort(
            allTransactions = sampleTransactions,
            criteria = TransactionFilterCriteria(walletIds = setOf(11L)),
            today = today,
        )
        assertEquals(listOf(2L, 3L), multiWalletResult.map { it.id })

        val combinedResult = TransactionFilterEngine.filterAndSort(
            allTransactions = sampleTransactions,
            criteria = TransactionFilterCriteria(
                categoryIds = setOf(1L, 2L),
                walletIds = setOf(10L, 11L),
                typeFilter = TransactionType.EXPENSE,
                sortOrder = TransactionSortOrder.HIGHEST,
            ),
            today = today,
        )
        assertEquals(listOf(4L, 2L, 1L), combinedResult.map { it.id })
    }

    @Test
    fun searchQueryMatchesNotesCategoriesAndWalletsAndReportsActiveState() {
        val defaultCriteria = TransactionFilterCriteria()
        assertFalse(defaultCriteria.hasActiveFilters)

        val walletMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = sampleTransactions,
            criteria = TransactionFilterCriteria(searchQuery = "bca"),
            today = today,
        )
        assertEquals(listOf(2L, 3L), walletMatch.map { it.id })
        assertTrue(TransactionFilterCriteria(searchQuery = "bca").hasActiveFilters)

        val noteMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = sampleTransactions,
            criteria = TransactionFilterCriteria(searchQuery = "latte"),
            today = today,
        )
        assertEquals(listOf(2L), noteMatch.map { it.id })
    }

    @Test
    fun groupByDayComputesSignedDailyNetSummaryAcrossMixedExpenseOnlyAndBalancedDays() {
        val yesterday = today.minusDays(1L)
        val expenseOnlyDay = today.minusDays(2L)
        val balancedDay = today.minusDays(3L)

        val ledger = listOf(
            Transaction(
                id = 101L,
                amount = 5_000_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                wallet = walletBank,
                note = "Gaji",
                epochDay = today.toEpochDay(),
                createdAtMillis = 700L,
            ),
            Transaction(
                id = 102L,
                amount = 25_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                wallet = walletBank,
                note = "Makan siang",
                epochDay = today.toEpochDay(),
                createdAtMillis = 650L,
            ),
            Transaction(
                id = 103L,
                amount = 2_000_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                wallet = walletBank,
                note = "Freelance",
                epochDay = yesterday.toEpochDay(),
                createdAtMillis = 600L,
            ),
            Transaction(
                id = 104L,
                amount = 10_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                wallet = walletBank,
                note = "Beli Es Krim",
                epochDay = yesterday.toEpochDay(),
                createdAtMillis = 550L,
            ),
            Transaction(
                id = 105L,
                amount = 45_000L,
                type = TransactionType.EXPENSE,
                category = catCoffee,
                wallet = walletCash,
                note = "Kopi",
                epochDay = expenseOnlyDay.toEpochDay(),
                createdAtMillis = 500L,
            ),
            Transaction(
                id = 106L,
                amount = 500_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                wallet = walletBank,
                note = "Transfer masuk",
                epochDay = balancedDay.toEpochDay(),
                createdAtMillis = 450L,
            ),
            Transaction(
                id = 107L,
                amount = 500_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                wallet = walletCash,
                note = "Transfer keluar",
                epochDay = balancedDay.toEpochDay(),
                createdAtMillis = 400L,
            ),
        )

        val groups = TransactionFilterEngine.groupByDay(
            transactions = ledger,
            sortOrder = TransactionSortOrder.NEWEST,
            today = today,
        )

        assertEquals(4, groups.size)

        val todayGroup = groups[0]
        assertEquals(4_975_000L, todayGroup.dailyNetTotal)
        assertEquals("+Rp 4.975.000", CurrencyFormatter.formatSignedNetRupiah(todayGroup.dailyNetTotal))

        val yesterdayGroup = groups[1]
        assertEquals(1_990_000L, yesterdayGroup.dailyNetTotal)
        assertEquals("+Rp 1.990.000", CurrencyFormatter.formatSignedNetRupiah(yesterdayGroup.dailyNetTotal))

        val expenseGroup = groups[2]
        assertEquals(-45_000L, expenseGroup.dailyNetTotal)
        assertEquals("-Rp 45.000", CurrencyFormatter.formatSignedNetRupiah(expenseGroup.dailyNetTotal))

        val balancedGroup = groups[3]
        assertEquals(0L, balancedGroup.dailyNetTotal)
        assertEquals("Rp 0", CurrencyFormatter.formatSignedNetRupiah(balancedGroup.dailyNetTotal))
    }
}
