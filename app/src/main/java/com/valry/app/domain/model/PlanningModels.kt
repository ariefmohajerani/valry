package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

enum class PlanningSection(val label: String) {
    BUDGET("Anggaran"),
    BILLS("Tagihan"),
    GOALS("Tujuan"),
}

@Immutable
data class CategoryBudget(
    val id: Long = 0L,
    val yearMonth: String,
    val category: Category?,
    val limitAmount: Long,
    val spentAmount: Long,
) {
    val remainingAmount: Long get() = limitAmount - spentAmount
    val progress: Float
        get() = if (limitAmount <= 0L) 0f else (spentAmount.toFloat() / limitAmount.toFloat())
}

@Immutable
data class BudgetOverview(
    val totalBudget: Long = 0L,
    val totalSpent: Long = 0L,
    val remainingBudget: Long = 0L,
    val progress: Float = 0f,
    val overallLimitId: Long? = null,
    val overallLimitAmount: Long? = null,
    val categoryBudgets: List<CategoryBudget> = emptyList(),
)

enum class BillRecurrence(val wireKey: String) {
    ONCE("ONCE"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    YEARLY("YEARLY"),
    ;

    companion object {
        fun fromWireKey(raw: String?): BillRecurrence =
            entries.firstOrNull { it.wireKey.equals(raw, ignoreCase = true) } ?: ONCE
    }
}

@Immutable
data class PlannedBill(
    val id: Long = 0L,
    val title: String,
    val amount: Long,
    val category: Category,
    val dueEpochDay: Long,
    val isPaid: Boolean,
    val paidTransactionId: Long? = null,
    val recurrence: BillRecurrence = BillRecurrence.ONCE,
    val reminderDaysBefore: Int = -1,
)

@Immutable
data class SavingGoal(
    val id: Long = 0L,
    val title: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val iconKey: String,
    val colorKey: String,
    val targetEpochDay: Long?,
    val createdAtMillis: Long,
) {
    val remainingAmount: Long get() = (targetAmount - currentAmount).coerceAtLeast(0L)
    val progress: Float
        get() = if (targetAmount <= 0L) 0f else (currentAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
}
