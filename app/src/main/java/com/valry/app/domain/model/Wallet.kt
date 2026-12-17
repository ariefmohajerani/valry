package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Wallet(
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val initialBalance: Long,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)

@Immutable
data class WalletSummary(
    val wallet: Wallet,
    val totalIncome: Long,
    val totalExpense: Long,
    val currentBalance: Long,
    val transactionCount: Int,
)
