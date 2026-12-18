package com.valry.app.ui.analytics.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.DailySpendPoint
import com.valry.app.domain.model.TransactionType
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun SpendingTrendChart(
    points: List<DailySpendPoint>,
    dailyAverage: Long,
    peakDay: DailySpendPoint?,
    focusType: TransactionType,
    accentColor: Color,
    modifier: Modifier = Modifier,
    hideAmounts: Boolean = false,
    focusMode: AnalyticsFocusMode = AnalyticsFocusMode.fromTransactionType(focusType),
    isIntraday: Boolean = false,
    embedded: Boolean = false,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isTotalMode = focusMode == AnalyticsFocusMode.TOTAL
    val incomeLineColor = valryColors.positive
    val expenseLineColor = valryColors.negative

    var scrubbedIndex by remember(points, focusMode) { mutableStateOf<Int?>(null) }

    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animProgress = remember { Animatable(0f) }
    var hasRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(points.isNotEmpty(), animationsEnabled) {
        if (!points.isNotEmpty()) return@LaunchedEffect
        if (!animationsEnabled || hasRevealed) {
            animProgress.snapTo(1f)
            hasRevealed = true
        } else {
            hasRevealed = true
            animProgress.snapTo(0.12f)
            animProgress.animateTo(1f, animationSpec = MotionSpecs.ChartMorphSpring)
        }
    }

    val beadIndexAnim = remember { Animatable(0f) }
    val beadAlphaAnim = remember { Animatable(0f) }
    LaunchedEffect(scrubbedIndex, animationsEnabled) {
        val target = scrubbedIndex
        if (target != null) {
            if (!animationsEnabled) {
                beadIndexAnim.snapTo(target.toFloat())
                beadAlphaAnim.snapTo(1f)
            } else {
                if (beadAlphaAnim.value < 0.08f) {
                    beadIndexAnim.snapTo(target.toFloat())
                }
                launch {
                    beadIndexAnim.animateTo(target.toFloat(), animationSpec = MotionSpecs.ScrubBeadSpring)
                }
                launch {
                    beadAlphaAnim.animateTo(1f, animationSpec = MotionSpecs.TabEffectsSpring)
                }
            }
        } else {
            if (!animationsEnabled) {
                beadAlphaAnim.snapTo(0f)
            } else {
                beadAlphaAnim.animateTo(0f, animationSpec = MotionSpecs.TabEffectsSpring)
            }
        }
    }

    val maxPointAmount = if (isTotalMode) {
        points.maxOfOrNull { maxOf(it.incomeAmount, it.expenseAmount) } ?: 0L
    } else {
        points.maxOfOrNull { it.amount } ?: 0L
    }
    val chartMax = if (isTotalMode) {
        maxOf(maxPointAmount, 10_000L)
    } else {
        maxOf(maxPointAmount, dailyAverage, 10_000L)
    }

    val axisTextStyle = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val labelMutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceBgColor = MaterialTheme.colorScheme.surfaceContainerLow
    val outlineGuideColor = MaterialTheme.colorScheme.outline

    val chartBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (embedded) Modifier else Modifier.padding(horizontal = 18.dp, vertical = 18.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIntraday) {
                            when (focusMode) {
                                AnalyticsFocusMode.EXPENSE -> tr("Pengeluaran Hari Ini", "Today's Expenses")
                                AnalyticsFocusMode.INCOME -> tr("Pemasukan Hari Ini", "Today's Income")
                                AnalyticsFocusMode.TOTAL -> tr("Arus Kas Hari Ini", "Today's Cashflow")
                            }
                        } else {
                            when (focusMode) {
                                AnalyticsFocusMode.EXPENSE -> tr("Tren Pengeluaran Harian", "Daily Expense Trend")
                                AnalyticsFocusMode.INCOME -> tr("Tren Pemasukan Harian", "Daily Income Trend")
                                AnalyticsFocusMode.TOTAL -> tr("Tren Pemasukan & Pengeluaran", "Income & Expense Trend")
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tr("Geser atau ketuk grafik untuk detail", "Drag or tap chart for details"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (peakDay != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        val peakShort = remember(peakDay.epochDay, peakDay.shortLabel, isIntraday, lang) {
                            if (isIntraday) {
                                peakDay.shortLabel
                            } else {
                                DateRangeHelper.formatShortDate(peakDay.epochDay, lang)
                            }
                        }
                        Text(
                            text = "${tr("Puncak", "Peak")} · $peakShort",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PrivacyAnimatedText(
                            visibleText = if (isTotalMode) {
                                CurrencyFormatter.formatSignedCompactRupiah(peakDay.netAmount)
                            } else {
                                CurrencyFormatter.formatCompactRupiah(peakDay.amount)
                            },
                            hiddenText = "••••",
                            isHidden = hideAmounts,
                            style = numericType.titleMetric,
                            color = if (isTotalMode) {
                                if (peakDay.netAmount >= 0L) incomeLineColor else expenseLineColor
                            } else {
                                accentColor
                            },
                        )
                    }
                }
            }

            if (isTotalMode) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChartLegendDot(
                        color = incomeLineColor,
                        label = tr("Pemasukan", "Income"),
                    )
                    ChartLegendDot(
                        color = expenseLineColor,
                        label = tr("Pengeluaran", "Expenses"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val activePoint = scrubbedIndex?.let { idx -> points.getOrNull(idx) }
                AnimatedContent(
                    targetState = activePoint,
                    transitionSpec = {
                        if (!animationsEnabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(MotionSpecs.TabEffectsSpring) +
                                scaleIn(initialScale = 0.96f, animationSpec = MotionSpecs.TabSpatialFloatSpring))
                                .togetherWith(
                                    fadeOut(MotionSpecs.TabEffectsSpring) +
                                        scaleOut(targetScale = 0.96f, animationSpec = MotionSpecs.TabSpatialFloatSpring),
                                )
                                .using(SizeTransform(clip = false))
                        }
                    },
                    label = "scrub_banner_transition",
                ) { point ->
                    if (point != null) {
                        val pointDateLabel = if (isIntraday) {
                            point.fullDateLabel
                        } else {
                            DateRangeHelper.formatFullDate(point.epochDay, lang)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            if (isTotalMode) {
                                val netColor = if (point.netAmount >= 0L) incomeLineColor else expenseLineColor
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = pointDateLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        PrivacyAnimatedText(
                                            visibleText = "${tr("Selisih", "Net")}: ${CurrencyFormatter.formatSignedNetRupiah(point.netAmount)}",
                                            hiddenText = "${tr("Selisih", "Net")}: Rp ••••••",
                                            isHidden = hideAmounts,
                                            style = numericType.bodyMetric,
                                            color = netColor,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PrivacyAnimatedText(
                                            visibleText = "+${CurrencyFormatter.formatCompactRupiah(point.incomeAmount)}",
                                            hiddenText = "+••••",
                                            isHidden = hideAmounts,
                                            style = numericType.labelMetric,
                                            color = incomeLineColor,
                                        )
                                        PrivacyAnimatedText(
                                            visibleText = "-${CurrencyFormatter.formatCompactRupiah(point.expenseAmount)}",
                                            hiddenText = "-••••",
                                            isHidden = hideAmounts,
                                            style = numericType.labelMetric,
                                            color = expenseLineColor,
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = pointDateLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatRupiah(point.amount),
                                        hiddenText = "Rp ••••••",
                                        isHidden = hideAmounts,
                                        style = numericType.bodyMetric,
                                        color = accentColor,
                                    )
                                }
                            }
                        }
                    } else if (isTotalMode) {
                        val hasActivity = points.any { it.grossVolume > 0L }
                        val netTotal = points.sumOf { it.netAmount }
                        val prefix = if (isIntraday) tr("Selisih hari ini", "Today's net") else tr("Selisih bersih", "Net cashflow")
                        val visibleSummary = if (hasActivity) {
                            "$prefix: ${CurrencyFormatter.formatSignedNetRupiah(netTotal)}"
                        } else {
                            tr("Belum ada aktivitas pada rentang ini", "No activity in this range yet")
                        }
                        val hiddenSummary = if (hasActivity) {
                            "$prefix: Rp ••••••"
                        } else {
                            tr("Belum ada aktivitas pada rentang ini", "No activity in this range yet")
                        }
                        val summaryColor = when {
                            !hasActivity -> MaterialTheme.colorScheme.onSurfaceVariant
                            netTotal >= 0L -> incomeLineColor
                            else -> expenseLineColor
                        }
                        PrivacyAnimatedText(
                            visibleText = visibleSummary,
                            hiddenText = hiddenSummary,
                            isHidden = hideAmounts,
                            style = numericType.labelMetric,
                            color = summaryColor,
                        )
                    } else if (isIntraday) {
                        val todayTotal = points.sumOf { it.amount }
                        val visibleSummary = if (todayTotal > 0L) {
                            "${tr("Total hari ini", "Today's total")}: ${CurrencyFormatter.formatRupiah(todayTotal)}"
                        } else {
                            tr("Belum ada transaksi hari ini", "No transactions today yet")
                        }
                        val hiddenSummary = if (todayTotal > 0L) {
                            "${tr("Total hari ini", "Today's total")}: Rp ••••••"
                        } else {
                            tr("Belum ada transaksi hari ini", "No transactions today yet")
                        }
                        PrivacyAnimatedText(
                            visibleText = visibleSummary,
                            hiddenText = hiddenSummary,
                            isHidden = hideAmounts,
                            style = numericType.labelMetric,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val avgVisible = if (dailyAverage > 0L) {
                            "${tr("Rata-rata harian", "Daily average")}: ${CurrencyFormatter.formatRupiah(dailyAverage)}"
                        } else {
                            tr("Belum ada aktivitas pada rentang ini", "No activity in this range yet")
                        }
                        val avgHidden = if (dailyAverage > 0L) {
                            "${tr("Rata-rata harian", "Daily average")}: Rp ••••••"
                        } else {
                            tr("Belum ada aktivitas pada rentang ini", "No activity in this range yet")
                        }
                        PrivacyAnimatedText(
                            visibleText = avgVisible,
                            hiddenText = avgHidden,
                            isHidden = hideAmounts,
                            style = numericType.labelMetric,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val leftAxisWidthPx = with(density) { 42.dp.toPx() }
            val rightPadPx = with(density) { 8.dp.toPx() }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .pointerInput(points) {
                        if (points.isEmpty()) return@pointerInput
                        val chartLeft = leftAxisWidthPx
                        val chartWidth = (size.width - chartLeft - rightPadPx).coerceAtLeast(1f)

                        fun indexForX(x: Float): Int {
                            val clamped = ((x - chartLeft) / chartWidth).coerceIn(0f, 1f)
                            return (clamped * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        }

                        detectTapGestures { offset ->
                            val tapped = indexForX(offset.x)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scrubbedIndex = if (scrubbedIndex == tapped) null else tapped
                        }
                    }
                    .pointerInput(points) {
                        if (points.isEmpty()) return@pointerInput
                        val chartLeft = leftAxisWidthPx
                        val chartWidth = (size.width - chartLeft - rightPadPx).coerceAtLeast(1f)

                        fun indexForX(x: Float): Int {
                            val clamped = ((x - chartLeft) / chartWidth).coerceIn(0f, 1f)
                            return (clamped * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        }

                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val idx = indexForX(offset.x)
                                if (scrubbedIndex != idx) {
                                    scrubbedIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val idx = indexForX(change.position.x)
                                if (scrubbedIndex != idx) {
                                    scrubbedIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    },
            ) {
                if (points.isEmpty()) return@Canvas

                val topPad = 10.dp.toPx()
                val bottomLabelHeight = 22.dp.toPx()
                val chartLeft = leftAxisWidthPx
                val chartRight = size.width - rightPadPx
                val chartWidth = (chartRight - chartLeft).coerceAtLeast(1f)
                val chartBottom = size.height - bottomLabelHeight
                val chartHeight = (chartBottom - topPad).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                val gridLevels = listOf(0f to 0L, 0.5f to (chartMax / 2L), 1f to chartMax)
                gridLevels.forEach { (fraction, value) ->
                    val y = chartBottom - fraction * chartHeight
                    drawLine(
                        color = valryColors.chartGrid,
                        start = Offset(chartLeft, y),
                        end = Offset(chartRight, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (fraction > 0f) dashEffect else null,
                    )
                    val labelLayout = textMeasurer.measure(
                        text = if (hideAmounts) "•••" else CurrencyFormatter.formatCompactRupiah(value),
                        style = axisTextStyle,
                    )
                    drawText(
                        textLayoutResult = labelLayout,
                        color = labelMutedColor,
                        topLeft = Offset(
                            x = (chartLeft - labelLayout.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                            y = (y - labelLayout.size.height / 2f).coerceIn(0f, chartBottom - labelLayout.size.height),
                        ),
                    )
                }

                val progress = animProgress.value
                val count = points.size
                val slotWidth = chartWidth / count.toFloat()

                val axisXs = ArrayList<Float>(count)
                if (isTotalMode) {
                    val incomeCenters = ArrayList<Offset>(count)
                    val expenseCenters = ArrayList<Offset>(count)
                    points.forEachIndexed { index, pt ->
                        val xCenter = if (count == 1) {
                            chartLeft + chartWidth / 2f
                        } else {
                            chartLeft + (index + 0.5f) * slotWidth
                        }
                        axisXs.add(xCenter)
                        val incRatio = (pt.incomeAmount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f) * progress
                        val expRatio = (pt.expenseAmount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f) * progress
                        incomeCenters.add(Offset(xCenter, chartBottom - incRatio * chartHeight))
                        expenseCenters.add(Offset(xCenter, chartBottom - expRatio * chartHeight))
                    }

                    fun drawSmoothSeries(seriesCenters: List<Offset>, lineColor: Color, hasValues: Boolean) {
                        if (!hasValues) return
                        if (seriesCenters.size == 1) {
                            drawCircle(
                                color = lineColor,
                                radius = 4.dp.toPx(),
                                center = seriesCenters.first(),
                            )
                            return
                        }
                        val linePath = Path()
                        val areaPath = Path()
                        seriesCenters.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                linePath.moveTo(pt.x, pt.y)
                                areaPath.moveTo(pt.x, chartBottom)
                                areaPath.lineTo(pt.x, pt.y)
                            } else {
                                val prev = seriesCenters[idx - 1]
                                val midX = (prev.x + pt.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                areaPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            }
                        }
                        areaPath.lineTo(seriesCenters.last().x, chartBottom)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                startY = topPad,
                                endY = chartBottom,
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.25.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    drawSmoothSeries(
                        seriesCenters = expenseCenters,
                        lineColor = expenseLineColor,
                        hasValues = points.any { it.expenseAmount > 0L },
                    )
                    drawSmoothSeries(
                        seriesCenters = incomeCenters,
                        lineColor = incomeLineColor,
                        hasValues = points.any { it.incomeAmount > 0L },
                    )

                    val beadAlpha = beadAlphaAnim.value.coerceIn(0f, 1f)
                    if (beadAlpha > 0.01f && axisXs.isNotEmpty()) {
                        val rawIdx = beadIndexAnim.value.coerceIn(0f, axisXs.lastIndex.toFloat())
                        val i0 = floor(rawIdx).toInt().coerceIn(0, axisXs.lastIndex)
                        val i1 = (i0 + 1).coerceIn(0, axisXs.lastIndex)
                        val frac = (rawIdx - i0).coerceIn(0f, 1f)
                        val smoothX = lerp(axisXs[i0], axisXs[i1], frac)
                        val smoothIncomeY = lerp(incomeCenters[i0].y, incomeCenters[i1].y, frac)
                        val smoothExpenseY = lerp(expenseCenters[i0].y, expenseCenters[i1].y, frac)

                        drawLine(
                            color = outlineGuideColor.copy(alpha = 0.45f * beadAlpha),
                            start = Offset(smoothX, topPad),
                            end = Offset(smoothX, chartBottom),
                            strokeWidth = 1.25.dp.toPx(),
                        )
                        drawCircle(
                            color = surfaceBgColor.copy(alpha = beadAlpha),
                            radius = 6.dp.toPx(),
                            center = Offset(smoothX, smoothExpenseY),
                        )
                        drawCircle(
                            color = expenseLineColor.copy(alpha = beadAlpha),
                            radius = 4.dp.toPx(),
                            center = Offset(smoothX, smoothExpenseY),
                        )
                        drawCircle(
                            color = surfaceBgColor.copy(alpha = beadAlpha),
                            radius = 6.dp.toPx(),
                            center = Offset(smoothX, smoothIncomeY),
                        )
                        drawCircle(
                            color = incomeLineColor.copy(alpha = beadAlpha),
                            radius = 4.dp.toPx(),
                            center = Offset(smoothX, smoothIncomeY),
                        )
                    }
                } else {
                    if (dailyAverage > 0L) {
                        val avgFraction = (dailyAverage.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f)
                        val avgY = chartBottom - avgFraction * chartHeight
                        drawLine(
                            color = accentColor.copy(alpha = 0.45f),
                            start = Offset(chartLeft, avgY),
                            end = Offset(chartRight, avgY),
                            strokeWidth = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
                        )
                    }

                    val barWidth = (slotWidth * 0.62f).coerceIn(2.dp.toPx(), 18.dp.toPx())
                    val barCorner = (barWidth / 2f).coerceAtMost(6.dp.toPx())

                    val centers = ArrayList<Offset>(count)
                    points.forEachIndexed { index, pt ->
                        val ratio = (pt.amount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f) * progress
                        val xCenter = if (count == 1) {
                            chartLeft + chartWidth / 2f
                        } else {
                            chartLeft + (index + 0.5f) * slotWidth
                        }
                        axisXs.add(xCenter)
                        val barHeight = if (pt.amount > 0L) {
                            (ratio * chartHeight).coerceAtLeast(4.dp.toPx())
                        } else {
                            2.dp.toPx()
                        }
                        val topY = chartBottom - barHeight
                        centers.add(Offset(xCenter, topY))

                        val isScrubbed = scrubbedIndex == index
                        val barColor = when {
                            pt.amount == 0L -> valryColors.chartBarMuted.copy(alpha = 0.55f)
                            scrubbedIndex == null -> accentColor.copy(alpha = 0.72f)
                            isScrubbed -> accentColor
                            else -> accentColor.copy(alpha = 0.28f)
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(xCenter - barWidth / 2f, topY),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barCorner, barCorner),
                        )
                    }

                    if (count in 2..35 && points.any { it.amount > 0L }) {
                        val linePath = Path()
                        val areaPath = Path()
                        centers.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                linePath.moveTo(pt.x, pt.y)
                                areaPath.moveTo(pt.x, chartBottom)
                                areaPath.lineTo(pt.x, pt.y)
                            } else {
                                val prev = centers[idx - 1]
                                val midX = (prev.x + pt.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                areaPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            }
                        }
                        areaPath.lineTo(centers.last().x, chartBottom)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                startY = topPad,
                                endY = chartBottom,
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    val beadAlpha = beadAlphaAnim.value.coerceIn(0f, 1f)
                    if (beadAlpha > 0.01f && centers.isNotEmpty()) {
                        val rawIdx = beadIndexAnim.value.coerceIn(0f, centers.lastIndex.toFloat())
                        val i0 = floor(rawIdx).toInt().coerceIn(0, centers.lastIndex)
                        val i1 = (i0 + 1).coerceIn(0, centers.lastIndex)
                        val frac = (rawIdx - i0).coerceIn(0f, 1f)
                        val smoothX = lerp(centers[i0].x, centers[i1].x, frac)
                        val smoothY = lerp(centers[i0].y, centers[i1].y, frac)
                        drawLine(
                            color = accentColor.copy(alpha = 0.35f * beadAlpha),
                            start = Offset(smoothX, topPad),
                            end = Offset(smoothX, chartBottom),
                            strokeWidth = 1.25.dp.toPx(),
                        )
                        drawCircle(
                            color = surfaceBgColor.copy(alpha = beadAlpha),
                            radius = 6.dp.toPx(),
                            center = Offset(smoothX, smoothY),
                        )
                        drawCircle(
                            color = accentColor.copy(alpha = beadAlpha),
                            radius = 4.dp.toPx(),
                            center = Offset(smoothX, smoothY),
                        )
                    }
                }

                val xIndices = linkedSetOf(0, count / 2, count - 1)
                xIndices.forEach { idx ->
                    val point = points[idx]
                    val xCenter = axisXs[idx]
                    val layout = textMeasurer.measure(point.shortLabel, axisTextStyle)
                    val desiredX = (xCenter - layout.size.width / 2f)
                        .coerceIn(chartLeft, (chartRight - layout.size.width).coerceAtLeast(chartLeft))
                    drawText(
                        textLayoutResult = layout,
                        color = labelMutedColor,
                        topLeft = Offset(desiredX, chartBottom + 6.dp.toPx()),
                    )
                }
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            chartBody()
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = surfaceBgColor,
        ) {
            chartBody()
        }
    }
}

@Composable
private fun ChartLegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
