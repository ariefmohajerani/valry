package com.valry.app.ui.home

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.PrivacyEyeToggleButton
import com.valry.app.core.designsystem.component.UserProfileAvatar
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.shortFocusLabel
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.core.util.GreetingHelper
import com.valry.app.domain.ai.SmartInsightEngine
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.TransactionType
import com.valry.app.ui.analytics.components.CategoryBreakdownCard
import com.valry.app.ui.analytics.components.SpendingTrendChart
import com.valry.app.ui.home.components.CashflowSummaryHeader
import com.valry.app.ui.home.components.PinnedCashflowStickyHeader
import com.valry.app.ui.home.components.SmartInsightAndGeminiCard
import com.valry.app.ui.home.components.computeCashflowHeaderCollapseProgress
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    displayName: String,
    photoUrl: String,
    hideWalletBalance: Boolean,
    onToggleHideBalance: (Boolean) -> Unit,
    onProfileClick: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenTransactionsByCategory: (Long, TransactionType) -> Unit,
    onAddFirstTransaction: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
    showLoadSampleData: Boolean = false,
    onOpenTransactionsByType: (TransactionType) -> Unit = {},
    onOpenDeepAnalysis: (Rect?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val valryColors = ValryThemeTokens.colors
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val listState = rememberLazyListState()
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 148.dp
    val chartAccentColor = when (state.focusMode) {
        AnalyticsFocusMode.EXPENSE -> MaterialTheme.colorScheme.primary
        AnalyticsFocusMode.INCOME -> valryColors.positive
        AnalyticsFocusMode.TOTAL -> MaterialTheme.colorScheme.primary
    }
    val localizedPeriodLabel = when (state.period) {
        AnalyticsPeriod.TODAY -> tr("Hari Ini", "Today")
        AnalyticsPeriod.SEVEN_DAYS -> tr("7 Hari Terakhir", "Last 7 Days")
        AnalyticsPeriod.MONTH -> DateRangeHelper.formatMonthYear(state.anchorMonth, lang)
        AnalyticsPeriod.THREE_MONTHS -> tr("3 Bulan Terakhir", "Last 3 Months")
    }

    val summaryItemIndex = 2
    val rawCollapseProgress by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val summaryItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == "cashflow_summary" }
            computeCashflowHeaderCollapseProgress(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                summaryItemIndex = summaryItemIndex,
                summaryItemOffsetPx = summaryItem?.offset,
                summaryItemSizePx = summaryItem?.size,
            )
        }
    }
    val animatedCollapseProgress by animateFloatAsState(
        targetValue = rawCollapseProgress,
        animationSpec = MotionSpecs.SnappySpring,
        label = "home_cashflow_collapse_progress",
    )
    val collapseProgress = if (animationsEnabled) animatedCollapseProgress else rawCollapseProgress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomNavReserve,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header_greeting") {
                HomeGreetingCard(
                    displayName = displayName,
                    photoUrl = photoUrl,
                    hideBalance = hideWalletBalance,
                    todayExpense = state.todaySummaryExpense,
                    isTodayActive = state.period == AnalyticsPeriod.TODAY,
                    onToggleHideBalance = { onToggleHideBalance(!hideWalletBalance) },
                    onProfileClick = onProfileClick,
                    onTodayChipClick = {
                        viewModel.selectPeriod(
                            if (state.period == AnalyticsPeriod.TODAY) {
                                AnalyticsPeriod.MONTH
                            } else {
                                AnalyticsPeriod.TODAY
                            },
                        )
                    },
                    onLogTodayClick = onAddFirstTransaction,
                )
            }

            item(key = "period_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveSegmentedControl(
                        items = AnalyticsPeriod.entries,
                        selectedItem = state.period,
                        onItemSelected = viewModel::selectPeriod,
                        label = { it.localizedLabel(lang) },
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalPaddingDp = 4,
                    )

                    AnimatedVisibility(
                        visible = state.period == AnalyticsPeriod.MONTH,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        HomeMonthSwitcher(
                            selectedMonth = state.anchorMonth,
                            canAdvanceMonth = state.canAdvanceMonth,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                        )
                    }
                }
            }

            item(key = "cashflow_summary") {
                CashflowSummaryHeader(
                    summary = state.summary,
                    monthLabel = localizedPeriodLabel,
                    hideAmounts = hideWalletBalance,
                    isTodayPeriod = state.period == AnalyticsPeriod.TODAY,
                    todayGuardrail = state.todayGuardrail,
                    modifier = Modifier.graphicsLayer {
                        val p = collapseProgress
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        scaleX = lerp(1f, 0.92f, p)
                        scaleY = lerp(1f, 0.90f, p)
                        alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                        translationY = -p * 14.dp.toPx()
                    },
                )
            }

            item(key = "wallet_balance_strip") {
                WalletOverviewBanner(
                    totalBalance = state.totalWalletBalance,
                    hideBalance = hideWalletBalance,
                    onClick = onOpenWallets,
                )
            }

            if (state.isLoading) {
                item(key = "home_loading") {
                    HomeLoadingCard()
                }
            } else if (!state.hasAnyTransactionsInLedger) {
                item(key = "home_empty_onboarding") {
                    HomeEmptyOnboardingCard(
                        showLoadSampleData = showLoadSampleData,
                        onAddClick = onAddFirstTransaction,
                        onLoadSampleData = viewModel::loadSampleData,
                    )
                }
            } else {
                item(key = "smart_insight_gemini") {
                    val todayLabel = DateRangeHelper.formatFullDate(
                        epochDay = LocalDate.now().toEpochDay(),
                        language = lang,
                    )
                    val presentationSnapshot = remember(
                        state.advisorSnapshot,
                        displayName,
                        lang,
                        localizedPeriodLabel,
                        todayLabel,
                    ) {
                        state.advisorSnapshot.withPresentation(
                            displayName = displayName,
                            language = lang,
                            localizedPeriodLabel = localizedPeriodLabel,
                            todayDateLabel = todayLabel,
                        )
                    }
                    val smartInsights = remember(presentationSnapshot, hideWalletBalance) {
                        SmartInsightEngine.generateInsights(
                            snapshot = presentationSnapshot,
                            hideAmounts = hideWalletBalance,
                        )
                    }
                    SmartInsightAndGeminiCard(
                        insights = smartInsights,
                        hideAmounts = hideWalletBalance,
                        onOpenDeepAnalysis = onOpenDeepAnalysis,
                    )
                }

                item(key = "analytics_section_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = tr("Analitik Arus Kas", "Cashflow Analytics"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (state.focusMode == AnalyticsFocusMode.TOTAL) {
                                    tr("Pemasukan dikurangi pengeluaran & tren", "Income vs expenses trend and net flow")
                                } else if (state.period == AnalyticsPeriod.TODAY) {
                                    tr("Aktivitas hari ini dan proporsi kategori", "Today's activity and category share")
                                } else {
                                    tr("Tren harian dan proporsi kategori", "Daily trend and category share")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        ExpressiveSegmentedControl(
                            items = AnalyticsFocusMode.entries,
                            selectedItem = state.focusMode,
                            onItemSelected = viewModel::selectFocusMode,
                            label = { mode -> mode.localizedLabel(lang) },
                            modifier = Modifier.fillMaxWidth(),
                            horizontalPaddingDp = 8,
                        )
                    }
                }

                item(key = "spending_trend_chart") {
                    SpendingTrendChart(
                        points = state.analytics.dailySeries,
                        dailyAverage = state.analytics.dailyAverageFocused,
                        peakDay = state.analytics.peakDay,
                        focusType = state.focusType,
                        accentColor = chartAccentColor,
                        hideAmounts = hideWalletBalance,
                        focusMode = state.focusMode,
                        isIntraday = state.period == AnalyticsPeriod.TODAY,
                    )
                }

                item(key = "category_breakdown") {
                    CategoryBreakdownCard(
                        slices = state.analytics.categorySlices,
                        totalAmount = state.analytics.focusedTotal,
                        focusType = state.focusType,
                        selectedCategoryId = state.selectedCategoryId,
                        onSelectCategory = viewModel::toggleCategorySelection,
                        hideAmounts = hideWalletBalance,
                        focusMode = state.focusMode,
                        totalIncomeAmount = state.summary.totalIncome,
                        totalExpenseAmount = state.summary.totalExpense,
                        selectedTotalSliceType = state.selectedTotalSliceType,
                        onSelectTotalSlice = viewModel::toggleTotalSliceSelection,
                    )
                }

                val selectedSlice = state.analytics.categorySlices
                    .firstOrNull { it.category.id == state.selectedCategoryId }
                if (state.focusMode != AnalyticsFocusMode.TOTAL && selectedSlice != null) {
                    item(key = "open_category_transactions") {
                        FilledTonalButton(
                            onClick = {
                                onOpenTransactionsByCategory(selectedSlice.category.id, state.focusType)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            val catName = selectedSlice.category.localizedName(lang)
                            Text(
                                text = tr(
                                    "Lihat Riwayat $catName (${selectedSlice.transactionCount})",
                                    "View $catName History (${selectedSlice.transactionCount})",
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                } else if (state.focusMode == AnalyticsFocusMode.TOTAL && state.selectedTotalSliceType != null) {
                    val selectedType = state.selectedTotalSliceType!!
                    item(key = "open_total_type_transactions") {
                        FilledTonalButton(
                            onClick = {
                                onOpenTransactionsByType(selectedType)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            val typeName = selectedType.localizedLabel(lang)
                            Text(
                                text = tr(
                                    "Lihat Riwayat $typeName",
                                    "View $typeName History",
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        if (collapseProgress > 0.02f) {
            PinnedCashflowStickyHeader(
                summary = state.summary,
                hideAmounts = hideWalletBalance,
                onToggleHideAmounts = { onToggleHideBalance(!hideWalletBalance) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .graphicsLayer {
                        val reveal = ((collapseProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        alpha = reveal
                        translationY = (1f - reveal) * (-20.dp.toPx())
                        scaleX = lerp(0.95f, 1f, reveal)
                        scaleY = lerp(0.95f, 1f, reveal)
                    },
            )
        }
    }
}

@Composable
private fun HomeGreetingCard(
    displayName: String,
    photoUrl: String,
    hideBalance: Boolean,
    todayExpense: Long,
    isTodayActive: Boolean,
    onToggleHideBalance: () -> Unit,
    onProfileClick: () -> Unit,
    onTodayChipClick: () -> Unit,
    onLogTodayClick: (Rect?) -> Unit,
) {
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric
    val todayDate = remember { LocalDate.now() }
    val currentHour = remember { LocalTime.now().hour }
    val timeGreeting = remember(currentHour, lang) {
        GreetingHelper.greetingForHour(hour = currentHour, language = lang)
    }
    val formattedDate = remember(todayDate, lang) {
        DateRangeHelper.formatFullDayAndDate(date = todayDate, language = lang)
    }
    val resolvedName = remember(displayName, lang) {
        displayName.trim().ifEmpty {
            if (lang == com.valry.app.core.i18n.ValryLanguage.ENGLISH) "Valry Friend" else "Teman Valry"
        }
    }
    val logButtonBounds = remember { BoundsHolder() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val profileDesc = tr("Tab Me dan Profil", "Tab Me and Profile")
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .tactilePress(withHaptic = true, onClick = onProfileClick)
                            .semantics {
                                role = Role.Button
                                contentDescription = profileDesc
                            },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        UserProfileAvatar(
                            photoUrl = photoUrl,
                            displayName = resolvedName,
                            size = 52.dp,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$timeGreeting,",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                PrivacyEyeToggleButton(
                    isHidden = hideBalance,
                    onToggle = onToggleHideBalance,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Text(
                text = resolvedName,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .tactilePress(withHaptic = true, onClick = onTodayChipClick)
                        .semantics { role = Role.Button },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isTodayActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isTodayActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    ),
                            )
                            Text(
                                text = tr("Hari ini", "Today"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (isTodayActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                            if (todayExpense > 0L) {
                                PrivacyAnimatedText(
                                    visibleText = CurrencyFormatter.formatRupiah(todayExpense),
                                    hiddenText = "Rp ••••••",
                                    isHidden = hideBalance,
                                    style = numericType.labelMetric,
                                    color = if (isTodayActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            } else {
                                Text(
                                    text = tr("Belum ada keluar", "No spend yet"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isTodayActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = if (isTodayActive) tr("Aktif", "Active") else tr("Lihat", "View"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isTodayActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .onGloballyPositioned { coords ->
                            logButtonBounds.rect = coords.boundsInRoot()
                        }
                        .tactilePress(withHaptic = true) {
                            onLogTodayClick(logButtonBounds.rect)
                        }
                        .semantics { role = Role.Button },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tr("Catat", "Log"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletOverviewBanner(
    totalBalance: Long,
    hideBalance: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = tr("Total Saldo Dompet", "Total Wallet Balance"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PrivacyAnimatedText(
                        visibleText = CurrencyFormatter.formatRupiah(totalBalance),
                        hiddenText = "Rp ••••••",
                        isHidden = hideBalance,
                        style = ValryThemeTokens.numeric.titleMetric,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = tr("Buka Dompet", "Open Wallets"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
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
    val lang = ValryThemeTokens.language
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
                    contentDescription = tr("Bulan sebelumnya", "Previous month"),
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
                    text = DateRangeHelper.formatMonthYear(month, lang),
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
                    contentDescription = tr("Bulan berikutnya", "Next month"),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeLoadingCard() {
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
                text = tr("Memuat ringkasan dan analitik...", "Loading summary and analytics..."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeEmptyOnboardingCard(
    showLoadSampleData: Boolean,
    onAddClick: (Rect?) -> Unit,
    onLoadSampleData: () -> Unit,
) {
    Surface(
        modifier = Modifier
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

            Text(
                text = tr("Mulai catat arus kasmu", "Start logging your cashflow"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Grafik tren dan proporsi kategori akan muncul otomatis begitu transaksi dicatat.",
                    "Trend charts and category shares appear automatically as you log entries.",
                ),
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
                    text = tr("Catat Transaksi Pertama", "Log First Transaction"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (showLoadSampleData) {
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier.heightIn(min = 44.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = tr("Muat Contoh Data", "Load Sample Data"),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
