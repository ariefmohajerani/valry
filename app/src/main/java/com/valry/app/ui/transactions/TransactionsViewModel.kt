package com.valry.app.ui.transactions

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class TransactionsUiState(
    val criteria: TransactionFilterCriteria = TransactionFilterCriteria(),
    val dailyGroups: List<DailyTransactionGroup> = emptyList(),
    val categories: List<Category> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val filteredCount: Int = 0,
    val filteredExpenseTotal: Long = 0L,
    val filteredIncomeTotal: Long = 0L,
    val hasAnyTransaction: Boolean = false,
    val isLoading: Boolean = true,
) {
    val filteredNetTotal: Long
        get() = filteredIncomeTotal - filteredExpenseTotal
}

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
        transactionRepository.observeAllTransactions(),
        categoryRepository.observeActiveCategories(),
        walletRepository.observeActiveWallets(),
        criteria,
    ) { allTransactions, categories, wallets, currentCriteria ->
        val filtered = TransactionFilterEngine.filterAndSort(
            allTransactions = allTransactions,
            criteria = currentCriteria,
        )
        val dailyGroups = TransactionFilterEngine.groupByDay(
            transactions = filtered,
            sortOrder = currentCriteria.sortOrder,
        )
        val expenseTotal = filtered
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val incomeTotal = filtered
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }

        TransactionsUiState(
            criteria = currentCriteria,
            dailyGroups = dailyGroups,
            categories = categories,
            wallets = wallets,
            filteredCount = filtered.size,
            filteredExpenseTotal = expenseTotal,
            filteredIncomeTotal = incomeTotal,
            hasAnyTransaction = allTransactions.isNotEmpty(),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TransactionsUiState(),
    )

    fun openWithTypeFilter(type: TransactionType) {
        criteria.value = TransactionFilterCriteria(
            typeFilter = type,
        )
    }

    fun applyTypeAndSort(
        typeFilter: TransactionType?,
        sortOrder: TransactionSortOrder,
    ) {
        criteria.value = criteria.value.copy(
            typeFilter = typeFilter,
            sortOrder = sortOrder,
        )
    }

    fun applyCategoryFilter(categoryIds: Set<Long>) {
        criteria.value = criteria.value.copy(categoryIds = categoryIds)
    }

    fun applyPeriodFilter(period: TransactionPeriodFilter) {
        criteria.value = criteria.value.copy(period = period)
    }

    fun applyWalletFilter(walletIds: Set<Long>) {
        criteria.value = criteria.value.copy(walletIds = walletIds)
    }

    fun updateSearchQuery(query: String) {
        criteria.value = criteria.value.copy(searchQuery = query)
    }

    fun resetAllFilters() {
        criteria.value = TransactionFilterCriteria()
    }

    fun openWithCategoryFilter(categoryId: Long, type: TransactionType) {
        criteria.value = TransactionFilterCriteria(
            period = TransactionPeriodFilter.All,
            typeFilter = type,
            categoryIds = setOf(categoryId),
        )
    }

    fun openWithWalletFilter(walletId: Long) {
        criteria.value = TransactionFilterCriteria(
            period = TransactionPeriodFilter.All,
            walletIds = setOf(walletId),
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
        val toRestore = lastDeletedTransaction ?: return
        lastDeletedTransaction = null
        viewModelScope.launch {
            transactionRepository.restoreTransaction(toRestore)
        }
    }
}
