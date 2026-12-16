package com.valry.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToLong

@Immutable
data class CashflowSummary(
    val totalExpense: Long = 0L,
    val totalIncome: Long = 0L,
    val netBalance: Long = 0L,
    val dailyAverageExpense: Long = 0L,
    val expenseRatio: Float = 0f,
)

@Immutable
data class HomeUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedMonthLabel: String = DateRangeHelper.formatMonthYear(YearMonth.now()),
    val canAdvanceMonth: Boolean = false,
    val typeFilter: TransactionType? = null,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val summary: CashflowSummary = CashflowSummary(),
    val dailyGroups: List<DailyTransactionGroup> = emptyList(),
    val hasAnyTransactionsInMonth: Boolean = false,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val typeFilter = MutableStateFlow<TransactionType?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isSearchOpen = MutableStateFlow(false)

    private var lastDeletedTransaction: Transaction? = null

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
        }
    }

    private val monthTransactionsFlow = selectedMonth.flatMapLatest { month ->
        val bounds = DateRangeHelper.monthBounds(month)
        transactionRepository.observeTransactionsInRange(bounds.start, bounds.endInclusive)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        selectedMonth,
        typeFilter,
        searchQuery,
        isSearchOpen,
        monthTransactionsFlow,
    ) { month, filter, query, searchVisible, transactions ->
        val today = LocalDate.now()
        val currentMonth = YearMonth.now()
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val elapsedDays = when {
            month == currentMonth -> today.dayOfMonth.toLong()
            month.isBefore(currentMonth) -> month.lengthOfMonth().toLong()
            else -> 1L
        }.coerceAtLeast(1L)

        val dailyAverage = if (totalExpense == 0L) {
            0L
        } else {
            (totalExpense.toDouble() / elapsedDays.toDouble()).roundToLong()
        }

        val ratio = when {
            totalIncome > 0L -> (totalExpense.toFloat() / totalIncome.toFloat()).coerceIn(0f, 1.2f)
            totalExpense > 0L -> 1f
            else -> 0f
        }

        val normalizedQuery = query.trim()
        val filtered = transactions.filter { tx ->
            val matchesType = filter == null || tx.type == filter
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.category.name.contains(normalizedQuery, ignoreCase = true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true)
            matchesType && matchesQuery
        }

        val groups = filtered
            .groupBy { it.epochDay }
            .entries
            .sortedByDescending { it.key }
            .map { (epochDay, dayItems) ->
                DailyTransactionGroup(
                    epochDay = epochDay,
                    headerLabel = DateRangeHelper.formatRelativeDayHeader(epochDay, today),
                    dailyExpenseTotal = dayItems.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                    dailyIncomeTotal = dayItems.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                    transactions = dayItems,
                )
            }

        HomeUiState(
            selectedMonth = month,
            selectedMonthLabel = DateRangeHelper.formatMonthYear(month),
            canAdvanceMonth = month.isBefore(currentMonth),
            typeFilter = filter,
            searchQuery = query,
            isSearchOpen = searchVisible,
            summary = CashflowSummary(
                totalExpense = totalExpense,
                totalIncome = totalIncome,
                netBalance = netBalance,
                dailyAverageExpense = dailyAverage,
                expenseRatio = ratio,
            ),
            dailyGroups = groups,
            hasAnyTransactionsInMonth = transactions.isNotEmpty(),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        val currentMonth = YearMonth.now()
        if (selectedMonth.value.isBefore(currentMonth)) {
            selectedMonth.value = selectedMonth.value.plusMonths(1)
        }
    }

    fun selectTypeFilter(filter: TransactionType?) {
        typeFilter.value = filter
    }

    fun toggleSearch() {
        val next = !isSearchOpen.value
        isSearchOpen.value = next
        if (!next) {
            searchQuery.value = ""
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun deleteTransaction(transaction: Transaction) {
        lastDeletedTransaction = transaction
        viewModelScope.launch {
            transactionRepository.deleteTransaction(transaction.id)
        }
    }

    fun registerDeletedForUndo(transaction: Transaction) {
        lastDeletedTransaction = transaction
    }

    fun undoDelete() {
        val pending = lastDeletedTransaction ?: return
        lastDeletedTransaction = null
        viewModelScope.launch {
            transactionRepository.restoreTransaction(pending)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            selectedMonth.value = YearMonth.now()
            transactionRepository.seedSampleTransactionsIfEmpty()
        }
    }
}
