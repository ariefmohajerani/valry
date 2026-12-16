package com.valry.app.ui.category

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valry.app.data.repository.CategoryRepository
import com.valry.app.data.repository.DeleteCategoryResult
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class CategoryUiState(
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val activeCategories: List<Category> = emptyList(),
    val archivedCategories: List<Category> = emptyList(),
    val isArchivedExpanded: Boolean = false,
    val isLoading: Boolean = true,
)

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val selectedType = MutableStateFlow(TransactionType.EXPENSE)
    private val isArchivedExpanded = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            categoryRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<CategoryUiState> = combine(
        selectedType,
        isArchivedExpanded,
        categoryRepository.observeAllCategories(),
    ) { type, archivedExpanded, all ->
        val scoped = all.filter { it.type == type }
        CategoryUiState(
            selectedType = type,
            activeCategories = scoped.filter { !it.isArchived },
            archivedCategories = scoped.filter { it.isArchived },
            isArchivedExpanded = archivedExpanded,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryUiState(),
    )

    fun selectType(type: TransactionType) {
        selectedType.value = type
    }

    fun toggleArchivedExpanded() {
        isArchivedExpanded.value = !isArchivedExpanded.value
    }

    fun saveCategory(
        editingCategory: Category?,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorKey: String,
        onSaved: (Long, TransactionType) -> Unit,
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            val savedId = if (editingCategory == null) {
                categoryRepository.createCategory(
                    name = trimmed,
                    type = type,
                    iconKey = iconKey,
                    colorKey = colorKey,
                )
            } else {
                categoryRepository.updateCategory(
                    editingCategory.copy(
                        name = trimmed,
                        iconKey = iconKey,
                        colorKey = colorKey,
                    ),
                )
                editingCategory.id
            }
            onSaved(savedId, type)
        }
    }

    fun deleteOrArchiveCategory(
        category: Category,
        onResultMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val message = when (categoryRepository.deleteOrArchiveCategory(category.id)) {
                is DeleteCategoryResult.Deleted -> "Kategori \"${category.name}\" dihapus"
                is DeleteCategoryResult.Archived ->
                    "Kategori \"${category.name}\" diarsipkan agar riwayat tetap aman"
            }
            onResultMessage(message)
        }
    }

    fun restoreCategory(
        category: Category,
        onResultMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            categoryRepository.restoreCategory(category.id)
            onResultMessage("Kategori \"${category.name}\" dipulihkan")
        }
    }
}
