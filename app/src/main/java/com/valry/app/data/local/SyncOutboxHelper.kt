package com.valry.app.data.local

import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.SyncAction
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncOutboxHelper @Inject constructor(
    private val pendingSyncDao: PendingSyncDao,
) {
    private val _flushSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    val flushSignals: SharedFlow<Unit> = _flushSignals.asSharedFlow()

    suspend fun recordUpsert(entityType: String, entityId: Long) {
        if (entityId <= 0L) return
        pendingSyncDao.upsertOp(
            PendingSyncEntity(
                entityType = entityType,
                entityId = entityId,
                action = SyncAction.UPSERT,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
        _flushSignals.tryEmit(Unit)
    }

    suspend fun recordDelete(entityType: String, entityId: Long) {
        if (entityId <= 0L) return
        pendingSyncDao.upsertOp(
            PendingSyncEntity(
                entityType = entityType,
                entityId = entityId,
                action = SyncAction.DELETE,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
        _flushSignals.tryEmit(Unit)
    }

    suspend fun recordBulkUpserts(ops: List<PendingSyncEntity>) {
        if (ops.isEmpty()) return
        pendingSyncDao.upsertOps(ops)
        _flushSignals.tryEmit(Unit)
    }

    fun requestFlush() {
        _flushSignals.tryEmit(Unit)
    }
}
