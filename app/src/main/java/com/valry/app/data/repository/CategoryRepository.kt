package com.valry.app.data.repository

import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.toEntity
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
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
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
) {
    private val seedMutex = Mutex()

    fun observeActiveCategories(): Flow<List<Category>> =
        categoryDao.observeActiveCategories().map { list -> list.map { it.toDomain() } }

    fun observeAllCategories(): Flow<List<Category>> =
        categoryDao.observeAllCategories().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (categoryDao.countAll() == 0) {
                categoryDao.insertAll(DefaultCategories.initialSeeds)
            }
        }
    }

    suspend fun createCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorKey: String,
    ): Long {
        val nextSortOrder = categoryDao.getMaxSortOrder() + 1
        return categoryDao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                type = type,
                iconKey = iconKey,
                colorKey = colorKey,
                isDefault = false,
                isArchived = false,
                sortOrder = nextSortOrder,
            ),
        )
    }

    suspend fun updateCategory(category: Category) {
        categoryDao.updateCategory(category.copy(name = category.name.trim()).toEntity())
    }

    suspend fun deleteOrArchiveCategory(categoryId: Long): DeleteCategoryResult {
        val usageCount = transactionDao.countByCategoryId(categoryId)
        return if (usageCount > 0) {
            categoryDao.setArchived(categoryId, archived = true)
            DeleteCategoryResult.Archived(usageCount)
        } else {
            categoryDao.deleteCategoryById(categoryId)
            DeleteCategoryResult.Deleted
        }
    }

    suspend fun restoreCategory(categoryId: Long) {
        categoryDao.setArchived(categoryId, archived = false)
    }
}
