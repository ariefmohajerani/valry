package com.valry.app.domain.backup

import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.TransactionType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorKey: String,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class BackupWallet(
    val id: Long,
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val initialBalance: Long,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val amount: Long,
    val type: String,
    val categoryId: Long,
    val walletId: Long? = null,
    val note: String = "",
    val epochDay: Long,
    val createdAtMillis: Long,
)

@Serializable
data class BackupBudget(
    val id: Long,
    val yearMonth: String,
    val categoryId: Long? = null,
    val limitAmount: Long,
)

@Serializable
data class BackupPlannedBill(
    val id: Long,
    val title: String,
    val amount: Long,
    val categoryId: Long,
    val dueEpochDay: Long,
    val isPaid: Boolean = false,
    val paidTransactionId: Long? = null,
    val recurrence: String = BillRecurrence.ONCE.wireKey,
    val reminderDaysBefore: Int = -1,
)

@Serializable
data class BackupSavingGoal(
    val id: Long,
    val title: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val iconKey: String,
    val colorKey: String,
    val targetEpochDay: Long? = null,
    val createdAtMillis: Long,
)

@Serializable
data class ValryBackupPayload(
    val format: String = ValryJsonBackupCodec.FORMAT_ID,
    val schemaVersion: Int = ValryJsonBackupCodec.CURRENT_SCHEMA_VERSION,
    val dbVersion: Int = 3,
    val appVersion: String = "",
    val exportedAtMillis: Long = 0L,
    val categories: List<BackupCategory> = emptyList(),
    val wallets: List<BackupWallet> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val plannedBills: List<BackupPlannedBill> = emptyList(),
    val savingGoals: List<BackupSavingGoal> = emptyList(),
)

data class ValryBackupSummary(
    val categoriesCount: Int = 0,
    val walletsCount: Int = 0,
    val transactionsCount: Int = 0,
    val budgetsCount: Int = 0,
    val billsCount: Int = 0,
    val goalsCount: Int = 0,
    val exportedAtMillis: Long = 0L,
    val appVersion: String = "",
    val schemaVersion: Int = ValryJsonBackupCodec.CURRENT_SCHEMA_VERSION,
) {
    val totalRecords: Int
        get() = categoriesCount + walletsCount + transactionsCount + budgetsCount + billsCount + goalsCount
}

enum class JsonRestoreMode {
    MERGE,
    REPLACE,
}

data class ValryRestoreResult(
    val categoriesCount: Int,
    val walletsCount: Int,
    val transactionsCount: Int,
    val budgetsCount: Int,
    val billsCount: Int,
    val goalsCount: Int,
    val mode: JsonRestoreMode,
)

data class ValryRestorePlan(
    val categoriesToUpsert: List<CategoryEntity>,
    val walletsToUpsert: List<WalletEntity>,
    val transactionsToUpsert: List<TransactionEntity>,
    val budgetsToUpsert: List<BudgetEntity>,
    val billsToUpsert: List<PlannedBillEntity>,
    val goalsToUpsert: List<SavingGoalEntity>,
    val deletedCategoryIds: List<Long> = emptyList(),
    val deletedWalletIds: List<Long> = emptyList(),
    val deletedTransactionIds: List<Long> = emptyList(),
    val deletedBudgetIds: List<Long> = emptyList(),
    val deletedBillIds: List<Long> = emptyList(),
    val deletedGoalIds: List<Long> = emptyList(),
)

object ValryJsonBackupCodec {
    const val FORMAT_ID = "valry-backup"
    const val CURRENT_SCHEMA_VERSION = 1

    private val encoderJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val decoderJson = Json {
        ignoreUnknownKeys = true
    }

    fun encode(payload: ValryBackupPayload): String {
        return encoderJson.encodeToString(ValryBackupPayload.serializer(), payload)
    }

    fun decodeAndValidate(rawJson: String): Result<ValryBackupPayload> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Berkas backup kosong." }

        val payload = try {
            decoderJson.decodeFromString(ValryBackupPayload.serializer(), trimmed)
        } catch (err: Throwable) {
            throw IllegalArgumentException("Format JSON tidak valid atau berkas rusak.", err)
        }

        require(payload.format == FORMAT_ID) {
            "Berkas ini bukan backup resmi Valry."
        }
        require(payload.schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
            "Versi backup (${payload.schemaVersion}) belum didukung oleh versi aplikasi ini."
        }

