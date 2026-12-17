package com.valry.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation
import com.valry.app.domain.model.Transaction

data class TransactionWithCategory(
    @Embedded
    val transaction: TransactionEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id",
    )
    val category: CategoryEntity,
    @Relation(
        parentColumn = "walletId",
        entityColumn = "id",
    )
    val wallet: WalletEntity? = null,
) {
    fun toDomain(): Transaction = Transaction(
        id = transaction.id,
        amount = transaction.amount,
        type = transaction.type,
        category = category.toDomain(),
        wallet = wallet?.toDomain(),
        note = transaction.note,
        epochDay = transaction.epochDay,
        createdAtMillis = transaction.createdAtMillis,
    )
}
