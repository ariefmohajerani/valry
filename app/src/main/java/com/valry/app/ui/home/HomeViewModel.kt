package com.valry.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.GeminiFinancialAdvisorRepository
import com.valry.app.data.repository.GeminiStreamEvent
import com.valry.app.data.repository.PlanningRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.ai.BillFact
import com.valry.app.domain.ai.CategoryFact
import com.valry.app.domain.ai.FinancialAdvisorSnapshot
import com.valry.app.domain.ai.GeminiAnalysisLens
import com.valry.app.domain.ai.GeminiAnalysisSource
import com.valry.app.domain.ai.GoalFact
import com.valry.app.domain.analytics.SpendingAnalyticsCalculator
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.SavingGoal
import com.valry.app.domain.model.SpendingAnalytics
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.wallet.TransferCategoryResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt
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

sealed interface GeminiAnalysisStatus {
    data object Idle : GeminiAnalysisStatus
    data object Loading : GeminiAnalysisStatus
    data class Streaming(
        val text: String,
        val modelLabel: String,
    ) : GeminiAnalysisStatus

    data class Ready(
        val text: String,
        val source: GeminiAnalysisSource,
        val modelLabel: String,
        val generatedAtMillis: Long,
        val notice: String? = null,
    ) : GeminiAnalysisStatus

    data object EmptyLedger : GeminiAnalysisStatus
}

@Immutable
data class GeminiAnalysisUiState(
    val selectedLens: GeminiAnalysisLens = GeminiAnalysisLens.CASHFLOW_HEALTH,
    val status: GeminiAnalysisStatus = GeminiAnalysisStatus.Idle,
)

private data class HomePeriodQuery(
    val period: AnalyticsPeriod,
    val anchorMonth: YearMonth,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val label: String,
)

private data class AdvisorContextBundle(
    val rollingSevenDayTxs: List<Transaction>,
    val previousSevenDayTxs: List<Transaction>,
    val budgetOverview: BudgetOverview,
    val bills: List<PlannedBill>,
    val goals: List<SavingGoal>,
)

