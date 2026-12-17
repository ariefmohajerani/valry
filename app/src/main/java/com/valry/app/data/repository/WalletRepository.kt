package com.valry.app.data.repository

import com.valry.app.data.local.DefaultWallets
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.data.local.entity.toEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DeleteWalletResult {
    data object Deleted : DeleteWalletResult
    data class Archived(val transactionCount: Int) : DeleteWalletResult
}

@Singleton
class WalletRepository @Inject constructor(
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val categoryRepository: CategoryRepository,
) {
    private val seedMutex = Mutex()

    fun observeActiveWallets(): Flow<List<Wallet>> =
        walletDao.observeActiveWallets().map { rows -> rows.map { it.toDomain() } }

    fun observeAllWallets(): Flow<List<Wallet>> =
        walletDao.observeAllWallets().map { rows -> rows.map { it.toDomain() } }

    fun observeWalletSummaries(): Flow<List<WalletSummary>> = combine(
        walletDao.observeActiveWallets(),
        transactionDao.observeAllTransactions(),
    ) { wallets, transactions ->
        val byWallet = transactions.groupBy { it.transaction.walletId }
        wallets.map { entity ->
            val wallet = entity.toDomain()
            val walletTxs = byWallet[wallet.id].orEmpty()
            val income = walletTxs
                .filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amount }
            val expense = walletTxs
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amount }
            WalletSummary(
                wallet = wallet,
                totalIncome = income,
                totalExpense = expense,
                currentBalance = wallet.initialBalance + income - expense,
                transactionCount = walletTxs.size,
            )
        }
    }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (walletDao.countAll() == 0) {
                walletDao.insertAll(DefaultWallets.initialSeeds)
            }
        }
    }

    suspend fun createWallet(
        name: String,
        iconKey: String,
        colorKey: String,
        initialBalance: Long,
    ): Long {
        val nextOrder = walletDao.getMaxSortOrder() + 1
        return walletDao.insertWallet(
            WalletEntity(
                name = name.trim(),
                iconKey = iconKey,
                colorKey = colorKey,
                initialBalance = initialBalance,
                isArchived = false,
                sortOrder = nextOrder,
            ),
        )
    }

    suspend fun updateWallet(wallet: Wallet) {
        walletDao.updateWallet(wallet.copy(name = wallet.name.trim()).toEntity())
    }

    suspend fun reorderWallets(orderedWallets: List<Wallet>) {
        val updated = orderedWallets.mapIndexed { index, wallet ->
            wallet.copy(sortOrder = index + 1).toEntity()
        }
        walletDao.updateWallets(updated)
    }

    suspend fun deleteOrArchiveWallet(walletId: Long): DeleteWalletResult {
        val usageCount = transactionDao.countByWalletId(walletId)
        return if (usageCount > 0) {
            walletDao.setArchived(walletId, archived = true)
            DeleteWalletResult.Archived(usageCount)
        } else {
            walletDao.deleteWalletById(walletId)
            DeleteWalletResult.Deleted
        }
    }

    suspend fun restoreWallet(walletId: Long) {
        walletDao.setArchived(walletId, archived = false)
    }

    suspend fun transferBetweenWallets(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
    ) {
        if (fromWallet.id == toWallet.id || amount <= 0L) return
        categoryRepository.ensureSeeded()
        val categories = categoryDao.observeActiveCategories().first()
        val expenseCatId = categories
            .filter { it.type == TransactionType.EXPENSE }
            .let { list -> list.firstOrNull { it.name.equals("Lainnya", ignoreCase = true) } ?: list.firstOrNull() }
            ?.id ?: return
        val incomeCatId = categories
            .filter { it.type == TransactionType.INCOME }
            .let { list -> list.firstOrNull { it.name.equals("Lainnya", ignoreCase = true) } ?: list.lastOrNull() }
            ?.id ?: return

        val now = System.currentTimeMillis()
        val cleanNote = note.trim()
        val outNote = buildString {
            append("Transfer ke ")
            append(toWallet.name)
            if (cleanNote.isNotEmpty()) {
                append(" · ")
                append(cleanNote)
            }
        }
        val inNote = buildString {
            append("Transfer dari ")
            append(fromWallet.name)
            if (cleanNote.isNotEmpty()) {
                append(" · ")
                append(cleanNote)
            }
        }

        transactionDao.insertAll(
            listOf(
                TransactionEntity(
                    amount = amount,
                    type = TransactionType.EXPENSE,
                    categoryId = expenseCatId,
                    walletId = fromWallet.id,
                    note = outNote,
                    epochDay = epochDay,
                    createdAtMillis = now,
                ),
                TransactionEntity(
                    amount = amount,
                    type = TransactionType.INCOME,
                    categoryId = incomeCatId,
                    walletId = toWallet.id,
                    note = inNote,
                    epochDay = epochDay,
                    createdAtMillis = now + 1L,
                ),
            ),
        )
    }
}
