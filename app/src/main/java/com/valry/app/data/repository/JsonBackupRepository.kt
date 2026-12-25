package com.valry.app.data.repository

import androidx.room.withTransaction
import com.valry.app.BuildConfig
import com.valry.app.data.local.BackupEncryptionPreferences
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.domain.backup.BackupEncryptionCodec
import com.valry.app.domain.backup.JsonRestoreMode
import com.valry.app.domain.backup.ValryBackupPayload
import com.valry.app.domain.backup.ValryBackupRestorePlanner
import com.valry.app.domain.backup.ValryBackupSummary
import com.valry.app.domain.backup.ValryJsonBackupCodec
import com.valry.app.domain.backup.ValryRestorePlan
import com.valry.app.domain.backup.ValryRestoreResult
import com.valry.app.domain.backup.toBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JsonBackupRepository @Inject constructor(
    private val database: ValryDatabase,
    private val categoryDao: CategoryDao,
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val planningDao: PlanningDao,
    private val pendingSyncDao: PendingSyncDao,
    private val syncOutboxHelper: SyncOutboxHelper,
    private val backupEncryptionPreferences: BackupEncryptionPreferences,
) {

    suspend fun getCurrentSnapshotSummary(): ValryBackupSummary = withContext(Dispatchers.IO) {
        database.withTransaction {
            ValryBackupSummary(
                categoriesCount = categoryDao.getAllSnapshot().size,
                walletsCount = walletDao.getAllSnapshot().size,
                transactionsCount = transactionDao.getAllEntitiesSnapshot().size,
                budgetsCount = planningDao.getAllBudgetsSnapshot().size,
                billsCount = planningDao.getAllBillsSnapshot().size,
                goalsCount = planningDao.getAllSavingGoalsSnapshot().size,
                appVersion = BuildConfig.VERSION_NAME,
            )
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = database.withTransaction {
            ValryBackupPayload(
                format = ValryJsonBackupCodec.FORMAT_ID,
                schemaVersion = ValryJsonBackupCodec.CURRENT_SCHEMA_VERSION,
                dbVersion = 3,
                appVersion = BuildConfig.VERSION_NAME,
                exportedAtMillis = System.currentTimeMillis(),
                categories = categoryDao.getAllSnapshot().map { it.toBackup() },
                wallets = walletDao.getAllSnapshot().map { it.toBackup() },
                transactions = transactionDao.getAllEntitiesSnapshot().map { it.toBackup() },
                budgets = planningDao.getAllBudgetsSnapshot().map { it.toBackup() },
                plannedBills = planningDao.getAllBillsSnapshot().map { it.toBackup() },
                savingGoals = planningDao.getAllSavingGoalsSnapshot().map { it.toBackup() },
            )
        }
        val plainJson = ValryJsonBackupCodec.encode(payload)
        val encSettings = backupEncryptionPreferences.readSettings()
        if (encSettings.enabled) {
            val recoveryKey = backupEncryptionPreferences.readRecoveryKeyOrNull()
                ?: throw IllegalStateException(
                    "Kunci pemulihan lokal tidak tersedia. Buat kunci baru di pengaturan Backup & Ekspor Data.",
                )
            BackupEncryptionCodec.encryptPayloadJson(plainJson, recoveryKey)
        } else {
            plainJson
        }
    }

    fun isEncryptedBackup(rawJson: String): Boolean {
        return BackupEncryptionCodec.isEncryptedBackupJson(rawJson)
    }

    fun parseBackupJson(rawJson: String): Result<ValryBackupPayload> {
        return ValryJsonBackupCodec.decodeAndValidate(rawJson)
    }

    fun parseEncryptedBackupJson(
        rawJson: String,
        recoveryKey: String,
    ): Result<ValryBackupPayload> {
        return BackupEncryptionCodec.decryptPayloadJson(rawJson, recoveryKey).fold(
            onSuccess = { decrypted -> ValryJsonBackupCodec.decodeAndValidate(decrypted) },
            onFailure = { err -> Result.failure(err) },
        )
    }

    suspend fun restoreBackup(
        payload: ValryBackupPayload,
        mode: JsonRestoreMode,
    ): ValryRestoreResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val appliedPlan = database.withTransaction {
            val existingCategories = categoryDao.getAllSnapshot()
            val existingWallets = walletDao.getAllSnapshot()
            val existingTransactions = transactionDao.getAllEntitiesSnapshot()
            val existingBudgets = planningDao.getAllBudgetsSnapshot()
            val existingBills = planningDao.getAllBillsSnapshot()
            val existingGoals = planningDao.getAllSavingGoalsSnapshot()

            val plan = when (mode) {
                JsonRestoreMode.REPLACE -> ValryBackupRestorePlanner.buildReplacePlan(
                    payload = payload,
                    existingCategories = existingCategories,
                    existingWallets = existingWallets,
                    existingTransactions = existingTransactions,
                    existingBudgets = existingBudgets,
                    existingBills = existingBills,
                    existingGoals = existingGoals,
                )
                JsonRestoreMode.MERGE -> ValryBackupRestorePlanner.buildMergePlan(
                    payload = payload,
                    existingCategories = existingCategories,
                    existingWallets = existingWallets,
                    existingTransactions = existingTransactions,
                    existingBudgets = existingBudgets,
                    existingBills = existingBills,
                    existingGoals = existingGoals,
                )
            }

            if (mode == JsonRestoreMode.REPLACE) {
                // Delete child tables before parent tables to satisfy Room foreign keys.
                planningDao.deleteAllBills()
                planningDao.deleteAllBudgets()
                transactionDao.deleteAll()
                planningDao.deleteAllSavingGoals()
                walletDao.deleteAll()
                categoryDao.deleteAll()
            }

            // Insert parent tables before child tables to satisfy Room foreign keys.
            if (plan.categoriesToUpsert.isNotEmpty()) {
                categoryDao.upsertAll(plan.categoriesToUpsert)
            }
            if (plan.walletsToUpsert.isNotEmpty()) {
                walletDao.upsertAll(plan.walletsToUpsert)
            }
            if (plan.transactionsToUpsert.isNotEmpty()) {
                transactionDao.insertAll(plan.transactionsToUpsert)
            }
            if (plan.budgetsToUpsert.isNotEmpty()) {
                planningDao.upsertAllBudgets(plan.budgetsToUpsert)
            }
            if (plan.billsToUpsert.isNotEmpty()) {
                planningDao.upsertAllBills(plan.billsToUpsert)
            }
            if (plan.goalsToUpsert.isNotEmpty()) {
                planningDao.upsertAllSavingGoals(plan.goalsToUpsert)
            }

            val outboxOps = buildOutboxOps(plan, now)
            if (outboxOps.isNotEmpty()) {
                pendingSyncDao.upsertOps(outboxOps)
            }
            plan
        }

        syncOutboxHelper.requestFlush()

        ValryRestoreResult(
            categoriesCount = appliedPlan.categoriesToUpsert.size,
            walletsCount = appliedPlan.walletsToUpsert.size,
            transactionsCount = appliedPlan.transactionsToUpsert.size,
            budgetsCount = appliedPlan.budgetsToUpsert.size,
            billsCount = appliedPlan.billsToUpsert.size,
            goalsCount = appliedPlan.goalsToUpsert.size,
            mode = mode,
        )
    }

    private fun buildOutboxOps(plan: ValryRestorePlan, nowMillis: Long): List<PendingSyncEntity> {
        val ops = mutableListOf<PendingSyncEntity>()
        fun addDeletes(type: String, ids: List<Long>) {
            ids.forEach { id ->
                if (id > 0L) ops += PendingSyncEntity(type, id, SyncAction.DELETE, nowMillis)
            }
        }
        fun addUpserts(type: String, ids: List<Long>) {
            ids.forEach { id ->
                if (id > 0L) ops += PendingSyncEntity(type, id, SyncAction.UPSERT, nowMillis)
            }
        }
        addDeletes(SyncEntityType.BILL, plan.deletedBillIds)
        addDeletes(SyncEntityType.BUDGET, plan.deletedBudgetIds)
        addDeletes(SyncEntityType.TRANSACTION, plan.deletedTransactionIds)
        addDeletes(SyncEntityType.GOAL, plan.deletedGoalIds)
        addDeletes(SyncEntityType.WALLET, plan.deletedWalletIds)
        addDeletes(SyncEntityType.CATEGORY, plan.deletedCategoryIds)

        addUpserts(SyncEntityType.CATEGORY, plan.categoriesToUpsert.map { it.id })
        addUpserts(SyncEntityType.WALLET, plan.walletsToUpsert.map { it.id })
        addUpserts(SyncEntityType.TRANSACTION, plan.transactionsToUpsert.map { it.id })
        addUpserts(SyncEntityType.BUDGET, plan.budgetsToUpsert.map { it.id })
        addUpserts(SyncEntityType.BILL, plan.billsToUpsert.map { it.id })
        addUpserts(SyncEntityType.GOAL, plan.goalsToUpsert.map { it.id })
        return ops
    }
}
