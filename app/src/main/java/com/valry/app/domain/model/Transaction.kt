package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Transaction(
    val id: Long = 0L,
    val amount: Long,
    val type: TransactionType,
    val category: Category,
    val wallet: Wallet? = null,
    val note: String,
    val epochDay: Long,
    val createdAtMillis: Long,
)