        val categoryIds = HashSet<Long>(payload.categories.size)
        payload.categories.forEach { cat ->
            require(cat.id > 0L) { "ID kategori tidak valid pada berkas backup." }
            require(cat.name.isNotBlank()) { "Nama kategori kosong pada berkas backup." }
            parseTransactionType(cat.type, "kategori ${cat.name}")
            require(categoryIds.add(cat.id)) { "Ditemukan duplikasi ID kategori (${cat.id})." }
        }

        val walletIds = HashSet<Long>(payload.wallets.size)
        payload.wallets.forEach { wallet ->
            require(wallet.id > 0L) { "ID dompet tidak valid pada berkas backup." }
            require(wallet.name.isNotBlank()) { "Nama dompet kosong pada berkas backup." }
            require(wallet.initialBalance >= 0L) { "Saldo awal dompet ${wallet.name} tidak boleh negatif." }
            require(walletIds.add(wallet.id)) { "Ditemukan duplikasi ID dompet (${wallet.id})." }
        }

        val transactionIds = HashSet<Long>(payload.transactions.size)
        payload.transactions.forEach { tx ->
            require(tx.id > 0L) { "ID transaksi tidak valid pada berkas backup." }
            require(tx.amount >= 0L) { "Nominal transaksi tidak boleh negatif." }
            parseTransactionType(tx.type, "transaksi ${tx.id}")
            require(tx.categoryId in categoryIds) {
                "Referensi kategori tidak ditemukan untuk transaksi #${tx.id}."
            }
            if (tx.walletId != null) {
                require(tx.walletId in walletIds) {
                    "Referensi dompet tidak ditemukan untuk transaksi #${tx.id}."
                }
            }
            require(transactionIds.add(tx.id)) { "Ditemukan duplikasi ID transaksi (${tx.id})." }
        }

        payload.budgets.forEach { budget ->
            require(budget.id > 0L) { "ID anggaran tidak valid pada berkas backup." }
            require(budget.yearMonth.matches(YEAR_MONTH_REGEX)) {
                "Format bulan anggaran (${budget.yearMonth}) tidak valid."
            }
            require(budget.limitAmount >= 0L) { "Batas anggaran tidak boleh negatif." }
            if (budget.categoryId != null) {
                require(budget.categoryId in categoryIds) {
                    "Referensi kategori tidak ditemukan untuk anggaran ${budget.yearMonth}."
                }
            }
        }

        payload.plannedBills.forEach { bill ->
            require(bill.id > 0L) { "ID tagihan tidak valid pada berkas backup." }
            require(bill.title.isNotBlank()) { "Judul tagihan kosong pada berkas backup." }
            require(bill.amount >= 0L) { "Nominal tagihan ${bill.title} tidak boleh negatif." }
            require(bill.categoryId in categoryIds) {
                "Referensi kategori tidak ditemukan untuk tagihan ${bill.title}."
            }
        }

        payload.savingGoals.forEach { goal ->
            require(goal.id > 0L) { "ID tujuan tabungan tidak valid pada berkas backup." }
            require(goal.title.isNotBlank()) { "Judul tujuan tabungan kosong pada berkas backup." }
            require(goal.targetAmount > 0L) { "Target tujuan tabungan ${goal.title} harus lebih dari 0." }
            require(goal.currentAmount >= 0L) { "Progres tujuan tabungan ${goal.title} tidak boleh negatif." }
        }

        payload
    }

    fun summarize(payload: ValryBackupPayload): ValryBackupSummary = ValryBackupSummary(
        categoriesCount = payload.categories.size,
        walletsCount = payload.wallets.size,
        transactionsCount = payload.transactions.size,
        budgetsCount = payload.budgets.size,
        billsCount = payload.plannedBills.size,
        goalsCount = payload.savingGoals.size,
        exportedAtMillis = payload.exportedAtMillis,
        appVersion = payload.appVersion,
        schemaVersion = payload.schemaVersion,
    )

    internal fun parseTransactionType(raw: String, label: String): TransactionType {
        return when (raw.trim().uppercase(Locale.ROOT)) {
            TransactionType.INCOME.name -> TransactionType.INCOME
            TransactionType.EXPENSE.name -> TransactionType.EXPENSE
            else -> throw IllegalArgumentException("Tipe transaksi tidak dikenali untuk $label.")
        }
    }

    private val YEAR_MONTH_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
}

object ValryBackupRestorePlanner {

