package com.valry.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.valry.app.data.local.entity.DetectedDraftEntity
import com.valry.app.data.local.entity.DetectedDraftStatus
import com.valry.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectedDraftDao {

    @Query(
        """
        SELECT * FROM detected_transaction_drafts
        WHERE status = :status
        ORDER BY detectedAtMillis DESC
        """,
    )
    fun observeByStatus(status: String = DetectedDraftStatus.PENDING): Flow<List<DetectedDraftEntity>>

    @Query(
        """
        SELECT * FROM detected_transaction_drafts
        WHERE status = :status
        ORDER BY detectedAtMillis DESC
        """,
    )
    suspend fun getSnapshotByStatus(status: String = DetectedDraftStatus.PENDING): List<DetectedDraftEntity>

    @Query("SELECT * FROM detected_transaction_drafts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DetectedDraftEntity?

    @Insert
    suspend fun insert(entity: DetectedDraftEntity): Long

    @Query("UPDATE detected_transaction_drafts SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE detected_transaction_drafts SET status = :status WHERE id IN (:ids)")
    suspend fun updateStatuses(ids: List<Long>, status: String)

    @Query(
        """
        SELECT COUNT(*) FROM detected_transaction_drafts
        WHERE fingerprint = :fingerprint
          AND detectedAtMillis >= :sinceMillis
          AND status != :ignoredStatus
        """,
    )
    suspend fun countRecentByFingerprint(
        fingerprint: String,
        sinceMillis: Long,
        ignoredStatus: String = DetectedDraftStatus.DISMISSED,
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM detected_transaction_drafts
        WHERE sourceAppKey = :sourceAppKey
          AND type = :type
          AND amount = :amount
          AND detectedAtMillis >= :sinceMillis
          AND status != :ignoredStatus
        """,
    )
    suspend fun countRecentSameAppAmount(
        sourceAppKey: String,
        type: TransactionType,
        amount: Long,
        sinceMillis: Long,
        ignoredStatus: String = DetectedDraftStatus.DISMISSED,
    ): Int

    @Query(
        """
        UPDATE detected_transaction_drafts
        SET status = :dismissedStatus
        WHERE status = :pendingStatus
        """,
    )
    suspend fun dismissAllPending(
        pendingStatus: String = DetectedDraftStatus.PENDING,
        dismissedStatus: String = DetectedDraftStatus.DISMISSED,
    )

    @Query(
        """
        DELETE FROM detected_transaction_drafts
        WHERE status != :pendingStatus
          AND detectedAtMillis < :olderThanMillis
        """,
    )
    suspend fun pruneOldHandled(
        olderThanMillis: Long,
        pendingStatus: String = DetectedDraftStatus.PENDING,
    )
}
