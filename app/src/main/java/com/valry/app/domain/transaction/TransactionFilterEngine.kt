package com.valry.app.domain.transaction

import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

enum class TransactionHistoryScope(val label: String) {
    MONTH("Bulan"),
    SEVEN_DAYS("7 Hari"),
    THIRTY_DAYS("30 Hari"),
    ALL_TIME("Semua"),
}

enum class TransactionSortOrder(val label: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    HIGHEST("Nominal Terbesar"),
    LOWEST("Nominal Terkecil"),
}

data class TransactionFilterCriteria(
    val scope: TransactionHistoryScope = TransactionHistoryScope.MONTH,
    val selectedMonth: YearMonth = YearMonth.now(),
    val typeFilter: TransactionType? = null,
    val walletId: Long? = null,
    val categoryId: Long? = null,
    val searchQuery: String = "",
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
)

object TransactionFilterEngine {
    fun filterAndSort(
        allTransactions: List<Transaction>,
        criteria: TransactionFilterCriteria,
        today: LocalDate = LocalDate.now(),
    ): List<Transaction> {
        val bounds: ClosedRange<Long>? = when (criteria.scope) {
            TransactionHistoryScope.MONTH -> DateRangeHelper.monthBounds(criteria.selectedMonth)
            TransactionHistoryScope.SEVEN_DAYS -> DateRangeHelper.lastDaysBounds(7L, today)
            TransactionHistoryScope.THIRTY_DAYS -> DateRangeHelper.lastDaysBounds(30L, today)
            TransactionHistoryScope.ALL_TIME -> null
        }

        val normalizedQuery = criteria.searchQuery.trim()
        val filtered = allTransactions.filter { tx ->
            val inDateRange = bounds == null || tx.epochDay in bounds
            val matchesType = criteria.typeFilter == null || tx.type == criteria.typeFilter
            val matchesWallet = criteria.walletId == null || tx.wallet?.id == criteria.walletId
            val matchesCategory = criteria.categoryId == null || tx.category.id == criteria.categoryId
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.category.name.contains(normalizedQuery, ignoreCase = true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true) ||
                (tx.wallet?.name?.contains(normalizedQuery, ignoreCase = true) == true)
            inDateRange && matchesType && matchesWallet && matchesCategory && matchesQuery
        }

        return when (criteria.sortOrder) {
            TransactionSortOrder.NEWEST -> filtered.sortedWith(
                compareByDescending<Transaction> { it.epochDay }
                    .thenByDescending { it.createdAtMillis },
            )
            TransactionSortOrder.OLDEST -> filtered.sortedWith(
                compareBy<Transaction> { it.epochDay }
                    .thenBy { it.createdAtMillis },
            )
            TransactionSortOrder.HIGHEST -> filtered.sortedWith(
                compareByDescending<Transaction> { it.amount }
                    .thenByDescending { it.epochDay },
            )
            TransactionSortOrder.LOWEST -> filtered.sortedWith(
                compareBy<Transaction> { it.amount }
                    .thenByDescending { it.epochDay },
            )
        }
    }

    fun groupByDay(
        transactions: List<Transaction>,
        sortOrder: TransactionSortOrder,
        today: LocalDate = LocalDate.now(),
    ): List<DailyTransactionGroup> {
        if (sortOrder == TransactionSortOrder.HIGHEST || sortOrder == TransactionSortOrder.LOWEST) {
            val entries = transactions.groupBy { it.epochDay }.entries
            return entries.map { (epochDay, dayItems) ->
                DailyTransactionGroup(
                    epochDay = epochDay,
                    headerLabel = DateRangeHelper.formatRelativeDayHeader(epochDay, today),
                    dailyExpenseTotal = dayItems.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                    dailyIncomeTotal = dayItems.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                    transactions = dayItems,
                )
            }
        }
        val grouped = transactions.groupBy { it.epochDay }.entries
        val sortedEntries = if (sortOrder == TransactionSortOrder.OLDEST) {
            grouped.sortedBy { it.key }
        } else {
            grouped.sortedByDescending { it.key }
        }
        return sortedEntries.map { (epochDay, dayItems) ->
            DailyTransactionGroup(
                epochDay = epochDay,
                headerLabel = DateRangeHelper.formatRelativeDayHeader(epochDay, today),
                dailyExpenseTotal = dayItems.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                dailyIncomeTotal = dayItems.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                transactions = dayItems,
            )
        }
    }
}