    fun buildReplacePlan(
        payload: ValryBackupPayload,
        existingCategories: List<CategoryEntity>,
        existingWallets: List<WalletEntity>,
        existingTransactions: List<TransactionEntity>,
        existingBudgets: List<BudgetEntity>,
        existingBills: List<PlannedBillEntity>,
        existingGoals: List<SavingGoalEntity>,
    ): ValryRestorePlan {
        val categories = payload.categories.map { it.toEntity(it.id) }
        val wallets = payload.wallets.map { it.toEntity(it.id) }
        val transactions = payload.transactions.map { it.toEntity(it.id, it.categoryId, it.walletId) }
        val txIds = transactions.map { it.id }.toSet()
        val budgets = payload.budgets.map { it.toEntity(it.id, it.categoryId) }
        val bills = payload.plannedBills.map { bill ->
            bill.toEntity(
                id = bill.id,
                categoryId = bill.categoryId,
                paidTransactionId = bill.paidTransactionId?.takeIf { it in txIds },
            )
        }
        val goals = payload.savingGoals.map { it.toEntity(it.id) }

        return ValryRestorePlan(
            categoriesToUpsert = categories,
            walletsToUpsert = wallets,
            transactionsToUpsert = transactions,
            budgetsToUpsert = budgets,
            billsToUpsert = bills,
            goalsToUpsert = goals,
            deletedCategoryIds = existingCategories.map { it.id }.filterNot { it in categories.map(CategoryEntity::id).toSet() },
            deletedWalletIds = existingWallets.map { it.id }.filterNot { it in wallets.map(WalletEntity::id).toSet() },
            deletedTransactionIds = existingTransactions.map { it.id }.filterNot { it in txIds },
            deletedBudgetIds = existingBudgets.map { it.id }.filterNot { it in budgets.map(BudgetEntity::id).toSet() },
            deletedBillIds = existingBills.map { it.id }.filterNot { it in bills.map(PlannedBillEntity::id).toSet() },
            deletedGoalIds = existingGoals.map { it.id }.filterNot { it in goals.map(SavingGoalEntity::id).toSet() },
        )
    }

