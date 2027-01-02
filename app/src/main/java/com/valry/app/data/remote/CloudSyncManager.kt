package com.valry.app.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import androidx.room.withTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.valry.app.core.util.awaitTask
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.DefaultWallets
import com.valry.app.data.local.SyncOutboxHelper
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

enum class CloudSyncStatus {
    NOT_SIGNED_IN,
    SYNCING,
    SYNCED,
    OFFLINE_PENDING,
    OFFLINE_CACHED,
    ERROR,
}

@Immutable
data class CloudSyncUiState(
    val status: CloudSyncStatus = CloudSyncStatus.NOT_SIGNED_IN,
    val pendingCount: Int = 0,
    val isOnline: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val errorMessage: String? = null,
)

@Immutable
data class CloudProfileUpdate(
    val displayName: String,
    val photoUrl: String,
    val onboardingCompleted: Boolean,
)

@Singleton
class CloudSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ValryDatabase,
    private val categoryDao: CategoryDao,
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val planningDao: PlanningDao,
    private val pendingSyncDao: PendingSyncDao,
    private val syncOutboxHelper: SyncOutboxHelper,
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        lastError.value = throwable.message ?: throwable.javaClass.simpleName
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private val syncMutex = Mutex()

    private fun launchGuarded(block: suspend CoroutineScope.() -> Unit) {
        scope.launch {
            try {
                block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError.value = t.message ?: t.javaClass.simpleName
            }
        }
    }

    private val syncPrefs by lazy {
        context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
    }

    private val activeUid = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val isOnline = MutableStateFlow(checkCurrentConnectivity())
    private val lastError = MutableStateFlow<String?>(null)
    private val lastSyncedAtMillis = MutableStateFlow<Long?>(
        syncPrefs.getLong(KEY_LAST_SYNC_AT, 0L).takeIf { it > 0L },
    )

    private val _profileUpdates = MutableSharedFlow<CloudProfileUpdate>(extraBufferCapacity = 8)
    val profileUpdates: SharedFlow<CloudProfileUpdate> = _profileUpdates.asSharedFlow()

    private val listenerRegistrations = mutableListOf<ListenerRegistration>()

    val syncUiState: StateFlow<CloudSyncUiState> = combine(
        activeUid,
        pendingSyncDao.observePendingCount(),
        isSyncing,
        isOnline,
        combine(lastSyncedAtMillis, lastError) { ts, err -> ts to err },
    ) { uid, pendingCount, syncing, online, (syncedAt, err) ->
        val status = when {
            uid == null -> CloudSyncStatus.NOT_SIGNED_IN
            syncing -> CloudSyncStatus.SYNCING
            !online && pendingCount > 0 -> CloudSyncStatus.OFFLINE_PENDING
            !online -> CloudSyncStatus.OFFLINE_CACHED
            err != null -> CloudSyncStatus.ERROR
            pendingCount > 0 -> CloudSyncStatus.SYNCING
            else -> CloudSyncStatus.SYNCED
        }
        CloudSyncUiState(
            status = status,
            pendingCount = pendingCount,
            isOnline = online,
            lastSyncedAtMillis = syncedAt,
            errorMessage = err,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = CloudSyncUiState(),
    )

    init {
        registerNetworkMonitor()
        launchGuarded {
            syncOutboxHelper.flushSignals.collect {
                if (activeUid.value != null && isOnline.value) {
                    flushAndSyncInternal(triggerInitialPull = false)
                }
            }
        }
    }

    private fun registerNetworkMonitor() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline.value = checkCurrentConnectivity()
                if (isOnline.value && activeUid.value != null) {
                    launchGuarded { flushAndSyncInternal(triggerInitialPull = false) }
                }
            }

            override fun onLost(network: Network) {
                isOnline.value = checkCurrentConnectivity()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val validated = checkCurrentConnectivity()
                val wasOnline = isOnline.value
                isOnline.value = validated
                if (!wasOnline && validated && activeUid.value != null) {
                    launchGuarded { flushAndSyncInternal(triggerInitialPull = false) }
                }
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun observeGuestLocalDataSummary(): Flow<GuestLocalDataSummary> = combine(
        categoryDao.observeAllCategories(),
        walletDao.observeAllWallets(),
        transactionDao.observeAllTransactions(),
        combine(
            planningDao.observeAllBudgets(),
            planningDao.observeAllBills(),
            planningDao.observeSavingGoals(),
        ) { budgets, bills, goals -> Triple(budgets, bills, goals) },
    ) { categories, wallets, transactions, (budgets, bills, goals) ->
        GuestCloudMergePlanner.summarizeLocalData(
            categories = categories,
            wallets = wallets,
            transactions = transactions.map { it.transaction },
            budgets = budgets,
            bills = bills,
            goals = goals,
        )
    }

    suspend fun getGuestLocalDataSummarySnapshot(): GuestLocalDataSummary =
        syncMutex.withLock {
            GuestCloudMergePlanner.summarizeLocalData(
                categories = categoryDao.getAllSnapshot(),
                wallets = walletDao.getAllSnapshot(),
                transactions = transactionDao.getAllEntitiesSnapshot(),
                budgets = planningDao.getAllBudgetsSnapshot(),
                bills = planningDao.getAllBillsSnapshot(),
                goals = planningDao.getAllSavingGoalsSnapshot(),
            )
        }

    suspend fun ensureDefaultSeedsExist() {
        syncMutex.withLock {
            ensureSeedsLocked()
        }
    }

    suspend fun resetLocalLedgerToSeeds() {
        syncMutex.withLock {
            detachListenersLocked()
            activeUid.value = null
            lastError.value = null
            clearAndSeedDatabaseLocked()
        }
    }

    fun startForUser(
        uid: String,
        enqueueExistingLocalIfFirstLink: Boolean,
        mergeLocalGuestIntoExistingCloud: Boolean = false,
    ) {
        if (activeUid.value == uid && listenerRegistrations.isNotEmpty()) {
            triggerManualSync()
            return
        }
        launchGuarded {
            syncMutex.withLock {
                detachListenersLocked()
                activeUid.value = uid
                ensureSeedsLocked()
                when {
                    mergeLocalGuestIntoExistingCloud -> mergeLocalGuestIntoExistingCloudLocked(uid)
                    enqueueExistingLocalIfFirstLink -> enqueueLocalSnapshotLocked()
                }
            }
            try {
                flushAndSyncInternal(triggerInitialPull = true)
            } finally {
                attachListeners(uid)
            }
        }
    }

    fun triggerManualSync() {
        if (activeUid.value == null) return
        launchGuarded {
            flushAndSyncInternal(triggerInitialPull = true)
        }
    }

    suspend fun queueProfileSync(
        displayName: String? = null,
        onboardingCompleted: Boolean? = null,
    ) {
        syncPrefs.edit {
            if (displayName != null) putString(KEY_PENDING_DISPLAY_NAME, displayName)
            if (onboardingCompleted != null) putBoolean(KEY_PENDING_ONBOARDING_DONE, onboardingCompleted)
            putBoolean(KEY_HAS_PENDING_ONBOARDING_FLAG, onboardingCompleted != null)
        }
        syncOutboxHelper.recordUpsert(SyncEntityType.PROFILE, PROFILE_DOC_ID)
    }

    suspend fun stopAndClearForSignOut() {
        syncMutex.withLock {
            detachListenersLocked()
            activeUid.value = null
            lastError.value = null
            clearAndSeedDatabaseLocked()
        }
    }

    private suspend fun ensureSeedsLocked() {
        if (categoryDao.countAll() == 0) {
            categoryDao.insertAll(DefaultCategories.initialSeeds)
        }
        if (walletDao.countAll() == 0) {
            walletDao.insertAll(DefaultWallets.initialSeeds)
        }
    }

    private suspend fun clearAndSeedDatabaseLocked() {
        database.withTransaction {
            pendingSyncDao.clearAll()
            planningDao.deleteAllBills()
            planningDao.deleteAllBudgets()
            planningDao.deleteAllSavingGoals()
            transactionDao.deleteAll()
            walletDao.deleteAll()
            categoryDao.deleteAll()
        }
        categoryDao.insertAll(DefaultCategories.initialSeeds)
        walletDao.insertAll(DefaultWallets.initialSeeds)
        syncPrefs.edit { clear() }
        lastSyncedAtMillis.value = null
    }

    private suspend fun mergeLocalGuestIntoExistingCloudLocked(uid: String) {
        val now = System.currentTimeMillis()
        val localCategories = categoryDao.getAllSnapshot()
        val localWallets = walletDao.getAllSnapshot()
        val localTransactions = transactionDao.getAllEntitiesSnapshot()
        val localBudgets = planningDao.getAllBudgetsSnapshot()
        val localBills = planningDao.getAllBillsSnapshot()
        val localGoals = planningDao.getAllSavingGoalsSnapshot()

        val mergePlan = try {
            val userRef = firestore.collection(COL_USERS).document(uid)
            val remoteCats = userRef.collection(COL_CATEGORIES).get().awaitTask().documents
                .mapNotNull { it.toCategoryEntityOrNull() }
            val remoteWals = userRef.collection(COL_WALLETS).get().awaitTask().documents
                .mapNotNull { it.toWalletEntityOrNull() }
            val remoteTxs = userRef.collection(COL_TRANSACTIONS).get().awaitTask().documents
                .mapNotNull { it.toTransactionEntityOrNull() }
            val remoteBuds = userRef.collection(COL_BUDGETS).get().awaitTask().documents
                .mapNotNull { it.toBudgetEntityOrNull() }
            val remoteBills = userRef.collection(COL_BILLS).get().awaitTask().documents
                .mapNotNull { it.toPlannedBillEntityOrNull() }
            val remoteGoals = userRef.collection(COL_GOALS).get().awaitTask().documents
                .mapNotNull { it.toSavingGoalEntityOrNull() }

            GuestCloudMergePlanner.buildGuestToExistingCloudMergePlan(
                localCategories = localCategories,
                localWallets = localWallets,
                localTransactions = localTransactions,
                localBudgets = localBudgets,
                localBills = localBills,
                localGoals = localGoals,
                remoteCategories = remoteCats,
                remoteWallets = remoteWals,
                remoteTransactions = remoteTxs,
                remoteBudgets = remoteBuds,
                remoteBills = remoteBills,
                remoteGoals = remoteGoals,
                nowMillis = now,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            val fallbackOps = GuestCloudMergePlanner.buildFallbackOutboxOps(
                localCategories = localCategories,
                localWallets = localWallets,
                localTransactions = localTransactions,
                localBudgets = localBudgets,
                localBills = localBills,
                localGoals = localGoals,
                nowMillis = now,
            )
            if (fallbackOps.isNotEmpty()) {
                pendingSyncDao.upsertOps(fallbackOps)
            }
            return
        }

        database.withTransaction {
            mergePlan.obsoleteLocalBudgetIdsToDelete.forEach { budgetId ->
                planningDao.deleteBudgetById(budgetId)
            }
            if (mergePlan.categoriesToUpsertLocally.isNotEmpty()) {
                categoryDao.upsertAll(mergePlan.categoriesToUpsertLocally)
            }
            if (mergePlan.walletsToUpsertLocally.isNotEmpty()) {
                walletDao.upsertAll(mergePlan.walletsToUpsertLocally)
            }
            if (mergePlan.transactionsToUpsertLocally.isNotEmpty()) {
                transactionDao.insertAll(mergePlan.transactionsToUpsertLocally)
            }
            if (mergePlan.budgetsToUpsertLocally.isNotEmpty()) {
                planningDao.upsertAllBudgets(mergePlan.budgetsToUpsertLocally)
            }
            if (mergePlan.billsToUpsertLocally.isNotEmpty()) {
                planningDao.upsertAllBills(mergePlan.billsToUpsertLocally)
            }
            if (mergePlan.goalsToUpsertLocally.isNotEmpty()) {
                planningDao.upsertAllSavingGoals(mergePlan.goalsToUpsertLocally)
            }
            if (mergePlan.outboxOps.isNotEmpty()) {
                pendingSyncDao.upsertOps(mergePlan.outboxOps)
            }
        }
    }

    private suspend fun enqueueLocalSnapshotLocked() {
        val now = System.currentTimeMillis()
        val ops = mutableListOf<PendingSyncEntity>()
        categoryDao.getAllSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.CATEGORY, it.id, SyncAction.UPSERT, now)
        }
        walletDao.getAllSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.WALLET, it.id, SyncAction.UPSERT, now)
        }
        transactionDao.getAllEntitiesSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.TRANSACTION, it.id, SyncAction.UPSERT, now)
        }
        planningDao.getAllBudgetsSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.BUDGET, it.id, SyncAction.UPSERT, now)
        }
        planningDao.getAllBillsSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.BILL, it.id, SyncAction.UPSERT, now)
        }
        planningDao.getAllSavingGoalsSnapshot().forEach {
            ops += PendingSyncEntity(SyncEntityType.GOAL, it.id, SyncAction.UPSERT, now)
        }
        if (ops.isNotEmpty()) {
            pendingSyncDao.upsertOps(ops)
        }
    }

    private suspend fun flushAndSyncInternal(triggerInitialPull: Boolean) {
        val uid = activeUid.value ?: return
        if (firebaseAuth.currentUser?.uid != uid) return
        if (!checkCurrentConnectivity()) {
            isOnline.value = false
            return
        }
        isOnline.value = true
        syncMutex.withLock {
            isSyncing.value = true
            try {
                flushPendingLocked(uid)
                if (triggerInitialPull) {
                    pullAllFromCloudLocked(uid)
                }
                val now = System.currentTimeMillis()
                lastSyncedAtMillis.value = now
                lastError.value = null
                syncPrefs.edit { putLong(KEY_LAST_SYNC_AT, now) }
            } catch (t: Throwable) {
                lastError.value = t.message
            } finally {
                isSyncing.value = false
            }
        }
    }

    private suspend fun flushPendingLocked(uid: String) {
        val allOps = pendingSyncDao.getAllPendingOrdered()
        if (allOps.isEmpty()) return

        val upserts = allOps.filter { it.action == SyncAction.UPSERT }
        val deletes = allOps.filter { it.action == SyncAction.DELETE }

        val upsertOrder = listOf(
            SyncEntityType.CATEGORY,
            SyncEntityType.WALLET,
            SyncEntityType.TRANSACTION,
            SyncEntityType.BUDGET,
            SyncEntityType.BILL,
            SyncEntityType.GOAL,
            SyncEntityType.PROFILE,
        )
        val deleteOrder = listOf(
            SyncEntityType.TRANSACTION,
            SyncEntityType.BUDGET,
            SyncEntityType.BILL,
            SyncEntityType.GOAL,
            SyncEntityType.CATEGORY,
            SyncEntityType.WALLET,
        )

        val userRef = firestore.collection(COL_USERS).document(uid)

        for (type in upsertOrder) {
            for (op in upserts.filter { it.entityType == type }) {
                when (type) {
                    SyncEntityType.CATEGORY -> {
                        val entity = categoryDao.getCategoryById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_CATEGORIES).document("cat_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.WALLET -> {
                        val entity = walletDao.getWalletById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_WALLETS).document("wal_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.TRANSACTION -> {
                        val entity = transactionDao.getEntityById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_TRANSACTIONS).document("tx_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.BUDGET -> {
                        val entity = planningDao.getBudgetById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_BUDGETS).document("bud_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.BILL -> {
                        val entity = planningDao.getBillById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_BILLS).document("bill_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.GOAL -> {
                        val entity = planningDao.getSavingGoalById(op.entityId)
                        if (entity != null) {
                            userRef.collection(COL_GOALS).document("goal_${entity.id}")
                                .set(entity.toFirestoreMap(op.updatedAtMillis), SetOptions.merge())
                                .awaitTask()
                        }
                    }
                    SyncEntityType.PROFILE -> {
                        val payload = mutableMapOf<String, Any>(
                            "uid" to uid,
                            "updatedAtMillis" to op.updatedAtMillis,
                        )
                        syncPrefs.getString(KEY_PENDING_DISPLAY_NAME, null)?.let {
                            payload["displayName"] = it
                        }
                        if (syncPrefs.getBoolean(KEY_HAS_PENDING_ONBOARDING_FLAG, false)) {
                            payload["onboardingCompleted"] = syncPrefs.getBoolean(KEY_PENDING_ONBOARDING_DONE, false)
                        }
                        userRef.set(payload, SetOptions.merge()).awaitTask()
                    }
                }
                pendingSyncDao.deleteOpIfNotNewer(op.entityType, op.entityId, op.updatedAtMillis)
            }
        }

        for (type in deleteOrder) {
            val subCol = when (type) {
                SyncEntityType.CATEGORY -> COL_CATEGORIES
                SyncEntityType.WALLET -> COL_WALLETS
                SyncEntityType.TRANSACTION -> COL_TRANSACTIONS
                SyncEntityType.BUDGET -> COL_BUDGETS
                SyncEntityType.BILL -> COL_BILLS
                SyncEntityType.GOAL -> COL_GOALS
                else -> continue
            }
            val prefix = when (type) {
                SyncEntityType.CATEGORY -> "cat_"
                SyncEntityType.WALLET -> "wal_"
                SyncEntityType.TRANSACTION -> "tx_"
                SyncEntityType.BUDGET -> "bud_"
                SyncEntityType.BILL -> "bill_"
                SyncEntityType.GOAL -> "goal_"
                else -> continue
            }
            val typeDeletes = deletes.filter { it.entityType == type }
            for (chunk in typeDeletes.chunked(400)) {
                val batch = firestore.batch()
                for (op in chunk) {
                    batch.delete(userRef.collection(subCol).document("$prefix${op.entityId}"))
                }
                batch.commit().awaitTask()
                database.withTransaction {
                    for (op in chunk) {
                        pendingSyncDao.deleteOpIfNotNewer(op.entityType, op.entityId, op.updatedAtMillis)
                    }
                }
            }
        }
    }

    private suspend fun pullAllFromCloudLocked(uid: String) {
        val userRef = firestore.collection(COL_USERS).document(uid)
        val catDocs = userRef.collection(COL_CATEGORIES).get().awaitTask().documents
        val walDocs = userRef.collection(COL_WALLETS).get().awaitTask().documents
        val txDocs = userRef.collection(COL_TRANSACTIONS).get().awaitTask().documents
        val budDocs = userRef.collection(COL_BUDGETS).get().awaitTask().documents
        val billDocs = userRef.collection(COL_BILLS).get().awaitTask().documents
        val goalDocs = userRef.collection(COL_GOALS).get().awaitTask().documents

        val remoteCats = catDocs.mapNotNull { it.toCategoryEntityOrNull() }
        val remoteWals = walDocs.mapNotNull { it.toWalletEntityOrNull() }
        val remoteTxs = txDocs.mapNotNull { it.toTransactionEntityOrNull() }
        val remoteBuds = budDocs.mapNotNull { it.toBudgetEntityOrNull() }
        val remoteBills = billDocs.mapNotNull { it.toPlannedBillEntityOrNull() }
        val remoteGoals = goalDocs.mapNotNull { it.toSavingGoalEntityOrNull() }

        database.withTransaction {
            val pendingCats = pendingSyncDao.getPendingIdsForType(SyncEntityType.CATEGORY).toSet()
            val pendingWals = pendingSyncDao.getPendingIdsForType(SyncEntityType.WALLET).toSet()
            val pendingTxs = pendingSyncDao.getPendingIdsForType(SyncEntityType.TRANSACTION).toSet()
            val pendingBuds = pendingSyncDao.getPendingIdsForType(SyncEntityType.BUDGET).toSet()
            val pendingBills = pendingSyncDao.getPendingIdsForType(SyncEntityType.BILL).toSet()
            val pendingGoals = pendingSyncDao.getPendingIdsForType(SyncEntityType.GOAL).toSet()

            val catsToInsert = remoteCats.filter { it.id !in pendingCats }
            if (catsToInsert.isNotEmpty()) {
                categoryDao.upsertAll(catsToInsert)
            }
            val walsToInsert = remoteWals.filter { it.id !in pendingWals }
            if (walsToInsert.isNotEmpty()) {
                walletDao.upsertAll(walsToInsert)
            }

            val validCategoryIds = categoryDao.getAllSnapshot().map { it.id }.toSet()
            val validWalletIds = walletDao.getAllSnapshot().map { it.id }.toSet()

            val txsToInsert = remoteTxs.filter {
                it.id !in pendingTxs &&
                    it.categoryId in validCategoryIds &&
                    (it.walletId == null || it.walletId in validWalletIds)
            }
            if (txsToInsert.isNotEmpty()) {
                transactionDao.insertAll(txsToInsert)
            }

            val budsToInsert = remoteBuds.filter {
                it.id !in pendingBuds && (it.categoryId == null || it.categoryId in validCategoryIds)
            }
            if (budsToInsert.isNotEmpty()) {
                planningDao.upsertAllBudgets(budsToInsert)
            }

            val billsToInsert = remoteBills.filter {
                it.id !in pendingBills && it.categoryId in validCategoryIds
            }
            if (billsToInsert.isNotEmpty()) {
                planningDao.upsertAllBills(billsToInsert)
            }

            val goalsToInsert = remoteGoals.filter { it.id !in pendingGoals }
            if (goalsToInsert.isNotEmpty()) {
                planningDao.upsertAllSavingGoals(goalsToInsert)
            }
        }
    }

    private fun attachListeners(uid: String) {
        val userRef = firestore.collection(COL_USERS).document(uid)

        listenerRegistrations += userRef.addSnapshotListener { snapshot, _ ->
            if (snapshot == null || !snapshot.exists() || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
            launchGuarded {
                val pendingProfile = pendingSyncDao.getPendingIdsForType(SyncEntityType.PROFILE)
                if (pendingProfile.isNotEmpty()) return@launchGuarded
                val name = snapshot.getString("displayName").orEmpty()
                val photo = snapshot.getString("photoUrl").orEmpty()
                val onboarding = snapshot.getBoolean("onboardingCompleted") ?: true
                _profileUpdates.tryEmit(CloudProfileUpdate(name, photo, onboarding))
            }
        }

        listenerRegistrations += userRef.collection(COL_CATEGORIES).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toCategoryEntityOrNull() }
            launchGuarded {
                syncMutex.withLock {
                    val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.CATEGORY).toSet()
                    val toUpsert = items.filter { it.id !in pending }
                    if (toUpsert.isNotEmpty()) categoryDao.upsertAll(toUpsert)
                }
            }
        }

        listenerRegistrations += userRef.collection(COL_WALLETS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toWalletEntityOrNull() }
            launchGuarded {
                syncMutex.withLock {
                    val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.WALLET).toSet()
                    val toUpsert = items.filter { it.id !in pending }
                    if (toUpsert.isNotEmpty()) {
                        walletDao.upsertAll(toUpsert)
                        com.valry.app.core.widget.ValryWidgetUpdater.requestUpdate(context)
                    }
                }
            }
        }

        listenerRegistrations += userRef.collection(COL_TRANSACTIONS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val isServerSnapshot = !snap.metadata.isFromCache
            val items = snap.documents.mapNotNull { it.toTransactionEntityOrNull() }
            val remoteIds = items.map { it.id }.toSet()
            launchGuarded {
                syncMutex.withLock {
                    var changed = false
                    database.withTransaction {
                        val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.TRANSACTION).toSet()
                        val validCats = categoryDao.getAllSnapshot().map { it.id }.toSet()
                        val validWals = walletDao.getAllSnapshot().map { it.id }.toSet()
                        val toUpsert = items.filter {
                            it.id !in pending && it.categoryId in validCats &&
                                (it.walletId == null || it.walletId in validWals)
                        }
                        if (toUpsert.isNotEmpty()) {
                            transactionDao.insertAll(toUpsert)
                            changed = true
                        }
                        if (isServerSnapshot) {
                            val toDelete = transactionDao.getAllEntitiesSnapshot()
                                .filter { it.id !in remoteIds && it.id !in pending }
                            if (toDelete.isNotEmpty()) {
                                toDelete.forEach { transactionDao.deleteTransactionById(it.id) }
                                changed = true
                            }
                        }
                    }
                    if (changed) {
                        com.valry.app.core.widget.ValryWidgetUpdater.requestUpdate(context)
                    }
                }
            }
        }

        listenerRegistrations += userRef.collection(COL_BUDGETS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val isServerSnapshot = !snap.metadata.isFromCache
            val items = snap.documents.mapNotNull { it.toBudgetEntityOrNull() }
            val remoteIds = items.map { it.id }.toSet()
            launchGuarded {
                syncMutex.withLock {
                    database.withTransaction {
                        val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.BUDGET).toSet()
                        val validCats = categoryDao.getAllSnapshot().map { it.id }.toSet()
                        val toUpsert = items.filter {
                            it.id !in pending && (it.categoryId == null || it.categoryId in validCats)
                        }
                        if (toUpsert.isNotEmpty()) planningDao.upsertAllBudgets(toUpsert)
                        if (isServerSnapshot) {
                            planningDao.getAllBudgetsSnapshot()
                                .filter { it.id !in remoteIds && it.id !in pending }
                                .forEach { planningDao.deleteBudgetById(it.id) }
                        }
                    }
                }
            }
        }

        listenerRegistrations += userRef.collection(COL_BILLS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val isServerSnapshot = !snap.metadata.isFromCache
            val items = snap.documents.mapNotNull { it.toPlannedBillEntityOrNull() }
            val remoteIds = items.map { it.id }.toSet()
            launchGuarded {
                syncMutex.withLock {
                    database.withTransaction {
                        val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.BILL).toSet()
                        val validCats = categoryDao.getAllSnapshot().map { it.id }.toSet()
                        val toUpsert = items.filter { it.id !in pending && it.categoryId in validCats }
                        if (toUpsert.isNotEmpty()) planningDao.upsertAllBills(toUpsert)
                        if (isServerSnapshot) {
                            planningDao.getAllBillsSnapshot()
                                .filter { it.id !in remoteIds && it.id !in pending }
                                .forEach { planningDao.deleteBillById(it.id) }
                        }
                    }
                }
            }
        }

        listenerRegistrations += userRef.collection(COL_GOALS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            val isServerSnapshot = !snap.metadata.isFromCache
            val items = snap.documents.mapNotNull { it.toSavingGoalEntityOrNull() }
            val remoteIds = items.map { it.id }.toSet()
            launchGuarded {
                syncMutex.withLock {
                    database.withTransaction {
                        val pending = pendingSyncDao.getPendingIdsForType(SyncEntityType.GOAL).toSet()
                        val toUpsert = items.filter { it.id !in pending }
                        if (toUpsert.isNotEmpty()) planningDao.upsertAllSavingGoals(toUpsert)
                        if (isServerSnapshot) {
                            planningDao.getAllSavingGoalsSnapshot()
                                .filter { it.id !in remoteIds && it.id !in pending }
                                .forEach { planningDao.deleteSavingGoalById(it.id) }
                        }
                    }
                }
            }
        }
    }

    private fun detachListenersLocked() {
        listenerRegistrations.forEach { it.remove() }
        listenerRegistrations.clear()
    }

    private fun CategoryEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "type" to type.name,
        "iconKey" to iconKey,
        "colorKey" to colorKey,
        "isDefault" to isDefault,
        "isArchived" to isArchived,
        "sortOrder" to sortOrder,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun WalletEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "iconKey" to iconKey,
        "colorKey" to colorKey,
        "initialBalance" to initialBalance,
        "isArchived" to isArchived,
        "sortOrder" to sortOrder,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun TransactionEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "amount" to amount,
        "type" to type.name,
        "categoryId" to categoryId,
        "walletId" to walletId,
        "note" to note,
        "epochDay" to epochDay,
        "createdAtMillis" to createdAtMillis,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun BudgetEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "yearMonth" to yearMonth,
        "categoryId" to categoryId,
        "limitAmount" to limitAmount,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun PlannedBillEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "amount" to amount,
        "categoryId" to categoryId,
        "dueEpochDay" to dueEpochDay,
        "isPaid" to isPaid,
        "paidTransactionId" to paidTransactionId,
        "recurrence" to recurrence,
        "reminderDaysBefore" to reminderDaysBefore,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun SavingGoalEntity.toFirestoreMap(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "targetAmount" to targetAmount,
        "currentAmount" to currentAmount,
        "iconKey" to iconKey,
        "colorKey" to colorKey,
        "targetEpochDay" to targetEpochDay,
        "createdAtMillis" to createdAtMillis,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun DocumentSnapshot.toCategoryEntityOrNull(): CategoryEntity? {
        val id = getLong("id") ?: return null
        val name = getString("name") ?: return null
        val type = runCatching { TransactionType.valueOf(getString("type").orEmpty()) }.getOrNull() ?: return null
        return CategoryEntity(
            id = id,
            name = name,
            type = type,
            iconKey = getString("iconKey") ?: "other",
            colorKey = getString("colorKey") ?: "indigo",
            isDefault = getBoolean("isDefault") ?: false,
            isArchived = getBoolean("isArchived") ?: false,
            sortOrder = (getLong("sortOrder") ?: 0L).toInt(),
        )
    }

    private fun DocumentSnapshot.toWalletEntityOrNull(): WalletEntity? {
        val id = getLong("id") ?: return null
        val name = getString("name") ?: return null
        return WalletEntity(
            id = id,
            name = name,
            iconKey = getString("iconKey") ?: "wallet",
            colorKey = getString("colorKey") ?: "indigo",
            initialBalance = getLong("initialBalance") ?: 0L,
            isArchived = getBoolean("isArchived") ?: false,
            sortOrder = (getLong("sortOrder") ?: 0L).toInt(),
        )
    }

    private fun DocumentSnapshot.toTransactionEntityOrNull(): TransactionEntity? {
        val id = getLong("id") ?: return null
        val amount = getLong("amount") ?: return null
        val type = runCatching { TransactionType.valueOf(getString("type").orEmpty()) }.getOrNull() ?: return null
        val categoryId = getLong("categoryId") ?: return null
        val epochDay = getLong("epochDay") ?: return null
        return TransactionEntity(
            id = id,
            amount = amount,
            type = type,
            categoryId = categoryId,
            walletId = getLong("walletId"),
            note = getString("note").orEmpty(),
            epochDay = epochDay,
            createdAtMillis = getLong("createdAtMillis") ?: System.currentTimeMillis(),
        )
    }

    private fun DocumentSnapshot.toBudgetEntityOrNull(): BudgetEntity? {
        val id = getLong("id") ?: return null
        val yearMonth = getString("yearMonth") ?: return null
        val limitAmount = getLong("limitAmount") ?: return null
        return BudgetEntity(
            id = id,
            yearMonth = yearMonth,
            categoryId = getLong("categoryId"),
            limitAmount = limitAmount,
        )
    }

    private fun DocumentSnapshot.toPlannedBillEntityOrNull(): PlannedBillEntity? {
        val id = getLong("id") ?: return null
        val title = getString("title") ?: return null
        val amount = getLong("amount") ?: return null
        val categoryId = getLong("categoryId") ?: return null
        val dueEpochDay = getLong("dueEpochDay") ?: return null
        return PlannedBillEntity(
            id = id,
            title = title,
            amount = amount,
            categoryId = categoryId,
            dueEpochDay = dueEpochDay,
            isPaid = getBoolean("isPaid") ?: false,
            paidTransactionId = getLong("paidTransactionId"),
            recurrence = BillRecurrence.fromWireKey(getString("recurrence")).wireKey,
            reminderDaysBefore = (getLong("reminderDaysBefore") ?: -1L).toInt(),
        )
    }

    private fun DocumentSnapshot.toSavingGoalEntityOrNull(): SavingGoalEntity? {
        val id = getLong("id") ?: return null
        val title = getString("title") ?: return null
        val targetAmount = getLong("targetAmount") ?: return null
        return SavingGoalEntity(
            id = id,
            title = title,
            targetAmount = targetAmount,
            currentAmount = getLong("currentAmount") ?: 0L,
            iconKey = getString("iconKey") ?: "flag",
            colorKey = getString("colorKey") ?: "indigo",
            targetEpochDay = getLong("targetEpochDay"),
            createdAtMillis = getLong("createdAtMillis") ?: System.currentTimeMillis(),
        )
    }

    companion object {
        const val COL_USERS = "users"
        const val COL_CATEGORIES = "categories"
        const val COL_WALLETS = "wallets"
        const val COL_TRANSACTIONS = "transactions"
        const val COL_BUDGETS = "budgets"
        const val COL_BILLS = "planned_bills"
        const val COL_GOALS = "saving_goals"

        private const val PROFILE_DOC_ID = 1L
        private const val PREFS_SYNC = "valry_cloud_sync_prefs"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_PENDING_DISPLAY_NAME = "pending_display_name"
        private const val KEY_PENDING_ONBOARDING_DONE = "pending_onboarding_done"
        private const val KEY_HAS_PENDING_ONBOARDING_FLAG = "has_pending_onboarding_flag"
    }
}
