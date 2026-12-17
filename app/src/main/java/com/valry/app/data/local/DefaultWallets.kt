package com.valry.app.data.local

import com.valry.app.data.local.entity.WalletEntity

object DefaultWallets {
    val initialSeeds: List<WalletEntity> = listOf(
        WalletEntity(
            id = 1L,
            name = "Tunai",
            iconKey = "wallet",
            colorKey = "indigo",
            initialBalance = 0L,
            sortOrder = 1,
        ),
        WalletEntity(
            id = 2L,
            name = "Rekening Bank",
            iconKey = "bank",
            colorKey = "cobalt",
            initialBalance = 0L,
            sortOrder = 2,
        ),
        WalletEntity(
            id = 3L,
            name = "E-Wallet",
            iconKey = "ewallet",
            colorKey = "jade",
            initialBalance = 0L,
            sortOrder = 3,
        ),
    )
}
