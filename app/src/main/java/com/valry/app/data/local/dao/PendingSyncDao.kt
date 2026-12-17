package com.valry.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.valry.app.data.local.entity.PendingSyncEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {

    @Query("SELECT COUNT(*) FROM pending_sync_ops")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync_ops")
    suspend fun countPending(): Int

    @Query("SELECT * FROM pending_sync_ops ORDER BY updatedAtMillis ASC")
    suspend fun getAllPendingOrdered(): List<PendingSyncEntity>

    @Query("SELECT entityId FROM pending_sync_ops WHERE entityType = :entityType")
    suspend fun getPendingIdsForType(entityType: String): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOp(op: PendingSyncEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOps(ops: List<PendingSyncEntity>)

    @Query("DELETE FROM pending_sync_ops WHERE entityType = :entityType AND entityId = :entityId AND updatedAtMillis <= :maxUpdatedAtMillis")
    suspend fun deleteOpIfNotNewer(
        entityType: String,
        entityId: Long,
        maxUpdatedAtMillis: Long,
    )

    @Query("DELETE FROM pending_sync_ops")
    suspend fun clearAll()
}
