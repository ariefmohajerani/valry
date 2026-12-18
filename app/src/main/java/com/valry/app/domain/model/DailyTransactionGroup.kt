package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class DailyTransactionGroup(
    val epochDay: Long,
    val headerLabel: String,
    val dailyExpenseTotal: Long,
    val dailyIncomeTotal: Long,
    val transactions: List<Transaction>,
) {
    val dailyNetTotal: Long
        get() = dailyIncomeTotal - dailyExpenseTotal
}
