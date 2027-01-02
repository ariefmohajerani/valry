package com.valry.app.ui.planning

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.designsystem.component.formatInsufficientBalanceMessage
import com.valry.app.core.reminder.BillReminderScheduler
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.PlanningRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.PlanningSection
import com.valry.app.domain.model.SavingGoal
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.wallet.BalanceRejectionReason
import com.valry.app.domain.wallet.TransferCategoryResolver
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

@Immutable
data class PlanningUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedMonthLabel: String = DateRangeHelper.formatMonthYear(YearMonth.now()),
    val selectedSection: PlanningSection = PlanningSection.BUDGET,
    val budgetOverview: BudgetOverview = BudgetOverview(),
    val bills: List<PlannedBill> = emptyList(),
    val savingGoals: List<SavingGoal> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val isLoading: Boolean = true,
) {
    val activeActionLabel: String
        get() = when (selectedSection) {
            PlanningSection.BUDGET -> "Atur Anggaran"
            PlanningSection.BILLS -> "Tambah Tagihan"
            PlanningSection.GOALS -> "Tambah Tujuan"
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanningViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val planningRepository: PlanningRepository,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedSection = MutableStateFlow(PlanningSection.BUDGET)

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
            walletRepository.ensureSeeded()
        }
    }

    private val budgetOverviewFlow = selectedMonth.flatMapLatest { month ->
        planningRepository.observeBudgetOverview(month)
    }

    private val billsFlow = selectedMonth.flatMapLatest { month ->
        planningRepository.observeBillsForMonth(month)
    }

    val uiState: StateFlow<PlanningUiState> = combine(
        selectedMonth,
        selectedSection,
        budgetOverviewFlow,
        billsFlow,
        planningRepository.observeSavingGoals(),
        categoryRepository.observeActiveCategories(),
        walletRepository.observeActiveWallets(),
    ) { values ->
        val month = values[0] as YearMonth
        val section = values[1] as PlanningSection
        val overview = values[2] as BudgetOverview
        @Suppress("UNCHECKED_CAST")
        val bills = values[3] as List<PlannedBill>
        @Suppress("UNCHECKED_CAST")
        val goals = values[4] as List<SavingGoal>
        @Suppress("UNCHECKED_CAST")
        val categories = values[5] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val wallets = values[6] as List<Wallet>

        PlanningUiState(
            selectedMonth = month,
            selectedMonthLabel = DateRangeHelper.formatMonthYear(month),
            selectedSection = section,
            budgetOverview = overview,
            bills = bills,
            savingGoals = goals,
            expenseCategories = categories.filter {
                it.type == TransactionType.EXPENSE && !TransferCategoryResolver.isTransferCategory(it)
            },
            wallets = wallets,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PlanningUiState(),
    )

    fun selectSection(section: PlanningSection) {
        selectedSection.value = section
    }

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun saveBudget(
        categoryId: Long?,
        limitAmount: Long,
        onSaved: () -> Unit,
    ) {
        if (limitAmount <= 0L) return
        viewModelScope.launch {
            planningRepository.upsertBudget(
                yearMonth = selectedMonth.value,
                categoryId = categoryId,
                limitAmount = limitAmount,
            )
            onSaved()
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            planningRepository.deleteBudget(budgetId)
        }
    }

    fun saveBill(
        editingBill: PlannedBill?,
        title: String,
        amount: Long,
        categoryId: Long,
        dueEpochDay: Long,
        recurrence: BillRecurrence = BillRecurrence.ONCE,
        reminderDaysBefore: Int = -1,
        onSaved: () -> Unit,
    ) {
        if (title.isBlank() || amount <= 0L) return
        viewModelScope.launch {
            planningRepository.upsertBill(
                id = editingBill?.id ?: 0L,
                title = title,
                amount = amount,
                categoryId = categoryId,
                dueEpochDay = dueEpochDay,
                isPaid = editingBill?.isPaid ?: false,
                paidTransactionId = editingBill?.paidTransactionId,
                recurrence = recurrence,
                reminderDaysBefore = reminderDaysBefore,
            )
            BillReminderScheduler.syncScheduleAsync(appContext)
            onSaved()
        }
    }

    fun toggleBillPaid(
        bill: PlannedBill,
        walletId: Long?,
        isEnglish: Boolean = false,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            if (bill.isPaid) {
                planningRepository.markBillUnpaid(bill)
                BillReminderScheduler.syncScheduleAsync(appContext)
                onMessage(
                    if (isEnglish) "Bill \"${bill.title}\" marked as unpaid"
                    else "Status tagihan \"${bill.title}\" diubah ke belum bayar",
                )
            } else {
                val summaries = walletRepository.observeWalletSummaries().first()
                val resolvedWalletId = walletId ?: summaries.firstOrNull()?.wallet?.id
                val walletSummary = resolvedWalletId?.let { id ->
                    summaries.firstOrNull { it.wallet.id == id }
                }
                val balanceCheck = WalletBalanceValidator.validateExpense(
                    walletSummary = walletSummary,
                    amount = bill.amount,
                    reason = BalanceRejectionReason.BILL_PAYMENT_OUTFLOW,
                )
                if (balanceCheck is WalletBalanceCheck.InsufficientBalance) {
                    onMessage(formatInsufficientBalanceMessage(balanceCheck, isEnglish = isEnglish))
                    return@launch
                }
                val result = planningRepository.markBillPaid(bill, resolvedWalletId)
                BillReminderScheduler.syncScheduleAsync(appContext)
                onMessage(
                    when {
                        result.nextRecurringBillId != null && isEnglish ->
                            "Bill \"${bill.title}\" marked paid and next cycle scheduled"
                        result.nextRecurringBillId != null ->
                            "Tagihan \"${bill.title}\" lunas dan jadwal periode berikutnya dibuat"
                        isEnglish ->
                            "Bill \"${bill.title}\" marked as paid and logged"
                        else ->
                            "Tagihan \"${bill.title}\" ditandai lunas dan dicatat ke transaksi"
                    },
                )
            }
        }
    }

    fun deleteBill(billId: Long) {
        viewModelScope.launch {
            planningRepository.deleteBill(billId)
            BillReminderScheduler.syncScheduleAsync(appContext)
        }
    }

    fun saveGoal(
        editingGoal: SavingGoal?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        iconKey: String,
        colorKey: String,
        targetEpochDay: Long?,
        onSaved: () -> Unit,
    ) {
        if (title.isBlank() || targetAmount <= 0L) return
        viewModelScope.launch {
            planningRepository.upsertSavingGoal(
                id = editingGoal?.id ?: 0L,
                title = title,
                targetAmount = targetAmount,
                currentAmount = currentAmount,
                iconKey = iconKey,
                colorKey = colorKey,
                targetEpochDay = targetEpochDay,
                createdAtMillis = editingGoal?.createdAtMillis ?: System.currentTimeMillis(),
            )
            onSaved()
        }
    }

    fun addGoalDeposit(goalId: Long, amount: Long, onSuccess: () -> Unit) {
        if (amount <= 0L) return
        viewModelScope.launch {
            planningRepository.addGoalContribution(goalId, amount)
            onSuccess()
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            planningRepository.deleteSavingGoal(goalId)
        }
    }
}
