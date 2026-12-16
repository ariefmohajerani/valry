package com.valry.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Category(
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorKey: String,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)
