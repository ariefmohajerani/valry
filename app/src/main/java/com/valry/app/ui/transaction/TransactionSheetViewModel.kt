package com.valry.app.ui.transaction

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.TransactionRepository
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private data class TransactionDraft(
    val editingTransaction: Transaction? = null,
    val amount: Long = 0L,
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val note: String = "",
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val isSaving: Boolean = false,
)

@Immutable
data class TransactionSheetUiState(
    val isEditing: Boolean = false,
    val editingTransaction: Transaction? = null,
    val amount: Long = 0L,
    val type: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val note: String = "",
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = amount > 0L && selectedCategoryId != null && !isSaving
}

@HiltViewModel
class TransactionSheetViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(TransactionDraft())

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<TransactionSheetUiState> = combine(
        draft,
        categoryRepository.observeAllCategories(),
    ) { currentDraft, allCategories ->
        val filteredCategories = allCategories.filter { category ->
            category.type == currentDraft.type &&
                (!category.isArchived || category.id == currentDraft.selectedCategoryId)
        }
        val resolvedSelectedId = when {
            filteredCategories.any { it.id == currentDraft.selectedCategoryId } -> currentDraft.selectedCategoryId
            else -> filteredCategories.firstOrNull()?.id
        }

        TransactionSheetUiState(
            isEditing = currentDraft.editingTransaction != null,
            editingTransaction = currentDraft.editingTransaction,
            amount = currentDraft.amount,
            type = currentDraft.type,
            categories = filteredCategories,
            selectedCategoryId = resolvedSelectedId,
            note = currentDraft.note,
            epochDay = currentDraft.epochDay,
            isSaving = currentDraft.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionSheetUiState(),
    )

    fun startNew(defaultType: TransactionType = TransactionType.EXPENSE) {
        draft.value = TransactionDraft(
            editingTransaction = null,
            amount = 0L,
            type = defaultType,
            selectedCategoryId = null,
            note = "",
            epochDay = LocalDate.now().toEpochDay(),
            isSaving = false,
        )
    }

    fun startEdit(transaction: Transaction) {
        draft.value = TransactionDraft(
            editingTransaction = transaction,
            amount = transaction.amount,
            type = transaction.type,
            selectedCategoryId = transaction.category.id,
            note = transaction.note,
            epochDay = transaction.epochDay,
            isSaving = false,
        )
    }

    fun selectType(type: TransactionType) {
        if (draft.value.type == type) return
        draft.value = draft.value.copy(
            type = type,
            selectedCategoryId = null,
        )
    }

    fun selectCategory(categoryId: Long) {
        draft.value = draft.value.copy(selectedCategoryId = categoryId)
    }

    fun onCategoryCreatedInline(categoryId: Long, type: TransactionType) {
        draft.value = draft.value.copy(
            type = type,
            selectedCategoryId = categoryId,
        )
    }

    fun updateNote(note: String) {
        if (note.length <= 80) {
            draft.value = draft.value.copy(note = note)
        }
    }

    fun updateEpochDay(epochDay: Long) {
        draft.value = draft.value.copy(epochDay = epochDay)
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
        val categoryId = currentState.selectedCategoryId ?: return
        if (currentState.amount <= 0L || currentState.isSaving) return

        draft.value = draft.value.copy(isSaving = true)
        viewModelScope.launch {
            val editing = currentState.editingTransaction
            transactionRepository.upsertTransaction(
                id = editing?.id ?: 0L,
                amount = currentState.amount,
                type = currentState.type,
                categoryId = categoryId,
                note = currentState.note,
                epochDay = currentState.epochDay,
                createdAtMillis = editing?.createdAtMillis ?: System.currentTimeMillis(),
            )
            draft.value = draft.value.copy(isSaving = false)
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