    fun buildMergePlan(
        payload: ValryBackupPayload,
        existingCategories: List<CategoryEntity>,
        existingWallets: List<WalletEntity>,
        existingTransactions: List<TransactionEntity>,
        existingBudgets: List<BudgetEntity>,
        existingBills: List<PlannedBillEntity>,
        existingGoals: List<SavingGoalEntity>,
        allocateId: () -> Long = { SyncIdGenerator.nextId() },
    ): ValryRestorePlan {
        val usedIds = HashSet<Long>()
        fun reserveExisting(ids: Iterable<Long>) {
            ids.forEach { usedIds.add(it) }
        }
        reserveExisting(existingCategories.map { it.id })
        reserveExisting(existingWallets.map { it.id })
        reserveExisting(existingTransactions.map { it.id })
        reserveExisting(existingBudgets.map { it.id })
        reserveExisting(existingBills.map { it.id })
        reserveExisting(existingGoals.map { it.id })

        fun nextUniqueId(preferred: Long): Long {
            if (preferred > 0L && usedIds.add(preferred)) return preferred
            var candidate = allocateId()
            while (candidate <= 0L || !usedIds.add(candidate)) {
                candidate = allocateId() + 1L
            }
            return candidate
        }

        // 1. Categories: match by same name+type (case-insensitive) or identical id+type.
        val existingCatByKey = existingCategories.associateBy {
            categoryKey(it.name, it.type)
        }.toMutableMap()
        val existingCatById = existingCategories.associateBy { it.id }
        val categoryIdMap = HashMap<Long, Long>()
        val categoriesToUpsert = mutableListOf<CategoryEntity>()

        payload.categories.forEach { backupCat ->
            val type = ValryJsonBackupCodec.parseTransactionType(backupCat.type, "kategori ${backupCat.name}")
            val key = categoryKey(backupCat.name, type)
            val matchedByKey = existingCatByKey[key]
            val matchedById = existingCatById[backupCat.id]?.takeIf { it.type == type }
            val resolved = matchedByKey ?: matchedById
            if (resolved != null) {
                categoryIdMap[backupCat.id] = resolved.id
                // Unarchive only when incoming backup marks the category active again.
                if (resolved.isArchived && !backupCat.isArchived) {
                    categoriesToUpsert += resolved.copy(isArchived = false)
                }
            } else {
                val newId = nextUniqueId(backupCat.id)
                val entity = backupCat.toEntity(newId)
                categoryIdMap[backupCat.id] = newId
                existingCatByKey[key] = entity
                categoriesToUpsert += entity
            }
        }

        // 2. Wallets: match by name (case-insensitive) or exact id when names match.
        val existingWalletByName = existingWallets.associateBy {
            normalizeText(it.name)
        }.toMutableMap()
        val walletIdMap = HashMap<Long, Long>()
        val walletsToUpsert = mutableListOf<WalletEntity>()

        payload.wallets.forEach { backupWallet ->
            val key = normalizeText(backupWallet.name)
            val matched = existingWalletByName[key]
            if (matched != null) {
                walletIdMap[backupWallet.id] = matched.id
                if (matched.isArchived && !backupWallet.isArchived) {
                    walletsToUpsert += matched.copy(isArchived = false)
                }
            } else {
                val newId = nextUniqueId(backupWallet.id)
                val entity = backupWallet.toEntity(newId)
                walletIdMap[backupWallet.id] = newId
                existingWalletByName[key] = entity
                walletsToUpsert += entity
            }
        }

        // 3. Transactions: avoid overwriting an unrelated local transaction that shares a small auto-increment id.
        val existingTxById = existingTransactions.associateBy { it.id }
        val txIdMap = HashMap<Long, Long>()
        val transactionsToUpsert = mutableListOf<TransactionEntity>()

        payload.transactions.forEach { backupTx ->
            val mappedCategoryId = categoryIdMap.getValue(backupTx.categoryId)
            val mappedWalletId = backupTx.walletId?.let { walletIdMap[it] }
            val existing = existingTxById[backupTx.id]
            val targetId = if (existing != null && existing.createdAtMillis == backupTx.createdAtMillis) {
                existing.id
            } else {
                nextUniqueId(backupTx.id)
            }
            txIdMap[backupTx.id] = targetId
            transactionsToUpsert += backupTx.toEntity(
                id = targetId,
                categoryId = mappedCategoryId,
                walletId = mappedWalletId,
            )
        }

        // 4. Budgets: deduplicate by (yearMonth, remappedCategoryId).
        val existingBudgetByScope = existingBudgets.associateBy {
            budgetScopeKey(it.yearMonth, it.categoryId)
        }.toMutableMap()
        val budgetsToUpsert = mutableListOf<BudgetEntity>()

        payload.budgets.forEach { backupBudget ->
            val mappedCatId = backupBudget.categoryId?.let { categoryIdMap[it] }
            val scopeKey = budgetScopeKey(backupBudget.yearMonth, mappedCatId)
            val existing = existingBudgetByScope[scopeKey]
            val targetId = existing?.id ?: nextUniqueId(backupBudget.id)
            val entity = backupBudget.toEntity(id = targetId, categoryId = mappedCatId)
            existingBudgetByScope[scopeKey] = entity
            budgetsToUpsert += entity
        }

        // 5. Planned bills: deduplicate by normalized title + dueEpochDay + amount.
        val existingBillByKey = existingBills.associateBy {
            billKey(it.title, it.dueEpochDay, it.amount)
        }.toMutableMap()
        val allValidTxIds = existingTxById.keys + txIdMap.values
        val billsToUpsert = mutableListOf<PlannedBillEntity>()

        payload.plannedBills.forEach { backupBill ->
            val mappedCatId = categoryIdMap.getValue(backupBill.categoryId)
            val mappedPaidTxId = backupBill.paidTransactionId?.let { txIdMap[it] }?.takeIf { it in allValidTxIds }
            val key = billKey(backupBill.title, backupBill.dueEpochDay, backupBill.amount)
            val existing = existingBillByKey[key]
            val targetId = existing?.id ?: nextUniqueId(backupBill.id)
            val entity = backupBill.toEntity(
                id = targetId,
                categoryId = mappedCatId,
                paidTransactionId = mappedPaidTxId,
            )
            existingBillByKey[key] = entity
            billsToUpsert += entity
        }

        // 6. Saving goals: deduplicate by normalized title + createdAtMillis.
        val existingGoalByKey = existingGoals.associateBy {
            goalKey(it.title, it.createdAtMillis)
        }.toMutableMap()
        val goalsToUpsert = mutableListOf<SavingGoalEntity>()

        payload.savingGoals.forEach { backupGoal ->
            val key = goalKey(backupGoal.title, backupGoal.createdAtMillis)
            val existing = existingGoalByKey[key]
            val targetId = existing?.id ?: nextUniqueId(backupGoal.id)
            val entity = backupGoal.toEntity(targetId)
            existingGoalByKey[key] = entity
            goalsToUpsert += entity
        }

        return ValryRestorePlan(
            categoriesToUpsert = categoriesToUpsert,
            walletsToUpsert = walletsToUpsert,
            transactionsToUpsert = transactionsToUpsert,
            budgetsToUpsert = budgetsToUpsert,
            billsToUpsert = billsToUpsert,
            goalsToUpsert = goalsToUpsert,
        )
    }

