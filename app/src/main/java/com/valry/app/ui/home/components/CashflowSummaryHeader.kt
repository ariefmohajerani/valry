package com.valry.app.ui.home.components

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.AnimatedHeroAmount
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.PrivacyEyeToggleButton
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.ui.home.CashflowSummary
import com.valry.app.ui.home.SpendingBrakeLevel
import com.valry.app.ui.home.SpendingBrakeSource
import com.valry.app.ui.home.TodaySpendingGuardrail
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun CashflowSummaryHeader(
    summary: CashflowSummary,
    monthLabel: String,
    modifier: Modifier = Modifier,
    hideAmounts: Boolean = false,
    isTodayPeriod: Boolean = false,
    todayGuardrail: TodaySpendingGuardrail = TodaySpendingGuardrail(),
    selectedPeriod: AnalyticsPeriod = AnalyticsPeriod.MONTH,
    onSelectPeriod: (AnalyticsPeriod) -> Unit = {},
    selectedMonth: YearMonth = YearMonth.now(),
    canAdvanceMonth: Boolean = false,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val isNetPositive = summary.netBalance >= 0L
    val animatedRatio by animateFloatAsState(
        targetValue = summary.expenseRatio.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "expense_pace_ratio",
    )
    val animatedTodayRatio by animateFloatAsState(
        targetValue = todayGuardrail.progress.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "today_brake_ratio",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            ExpressiveSegmentedControl(
                items = AnalyticsPeriod.entries,
                selectedItem = selectedPeriod,
                onItemSelected = onSelectPeriod,
                label = { it.localizedLabel(lang) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
                horizontalPaddingDp = 4,
            )

            AnimatedVisibility(
                visible = selectedPeriod == AnalyticsPeriod.MONTH,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .tactilePress(withHaptic = true, onClick = onPreviousMonth)
                            .semantics { role = Role.Button },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = tr("Bulan sebelumnya", "Previous month"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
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
                        label = "summary_month_label",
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
                            .clip(RoundedCornerShape(14.dp))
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
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${tr("Pengeluaran", "Expenses")} · $monthLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isNetPositive) {
                        valryColors.positiveContainer
                    } else {
                        valryColors.negativeContainer
                    },
                ) {
                    val netWord = tr("Sisa", "Net")
                    PrivacyAnimatedText(
                        visibleText = "$netWord ${CurrencyFormatter.formatSignedNetRupiah(summary.netBalance)}",
                        hiddenText = "$netWord Rp ••••",
                        isHidden = hideAmounts,
                        style = numericType.labelMetric,
                        color = if (isNetPositive) valryColors.positive else valryColors.negative,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedHeroAmount(
                amount = summary.totalExpense,
                formattedText = CurrencyFormatter.formatRupiah(summary.totalExpense),
                style = numericType.displayHero,
                color = MaterialTheme.colorScheme.onSurface,
                isHidden = hideAmounts,
            )

            val hasGuardrail = isTodayPeriod &&
                (todayGuardrail.dailySafeLimit > 0L || todayGuardrail.level == SpendingBrakeLevel.OVER_LIMIT)

            if (hasGuardrail) {
                Spacer(modifier = Modifier.height(12.dp))
                val brakeColor = when (todayGuardrail.level) {
                    SpendingBrakeLevel.SAFE -> MaterialTheme.colorScheme.primary
                    SpendingBrakeLevel.CAUTION -> valryColors.warning
                    SpendingBrakeLevel.OVER_LIMIT -> valryColors.negative
                }
                val statusLabel = when (todayGuardrail.level) {
                    SpendingBrakeLevel.SAFE -> tr("Aman harian", "Within safe pace")
                    SpendingBrakeLevel.CAUTION -> tr("Dekati batas harian", "Near today's limit")
                    SpendingBrakeLevel.OVER_LIMIT -> tr("Lewat batas harian", "Over safe limit")
                }
                val sourceNote = if (todayGuardrail.source == SpendingBrakeSource.MONTHLY_BUDGET) {
                    tr("sisa anggaran", "from budget")
                } else {
                    tr("rata-rata 7h", "7d pace")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$statusLabel · $sourceNote",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (todayGuardrail.level == SpendingBrakeLevel.SAFE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            brakeColor
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    PrivacyAnimatedText(
                        visibleText = "${CurrencyFormatter.formatCompactRupiah(todayGuardrail.spentToday)} / ${CurrencyFormatter.formatCompactRupiah(todayGuardrail.dailySafeLimit)}",
                        hiddenText = "•••• / ••••",
                        isHidden = hideAmounts,
                        style = numericType.labelMetric,
                        color = if (todayGuardrail.level == SpendingBrakeLevel.SAFE) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            brakeColor
                        },
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedTodayRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100.dp))
                            .background(brakeColor),
                    )
                }
            } else if (summary.totalIncome > 0L || summary.totalExpense > 0L) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    val barColor = if (summary.expenseRatio > 1f) {
                        valryColors.negative
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100.dp))
                            .background(barColor),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FooterInlineMetric(
                    label = tr("Pemasukan", "Income"),
                    amount = summary.totalIncome,
                    formattedValue = CurrencyFormatter.formatRupiah(summary.totalIncome),
                    accentColor = valryColors.positive,
                    isHidden = hideAmounts,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.82f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                )

                if (isTodayPeriod) {
                    val (tileLabel, tileAmount, tileFormatted, tileColor) = when {
                        todayGuardrail.dailySafeLimit <= 0L && todayGuardrail.level != SpendingBrakeLevel.OVER_LIMIT -> {
                            Quad(
                                tr("Batas Aman", "Safe Limit"),
                                0L,
                                tr("Belum diatur", "Not set"),
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        todayGuardrail.remainingToday >= 0L -> {
                            val accent = if (todayGuardrail.level == SpendingBrakeLevel.CAUTION) {
                                valryColors.warning
                            } else {
                                valryColors.positive
                            }
                            Quad(
                                tr("Sisa Aman", "Safe Left"),
                                todayGuardrail.remainingToday,
                                CurrencyFormatter.formatRupiah(todayGuardrail.remainingToday),
                                accent,
                            )
                        }
                        else -> {
                            val excess = abs(todayGuardrail.remainingToday)
                            Quad(
                                tr("Lewat Batas", "Over Limit"),
                                excess,
                                CurrencyFormatter.formatRupiah(excess),
                                valryColors.negative,
                            )
                        }
                    }
                    FooterInlineMetric(
                        label = tileLabel,
                        amount = tileAmount,
                        formattedValue = tileFormatted,
                        accentColor = tileColor,
                        isHidden = hideAmounts,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    )
                } else {
                    FooterInlineMetric(
                        label = tr("Rata-rata / Hari", "Daily Avg"),
                        amount = summary.dailyAverageExpense,
                        formattedValue = CurrencyFormatter.formatRupiah(summary.dailyAverageExpense),
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        isHidden = hideAmounts,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@Composable
fun PinnedCashflowStickyHeader(
    summary: CashflowSummary,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bgColor,
                        bgColor.copy(alpha = 0.94f),
                        Color.Transparent,
                    ),
                ),
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = valryColors.negative,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = tr("Pengeluaran", "Expenses"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    PrivacyAnimatedText(
                        visibleText = CurrencyFormatter.formatRupiah(summary.totalExpense),
                        hiddenText = "Rp ••••••",
                        isHidden = hideAmounts,
                        style = numericType.titleMetric,
                        color = valryColors.negative,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SouthWest,
                            contentDescription = null,
                            tint = valryColors.positive,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = tr("Pemasukan", "Income"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    PrivacyAnimatedText(
                        visibleText = CurrencyFormatter.formatRupiah(summary.totalIncome),
                        hiddenText = "Rp ••••••",
                        isHidden = hideAmounts,
                        style = numericType.titleMetric,
                        color = valryColors.positive,
                    )
                }

                PrivacyEyeToggleButton(
                    isHidden = hideAmounts,
                    onToggle = onToggleHideAmounts,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

internal fun computeCashflowHeaderCollapseProgress(
    firstVisibleItemIndex: Int,
    summaryItemIndex: Int,
    summaryItemOffsetPx: Int?,
    summaryItemSizePx: Int?,
): Float {
    if (firstVisibleItemIndex > summaryItemIndex) return 1f
    if (summaryItemOffsetPx == null || summaryItemSizePx == null || summaryItemSizePx <= 0) {
        return 0f
    }
    val startOffset = summaryItemSizePx * 0.10f
    val endOffset = -summaryItemSizePx * 0.68f
    return ((startOffset - summaryItemOffsetPx) / (startOffset - endOffset)).coerceIn(0f, 1f)
}

@Composable
private fun FooterInlineMetric(
    label: String,
    amount: Long,
    formattedValue: String,
    accentColor: Color,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        AnimatedHeroAmount(
            amount = amount,
            formattedText = formattedValue,
            style = ValryThemeTokens.numeric.titleMetric,
            color = accentColor,
            isHidden = isHidden,
        )
    }
}
