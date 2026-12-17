package com.valry.app.ui.settings

import androidx.lifecycle.ViewModel
import com.valry.app.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    suspend fun exportTransactionsCsv(): String {
        return transactionRepository.exportCsvContent()
    }
}