enum class HomeAnalyticsTab {
    TREND,
    CATEGORY,
}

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
    val advisorSnapshot: FinancialAdvisorSnapshot = FinancialAdvisorSnapshot(),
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
    private val geminiAdvisorRepository: GeminiFinancialAdvisorRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(AnalyticsPeriod.MONTH)
    private val anchorMonth = MutableStateFlow(YearMonth.now())
    private val focusMode = MutableStateFlow(AnalyticsFocusMode.EXPENSE)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val selectedTotalSliceType = MutableStateFlow<TransactionType?>(null)
    private val _analyticsTab = MutableStateFlow(HomeAnalyticsTab.TREND)
    val analyticsTab: StateFlow<HomeAnalyticsTab> = _analyticsTab.asStateFlow()

    private val _geminiAnalysisState = MutableStateFlow(GeminiAnalysisUiState())
    val geminiAnalysisState: StateFlow<GeminiAnalysisUiState> = _geminiAnalysisState.asStateFlow()
    private var geminiJob: Job? = null

    fun selectAnalyticsTab(tab: HomeAnalyticsTab) {
        _analyticsTab.value = tab
    }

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

    private val previousSevenDayTransactionsFlow = periodQueryFlow
        .map { LocalDate.now() }
        .distinctUntilChanged()
        .flatMapLatest { today ->
            val prevEnd = today.minusDays(7L).toEpochDay()
            val prevStart = today.minusDays(13L).toEpochDay()
            transactionRepository.observeTransactionsInRange(
                startEpochDay = prevStart,
                endEpochDay = prevEnd,
            )
        }

    private val currentMonthBudgetFlow = periodQueryFlow
        .map { YearMonth.now() }
        .distinctUntilChanged()
        .flatMapLatest { currentMonth ->
            planningRepository.observeBudgetOverview(currentMonth)
        }

    private val currentMonthBillsFlow = periodQueryFlow
        .map { YearMonth.now() }
        .distinctUntilChanged()
        .flatMapLatest { currentMonth ->
            planningRepository.observeBillsForMonth(currentMonth)
        }

    private val savingGoalsFlow = planningRepository.observeSavingGoals()

    private val advisorContextFlow = combine(
        rollingSevenDayTransactionsFlow,
        previousSevenDayTransactionsFlow,
        currentMonthBudgetFlow,
        currentMonthBillsFlow,
        savingGoalsFlow,
    ) { rollingTxs, previousTxs, budgetOverview, bills, goals ->
        AdvisorContextBundle(
            rollingSevenDayTxs = rollingTxs,
            previousSevenDayTxs = previousTxs,
            budgetOverview = budgetOverview,
            bills = bills,
            goals = goals,
        )
    }

    private val hasAnyTransactionsFlow = transactionRepository.observeAllTransactions()
        .map { it.isNotEmpty() }

    private val walletMetricsFlow = walletRepository.observeWalletSummaries()
        .map { summaries -> summaries.sumOf { it.currentBalance } to summaries.size }

    val uiState: StateFlow<HomeUiState> = combine(
        periodQueryFlow,
        focusMode,
        selectedCategoryId,
        selectedTotalSliceType,
        periodTransactionsFlow,
        walletMetricsFlow,
        hasAnyTransactionsFlow,
        advisorContextFlow,
    ) { values ->
        val query = values[0] as HomePeriodQuery
        val mode = values[1] as AnalyticsFocusMode
        val catId = values[2] as Long?
        val totalSliceType = values[3] as TransactionType?
        @Suppress("UNCHECKED_CAST")
        val transactions = values[4] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val walletMetrics = values[5] as Pair<Long, Int>
        val totalBalance = walletMetrics.first
        val activeWalletCount = walletMetrics.second
        val hasAny = values[6] as Boolean
        val contextBundle = values[7] as AdvisorContextBundle

        val today = LocalDate.now()
        val todayEpochDay = today.toEpochDay()
        val currentMonth = YearMonth.now()
        val cashflowTransactions = transactions.filterNot(TransferCategoryResolver::isInternalTransfer)
        val expenseTransactions = cashflowTransactions.filter { it.type == TransactionType.EXPENSE }
        val totalExpense = expenseTransactions.sumOf { it.amount }
        val totalIncome = cashflowTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

        val rollingCashflowTxs = contextBundle.rollingSevenDayTxs
            .filterNot(TransferCategoryResolver::isInternalTransfer)
        val previousCashflowTxs = contextBundle.previousSevenDayTxs
            .filterNot(TransferCategoryResolver::isInternalTransfer)
        val spentToday = rollingCashflowTxs
            .filter { it.epochDay == todayEpochDay && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val rollingSevenDayExpense = rollingCashflowTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val previousSevenDayExpense = previousCashflowTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val remainingDaysInMonth = (currentMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        val budgetOverview = contextBundle.budgetOverview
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

        val topExpenseCategories = if (totalExpense <= 0L) {
            emptyList()
        } else {
            expenseTransactions
                .groupBy { it.category.id }
                .values
                .map { group ->
                    val amount = group.sumOf { it.amount }
                    val pct = ((amount.toDouble() * 100.0) / totalExpense.toDouble()).roundToInt().coerceIn(0, 100)
                    CategoryFact(
                        name = group.first().category.name,
                        amount = amount,
                        percentage = pct,
                        transactionCount = group.size,
                    )
                }
                .sortedByDescending { it.amount }
                .take(5)
        }

        val upcomingUnpaidBills = contextBundle.bills
            .filter { !it.isPaid }
            .sortedBy { it.dueEpochDay }
            .take(3)
            .map { bill ->
                BillFact(
                    title = bill.title,
                    amount = bill.amount,
                    daysUntilDue = bill.dueEpochDay - todayEpochDay,
                )
            }

        val activeGoals = contextBundle.goals
            .take(3)
            .map { goal ->
                val pct = if (goal.targetAmount <= 0L) {
                    0
                } else {
                    ((goal.currentAmount.toDouble() * 100.0) / goal.targetAmount.toDouble())
                        .roundToInt()
                        .coerceIn(0, 100)
                }
                GoalFact(
                    title = goal.title,
                    currentAmount = goal.currentAmount,
                    targetAmount = goal.targetAmount,
                    progressPercent = pct,
                )
            }

        val savingsRatePercent = if (totalIncome <= 0L) {
            0
        } else {
            ((netBalance.toDouble() * 100.0) / totalIncome.toDouble()).roundToInt()
        }

        val advisorSnapshot = FinancialAdvisorSnapshot(
            period = query.period,
            periodLabel = query.label,
            todayDateLabel = DateRangeHelper.formatFullDayAndDate(today),
            remainingDaysInMonth = remainingDaysInMonth,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netBalance = netBalance,
            savingsRatePercent = savingsRatePercent,
            dailyAverageExpense = dailyAverage,
            totalWalletBalance = totalBalance,
            activeWalletCount = activeWalletCount,
            todaySpent = spentToday,
            todaySafeLimit = todayGuardrail.dailySafeLimit,
            todayBrakeLevel = todayGuardrail.level,
            monthlyBudgetLimit = budgetOverview.totalBudget,
            monthlyBudgetSpent = budgetOverview.totalSpent,
            monthlyBudgetRemaining = budgetOverview.remainingBudget,
            rollingSevenDayExpense = rollingSevenDayExpense,
            previousSevenDayExpense = previousSevenDayExpense,
            topExpenseCategories = topExpenseCategories,
            upcomingUnpaidBills = upcomingUnpaidBills,
            activeGoals = activeGoals,
            hasAnyTransactionsInLedger = hasAny,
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
            advisorSnapshot = advisorSnapshot,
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

    fun requestGeminiAnalysis(
        displayName: String,
        language: ValryLanguage,
        localizedPeriodLabel: String = "",
        lens: GeminiAnalysisLens = _geminiAnalysisState.value.selectedLens,
        forceRefresh: Boolean = false,
    ) {
        val current = uiState.value
        if (!current.hasAnyTransactionsInLedger) {
            geminiJob?.cancel()
            _geminiAnalysisState.value = GeminiAnalysisUiState(
                selectedLens = lens,
                status = GeminiAnalysisStatus.EmptyLedger,
            )
            return
        }

        val todayLabel = DateRangeHelper.formatFullDayAndDate(LocalDate.now(), language)
        val enrichedSnapshot = current.advisorSnapshot.withPresentation(
            displayName = displayName,
            language = language,
            localizedPeriodLabel = localizedPeriodLabel.ifBlank { current.periodLabel },
            todayDateLabel = todayLabel,
        )

        geminiJob?.cancel()
        _geminiAnalysisState.value = GeminiAnalysisUiState(
            selectedLens = lens,
            status = GeminiAnalysisStatus.Loading,
        )
        geminiJob = viewModelScope.launch {
            geminiAdvisorRepository.observeAnalysis(
                snapshot = enrichedSnapshot,
                lens = lens,
                forceRefresh = forceRefresh,
            ).collect { event ->
                val nextStatus = when (event) {
                    is GeminiStreamEvent.Partial -> GeminiAnalysisStatus.Streaming(
                        text = event.text,
                        modelLabel = event.modelLabel,
                    )
                    is GeminiStreamEvent.Completed -> GeminiAnalysisStatus.Ready(
                        text = event.text,
                        source = event.source,
                        modelLabel = event.modelLabel,
                        generatedAtMillis = event.generatedAtMillis,
                        notice = event.notice,
                    )
                }
                _geminiAnalysisState.value = GeminiAnalysisUiState(
                    selectedLens = lens,
                    status = nextStatus,
                )
            }
        }
    }

    fun selectGeminiLens(
        lens: GeminiAnalysisLens,
        displayName: String,
        language: ValryLanguage,
        localizedPeriodLabel: String = "",
    ) {
        requestGeminiAnalysis(
            displayName = displayName,
            language = language,
            localizedPeriodLabel = localizedPeriodLabel,
            lens = lens,
            forceRefresh = false,
        )
    }

    fun loadSampleData() {
        viewModelScope.launch {
            anchorMonth.value = YearMonth.now()
            selectedPeriod.value = AnalyticsPeriod.MONTH
            transactionRepository.seedSampleTransactionsIfEmpty()
        }
    }
}
