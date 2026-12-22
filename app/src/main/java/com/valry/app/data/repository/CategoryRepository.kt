package com.valry.app.data.repository

import android.content.Context
import androidx.core.content.edit
import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.toEntity
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.wallet.TransferCategoryResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DeleteCategoryResult {
    data object Deleted : DeleteCategoryResult
    data class Archived(val transactionCount: Int) : DeleteCategoryResult
}

@Singleton
class CategoryRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val syncOutboxHelper: SyncOutboxHelper,
) {
    private val seedMutex = Mutex()
    private val migrationPrefs = context.applicationContext.getSharedPreferences(
        PREFS_MIGRATIONS,
        Context.MODE_PRIVATE,
    )

    fun observeActiveCategories(): Flow<List<Category>> =
        categoryDao.observeActiveCategories().map { list -> list.map { it.toDomain() } }

    fun observeAllCategories(): Flow<List<Category>> =
        categoryDao.observeAllCategories().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (categoryDao.countAll() == 0) {
                categoryDao.insertAll(DefaultCategories.initialSeeds)
                migrationPrefs.edit {
                    putBoolean(KEY_TRANSFER_CATEGORIES_SEEDED_V1, true)
                    putBoolean(KEY_TRANSFER_TX_BACKFILLED_V1, true)
                }
                return
            }

            val now = System.currentTimeMillis()
            if (!migrationPrefs.getBoolean(KEY_TRANSFER_CATEGORIES_SEEDED_V1, false)) {
                val results = categoryDao.insertIgnoreCategories(DefaultCategories.transferSeeds)
                val insertedOps = DefaultCategories.transferSeeds.mapIndexedNotNull { index, seed ->
                    if (results.getOrNull(index) != -1L) {
                        PendingSyncEntity(SyncEntityType.CATEGORY, seed.id, SyncAction.UPSERT, now)
                    } else {
                        null
                    }
                }
                if (insertedOps.isNotEmpty()) {
                    syncOutboxHelper.recordBulkUpserts(insertedOps)
                }
                migrationPrefs.edit {
                    putBoolean(KEY_TRANSFER_CATEGORIES_SEEDED_V1, true)
                }
            }

            if (!migrationPrefs.getBoolean(KEY_TRANSFER_TX_BACKFILLED_V1, false)) {
                val categories = categoryDao.getAllSnapshot()
                val transferOutId = TransferCategoryResolver.resolveStrictTransferCategoryId(
                    categories = categories,
                    type = TransactionType.EXPENSE,
                )
                val transferInId = TransferCategoryResolver.resolveStrictTransferCategoryId(
                    categories = categories,
                    type = TransactionType.INCOME,
                )
                val updates = TransferCategoryResolver.findLegacyTransferBackfillUpdates(
                    transactions = transactionDao.getAllEntitiesSnapshot(),
                    transferOutCategoryId = transferOutId,
                    transferInCategoryId = transferInId,
                )
                if (updates.isNotEmpty()) {
                    transactionDao.updateTransactions(updates)
                    syncOutboxHelper.recordBulkUpserts(
                        updates.map { tx ->
                            PendingSyncEntity(
                                entityType = SyncEntityType.TRANSACTION,
                                entityId = tx.id,
                                action = SyncAction.UPSERT,
                                updatedAtMillis = now,
                            )
                        },
                    )
                }
                migrationPrefs.edit {
                    putBoolean(KEY_TRANSFER_TX_BACKFILLED_V1, true)
                }
            }
        }
    }

    private companion object {
        const val PREFS_MIGRATIONS = "valry_category_migrations"
        const val KEY_TRANSFER_CATEGORIES_SEEDED_V1 = "transfer_categories_seeded_v1"
        const val KEY_TRANSFER_TX_BACKFILLED_V1 = "transfer_tx_backfilled_v1"
    }

    suspend fun createCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorKey: String,
    ): Long {
        val nextSortOrder = categoryDao.getMaxSortOrder() + 1
        val assignedId = SyncIdGenerator.nextId()
        categoryDao.insertCategory(
            CategoryEntity(
                id = assignedId,
                name = name.trim(),
                type = type,
                iconKey = iconKey,
                colorKey = colorKey,
                isDefault = false,
                isArchived = false,
                sortOrder = nextSortOrder,
            ),
        )
        syncOutboxHelper.recordUpsert(SyncEntityType.CATEGORY, assignedId)
        return assignedId
    }

    suspend fun updateCategory(category: Category) {
        categoryDao.updateCategory(category.copy(name = category.name.trim()).toEntity())
        syncOutboxHelper.recordUpsert(SyncEntityType.CATEGORY, category.id)
    }

    suspend fun deleteOrArchiveCategory(categoryId: Long): DeleteCategoryResult {
        val usageCount = transactionDao.countByCategoryId(categoryId)
        return if (usageCount > 0) {
            categoryDao.setArchived(categoryId, archived = true)
            syncOutboxHelper.recordUpsert(SyncEntityType.CATEGORY, categoryId)
            DeleteCategoryResult.Archived(usageCount)
        } else {
            categoryDao.deleteCategoryById(categoryId)
            syncOutboxHelper.recordDelete(SyncEntityType.CATEGORY, categoryId)
            DeleteCategoryResult.Deleted
        }
    }

    suspend fun restoreCategory(categoryId: Long) {
        categoryDao.setArchived(categoryId, archived = false)
        syncOutboxHelper.recordUpsert(SyncEntityType.CATEGORY, categoryId)
    }
}
