package com.valry.app.data.repository

import androidx.room.withTransaction
import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.DefaultWallets
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.data.local.entity.toEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.TransferCategoryResolver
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
    private val database: ValryDatabase,
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val pendingSyncDao: PendingSyncDao,
    private val categoryRepository: CategoryRepository,
    private val syncOutboxHelper: SyncOutboxHelper,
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

    fun observeArchivedWalletSummaries(): Flow<List<WalletSummary>> = combine(
        walletDao.observeAllWallets(),
        transactionDao.observeAllTransactions(),
    ) { wallets, transactions ->
        val byWallet = transactions.groupBy { it.transaction.walletId }
        wallets.filter { it.isArchived }.map { entity ->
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
        val assignedId = SyncIdGenerator.nextId()
        walletDao.insertWallet(
            WalletEntity(
                id = assignedId,
                name = name.trim(),
                iconKey = iconKey,
                colorKey = colorKey,
                initialBalance = initialBalance,
                isArchived = false,
                sortOrder = nextOrder,
            ),
        )
        syncOutboxHelper.recordUpsert(SyncEntityType.WALLET, assignedId)
        return assignedId
    }

    suspend fun updateWallet(wallet: Wallet) {
        walletDao.updateWallet(wallet.copy(name = wallet.name.trim()).toEntity())
        syncOutboxHelper.recordUpsert(SyncEntityType.WALLET, wallet.id)
    }

    suspend fun updateWalletInitialBalances(balancesById: Map<Long, Long>) {
        if (balancesById.isEmpty()) return
        val existing = walletDao.getAllSnapshot()
        val updated = existing.mapNotNull { wallet ->
            val nextBalance = balancesById[wallet.id] ?: return@mapNotNull null
            if (nextBalance == wallet.initialBalance) return@mapNotNull null
            wallet.copy(initialBalance = nextBalance)
        }
        if (updated.isEmpty()) return
        walletDao.updateWallets(updated)
        val now = System.currentTimeMillis()
        syncOutboxHelper.recordBulkUpserts(
            updated.map {
                PendingSyncEntity(
                    entityType = SyncEntityType.WALLET,
                    entityId = it.id,
                    action = SyncAction.UPSERT,
                    updatedAtMillis = now,
                )
            },
        )
    }

    suspend fun reorderWallets(orderedWallets: List<Wallet>) {
        val updated = orderedWallets.mapIndexed { index, wallet ->
            wallet.copy(sortOrder = index + 1).toEntity()
        }
        walletDao.updateWallets(updated)
        val now = System.currentTimeMillis()
        syncOutboxHelper.recordBulkUpserts(
            updated.map {
                PendingSyncEntity(
                    entityType = SyncEntityType.WALLET,
                    entityId = it.id,
                    action = SyncAction.UPSERT,
                    updatedAtMillis = now,
                )
            },
        )
    }

    suspend fun deleteOrArchiveWallet(
        walletId: Long,
        forceArchive: Boolean = false,
    ): DeleteWalletResult {
        val existing = walletDao.getWalletById(walletId)
        val usageCount = transactionDao.countByWalletId(walletId)
        return if (forceArchive || usageCount > 0 || (existing != null && existing.initialBalance != 0L)) {
            walletDao.setArchived(walletId, archived = true)
            syncOutboxHelper.recordUpsert(SyncEntityType.WALLET, walletId)
            DeleteWalletResult.Archived(usageCount)
        } else {
            walletDao.deleteWalletById(walletId)
            syncOutboxHelper.recordDelete(SyncEntityType.WALLET, walletId)
            DeleteWalletResult.Deleted
        }
    }

    suspend fun restoreWallet(walletId: Long) {
        walletDao.setArchived(walletId, archived = false)
        syncOutboxHelper.recordUpsert(SyncEntityType.WALLET, walletId)
    }

    suspend fun transferBetweenWallets(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
        inflowAmount: Long = amount,
    ) {
        if (fromWallet.id == toWallet.id || amount <= 0L || inflowAmount <= 0L) return
        categoryRepository.ensureSeeded()
        val categories = categoryDao.observeActiveCategories().first()
        val expenseCatId = TransferCategoryResolver.resolveTransferCategoryId(
            categories = categories,
            type = TransactionType.EXPENSE,
        ) ?: return
        val incomeCatId = TransferCategoryResolver.resolveTransferCategoryId(
            categories = categories,
            type = TransactionType.INCOME,
        ) ?: return

        val now = System.currentTimeMillis()
        val outId = SyncIdGenerator.nextId(nowMillis = now)
        val inId = outId + 1L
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

        val adminFee = (amount - inflowAmount).coerceAtLeast(0L)
        val feeCatId = if (adminFee > 0L) {
            TransferCategoryResolver.resolveAdminFeeCategoryId(categories)
        } else {
            null
        }

        if (adminFee > 0L && feeCatId != null) {
            val principal = inflowAmount
            val feeId = outId + 2L
            transactionDao.insertAll(
                listOf(
                    TransactionEntity(
                        id = outId,
                        amount = principal,
                        type = TransactionType.EXPENSE,
                        categoryId = expenseCatId,
                        walletId = fromWallet.id,
                        note = outNote,
                        epochDay = epochDay,
                        createdAtMillis = now,
                    ),
                    TransactionEntity(
                        id = inId,
                        amount = principal,
                        type = TransactionType.INCOME,
                        categoryId = incomeCatId,
                        walletId = toWallet.id,
                        note = inNote,
                        epochDay = epochDay,
                        createdAtMillis = now + 1L,
                    ),
                    TransactionEntity(
                        id = feeId,
                        amount = adminFee,
                        type = TransactionType.EXPENSE,
                        categoryId = feeCatId,
                        walletId = fromWallet.id,
                        note = "Biaya admin transfer ke ${toWallet.name}",
                        epochDay = epochDay,
                        createdAtMillis = now + 2L,
                    ),
                ),
            )
            syncOutboxHelper.recordBulkUpserts(
                listOf(
                    PendingSyncEntity(SyncEntityType.TRANSACTION, outId, SyncAction.UPSERT, now),
                    PendingSyncEntity(SyncEntityType.TRANSACTION, inId, SyncAction.UPSERT, now + 1L),
                    PendingSyncEntity(SyncEntityType.TRANSACTION, feeId, SyncAction.UPSERT, now + 2L),
                ),
            )
        } else {
            transactionDao.insertAll(
                listOf(
                    TransactionEntity(
                        id = outId,
                        amount = amount,
                        type = TransactionType.EXPENSE,
                        categoryId = expenseCatId,
                        walletId = fromWallet.id,
                        note = outNote,
                        epochDay = epochDay,
                        createdAtMillis = now,
                    ),
                    TransactionEntity(
                        id = inId,
                        amount = inflowAmount,
                        type = TransactionType.INCOME,
                        categoryId = incomeCatId,
                        walletId = toWallet.id,
                        note = inNote,
                        epochDay = epochDay,
                        createdAtMillis = now + 1L,
                    ),
                ),
            )
            syncOutboxHelper.recordBulkUpserts(
                listOf(
                    PendingSyncEntity(SyncEntityType.TRANSACTION, outId, SyncAction.UPSERT, now),
                    PendingSyncEntity(SyncEntityType.TRANSACTION, inId, SyncAction.UPSERT, now + 1L),
                ),
            )
        }
    }

    suspend fun transferAndArchiveWallet(
        fromWallet: Wallet,
        toWallet: Wallet,
        amount: Long,
        note: String,
        epochDay: Long,
    ) {
        if (fromWallet.id == toWallet.id || amount <= 0L) return
        categoryRepository.ensureSeeded()
        val categories = categoryDao.observeActiveCategories().first()
        val expenseCatId = TransferCategoryResolver.resolveTransferCategoryId(
            categories = categories,
            type = TransactionType.EXPENSE,
        ) ?: return
        val incomeCatId = TransferCategoryResolver.resolveTransferCategoryId(
            categories = categories,
            type = TransactionType.INCOME,
        ) ?: return

        val now = System.currentTimeMillis()
        val outId = SyncIdGenerator.nextId(nowMillis = now)
        val inId = outId + 1L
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

        database.withTransaction {
            transactionDao.insertAll(
                listOf(
                    TransactionEntity(
                        id = outId,
                        amount = amount,
                        type = TransactionType.EXPENSE,
                        categoryId = expenseCatId,
                        walletId = fromWallet.id,
                        note = outNote,
                        epochDay = epochDay,
                        createdAtMillis = now,
                    ),
                    TransactionEntity(
                        id = inId,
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
            walletDao.setArchived(fromWallet.id, archived = true)
            pendingSyncDao.upsertOps(
                listOf(
                    PendingSyncEntity(SyncEntityType.TRANSACTION, outId, SyncAction.UPSERT, now),
                    PendingSyncEntity(SyncEntityType.TRANSACTION, inId, SyncAction.UPSERT, now + 1L),
                    PendingSyncEntity(SyncEntityType.WALLET, fromWallet.id, SyncAction.UPSERT, now + 2L),
                ),
            )
        }
        syncOutboxHelper.requestFlush()
    }
}
