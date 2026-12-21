package com.valry.app.data.repository

import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.data.local.CategoryLearningStore
import com.valry.app.data.local.NotificationCapturePreferences
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.DetectedDraftDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.DetectedDraftEntity
import com.valry.app.data.local.entity.DetectedDraftStatus
import com.valry.app.domain.category.SmartCategoryClassifier
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.NotificationDeduplicator
import com.valry.app.domain.notifcapture.PaymentAppCatalog
import com.valry.app.domain.notifcapture.PaymentNotificationParser
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.domain.notifcapture.TransferPairDetector
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DraftApprovalResult {
    data class Saved(val transactionId: Long? = null) : DraftApprovalResult
    data class InsufficientBalance(val check: WalletBalanceCheck.InsufficientBalance) : DraftApprovalResult
    data object AlreadyRecorded : DraftApprovalResult
    data object NotFound : DraftApprovalResult
}

sealed interface IngestResult {
    data object Ignored : IngestResult
    data object Duplicate : IngestResult

    data class QueuedDraft(
        val draft: DetectedTransactionDraft,
        val transferPair: TransferPairCandidate?,
    ) : IngestResult

    data class AutoSaved(
        val draft: DetectedTransactionDraft,
        val transactionId: Long,
    ) : IngestResult

    data class AutoSaveFallbackToDraft(
        val draft: DetectedTransactionDraft,
        val check: WalletBalanceCheck.InsufficientBalance,
    ) : IngestResult
}

