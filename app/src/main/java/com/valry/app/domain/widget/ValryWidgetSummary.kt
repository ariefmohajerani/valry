package com.valry.app.domain.widget

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.wallet.TransferCategoryResolver

data class ValryWidgetSnapshot(
    val totalBalance: Long,
    val todayIncome: Long,
    val todayExpense: Long,
    val hideBalance: Boolean,
    val language: ValryLanguage,
)

fun computeWidgetSnapshot(
    wallets: List<WalletEntity>,
    transactions: List<TransactionEntity>,
    todayEpochDay: Long,
    hideBalance: Boolean,
    language: ValryLanguage,
    categories: List<CategoryEntity> = emptyList(),
): ValryWidgetSnapshot {
    val activeWalletIds = wallets.filter { !it.isArchived }.mapTo(HashSet()) { it.id }
    val initialSum = wallets.filter { !it.isArchived }.sumOf { it.initialBalance }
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

    for (tx in transactions) {
        val belongsToActiveWallet = tx.walletId != null && tx.walletId in activeWalletIds
        if (belongsToActiveWallet) {
            if (tx.type == TransactionType.INCOME) {
                netActiveTx += tx.amount
            } else {
                netActiveTx -= tx.amount
            }
        }
        if (tx.epochDay == todayEpochDay && tx.categoryId !in transferCategoryIds) {
            if (tx.type == TransactionType.INCOME) {
                todayIncome += tx.amount
            } else {
                todayExpense += tx.amount
            }
        }
    }

    return ValryWidgetSnapshot(
        totalBalance = initialSum + netActiveTx,
        todayIncome = todayIncome,
        todayExpense = todayExpense,
        hideBalance = hideBalance,
        language = language,
    )
}
