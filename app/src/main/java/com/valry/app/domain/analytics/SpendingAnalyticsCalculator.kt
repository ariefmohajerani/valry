package com.valry.app.domain.analytics

import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.CategorySpendSlice
import com.valry.app.domain.model.DailySpendPoint
import com.valry.app.domain.model.SpendingAnalytics
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import java.time.LocalDate
import kotlin.math.roundToLong

object SpendingAnalyticsCalculator {

    fun calculate(
        transactions: List<Transaction>,
        period: AnalyticsPeriod,
        focusType: TransactionType,
        startEpochDay: Long,
        endEpochDay: Long,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): SpendingAnalytics {
        val safeStart = minOf(startEpochDay, endEpochDay)
        val safeEnd = maxOf(startEpochDay, endEpochDay)

        val scopedTransactions = transactions.filter { it.epochDay in safeStart..safeEnd }

        val totalExpense = scopedTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val totalIncome = scopedTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val focusedTransactions = scopedTransactions.filter { it.type == focusType }
        val focusedTotal = focusedTransactions.sumOf { it.amount }

        val byDay = focusedTransactions.groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val dailySeries = buildList {
            var day = safeStart
            while (day <= safeEnd) {
                add(
                    DailySpendPoint(
                        epochDay = day,
                        shortLabel = DateRangeHelper.formatShortDate(day),
                        fullDateLabel = DateRangeHelper.formatFullDate(day),
                        amount = byDay[day] ?: 0L,
                    ),
                )
                day++
            }
        }

        val elapsedDaysCount = when {
            todayEpochDay < safeStart -> 1L
            todayEpochDay in safeStart..safeEnd -> (todayEpochDay - safeStart + 1L)
            else -> (safeEnd - safeStart + 1L)
        }.coerceAtLeast(1L)

        val dailyAverageFocused = if (focusedTotal == 0L) {
            0L
        } else {
            (focusedTotal.toDouble() / elapsedDaysCount.toDouble()).roundToLong()
        }

        val peakDay = dailySeries
            .filter { it.amount > 0L }
            .maxByOrNull { it.amount }

        val categorySlices = if (focusedTotal == 0L) {
            emptyList()
        } else {
            focusedTransactions
                .groupBy { it.category.id }
                .values
                .map { group ->
                    val amount = group.sumOf { it.amount }
                    val category = group.first().category
                    CategorySpendSlice(
                        category = category,
                        amount = amount,
                        percentage = (amount.toFloat() / focusedTotal.toFloat()).coerceIn(0f, 1f),
                        transactionCount = group.size,
                    )
                }
                .sortedByDescending { it.amount }
        }

        return SpendingAnalytics(
            period = period,
            focusType = focusType,
            startEpochDay = safeStart,
            endEpochDay = safeEnd,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            netBalance = netBalance,
            focusedTotal = focusedTotal,
            dailyAverageFocused = dailyAverageFocused,
            peakDay = peakDay,
            dailySeries = dailySeries,
            categorySlices = categorySlices,
        )
    }
}
