package com.valry.app.ui.analytics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.domain.analytics.SpendingAnalyticsCalculator
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.SpendingAnalytics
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

private data class PeriodQuery(
    val period: AnalyticsPeriod,
    val anchorMonth: YearMonth,
    val startEpochDay: Long,
    val endEpochDay: Long,
)

@Immutable
data class AnalyticsUiState(
    val period: AnalyticsPeriod = AnalyticsPeriod.MONTH,
    val anchorMonth: YearMonth = YearMonth.now(),
    val anchorMonthLabel: String = DateRangeHelper.formatMonthYear(YearMonth.now()),
    val canAdvanceMonth: Boolean = false,
    val focusType: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val analytics: SpendingAnalytics = SpendingAnalyticsCalculator.calculate(
        transactions = emptyList(),
        period = AnalyticsPeriod.MONTH,
        focusType = TransactionType.EXPENSE,
        startEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).start,
        endEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).endInclusive,
    ),
    val highlightedTransactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(AnalyticsPeriod.MONTH)
    private val anchorMonth = MutableStateFlow(YearMonth.now())
    private val focusType = MutableStateFlow(TransactionType.EXPENSE)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
        }
    }

    private val periodQueryFlow = combine(selectedPeriod, anchorMonth) { period, month ->
        val today = LocalDate.now()
        val bounds = when (period) {
            AnalyticsPeriod.SEVEN_DAYS -> DateRangeHelper.lastDaysBounds(7L, today)
            AnalyticsPeriod.MONTH -> DateRangeHelper.monthBounds(month)
            AnalyticsPeriod.THREE_MONTHS -> DateRangeHelper.lastThreeMonthsBounds(YearMonth.now())
        }
        PeriodQuery(
            period = period,
            anchorMonth = month,
            startEpochDay = bounds.start,
            endEpochDay = bounds.endInclusive,
        )
    }

    private val transactionsFlow = periodQueryFlow.flatMapLatest { query ->
        transactionRepository.observeTransactionsInRange(
            startEpochDay = query.startEpochDay,
            endEpochDay = query.endEpochDay,
        )
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        periodQueryFlow,
        focusType,
        selectedCategoryId,
        transactionsFlow,
    ) { query, type, catId, transactions ->
        val analytics = SpendingAnalyticsCalculator.calculate(
            transactions = transactions,
            period = query.period,
            focusType = type,
            startEpochDay = query.startEpochDay,
            endEpochDay = query.endEpochDay,
        )

        val validSelectedCategoryId = catId?.takeIf { id ->
            analytics.categorySlices.any { it.category.id == id }
        }

        val highlighted = if (validSelectedCategoryId == null) {
            emptyList()
        } else {
            transactions.filter {
                it.type == type && it.category.id == validSelectedCategoryId
            }
        }

        AnalyticsUiState(
            period = query.period,
            anchorMonth = query.anchorMonth,
            anchorMonthLabel = DateRangeHelper.formatMonthYear(query.anchorMonth),
            canAdvanceMonth = query.anchorMonth.isBefore(YearMonth.now()),
            focusType = type,
            selectedCategoryId = validSelectedCategoryId,
            analytics = analytics,
            highlightedTransactions = highlighted,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState(),
    )

    fun selectPeriod(period: AnalyticsPeriod) {
        selectedPeriod.value = period
        selectedCategoryId.value = null
    }

    fun selectFocusType(type: TransactionType) {
        if (focusType.value != type) {
            focusType.value = type
            selectedCategoryId.value = null
        }
    }

    fun previousMonth() {
        anchorMonth.value = anchorMonth.value.minusMonths(1)
        selectedCategoryId.value = null
    }

    fun nextMonth() {
        val currentMonth = YearMonth.now()
        if (anchorMonth.value.isBefore(currentMonth)) {
            anchorMonth.value = anchorMonth.value.plusMonths(1)
            selectedCategoryId.value = null
        }
    }

    fun toggleCategorySelection(categoryId: Long?) {
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
    }
}
