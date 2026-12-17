package com.valry.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.valry.app.data.local.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {

    @Query("SELECT * FROM wallets WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY isArchived ASC, sortOrder ASC, id ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE id = :id LIMIT 1")
    suspend fun getWalletById(id: Long): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun countAll(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM wallets")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreWallet(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(wallets: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreWallets(wallets: List<WalletEntity>): List<Long>

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Update
    suspend fun updateWallets(wallets: List<WalletEntity>)

    @androidx.room.Transaction
    suspend fun insertWallet(wallet: WalletEntity): Long {
        val insertedRowId = insertIgnoreWallet(wallet)
        if (insertedRowId == -1L) {
            updateWallet(wallet)
            return wallet.id
        }
        return insertedRowId
    }

    @androidx.room.Transaction
    suspend fun upsertAll(wallets: List<WalletEntity>) {
        if (wallets.isEmpty()) return
        val results = insertIgnoreWallets(wallets)
        val toUpdate = itemsToUpdateAfterIgnore(wallets, results)
        if (toUpdate.isNotEmpty()) {
            updateWallets(toUpdate)
        }
    }

    @Query("UPDATE wallets SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM wallets WHERE id = :id")
    suspend fun deleteWalletById(id: Long)

    @Query("DELETE FROM wallets")
    suspend fun deleteAll()
}
