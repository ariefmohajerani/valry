package com.valry.app.data.repository

import androidx.room.withTransaction
import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.NotificationDeduplicator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val database: ValryDatabase,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val walletDao: WalletDao,
    private val planningDao: PlanningDao,
    private val pendingSyncDao: PendingSyncDao,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
    private val syncOutboxHelper: SyncOutboxHelper,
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

    fun observeAllTransactions(): Flow<List<Transaction>> =
        transactionDao.observeAllTransactions().map { rows -> rows.map { it.toDomain() } }

    suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)?.toDomain()

    suspend fun upsertTransaction(
        id: Long = 0L,
        amount: Long,
        type: TransactionType,
        categoryId: Long,
        walletId: Long? = null,
        note: String,
        epochDay: Long,
        createdAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        walletRepository.ensureSeeded()
        val resolvedWalletId = walletId ?: walletDao.observeActiveWallets().first().firstOrNull()?.id
        val assignedId = if (id == 0L) SyncIdGenerator.nextId() else id
        val entity = TransactionEntity(
            id = assignedId,
            amount = amount,
            type = type,
            categoryId = categoryId,
            walletId = resolvedWalletId,
            note = note.trim(),
            epochDay = epochDay,
            createdAtMillis = createdAtMillis,
        )
        // insertTransaction performs insert-or-update so explicit deterministic IDs work on first write.
        transactionDao.insertTransaction(entity)
        syncOutboxHelper.recordUpsert(SyncEntityType.TRANSACTION, assignedId)
        return assignedId
    }

    suspend fun hasRecentSimilarTransaction(
        type: TransactionType,
        amount: Long,
        walletId: Long?,
        aroundMillis: Long,
        windowMillis: Long = NotificationDeduplicator.CROSS_DEVICE_LEDGER_WINDOW_MS,
    ): Boolean {
        val fromMillis = (aroundMillis - windowMillis).coerceAtLeast(0L)
        val toMillis = aroundMillis + windowMillis
        return transactionDao.countRecentSimilar(
            type = type,
            amount = amount,
            walletId = walletId,
            fromMillis = fromMillis,
            toMillis = toMillis,
        ) > 0
    }

    suspend fun restoreTransaction(transaction: Transaction): Long {
        val assignedId = if (transaction.id > 0L) transaction.id else SyncIdGenerator.nextId()
        transactionDao.insertTransaction(
            TransactionEntity(
                id = assignedId,
                amount = transaction.amount,
                type = transaction.type,
                categoryId = transaction.category.id,
                walletId = transaction.wallet?.id,
                note = transaction.note,
                epochDay = transaction.epochDay,
                createdAtMillis = transaction.createdAtMillis,
            ),
        )
        syncOutboxHelper.recordUpsert(SyncEntityType.TRANSACTION, assignedId)
        return assignedId
    }

    suspend fun deleteTransaction(transactionId: Long) {
        transactionDao.deleteTransactionById(transactionId)
        syncOutboxHelper.recordDelete(SyncEntityType.TRANSACTION, transactionId)
    }

    suspend fun clearAllTransactions(): Int {
        val now = System.currentTimeMillis()
        val plan = database.withTransaction {
            val localIds = transactionDao.getAllEntitiesSnapshot().map { it.id }
            val pendingIds = pendingSyncDao.getPendingIdsForType(SyncEntityType.TRANSACTION)
            val bills = planningDao.getAllBillsSnapshot()
            val syncPlan = buildClearTransactionsSyncPlan(
                localTransactionIds = localIds,
                pendingTransactionIds = pendingIds,
                existingBills = bills,
                nowMillis = now,
            )
            if (syncPlan.resetBills.isNotEmpty()) {
                planningDao.updateBills(syncPlan.resetBills)
            }
            transactionDao.deleteAll()
            if (syncPlan.outboxOps.isNotEmpty()) {
                pendingSyncDao.upsertOps(syncPlan.outboxOps)
            }
            syncPlan
        }
        if (plan.outboxOps.isNotEmpty()) {
            syncOutboxHelper.requestFlush()
        }
        return plan.deletedCount
    }

    suspend fun exportCsvContent(): String {
        val transactions = observeAllTransactions().first()
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Tipe,Kategori,Dompet,Nominal,Catatan")
        transactions.forEach { tx ->
            val date = LocalDate.ofEpochDay(tx.epochDay).toString()
            val type = tx.type.label
            val category = csvEscape(tx.category.name)
            val wallet = csvEscape(tx.wallet?.name.orEmpty().ifBlank { "Umum" })
            val note = csvEscape(tx.note)
            sb.appendLine("$date,$type,$category,$wallet,${tx.amount},$note")
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        if (!raw.contains(',') && !raw.contains('"') && !raw.contains('\n')) {
            return raw
        }
        return "\"${raw.replace("\"", "\"\"")}\""
    }

    suspend fun seedSampleTransactionsIfEmpty(today: LocalDate = LocalDate.now()): Boolean {
        categoryRepository.ensureSeeded()
        walletRepository.ensureSeeded()
        if (transactionDao.countAll() > 0) return false

        val categories = categoryDao.observeActiveCategories().first()
        val wallets = walletDao.observeActiveWallets().first()
        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }
        val incomeCats = categories.filter { it.type == TransactionType.INCOME }
        if (expenseCats.isEmpty() || incomeCats.isEmpty()) return false

        fun catId(namePrefix: String, type: TransactionType): Long {
            val pool = if (type == TransactionType.EXPENSE) expenseCats else incomeCats
            return pool.firstOrNull { it.name.startsWith(namePrefix, ignoreCase = true) }?.id
                ?: pool.first().id
        }

        fun walletId(namePrefix: String): Long? {
            return wallets.firstOrNull { it.name.contains(namePrefix, ignoreCase = true) }?.id
                ?: wallets.firstOrNull()?.id
        }

        val cashId = walletId("Tunai")
        val bankId = walletId("Bank")
        val ewalletId = walletId("E-Wallet")

        val now = System.currentTimeMillis()
        val baseId = SyncIdGenerator.nextId(nowMillis = now)
        val todayEpoch = today.toEpochDay()
        val firstOfMonth = today.withDayOfMonth(1).toEpochDay()

        val samples = listOf(
            TransactionEntity(
                id = baseId,
                amount = 8_500_000L,
                type = TransactionType.INCOME,
                categoryId = catId("Gaji", TransactionType.INCOME),
                walletId = bankId,
                note = "Gaji bulanan",
                epochDay = firstOfMonth,
                createdAtMillis = now - 800_000L,
            ),
            TransactionEntity(
                id = baseId + 1L,
                amount = 42_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Makan", TransactionType.EXPENSE),
                walletId = ewalletId,
                note = "Makan siang kantor",
                epochDay = todayEpoch,
                createdAtMillis = now - 10_000L,
            ),
            TransactionEntity(
                id = baseId + 2L,
                amount = 28_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Kopi", TransactionType.EXPENSE),
                walletId = ewalletId,
                note = "Es kopi susu",
                epochDay = todayEpoch,
                createdAtMillis = now - 20_000L,
            ),
            TransactionEntity(
                id = baseId + 3L,
                amount = 34_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Transport", TransactionType.EXPENSE),
                walletId = cashId,
                note = "Ojek & KRL",
                epochDay = (todayEpoch - 1L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 100_000L,
            ),
            TransactionEntity(
                id = baseId + 4L,
                amount = 165_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Belanja", TransactionType.EXPENSE),
                walletId = bankId,
                note = "Kebutuhan dapur mingguan",
                epochDay = (todayEpoch - 1L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 110_000L,
            ),
            TransactionEntity(
                id = baseId + 5L,
                amount = 350_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Tagihan", TransactionType.EXPENSE),
                walletId = bankId,
                note = "Internet & listrik",
                epochDay = (todayEpoch - 2L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 200_000L,
            ),
            TransactionEntity(
                id = baseId + 6L,
                amount = 75_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Hiburan", TransactionType.EXPENSE),
                walletId = ewalletId,
                note = "Tiket bioskop",
                epochDay = (todayEpoch - 3L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 300_000L,
            ),
            TransactionEntity(
                id = baseId + 7L,
                amount = 1_250_000L,
                type = TransactionType.INCOME,
                categoryId = catId("Proyek", TransactionType.INCOME),
                walletId = bankId,
                note = "Desain UI lepas",
                epochDay = (todayEpoch - 4L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 400_000L,
            ),
            TransactionEntity(
                id = baseId + 8L,
                amount = 95_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Kesehatan", TransactionType.EXPENSE),
                walletId = cashId,
                note = "Vitamin & apotek",
                epochDay = (todayEpoch - 5L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 500_000L,
            ),
            TransactionEntity(
                id = baseId + 9L,
                amount = 58_000L,
                type = TransactionType.EXPENSE,
                categoryId = catId("Makan", TransactionType.EXPENSE),
                walletId = cashId,
                note = "Makan malam",
                epochDay = (todayEpoch - 6L).coerceAtLeast(firstOfMonth),
                createdAtMillis = now - 600_000L,
            ),
        )

        transactionDao.insertAll(samples)
        syncOutboxHelper.recordBulkUpserts(
            samples.map { tx ->
                PendingSyncEntity(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = tx.id,
                    action = SyncAction.UPSERT,
                    updatedAtMillis = now,
                )
            },
        )
        return true
    }
}

internal data class ClearTransactionsSyncPlan(
    val deletedCount: Int,
    val resetBills: List<PlannedBillEntity>,
    val outboxOps: List<PendingSyncEntity>,
)

internal fun buildClearTransactionsSyncPlan(
    localTransactionIds: List<Long>,
    pendingTransactionIds: List<Long>,
    existingBills: List<PlannedBillEntity>,
    nowMillis: Long,
): ClearTransactionsSyncPlan {
    val allTxIds = (localTransactionIds + pendingTransactionIds)
        .filter { it > 0L }
        .distinct()
    val resetBills = existingBills
        .filter { it.paidTransactionId != null }
        .map { it.copy(isPaid = false, paidTransactionId = null) }
    val txDeleteOps = allTxIds.map { txId ->
        PendingSyncEntity(
            entityType = SyncEntityType.TRANSACTION,
            entityId = txId,
            action = SyncAction.DELETE,
            updatedAtMillis = nowMillis,
        )
    }
    val billUpsertOps = resetBills.map { bill ->
        PendingSyncEntity(
            entityType = SyncEntityType.BILL,
            entityId = bill.id,
            action = SyncAction.UPSERT,
            updatedAtMillis = nowMillis + 1L,
        )
    }
    return ClearTransactionsSyncPlan(
        deletedCount = localTransactionIds.size,
        resetBills = resetBills,
        outboxOps = txDeleteOps + billUpsertOps,
    )
}
