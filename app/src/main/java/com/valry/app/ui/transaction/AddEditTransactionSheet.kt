package com.valry.app.ui.transaction

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.transaction.components.TactileAmountKeypad
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    viewModel: TransactionSheetViewModel,
    onDismiss: () -> Unit,
    onOpenCategoryPicker: (Rect?) -> Unit,
    onOpenWalletPicker: (Rect?) -> Unit,
    onTransactionDeleted: (Transaction) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    var showDatePicker by remember { mutableStateOf(false) }

    val categorySelectorBounds = remember { BoundsHolder() }
    val walletSelectorBounds = remember { BoundsHolder() }

    val selectedCategory = remember(state.categories, state.allActiveCategories, state.selectedCategoryId) {
        state.categories.firstOrNull { it.id == state.selectedCategoryId }
            ?: state.allActiveCategories.firstOrNull { it.id == state.selectedCategoryId }
    }
    val selectedWallet = remember(state.wallets, state.selectedWalletId) {
        state.wallets.firstOrNull { it.id == state.selectedWalletId }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransactionTypeStateBadge(
                type = state.type,
                isEditing = state.isEditing,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .tactilePress(withHaptic = true, onClick = { showDatePicker = true })
                        .semantics { role = Role.Button },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = tr("Pilih tanggal", "Choose date"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = DateRangeHelper.formatDateChipLabel(
                                epochDay = state.epochDay,
                                language = lang,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (state.isEditing) {
                    IconButton(
                        onClick = {
                            viewModel.deleteEditingTransaction { deleted ->
                                onTransactionDeleted(deleted)
                                onDismiss()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = tr("Hapus transaksi", "Delete transaction"),
                            tint = valryColors.negative,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                val amountColor = when {
                    state.amount <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                    state.type == TransactionType.INCOME -> valryColors.positive
                    else -> valryColors.negative
                }
                FluidCurrencyDisplay(
                    amount = state.amount,
                    formattedText = CurrencyFormatter.formatRupiah(state.amount),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = amountColor,
                    textAlignCenter = true,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val catColorToken = selectedCategory?.let { CategoryCatalog.colorFor(it.colorKey) }
            val catIcon = selectedCategory?.let { CategoryCatalog.iconFor(it.iconKey) } ?: Icons.Rounded.Category
            val catBadgeShape = selectedCategory?.let { categoryExpressiveShape(it.iconKey) }
                ?: RoundedCornerShape(10.dp)

            CompactFieldSelectorCard(
                caption = tr("Kategori", "Category"),
                value = selectedCategory?.localizedName(lang) ?: tr("Pilih kategori", "Select category"),
                icon = catIcon,
                iconContainerColor = catColorToken?.container(valryColors.isDark)
                    ?: MaterialTheme.colorScheme.secondaryContainer,
                iconTint = catColorToken?.accent(valryColors.isDark)
                    ?: MaterialTheme.colorScheme.onSecondaryContainer,
                badgeShape = catBadgeShape,
                onClick = { onOpenCategoryPicker(categorySelectorBounds.rect) },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { categorySelectorBounds.rect = it.boundsInRoot() },
            )

            if (state.wallets.isNotEmpty()) {
                val walletToken = selectedWallet?.let { CategoryCatalog.colorFor(it.colorKey) }
                val walletIcon = selectedWallet?.let { CategoryCatalog.iconFor(it.iconKey) }
                    ?: Icons.Rounded.Category
                CompactFieldSelectorCard(
                    caption = tr("Dompet", "Wallet"),
                    value = selectedWallet?.localizedName(lang) ?: tr("Pilih dompet", "Select wallet"),
                    icon = walletIcon,
                    iconContainerColor = walletToken?.container(valryColors.isDark)
                        ?: MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = walletToken?.accent(valryColors.isDark)
                        ?: MaterialTheme.colorScheme.onSecondaryContainer,
                    badgeShape = RoundedCornerShape(11.dp),
                    onClick = { onOpenWalletPicker(walletSelectorBounds.rect) },
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { walletSelectorBounds.rect = it.boundsInRoot() },
                )
            }
        }

        OutlinedTextField(
            value = state.note,
            onValueChange = viewModel::updateNote,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Catatan (opsional)", "Note (optional)")) },
            placeholder = {
                Text(
                    text = tr(
                        "Misal: Makan siang, ojek, tagihan listrik",
                        "e.g. Lunch, ride, electricity bill",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )

        TactileAmountKeypad(
            onDigitTap = viewModel::onDigitTap,
            onTripleZeroTap = viewModel::onTripleZeroTap,
            onBackspaceTap = viewModel::onBackspaceTap,
            onClearAmount = viewModel::onClearAmount,
            onQuickIncrementTap = viewModel::onQuickIncrementTap,
        )

        Button(
            onClick = { viewModel.save(onSuccess = onDismiss) },
            enabled = state.canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (state.isEditing) {
                    tr("Simpan Perubahan", "Save Changes")
                } else {
                    tr("Simpan Transaksi", "Save Transaction")
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(state.epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            viewModel.updateEpochDay(pickedEpochDay)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun CompactFieldSelectorCard(
    caption: String,
    value: String,
    icon: ImageVector,
    iconContainerColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    badgeShape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 54.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$caption: $value"
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(badgeShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TransactionTypeStateBadge(
    type: TransactionType,
    isEditing: Boolean,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val isIncome = type == TransactionType.INCOME
    val containerColor = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer
    val contentColor = if (isIncome) valryColors.positive else valryColors.negative
    val icon = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast
    val label = when {
        isEditing && isIncome -> tr("Ubah Pemasukan", "Edit Income")
        isEditing -> tr("Ubah Pengeluaran", "Edit Expense")
        isIncome -> tr("Tambah Pemasukan", "New Income")
        else -> tr("Tambah Pengeluaran", "New Expense")
    }

    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = containerColor,
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
