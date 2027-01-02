package com.valry.app.ui.planning

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.AnimatedHeroAmount
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.PrivacyEyeToggleButton
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.BillRecurrence
import com.valry.app.domain.model.CategoryBudget
import com.valry.app.domain.model.PlannedBill
import com.valry.app.domain.model.PlanningSection
import com.valry.app.domain.model.SavingGoal
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlanningScreen(
    viewModel: PlanningViewModel,
    onEditBudget: (categoryId: Long?, initialAmount: Long, existingBudgetId: Long?, originBounds: Rect?) -> Unit,
    onEditBill: (PlannedBill, Rect?) -> Unit,
    onEditGoal: (SavingGoal, Rect?) -> Unit,
    onDepositGoal: (SavingGoal, Rect?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    hideWalletBalance: Boolean = false,
    onToggleHideBalance: (Boolean) -> Unit = {},
    onOpenSplitBill: (Rect?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val isEnglish = lang == ValryLanguage.ENGLISH
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val splitBillBounds = remember { BoundsHolder() }
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 148.dp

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
        item(key = "planning_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Perencanaan", "Planning"),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onOpenSplitBill(splitBillBounds.rect) },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { splitBillBounds.rect = it.boundsInRoot() },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Patungan", "Split Bill"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    PrivacyEyeToggleButton(
                        isHidden = hideWalletBalance,
                        onToggle = { onToggleHideBalance(!hideWalletBalance) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        item(key = "planning_month_pill") {
            PlanningMonthCapsule(
                selectedMonth = state.selectedMonth,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
            )
        }

        item(key = "planning_section_tabs") {
            PlanningSectionRow(
                selectedSection = state.selectedSection,
                onSelectSection = viewModel::selectSection,
            )
        }

        if (state.isLoading) {
            item(key = "planning_loading") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr("Memuat perencanaan...", "Loading planning..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item(key = "planning_section_content") {
                AnimatedContent(
                    targetState = state.selectedSection,
                    transitionSpec = {
                        if (!animationsEnabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (it * 0.28f * direction).toInt() } +
                                fadeIn(MotionSpecs.TabEffectsSpring))
                                .togetherWith(
                                    slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (-it * 0.28f * direction).toInt() } +
                                        fadeOut(MotionSpecs.TabEffectsSpring),
                                )
                                .using(SizeTransform(clip = false))
                        }
                    },
                    label = "planning_section_transition",
                ) { section ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (section) {
                            PlanningSection.BUDGET -> {
                                BudgetSummaryHeroCard(
                                    overview = state.budgetOverview,
                                    hideAmounts = hideWalletBalance,
                                    animationsEnabled = animationsEnabled,
                                    onEditOverall = { bounds ->
                                        onEditBudget(
                                            null,
                                            state.budgetOverview.overallLimitAmount ?: 0L,
                                            state.budgetOverview.overallLimitId,
                                            bounds,
                                        )
                                    },
                                )

                                if (state.budgetOverview.categoryBudgets.isEmpty()) {
                                    PlanningEmptyCard(
                                        title = tr("Belum ada anggaran kategori", "No category budgets yet"),
                                        subtitle = tr(
                                            "Ketuk Atur Anggaran di bawah untuk menentukan batas belanja bulanan atau per kategori.",
                                            "Tap Set Budget below to set monthly total or per-category spending limits.",
                                        ),
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        state.budgetOverview.categoryBudgets.forEachIndexed { index, budget ->
                                            key("budget_${budget.id}") {
                                                val shape = groupedItemShape(
                                                    index = index,
                                                    count = state.budgetOverview.categoryBudgets.size,
                                                    outerRadius = 24.dp,
                                                    innerRadius = 6.dp,
                                                )
                                                val rowBounds = remember { BoundsHolder() }
                                                CategoryBudgetCard(
                                                    item = budget,
                                                    shape = shape,
                                                    hideAmounts = hideWalletBalance,
                                                    animationsEnabled = animationsEnabled,
                                                    onClick = {
                                                        onEditBudget(
                                                            budget.category?.id,
                                                            budget.limitAmount,
                                                            budget.id,
                                                            rowBounds.rect,
                                                        )
                                                    },
                                                    modifier = Modifier.onGloballyPositioned { rowBounds.rect = it.boundsInRoot() },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            PlanningSection.BILLS -> {
                                BillsSummaryCard(
                                    bills = state.bills,
                                    hideAmounts = hideWalletBalance,
                                )

                                if (state.bills.isEmpty()) {
                                    val monthText = DateRangeHelper.formatMonthYear(state.selectedMonth, lang)
                                    PlanningEmptyCard(
                                        title = tr("Belum ada jadwal tagihan", "No scheduled bills yet"),
                                        subtitle = tr(
                                            "Catat tagihan rutin bulan $monthText seperti listrik, internet, atau cicilan.",
                                            "Track recurring bills for $monthText such as electricity, internet, or installments.",
                                        ),
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        state.bills.forEachIndexed { index, bill ->
                                            key("bill_${bill.id}") {
                                                val shape = groupedItemShape(
                                                    index = index,
                                                    count = state.bills.size,
                                                    outerRadius = 24.dp,
                                                    innerRadius = 6.dp,
                                                )
                                                val rowBounds = remember { BoundsHolder() }
                                                PlannedBillRowCard(
                                                    bill = bill,
                                                    shape = shape,
                                                    hideAmounts = hideWalletBalance,
                                                    onClick = { onEditBill(bill, rowBounds.rect) },
                                                    onTogglePaid = {
                                                        viewModel.toggleBillPaid(
                                                            bill = bill,
                                                            walletId = state.wallets.firstOrNull()?.id,
                                                            isEnglish = isEnglish,
                                                            onMessage = onShowMessage,
                                                        )
                                                    },
                                                    onDelete = {
                                                        viewModel.deleteBill(bill.id)
                                                        onShowMessage(
                                                            lang.pick(
                                                                "Tagihan \"${bill.title}\" dihapus",
                                                                "Bill \"${bill.title}\" deleted",
                                                            ),
                                                        )
                                                    },
                                                    modifier = Modifier.onGloballyPositioned { rowBounds.rect = it.boundsInRoot() },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            PlanningSection.GOALS -> {
                                GoalsSummaryCard(
                                    goals = state.savingGoals,
                                    hideAmounts = hideWalletBalance,
                                )

                                if (state.savingGoals.isEmpty()) {
                                    PlanningEmptyCard(
                                        title = tr("Belum ada tujuan tabungan", "No saving goals yet"),
                                        subtitle = tr(
                                            "Buat target dana darurat, perangkat kerja, atau liburan untuk melacak progres tabunganmu.",
                                            "Create targets for emergency funds, work gear, or travel to track your savings progress.",
                                        ),
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        state.savingGoals.forEachIndexed { index, goal ->
                                            key("goal_${goal.id}") {
                                                val shape = groupedItemShape(
                                                    index = index,
                                                    count = state.savingGoals.size,
                                                    outerRadius = 24.dp,
                                                    innerRadius = 6.dp,
                                                )
                                                val rowBounds = remember { BoundsHolder() }
                                                val depositBounds = remember { BoundsHolder() }
                                                SavingGoalCard(
                                                    goal = goal,
                                                    shape = shape,
                                                    hideAmounts = hideWalletBalance,
                                                    animationsEnabled = animationsEnabled,
                                                    onClick = { onEditGoal(goal, rowBounds.rect) },
                                                    onAddFundClick = { onDepositGoal(goal, depositBounds.rect) },
                                                    onDepositBoundsChanged = { depositBounds.rect = it },
                                                    modifier = Modifier.onGloballyPositioned { rowBounds.rect = it.boundsInRoot() },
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
        }
    }
}

@Composable
private fun PlanningMonthCapsule(
    selectedMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .tactilePress(withHaptic = true, onClick = onPreviousMonth)
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = tr("Bulan sebelumnya", "Previous month"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                label = "planning_month_label",
            ) { month ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = DateRangeHelper.formatMonthYear(month, lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .tactilePress(withHaptic = true, onClick = onNextMonth)
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = tr("Bulan berikutnya", "Next month"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanningSectionRow(
    selectedSection: PlanningSection,
    onSelectSection: (PlanningSection) -> Unit,
) {
    val lang = ValryThemeTokens.language
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlanningSection.entries.forEachIndexed { index, section ->
            val isSelected = section == selectedSection
            val icon = when (section) {
                PlanningSection.BUDGET -> Icons.Rounded.PieChart
                PlanningSection.BILLS -> Icons.AutoMirrored.Rounded.ReceiptLong
                PlanningSection.GOALS -> Icons.Rounded.Flag
            }
            val bg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = MotionSpecs.gentleSpring(),
                label = "planning_tab_bg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = MotionSpecs.gentleSpring(),
                label = "planning_tab_fg",
            )
            val shape = if (isSelected) {
                RoundedCornerShape(24.dp)
            } else {
                groupedItemShape(
                    index = index,
                    count = PlanningSection.entries.size,
                    outerRadius = 20.dp,
                    innerRadius = 10.dp,
                )
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .tactilePress(withHaptic = true, onClick = { onSelectSection(section) })
                    .semantics {
                        role = Role.Tab
                        selected = isSelected
                    },
                shape = shape,
                color = bg,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = section.localizedLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetSummaryHeroCard(
    overview: com.valry.app.domain.model.BudgetOverview,
    hideAmounts: Boolean,
    animationsEnabled: Boolean,
    onEditOverall: (Rect?) -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val ratio by animateFloatAsState(
        targetValue = if (animationsEnabled) overview.progress.coerceIn(0f, 1f) else overview.progress.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "budget_hero_ratio",
    )
    val isOver = overview.totalBudget > 0L && overview.remainingBudget < 0L
    val isWarning = overview.totalBudget > 0L && !isOver && overview.progress >= 0.8f
    val barColor = when {
        isOver -> valryColors.negative
        isWarning -> valryColors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val cardBounds = remember { BoundsHolder() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardBounds.rect = it.boundsInRoot() }
            .tactilePress(pressedScale = 0.99f, withHaptic = true, onClick = { onEditOverall(cardBounds.rect) }),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Ringkasan Anggaran", "Budget Overview"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (overview.totalBudget > 0L) {
                    val statusLabel = when {
                        isOver -> tr("Melebihi batas", "Over budget")
                        isWarning -> tr("Hampir penuh", "Nearly full")
                        else -> tr("Aman", "On track")
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = when {
                            isOver -> valryColors.negativeContainer
                            isWarning -> valryColors.warningContainer
                            else -> valryColors.positiveContainer
                        },
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isOver -> valryColors.negative
                                isWarning -> valryColors.warning
                                else -> valryColors.positive
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tr("Sisa Anggaran", "Remaining Budget"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                AnimatedHeroAmount(
                    amount = overview.remainingBudget,
                    formattedText = CurrencyFormatter.formatRupiah(overview.remainingBudget),
                    style = numericType.displayHero,
                    color = if (isOver) valryColors.negative else MaterialTheme.colorScheme.onSurface,
                    isHidden = hideAmounts,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(barColor),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PrivacyAnimatedText(
                    visibleText = tr(
                        "Digunakan: ${CurrencyFormatter.formatRupiah(overview.totalSpent)}",
                        "Spent: ${CurrencyFormatter.formatRupiah(overview.totalSpent)}",
                    ),
                    hiddenText = tr("Digunakan: Rp ••••••", "Spent: Rp ••••••"),
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PrivacyAnimatedText(
                    visibleText = "Total: ${CurrencyFormatter.formatRupiah(overview.totalBudget)}",
                    hiddenText = "Total: Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    item: CategoryBudget,
    shape: RoundedCornerShape,
    hideAmounts: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val category = item.category ?: return
    val colorToken = CategoryCatalog.colorFor(category.colorKey)
    val badgeShape = categoryExpressiveShape(category.iconKey)
    val ratio by animateFloatAsState(
        targetValue = if (animationsEnabled) item.progress.coerceIn(0f, 1f) else item.progress.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "cat_budget_ratio",
    )
    val isOver = item.spentAmount > item.limitAmount
    val isWarning = !isOver && item.progress >= 0.8f
    val progressColor = when {
        isOver -> valryColors.negative
        isWarning -> valryColors.warning
        else -> colorToken.accent(valryColors.isDark)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(badgeShape)
                        .background(colorToken.container(valryColors.isDark)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CategoryCatalog.iconFor(category.iconKey),
                        contentDescription = null,
                        tint = colorToken.accent(valryColors.isDark),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.localizedName(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PrivacyAnimatedText(
                        visibleText = if (isOver) {
                            tr(
                                "Melebihi ${CurrencyFormatter.formatRupiah(-item.remainingAmount)}",
                                "Over by ${CurrencyFormatter.formatRupiah(-item.remainingAmount)}",
                            )
                        } else {
                            tr(
                                "Tersisa ${CurrencyFormatter.formatRupiah(item.remainingAmount)}",
                                "Left ${CurrencyFormatter.formatRupiah(item.remainingAmount)}",
                            )
                        },
                        hiddenText = if (isOver) tr("Melebihi batas", "Over budget") else tr("Tersisa Rp ••••", "Left Rp ••••"),
                        isHidden = hideAmounts,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOver) valryColors.negative else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrivacyAnimatedText(
                    visibleText = "${(item.progress * 100f).roundToInt()}%",
                    hiddenText = "••%",
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = progressColor,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(progressColor),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(item.spentAmount),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                PrivacyAnimatedText(
                    visibleText = tr(
                        "Batas ${CurrencyFormatter.formatRupiah(item.limitAmount)}",
                        "Limit ${CurrencyFormatter.formatRupiah(item.limitAmount)}",
                    ),
                    hiddenText = tr("Batas Rp ••••••", "Limit Rp ••••••"),
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BillsSummaryCard(
    bills: List<PlannedBill>,
    hideAmounts: Boolean,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val unpaidTotal = bills.filter { !it.isPaid }.sumOf { it.amount }
    val paidTotal = bills.filter { it.isPaid }.sumOf { it.amount }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = tr("Belum Dibayar", "Unpaid"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(unpaidTotal),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.titleMetric,
                    color = if (unpaidTotal > 0L) valryColors.negative else MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = tr("Sudah Lunas", "Paid"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(paidTotal),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.titleMetric,
                    color = valryColors.positive,
                )
            }
        }
    }
}

@Composable
private fun PlannedBillRowCard(
    bill: PlannedBill,
    shape: RoundedCornerShape,
    hideAmounts: Boolean,
    onClick: () -> Unit,
    onTogglePaid: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val colorToken = CategoryCatalog.colorFor(bill.category.colorKey)
    val badgeShape = categoryExpressiveShape(bill.category.iconKey)
    val today = LocalDate.now().toEpochDay()
    val isOverdue = !bill.isPaid && bill.dueEpochDay < today

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(badgeShape)
                        .background(colorToken.container(valryColors.isDark)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CategoryCatalog.iconFor(bill.category.iconKey),
                        contentDescription = null,
                        tint = colorToken.accent(valryColors.isDark),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bill.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val dueText = tr(
                        "Jatuh tempo ${DateRangeHelper.formatFullDate(bill.dueEpochDay, lang)}",
                        "Due ${DateRangeHelper.formatFullDate(bill.dueEpochDay, lang)}",
                    )
                    Text(
                        text = if (isOverdue) {
                            tr("$dueText · Terlewat", "$dueText · Overdue")
                        } else {
                            dueText
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) valryColors.negative else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val showRecurrencePill = bill.recurrence != BillRecurrence.ONCE
                    val showReminderPill = !bill.isPaid && bill.reminderDaysBefore >= 0
                    if (showRecurrencePill || showReminderPill) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showRecurrencePill) {
                                val cycleLabel = when (bill.recurrence) {
                                    BillRecurrence.WEEKLY -> tr("Mingguan", "Weekly")
                                    BillRecurrence.MONTHLY -> tr("Bulanan", "Monthly")
                                    BillRecurrence.YEARLY -> tr("Tahunan", "Yearly")
                                    BillRecurrence.ONCE -> ""
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Repeat,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = cycleLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }
                            if (showReminderPill) {
                                val reminderLabel = when (bill.reminderDaysBefore) {
                                    0 -> tr("Hari-H", "Due day")
                                    else -> tr("H-${bill.reminderDaysBefore}", "${bill.reminderDaysBefore}d before")
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = reminderLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(bill.amount),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.bodyMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onTogglePaid,
                    modifier = Modifier.heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (bill.isPaid) valryColors.positive else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (bill.isPaid) tr("Lunas", "Paid") else tr("Tandai Lunas", "Mark Paid"),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = tr("Hapus tagihan ${bill.title}", "Delete bill ${bill.title}"),
                        tint = valryColors.negative,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalsSummaryCard(
    goals: List<SavingGoal>,
    hideAmounts: Boolean,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val savedTotal = goals.sumOf { it.currentAmount }
    val targetTotal = goals.sumOf { it.targetAmount }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = tr("Dana Terkumpul", "Saved"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(savedTotal),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.titleMetric,
                    color = valryColors.positive,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = tr("Total Target", "Target Total"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(targetTotal),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.titleMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun SavingGoalCard(
    goal: SavingGoal,
    shape: RoundedCornerShape,
    hideAmounts: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    onAddFundClick: () -> Unit,
    onDepositBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val colorToken = CategoryCatalog.colorFor(goal.colorKey)
    val badgeShape = categoryExpressiveShape(goal.iconKey)
    val animatedRatio by animateFloatAsState(
        targetValue = if (animationsEnabled) goal.progress else goal.progress,
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "goal_progress",
    )
    val isReached = goal.currentAmount >= goal.targetAmount && goal.targetAmount > 0L

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(badgeShape)
                        .background(colorToken.container(valryColors.isDark)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CategoryCatalog.iconFor(goal.iconKey),
                        contentDescription = null,
                        tint = colorToken.accent(valryColors.isDark),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PrivacyAnimatedText(
                        visibleText = if (isReached) {
                            tr("Target tercapai", "Goal reached")
                        } else {
                            tr(
                                "Kurang ${CurrencyFormatter.formatRupiah(goal.remainingAmount)}",
                                "${CurrencyFormatter.formatRupiah(goal.remainingAmount)} left",
                            )
                        },
                        hiddenText = if (isReached) tr("Target tercapai", "Goal reached") else tr("Kurang Rp ••••", "Rp •••• left"),
                        isHidden = hideAmounts,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isReached) valryColors.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrivacyAnimatedText(
                    visibleText = "${(goal.progress * 100f).roundToInt()}%",
                    hiddenText = "••%",
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = colorToken.accent(valryColors.isDark),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isReached) valryColors.positive else colorToken.accent(valryColors.isDark)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrivacyAnimatedText(
                    visibleText = "${CurrencyFormatter.formatRupiah(goal.currentAmount)} / ${CurrencyFormatter.formatRupiah(goal.targetAmount)}",
                    hiddenText = "Rp •••••• / Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.labelMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onAddFundClick,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .onGloballyPositioned { onDepositBoundsChanged(it.boundsInRoot()) },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("Tambah Dana", "Add Funds"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PlanningEmptyCard(
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
