package com.valry.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.PlannedBillWithCategory
import com.valry.app.data.local.entity.SavingGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanningDao {

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth ORDER BY CASE WHEN categoryId IS NULL THEN 0 ELSE 1 END, id ASC")
    fun observeBudgetsForMonth(yearMonth: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth AND categoryId IS NULL LIMIT 1")
    suspend fun getOverallBudget(yearMonth: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth AND categoryId = :categoryId LIMIT 1")
    suspend fun getCategoryBudget(yearMonth: String, categoryId: Long): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getBudgetById(id: Long): BudgetEntity?

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getAllBudgetsSnapshot(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllBudgets(budgets: List<BudgetEntity>)

    @Update
    suspend fun updateBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Transaction
    @Query("SELECT * FROM planned_bills WHERE dueEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY isPaid ASC, dueEpochDay ASC, id ASC")
    fun observeBillsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<PlannedBillWithCategory>>

    @Query("SELECT * FROM planned_bills ORDER BY id ASC")
    suspend fun getAllBillsSnapshot(): List<PlannedBillEntity>

    @Query("SELECT * FROM planned_bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: Long): PlannedBillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: PlannedBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllBills(bills: List<PlannedBillEntity>)

    @Update
    suspend fun updateBill(bill: PlannedBillEntity)

    @Query("DELETE FROM planned_bills WHERE id = :id")
    suspend fun deleteBillById(id: Long)

    @Query("DELETE FROM planned_bills")
    suspend fun deleteAllBills()

    @Query("SELECT * FROM saving_goals ORDER BY createdAtMillis DESC, id DESC")
    fun observeSavingGoals(): Flow<List<SavingGoalEntity>>

    @Query("SELECT * FROM saving_goals ORDER BY id ASC")
    suspend fun getAllSavingGoalsSnapshot(): List<SavingGoalEntity>

    @Query("SELECT * FROM saving_goals WHERE id = :id LIMIT 1")
    suspend fun getSavingGoalById(id: Long): SavingGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingGoal(goal: SavingGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllSavingGoals(goals: List<SavingGoalEntity>)

    @Update
    suspend fun updateSavingGoal(goal: SavingGoalEntity)

    @Query("DELETE FROM saving_goals WHERE id = :id")
    suspend fun deleteSavingGoalById(id: Long)

    @Query("DELETE FROM saving_goals")
    suspend fun deleteAllSavingGoals()
}
