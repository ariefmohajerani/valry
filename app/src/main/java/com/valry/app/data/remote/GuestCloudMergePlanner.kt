package com.valry.app.data.remote

import androidx.compose.runtime.Immutable
import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.DefaultWallets
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity

enum class GuestDataMigrationChoice {
    CARRY_OVER_LOCAL_DATA,
    USE_CLOUD_OR_START_CLEAN,
}

@Immutable
data class GuestLocalDataSummary(
    val transactionCount: Int = 0,
    val customOrModifiedWalletCount: Int = 0,
    val customOrModifiedCategoryCount: Int = 0,
    val planningItemCount: Int = 0,
) {
    val hasAnyUserData: Boolean
        get() = transactionCount > 0 ||
            customOrModifiedWalletCount > 0 ||
            customOrModifiedCategoryCount > 0 ||
            planningItemCount > 0
}

data class GuestCloudMergePlan(
    val categoriesToUpsertLocally: List<CategoryEntity>,
    val walletsToUpsertLocally: List<WalletEntity>,
    val transactionsToUpsertLocally: List<TransactionEntity>,
    val budgetsToUpsertLocally: List<BudgetEntity>,
    val obsoleteLocalBudgetIdsToDelete: List<Long>,
    val billsToUpsertLocally: List<PlannedBillEntity>,
    val goalsToUpsertLocally: List<SavingGoalEntity>,
    val outboxOps: List<PendingSyncEntity>,
)

object GuestCloudMergePlanner {

    private val genericGuestPlaceholders = setOf(
        "tamu",
        "guest",
        "tamu valry",
        "valry guest",
        "teman valry",
        "valry friend",
        "pengguna valry",
        "valry user",
    )

    fun summarizeLocalData(
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        bills: List<PlannedBillEntity>,
        goals: List<SavingGoalEntity>,
    ): GuestLocalDataSummary {
        val seedCategories = DefaultCategories.initialSeeds.associateBy { it.id }
        val seedWallets = DefaultWallets.initialSeeds.associateBy { it.id }

        val customOrModifiedCats = categories.count { cat ->
            val seed = seedCategories[cat.id]
            seed == null || isCategoryModifiedFromSeed(cat, seed)
        }
        val customOrModifiedWallets = wallets.count { wallet ->
            val seed = seedWallets[wallet.id]
            seed == null || isWalletModifiedFromSeed(wallet, seed)
        }

        return GuestLocalDataSummary(
            transactionCount = transactions.size,
            customOrModifiedWalletCount = customOrModifiedWallets,
            customOrModifiedCategoryCount = customOrModifiedCats,
            planningItemCount = budgets.size + bills.size + goals.size,
        )
    }

    fun resolveUpgradedDisplayName(
        currentLocalDisplayName: String,
        cloudDisplayName: String?,
        googleDefaultNickname: String,
    ): String {
        val cloudClean = cloudDisplayName.orEmpty().trim().take(40)
        if (cloudClean.isNotEmpty()) {
            return cloudClean
        }
        val localClean = currentLocalDisplayName.trim().take(40)
        if (localClean.isNotEmpty() && localClean.lowercase() !in genericGuestPlaceholders) {
            return localClean
        }
        return googleDefaultNickname.trim().take(40)
    }

