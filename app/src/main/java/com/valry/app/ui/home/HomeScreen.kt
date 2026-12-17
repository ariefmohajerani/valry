package com.valry.app.ui.home

import android.animation.ValueAnimator
import android.os.Build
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.home.components.CashflowSummaryHeader
import com.valry.app.ui.home.components.DailyTransactionSection
import java.time.YearMonth
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDynamicColorEnabled: Boolean,
    onToggleDynamicColor: () -> Unit,
    onAddFirstTransaction: (Rect?) -> Unit,
    onEditTransaction: (Transaction, Rect?) -> Unit,
    onTransactionDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val filterSlideAnim = remember { Animatable(0f) }
    val filterAlphaAnim = remember { Animatable(1f) }
    val currentFilterOrder = when (state.typeFilter) {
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header_bar") {
            HomeTopBar(
                isDynamicColorEnabled = isDynamicColorEnabled,
                onToggleDynamicColor = onToggleDynamicColor,
            )
        }

        item(key = "month_switcher") {
            HomeMonthSwitcher(
                selectedMonth = state.selectedMonth,
                canAdvanceMonth = state.canAdvanceMonth,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
            )
        }

        item(key = "cashflow_summary") {
            CashflowSummaryHeader(
                summary = state.summary,
                monthLabel = state.selectedMonthLabel,
            )
        }

        item(key = "filter_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChipsRow(
                    selectedFilter = state.typeFilter,
                    isSearchOpen = state.isSearchOpen,
                    onSelectFilter = viewModel::selectTypeFilter,
                    onToggleSearch = viewModel::toggleSearch,
                )

                AnimatedVisibility(
                    visible = state.isSearchOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cari transaksi") },
                        placeholder = {
                            Text("Catatan atau kategori...")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }

        if (state.isLoading) {
            item(key = "loading_state") {
                JournalLoadingState()
            }
        } else if (state.dailyGroups.isEmpty()) {
            item(key = "empty_state") {
                JournalEmptyState(
                    hasAnyTransactionsInMonth = state.hasAnyTransactionsInMonth,
                    onAddClick = onAddFirstTransaction,
                    onLoadSampleData = viewModel::loadSampleData,
                    onClearFilters = {
                        viewModel.selectTypeFilter(null)
                        if (state.isSearchOpen) viewModel.toggleSearch()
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun JournalLoadingState() {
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
                text = "Memuat jurnal transaksi...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeTopBar(
    isDynamicColorEnabled: Boolean,
    onToggleDynamicColor: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Valry",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Jurnal keuangan harian",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val containerColor by animateColorAsState(
                targetValue = if (isDynamicColorEnabled) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = MotionSpecs.gentleSpring(),
                label = "dynamic_palette_bg",
            )
            val iconColor by animateColorAsState(
                targetValue = if (isDynamicColorEnabled) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = MotionSpecs.gentleSpring(),
                label = "dynamic_palette_fg",
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(containerColor)
                    .tactilePress(withHaptic = true, onClick = onToggleDynamicColor)
                    .semantics {
                        role = Role.Switch
                        selected = isDynamicColorEnabled
                        contentDescription = if (isDynamicColorEnabled) {
                            "Matikan warna dinamis Material You"
                        } else {
                            "Aktifkan warna dinamis Material You"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeMonthSwitcher(
    selectedMonth: YearMonth,
    canAdvanceMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Bulan sebelumnya",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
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
                label = "home_month_label",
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
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: TransactionType?,
    isSearchOpen: Boolean,
    onSelectFilter: (TransactionType?) -> Unit,
    onToggleSearch: () -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animatedSearchCorner by animateDpAsState(
        targetValue = if (isSearchOpen) 22.dp else 14.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "search_toggle_corner",
    )
    val searchCorner = if (animationsEnabled) animatedSearchCorner else if (isSearchOpen) 22.dp else 14.dp
    val searchBg by animateColorAsState(
        targetValue = if (isSearchOpen) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "search_toggle_bg",
    )
    val searchTint by animateColorAsState(
        targetValue = if (isSearchOpen) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "search_toggle_fg",
    )
    val filterItems = remember {
        listOf<TransactionType?>(null, TransactionType.EXPENSE, TransactionType.INCOME)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveSegmentedControl(
            items = filterItems,
            selectedItem = selectedFilter,
            onItemSelected = onSelectFilter,
            label = { type ->
                when (type) {
                    null -> "Semua"
                    TransactionType.EXPENSE -> "Pengeluaran"
                    TransactionType.INCOME -> "Pemasukan"
                }
            },
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            horizontalPaddingDp = 6,
        )

        Surface(
            modifier = Modifier
                .size(44.dp)
                .tactilePress(withHaptic = true, onClick = onToggleSearch)
                .semantics { role = Role.Button },
            shape = RoundedCornerShape(searchCorner),
            color = searchBg,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isSearchOpen) "Tutup pencarian" else "Cari transaksi",
                    tint = searchTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun JournalEmptyState(
    hasAnyTransactionsInMonth: Boolean,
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

            if (hasAnyTransactionsInMonth) {
                Text(
                    text = "Tidak ada transaksi yang cocok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Coba ubah filter tipe atau kata kunci pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Reset Filter")
                }
            } else {
                Text(
                    text = "Mulai catat arus kasmu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Catat pengeluaran atau pemasukan pertamamu dalam hitungan detik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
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
