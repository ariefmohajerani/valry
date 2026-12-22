package com.valry.app.domain.wallet

import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.TransactionWithCategory
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType

object TransferCategoryResolver {
    private const val TRANSFER_OUT_NOTE_PREFIX = "Transfer ke "
    private const val TRANSFER_IN_NOTE_PREFIX = "Transfer dari "
    private const val DEFAULT_OTHER_EXPENSE_ID = 8L

    fun isTransferCategory(
        categoryId: Long,
        categoryName: String,
    ): Boolean {
        if (categoryId == DefaultCategories.TRANSFER_OUT_ID || categoryId == DefaultCategories.TRANSFER_IN_ID) {
            return true
        }
        val trimmed = categoryName.trim()
        return trimmed.equals("Transfer Keluar", ignoreCase = true) ||
            trimmed.equals("Transfer Out", ignoreCase = true) ||
            trimmed.equals("Transfer Masuk", ignoreCase = true) ||
            trimmed.equals("Transfer In", ignoreCase = true)
    }

    fun isTransferCategory(category: Category): Boolean =
        isTransferCategory(category.id, category.name)

    fun isTransferCategory(category: CategoryEntity): Boolean =
        isTransferCategory(category.id, category.name)

    fun isInternalTransfer(transaction: Transaction): Boolean =
        isTransferCategory(transaction.category)

    fun isInternalTransfer(txWithCategory: TransactionWithCategory): Boolean =
        isTransferCategory(txWithCategory.category)

    fun resolveAdminFeeCategoryId(
        categories: List<CategoryEntity>,
    ): Long? {
        val candidates = categories.filter {
            !it.isArchived && it.type == TransactionType.EXPENSE && !isTransferCategory(it)
        }
        return candidates.firstOrNull { it.id == DEFAULT_OTHER_EXPENSE_ID }?.id
            ?: candidates.firstOrNull {
                it.name.equals("Lainnya", ignoreCase = true) ||
                    it.name.equals("Other", ignoreCase = true)
            }?.id
            ?: candidates.firstOrNull()?.id
    }

    fun resolveStrictTransferCategoryId(
        categories: List<CategoryEntity>,
        type: TransactionType,
    ): Long? {
        val activeOfType = categories.filter { !it.isArchived && it.type == type }
        return when (type) {
            TransactionType.EXPENSE -> activeOfType.firstOrNull { it.id == DefaultCategories.TRANSFER_OUT_ID }
                ?: activeOfType.firstOrNull { it.iconKey == "transfer_out" }
                ?: activeOfType.firstOrNull {
                    it.name.equals("Transfer Keluar", ignoreCase = true) ||
                        it.name.equals("Transfer Out", ignoreCase = true)
                }
            TransactionType.INCOME -> activeOfType.firstOrNull { it.id == DefaultCategories.TRANSFER_IN_ID }
                ?: activeOfType.firstOrNull { it.iconKey == "transfer_in" }
                ?: activeOfType.firstOrNull {
                    it.name.equals("Transfer Masuk", ignoreCase = true) ||
                        it.name.equals("Transfer In", ignoreCase = true)
                }
        }?.id
    }

    fun resolveTransferCategoryId(
        categories: List<CategoryEntity>,
        type: TransactionType,
    ): Long? {
        val strict = resolveStrictTransferCategoryId(categories, type)
        if (strict != null) return strict

        val activeOfType = categories.filter { !it.isArchived && it.type == type }
        return when (type) {
            TransactionType.EXPENSE ->
                activeOfType.firstOrNull { it.name.equals("Lainnya", ignoreCase = true) }
                    ?: activeOfType.firstOrNull()
            TransactionType.INCOME ->
                activeOfType.firstOrNull { it.name.equals("Lainnya", ignoreCase = true) }
                    ?: activeOfType.lastOrNull()
        }?.id
    }

    fun findLegacyTransferBackfillUpdates(
        transactions: List<TransactionEntity>,
        transferOutCategoryId: Long?,
        transferInCategoryId: Long?,
    ): List<TransactionEntity> {
        if (transferOutCategoryId == null && transferInCategoryId == null) return emptyList()
        val updates = mutableListOf<TransactionEntity>()
        for (tx in transactions) {
            val trimmedNote = tx.note.trim()
            when {
                tx.type == TransactionType.EXPENSE &&
                    transferOutCategoryId != null &&
                    tx.categoryId != transferOutCategoryId &&
                    trimmedNote.startsWith(TRANSFER_OUT_NOTE_PREFIX, ignoreCase = true) -> {
                    updates += tx.copy(categoryId = transferOutCategoryId)
                }
                tx.type == TransactionType.INCOME &&
                    transferInCategoryId != null &&
                    tx.categoryId != transferInCategoryId &&
                    trimmedNote.startsWith(TRANSFER_IN_NOTE_PREFIX, ignoreCase = true) -> {
                    updates += tx.copy(categoryId = transferInCategoryId)
                }
            }
        }
        return updates
    }
}
