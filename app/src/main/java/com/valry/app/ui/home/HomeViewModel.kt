package com.valry.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.analytics.SpendingAnalyticsCalculator
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.SpendingAnalytics
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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

private data class HomePeriodQuery(
    val period: AnalyticsPeriod,
    val anchorMonth: YearMonth,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val label: String,
)

@Immutable
data class HomeUiState(
    val period: AnalyticsPeriod = AnalyticsPeriod.MONTH,
    val anchorMonth: YearMonth = YearMonth.now(),
    val periodLabel: String = DateRangeHelper.formatMonthYear(YearMonth.now()),
    val canAdvanceMonth: Boolean = false,
    val focusType: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val totalWalletBalance: Long = 0L,
    val summary: CashflowSummary = CashflowSummary(),
    val analytics: SpendingAnalytics = SpendingAnalyticsCalculator.calculate(
        transactions = emptyList(),
        period = AnalyticsPeriod.MONTH,
        focusType = TransactionType.EXPENSE,
        startEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).start,
        endEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).endInclusive,
    ),
    val hasAnyTransactionsInLedger: Boolean = false,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(AnalyticsPeriod.MONTH)
    private val anchorMonth = MutableStateFlow(YearMonth.now())
    private val focusType = MutableStateFlow(TransactionType.EXPENSE)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
            walletRepository.ensureSeeded()
        }
    }

    private val periodQueryFlow = combine(selectedPeriod, anchorMonth) { period, month ->
        val today = LocalDate.now()
        val bounds = when (period) {
            AnalyticsPeriod.SEVEN_DAYS -> DateRangeHelper.lastDaysBounds(7L, today)
            AnalyticsPeriod.MONTH -> DateRangeHelper.monthBounds(month)
            AnalyticsPeriod.THREE_MONTHS -> DateRangeHelper.lastThreeMonthsBounds(YearMonth.now())
        }
        val label = when (period) {
            AnalyticsPeriod.SEVEN_DAYS -> "7 Hari Terakhir"
            AnalyticsPeriod.MONTH -> DateRangeHelper.formatMonthYear(month)
            AnalyticsPeriod.THREE_MONTHS -> "3 Bulan Terakhir"
        }
        HomePeriodQuery(
            period = period,
            anchorMonth = month,
            startEpochDay = bounds.start,
            endEpochDay = bounds.endInclusive,
            label = label,
        )
    }

    private val periodTransactionsFlow = periodQueryFlow.flatMapLatest { query ->
        transactionRepository.observeTransactionsInRange(
            startEpochDay = query.startEpochDay,
            endEpochDay = query.endEpochDay,
        )
    }

    private val hasAnyTransactionsFlow = transactionRepository.observeAllTransactions()
        .map { it.isNotEmpty() }

    private val totalWalletBalanceFlow = walletRepository.observeWalletSummaries()
        .map { summaries -> summaries.sumOf { it.currentBalance } }

    val uiState: StateFlow<HomeUiState> = combine(
        periodQueryFlow,
        focusType,
        selectedCategoryId,
        periodTransactionsFlow,
        totalWalletBalanceFlow,
        hasAnyTransactionsFlow,
    ) { values ->
        val query = values[0] as HomePeriodQuery
        val type = values[1] as TransactionType
        val catId = values[2] as Long?
        @Suppress("UNCHECKED_CAST")
        val transactions = values[3] as List<com.valry.app.domain.model.Transaction>
        val totalBalance = values[4] as Long
        val hasAny = values[5] as Boolean

        val today = LocalDate.now()
        val currentMonth = YearMonth.now()
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val elapsedDays = when (query.period) {
            AnalyticsPeriod.SEVEN_DAYS -> 7L
            AnalyticsPeriod.MONTH -> when {
                query.anchorMonth == currentMonth -> today.dayOfMonth.toLong()
                query.anchorMonth.isBefore(currentMonth) -> query.anchorMonth.lengthOfMonth().toLong()
                else -> 1L
            }
            AnalyticsPeriod.THREE_MONTHS -> (query.endEpochDay - query.startEpochDay + 1L)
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

        HomeUiState(
            period = query.period,
            anchorMonth = query.anchorMonth,
            periodLabel = query.label,
            canAdvanceMonth = query.anchorMonth.isBefore(currentMonth),
            focusType = type,
            selectedCategoryId = validSelectedCategoryId,
            totalWalletBalance = totalBalance,
            summary = CashflowSummary(
                totalExpense = totalExpense,
                totalIncome = totalIncome,
                netBalance = netBalance,
                dailyAverageExpense = dailyAverage,
                expenseRatio = ratio,
            ),
            analytics = analytics,
            hasAnyTransactionsInLedger = hasAny,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HomeUiState(),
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

    fun loadSampleData() {
        viewModelScope.launch {
            anchorMonth.value = YearMonth.now()
            selectedPeriod.value = AnalyticsPeriod.MONTH
            transactionRepository.seedSampleTransactionsIfEmpty()
        }
    }
}
