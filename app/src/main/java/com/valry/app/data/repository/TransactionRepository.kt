package com.valry.app.data.repository

import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val categoryRepository: CategoryRepository,
) {

    fun observeTransactionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<Transaction>> {
        val safeStart = minOf(startEpochDay, endEpochDay)
        val safeEnd = maxOf(startEpochDay, endEpochDay)
        return transactionDao.observeTransactionsInRange(safeStart, safeEnd)
            .map { rows -> rows.map { it.toDomain() } }
    }

    suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)?.toDomain()

    suspend fun upsertTransaction(
        id: Long = 0L,
        amount: Long,
        type: TransactionType,
        categoryId: Long,
        note: String,
        epochDay: Long,
        createdAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        val entity = TransactionEntity(
            id = id,
            amount = amount,
            type = type,
            categoryId = categoryId,
            note = note.trim(),
            epochDay = epochDay,
            createdAtMillis = createdAtMillis,
        )
        return if (id == 0L) {
            transactionDao.insertTransaction(entity)
        } else {
            transactionDao.updateTransaction(entity)
            id
        }
    }

    suspend fun restoreTransaction(transaction: Transaction): Long {
        return transactionDao.insertTransaction(
            TransactionEntity(
                id = 0L,
                amount = transaction.amount,
                type = transaction.type,
                categoryId = transaction.category.id,
                note = transaction.note,
                epochDay = transaction.epochDay,
                createdAtMillis = transaction.createdAtMillis,
            ),
        )
    }

    suspend fun deleteTransaction(transactionId: Long) {
        transactionDao.deleteTransactionById(transactionId)
    }

    suspend fun seedSampleTransactionsIfEmpty(today: LocalDate = LocalDate.now()): Boolean {
        categoryRepository.ensureSeeded()
        if (transactionDao.countAll() > 0) return false

        val categories = categoryDao.observeActiveCategories().first()
        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }
        val incomeCats = categories.filter { it.type == TransactionType.INCOME }
        if (expenseCats.isEmpty() || incomeCats.isEmpty()) return false

        fun catId(namePrefix: String, type: TransactionType): Long {
            val pool = if (type == TransactionType.EXPENSE) expenseCats else incomeCats
            return pool.firstOrNull { it.name.startsWith(namePrefix, ignoreCase = true) }?.id
                ?: pool.first().id
        }

        val now = System.currentTimeMillis()
        val todayEpoch = today.toEpochDay()
        val firstOfMonth = today.withDayOfMonth(1).toEpochDay()

        val samples = listOf(
            TransactionEntity(
                amount = 8_500_000L,
                type = TransactionType.INCOME,
                categoryId = catId("Gaji", TransactionType.INCOME),
                note = "Gaji bulanan",
                epochDay = firstOfMonth,
                createdAtMillis = now - 800_000L,
            ),
            TransactionEntity(
                amount = 42_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Makan", TransactionType.EXPENSE),
                note = "Makan siang kantor",
                epochDay = todayEpoch,
                createdAtMillis = now - 10_000L,
            ),
            TransactionEntity(
                amount = 28_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Kopi", TransactionType.EXPENSE),
                note = "Es kopi susu",
                epochDay = todayEpoch,
                createdAtMillis = now - 20_000L,
            ),
            TransactionEntity(
                amount = 34_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Transport", TransactionType.EXPENSE),
                note = "Ojek & KRL",
                epochDay = (todayEpoch - 1L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 100_000L,
            ),
            TransactionEntity(
                amount = 165_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Belanja", TransactionType.EXPENSE),
                note = "Kebutuhan dapur mingguan",
                epochDay = (todayEpoch - 1L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 110_000L,
            ),
            TransactionEntity(
                amount = 350_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Tagihan", TransactionType.EXPENSE),
                note = "Internet & listrik",
                epochDay = (todayEpoch - 2L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 200_000L,
            ),
            TransactionEntity(
                amount = 75_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Hiburan", TransactionType.EXPENSE),
                note = "Tiket bioskop",
                epochDay = (todayEpoch - 3L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 300_000L,
            ),
            TransactionEntity(
                amount = 1_250_000L,
                type = TransactionType.INCOME,
                categoryId = catId("Proyek", TransactionType.INCOME),
                note = "Desain UI lepas",
                epochDay = (todayEpoch - 4L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 400_000L,
            ),
            TransactionEntity(
                amount = 95_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Kesehatan", TransactionType.EXPENSE),
                note = "Vitamin & apotek",
                epochDay = (todayEpoch - 5L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 500_000L,
            ),
            TransactionEntity(
                amount = 58_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Makan", TransactionType.EXPENSE),
                note = "Makan malam",
                epochDay = (todayEpoch - 6L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 600_000L,
            ),
        )

        transactionDao.insertAll(samples)
        return true
    }
}
