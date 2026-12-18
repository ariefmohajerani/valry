package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

enum class AnalyticsPeriod(val label: String) {
    TODAY("Hari Ini"),
    SEVEN_DAYS("7 Hari"),
    MONTH("Bulan Ini"),
    THREE_MONTHS("3 Bulan"),
}

enum class AnalyticsFocusMode {
    EXPENSE,
    INCOME,
    TOTAL,
    ;

    fun toTransactionTypeOrNull(): TransactionType? = when (this) {
        EXPENSE -> TransactionType.EXPENSE
        INCOME -> TransactionType.INCOME
        TOTAL -> null
    }

    companion object {
        fun fromTransactionType(type: TransactionType): AnalyticsFocusMode = when (type) {
            TransactionType.EXPENSE -> EXPENSE
            TransactionType.INCOME -> INCOME
        }
    }
}

@Immutable
data class DailySpendPoint(
    val epochDay: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val amount: Long,
    val expenseAmount: Long = 0L,
    val incomeAmount: Long = 0L,
) {
    val netAmount: Long get() = incomeAmount - expenseAmount
    val grossVolume: Long get() = incomeAmount + expenseAmount
}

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
    val focusMode: AnalyticsFocusMode = AnalyticsFocusMode.fromTransactionType(focusType),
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
) {
    val netAmount: Long get() = netBalance
    val grossVolume: Long get() = totalIncome + totalExpense
}
