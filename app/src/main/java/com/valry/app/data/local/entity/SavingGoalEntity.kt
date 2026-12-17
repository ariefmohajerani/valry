package com.valry.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.valry.app.domain.model.SavingGoal

@Entity(tableName = "saving_goals")
data class SavingGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val iconKey: String,
    val colorKey: String,
    val targetEpochDay: Long? = null,
    val createdAtMillis: Long,
) {
    fun toDomain(): SavingGoal = SavingGoal(
        id = id,
        title = title,
        targetAmount = targetAmount,
        currentAmount = currentAmount,
        iconKey = iconKey,
        colorKey = colorKey,
        targetEpochDay = targetEpochDay,
        createdAtMillis = createdAtMillis,
    )
}

fun SavingGoal.toEntity(): SavingGoalEntity = SavingGoalEntity(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    iconKey = iconKey,
    colorKey = colorKey,
    targetEpochDay = targetEpochDay,
    createdAtMillis = createdAtMillis,
)
