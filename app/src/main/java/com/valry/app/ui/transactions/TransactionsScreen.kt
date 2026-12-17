package com.valry.app.ui.transactions

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.transaction.TransactionHistoryScope
import com.valry.app.domain.transaction.TransactionSortOrder
import com.valry.app.ui.home.components.DailyTransactionSection
import java.time.YearMonth
import kotlinx.coroutines.launch

private enum class FilterDrawerSection {
    NONE,
    WALLET,
    CATEGORY,
    SORT,
}

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onAddFirstTransaction: (Rect?) -> Unit,
    onEditTransaction: (Transaction, Rect?) -> Unit,
    onTransactionDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val criteria = state.criteria
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 148.dp
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var activeDrawer by remember { mutableStateOf(FilterDrawerSection.NONE) }

    val filterSlideAnim = remember { Animatable(0f) }
    val filterAlphaAnim = remember { Animatable(1f) }
    val currentFilterOrder = when (criteria.typeFilter) {
        null -> 0
        TransactionType.EXPENSE -> 1
        TransactionType.INCOME -> 2
    }
    var lastFilterOrder by remember { mutableIntStateOf(currentFilterOrder) }

    LaunchedEffect(currentFilterOrder, animationsEnabled) {
        if (currentFilterOrder != lastFilterOrder) {
            val dir = if (currentFilterOrder > lastFilterOrder) 1f else -1f
            lastFilterOrder = currentFilterOrder
            if (animationsEnabled) {
                filterSlideAnim.snapTo(dir)
                filterAlphaAnim.snapTo(0.28f)
                launch {
                    filterSlideAnim.animateTo(0f, MotionSpecs.TabPagerSpring)
                }
                launch {
                    filterAlphaAnim.animateTo(1f, MotionSpecs.TabEffectsSpring)
                }
            } else {
                filterSlideAnim.snapTo(0f)
                filterAlphaAnim.snapTo(1f)
            }
        }
    }

    val typeFilterItems = remember {
        listOf<TransactionType?>(null, TransactionType.EXPENSE, TransactionType.INCOME)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomNavReserve,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "tx_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transaksi",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Riwayat dan filter pencarian catatan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state.filteredCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${state.filteredCount} item",
                            style = numericType.labelMetric,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        item(key = "tx_search_bar") {
            OutlinedTextField(
                value = criteria.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari catatan, kategori, atau dompet...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (criteria.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
        }

        item(key = "tx_scope_control") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSegmentedControl(
                    items = TransactionHistoryScope.entries,
                    selectedItem = criteria.scope,
                    onItemSelected = viewModel::selectScope,
                    label = { it.label },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    horizontalPaddingDp = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedVisibility(
                    visible = criteria.scope == TransactionHistoryScope.MONTH,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    TransactionsMonthSwitcher(
                        selectedMonth = criteria.selectedMonth,
                        canAdvanceMonth = state.canAdvanceMonth,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth,
                    )
                }
            }
        }

        item(key = "tx_type_control") {
            ExpressiveSegmentedControl(
                items = typeFilterItems,
                selectedItem = criteria.typeFilter,
                onItemSelected = viewModel::selectTypeFilter,
                label = { type ->
                    when (type) {
                        null -> "Semua"
                        TransactionType.EXPENSE -> "Pengeluaran"
                        TransactionType.INCOME -> "Pemasukan"
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                horizontalPaddingDp = 6,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "tx_filter_pills") {
            val selectedWallet = state.wallets.firstOrNull { it.id == criteria.walletId }
            val selectedCategory = state.categories.firstOrNull { it.id == criteria.categoryId }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "pill_wallet") {
                        FilterActionChip(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = selectedWallet?.name ?: "Semua Dompet",
                            selected = selectedWallet != null || activeDrawer == FilterDrawerSection.WALLET,
                            onClick = {
                                activeDrawer = if (activeDrawer == FilterDrawerSection.WALLET) {
                                    FilterDrawerSection.NONE
                                } else {
                                    FilterDrawerSection.WALLET
                                }
                            },
                        )
                    }
                    item(key = "pill_category") {
                        FilterActionChip(
                            icon = Icons.Rounded.Category,
                            label = selectedCategory?.name ?: "Semua Kategori",
                            selected = selectedCategory != null || activeDrawer == FilterDrawerSection.CATEGORY,
                            onClick = {
                                activeDrawer = if (activeDrawer == FilterDrawerSection.CATEGORY) {
                                    FilterDrawerSection.NONE
                                } else {
                                    FilterDrawerSection.CATEGORY
                                }
                            },
                        )
                    }
                    item(key = "pill_sort") {
                        FilterActionChip(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            label = criteria.sortOrder.label,
                            selected = criteria.sortOrder != TransactionSortOrder.NEWEST || activeDrawer == FilterDrawerSection.SORT,
                            onClick = {
                                activeDrawer = if (activeDrawer == FilterDrawerSection.SORT) {
                                    FilterDrawerSection.NONE
                                } else {
                                    FilterDrawerSection.SORT
                                }
                            },
                        )
                    }
                    if (state.hasActiveFilters) {
                        item(key = "pill_reset") {
                            FilterActionChip(
                                icon = Icons.Rounded.Refresh,
                                label = "Reset",
                                selected = false,
                                onClick = {
                                    activeDrawer = FilterDrawerSection.NONE
                                    viewModel.resetFilters()
                                },
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = activeDrawer != FilterDrawerSection.NONE,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    when (activeDrawer) {
                        FilterDrawerSection.WALLET -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                item(key = "wallet_all") {
                                    FilterOptionPill(
                                        label = "Semua",
                                        selected = criteria.walletId == null,
                                        onClick = {
                                            viewModel.selectWalletFilter(null)
                                            activeDrawer = FilterDrawerSection.NONE
                                        },
                                    )
                                }
                                items(state.wallets, key = { it.id }) { wallet ->
                                    FilterOptionPill(
                                        label = wallet.name,
                                        selected = criteria.walletId == wallet.id,
                                        onClick = {
                                            viewModel.selectWalletFilter(wallet.id)
                                            activeDrawer = FilterDrawerSection.NONE
                                        },
                                    )
                                }
                            }
                        }
                        FilterDrawerSection.CATEGORY -> {
                            val scopedCategories = remember(state.categories, criteria.typeFilter) {
                                val t = criteria.typeFilter
                                if (t == null) state.categories else state.categories.filter { it.type == t }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                item(key = "cat_all") {
                                    FilterOptionPill(
                                        label = "Semua",
                                        selected = criteria.categoryId == null,
                                        onClick = {
                                            viewModel.selectCategoryFilter(null)
                                            activeDrawer = FilterDrawerSection.NONE
                                        },
                                    )
                                }
                                items(scopedCategories, key = { it.id }) { category ->
                                    FilterOptionPill(
                                        label = category.name,
                                        selected = criteria.categoryId == category.id,
                                        onClick = {
                                            viewModel.selectCategoryFilter(category.id)
                                            activeDrawer = FilterDrawerSection.NONE
                                        },
                                    )
                                }
                            }
                        }
                        FilterDrawerSection.SORT -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(TransactionSortOrder.entries, key = { it.name }) { order ->
                                    FilterOptionPill(
                                        label = order.label,
                                        selected = criteria.sortOrder == order,
                                        onClick = {
                                            viewModel.selectSortOrder(order)
                                            activeDrawer = FilterDrawerSection.NONE
                                        },
                                    )
                                }
                            }
                        }
                        FilterDrawerSection.NONE -> Unit
                    }
                }
            }
        }

        if (state.filteredCount > 0) {
            item(key = "tx_summary_strip") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Pengeluaran",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(state.filteredExpenseTotal),
                                style = numericType.titleMetric,
                                color = valryColors.negative,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Pemasukan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(state.filteredIncomeTotal),
                                style = numericType.titleMetric,
                                color = valryColors.positive,
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item(key = "tx_loading") {
                TransactionsLoadingState()
            }
        } else if (state.dailyGroups.isEmpty()) {
            item(key = "tx_empty") {
                TransactionsEmptyState(
                    hasAnyTransactionsInLedger = state.hasAnyTransactionsInLedger,
                    onAddClick = onAddFirstTransaction,
                    onLoadSampleData = viewModel::loadSampleData,
                    onClearFilters = {
                        activeDrawer = FilterDrawerSection.NONE
                        viewModel.resetFilters()
                    },
                    modifier = Modifier.graphicsLayer {
                        if (animationsEnabled) {
                            translationX = filterSlideAnim.value * 28.dp.toPx()
                            alpha = filterAlphaAnim.value
                        }
                    },
                )
            }
        } else {
            items(
                items = state.dailyGroups,
                key = { group -> group.epochDay },
            ) { group ->
                DailyTransactionSection(
                    group = group,
                    onTransactionClick = onEditTransaction,
                    onDeleteTransaction = { tx ->
                        viewModel.deleteTransaction(tx)
                        onTransactionDeleted()
                    },
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = MotionSpecs.PlacementSpring,
                            fadeOutSpec = tween(180),
                        )
                        .graphicsLayer {
                            if (animationsEnabled) {
                                translationX = filterSlideAnim.value * 28.dp.toPx()
                                alpha = filterAlphaAnim.value
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TransactionsMonthSwitcher(
    selectedMonth: YearMonth,
    canAdvanceMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .tactilePress(withHaptic = true, onClick = onPreviousMonth)
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
            }

            AnimatedContent(
                targetState = selectedMonth,
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val direction = if (targetState.isAfter(initialState)) 1 else -1
                        (slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (it * 0.45f * direction).toInt() } +
                            fadeIn(MotionSpecs.TabEffectsSpring))
                            .togetherWith(
                                slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (-it * 0.45f * direction).toInt() } +
                                    fadeOut(MotionSpecs.TabEffectsSpring),
                            )
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "tx_month_label",
            ) { month ->
                Text(
                    text = DateRangeHelper.formatMonthYear(month),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .tactilePress(enabled = canAdvanceMonth, withHaptic = true, onClick = onNextMonth)
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Bulan berikutnya",
                    tint = if (canAdvanceMonth) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterActionChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val corner by animateDpAsState(
        targetValue = if (selected) 22.dp else 14.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "filter_action_corner",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "filter_action_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "filter_action_fg",
    )

    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.Button
                this.selected = selected
            },
        shape = RoundedCornerShape(if (animationsEnabled) corner else 14.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FilterOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(if (selected) 22.dp else 14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransactionsLoadingState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContainedLoadingIndicator(modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Memuat riwayat transaksi...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransactionsEmptyState(
    hasAnyTransactionsInLedger: Boolean,
    onAddClick: (Rect?) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(MaterialShapes.SoftBurst.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (hasAnyTransactionsInLedger) {
                Text(
                    text = "Tidak ada transaksi yang cocok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ubah rentang waktu, filter dompet, kategori, atau kata kunci pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Reset Semua Filter")
                }
            } else {
                Text(
                    text = "Belum ada riwayat transaksi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Catat pemasukan atau pengeluaran pertamamu di sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                val ctaBounds = remember { BoundsHolder() }
                Button(
                    onClick = { onAddClick(ctaBounds.rect) },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .onGloballyPositioned { ctaBounds.rect = it.boundsInRoot() },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Catat Transaksi Pertama",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier.heightIn(min = 44.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(
                        text = "Muat Contoh Data",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
