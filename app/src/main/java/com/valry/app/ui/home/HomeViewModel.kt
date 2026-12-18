package com.valry.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.PlanningRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.analytics.SpendingAnalyticsCalculator
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.SpendingAnalytics
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToLong

enum class SpendingBrakeSource {
    MONTHLY_BUDGET,
    ROLLING_7_DAY_PACE,
}

enum class SpendingBrakeLevel {
    SAFE,
    CAUTION,
    OVER_LIMIT,
}

@Immutable
data class TodaySpendingGuardrail(
    val spentToday: Long = 0L,
    val dailySafeLimit: Long = 0L,
    val remainingToday: Long = 0L,
    val progress: Float = 0f,
    val source: SpendingBrakeSource = SpendingBrakeSource.ROLLING_7_DAY_PACE,
    val level: SpendingBrakeLevel = SpendingBrakeLevel.SAFE,
)

fun calculateTodaySpendingGuardrail(
    spentToday: Long,
    totalMonthlyBudget: Long,
    spentBeforeTodayThisMonth: Long,
    rollingSevenDayExpense: Long,
    remainingDaysInMonthIncludingToday: Int,
): TodaySpendingGuardrail {
    val safeSpentToday = spentToday.coerceAtLeast(0L)
    val safeDaysRemaining = remainingDaysInMonthIncludingToday.coerceAtLeast(1)

    if (totalMonthlyBudget > 0L) {
        val remainingMonthPool = (totalMonthlyBudget - spentBeforeTodayThisMonth.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val dailySafeLimit = if (remainingMonthPool == 0L) {
            0L
        } else {
            (remainingMonthPool.toDouble() / safeDaysRemaining.toDouble()).roundToLong()
        }
        val remainingToday = dailySafeLimit - safeSpentToday
        val progress = when {
            dailySafeLimit <= 0L -> if (safeSpentToday > 0L) 1.5f else 0f
            else -> (safeSpentToday.toFloat() / dailySafeLimit.toFloat()).coerceAtLeast(0f)
        }
        val level = when {
            dailySafeLimit <= 0L -> if (safeSpentToday > 0L) SpendingBrakeLevel.OVER_LIMIT else SpendingBrakeLevel.SAFE
            safeSpentToday > dailySafeLimit -> SpendingBrakeLevel.OVER_LIMIT
            progress >= 0.80f -> SpendingBrakeLevel.CAUTION
            else -> SpendingBrakeLevel.SAFE
        }
        return TodaySpendingGuardrail(
            spentToday = safeSpentToday,
            dailySafeLimit = dailySafeLimit,
            remainingToday = remainingToday,
            progress = progress,
            source = SpendingBrakeSource.MONTHLY_BUDGET,
            level = level,
        )
    }

    val safeRollingExpense = rollingSevenDayExpense.coerceAtLeast(0L)
    val dailySafeLimit = if (safeRollingExpense == 0L) {
        0L
    } else {
        (safeRollingExpense.toDouble() / 7.0).roundToLong()
    }
    val remainingToday = dailySafeLimit - safeSpentToday
    val progress = if (dailySafeLimit <= 0L) {
        0f
    } else {
        (safeSpentToday.toFloat() / dailySafeLimit.toFloat()).coerceAtLeast(0f)
    }
    val level = when {
        dailySafeLimit <= 0L -> SpendingBrakeLevel.SAFE
        safeSpentToday > dailySafeLimit -> SpendingBrakeLevel.OVER_LIMIT
        progress >= 0.80f -> SpendingBrakeLevel.CAUTION
        else -> SpendingBrakeLevel.SAFE
    }
    return TodaySpendingGuardrail(
        spentToday = safeSpentToday,
        dailySafeLimit = dailySafeLimit,
        remainingToday = remainingToday,
        progress = progress,
        source = SpendingBrakeSource.ROLLING_7_DAY_PACE,
        level = level,
    )
}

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
    val focusMode: AnalyticsFocusMode = AnalyticsFocusMode.EXPENSE,
    val selectedCategoryId: Long? = null,
    val selectedTotalSliceType: TransactionType? = null,
    val totalWalletBalance: Long = 0L,
    val todaySummaryExpense: Long = 0L,
    val todayGuardrail: TodaySpendingGuardrail = TodaySpendingGuardrail(),
    val summary: CashflowSummary = CashflowSummary(),
    val analytics: SpendingAnalytics = SpendingAnalyticsCalculator.calculate(
        transactions = emptyList(),
        period = AnalyticsPeriod.MONTH,
        focusType = TransactionType.EXPENSE,
        startEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).start,
        endEpochDay = DateRangeHelper.monthBounds(YearMonth.now()).endInclusive,
        focusMode = AnalyticsFocusMode.EXPENSE,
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
    private val planningRepository: PlanningRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(AnalyticsPeriod.MONTH)
    private val anchorMonth = MutableStateFlow(YearMonth.now())
    private val focusMode = MutableStateFlow(AnalyticsFocusMode.EXPENSE)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val selectedTotalSliceType = MutableStateFlow<TransactionType?>(null)

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
            walletRepository.ensureSeeded()
        }
    }

    private val periodQueryFlow = combine(selectedPeriod, anchorMonth) { period, month ->
        val today = LocalDate.now()
        val bounds = when (period) {
            AnalyticsPeriod.TODAY -> DateRangeHelper.todayBounds(today)
            AnalyticsPeriod.SEVEN_DAYS -> DateRangeHelper.lastDaysBounds(7L, today)
            AnalyticsPeriod.MONTH -> DateRangeHelper.monthBounds(month)
            AnalyticsPeriod.THREE_MONTHS -> DateRangeHelper.lastThreeMonthsBounds(YearMonth.now())
        }
        val label = when (period) {
            AnalyticsPeriod.TODAY -> "Hari Ini"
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

    private val rollingSevenDayTransactionsFlow = periodQueryFlow
        .map { LocalDate.now() }
        .distinctUntilChanged()
        .flatMapLatest { today ->
            val bounds = DateRangeHelper.lastDaysBounds(7L, today)
            transactionRepository.observeTransactionsInRange(
                startEpochDay = bounds.start,
                endEpochDay = bounds.endInclusive,
            )
        }

    private val currentMonthBudgetFlow = periodQueryFlow
        .map { YearMonth.now() }
        .distinctUntilChanged()
        .flatMapLatest { currentMonth ->
            planningRepository.observeBudgetOverview(currentMonth)
        }

    private val hasAnyTransactionsFlow = transactionRepository.observeAllTransactions()
        .map { it.isNotEmpty() }

    private val totalWalletBalanceFlow = walletRepository.observeWalletSummaries()
        .map { summaries -> summaries.sumOf { it.currentBalance } }

    val uiState: StateFlow<HomeUiState> = combine(
        periodQueryFlow,
        focusMode,
        selectedCategoryId,
        selectedTotalSliceType,
        periodTransactionsFlow,
        totalWalletBalanceFlow,
        hasAnyTransactionsFlow,
        rollingSevenDayTransactionsFlow,
        currentMonthBudgetFlow,
    ) { values ->
        val query = values[0] as HomePeriodQuery
        val mode = values[1] as AnalyticsFocusMode
        val catId = values[2] as Long?
        val totalSliceType = values[3] as TransactionType?
        @Suppress("UNCHECKED_CAST")
        val transactions = values[4] as List<Transaction>
        val totalBalance = values[5] as Long
        val hasAny = values[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val rollingSevenDayTxs = values[7] as List<Transaction>
        val budgetOverview = values[8] as BudgetOverview

        val today = LocalDate.now()
        val todayEpochDay = today.toEpochDay()
        val currentMonth = YearMonth.now()
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val spentToday = rollingSevenDayTxs
            .filter { it.epochDay == todayEpochDay && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val rollingSevenDayExpense = rollingSevenDayTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val remainingDaysInMonth = (currentMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        val todayGuardrail = calculateTodaySpendingGuardrail(
            spentToday = spentToday,
            totalMonthlyBudget = budgetOverview.totalBudget,
            spentBeforeTodayThisMonth = (budgetOverview.totalSpent - spentToday).coerceAtLeast(0L),
            rollingSevenDayExpense = rollingSevenDayExpense,
            remainingDaysInMonthIncludingToday = remainingDaysInMonth,
        )

        val elapsedDays = when (query.period) {
            AnalyticsPeriod.TODAY -> 1L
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

        val resolvedFocusType = mode.toTransactionTypeOrNull() ?: TransactionType.EXPENSE
        val analytics = SpendingAnalyticsCalculator.calculate(
            transactions = transactions,
            period = query.period,
            focusType = resolvedFocusType,
            startEpochDay = query.startEpochDay,
            endEpochDay = query.endEpochDay,
            todayEpochDay = todayEpochDay,
            focusMode = mode,
        )

        val validSelectedCategoryId = catId?.takeIf { id ->
            analytics.categorySlices.any { it.category.id == id }
        }
        val validTotalSlice = if (mode == AnalyticsFocusMode.TOTAL) totalSliceType else null

        HomeUiState(
            period = query.period,
            anchorMonth = query.anchorMonth,
            periodLabel = query.label,
            canAdvanceMonth = query.anchorMonth.isBefore(currentMonth),
            focusType = resolvedFocusType,
            focusMode = mode,
            selectedCategoryId = validSelectedCategoryId,
            selectedTotalSliceType = validTotalSlice,
            totalWalletBalance = totalBalance,
            todaySummaryExpense = spentToday,
            todayGuardrail = todayGuardrail,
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
        selectedTotalSliceType.value = null
    }

    fun selectFocusMode(mode: AnalyticsFocusMode) {
        if (focusMode.value != mode) {
            focusMode.value = mode
            selectedCategoryId.value = null
            selectedTotalSliceType.value = null
        }
    }

    fun selectFocusType(type: TransactionType) {
        selectFocusMode(AnalyticsFocusMode.fromTransactionType(type))
    }

    fun previousMonth() {
        anchorMonth.value = anchorMonth.value.minusMonths(1)
        selectedCategoryId.value = null
        selectedTotalSliceType.value = null
    }

    fun nextMonth() {
        val currentMonth = YearMonth.now()
        if (anchorMonth.value.isBefore(currentMonth)) {
            anchorMonth.value = anchorMonth.value.plusMonths(1)
            selectedCategoryId.value = null
            selectedTotalSliceType.value = null
        }
    }

    fun toggleCategorySelection(categoryId: Long?) {
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
    }

    fun toggleTotalSliceSelection(type: TransactionType?) {
        selectedTotalSliceType.value = if (selectedTotalSliceType.value == type) null else type
    }

    fun loadSampleData() {
        viewModelScope.launch {
            anchorMonth.value = YearMonth.now()
            selectedPeriod.value = AnalyticsPeriod.MONTH
            transactionRepository.seedSampleTransactionsIfEmpty()
        }
    }
}
