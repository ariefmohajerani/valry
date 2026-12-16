package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

enum class AnalyticsPeriod(val label: String) {
    SEVEN_DAYS("7 Hari"),
    MONTH("Bulan Ini"),
    THREE_MONTHS("3 Bulan"),
}

@Immutable
data class DailySpendPoint(
    val epochDay: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val amount: Long,
)

@Immutable
data class CategorySpendSlice(
    val category: Category,
    val amount: Long,
    val percentage: Float,
    val transactionCount: Int,
)

@Immutable
data class SpendingAnalytics(
    val period: AnalyticsPeriod,
    val focusType: TransactionType,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val totalExpense: Long,
    val totalIncome: Long,
    val netBalance: Long,
    val focusedTotal: Long,
    val dailyAverageFocused: Long,
    val peakDay: DailySpendPoint?,
    val dailySeries: List<DailySpendPoint>,
    val categorySlices: List<CategorySpendSlice>,
)
