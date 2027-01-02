package com.valry.app.data.repository

import com.valry.app.core.util.DateRangeHelper
import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.BudgetOverview
import com.valry.app.domain.model.CategoryBudget
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.SavingGoal
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.planning.BillRecurrenceCalculator
import com.valry.app.domain.wallet.TransferCategoryResolver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

data class MarkBillPaidResult(
    val transactionId: Long?,
    val nextRecurringBillId: Long? = null,
)

@Singleton
class PlanningRepository @Inject constructor(
    private val planningDao: PlanningDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val walletRepository: WalletRepository,
    private val syncOutboxHelper: SyncOutboxHelper,
) {

    fun observeBudgetOverview(yearMonth: YearMonth): Flow<BudgetOverview> {
        val monthKey = yearMonth.toString()
        val bounds = DateRangeHelper.monthBounds(yearMonth)
        return combine(
            planningDao.observeBudgetsForMonth(monthKey),
            categoryDao.observeAllCategories(),
            transactionDao.observeTransactionsInRange(bounds.start, bounds.endInclusive),
        ) { budgetEntities, categories, monthTxs ->
            val categoryMap = categories.associateBy { it.id }
            val expenses = monthTxs.filter { tx ->
                tx.transaction.type == TransactionType.EXPENSE &&
                    !TransferCategoryResolver.isInternalTransfer(tx)
            }
            val totalSpent = expenses.sumOf { it.transaction.amount }
            val spentByCategory = expenses
                .groupBy { it.transaction.categoryId }
                .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }

            val overallEntity = budgetEntities.firstOrNull { it.categoryId == null }
            val categoryBudgets = budgetEntities
                .filter { it.categoryId != null }
                .mapNotNull { entity ->
                    val cat = entity.categoryId?.let { categoryMap[it] }?.toDomain() ?: return@mapNotNull null
                    CategoryBudget(
                        id = entity.id,
                        yearMonth = monthKey,
                        category = cat,
                        limitAmount = entity.limitAmount,
                        spentAmount = spentByCategory[cat.id] ?: 0L,
                    )
                }

            val totalBudget = overallEntity?.limitAmount ?: categoryBudgets.sumOf { it.limitAmount }
            val remainingBudget = totalBudget - totalSpent
            val progress = if (totalBudget <= 0L) 0f else (totalSpent.toFloat() / totalBudget.toFloat())

            BudgetOverview(
                totalBudget = totalBudget,
                totalSpent = totalSpent,
                remainingBudget = remainingBudget,
                progress = progress,
                overallLimitId = overallEntity?.id,
                overallLimitAmount = overallEntity?.limitAmount,
                categoryBudgets = categoryBudgets,
            )
        }
    }

    suspend fun upsertBudget(
        yearMonth: YearMonth,
        categoryId: Long?,
        limitAmount: Long,
    ): Long {
        val monthKey = yearMonth.toString()
        val existing = if (categoryId == null) {
            planningDao.getOverallBudget(monthKey)
        } else {
            planningDao.getCategoryBudget(monthKey, categoryId)
        }
        val assignedId = existing?.id ?: SyncIdGenerator.nextId()
        if (existing != null) {
            planningDao.updateBudget(existing.copy(limitAmount = limitAmount))
        } else {
            planningDao.insertBudget(
                BudgetEntity(
                    id = assignedId,
                    yearMonth = monthKey,
                    categoryId = categoryId,
                    limitAmount = limitAmount,
                ),
            )
        }
        syncOutboxHelper.recordUpsert(SyncEntityType.BUDGET, assignedId)
        return assignedId
    }

    suspend fun deleteBudget(budgetId: Long) {
        planningDao.deleteBudgetById(budgetId)
        syncOutboxHelper.recordDelete(SyncEntityType.BUDGET, budgetId)
    }

    fun observeBillsForMonth(yearMonth: YearMonth): Flow<List<PlannedBill>> {
        val bounds = DateRangeHelper.monthBounds(yearMonth)
        return planningDao.observeBillsInRange(bounds.start, bounds.endInclusive)
            .map { rows -> rows.map { it.toDomain() } }
    }

    suspend fun upsertBill(
        id: Long = 0L,
        title: String,
        amount: Long,
        categoryId: Long,
        dueEpochDay: Long,
        isPaid: Boolean = false,
        paidTransactionId: Long? = null,
        recurrence: BillRecurrence = BillRecurrence.ONCE,
        reminderDaysBefore: Int = -1,
    ): Long {
        val assignedId = if (id == 0L) SyncIdGenerator.nextId() else id
        val entity = PlannedBillEntity(
            id = assignedId,
            title = title.trim(),
            amount = amount,
            categoryId = categoryId,
            dueEpochDay = dueEpochDay,
            isPaid = isPaid,
            paidTransactionId = paidTransactionId,
            recurrence = recurrence.wireKey,
            reminderDaysBefore = reminderDaysBefore.coerceIn(-1, 30),
        )
        if (id == 0L) {
            planningDao.insertBill(entity)
        } else {
            planningDao.updateBill(entity)
        }
        syncOutboxHelper.recordUpsert(SyncEntityType.BILL, assignedId)
        return assignedId
    }

    suspend fun markBillPaid(bill: PlannedBill, walletId: Long?): MarkBillPaidResult {
        if (bill.isPaid) return MarkBillPaidResult(transactionId = bill.paidTransactionId)
        walletRepository.ensureSeeded()
        val resolvedWalletId = walletId ?: walletDao.observeActiveWallets().first().firstOrNull()?.id
        val now = System.currentTimeMillis()
        val txId = SyncIdGenerator.nextId(nowMillis = now)
        transactionDao.insertTransaction(
            TransactionEntity(
                id = txId,
                amount = bill.amount,
                type = TransactionType.EXPENSE,
                categoryId = bill.category.id,
                walletId = resolvedWalletId,
                note = "Tagihan: ${bill.title}",
                epochDay = LocalDate.now().toEpochDay(),
                createdAtMillis = now,
            ),
        )
        planningDao.updateBill(
            PlannedBillEntity(
                id = bill.id,
                title = bill.title,
                amount = bill.amount,
                categoryId = bill.category.id,
                dueEpochDay = bill.dueEpochDay,
                isPaid = true,
                paidTransactionId = txId,
                recurrence = bill.recurrence.wireKey,
                reminderDaysBefore = bill.reminderDaysBefore,
            ),
        )

        val outboxOps = mutableListOf(
            PendingSyncEntity(SyncEntityType.TRANSACTION, txId, SyncAction.UPSERT, now),
            PendingSyncEntity(SyncEntityType.BILL, bill.id, SyncAction.UPSERT, now + 1L),
        )

        var nextRecurringId: Long? = null
        val nextDueEpochDay = BillRecurrenceCalculator.nextDueEpochDay(
            currentDueEpochDay = bill.dueEpochDay,
            recurrence = bill.recurrence,
        )
        if (nextDueEpochDay != null) {
            val trimmedTitle = bill.title.trim()
            val alreadyExists = planningDao.getAllBillsSnapshot().any { existing ->
                existing.dueEpochDay == nextDueEpochDay &&
                    existing.categoryId == bill.category.id &&
                    existing.title.trim().equals(trimmedTitle, ignoreCase = true)
            }
            if (!alreadyExists) {
                val createdId = SyncIdGenerator.nextId(nowMillis = now + 2L)
                planningDao.insertBill(
                    PlannedBillEntity(
                        id = createdId,
                        title = trimmedTitle,
                        amount = bill.amount,
                        categoryId = bill.category.id,
                        dueEpochDay = nextDueEpochDay,
                        isPaid = false,
                        paidTransactionId = null,
                        recurrence = bill.recurrence.wireKey,
                        reminderDaysBefore = bill.reminderDaysBefore,
                    ),
                )
                outboxOps.add(
                    PendingSyncEntity(SyncEntityType.BILL, createdId, SyncAction.UPSERT, now + 2L),
                )
                nextRecurringId = createdId
            }
        }

        syncOutboxHelper.recordBulkUpserts(outboxOps)
        return MarkBillPaidResult(transactionId = txId, nextRecurringBillId = nextRecurringId)
    }

    suspend fun markBillUnpaid(bill: PlannedBill) {
        planningDao.updateBill(
            PlannedBillEntity(
                id = bill.id,
                title = bill.title,
                amount = bill.amount,
                categoryId = bill.category.id,
                dueEpochDay = bill.dueEpochDay,
                isPaid = false,
                paidTransactionId = null,
                recurrence = bill.recurrence.wireKey,
                reminderDaysBefore = bill.reminderDaysBefore,
            ),
        )
        syncOutboxHelper.recordUpsert(SyncEntityType.BILL, bill.id)
    }

    suspend fun deleteBill(billId: Long) {
        planningDao.deleteBillById(billId)
        syncOutboxHelper.recordDelete(SyncEntityType.BILL, billId)
    }

    fun observeSavingGoals(): Flow<List<SavingGoal>> =
        planningDao.observeSavingGoals().map { list -> list.map { it.toDomain() } }

    suspend fun upsertSavingGoal(
        id: Long = 0L,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        iconKey: String,
        colorKey: String,
        targetEpochDay: Long?,
        createdAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        val assignedId = if (id == 0L) SyncIdGenerator.nextId() else id
        val entity = SavingGoalEntity(
            id = assignedId,
            title = title.trim(),
            targetAmount = targetAmount,
            currentAmount = currentAmount,
            iconKey = iconKey,
            colorKey = colorKey,
            targetEpochDay = targetEpochDay,
            createdAtMillis = createdAtMillis,
        )
        if (id == 0L) {
            planningDao.insertSavingGoal(entity)
        } else {
            planningDao.updateSavingGoal(entity)
        }
        syncOutboxHelper.recordUpsert(SyncEntityType.GOAL, assignedId)
        return assignedId
    }

    suspend fun addGoalContribution(goalId: Long, addedAmount: Long) {
        if (addedAmount <= 0L) return
        val existing = planningDao.getSavingGoalById(goalId) ?: return
        planningDao.updateSavingGoal(
            existing.copy(currentAmount = (existing.currentAmount + addedAmount).coerceAtLeast(0L)),
        )
        syncOutboxHelper.recordUpsert(SyncEntityType.GOAL, goalId)
    }

    suspend fun deleteSavingGoal(goalId: Long) {
        planningDao.deleteSavingGoalById(goalId)
        syncOutboxHelper.recordDelete(SyncEntityType.GOAL, goalId)
    }
}
