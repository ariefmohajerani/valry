package com.valry.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.DetectedTransactionDraft

object DetectedDraftStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val DISMISSED = "DISMISSED"
    const val MERGED_TRANSFER = "MERGED_TRANSFER"
    const val AUTO_SAVED = "AUTO_SAVED"
}

@Entity(
    tableName = "detected_transaction_drafts",
    indices = [
        Index(value = ["status"]),
        Index(value = ["detectedAtMillis"]),
        Index(value = ["fingerprint"]),
    ],
)
data class DetectedDraftEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fingerprint: String,
    val sourceAppKey: String,
    val sourceAppName: String,
    val sourcePackage: String,
    val amount: Long,
    val type: TransactionType,
    val merchantOrTitle: String,
    val suggestedNote: String,
    val suggestedCategoryId: Long?,
    val suggestedWalletId: Long?,
    val detectedAtMillis: Long,
    val epochDay: Long,
    val status: String,
    val isSimulation: Boolean,
) {
    fun toDomain(): DetectedTransactionDraft = DetectedTransactionDraft(
        id = id,
        fingerprint = fingerprint,
        sourceAppKey = sourceAppKey,
        sourceAppName = sourceAppName,
        sourcePackage = sourcePackage,
        amount = amount,
        type = type,
        merchantOrTitle = merchantOrTitle,
        suggestedNote = suggestedNote,
        suggestedCategoryId = suggestedCategoryId,
        suggestedWalletId = suggestedWalletId,
        detectedAtMillis = detectedAtMillis,
        epochDay = epochDay,
        isSimulation = isSimulation,
    )
}
