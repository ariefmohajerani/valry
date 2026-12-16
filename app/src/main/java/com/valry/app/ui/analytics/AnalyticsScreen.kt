package com.valry.app.ui.analytics

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.AnimatedHeroAmount
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.analytics.components.CategoryBreakdownCard
import com.valry.app.ui.analytics.components.SpendingTrendChart

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    onEditTransaction: (Transaction, Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val accentColor = if (state.focusType == TransactionType.EXPENSE) {
        MaterialTheme.colorScheme.primary
    } else {
        valryColors.positive
    }

    val leftKpiShape = RoundedCornerShape(
        topStart = 26.dp,
        bottomStart = 26.dp,
        topEnd = 8.dp,
        bottomEnd = 8.dp,
    )
    val rightKpiShape = RoundedCornerShape(
        topStart = 8.dp,
        bottomStart = 8.dp,
        topEnd = 26.dp,
        bottomEnd = 26.dp,
    )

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
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "analytics_header") {
            Column(
                modifier = Modifier.padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Analitik",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pola dan proporsi arus kas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    ExpressiveSegmentedControl(
                        items = TransactionType.entries,
                        selectedItem = state.focusType,
                        onItemSelected = viewModel::selectFocusType,
                        label = { type -> if (type == TransactionType.EXPENSE) "Keluar" else "Masuk" },
                        modifier = Modifier.width(156.dp),
                        horizontalPaddingDp = 8,
                    )
                }

                ExpressiveSegmentedControl(
                    items = AnalyticsPeriod.entries,
                    selectedItem = state.period,
                    onItemSelected = viewModel::selectPeriod,
                    label = { it.label },
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.period == AnalyticsPeriod.MONTH) {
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
                                    .tactilePress(withHaptic = true, onClick = viewModel::previousMonth)
                                    .semantics { role = Role.Button },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
                            }

                            AnimatedContent(
                                targetState = state.anchorMonth,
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
                                label = "analytics_month_label",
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
                                    .tactilePress(
                                        enabled = state.canAdvanceMonth,
                                        withHaptic = true,
                                        onClick = viewModel::nextMonth,
                                    )
                                    .semantics { role = Role.Button },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Bulan berikutnya",
                                    tint = if (state.canAdvanceMonth) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item(key = "analytics_loading") {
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
                            text = "Memuat analitik arus kas...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item(key = "analytics_kpis") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    AnalyticsKpiCard(
                        label = if (state.focusType == TransactionType.EXPENSE) "Total Keluar" else "Total Masuk",
                        amount = state.analytics.focusedTotal,
                        value = CurrencyFormatter.formatRupiah(state.analytics.focusedTotal),
                        accentColor = accentColor,
                        shape = leftKpiShape,
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsKpiCard(
                        label = "Rata-rata / Hari",
                        amount = state.analytics.dailyAverageFocused,
                        value = CurrencyFormatter.formatRupiah(state.analytics.dailyAverageFocused),
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        shape = rightKpiShape,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "spending_trend_chart") {
                SpendingTrendChart(
                    points = state.analytics.dailySeries,
                    dailyAverage = state.analytics.dailyAverageFocused,
                    peakDay = state.analytics.peakDay,
                    focusType = state.focusType,
                    accentColor = accentColor,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }

            item(key = "category_breakdown") {
                CategoryBreakdownCard(
                    slices = state.analytics.categorySlices,
                    totalAmount = state.analytics.focusedTotal,
                    focusType = state.focusType,
                    selectedCategoryId = state.selectedCategoryId,
                    onSelectCategory = viewModel::toggleCategorySelection,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }

            if (state.selectedCategoryId != null && state.highlightedTransactions.isNotEmpty()) {
                val selectedName = state.analytics.categorySlices
                    .firstOrNull { it.category.id == state.selectedCategoryId }
                    ?.category
                    ?.name
                    .orEmpty()

                item(key = "filtered_section_header") {
                    Text(
                        text = "Transaksi · $selectedName (${state.highlightedTransactions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                }

                itemsIndexed(
                    items = state.highlightedTransactions,
                    key = { _, tx -> tx.id },
                ) { index, tx ->
                    val colorToken = CategoryCatalog.colorFor(tx.category.colorKey)
                    val itemShape = groupedItemShape(
                        index = index,
                        count = state.highlightedTransactions.size,
                        outerRadius = 22.dp,
                        innerRadius = 6.dp,
                    )
                    val badgeShape = categoryExpressiveShape(tx.category.iconKey)
                    var rowBounds by remember { mutableStateOf<Rect?>(null) }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { rowBounds = it.boundsInRoot() }
                            .animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = MotionSpecs.PlacementSpring,
                                fadeOutSpec = tween(180),
                            )
                            .tactilePress(onClick = { onEditTransaction(tx, rowBounds) }),
                        shape = itemShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(badgeShape)
                                    .background(colorToken.container(valryColors.isDark)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = CategoryCatalog.iconFor(tx.category.iconKey),
                                    contentDescription = null,
                                    tint = colorToken.accent(valryColors.isDark),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.note.ifBlank { tx.category.name },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateRangeHelper.formatFullDate(tx.epochDay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatRupiah(tx.amount),
                                style = numericType.bodyMetric,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    amount: Long,
    value: String,
    accentColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedHeroAmount(
                amount = amount,
                formattedText = value,
                style = ValryThemeTokens.numeric.titleMetric,
                color = accentColor,
            )
        }
    }
}
