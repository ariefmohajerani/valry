package com.valry.app.ui.transactions

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionFilterCriteria
import com.valry.app.domain.transaction.TransactionFilterEngine
import com.valry.app.domain.transaction.TransactionHistoryScope
import com.valry.app.domain.transaction.TransactionSortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

@Immutable
data class TransactionsUiState(
    val criteria: TransactionFilterCriteria = TransactionFilterCriteria(),
    val canAdvanceMonth: Boolean = false,
    val wallets: List<Wallet> = emptyList(),
    val categories: List<Category> = emptyList(),
    val dailyGroups: List<DailyTransactionGroup> = emptyList(),
    val filteredCount: Int = 0,
    val filteredExpenseTotal: Long = 0L,
    val filteredIncomeTotal: Long = 0L,
    val hasAnyTransactionsInLedger: Boolean = false,
    val hasActiveFilters: Boolean = false,
    val isLoading: Boolean = true,
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val criteria = MutableStateFlow(TransactionFilterCriteria())
    private var lastDeletedTransaction: Transaction? = null

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
            walletRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        criteria,
        transactionRepository.observeAllTransactions(),
        categoryRepository.observeAllCategories(),
        walletRepository.observeAllWallets(),
    ) { currentCriteria, allTransactions, allCategories, allWallets ->
        val filtered = TransactionFilterEngine.filterAndSort(
            allTransactions = allTransactions,
            criteria = currentCriteria,
        )
        val groups = TransactionFilterEngine.groupByDay(
            transactions = filtered,
            sortOrder = currentCriteria.sortOrder,
        )
        val activeCategories = allCategories.filter { !it.isArchived }
        val activeWallets = allWallets.filter { !it.isArchived }
        val currentMonth = YearMonth.now()
        val hasFilters = currentCriteria.typeFilter != null ||
            currentCriteria.walletId != null ||
            currentCriteria.categoryId != null ||
            currentCriteria.searchQuery.isNotBlank() ||
            currentCriteria.sortOrder != TransactionSortOrder.NEWEST

        TransactionsUiState(
            criteria = currentCriteria,
            canAdvanceMonth = currentCriteria.selectedMonth.isBefore(currentMonth),
            wallets = activeWallets,
            categories = activeCategories,
            dailyGroups = groups,
            filteredCount = filtered.size,
            filteredExpenseTotal = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            filteredIncomeTotal = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
            hasAnyTransactionsInLedger = allTransactions.isNotEmpty(),
            hasActiveFilters = hasFilters,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TransactionsUiState(),
    )

    fun selectScope(scope: TransactionHistoryScope) {
        criteria.value = criteria.value.copy(scope = scope)
    }

    fun previousMonth() {
        criteria.value = criteria.value.copy(
            selectedMonth = criteria.value.selectedMonth.minusMonths(1),
        )
    }

    fun nextMonth() {
        val currentMonth = YearMonth.now()
        if (criteria.value.selectedMonth.isBefore(currentMonth)) {
            criteria.value = criteria.value.copy(
                selectedMonth = criteria.value.selectedMonth.plusMonths(1),
            )
        }
    }

    fun selectTypeFilter(type: TransactionType?) {
        val currentCatId = criteria.value.categoryId
        criteria.value = criteria.value.copy(
            typeFilter = type,
            categoryId = if (type != null && currentCatId != null) currentCatId else currentCatId,
        )
    }

    fun selectWalletFilter(walletId: Long?) {
        val next = if (criteria.value.walletId == walletId) null else walletId
        criteria.value = criteria.value.copy(walletId = next)
    }

    fun selectCategoryFilter(categoryId: Long?) {
        val next = if (criteria.value.categoryId == categoryId) null else categoryId
        criteria.value = criteria.value.copy(categoryId = next)
    }

    fun updateSearchQuery(query: String) {
        criteria.value = criteria.value.copy(searchQuery = query)
    }

    fun selectSortOrder(sortOrder: TransactionSortOrder) {
        criteria.value = criteria.value.copy(sortOrder = sortOrder)
    }

    fun openWithCategoryFilter(categoryId: Long, type: TransactionType) {
        criteria.value = criteria.value.copy(
            typeFilter = type,
            categoryId = categoryId,
            scope = TransactionHistoryScope.ALL_TIME,
        )
    }

    fun openWithWalletFilter(walletId: Long) {
        criteria.value = criteria.value.copy(
            walletId = walletId,
            scope = TransactionHistoryScope.ALL_TIME,
        )
    }

    fun resetFilters() {
        criteria.value = TransactionFilterCriteria(
            scope = criteria.value.scope,
            selectedMonth = criteria.value.selectedMonth,
        )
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
            criteria.value = criteria.value.copy(
                scope = TransactionHistoryScope.MONTH,
                selectedMonth = YearMonth.now(),
            )
            transactionRepository.seedSampleTransactionsIfEmpty()
        }
    }
}