    fun buildFallbackOutboxOps(
        localCategories: List<CategoryEntity>,
        localWallets: List<WalletEntity>,
        localTransactions: List<TransactionEntity>,
        localBudgets: List<BudgetEntity>,
        localBills: List<PlannedBillEntity>,
        localGoals: List<SavingGoalEntity>,
        nowMillis: Long,
    ): List<PendingSyncEntity> {
        val seedCategories = DefaultCategories.initialSeeds.associateBy { it.id }
        val seedWallets = DefaultWallets.initialSeeds.associateBy { it.id }
        val ops = mutableListOf<PendingSyncEntity>()

        localCategories.filter { cat ->
            val seed = seedCategories[cat.id]
            seed == null || isCategoryModifiedFromSeed(cat, seed)
        }.forEach {
            ops += PendingSyncEntity(SyncEntityType.CATEGORY, it.id, SyncAction.UPSERT, nowMillis)
        }

        localWallets.filter { wallet ->
            val seed = seedWallets[wallet.id]
            seed == null || isWalletModifiedFromSeed(wallet, seed)
        }.forEach {
            ops += PendingSyncEntity(SyncEntityType.WALLET, it.id, SyncAction.UPSERT, nowMillis)
        }

        localTransactions.forEach {
            ops += PendingSyncEntity(SyncEntityType.TRANSACTION, it.id, SyncAction.UPSERT, nowMillis)
        }
        localBudgets.forEach {
            ops += PendingSyncEntity(SyncEntityType.BUDGET, it.id, SyncAction.UPSERT, nowMillis)
        }
        localBills.forEach {
            ops += PendingSyncEntity(SyncEntityType.BILL, it.id, SyncAction.UPSERT, nowMillis)
        }
        localGoals.forEach {
            ops += PendingSyncEntity(SyncEntityType.GOAL, it.id, SyncAction.UPSERT, nowMillis)
        }
        return ops
    }

