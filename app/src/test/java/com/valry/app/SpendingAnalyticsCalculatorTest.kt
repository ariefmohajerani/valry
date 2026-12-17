package com.valry.app

import com.valry.app.domain.analytics.SpendingAnalyticsCalculator
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpendingAnalyticsCalculatorTest {

    private val catFood = Category(
        id = 1L,
        name = "Makan",
        type = TransactionType.EXPENSE,
        iconKey = "restaurant",
        colorKey = "amber",
    )
    private val catCoffee = Category(
        id = 2L,
        name = "Kopi",
        type = TransactionType.EXPENSE,
        iconKey = "cafe",
        colorKey = "ochre",
    )
    private val catSalary = Category(
        id = 3L,
        name = "Gaji",
        type = TransactionType.INCOME,
        iconKey = "payments",
        colorKey = "jade",
    )

    @Test
    fun calculate_emptyTransactions_returnsZeroTotalsAndDenseZeroSeries() {
        val start = LocalDate.of(2026, 12, 10).toEpochDay()
        val end = LocalDate.of(2026, 12, 16).toEpochDay()

        val result = SpendingAnalyticsCalculator.calculate(
            transactions = emptyList(),
            period = AnalyticsPeriod.SEVEN_DAYS,
            focusType = TransactionType.EXPENSE,
            startEpochDay = start,
            endEpochDay = end,
            todayEpochDay = end,
        )

        assertEquals(0L, result.totalExpense)
        assertEquals(0L, result.totalIncome)
        assertEquals(0L, result.netBalance)
        assertEquals(0L, result.dailyAverageFocused)
        assertNull(result.peakDay)
        assertEquals(7, result.dailySeries.size)
        assertTrue(result.dailySeries.all { it.amount == 0L })
        assertTrue(result.categorySlices.isEmpty())
    }

    @Test
    fun calculate_aggregatesDailySeriesAveragesPeakAndCategoryPercentages() {
        val start = LocalDate.of(2026, 12, 10).toEpochDay()
        val mid = LocalDate.of(2026, 12, 12).toEpochDay()
        val end = LocalDate.of(2026, 12, 13).toEpochDay()

        val txs = listOf(
            Transaction(
                id = 1L,
                amount = 150_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Makan",
                epochDay = start,
                createdAtMillis = 1L,
            ),
            Transaction(
                id = 2L,
                amount = 50_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Makan malam",
                epochDay = mid,
                createdAtMillis = 2L,
            ),
            Transaction(
                id = 3L,
                amount = 200_000L,
                type = TransactionType.EXPENSE,
                category = catCoffee,
                note = "Biji kopi",
                epochDay = mid,
                createdAtMillis = 3L,
            ),
            Transaction(
                id = 4L,
                amount = 1_000_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                note = "Bonus",
                epochDay = end,
                createdAtMillis = 4L,
            ),
            // Out-of-range transaction should be ignored
            Transaction(
                id = 5L,
                amount = 999_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Old",
                epochDay = start - 1L,
                createdAtMillis = 5L,
            ),
        )

        val result = SpendingAnalyticsCalculator.calculate(
            transactions = txs,
            period = AnalyticsPeriod.SEVEN_DAYS,
            focusType = TransactionType.EXPENSE,
            startEpochDay = start,
            endEpochDay = end,
            todayEpochDay = end,
        )

        assertEquals(400_000L, result.totalExpense)
        assertEquals(1_000_000L, result.totalIncome)
        assertEquals(600_000L, result.netBalance)
        assertEquals(400_000L, result.focusedTotal)
        // 4 days inclusive (10, 11, 12, 13) -> 400_000 / 4 = 100_000
        assertEquals(100_000L, result.dailyAverageFocused)

        assertEquals(4, result.dailySeries.size)
        assertEquals(150_000L, result.dailySeries[0].amount)
        assertEquals(0L, result.dailySeries[1].amount)
        assertEquals(250_000L, result.dailySeries[2].amount)
        assertEquals(0L, result.dailySeries[3].amount)
        assertEquals(mid, result.peakDay?.epochDay)
        assertEquals(250_000L, result.peakDay?.amount)

        assertEquals(2, result.categorySlices.size)
        // Both categories spent 200_000 -> 50% each
        assertEquals(0.5f, result.categorySlices[0].percentage, 0.001f)
        assertEquals(0.5f, result.categorySlices[1].percentage, 0.001f)
        val foodSlice = result.categorySlices.first { it.category.id == 1L }
        assertEquals(2, foodSlice.transactionCount)
        assertEquals(200_000L, foodSlice.amount)
    }

    @Test
    fun calculate_totalFocusMode_populatesDualDailySeriesAndCombinedTotal() {
        val day1 = LocalDate.of(2026, 12, 10).toEpochDay()
        val day2 = LocalDate.of(2026, 12, 11).toEpochDay()

        val txs = listOf(
            Transaction(
                id = 10L,
                amount = 1_500_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                note = "Gaji",
                epochDay = day1,
                createdAtMillis = 1L,
            ),
            Transaction(
                id = 11L,
                amount = 250_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Makan",
                epochDay = day1,
                createdAtMillis = 2L,
            ),
            Transaction(
                id = 12L,
                amount = 100_000L,
                type = TransactionType.EXPENSE,
                category = catCoffee,
                note = "Kopi",
                epochDay = day2,
                createdAtMillis = 3L,
            ),
        )

        val totalResult = SpendingAnalyticsCalculator.calculate(
            transactions = txs,
            period = AnalyticsPeriod.SEVEN_DAYS,
            focusType = TransactionType.EXPENSE,
            startEpochDay = day1,
            endEpochDay = day2,
            todayEpochDay = day2,
            focusMode = com.valry.app.domain.model.AnalyticsFocusMode.TOTAL,
        )

        assertEquals(com.valry.app.domain.model.AnalyticsFocusMode.TOTAL, totalResult.focusMode)
        assertEquals(1_500_000L, totalResult.totalIncome)
        assertEquals(350_000L, totalResult.totalExpense)
        assertEquals(1_850_000L, totalResult.combinedTotal)
        assertEquals(1_850_000L, totalResult.focusedTotal)
        assertEquals(1_500_000L, totalResult.dailySeries[0].incomeAmount)
        assertEquals(250_000L, totalResult.dailySeries[0].expenseAmount)
        assertEquals(1_750_000L, totalResult.dailySeries[0].combinedTotal)
        assertEquals(0L, totalResult.dailySeries[1].incomeAmount)
        assertEquals(100_000L, totalResult.dailySeries[1].expenseAmount)
        assertEquals(day1, totalResult.peakDay?.epochDay)
        assertTrue(totalResult.categorySlices.isEmpty())
    }
}
