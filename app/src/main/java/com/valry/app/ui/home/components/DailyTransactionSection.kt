package com.valry.app.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType

@Composable
fun DailyTransactionSection(
    group: DailyTransactionGroup,
    onTransactionClick: (Transaction, Rect?) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = group.headerLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (group.dailyExpenseTotal > 0L) {
                Text(
                    text = "-${CurrencyFormatter.formatRupiah(group.dailyExpenseTotal)}",
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (group.dailyIncomeTotal > 0L) {
                Text(
                    text = "+${CurrencyFormatter.formatRupiah(group.dailyIncomeTotal)}",
                    style = numericType.labelMetric,
                    color = valryColors.positive,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            group.transactions.forEachIndexed { index, tx ->
                val itemShape = groupedItemShape(
                    index = index,
                    count = group.transactions.size,
                    outerRadius = 26.dp,
                    innerRadius = 6.dp,
                )
                SwipeableTransactionRow(
                    transaction = tx,
                    shape = itemShape,
                    onClick = { bounds -> onTransactionClick(tx, bounds) },
                    onDelete = { onDeleteTransaction(tx) },
                )
            }
        }
    }
}

@Composable
private fun SwipeableTransactionRow(
    transaction: Transaction,
    shape: RoundedCornerShape,
    onClick: (Rect?) -> Unit,
    onDelete: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(valryColors.negativeContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus",
                    tint = valryColors.negative,
                )
            }
        },
    ) {
        TransactionRowContent(
            transaction = transaction,
            shape = shape,
            onClick = onClick,
        )
    }
}

@Composable
private fun TransactionRowContent(
    transaction: Transaction,
    shape: RoundedCornerShape,
    onClick: (Rect?) -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val colorToken = CategoryCatalog.colorFor(transaction.category.colorKey)
    val iconVector = CategoryCatalog.iconFor(transaction.category.iconKey)
    val badgeShape = categoryExpressiveShape(transaction.category.iconKey)
    val rowBounds = remember { BoundsHolder() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowBounds.rect = it.boundsInRoot() }
            .tactilePress(pressedScale = 0.985f, onClick = { onClick(rowBounds.rect) }),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(colorToken.container(valryColors.isDark)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = colorToken.accent(valryColors.isDark),
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOfNotNull(
                    transaction.wallet?.name?.takeIf { it.isNotBlank() },
                    transaction.note.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            val amountColor = if (transaction.type == TransactionType.INCOME) {
                valryColors.positive
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Text(
                text = CurrencyFormatter.formatRupiah(
                    amount = transaction.amount,
                    type = transaction.type,
                    includePlusForIncome = true,
                ),
                style = numericType.bodyMetric,
                color = amountColor,
            )
        }
    }
}