    fun buildGuestToExistingCloudMergePlan(
        localCategories: List<CategoryEntity>,
        localWallets: List<WalletEntity>,
        localTransactions: List<TransactionEntity>,
        localBudgets: List<BudgetEntity>,
        localBills: List<PlannedBillEntity>,
        localGoals: List<SavingGoalEntity>,
        remoteCategories: List<CategoryEntity>,
        remoteWallets: List<WalletEntity>,
        remoteTransactions: List<TransactionEntity>,
        remoteBudgets: List<BudgetEntity>,
        remoteBills: List<PlannedBillEntity>,
        remoteGoals: List<SavingGoalEntity>,
        nowMillis: Long,
    ): GuestCloudMergePlan {
        val seedCategories = DefaultCategories.initialSeeds.associateBy { it.id }
        val seedWallets = DefaultWallets.initialSeeds.associateBy { it.id }

        val localCatMap = localCategories.associateBy { it.id }
        val remoteCatMap = remoteCategories.associateBy { it.id }
        val localActiveTxCategoryIds = localTransactions.map { it.categoryId }.toSet()
        val localActiveTxWalletIds = localTransactions.mapNotNull { it.walletId }.toSet()

        val categoriesToUpsertLocally = mutableListOf<CategoryEntity>()
        val outboxOps = mutableListOf<PendingSyncEntity>()
        val mergedCategoryIds = mutableSetOf<Long>()

        val allCatIds = (localCatMap.keys + remoteCatMap.keys).sorted()
        for (catId in allCatIds) {
            val localCat = localCatMap[catId]
            val remoteCat = remoteCatMap[catId]
            val seedCat = seedCategories[catId]

            when {
                localCat != null && remoteCat == null -> {
                    mergedCategoryIds += catId
                    if (seedCat == null || isCategoryModifiedFromSeed(localCat, seedCat) || catId > SyncIdGenerator.SEED_MAX_ID) {
                        outboxOps += PendingSyncEntity(SyncEntityType.CATEGORY, catId, SyncAction.UPSERT, nowMillis)
                    }
                }
                localCat == null && remoteCat != null -> {
                    mergedCategoryIds += catId
                    categoriesToUpsertLocally += remoteCat
                }
                localCat != null && remoteCat != null -> {
                    mergedCategoryIds += catId
                    val localWasModified = seedCat == null || isCategoryModifiedFromSeed(localCat, seedCat)
                    val needsUnarchiveForLocalTx = remoteCat.isArchived && catId in localActiveTxCategoryIds
                    if (localWasModified) {
                        val mergedCat = if (needsUnarchiveForLocalTx) localCat.copy(isArchived = false) else localCat
                        if (mergedCat != localCat) {
                            categoriesToUpsertLocally += mergedCat
                        }
                        if (mergedCat != remoteCat) {
                            outboxOps += PendingSyncEntity(SyncEntityType.CATEGORY, catId, SyncAction.UPSERT, nowMillis)
                        }
                    } else {
                        val chosen = if (needsUnarchiveForLocalTx) remoteCat.copy(isArchived = false) else remoteCat
                        categoriesToUpsertLocally += chosen
                        if (chosen != remoteCat) {
                            outboxOps += PendingSyncEntity(SyncEntityType.CATEGORY, catId, SyncAction.UPSERT, nowMillis)
                        }
                    }
                }
            }
        }

        val localWalletMap = localWallets.associateBy { it.id }
        val remoteWalletMap = remoteWallets.associateBy { it.id }
        val walletsToUpsertLocally = mutableListOf<WalletEntity>()
        val mergedWalletIds = mutableSetOf<Long>()

        val allWalletIds = (localWalletMap.keys + remoteWalletMap.keys).sorted()
        for (walletId in allWalletIds) {
            val localWallet = localWalletMap[walletId]
            val remoteWallet = remoteWalletMap[walletId]
            val seedWallet = seedWallets[walletId]

            when {
                localWallet != null && remoteWallet == null -> {
                    mergedWalletIds += walletId
                    if (seedWallet == null || isWalletModifiedFromSeed(localWallet, seedWallet) || walletId > SyncIdGenerator.SEED_MAX_ID) {
                        outboxOps += PendingSyncEntity(SyncEntityType.WALLET, walletId, SyncAction.UPSERT, nowMillis)
                    }
                }
                localWallet == null && remoteWallet != null -> {
                    mergedWalletIds += walletId
                    walletsToUpsertLocally += remoteWallet
                }
                localWallet != null && remoteWallet != null -> {
                    mergedWalletIds += walletId
                    val localModified = seedWallet == null || isWalletModifiedFromSeed(localWallet, seedWallet)
                    val usedInLocalTx = walletId in localActiveTxWalletIds
                    if (!localModified) {
                        val chosen = if (remoteWallet.isArchived && usedInLocalTx) {
                            remoteWallet.copy(isArchived = false)
                        } else {
                            remoteWallet
                        }
                        walletsToUpsertLocally += chosen
                        if (chosen != remoteWallet) {
                            outboxOps += PendingSyncEntity(SyncEntityType.WALLET, walletId, SyncAction.UPSERT, nowMillis)
                        }
                    } else {
                        val remoteStillMatchesSeed = seedWallet != null && !isWalletModifiedFromSeed(remoteWallet, seedWallet)
                        val mergedName = if (remoteStillMatchesSeed) localWallet.name else remoteWallet.name
                        val mergedIcon = if (remoteStillMatchesSeed) localWallet.iconKey else remoteWallet.iconKey
                        val mergedColor = if (remoteStillMatchesSeed) localWallet.colorKey else remoteWallet.colorKey
                        val mergedBalance = remoteWallet.initialBalance + localWallet.initialBalance
                        val mergedArchived = (remoteWallet.isArchived && localWallet.isArchived) && !usedInLocalTx
                        val mergedWallet = remoteWallet.copy(
                            name = mergedName,
                            iconKey = mergedIcon,
                            colorKey = mergedColor,
                            initialBalance = mergedBalance,
                            isArchived = mergedArchived,
                        )
                        if (mergedWallet != localWallet) {
                            walletsToUpsertLocally += mergedWallet
                        }
                        if (mergedWallet != remoteWallet) {
                            outboxOps += PendingSyncEntity(SyncEntityType.WALLET, walletId, SyncAction.UPSERT, nowMillis)
                        }
                    }
                }
            }
        }

        val remoteTxMap = remoteTransactions.associateBy { it.id }
        val localTxIds = localTransactions.map { it.id }.toSet()

        val transactionsToUpsertLocally = remoteTransactions.filter { remoteTx ->
            remoteTx.id !in localTxIds &&
                remoteTx.categoryId in mergedCategoryIds &&
                (remoteTx.walletId == null || remoteTx.walletId in mergedWalletIds)
        }
        localTransactions.forEach { localTx ->
            val existingRemote = remoteTxMap[localTx.id]
            if (existingRemote == null || existingRemote != localTx) {
                outboxOps += PendingSyncEntity(SyncEntityType.TRANSACTION, localTx.id, SyncAction.UPSERT, nowMillis)
            }
        }

        val remoteBudgetByScope = remoteBudgets.associateBy { it.yearMonth to it.categoryId }
        val obsoleteLocalBudgetIdsToDelete = mutableListOf<Long>()
        val keptLocalBudgetScopes = mutableSetOf<Pair<String, Long?>>()

        localBudgets.forEach { localBudget ->
            val scopeKey = localBudget.yearMonth to localBudget.categoryId
            val matchingRemote = remoteBudgetByScope[scopeKey]
            if (matchingRemote != null) {
                if (localBudget.id != matchingRemote.id) {
                    obsoleteLocalBudgetIdsToDelete += localBudget.id
                }
            } else if (localBudget.categoryId == null || localBudget.categoryId in mergedCategoryIds) {
                keptLocalBudgetScopes += scopeKey
                outboxOps += PendingSyncEntity(SyncEntityType.BUDGET, localBudget.id, SyncAction.UPSERT, nowMillis)
            }
        }

        val budgetsToUpsertLocally = remoteBudgets.filter { remoteBudget ->
            val scopeKey = remoteBudget.yearMonth to remoteBudget.categoryId
            (remoteBudget.categoryId == null || remoteBudget.categoryId in mergedCategoryIds) &&
                scopeKey !in keptLocalBudgetScopes
        }

        val remoteBillMap = remoteBills.associateBy { it.id }
        val localBillIds = localBills.map { it.id }.toSet()
        val billsToUpsertLocally = remoteBills.filter { remoteBill ->
            remoteBill.id !in localBillIds && remoteBill.categoryId in mergedCategoryIds
        }
        localBills.forEach { localBill ->
            val existingRemote = remoteBillMap[localBill.id]
            if (existingRemote == null || existingRemote != localBill) {
                outboxOps += PendingSyncEntity(SyncEntityType.BILL, localBill.id, SyncAction.UPSERT, nowMillis)
            }
        }

        val remoteGoalMap = remoteGoals.associateBy { it.id }
        val localGoalIds = localGoals.map { it.id }.toSet()
        val goalsToUpsertLocally = remoteGoals.filter { it.id !in localGoalIds }
        localGoals.forEach { localGoal ->
            val existingRemote = remoteGoalMap[localGoal.id]
            if (existingRemote == null || existingRemote != localGoal) {
                outboxOps += PendingSyncEntity(SyncEntityType.GOAL, localGoal.id, SyncAction.UPSERT, nowMillis)
            }
        }

        return GuestCloudMergePlan(
            categoriesToUpsertLocally = categoriesToUpsertLocally,
            walletsToUpsertLocally = walletsToUpsertLocally,
            transactionsToUpsertLocally = transactionsToUpsertLocally,
            budgetsToUpsertLocally = budgetsToUpsertLocally,
            obsoleteLocalBudgetIdsToDelete = obsoleteLocalBudgetIdsToDelete,
            billsToUpsertLocally = billsToUpsertLocally,
            goalsToUpsertLocally = goalsToUpsertLocally,
            outboxOps = outboxOps,
        )
    }

    private fun isCategoryModifiedFromSeed(cat: CategoryEntity, seed: CategoryEntity): Boolean =
        cat.name != seed.name ||
            cat.type != seed.type ||
            cat.iconKey != seed.iconKey ||
            cat.colorKey != seed.colorKey ||
            cat.isArchived != seed.isArchived

    private fun isWalletModifiedFromSeed(wallet: WalletEntity, seed: WalletEntity): Boolean =
        wallet.initialBalance != seed.initialBalance ||
            wallet.name != seed.name ||
            wallet.iconKey != seed.iconKey ||
            wallet.colorKey != seed.colorKey ||
            wallet.isArchived != seed.isArchived
}