@Singleton
class NotificationDraftRepository @Inject constructor(
    private val detectedDraftDao: DetectedDraftDao,
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryDao: CategoryDao,
    private val walletDao: WalletDao,
    private val preferences: NotificationCapturePreferences,
    private val categoryLearningStore: CategoryLearningStore,
) {
    fun observePendingDrafts(): Flow<List<DetectedTransactionDraft>> =
        detectedDraftDao.observeByStatus(DetectedDraftStatus.PENDING)
            .map { rows -> rows.map { it.toDomain() } }

    suspend fun getDraftById(draftId: Long): DetectedTransactionDraft? =
        detectedDraftDao.getById(draftId)?.toDomain()

    suspend fun ingestNotification(
        packageName: String,
        title: String,
        text: String,
        postedAtMillis: Long = System.currentTimeMillis(),
        isSimulation: Boolean = false,
    ): IngestResult {
        val settings = preferences.read()
        val (app, config) = if (isSimulation) {
            val simApp = PaymentAppCatalog.findByPackage(packageName) ?: return IngestResult.Ignored
            simApp to settings.configFor(simApp.appKey)
        } else {
            settings.resolveMonitoredPackage(packageName) ?: return IngestResult.Ignored
        }

        val parsed = PaymentNotificationParser.parse(app, title, text) ?: return IngestResult.Ignored
        val fingerprint = NotificationDeduplicator.buildFingerprint(
            sourceAppKey = app.appKey,
            type = parsed.type,
            amount = parsed.amount,
            merchant = parsed.merchant,
        )

        if (!isSimulation) {
            val exactSince = postedAtMillis - NotificationDeduplicator.EXACT_DEDUP_WINDOW_MS
            if (detectedDraftDao.countRecentByFingerprint(fingerprint, exactSince) > 0) {
                return IngestResult.Duplicate
            }
            val sameAppSince = postedAtMillis - NotificationDeduplicator.SAME_APP_AMOUNT_DEDUP_WINDOW_MS
            if (detectedDraftDao.countRecentSameAppAmount(app.appKey, parsed.type, parsed.amount, sameAppSince) > 0) {
                return IngestResult.Duplicate
            }
        }

        categoryRepository.ensureSeeded()
        walletRepository.ensureSeeded()

        val categories = categoryDao.observeActiveCategories().first()
        val domainCategories = categories.map { it.toDomain() }
        val typeCategories = domainCategories.filter { it.type == parsed.type }
        val classifiedCategoryId = SmartCategoryClassifier.classify(
            text = "$title $text ${parsed.merchant} ${parsed.suggestedNote}",
            type = parsed.type,
            categories = domainCategories,
            learningProfile = categoryLearningStore.readProfile(),
            hintKey = parsed.categoryHintKey,
        )
        val resolvedCategoryId = classifiedCategoryId
            ?: parsed.categoryHintKey?.let { hint ->
                typeCategories.firstOrNull { it.name.startsWith(hint, ignoreCase = true) }?.id
            }
            ?: typeCategories.firstOrNull { SmartCategoryClassifier.isFallbackCategoryName(it.name) }?.id
            ?: typeCategories.firstOrNull()?.id

        val wallets = walletDao.observeActiveWallets().first()
        val resolvedWalletId = config.mappedWalletId?.takeIf { mapped ->
            wallets.any { it.id == mapped }
        } ?: wallets.firstOrNull { it.name.contains(app.defaultWalletHint, ignoreCase = true) }?.id
            ?: wallets.firstOrNull()?.id

        if (!isSimulation && transactionRepository.hasRecentSimilarTransaction(
                type = parsed.type,
                amount = parsed.amount,
                walletId = resolvedWalletId,
                aroundMillis = postedAtMillis,
            )
        ) {
            return IngestResult.Duplicate
        }

        val epochDay = Instant.ofEpochMilli(postedAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()

        val existingPending = detectedDraftDao.getSnapshotByStatus(DetectedDraftStatus.PENDING)
            .map { it.toDomain() }

        val candidateDraft = DetectedTransactionDraft(
            id = 0L,
            fingerprint = fingerprint,
            sourceAppKey = app.appKey,
            sourceAppName = app.shortLabel,
            sourcePackage = packageName,
            amount = parsed.amount,
            type = parsed.type,
            merchantOrTitle = parsed.merchant,
            suggestedNote = parsed.suggestedNote,
            suggestedCategoryId = resolvedCategoryId,
            suggestedWalletId = resolvedWalletId,
            detectedAtMillis = postedAtMillis,
            epochDay = epochDay,
            isSimulation = isSimulation,
        )
        val hasOppositeTransferCandidate = existingPending.any { other ->
            TransferPairDetector.isCompatiblePair(candidateDraft, other)
        }

        val shouldAutoSave = config.autoSave && !isSimulation && !hasOppositeTransferCandidate && resolvedCategoryId != null

        if (shouldAutoSave) {
            val summaries = walletRepository.observeWalletSummaries().first()
            val balanceCheck = WalletBalanceValidator.validateTransactionUpsert(
                walletSummaries = summaries,
                targetWalletId = resolvedWalletId,
                newAmount = parsed.amount,
                newType = parsed.type,
            )
            if (balanceCheck is WalletBalanceCheck.Valid) {
                val deterministicId = NotificationDeduplicator.buildDeterministicAutoSaveId(
                    fingerprint = fingerprint,
                    postedAtMillis = postedAtMillis,
                )
                val txId = transactionRepository.upsertTransaction(
                    id = deterministicId,
                    amount = parsed.amount,
                    type = parsed.type,
                    categoryId = resolvedCategoryId,
                    walletId = resolvedWalletId,
                    note = parsed.suggestedNote,
                    epochDay = epochDay,
                    createdAtMillis = postedAtMillis,
                )
                val insertedId = detectedDraftDao.insert(
                    DetectedDraftEntity(
                        fingerprint = fingerprint,
                        sourceAppKey = app.appKey,
                        sourceAppName = app.shortLabel,
                        sourcePackage = packageName,
                        amount = parsed.amount,
                        type = parsed.type,
                        merchantOrTitle = parsed.merchant,
                        suggestedNote = parsed.suggestedNote,
                        suggestedCategoryId = resolvedCategoryId,
                        suggestedWalletId = resolvedWalletId,
                        detectedAtMillis = postedAtMillis,
                        epochDay = epochDay,
                        status = DetectedDraftStatus.AUTO_SAVED,
                        isSimulation = false,
                    ),
                )
                pruneHandledDrafts(postedAtMillis)
                val draft = detectedDraftDao.getById(insertedId)?.toDomain()
                    ?: return IngestResult.Ignored
                return IngestResult.AutoSaved(draft = draft, transactionId = txId)
            } else if (balanceCheck is WalletBalanceCheck.InsufficientBalance) {
                val insertedId = insertPendingEntity(
                    fingerprint = fingerprint,
                    sourceAppKey = app.appKey,
                    sourceAppName = app.shortLabel,
                    sourcePackage = packageName,
                    amount = parsed.amount,
                    type = parsed.type,
                    merchant = parsed.merchant,
                    suggestedNote = parsed.suggestedNote,
                    categoryId = resolvedCategoryId,
                    walletId = resolvedWalletId,
                    postedAtMillis = postedAtMillis,
                    epochDay = epochDay,
                    isSimulation = false,
                )
                pruneHandledDrafts(postedAtMillis)
                val draft = detectedDraftDao.getById(insertedId)?.toDomain()
                    ?: return IngestResult.Ignored
                return IngestResult.AutoSaveFallbackToDraft(draft = draft, check = balanceCheck)
            }
        }

        val insertedId = insertPendingEntity(
            fingerprint = fingerprint,
            sourceAppKey = app.appKey,
            sourceAppName = app.shortLabel,
            sourcePackage = packageName,
            amount = parsed.amount,
            type = parsed.type,
            merchant = parsed.merchant,
            suggestedNote = parsed.suggestedNote,
            categoryId = resolvedCategoryId,
            walletId = resolvedWalletId,
            postedAtMillis = postedAtMillis,
            epochDay = epochDay,
            isSimulation = isSimulation,
        )
        pruneHandledDrafts(postedAtMillis)

        val draft = detectedDraftDao.getById(insertedId)?.toDomain() ?: return IngestResult.Ignored
        val allPending = detectedDraftDao.getSnapshotByStatus(DetectedDraftStatus.PENDING).map { it.toDomain() }
        val pair = TransferPairDetector.detectTransferPairs(allPending)
            .firstOrNull { it.outflowDraft.id == draft.id || it.inflowDraft.id == draft.id }

        return IngestResult.QueuedDraft(draft = draft, transferPair = pair)
    }

    suspend fun approveDraft(draftId: Long): DraftApprovalResult {
        val entity = detectedDraftDao.getById(draftId) ?: return DraftApprovalResult.NotFound
        if (entity.status != DetectedDraftStatus.PENDING) return DraftApprovalResult.NotFound

        categoryRepository.ensureSeeded()
        walletRepository.ensureSeeded()

        val categories = categoryDao.observeActiveCategories().first()
        val resolvedCategoryId = entity.suggestedCategoryId?.takeIf { id ->
            categories.any { it.id == id && it.type == entity.type }
        } ?: categories.firstOrNull { it.type == entity.type && SmartCategoryClassifier.isFallbackCategoryName(it.name) }?.id
            ?: categories.firstOrNull { it.type == entity.type }?.id
            ?: return DraftApprovalResult.NotFound

        val wallets = walletDao.observeActiveWallets().first()
        val resolvedWalletId = entity.suggestedWalletId?.takeIf { id ->
            wallets.any { it.id == id }
        } ?: wallets.firstOrNull()?.id

        if (!entity.isSimulation && transactionRepository.hasRecentSimilarTransaction(
                type = entity.type,
                amount = entity.amount,
                walletId = resolvedWalletId,
                aroundMillis = entity.detectedAtMillis,
            )
        ) {
            detectedDraftDao.updateStatus(draftId, DetectedDraftStatus.DISMISSED)
            return DraftApprovalResult.AlreadyRecorded
        }

        val summaries = walletRepository.observeWalletSummaries().first()
        val check = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = summaries,
            targetWalletId = resolvedWalletId,
            newAmount = entity.amount,
            newType = entity.type,
        )
        if (check is WalletBalanceCheck.InsufficientBalance) {
            return DraftApprovalResult.InsufficientBalance(check)
        }

        val txId = transactionRepository.upsertTransaction(
            amount = entity.amount,
            type = entity.type,
            categoryId = resolvedCategoryId,
            walletId = resolvedWalletId,
            note = entity.suggestedNote,
            epochDay = entity.epochDay,
            createdAtMillis = entity.detectedAtMillis,
        )
        val chosenCategory = categories.firstOrNull { it.id == resolvedCategoryId }
        if (!entity.isSimulation && chosenCategory != null && !SmartCategoryClassifier.isFallbackCategoryName(chosenCategory.name)) {
            categoryLearningStore.recordSelection(
                text = "${entity.merchantOrTitle} ${entity.suggestedNote}",
                categoryId = resolvedCategoryId,
            )
        }
        detectedDraftDao.updateStatus(draftId, DetectedDraftStatus.APPROVED)
        return DraftApprovalResult.Saved(txId)
    }

    suspend fun markDraftSavedAfterEdit(draftId: Long) {
        val entity = detectedDraftDao.getById(draftId) ?: return
        if (entity.status == DetectedDraftStatus.PENDING) {
            detectedDraftDao.updateStatus(draftId, DetectedDraftStatus.APPROVED)
        }
    }

    suspend fun dismissDraft(draftId: Long) {
        detectedDraftDao.updateStatus(draftId, DetectedDraftStatus.DISMISSED)
    }

    suspend fun dismissAllPending() {
        detectedDraftDao.dismissAllPending()
    }

    suspend fun mergeTransferPair(
        outflowDraftId: Long,
        inflowDraftId: Long,
    ): DraftApprovalResult {
        val outflow = detectedDraftDao.getById(outflowDraftId) ?: return DraftApprovalResult.NotFound
        val inflow = detectedDraftDao.getById(inflowDraftId) ?: return DraftApprovalResult.NotFound
        if (outflow.status != DetectedDraftStatus.PENDING || inflow.status != DetectedDraftStatus.PENDING) {
            return DraftApprovalResult.NotFound
        }

        val activeWallets = walletDao.observeActiveWallets().first().map { it.toDomain() }
        val fromWallet = outflow.suggestedWalletId?.let { id -> activeWallets.firstOrNull { it.id == id } }
        val toWallet = inflow.suggestedWalletId?.let { id -> activeWallets.firstOrNull { it.id == id } }
        if (fromWallet == null || toWallet == null || fromWallet.id == toWallet.id) {
            return DraftApprovalResult.NotFound
        }

        val summaries = walletRepository.observeWalletSummaries().first()
        val fromSummary = summaries.firstOrNull { it.wallet.id == fromWallet.id }
        val check = WalletBalanceValidator.validateTransfer(
            fromWalletSummary = fromSummary,
            toWalletId = toWallet.id,
            amount = outflow.amount,
        )
        if (check is WalletBalanceCheck.InsufficientBalance) {
            return DraftApprovalResult.InsufficientBalance(check)
        }

        val adminFee = (outflow.amount - inflow.amount).coerceAtLeast(0L)
        val note = if (adminFee > 0L) {
            "${outflow.sourceAppName} -> ${inflow.sourceAppName} (admin ${CurrencyFormatter.formatRupiah(adminFee)})"
        } else {
            "${outflow.sourceAppName} -> ${inflow.sourceAppName}"
        }
        walletRepository.transferBetweenWallets(
            fromWallet = fromWallet,
            toWallet = toWallet,
            amount = outflow.amount,
            inflowAmount = inflow.amount,
            note = note,
            epochDay = outflow.epochDay,
        )
        detectedDraftDao.updateStatuses(
            ids = listOf(outflowDraftId, inflowDraftId),
            status = DetectedDraftStatus.MERGED_TRANSFER,
        )
        return DraftApprovalResult.Saved()
    }

    suspend fun markTransferPairMerged(outflowDraftId: Long, inflowDraftId: Long) {
        detectedDraftDao.updateStatuses(
            ids = listOf(outflowDraftId, inflowDraftId),
            status = DetectedDraftStatus.MERGED_TRANSFER,
        )
    }

    private suspend fun insertPendingEntity(
        fingerprint: String,
        sourceAppKey: String,
        sourceAppName: String,
        sourcePackage: String,
        amount: Long,
        type: TransactionType,
        merchant: String,
        suggestedNote: String,
        categoryId: Long?,
        walletId: Long?,
        postedAtMillis: Long,
        epochDay: Long,
        isSimulation: Boolean,
    ): Long = detectedDraftDao.insert(
        DetectedDraftEntity(
            fingerprint = fingerprint,
            sourceAppKey = sourceAppKey,
            sourceAppName = sourceAppName,
            sourcePackage = sourcePackage,
            amount = amount,
            type = type,
            merchantOrTitle = merchant,
            suggestedNote = suggestedNote,
            suggestedCategoryId = categoryId,
            suggestedWalletId = walletId,
            detectedAtMillis = postedAtMillis,
            epochDay = epochDay,
            status = DetectedDraftStatus.PENDING,
            isSimulation = isSimulation,
        ),
    )

    private suspend fun pruneHandledDrafts(nowMillis: Long) {
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1_000L
        detectedDraftDao.pruneOldHandled(nowMillis - sevenDaysMs)
    }
}
