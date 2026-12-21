package com.valry.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.TransactionWithCategory
import com.valry.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE epochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY epochDay DESC, createdAtMillis DESC
        """,
    )
    fun observeTransactionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, createdAtMillis DESC")
    fun observeAllTransactions(): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionWithCategory?

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getEntityById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllEntitiesSnapshot(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId")
    suspend fun countByWalletId(walletId: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE type = :type
          AND amount = :amount
          AND (:walletId IS NULL OR walletId = :walletId)
          AND createdAtMillis BETWEEN :fromMillis AND :toMillis
        """,
    )
    suspend fun countRecentSimilar(
        type: TransactionType,
        amount: Long,
        walletId: Long?,
        fromMillis: Long,
        toMillis: Long,
    ): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreTransactions(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransactions(transactions: List<TransactionEntity>)

    @androidx.room.Transaction
    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        val insertedRowId = insertIgnoreTransaction(transaction)
        if (insertedRowId == -1L) {
            updateTransaction(transaction)
            return transaction.id
        }
        return insertedRowId
    }

    @androidx.room.Transaction
    suspend fun insertAll(transactions: List<TransactionEntity>) {
        if (transactions.isEmpty()) return
        val results = insertIgnoreTransactions(transactions)
        val toUpdate = itemsToUpdateAfterIgnore(transactions, results)
        if (toUpdate.isNotEmpty()) {
            updateTransactions(toUpdate)
        }
    }

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
