package com.valry.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.PlannedBill

@Entity(
    tableName = "planned_bills",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["dueEpochDay"]),
    ],
)
data class PlannedBillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val amount: Long,
    val categoryId: Long,
    val dueEpochDay: Long,
    val isPaid: Boolean = false,
    val paidTransactionId: Long? = null,
    val recurrence: String = BillRecurrence.ONCE.wireKey,
    val reminderDaysBefore: Int = -1,
)

data class PlannedBillWithCategory(
    @Embedded
    val bill: PlannedBillEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id",
    )
    val category: CategoryEntity,
) {
    fun toDomain(): PlannedBill = PlannedBill(
        id = bill.id,
        title = bill.title,
        amount = bill.amount,
        category = category.toDomain(),
        dueEpochDay = bill.dueEpochDay,
        isPaid = bill.isPaid,
        paidTransactionId = bill.paidTransactionId,
        recurrence = BillRecurrence.fromWireKey(bill.recurrence),
        reminderDaysBefore = bill.reminderDaysBefore,
    )
}
