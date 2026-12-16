package com.valry.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorKey: String,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
) {
    fun toDomain(): Category = Category(
        id = id,
        name = name,
        type = type,
        iconKey = iconKey,
        colorKey = colorKey,
        isDefault = isDefault,
        isArchived = isArchived,
        sortOrder = sortOrder,
    )
}

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorKey = colorKey,
    isDefault = isDefault,
    isArchived = isArchived,
    sortOrder = sortOrder,
)
