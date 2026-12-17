package com.valry.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.valry.app.domain.model.Wallet

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val initialBalance: Long,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
) {
    fun toDomain(): Wallet = Wallet(
        id = id,
        name = name,
        iconKey = iconKey,
        colorKey = colorKey,
        initialBalance = initialBalance,
        isArchived = isArchived,
        sortOrder = sortOrder,
    )
}

fun Wallet.toEntity(): WalletEntity = WalletEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    initialBalance = initialBalance,
    isArchived = isArchived,
    sortOrder = sortOrder,
)
