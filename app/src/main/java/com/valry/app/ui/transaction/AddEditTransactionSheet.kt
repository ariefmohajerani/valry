package com.valry.app.ui.transaction

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.ui.transaction.components.TactileAmountKeypad
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    viewModel: TransactionSheetViewModel,
    onDismiss: () -> Unit,
    onOpenCreateCategory: (TransactionType, Rect?) -> Unit,
    onTransactionDeleted: (Transaction) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveSegmentedControl(
                items = TransactionType.entries,
                selectedItem = state.type,
                onItemSelected = viewModel::selectType,
                label = { it.label },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
                horizontalPaddingDp = 10,
            )

            Spacer(modifier = Modifier.width(10.dp))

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
                            contentDescription = "Pilih tanggal",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = DateRangeHelper.formatDateChipLabel(state.epochDay),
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
                            contentDescription = "Hapus transaksi",
                            tint = ValryThemeTokens.colors.negative,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                val amountColor = if (state.amount > 0L) {
                    if (state.type == TransactionType.INCOME) {
                        ValryThemeTokens.colors.positive
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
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

        AnimatedContent(
            targetState = state.type,
            transitionSpec = {
                if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val direction = if (targetState == TransactionType.INCOME) 1 else -1
                    (slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (it * 0.25f * direction).toInt() } +
                        fadeIn(MotionSpecs.TabEffectsSpring))
                        .togetherWith(
                            slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (-it * 0.25f * direction).toInt() } +
                                fadeOut(MotionSpecs.TabEffectsSpring),
                        )
                        .using(SizeTransform(clip = false))
                }
            },
            label = "sheet_category_row",
        ) { targetType ->
            val rowCategories = remember(state.categories, targetType) {
                state.categories.filter { it.type == targetType }
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(
                    items = rowCategories,
                    key = { it.id },
                ) { category ->
                    CategoryChipItem(
                        category = category,
                        selected = category.id == state.selectedCategoryId,
                        onClick = { viewModel.selectCategory(category.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = MotionSpecs.PlacementSpring,
                            fadeOutSpec = tween(180),
                        ),
                    )
                }

                item(key = "add_new_category_chip") {
                    val chipBounds = remember { BoundsHolder() }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { chipBounds.rect = it.boundsInRoot() }
                            .tactilePress(withHaptic = true, onClick = { onOpenCreateCategory(targetType, chipBounds.rect) })
                            .semantics { role = Role.Button },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Baru",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
        }

        if (state.wallets.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(
                    items = state.wallets,
                    key = { it.id },
                ) { wallet ->
                    WalletChipItem(
                        wallet = wallet,
                        selected = wallet.id == state.selectedWalletId,
                        onClick = { viewModel.selectWallet(wallet.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = MotionSpecs.PlacementSpring,
                            fadeOutSpec = tween(180),
                        ),
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.note,
            onValueChange = viewModel::updateNote,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Catatan (opsional)") },
            placeholder = {
                Text(
                    text = "Misal: Makan siang, ojek, tagihan listrik",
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
                .height(56.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (state.isEditing) "Simpan Perubahan" else "Simpan Transaksi",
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
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun CategoryChipItem(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val colorToken = CategoryCatalog.colorFor(category.colorKey)
    val accentColor = colorToken.accent(isDark)
    val containerColor = colorToken.container(isDark)
    val badgeShape = categoryExpressiveShape(category.iconKey)

    val animatedCorner by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "tx_chip_corner",
    )
    val cornerRadius = if (animationsEnabled) animatedCorner else if (selected) 24.dp else 12.dp
    val chipBg by animateColorAsState(
        targetValue = if (selected) containerColor else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "tx_chip_bg",
    )
    val chipFg by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "tx_chip_fg",
    )

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(cornerRadius),
        color = chipBg,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(badgeShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.surfaceContainerLow else containerColor,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconFor(category.iconKey),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelMedium,
                color = chipFg,
            )
        }
    }
}

@Composable
private fun WalletChipItem(
    wallet: Wallet,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val colorToken = CategoryCatalog.colorFor(wallet.colorKey)
    val accentColor = colorToken.accent(isDark)
    val containerColor = colorToken.container(isDark)

    val animatedCorner by animateDpAsState(
        targetValue = if (selected) 22.dp else 12.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "tx_wallet_chip_corner",
    )
    val cornerRadius = if (animationsEnabled) animatedCorner else if (selected) 22.dp else 12.dp
    val chipBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "tx_wallet_chip_bg",
    )
    val chipFg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "tx_wallet_chip_fg",
    )

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(cornerRadius),
        color = chipBg,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconFor(wallet.iconKey),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = wallet.name,
                style = MaterialTheme.typography.labelMedium,
                color = chipFg,
            )
        }
    }
}
