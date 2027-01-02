package com.valry.app.domain.widget

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedName
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.wallet.TransferCategoryResolver

data class ValryWidgetWalletItem(
    val id: Long,
    val name: String,
    val balance: Long,
    val colorKey: String,
)

enum class WidgetLayoutMode {
    COMPACT_2X1,
    SQUARE_2X2,
    WIDE_4X1,
    STANDARD_4X2,
    EXPANDED_4X3,
}

fun resolveWidgetLayoutMode(minWidthDp: Int, minHeightDp: Int): WidgetLayoutMode = when {
    minHeightDp < 96 && minWidthDp < 220 -> WidgetLayoutMode.COMPACT_2X1
    minHeightDp < 96 -> WidgetLayoutMode.WIDE_4X1
    minWidthDp < 220 -> WidgetLayoutMode.SQUARE_2X2
    minHeightDp >= 188 -> WidgetLayoutMode.EXPANDED_4X3
    else -> WidgetLayoutMode.STANDARD_4X2
}

data class ValryWidgetSnapshot(
    val totalBalance: Long,
    val todayIncome: Long,
    val todayExpense: Long,
    val hideBalance: Boolean,
    val language: ValryLanguage,
    val topWallets: List<ValryWidgetWalletItem> = emptyList(),
)

fun computeWidgetSnapshot(
    wallets: List<WalletEntity>,
    transactions: List<TransactionEntity>,
    todayEpochDay: Long,
    hideBalance: Boolean,
    language: ValryLanguage,
    categories: List<CategoryEntity> = emptyList(),
): ValryWidgetSnapshot {
    val activeWallets = wallets.filter { !it.isArchived }
    val activeWalletIds = activeWallets.mapTo(HashSet()) { it.id }
    val initialSum = activeWallets.sumOf { it.initialBalance }
    val transferCategoryIds = buildSet {
        add(DefaultCategories.TRANSFER_OUT_ID)
        add(DefaultCategories.TRANSFER_IN_ID)
        for (category in categories) {
            if (TransferCategoryResolver.isTransferCategory(category)) {
                add(category.id)
            }
        }
    }

    var netActiveTx = 0L
    var todayIncome = 0L
    var todayExpense = 0L
    val netByWallet = HashMap<Long, Long>()

    for (tx in transactions) {
        val walletId = tx.walletId
        val belongsToActiveWallet = walletId != null && walletId in activeWalletIds
        if (belongsToActiveWallet && walletId != null) {
            val delta = if (tx.type == TransactionType.INCOME) tx.amount else -tx.amount
            netActiveTx += delta
            netByWallet[walletId] = (netByWallet[walletId] ?: 0L) + delta
        }
        if (tx.epochDay == todayEpochDay && tx.categoryId !in transferCategoryIds) {
            if (tx.type == TransactionType.INCOME) {
                todayIncome += tx.amount
            } else {
                todayExpense += tx.amount
            }
        }
    }

    val topWallets = activeWallets
        .sortedWith(compareBy<WalletEntity> { it.sortOrder }.thenBy { it.id })
        .take(3)
        .map { wallet ->
            ValryWidgetWalletItem(
                id = wallet.id,
                name = wallet.toDomain().localizedName(language),
                balance = wallet.initialBalance + (netByWallet[wallet.id] ?: 0L),
                colorKey = wallet.colorKey,
            )
        }

    return ValryWidgetSnapshot(
        totalBalance = initialSum + netActiveTx,
        todayIncome = todayIncome,
        todayExpense = todayExpense,
        hideBalance = hideBalance,
        language = language,
        topWallets = topWallets,
    )
}
