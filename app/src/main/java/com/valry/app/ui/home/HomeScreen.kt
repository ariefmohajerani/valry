package com.valry.app.ui.home

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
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
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.core.util.GreetingHelper
import com.valry.app.domain.ai.SmartInsightEngine
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.TransferPairCandidate
import com.valry.app.ui.analytics.components.CategoryBreakdownCard
import com.valry.app.ui.analytics.components.SpendingTrendChart
import com.valry.app.ui.home.components.CashflowSummaryHeader
import com.valry.app.ui.home.components.PinnedCashflowStickyHeader
import com.valry.app.ui.home.components.SmartInsightAndGeminiCard
import com.valry.app.ui.home.components.computeCashflowHeaderCollapseProgress
import com.valry.app.ui.notifcapture.DetectedDraftQueueCard
import java.time.LocalDate
import java.time.LocalTime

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
    pendingDrafts: List<DetectedTransactionDraft> = emptyList(),
    transferPairs: List<TransferPairCandidate> = emptyList(),
    draftWallets: List<Wallet> = emptyList(),
    onApproveDraft: (DetectedTransactionDraft) -> Unit = {},
    onEditDraft: (DetectedTransactionDraft) -> Unit = {},
    onDismissDraft: (Long) -> Unit = {},
    onDismissAllDrafts: () -> Unit = {},
    onMergeTransferPair: (TransferPairCandidate) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analyticsTab by viewModel.analyticsTab.collectAsStateWithLifecycle()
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

    val summaryItemIndex = 1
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header_greeting") {
                HomeGreetingHeader(
                    displayName = displayName,
                    photoUrl = photoUrl,
                    totalWalletBalance = state.totalWalletBalance,
                    hideBalance = hideWalletBalance,
                    onToggleHideBalance = { onToggleHideBalance(!hideWalletBalance) },
                    onProfileClick = onProfileClick,
                    onOpenWallets = onOpenWallets,
                )
            }

            item(key = "cashflow_summary") {
                CashflowSummaryHeader(
                    summary = state.summary,
                    monthLabel = localizedPeriodLabel,
                    hideAmounts = hideWalletBalance,
                    isTodayPeriod = state.period == AnalyticsPeriod.TODAY,
                    todayGuardrail = state.todayGuardrail,
                    selectedPeriod = state.period,
                    onSelectPeriod = viewModel::selectPeriod,
                    selectedMonth = state.anchorMonth,
                    canAdvanceMonth = state.canAdvanceMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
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

            if (pendingDrafts.isNotEmpty()) {
                item(key = "detected_draft_queue") {
                    DetectedDraftQueueCard(
                        pendingDrafts = pendingDrafts,
                        transferPairs = transferPairs,
                        wallets = draftWallets,
                        hideAmounts = hideWalletBalance,
                        onApproveDraft = onApproveDraft,
                        onEditDraft = onEditDraft,
                        onDismissDraft = onDismissDraft,
                        onDismissAll = onDismissAllDrafts,
                        onMergeTransferPair = onMergeTransferPair,
                    )
                }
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

                item(key = "unified_analytics") {
                    UnifiedAnalyticsCard(
                        state = state,
                        analyticsTab = analyticsTab,
                        chartAccentColor = chartAccentColor,
                        hideAmounts = hideWalletBalance,
                        onSelectAnalyticsTab = viewModel::selectAnalyticsTab,
                        onSelectFocusMode = viewModel::selectFocusMode,
                        onToggleCategorySelection = viewModel::toggleCategorySelection,
                        onToggleTotalSliceSelection = viewModel::toggleTotalSliceSelection,
                        onOpenTransactionsByCategory = onOpenTransactionsByCategory,
                        onOpenTransactionsByType = onOpenTransactionsByType,
                    )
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
private fun HomeGreetingHeader(
    displayName: String,
    photoUrl: String,
    totalWalletBalance: Long,
    hideBalance: Boolean,
    onToggleHideBalance: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenWallets: () -> Unit,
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
            if (lang == ValryLanguage.ENGLISH) "Valry Friend" else "Teman Valry"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        .size(48.dp)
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
                        size = 48.dp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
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

        val walletsDesc = tr("Buka Dompet", "Open Wallets")
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onOpenWallets)
                .semantics {
                    role = Role.Button
                    contentDescription = walletsDesc
                },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = tr("Total Saldo Dompet", "Total Wallet Balance"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PrivacyAnimatedText(
                        visibleText = CurrencyFormatter.formatRupiah(totalWalletBalance),
                        hiddenText = "Rp ••••••",
                        isHidden = hideBalance,
                        style = numericType.bodyMetric.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedAnalyticsCard(
    state: HomeUiState,
    analyticsTab: HomeAnalyticsTab,
    chartAccentColor: Color,
    hideAmounts: Boolean,
    onSelectAnalyticsTab: (HomeAnalyticsTab) -> Unit,
    onSelectFocusMode: (AnalyticsFocusMode) -> Unit,
    onToggleCategorySelection: (Long?) -> Unit,
    onToggleTotalSliceSelection: (TransactionType?) -> Unit,
    onOpenTransactionsByCategory: (Long, TransactionType) -> Unit,
    onOpenTransactionsByType: (TransactionType) -> Unit,
) {
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Analitik", "Analytics"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.width(10.dp))

                val trendTabLabel = tr("Tren", "Trend")
                val categoryTabLabel = tr("Kategori", "Category")
                ExpressiveSegmentedControl(
                    items = HomeAnalyticsTab.entries,
                    selectedItem = analyticsTab,
                    onItemSelected = onSelectAnalyticsTab,
                    label = { tab ->
                        when (tab) {
                            HomeAnalyticsTab.TREND -> trendTabLabel
                            HomeAnalyticsTab.CATEGORY -> categoryTabLabel
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.width(184.dp),
                    horizontalPaddingDp = 6,
                )
            }

            ExpressiveSegmentedControl(
                items = AnalyticsFocusMode.entries,
                selectedItem = state.focusMode,
                onItemSelected = onSelectFocusMode,
                label = { mode -> mode.localizedLabel(lang) },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
                horizontalPaddingDp = 8,
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
            )

            AnimatedContent(
                targetState = analyticsTab,
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val direction = if (targetState == HomeAnalyticsTab.CATEGORY) 1 else -1
                        (slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (it * 0.28f * direction).toInt() } +
                            fadeIn(MotionSpecs.TabEffectsSpring))
                            .togetherWith(
                                slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (-it * 0.28f * direction).toInt() } +
                                    fadeOut(MotionSpecs.TabEffectsSpring),
                            )
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "home_analytics_tab_switch",
            ) { tab ->
                when (tab) {
                    HomeAnalyticsTab.TREND -> {
                        SpendingTrendChart(
                            points = state.analytics.dailySeries,
                            dailyAverage = state.analytics.dailyAverageFocused,
                            peakDay = state.analytics.peakDay,
                            focusType = state.focusType,
                            accentColor = chartAccentColor,
                            hideAmounts = hideAmounts,
                            focusMode = state.focusMode,
                            isIntraday = state.period == AnalyticsPeriod.TODAY,
                            embedded = true,
                        )
                    }
                    HomeAnalyticsTab.CATEGORY -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CategoryBreakdownCard(
                                slices = state.analytics.categorySlices,
                                totalAmount = state.analytics.focusedTotal,
                                focusType = state.focusType,
                                selectedCategoryId = state.selectedCategoryId,
                                onSelectCategory = onToggleCategorySelection,
                                hideAmounts = hideAmounts,
                                focusMode = state.focusMode,
                                totalIncomeAmount = state.summary.totalIncome,
                                totalExpenseAmount = state.summary.totalExpense,
                                selectedTotalSliceType = state.selectedTotalSliceType,
                                onSelectTotalSlice = onToggleTotalSliceSelection,
                                embedded = true,
                            )

                            val selectedSlice = state.analytics.categorySlices
                                .firstOrNull { it.category.id == state.selectedCategoryId }
                            if (state.focusMode != AnalyticsFocusMode.TOTAL && selectedSlice != null) {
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
                            } else if (state.focusMode == AnalyticsFocusMode.TOTAL && state.selectedTotalSliceType != null) {
                                val selectedType = state.selectedTotalSliceType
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
