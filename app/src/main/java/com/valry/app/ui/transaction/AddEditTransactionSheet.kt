package com.valry.app.ui.transaction

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.CompactFieldSelectorCard
import com.valry.app.core.designsystem.component.InsufficientBalanceBanner
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.DEFAULT_GLASS_INTENSITY
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.ui.wallet.LiquidGlassSheetSaveButton
import com.valry.app.ui.wallet.WalletBrandCardHeaderRow
import com.valry.app.ui.wallet.WalletBrandCardScrimPill
import com.valry.app.ui.wallet.WalletStackLayoutMath
import com.valry.app.ui.wallet.resolveWalletCardSurface
import com.valry.app.ui.wallet.resolveWalletTypeLabel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    viewModel: TransactionSheetViewModel,
    onDismiss: () -> Unit,
    onOpenCategoryPicker: (Rect?) -> Unit,
    onOpenWalletPicker: (Rect?) -> Unit,
    onTransactionDeleted: (Transaction) -> Unit,
    hideBalance: Boolean = false,
    glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    onOpenSplitBill: (Rect?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val sheetHazeState = rememberHazeState()
    var showDatePicker by remember { mutableStateOf(false) }

    val categorySelectorBounds = remember { BoundsHolder() }
    val walletSelectorBounds = remember { BoundsHolder() }
    val splitBillBounds = remember { BoundsHolder() }

    val selectedCategory = remember(state.categories, state.allActiveCategories, state.selectedCategoryId) {
        state.categories.firstOrNull { it.id == state.selectedCategoryId }
            ?: state.allActiveCategories.firstOrNull { it.id == state.selectedCategoryId }
    }
    val walletBalances = remember(state.walletSummaries) {
        state.walletSummaries.associate { it.wallet.id to it.currentBalance }
    }
    val selectedWalletIndex = remember(state.wallets, state.selectedWalletId) {
        state.wallets.indexOfFirst { it.id == state.selectedWalletId }.coerceAtLeast(0)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 86.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransactionTypeStateBadge(
                    type = state.type,
                    isEditing = state.isEditing,
                    isFromDraft = state.sourceDraftId != null,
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

            val amountColor = when {
                state.amount <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                state.type == TransactionType.INCOME -> valryColors.positive
                else -> valryColors.negative
            }
            NativeAmountInputCard(
                amount = state.amount,
                onAmountChange = viewModel::updateAmount,
                label = tr("Nominal", "Amount"),
                amountColor = amountColor,
                autoFocusOnAppear = !state.isEditing,
                imeAction = ImeAction.Next,
                showQuickIncrements = true,
            )

            if (!state.isEditing && state.type == TransactionType.EXPENSE) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .onGloballyPositioned { splitBillBounds.rect = it.boundsInRoot() }
                        .tactilePress(withHaptic = true) {
                            onOpenSplitBill(splitBillBounds.rect)
                        }
                        .semantics { role = Role.Button },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Hitung Patungan / Split Bill", "Calculate Split Bill"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (state.wallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("Sumber Dompet", "Source Wallet"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { onOpenWalletPicker(walletSelectorBounds.rect) },
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .onGloballyPositioned { walletSelectorBounds.rect = it.boundsInRoot() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${selectedWalletIndex + 1}/${state.wallets.size} \u00B7 ${tr("Semua", "All")}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    TransactionWalletFanDeck(
                        wallets = state.wallets,
                        walletBalances = walletBalances,
                        selectedWalletId = state.selectedWalletId,
                        expenseAmount = if (state.type == TransactionType.EXPENSE) state.amount else 0L,
                        selectedBalanceInsufficient = state.balanceCheck is WalletBalanceCheck.InsufficientBalance,
                        hideBalance = hideBalance,
                        animationsEnabled = animationsEnabled,
                        onSelectWallet = viewModel::selectWallet,
                    )
                }
            }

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
                    .fillMaxWidth()
                    .onGloballyPositioned { categorySelectorBounds.rect = it.boundsInRoot() },
            )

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

            InsufficientBalanceBanner(
                check = state.balanceCheck,
            )
        }

        LiquidGlassSheetSaveButton(
            text = if (state.isEditing) {
                tr("Simpan Perubahan", "Save Changes")
            } else {
                tr("Simpan Transaksi", "Save Transaction")
            },
            enabled = state.canSave,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = { viewModel.save(onSuccess = onDismiss) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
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
private fun TransactionWalletFanDeck(
    wallets: List<Wallet>,
    walletBalances: Map<Long, Long>,
    selectedWalletId: Long?,
    expenseAmount: Long,
    selectedBalanceInsufficient: Boolean,
    hideBalance: Boolean,
    animationsEnabled: Boolean,
    onSelectWallet: (Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val count = wallets.size
    val selectedIndex = remember(wallets, selectedWalletId) {
        wallets.indexOfFirst { it.id == selectedWalletId }.coerceAtLeast(0)
    }
    val fanPos = remember { Animatable(selectedIndex.toFloat()) }
    val dragSpanPx = with(density) { 150.dp.toPx().coerceAtLeast(1f) }
    val fanSpring = remember(animationsEnabled) {
        if (animationsEnabled) spring<Float>(dampingRatio = 0.84f, stiffness = 400f) else snap()
    }

    LaunchedEffect(selectedWalletId, count) {
        if (count <= 0) return@LaunchedEffect
        val targetIdx = wallets.indexOfFirst { it.id == selectedWalletId }.coerceAtLeast(0)
        val diff = WalletStackLayoutMath.wrapFanDiff(targetIdx, fanPos.value, count)
        val targetPos = fanPos.value + diff
        if (abs(diff) > 0.005f) {
            if (animationsEnabled) {
                fanPos.animateTo(targetPos, fanSpring)
            } else {
                fanPos.snapTo(targetPos)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .pointerInput(wallets, animationsEnabled) {
                    if (wallets.size <= 1) return@pointerInput
                    var dragTotal = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragTotal += dragAmount
                            scope.launch {
                                fanPos.snapTo(fanPos.value - dragAmount / dragSpanPx)
                            }
                        },
                        onDragCancel = {
                            val nearest = fanPos.value.roundToInt()
                            scope.launch {
                                if (animationsEnabled) {
                                    fanPos.animateTo(nearest.toFloat(), fanSpring)
                                } else {
                                    fanPos.snapTo(nearest.toFloat())
                                }
                            }
                        },
                        onDragEnd = {
                            val threshold = with(density) { 32.dp.toPx() }
                            val currentRounded = fanPos.value.roundToInt()
                            val targetPosInt = when {
                                abs(dragTotal) > threshold && currentRounded == selectedIndex -> {
                                    if (dragTotal < 0f) selectedIndex + 1 else selectedIndex - 1
                                }
                                else -> currentRounded
                            }
                            val resolvedIdx = ((targetPosInt % wallets.size) + wallets.size) % wallets.size
                            val targetWallet = wallets[resolvedIdx]
                            if (targetWallet.id != selectedWalletId) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectWallet(targetWallet.id)
                            }
                            scope.launch {
                                if (animationsEnabled) {
                                    fanPos.animateTo(targetPosInt.toFloat(), fanSpring)
                                } else {
                                    fanPos.snapTo(targetPosInt.toFloat())
                                }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            wallets.forEachIndexed { index, wallet ->
                val balance = walletBalances[wallet.id] ?: wallet.initialBalance
                val isSelected = index == selectedIndex
                val isInsufficient = if (isSelected) {
                    selectedBalanceInsufficient
                } else {
                    expenseAmount > 0L && expenseAmount > balance
                }
                val palette = resolveWalletCardSurface(wallet.colorKey, isDark)
                val pose = WalletStackLayoutMath.computeFanCardPose(
                    cardIndex = index,
                    continuousPos = fanPos.value,
                    count = count,
                )

                key(wallet.id) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val localizedName = wallet.localizedName(lang)
                    val a11yLabel = if (hideBalance) {
                        "$localizedName, ${resolveWalletTypeLabel(wallet.iconKey, lang)}"
                    } else {
                        "$localizedName, ${CurrencyFormatter.formatRupiah(balance)}"
                    }

                    Surface(
                        modifier = Modifier
                            .width(244.dp)
                            .height(106.dp)
                            .zIndex(pose.zIndex)
                            .graphicsLayer {
                                translationX = with(density) { pose.translationXDp.dp.toPx() }
                                translationY = with(density) { pose.translationYDp.dp.toPx() }
                                scaleX = pose.scale
                                scaleY = pose.scale
                                rotationZ = pose.rotationZ
                                alpha = pose.cardAlpha
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = pose.cardAlpha > 0.12f,
                                onClick = {
                                    if (abs(pose.diff) > 0.25f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectWallet(wallet.id)
                                    }
                                },
                            )
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = a11yLabel
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.borderColor),
                        shadowElevation = if (isSelected) 7.dp else 3.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 13.dp, vertical = 11.dp)
                                .graphicsLayer { alpha = pose.contentAlpha },
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            WalletBrandCardHeaderRow(
                                walletId = wallet.id,
                                walletName = localizedName,
                                walletTypeLabel = resolveWalletTypeLabel(wallet.iconKey, lang),
                                iconKey = wallet.iconKey,
                                palette = palette,
                                badgeSize = 30.dp,
                            ) {
                                if (isSelected) {
                                    WalletBrandCardScrimPill(
                                        text = tr("Dipilih", "Selected"),
                                        palette = palette,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = tr("Saldo saat ini", "Current balance"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedContent,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatRupiah(balance),
                                        hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                        isHidden = hideBalance,
                                        style = numericType.titleMetric.copy(fontWeight = FontWeight.Bold),
                                        color = palette.content,
                                    )
                                }

                                if (isInsufficient) {
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = palette.insufficientPillBackground,
                                    ) {
                                        Text(
                                            text = tr("Saldo kurang", "Low balance"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.insufficientPillContent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (wallets.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                wallets.forEachIndexed { index, wallet ->
                    val isActive = index == selectedIndex
                    val palette = resolveWalletCardSurface(wallet.colorKey, isDark)
                    val dotWidth by animateDpAsState(
                        targetValue = if (isActive) 20.dp else 6.dp,
                        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.82f, stiffness = 460f) else snap(),
                        label = "fan_dot_width_${wallet.id}",
                    )
                    val dotColor = if (isActive) palette.background else MaterialTheme.colorScheme.outlineVariant
                    val dotDesc = wallet.localizedName(lang)

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(14.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (!isActive) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectWallet(wallet.id)
                                }
                            }
                            .semantics {
                                role = Role.Tab
                                selected = isActive
                                contentDescription = dotDesc
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(6.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(dotColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionTypeStateBadge(
    type: TransactionType,
    isEditing: Boolean,
    isFromDraft: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val isIncome = type == TransactionType.INCOME
    val containerColor = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer
    val contentColor = if (isIncome) valryColors.positive else valryColors.negative
    val icon = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast
    val label = when {
        isFromDraft -> tr("Ulas Draft Notifikasi", "Review Notification Draft")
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
