package com.valry.app.ui.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.shortTagOrNull
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.domain.transaction.TransactionPeriodFilter
import com.valry.app.domain.transaction.TransactionSortOrder
import com.valry.app.ui.home.components.DailyTransactionSection
import com.valry.app.ui.notifcapture.DetectedDraftQueueCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onAddFirstTransaction: (Rect?) -> Unit,
    onEditTransaction: (Transaction, Rect?) -> Unit,
    onTransactionDeleted: () -> Unit,
    onOpenTypeSortSheet: (Rect?) -> Unit,
    onOpenCategorySheet: (Rect?) -> Unit,
    onOpenPeriodSheet: (Rect?) -> Unit,
    onOpenWalletSheet: (Rect?) -> Unit,
    onFloatingSearchVisibleChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hideAmounts: Boolean = false,
    pendingDrafts: List<DetectedTransactionDraft> = emptyList(),
    transferPairs: List<TransferPairCandidate> = emptyList(),
    onApproveDraft: (DetectedTransactionDraft) -> Unit = {},
    onEditDraft: (DetectedTransactionDraft) -> Unit = {},
    onDismissDraft: (Long) -> Unit = {},
    onDismissAllDrafts: () -> Unit = {},
    onMergeTransferPair: (TransferPairCandidate) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val criteria = state.criteria
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language

    val typeChipBounds = remember { BoundsHolder() }
    val categoryChipBounds = remember { BoundsHolder() }
    val periodChipBounds = remember { BoundsHolder() }
    val walletChipBounds = remember { BoundsHolder() }
    val emptyCtaBounds = remember { BoundsHolder() }

    var hasScrolledOnce by remember { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collectLatest { scrolling ->
                if (scrolling) {
                    hasScrolledOnce = true
                    onFloatingSearchVisibleChanged(false)
                } else if (hasScrolledOnce) {
                    delay(800L)
                    onFloatingSearchVisibleChanged(true)
                } else {
                    onFloatingSearchVisibleChanged(true)
                }
            }
    }

    val typeSortLabel = remember(criteria.typeFilter, criteria.sortOrder, lang) {
        val sortTag = criteria.sortOrder.shortTagOrNull(lang)
        val typeText = criteria.typeFilter?.localizedLabel(lang)
        val allWord = lang.pick("Semua", "All")
        when {
            typeText != null && sortTag != null -> "$typeText · $sortTag"
            typeText != null -> typeText
            sortTag != null -> "$allWord · $sortTag"
            else -> allWord
        }
    }
    val typeSortActive = criteria.typeFilter != null || criteria.sortOrder != TransactionSortOrder.NEWEST

    val categoryLabel = remember(criteria.categoryIds, state.categories, lang) {
        when (criteria.categoryIds.size) {
            0 -> lang.pick("Kategori", "Category")
            1 -> state.categories.firstOrNull { it.id in criteria.categoryIds }?.localizedName(lang)
                ?: lang.pick("1 Kategori", "1 Category")
            else -> lang.pick(
                "Kategori (${criteria.categoryIds.size})",
                "Category (${criteria.categoryIds.size})",
            )
        }
    }
    val categoryActive = criteria.categoryIds.isNotEmpty()

    val periodLabel = remember(criteria.period, lang) {
        if (criteria.period == TransactionPeriodFilter.All) {
            lang.pick("Periode", "Period")
        } else {
            criteria.period.localizedLabel(lang)
        }
    }
    val periodActive = criteria.period != TransactionPeriodFilter.All

    val walletLabel = remember(criteria.walletIds, state.wallets, lang) {
        when (criteria.walletIds.size) {
            0 -> lang.pick("Dompet", "Wallet")
            1 -> state.wallets.firstOrNull { it.id in criteria.walletIds }?.localizedName(lang)
                ?: lang.pick("1 Dompet", "1 Wallet")
            else -> lang.pick(
                "Dompet (${criteria.walletIds.size})",
                "Wallet (${criteria.walletIds.size})",
            )
        }
    }
    val walletActive = criteria.walletIds.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("Transaksi", "Transactions"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            AnimatedVisibility(
                visible = criteria.hasActiveFilters,
                enter = fadeIn(MotionSpecs.gentleSpring()),
                exit = fadeOut(MotionSpecs.gentleSpring()),
            ) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.resetAllFilters()
                    },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            item(key = "chip_type_sort") {
                GroupedFilterChip(
                    label = typeSortLabel,
                    selected = typeSortActive,
                    onBoundsChanged = { typeChipBounds.rect = it },
                    onClick = { onOpenTypeSortSheet(typeChipBounds.rect) },
                )
            }
            item(key = "chip_category") {
                GroupedFilterChip(
                    label = categoryLabel,
                    selected = categoryActive,
                    onBoundsChanged = { categoryChipBounds.rect = it },
                    onClick = { onOpenCategorySheet(categoryChipBounds.rect) },
                )
            }
            item(key = "chip_period") {
                GroupedFilterChip(
                    label = periodLabel,
                    selected = periodActive,
                    onBoundsChanged = { periodChipBounds.rect = it },
                    onClick = { onOpenPeriodSheet(periodChipBounds.rect) },
                )
            }
            item(key = "chip_wallet") {
                GroupedFilterChip(
                    label = walletLabel,
                    selected = walletActive,
                    onBoundsChanged = { walletChipBounds.rect = it },
                    onClick = { onOpenWalletSheet(walletChipBounds.rect) },
                )
            }
        }

        AnimatedVisibility(
            visible = criteria.hasActiveFilters && state.filteredCount > 0,
            enter = fadeIn(MotionSpecs.gentleSpring()) + expandVertically(MotionSpecs.gentleSpring()),
            exit = fadeOut(MotionSpecs.gentleSpring()) + shrinkVertically(MotionSpecs.gentleSpring()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("${state.filteredCount} transaksi", "${state.filteredCount} transactions"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val filteredNet = state.filteredNetTotal
                val filteredNetColor = when {
                    filteredNet > 0L -> valryColors.positive
                    filteredNet < 0L -> valryColors.negative
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = CurrencyFormatter.formatSignedNetRupiah(filteredNet),
                    style = numericType.labelMetric,
                    color = filteredNetColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (!state.isLoading && state.dailyGroups.isEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                val clearViewportHeight = (maxHeight - 144.dp).coerceAtLeast(0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 136.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pendingDrafts.isNotEmpty()) {
                        DetectedDraftQueueCard(
                            pendingDrafts = pendingDrafts,
                            transferPairs = transferPairs,
                            wallets = state.wallets,
                            hideAmounts = hideAmounts,
                            onApproveDraft = onApproveDraft,
                            onEditDraft = onEditDraft,
                            onDismissDraft = onDismissDraft,
                            onDismissAll = onDismissAllDrafts,
                            onMergeTransferPair = onMergeTransferPair,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (pendingDrafts.isNotEmpty()) 0.dp else clearViewportHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!state.hasAnyTransaction) {
                            EmptyLedgerStateCard(
                                onBoundsChanged = { emptyCtaBounds.rect = it },
                                onAddClick = { onAddFirstTransaction(emptyCtaBounds.rect) },
                            )
                        } else {
                            FilteredEmptyStateCard(
                                searchQuery = criteria.searchQuery,
                                onResetFilters = { viewModel.resetAllFilters() },
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 6.dp,
                    bottom = 160.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (pendingDrafts.isNotEmpty()) {
                    item(key = "detected_draft_queue") {
                        DetectedDraftQueueCard(
                            pendingDrafts = pendingDrafts,
                            transferPairs = transferPairs,
                            wallets = state.wallets,
                            hideAmounts = hideAmounts,
                            onApproveDraft = onApproveDraft,
                            onEditDraft = onEditDraft,
                            onDismissDraft = onDismissDraft,
                            onDismissAll = onDismissAllDrafts,
                            onMergeTransferPair = onMergeTransferPair,
                        )
                    }
                }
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
                        modifier = Modifier.animateItem(
                            fadeInSpec = MotionSpecs.gentleSpring(),
                            fadeOutSpec = MotionSpecs.gentleSpring(),
                            placementSpec = MotionSpecs.PlacementSpring,
                        ),
                    )
                }
                item(key = "nav_spacer") {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@Composable
private fun GroupedFilterChip(
    label: String,
    selected: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderStroke = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = RoundedCornerShape(100.dp),
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .heightIn(min = 44.dp)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .clip(RoundedCornerShape(100.dp))
            .tactilePress(withHaptic = true, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyLedgerStateCard(
    onBoundsChanged: (Rect) -> Unit,
    onAddClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(MaterialShapes.SoftBurst.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = tr("Belum ada transaksi", "No transactions yet"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Catat pemasukan atau pengeluaran pertamamu untuk melihat riwayat harian di sini.",
                    "Log your first income or expense to see your daily ledger here.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = tr("Tambah Transaksi", "Add Transaction"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilteredEmptyStateCard(
    searchQuery: String,
    onResetFilters: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialShapes.Cookie6Sided.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterListOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tr("Tidak ada transaksi yang cocok", "No matching transactions"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (searchQuery.isNotBlank()) {
                    tr(
                        "Tidak ada hasil untuk \"$searchQuery\" dengan filter aktif saat ini.",
                        "No results for \"$searchQuery\" with the active filters.",
                    )
                } else {
                    tr(
                        "Coba ubah atau reset filter agar transaksi lainnya kembali tampil.",
                        "Try adjusting or resetting filters to show other transactions.",
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(
                onClick = onResetFilters,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = tr("Reset Filter", "Reset Filters"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

