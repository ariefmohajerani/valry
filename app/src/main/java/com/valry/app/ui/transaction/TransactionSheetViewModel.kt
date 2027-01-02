package com.valry.app.ui.transaction

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.notifcapture.DraftNotificationNotifier
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.data.local.CategoryLearningStore
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.NotificationDraftRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.data.repository.WalletRepository
import com.valry.app.domain.category.SmartCategoryClassifier
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private data class TransactionDraft(
    val editingTransaction: Transaction? = null,
    val sourceDraftId: Long? = null,
    val sourceDraftDetectedAtMillis: Long? = null,
    val sourceDraftOriginalEpochDay: Long? = null,
    val sourceDraftMerchant: String? = null,
    val hasUserManuallyPickedCategory: Boolean = false,
    val amount: Long = 0L,
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val selectedWalletId: Long? = null,
    val note: String = "",
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val isSaving: Boolean = false,
)

@Immutable
data class TransactionSheetUiState(
    val isEditing: Boolean = false,
    val sourceDraftId: Long? = null,
    val editingTransaction: Transaction? = null,
    val amount: Long = 0L,
    val type: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
    val allActiveCategories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val wallets: List<Wallet> = emptyList(),
    val walletSummaries: List<WalletSummary> = emptyList(),
    val selectedWalletId: Long? = null,
    val balanceCheck: WalletBalanceCheck = WalletBalanceCheck.Valid,
    val note: String = "",
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val isSaving: Boolean = false,
) {
    val canSave: Boolean
        get() = amount > 0L && selectedCategoryId != null && !isSaving && balanceCheck is WalletBalanceCheck.Valid
}

