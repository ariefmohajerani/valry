package com.valry.app.domain.transaction

import com.valry.app.core.i18n.englishCategoryAliasOrNull
import com.valry.app.core.i18n.englishWalletAliasOrNull
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

sealed interface TransactionPeriodFilter {
    val label: String

    data object All : TransactionPeriodFilter {
        override val label: String = "Semua"
    }

    data object CurrentMonth : TransactionPeriodFilter {
        override val label: String = "Bulan Ini"
    }

    data class MonthYear(val yearMonth: YearMonth) : TransactionPeriodFilter {
        override val label: String = DateRangeHelper.formatShortMonthYear(yearMonth)
    }

    data class Year(val year: Int) : TransactionPeriodFilter {
        override val label: String = year.toString()
    }

    data class SingleDate(val epochDay: Long) : TransactionPeriodFilter {
        override val label: String = DateRangeHelper.formatShortDate(epochDay)
    }

    data class DateRange(val startEpochDay: Long, val endEpochDay: Long) : TransactionPeriodFilter {
        override val label: String = buildString {
            val minDay = minOf(startEpochDay, endEpochDay)
            val maxDay = maxOf(startEpochDay, endEpochDay)
            append(DateRangeHelper.formatShortDate(minDay))
            append(" - ")
            append(DateRangeHelper.formatShortDate(maxDay))
        }
    }
}

enum class TransactionSortOrder(val label: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    HIGHEST("Nominal Terbesar"),
    LOWEST("Nominal Terkecil"),
}

data class TransactionFilterCriteria(
    val period: TransactionPeriodFilter = TransactionPeriodFilter.All,
    val typeFilter: TransactionType? = null,
    val walletIds: Set<Long> = emptySet(),
    val categoryIds: Set<Long> = emptySet(),
    val searchQuery: String = "",
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
) {
    val hasActiveFilters: Boolean
        get() = period != TransactionPeriodFilter.All ||
            typeFilter != null ||
            walletIds.isNotEmpty() ||
            categoryIds.isNotEmpty() ||
            searchQuery.isNotBlank() ||
            sortOrder != TransactionSortOrder.NEWEST
}

object TransactionFilterEngine {
    fun filterAndSort(
        allTransactions: List<Transaction>,
        criteria: TransactionFilterCriteria,
        today: LocalDate = LocalDate.now(),
    ): List<Transaction> {
        val bounds: ClosedRange<Long>? = when (val period = criteria.period) {
            TransactionPeriodFilter.All -> null
            TransactionPeriodFilter.CurrentMonth -> DateRangeHelper.monthBounds(YearMonth.from(today))
            is TransactionPeriodFilter.MonthYear -> DateRangeHelper.monthBounds(period.yearMonth)
            is TransactionPeriodFilter.Year -> DateRangeHelper.yearBounds(period.year)
            is TransactionPeriodFilter.SingleDate -> period.epochDay..period.epochDay
            is TransactionPeriodFilter.DateRange -> {
                val minDay = minOf(period.startEpochDay, period.endEpochDay)
                val maxDay = maxOf(period.startEpochDay, period.endEpochDay)
                minDay..maxDay
            }
        }

        val normalizedQuery = criteria.searchQuery.trim()
        val filtered = allTransactions.filter { tx ->
            val inDateRange = bounds == null || tx.epochDay in bounds
            val matchesType = criteria.typeFilter == null || tx.type == criteria.typeFilter
            val matchesWallet = criteria.walletIds.isEmpty() ||
                (tx.wallet != null && tx.wallet.id in criteria.walletIds)
            val matchesCategory = criteria.categoryIds.isEmpty() ||
                tx.category.id in criteria.categoryIds
            val categoryEnAlias = englishCategoryAliasOrNull(tx.category.name)
            val walletEnAlias = tx.wallet?.name?.let(::englishWalletAliasOrNull)
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.category.name.contains(normalizedQuery, ignoreCase = true) ||
                (categoryEnAlias?.contains(normalizedQuery, ignoreCase = true) == true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true) ||
                (tx.wallet?.name?.contains(normalizedQuery, ignoreCase = true) == true) ||
                (walletEnAlias?.contains(normalizedQuery, ignoreCase = true) == true)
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
