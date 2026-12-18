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
    fun calculate_totalFocusMode_populatesDualDailySeriesAndNetCashflow() {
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
                amount = 1_600_000L,
                type = TransactionType.EXPENSE,
                category = catCoffee,
                note = "Stok kopi",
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
        assertEquals(1_850_000L, totalResult.totalExpense)
        assertEquals(-350_000L, totalResult.netBalance)
        assertEquals(-350_000L, totalResult.netAmount)
        assertEquals(-350_000L, totalResult.focusedTotal)
        assertEquals(3_350_000L, totalResult.grossVolume)
        assertEquals(1_500_000L, totalResult.dailySeries[0].incomeAmount)
        assertEquals(250_000L, totalResult.dailySeries[0].expenseAmount)
        assertEquals(1_250_000L, totalResult.dailySeries[0].netAmount)
        assertEquals(1_750_000L, totalResult.dailySeries[0].grossVolume)
        assertEquals(0L, totalResult.dailySeries[1].incomeAmount)
        assertEquals(1_600_000L, totalResult.dailySeries[1].expenseAmount)
        assertEquals(-1_600_000L, totalResult.dailySeries[1].netAmount)
        assertEquals(day1, totalResult.peakDay?.epochDay)
        assertTrue(totalResult.categorySlices.isEmpty())
    }

    @Test
    fun calculate_todayPeriod_groupsTransactionsIntoSixFourHourBuckets() {
        val zone = java.time.ZoneId.of("Asia/Jakarta")
        val today = LocalDate.of(2026, 12, 18)
        val todayEpoch = today.toEpochDay()
        val bounds = com.valry.app.core.util.DateRangeHelper.todayBounds(today)
        assertEquals(todayEpoch, bounds.start)
        assertEquals(todayEpoch, bounds.endInclusive)

        fun millisAt(hour: Int, minute: Int): Long =
            today.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        val txs = listOf(
            Transaction(
                id = 20L,
                amount = 25_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Sahur",
                epochDay = todayEpoch,
                createdAtMillis = millisAt(3, 30),
            ),
            Transaction(
                id = 21L,
                amount = 500_000L,
                type = TransactionType.INCOME,
                category = catSalary,
                note = "Bonus",
                epochDay = todayEpoch,
                createdAtMillis = millisAt(9, 15),
            ),
            Transaction(
                id = 22L,
                amount = 75_000L,
                type = TransactionType.EXPENSE,
                category = catCoffee,
                note = "Makan malam",
                epochDay = todayEpoch,
                createdAtMillis = millisAt(21, 45),
            ),
            Transaction(
                id = 23L,
                amount = 999_000L,
                type = TransactionType.EXPENSE,
                category = catFood,
                note = "Kemarin",
                epochDay = todayEpoch - 1L,
                createdAtMillis = millisAt(10, 0) - 86_400_000L,
            ),
        )

        val expenseResult = SpendingAnalyticsCalculator.calculate(
            transactions = txs,
            period = AnalyticsPeriod.TODAY,
            focusType = TransactionType.EXPENSE,
            startEpochDay = bounds.start,
            endEpochDay = bounds.endInclusive,
            todayEpochDay = todayEpoch,
            focusMode = com.valry.app.domain.model.AnalyticsFocusMode.EXPENSE,
            zoneId = zone,
        )

        assertEquals(6, expenseResult.dailySeries.size)
        assertEquals(
            listOf("00:00", "04:00", "08:00", "12:00", "16:00", "20:00"),
            expenseResult.dailySeries.map { it.shortLabel },
        )
        assertEquals(25_000L, expenseResult.dailySeries[0].expenseAmount)
        assertEquals(500_000L, expenseResult.dailySeries[2].incomeAmount)
        assertEquals(75_000L, expenseResult.dailySeries[5].expenseAmount)
        assertEquals("20:00", expenseResult.peakDay?.shortLabel)
        assertEquals(100_000L, expenseResult.focusedTotal)

        val totalResult = SpendingAnalyticsCalculator.calculate(
            transactions = txs,
            period = AnalyticsPeriod.TODAY,
            focusType = TransactionType.EXPENSE,
            startEpochDay = bounds.start,
            endEpochDay = bounds.endInclusive,
            todayEpochDay = todayEpoch,
            focusMode = com.valry.app.domain.model.AnalyticsFocusMode.TOTAL,
            zoneId = zone,
        )

        assertEquals(400_000L, totalResult.focusedTotal)
        assertEquals(-25_000L, totalResult.dailySeries[0].netAmount)
        assertEquals(500_000L, totalResult.dailySeries[2].netAmount)
        assertEquals(-75_000L, totalResult.dailySeries[5].netAmount)
        assertEquals("08:00", totalResult.peakDay?.shortLabel)
    }

    @Test
    fun calculateTodaySpendingGuardrail_usesMonthlyBudgetPoolAndRollingPaceFallback() {
        val cautionBudget = com.valry.app.ui.home.calculateTodaySpendingGuardrail(
            spentToday = 90_000L,
            totalMonthlyBudget = 3_000_000L,
            spentBeforeTodayThisMonth = 1_500_000L,
            rollingSevenDayExpense = 500_000L,
            remainingDaysInMonthIncludingToday = 15,
        )
        assertEquals(com.valry.app.ui.home.SpendingBrakeSource.MONTHLY_BUDGET, cautionBudget.source)
        assertEquals(100_000L, cautionBudget.dailySafeLimit)
        assertEquals(10_000L, cautionBudget.remainingToday)
        assertEquals(com.valry.app.ui.home.SpendingBrakeLevel.CAUTION, cautionBudget.level)

        val overBudget = com.valry.app.ui.home.calculateTodaySpendingGuardrail(
            spentToday = 140_000L,
            totalMonthlyBudget = 3_000_000L,
            spentBeforeTodayThisMonth = 1_500_000L,
            rollingSevenDayExpense = 500_000L,
            remainingDaysInMonthIncludingToday = 15,
        )
        assertEquals(-40_000L, overBudget.remainingToday)
        assertEquals(com.valry.app.ui.home.SpendingBrakeLevel.OVER_LIMIT, overBudget.level)

        val rollingSafe = com.valry.app.ui.home.calculateTodaySpendingGuardrail(
            spentToday = 50_000L,
            totalMonthlyBudget = 0L,
            spentBeforeTodayThisMonth = 0L,
            rollingSevenDayExpense = 700_000L,
            remainingDaysInMonthIncludingToday = 10,
        )
        assertEquals(com.valry.app.ui.home.SpendingBrakeSource.ROLLING_7_DAY_PACE, rollingSafe.source)
        assertEquals(100_000L, rollingSafe.dailySafeLimit)
        assertEquals(50_000L, rollingSafe.remainingToday)
        assertEquals(com.valry.app.ui.home.SpendingBrakeLevel.SAFE, rollingSafe.level)

        val emptyBaseline = com.valry.app.ui.home.calculateTodaySpendingGuardrail(
            spentToday = 0L,
            totalMonthlyBudget = 0L,
            spentBeforeTodayThisMonth = 0L,
            rollingSevenDayExpense = 0L,
            remainingDaysInMonthIncludingToday = 10,
        )
        assertEquals(0L, emptyBaseline.dailySafeLimit)
        assertEquals(com.valry.app.ui.home.SpendingBrakeLevel.SAFE, emptyBaseline.level)
    }
}