@HiltViewModel
class TransactionSheetViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
    private val notificationDraftRepository: NotificationDraftRepository,
    private val categoryLearningStore: CategoryLearningStore,
) : ViewModel() {

    private val draft = MutableStateFlow(TransactionDraft())

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
            walletRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<TransactionSheetUiState> = combine(
        draft,
        categoryRepository.observeAllCategories(),
        walletRepository.observeAllWallets(),
        walletRepository.observeWalletSummaries(),
    ) { currentDraft, allCategories, allWallets, walletSummaries ->
        val activeCategoriesAllTypes = allCategories.filter { category ->
            !category.isArchived || category.id == currentDraft.selectedCategoryId
        }
        val filteredCategories = activeCategoriesAllTypes.filter { category ->
            category.type == currentDraft.type
        }
        val resolvedSelectedCategoryId = when {
            filteredCategories.any { it.id == currentDraft.selectedCategoryId } -> currentDraft.selectedCategoryId
            else -> filteredCategories.firstOrNull()?.id
        }

        val availableWallets = allWallets.filter { wallet ->
            !wallet.isArchived || wallet.id == currentDraft.selectedWalletId
        }
        val resolvedWalletId = when {
            availableWallets.any { it.id == currentDraft.selectedWalletId } -> currentDraft.selectedWalletId
            else -> availableWallets.firstOrNull()?.id
        }

        val balanceCheck = WalletBalanceValidator.validateTransactionUpsert(
            walletSummaries = walletSummaries,
            targetWalletId = resolvedWalletId,
            newAmount = currentDraft.amount,
            newType = currentDraft.type,
            editingTransaction = currentDraft.editingTransaction,
        )

        TransactionSheetUiState(
            isEditing = currentDraft.editingTransaction != null,
            sourceDraftId = currentDraft.sourceDraftId,
            editingTransaction = currentDraft.editingTransaction,
            amount = currentDraft.amount,
            type = currentDraft.type,
            categories = filteredCategories,
            allActiveCategories = activeCategoriesAllTypes,
            selectedCategoryId = resolvedSelectedCategoryId,
            wallets = availableWallets,
            walletSummaries = walletSummaries,
            selectedWalletId = resolvedWalletId,
            balanceCheck = balanceCheck,
            note = currentDraft.note,
            epochDay = currentDraft.epochDay,
            isSaving = currentDraft.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TransactionSheetUiState(),
    )

    fun startNew(
        defaultType: TransactionType = TransactionType.EXPENSE,
        defaultWalletId: Long? = null,
    ) {
        draft.value = TransactionDraft(
            editingTransaction = null,
            sourceDraftId = null,
            sourceDraftDetectedAtMillis = null,
            sourceDraftOriginalEpochDay = null,
            sourceDraftMerchant = null,
            hasUserManuallyPickedCategory = false,
            amount = 0L,
            type = defaultType,
            selectedCategoryId = null,
            selectedWalletId = defaultWalletId,
            note = "",
            epochDay = LocalDate.now().toEpochDay(),
            isSaving = false,
        )
    }

    fun startFromDetectedDraft(detectedDraft: DetectedTransactionDraft) {
        draft.value = TransactionDraft(
            editingTransaction = null,
            sourceDraftId = detectedDraft.id,
            sourceDraftDetectedAtMillis = detectedDraft.detectedAtMillis,
            sourceDraftOriginalEpochDay = detectedDraft.epochDay,
            sourceDraftMerchant = detectedDraft.merchantOrTitle,
            hasUserManuallyPickedCategory = false,
            amount = detectedDraft.amount,
            type = detectedDraft.type,
            selectedCategoryId = detectedDraft.suggestedCategoryId,
            selectedWalletId = detectedDraft.suggestedWalletId,
            note = detectedDraft.suggestedNote.take(80),
            epochDay = detectedDraft.epochDay,
            isSaving = false,
        )
    }

    fun startEdit(transaction: Transaction) {
        draft.value = TransactionDraft(
            editingTransaction = transaction,
            sourceDraftId = null,
            sourceDraftDetectedAtMillis = null,
            sourceDraftOriginalEpochDay = null,
            sourceDraftMerchant = null,
            hasUserManuallyPickedCategory = true,
            amount = transaction.amount,
            type = transaction.type,
            selectedCategoryId = transaction.category.id,
            selectedWalletId = transaction.wallet?.id,
            note = transaction.note,
            epochDay = transaction.epochDay,
            isSaving = false,
        )
    }

    fun selectType(type: TransactionType) {
        val current = draft.value
        if (current.type == type) return
        val predictedCategoryId = if (current.editingTransaction == null && current.note.trim().length >= 2) {
            SmartCategoryClassifier.classify(
                text = current.note,
                type = type,
                categories = uiState.value.allActiveCategories,
                learningProfile = categoryLearningStore.readProfile(),
            )
        } else {
            null
        }
        draft.value = current.copy(
            type = type,
            selectedCategoryId = predictedCategoryId,
            hasUserManuallyPickedCategory = false,
        )
    }

    fun selectCategory(categoryId: Long) {
        draft.value = draft.value.copy(
            selectedCategoryId = categoryId,
            hasUserManuallyPickedCategory = true,
        )
    }

    fun selectCategoryWithType(category: Category) {
        draft.value = draft.value.copy(
            type = category.type,
            selectedCategoryId = category.id,
            hasUserManuallyPickedCategory = true,
        )
    }

    fun selectWallet(walletId: Long) {
        draft.value = draft.value.copy(selectedWalletId = walletId)
    }

    fun onCategoryCreatedInline(categoryId: Long, type: TransactionType) {
        draft.value = draft.value.copy(
            type = type,
            selectedCategoryId = categoryId,
            hasUserManuallyPickedCategory = true,
        )
    }

    fun updateNote(note: String) {
        if (note.length <= 80) {
            val current = draft.value
            val predictedCategoryId = if (
                current.editingTransaction == null &&
                !current.hasUserManuallyPickedCategory &&
                note.trim().length >= 2
            ) {
                SmartCategoryClassifier.classify(
                    text = note,
                    type = current.type,
                    categories = uiState.value.categories,
                    learningProfile = categoryLearningStore.readProfile(),
                )
            } else {
                null
            }
            draft.value = current.copy(
                note = note,
                selectedCategoryId = predictedCategoryId ?: current.selectedCategoryId,
            )
        }
    }

    fun updateEpochDay(epochDay: Long) {
        draft.value = draft.value.copy(epochDay = epochDay)
    }

    fun updateAmount(newAmount: Long) {
        draft.value = draft.value.copy(
            amount = newAmount.coerceIn(0L, com.valry.app.core.util.CurrencyFormatter.MAX_AMOUNT),
        )
    }

    fun applyPrefill(amount: Long, note: String) {
        updateAmount(amount)
        updateNote(note)
    }

    fun onDigitTap(digit: Int) {
        draft.value = draft.value.copy(
            amount = KeypadInputReducer.appendDigit(draft.value.amount, digit),
        )
    }

    fun onTripleZeroTap() {
        draft.value = draft.value.copy(
            amount = KeypadInputReducer.appendTripleZero(draft.value.amount),
        )
    }

    fun onBackspaceTap() {
        draft.value = draft.value.copy(
            amount = KeypadInputReducer.backspace(draft.value.amount),
        )
    }

    fun onClearAmount() {
        draft.value = draft.value.copy(amount = 0L)
    }

    fun onQuickIncrementTap(increment: Long) {
        draft.value = draft.value.copy(
            amount = KeypadInputReducer.addIncrement(draft.value.amount, increment),
        )
    }

    fun save(onSuccess: () -> Unit) {
        val currentState = uiState.value
        val currentDraft = draft.value
        val categoryId = currentState.selectedCategoryId ?: return
        if (currentState.amount <= 0L || currentState.isSaving) return
        if (currentState.balanceCheck !is WalletBalanceCheck.Valid) return

        draft.value = draft.value.copy(isSaving = true)
        viewModelScope.launch {
            val editing = currentState.editingTransaction
            val latestSummaries = walletRepository.observeWalletSummaries().first()
            val liveCheck = WalletBalanceValidator.validateTransactionUpsert(
                walletSummaries = latestSummaries,
                targetWalletId = currentState.selectedWalletId,
                newAmount = currentState.amount,
                newType = currentState.type,
                editingTransaction = editing,
            )
            if (liveCheck !is WalletBalanceCheck.Valid) {
                draft.value = draft.value.copy(isSaving = false)
                return@launch
            }
            val resolvedCreatedAtMillis = when {
                editing != null -> editing.createdAtMillis
                currentDraft.sourceDraftDetectedAtMillis != null &&
                    currentState.epochDay == currentDraft.sourceDraftOriginalEpochDay ->
                    currentDraft.sourceDraftDetectedAtMillis
                else -> System.currentTimeMillis()
            }
            transactionRepository.upsertTransaction(
                id = editing?.id ?: 0L,
                amount = currentState.amount,
                type = currentState.type,
                categoryId = categoryId,
                walletId = currentState.selectedWalletId,
                note = currentState.note,
                epochDay = currentState.epochDay,
                createdAtMillis = resolvedCreatedAtMillis,
            )
            val chosenCategory = currentState.allActiveCategories.firstOrNull { it.id == categoryId }
            if (chosenCategory != null && !SmartCategoryClassifier.isFallbackCategoryName(chosenCategory.name)) {
                val learningText = listOfNotNull(
                    currentDraft.sourceDraftMerchant?.takeIf { it.isNotBlank() },
                    currentState.note.takeIf { it.isNotBlank() },
                ).joinToString(" ")
                if (learningText.isNotBlank()) {
                    categoryLearningStore.recordSelection(learningText, categoryId)
                }
            }
            currentState.sourceDraftId?.let { draftId ->
                notificationDraftRepository.markDraftSavedAfterEdit(draftId)
                DraftNotificationNotifier.cancelDraftNotification(appContext, draftId)
            }
            draft.value = draft.value.copy(
                isSaving = false,
                sourceDraftId = null,
                sourceDraftDetectedAtMillis = null,
                sourceDraftOriginalEpochDay = null,
                sourceDraftMerchant = null,
                hasUserManuallyPickedCategory = false,
            )
            onSuccess()
        }
    }

    fun deleteEditingTransaction(onDeleted: (Transaction) -> Unit) {
        val editing = draft.value.editingTransaction ?: return
        viewModelScope.launch {
            transactionRepository.deleteTransaction(editing.id)
            onDeleted(editing)
        }
    }
}
