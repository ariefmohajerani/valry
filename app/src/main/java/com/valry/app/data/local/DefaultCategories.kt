package com.valry.app.data.local

import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.domain.model.TransactionType

object DefaultCategories {
    val initialSeeds: List<CategoryEntity> = listOf(
        // Expense Categories (8 curated essentials)
        CategoryEntity(
            name = "Makan & Minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorKey = "amber",
            isDefault = true,
            sortOrder = 1,
        ),
        CategoryEntity(
            name = "Kopi & Camilan",
            type = TransactionType.EXPENSE,
            iconKey = "cafe",
            colorKey = "ochre",
            isDefault = true,
            sortOrder = 2,
        ),
        CategoryEntity(
            name = "Transportasi",
            type = TransactionType.EXPENSE,
            iconKey = "car",
            colorKey = "cobalt",
            isDefault = true,
            sortOrder = 3,
        ),
        CategoryEntity(
            name = "Belanja Harian",
            type = TransactionType.EXPENSE,
            iconKey = "shopping",
            colorKey = "jade",
            isDefault = true,
            sortOrder = 4,
        ),
        CategoryEntity(
            name = "Tagihan & Utilitas",
            type = TransactionType.EXPENSE,
            iconKey = "receipt",
            colorKey = "coral",
            isDefault = true,
            sortOrder = 5,
        ),
        CategoryEntity(
            name = "Hiburan",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorKey = "plum",
            isDefault = true,
            sortOrder = 6,
        ),
        CategoryEntity(
            name = "Kesehatan",
            type = TransactionType.EXPENSE,
            iconKey = "heart",
            colorKey = "rose",
            isDefault = true,
            sortOrder = 7,
        ),
        CategoryEntity(
            name = "Lainnya",
            type = TransactionType.EXPENSE,
            iconKey = "other",
            colorKey = "slate",
            isDefault = true,
            sortOrder = 8,
        ),
        // Income Categories (4 curated essentials)
        CategoryEntity(
            name = "Gaji",
            type = TransactionType.INCOME,
            iconKey = "payments",
            colorKey = "jade",
            isDefault = true,
            sortOrder = 9,
        ),
        CategoryEntity(
            name = "Proyek & Freelance",
            type = TransactionType.INCOME,
            iconKey = "work",
            colorKey = "teal",
            isDefault = true,
            sortOrder = 10,
        ),
        CategoryEntity(
            name = "Investasi",
            type = TransactionType.INCOME,
            iconKey = "trending",
            colorKey = "moss",
            isDefault = true,
            sortOrder = 11,
        ),
        CategoryEntity(
            name = "Bonus & Hadiah",
            type = TransactionType.INCOME,
            iconKey = "gift",
            colorKey = "amber",
            isDefault = true,
            sortOrder = 12,
        ),
    )
}