    private fun normalizeText(value: String): String = value.trim().lowercase(Locale.ROOT)

    private fun categoryKey(name: String, type: TransactionType): String =
        "${type.name}:${normalizeText(name)}"

    private fun budgetScopeKey(yearMonth: String, categoryId: Long?): String =
        "$yearMonth:${categoryId ?: "OVERALL"}"

    private fun billKey(title: String, dueEpochDay: Long, amount: Long): String =
        "${normalizeText(title)}:$dueEpochDay:$amount"

    private fun goalKey(title: String, createdAtMillis: Long): String =
        "${normalizeText(title)}:$createdAtMillis"
}

private fun BackupCategory.toEntity(id: Long): CategoryEntity = CategoryEntity(
    id = id,
    name = name.trim(),
    type = ValryJsonBackupCodec.parseTransactionType(type, "kategori $name"),
    iconKey = iconKey,
    colorKey = colorKey,
    isDefault = isDefault,
    isArchived = isArchived,
    sortOrder = sortOrder,
)

private fun BackupWallet.toEntity(id: Long): WalletEntity = WalletEntity(
    id = id,
    name = name.trim(),
    iconKey = iconKey,
    colorKey = colorKey,
    initialBalance = initialBalance,
    isArchived = isArchived,
    sortOrder = sortOrder,
)

private fun BackupTransaction.toEntity(
    id: Long,
    categoryId: Long,
    walletId: Long?,
): TransactionEntity = TransactionEntity(
    id = id,
    amount = amount,
    type = ValryJsonBackupCodec.parseTransactionType(type, "transaksi $id"),
    categoryId = categoryId,
    walletId = walletId,
    note = note,
    epochDay = epochDay,
    createdAtMillis = createdAtMillis,
)

private fun BackupBudget.toEntity(
    id: Long,
    categoryId: Long?,
): BudgetEntity = BudgetEntity(
    id = id,
    yearMonth = yearMonth,
    categoryId = categoryId,
    limitAmount = limitAmount,
)

private fun BackupPlannedBill.toEntity(
    id: Long,
    categoryId: Long,
    paidTransactionId: Long?,
): PlannedBillEntity = PlannedBillEntity(
    id = id,
    title = title.trim(),
    amount = amount,
    categoryId = categoryId,
    dueEpochDay = dueEpochDay,
    isPaid = isPaid,
    paidTransactionId = paidTransactionId,
    recurrence = BillRecurrence.fromWireKey(recurrence).wireKey,
    reminderDaysBefore = reminderDaysBefore.coerceIn(-1, 30),
)

private fun BackupSavingGoal.toEntity(id: Long): SavingGoalEntity = SavingGoalEntity(
    id = id,
    title = title.trim(),
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    iconKey = iconKey,
    colorKey = colorKey,
    targetEpochDay = targetEpochDay,
    createdAtMillis = createdAtMillis,
)

fun CategoryEntity.toBackup(): BackupCategory = BackupCategory(
    id = id,
    name = name,
    type = type.name,
    iconKey = iconKey,
    colorKey = colorKey,
    isDefault = isDefault,
    isArchived = isArchived,
    sortOrder = sortOrder,
)

fun WalletEntity.toBackup(): BackupWallet = BackupWallet(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    initialBalance = initialBalance,
    isArchived = isArchived,
    sortOrder = sortOrder,
)

fun TransactionEntity.toBackup(): BackupTransaction = BackupTransaction(
    id = id,
    amount = amount,
    type = type.name,
    categoryId = categoryId,
    walletId = walletId,
    note = note,
    epochDay = epochDay,
    createdAtMillis = createdAtMillis,
)

fun BudgetEntity.toBackup(): BackupBudget = BackupBudget(
    id = id,
    yearMonth = yearMonth,
    categoryId = categoryId,
    limitAmount = limitAmount,
)

fun PlannedBillEntity.toBackup(): BackupPlannedBill = BackupPlannedBill(
    id = id,
    title = title,
    amount = amount,
    categoryId = categoryId,
    dueEpochDay = dueEpochDay,
    isPaid = isPaid,
    paidTransactionId = paidTransactionId,
    recurrence = recurrence,
    reminderDaysBefore = reminderDaysBefore,
)

fun SavingGoalEntity.toBackup(): BackupSavingGoal = BackupSavingGoal(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    iconKey = iconKey,
    colorKey = colorKey,
    targetEpochDay = targetEpochDay,
    createdAtMillis = createdAtMillis,
)
