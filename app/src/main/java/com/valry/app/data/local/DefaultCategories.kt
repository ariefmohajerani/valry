package com.valry.app.data.local

import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.domain.model.TransactionType

object DefaultCategories {
    const val TRANSFER_OUT_ID = 13L
    const val TRANSFER_IN_ID = 14L

    val transferOutSeed = CategoryEntity(
        id = TRANSFER_OUT_ID,
        name = "Transfer Keluar",
        type = TransactionType.EXPENSE,
        iconKey = "transfer_out",
        colorKey = "indigo",
        isDefault = true,
        sortOrder = 13,
    )

    val transferInSeed = CategoryEntity(
        id = TRANSFER_IN_ID,
        name = "Transfer Masuk",
        type = TransactionType.INCOME,
        iconKey = "transfer_in",
        colorKey = "teal",
        isDefault = true,
        sortOrder = 14,
    )

    val transferSeeds: List<CategoryEntity> = listOf(transferOutSeed, transferInSeed)

    val initialSeeds: List<CategoryEntity> = listOf(
        CategoryEntity(
            id = 1L,
            name = "Makan & Minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorKey = "amber",
            isDefault = true,
            sortOrder = 1,
        ),
        CategoryEntity(
            id = 2L,
            name = "Kopi & Camilan",
            type = TransactionType.EXPENSE,
            iconKey = "cafe",
            colorKey = "ochre",
            isDefault = true,
            sortOrder = 2,
        ),
        CategoryEntity(
            id = 3L,
            name = "Transportasi",
            type = TransactionType.EXPENSE,
            iconKey = "car",
            colorKey = "cobalt",
            isDefault = true,
            sortOrder = 3,
        ),
        CategoryEntity(
            id = 4L,
            name = "Belanja Harian",
            type = TransactionType.EXPENSE,
            iconKey = "shopping",
            colorKey = "jade",
            isDefault = true,
            sortOrder = 4,
        ),
        CategoryEntity(
            id = 5L,
            name = "Tagihan & Utilitas",
            type = TransactionType.EXPENSE,
            iconKey = "receipt",
            colorKey = "coral",
            isDefault = true,
            sortOrder = 5,
        ),
        CategoryEntity(
            id = 6L,
            name = "Hiburan",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorKey = "plum",
            isDefault = true,
            sortOrder = 6,
        ),
        CategoryEntity(
            id = 7L,
            name = "Kesehatan",
            type = TransactionType.EXPENSE,
            iconKey = "heart",
            colorKey = "rose",
            isDefault = true,
            sortOrder = 7,
        ),
        CategoryEntity(
            id = 8L,
            name = "Lainnya",
            type = TransactionType.EXPENSE,
            iconKey = "other",
            colorKey = "slate",
            isDefault = true,
            sortOrder = 8,
        ),
        CategoryEntity(
            id = 9L,
            name = "Gaji",
            type = TransactionType.INCOME,
            iconKey = "payments",
            colorKey = "jade",
            isDefault = true,
            sortOrder = 9,
        ),
        CategoryEntity(
            id = 10L,
            name = "Proyek & Freelance",
            type = TransactionType.INCOME,
            iconKey = "work",
            colorKey = "teal",
            isDefault = true,
            sortOrder = 10,
        ),
        CategoryEntity(
            id = 11L,
            name = "Investasi",
            type = TransactionType.INCOME,
            iconKey = "trending",
            colorKey = "moss",
            isDefault = true,
            sortOrder = 11,
        ),
        CategoryEntity(
            id = 12L,
            name = "Bonus & Hadiah",
            type = TransactionType.INCOME,
            iconKey = "gift",
            colorKey = "amber",
            isDefault = true,
            sortOrder = 12,
        ),
        transferOutSeed,
        transferInSeed,
    )
}
