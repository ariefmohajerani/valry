package com.valry.app.data.local.entity

import androidx.room.Entity

object SyncEntityType {
    const val CATEGORY = "CATEGORY"
    const val WALLET = "WALLET"
    const val TRANSACTION = "TRANSACTION"
    const val BUDGET = "BUDGET"
    const val BILL = "BILL"
    const val GOAL = "GOAL"
    const val PROFILE = "PROFILE"
}

object SyncAction {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}

@Entity(
    tableName = "pending_sync_ops",
    primaryKeys = ["entityType", "entityId"],
)
data class PendingSyncEntity(
    val entityType: String,
    val entityId: Long,
    val action: String,
    val updatedAtMillis: Long,
)
