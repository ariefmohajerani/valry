package com.valry.app.domain.analytics

import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.CategorySpendSlice
import com.valry.app.domain.model.DailySpendPoint
import com.valry.app.domain.model.SpendingAnalytics
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.wallet.TransferCategoryResolver
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

object SpendingAnalyticsCalculator {

    fun calculate(
        transactions: List<Transaction>,
        period: AnalyticsPeriod,
        focusType: TransactionType,
        startEpochDay: Long,
        endEpochDay: Long,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        focusMode: AnalyticsFocusMode = AnalyticsFocusMode.fromTransactionType(focusType),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): SpendingAnalytics {
        val safeStart = minOf(startEpochDay, endEpochDay)
        val safeEnd = maxOf(startEpochDay, endEpochDay)

        val scopedTransactions = transactions.filter { tx ->
            tx.epochDay in safeStart..safeEnd && !TransferCategoryResolver.isInternalTransfer(tx)
        }

        val expenseTransactions = scopedTransactions.filter { it.type == TransactionType.EXPENSE }
        val incomeTransactions = scopedTransactions.filter { it.type == TransactionType.INCOME }

        val totalExpense = expenseTransactions.sumOf { it.amount }
        val totalIncome = incomeTransactions.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val effectiveType = focusMode.toTransactionTypeOrNull() ?: focusType
        val focusedTransactions = when (focusMode) {
            AnalyticsFocusMode.EXPENSE -> expenseTransactions
            AnalyticsFocusMode.INCOME -> incomeTransactions
            AnalyticsFocusMode.TOTAL -> scopedTransactions
        }
        val focusedTotal = when (focusMode) {
            AnalyticsFocusMode.EXPENSE -> totalExpense
            AnalyticsFocusMode.INCOME -> totalIncome
            AnalyticsFocusMode.TOTAL -> netBalance
        }

        val dailySeries = if (period == AnalyticsPeriod.TODAY) {
            val expenseByBucket = LongArray(6)
            val incomeByBucket = LongArray(6)
            scopedTransactions.forEach { tx ->
                val hour = Instant.ofEpochMilli(tx.createdAtMillis)
                    .atZone(zoneId)
                    .hour
                val bucket = (hour / 4).coerceIn(0, 5)
                when (tx.type) {
                    TransactionType.EXPENSE -> expenseByBucket[bucket] += tx.amount
                    TransactionType.INCOME -> incomeByBucket[bucket] += tx.amount
                }
            }
            (0..5).map { bucket ->
                val startHour = bucket * 4
                val endHour = startHour + 3
                val slotExpense = expenseByBucket[bucket]
                val slotIncome = incomeByBucket[bucket]
                val focusedAmount = when (focusMode) {
                    AnalyticsFocusMode.EXPENSE -> slotExpense
                    AnalyticsFocusMode.INCOME -> slotIncome
                    AnalyticsFocusMode.TOTAL -> slotIncome - slotExpense
                }
                DailySpendPoint(
                    epochDay = safeStart,
                    shortLabel = "%02d:00".format(startHour),
                    fullDateLabel = "%02d:00 - %02d:59".format(startHour, endHour),
                    amount = focusedAmount,
                    expenseAmount = slotExpense,
                    incomeAmount = slotIncome,
                )
            }
        } else {
            val expenseByDay = expenseTransactions.groupBy { it.epochDay }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            val incomeByDay = incomeTransactions.groupBy { it.epochDay }
                .mapValues { (_, list) -> list.sumOf { it.amount } }

            buildList {
                var day = safeStart
                while (day <= safeEnd) {
                    val dayExpense = expenseByDay[day] ?: 0L
                    val dayIncome = incomeByDay[day] ?: 0L
                    val focusedAmount = when (focusMode) {
                        AnalyticsFocusMode.EXPENSE -> dayExpense
                        AnalyticsFocusMode.INCOME -> dayIncome
                        AnalyticsFocusMode.TOTAL -> dayIncome - dayExpense
                    }
                    add(
                        DailySpendPoint(
                            epochDay = day,
                            shortLabel = DateRangeHelper.formatShortDate(day),
                            fullDateLabel = DateRangeHelper.formatFullDate(day),
                            amount = focusedAmount,
                            expenseAmount = dayExpense,
                            incomeAmount = dayIncome,
                        ),
                    )
                    day++
                }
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

        val peakDay = if (focusMode == AnalyticsFocusMode.TOTAL) {
            dailySeries
                .filter { it.grossVolume > 0L }
                .maxByOrNull { it.grossVolume }
        } else {
            dailySeries
                .filter { it.amount > 0L }
                .maxByOrNull { it.amount }
        }

        val categorySlices = if (focusMode == AnalyticsFocusMode.TOTAL || focusedTotal == 0L) {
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
            focusType = effectiveType,
            focusMode = focusMode,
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
