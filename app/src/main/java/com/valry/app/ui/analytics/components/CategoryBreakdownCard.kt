package com.valry.app.ui.analytics.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.AnalyticsFocusMode
import com.valry.app.domain.model.CategorySpendSlice
import com.valry.app.domain.model.TransactionType
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class DonutArcSegment(
    val slice: CategorySpendSlice,
    val startAngle: Float,
    val sweepAngle: Float,
)

private data class TotalSummarySlice(
    val type: TransactionType,
    val amount: Long,
    val percentage: Float,
)

private data class TotalArcSegment(
    val slice: TotalSummarySlice,
    val startAngle: Float,
    val sweepAngle: Float,
)

@Composable
fun CategoryBreakdownCard(
    slices: List<CategorySpendSlice>,
    totalAmount: Long,
    focusType: TransactionType,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    hideAmounts: Boolean = false,
    focusMode: AnalyticsFocusMode = AnalyticsFocusMode.fromTransactionType(focusType),
    totalIncomeAmount: Long = 0L,
    totalExpenseAmount: Long = 0L,
    selectedTotalSliceType: TransactionType? = null,
    onSelectTotalSlice: (TransactionType?) -> Unit = {},
    embedded: Boolean = false,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isTotalMode = focusMode == AnalyticsFocusMode.TOTAL
    val grossVolume = (totalIncomeAmount + totalExpenseAmount).coerceAtLeast(0L)
    val netAmount = totalIncomeAmount - totalExpenseAmount
    val hasContent = if (isTotalMode) grossVolume > 0L else slices.isNotEmpty()

    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animProgress = remember { Animatable(0f) }
    var hasRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(hasContent, animationsEnabled) {
        if (!hasContent) return@LaunchedEffect
        if (!animationsEnabled || hasRevealed) {
            animProgress.snapTo(1f)
            hasRevealed = true
        } else {
            hasRevealed = true
            animProgress.snapTo(0.15f)
            animProgress.animateTo(1f, animationSpec = MotionSpecs.ChartMorphSpring)
        }
    }

    val selectedSlice = slices.firstOrNull { it.category.id == selectedCategoryId }

    val arcSegments = remember(slices) {
        if (slices.isEmpty()) {
            emptyList()
        } else {
            val gapDeg = if (slices.size > 1) 3.0f else 0f
            val totalAvailableDeg = 360f - gapDeg * slices.size
            var cursor = -90f
            slices.map { slice ->
                val rawSweep = (slice.percentage * totalAvailableDeg).coerceAtLeast(3f)
                val seg = DonutArcSegment(
                    slice = slice,
                    startAngle = cursor,
                    sweepAngle = rawSweep,
                )
                cursor += rawSweep + gapDeg
                seg
            }
        }
    }

    val totalSlices = remember(totalIncomeAmount, totalExpenseAmount, grossVolume) {
        listOf(
            TotalSummarySlice(
                type = TransactionType.INCOME,
                amount = totalIncomeAmount,
                percentage = if (grossVolume == 0L) 0f else (totalIncomeAmount.toFloat() / grossVolume.toFloat()).coerceIn(0f, 1f),
            ),
            TotalSummarySlice(
                type = TransactionType.EXPENSE,
                amount = totalExpenseAmount,
                percentage = if (grossVolume == 0L) 0f else (totalExpenseAmount.toFloat() / grossVolume.toFloat()).coerceIn(0f, 1f),
            ),
        )
    }
    val nonZeroTotalSlices = remember(totalSlices) { totalSlices.filter { it.amount > 0L } }
    val totalArcSegments = remember(nonZeroTotalSlices) {
        if (nonZeroTotalSlices.isEmpty()) {
            emptyList()
        } else {
            val gapDeg = if (nonZeroTotalSlices.size > 1) 4.0f else 0f
            val totalAvailableDeg = 360f - gapDeg * nonZeroTotalSlices.size
            var cursor = -90f
            nonZeroTotalSlices.map { slice ->
                val rawSweep = (slice.percentage * totalAvailableDeg).coerceAtLeast(3f)
                val seg = TotalArcSegment(
                    slice = slice,
                    startAngle = cursor,
                    sweepAngle = rawSweep,
                )
                cursor += rawSweep + gapDeg
                seg
            }
        }
    }
    val selectedTotalSlice = totalSlices.firstOrNull { it.type == selectedTotalSliceType }

    val breakdownBody: @Composable () -> Unit = {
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
                        text = when (focusMode) {
                            AnalyticsFocusMode.EXPENSE -> tr("Distribusi per Kategori", "Spending by Category")
                            AnalyticsFocusMode.INCOME -> tr("Sumber Pemasukan", "Income Sources")
                            AnalyticsFocusMode.TOTAL -> tr("Proporsi Masuk & Keluar", "Income vs Expenses")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isTotalMode) {
                            tr("Pemasukan dikurangi pengeluaran", "Income minus expenses")
                        } else {
                            tr("Ketuk ring atau kategori untuk filter", "Tap ring or category to filter")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val canReset = if (isTotalMode) selectedTotalSlice != null else selectedSlice != null
                if (canReset) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .tactilePress(
                                withHaptic = true,
                                onClick = {
                                    if (isTotalMode) onSelectTotalSlice(null) else onSelectCategory(null)
                                },
                            )
                            .semantics { role = Role.Button },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (!hasContent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("Belum ada data kategori di periode ini", "No category data in this period yet"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (isTotalMode) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val baseStrokePx = with(density) { 22.dp.toPx() }
                    val selectedStrokePx = with(density) { 27.dp.toPx() }
                    val totalStrokeMap = totalSlices.associate { slice ->
                        key(slice.type) {
                            val isSelected = slice.type == selectedTotalSliceType
                            val animatedStroke by animateFloatAsState(
                                targetValue = if (isSelected) selectedStrokePx else baseStrokePx,
                                animationSpec = if (animationsEnabled) MotionSpecs.SpatialSpring else MotionSpecs.SnappySpring,
                                label = "total_donut_stroke_${slice.type.name}",
                            )
                            slice.type to (if (animationsEnabled) animatedStroke else if (isSelected) selectedStrokePx else baseStrokePx)
                        }
                    }
                    val totalAlphaMap = totalSlices.associate { slice ->
                        key(slice.type) {
                            val isSelected = slice.type == selectedTotalSliceType
                            val targetAlpha = when {
                                selectedTotalSliceType == null -> 1f
                                isSelected -> 1f
                                else -> 0.28f
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = MotionSpecs.gentleSpring(),
                                label = "total_donut_alpha_${slice.type.name}",
                            )
                            slice.type to (if (animationsEnabled) animatedAlpha else targetAlpha)
                        }
                    }

                    val baseRingTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    Box(
                        modifier = Modifier.size(204.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(204.dp)
                                .pointerInput(totalArcSegments, selectedTotalSliceType) {
                                    detectTapGestures { offset ->
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val dx = offset.x - center.x
                                        val dy = offset.y - center.y
                                        val distance = hypot(dx, dy)
                                        val outerR = minOf(size.width, size.height) / 2f
                                        val innerR = outerR * 0.48f

                                        if (distance in innerR..outerR) {
                                            var touchAngle = Math.toDegrees(
                                                atan2(dy.toDouble(), dx.toDouble()),
                                            ).toFloat()
                                            if (touchAngle < -90f) touchAngle += 360f

                                            val hit = totalArcSegments.firstOrNull { seg ->
                                                touchAngle >= seg.startAngle &&
                                                    touchAngle <= seg.startAngle + seg.sweepAngle
                                            }
                                            if (hit != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val nextType = if (selectedTotalSliceType == hit.slice.type) null else hit.slice.type
                                                onSelectTotalSlice(nextType)
                                            }
                                        } else if (distance < innerR && selectedTotalSliceType != null) {
                                            onSelectTotalSlice(null)
                                        }
                                    }
                                },
                        ) {
                            val inset = selectedStrokePx / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)

                            drawArc(
                                color = baseRingTrackColor.copy(alpha = 0.65f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = baseStrokePx),
                            )

                            val progress = animProgress.value
                            totalArcSegments.forEach { seg ->
                                val sliceColor = if (seg.slice.type == TransactionType.INCOME) {
                                    valryColors.positive
                                } else {
                                    valryColors.negative
                                }
                                val alpha = totalAlphaMap[seg.slice.type] ?: 1f
                                val strokeWidth = totalStrokeMap[seg.slice.type] ?: baseStrokePx
                                drawArc(
                                    color = sliceColor.copy(alpha = alpha),
                                    startAngle = seg.startAngle,
                                    sweepAngle = (seg.sweepAngle * progress).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                    ),
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = selectedTotalSlice,
                            transitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (fadeIn(MotionSpecs.TabEffectsSpring) +
                                        scaleIn(initialScale = 0.90f, animationSpec = MotionSpecs.TabSpatialFloatSpring))
                                        .togetherWith(
                                            fadeOut(MotionSpecs.TabEffectsSpring) +
                                                scaleOut(targetScale = 0.92f, animationSpec = MotionSpecs.TabSpatialFloatSpring),
                                        )
                                        .using(SizeTransform(clip = false))
                                }
                            },
                            label = "total_donut_center_readout",
                        ) { activeSlice ->
                            Column(
                                modifier = Modifier.padding(horizontal = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (activeSlice != null) {
                                    val pct = (activeSlice.percentage * 100f).roundToInt()
                                    val accent = if (activeSlice.type == TransactionType.INCOME) {
                                        valryColors.positive
                                    } else {
                                        valryColors.negative
                                    }
                                    Text(
                                        text = activeSlice.type.localizedLabel(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = "$pct%",
                                        hiddenText = "••%",
                                        isHidden = hideAmounts,
                                        style = numericType.headlineMetric,
                                        color = accent,
                                        textAlign = TextAlign.Center,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatCompactRupiah(activeSlice.amount),
                                        hiddenText = "••••",
                                        isHidden = hideAmounts,
                                        style = numericType.labelMetric,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                } else {
                                    Text(
                                        text = "Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatSignedCompactRupiah(netAmount),
                                        hiddenText = "••••",
                                        isHidden = hideAmounts,
                                        style = numericType.headlineMetric,
                                        color = if (netAmount >= 0L) valryColors.positive else valryColors.negative,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = tr("Masuk - Keluar", "In - Out"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    totalSlices.forEachIndexed { index, slice ->
                        val rowShape = groupedItemShape(
                            index = index,
                            count = totalSlices.size,
                            outerRadius = 22.dp,
                            innerRadius = 6.dp,
                        )
                        TotalSliceRow(
                            slice = slice,
                            shape = rowShape,
                            isSelected = slice.type == selectedTotalSliceType,
                            dimmed = selectedTotalSliceType != null && slice.type != selectedTotalSliceType,
                            hideAmounts = hideAmounts,
                            onClick = { onSelectTotalSlice(slice.type) },
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val baseStrokePx = with(density) { 22.dp.toPx() }
                    val selectedStrokePx = with(density) { 27.dp.toPx() }
                    val sliceStrokeMap = slices.associate { slice ->
                        key(slice.category.id) {
                            val isSelected = slice.category.id == selectedCategoryId
                            val animatedStroke by animateFloatAsState(
                                targetValue = if (isSelected) selectedStrokePx else baseStrokePx,
                                animationSpec = if (animationsEnabled) MotionSpecs.SpatialSpring else MotionSpecs.SnappySpring,
                                label = "donut_stroke_${slice.category.id}",
                            )
                            slice.category.id to (if (animationsEnabled) animatedStroke else if (isSelected) selectedStrokePx else baseStrokePx)
                        }
                    }
                    val sliceAlphaMap = slices.associate { slice ->
                        key(slice.category.id) {
                            val isSelected = slice.category.id == selectedCategoryId
                            val targetAlpha = when {
                                selectedCategoryId == null -> 1f
                                isSelected -> 1f
                                else -> 0.28f
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = MotionSpecs.gentleSpring(),
                                label = "donut_alpha_${slice.category.id}",
                            )
                            slice.category.id to (if (animationsEnabled) animatedAlpha else targetAlpha)
                        }
                    }

                    val baseRingTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    Box(
                        modifier = Modifier.size(204.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(204.dp)
                                .pointerInput(arcSegments, selectedCategoryId) {
                                    detectTapGestures { offset ->
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val dx = offset.x - center.x
                                        val dy = offset.y - center.y
                                        val distance = hypot(dx, dy)
                                        val outerR = minOf(size.width, size.height) / 2f
                                        val innerR = outerR * 0.48f

                                        if (distance in innerR..outerR) {
                                            var touchAngle = Math.toDegrees(
                                                atan2(dy.toDouble(), dx.toDouble()),
                                            ).toFloat()
                                            if (touchAngle < -90f) touchAngle += 360f

                                            val hit = arcSegments.firstOrNull { seg ->
                                                touchAngle >= seg.startAngle &&
                                                    touchAngle <= seg.startAngle + seg.sweepAngle
                                            }
                                            if (hit != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectCategory(hit.slice.category.id)
                                            }
                                        } else if (distance < innerR && selectedCategoryId != null) {
                                            onSelectCategory(null)
                                        }
                                    }
                                },
                        ) {
                            val inset = selectedStrokePx / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)

                            drawArc(
                                color = baseRingTrackColor.copy(alpha = 0.65f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = baseStrokePx),
                            )

                            val progress = animProgress.value
                            arcSegments.forEach { seg ->
                                val colorToken = CategoryCatalog.colorFor(seg.slice.category.colorKey)
                                val sliceColor = colorToken.accent(valryColors.isDark)
                                val alpha = sliceAlphaMap[seg.slice.category.id] ?: 1f
                                val strokeWidth = sliceStrokeMap[seg.slice.category.id] ?: baseStrokePx
                                drawArc(
                                    color = sliceColor.copy(alpha = alpha),
                                    startAngle = seg.startAngle,
                                    sweepAngle = (seg.sweepAngle * progress).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                    ),
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = selectedSlice,
                            transitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (fadeIn(MotionSpecs.TabEffectsSpring) +
                                        scaleIn(initialScale = 0.90f, animationSpec = MotionSpecs.TabSpatialFloatSpring))
                                        .togetherWith(
                                            fadeOut(MotionSpecs.TabEffectsSpring) +
                                                scaleOut(targetScale = 0.92f, animationSpec = MotionSpecs.TabSpatialFloatSpring),
                                        )
                                        .using(SizeTransform(clip = false))
                                }
                            },
                            label = "donut_center_readout",
                        ) { activeSlice ->
                            Column(
                                modifier = Modifier.padding(horizontal = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (activeSlice != null) {
                                    val pct = (activeSlice.percentage * 100f).roundToInt()
                                    Text(
                                        text = activeSlice.category.localizedName(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = "$pct%",
                                        hiddenText = "••%",
                                        isHidden = hideAmounts,
                                        style = numericType.headlineMetric,
                                        color = CategoryCatalog
                                            .colorFor(activeSlice.category.colorKey)
                                            .accent(valryColors.isDark),
                                        textAlign = TextAlign.Center,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatCompactRupiah(activeSlice.amount),
                                        hiddenText = "••••",
                                        isHidden = hideAmounts,
                                        style = numericType.labelMetric,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                } else {
                                    Text(
                                        text = "Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatCompactRupiah(totalAmount),
                                        hiddenText = "••••",
                                        isHidden = hideAmounts,
                                        style = numericType.headlineMetric,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = tr("${slices.size} kategori", "${slices.size} categories"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    slices.forEachIndexed { index, slice ->
                        val rowShape = groupedItemShape(
                            index = index,
                            count = slices.size,
                            outerRadius = 22.dp,
                            innerRadius = 6.dp,
                        )
                        CategorySliceRow(
                            slice = slice,
                            shape = rowShape,
                            isSelected = slice.category.id == selectedCategoryId,
                            dimmed = selectedCategoryId != null && slice.category.id != selectedCategoryId,
                            hideAmounts = hideAmounts,
                            onClick = { onSelectCategory(slice.category.id) },
                        )
                    }
                }
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            breakdownBody()
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            breakdownBody()
        }
    }
}

@Composable
private fun TotalSliceRow(
    slice: TotalSummarySlice,
    shape: RoundedCornerShape,
    isSelected: Boolean,
    dimmed: Boolean,
    hideAmounts: Boolean,
    onClick: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val isIncome = slice.type == TransactionType.INCOME
    val accent = if (isIncome) valryColors.positive else valryColors.negative
    val container = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer
    val icon = if (isIncome) {
        Icons.AutoMirrored.Rounded.TrendingUp
    } else {
        Icons.AutoMirrored.Rounded.TrendingDown
    }

    val animatedFraction by animateFloatAsState(
        targetValue = slice.percentage.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "total_slice_bar_fraction",
    )
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) container else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "total_slice_row_bg",
    )

    val pct = (slice.percentage * 100f).roundToInt().coerceIn(0, 100)
    val titleColor = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            },
        shape = shape,
        color = rowBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceContainerLow else container,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.type.localizedLabel(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PrivacyAnimatedText(
                        visibleText = tr("$pct% dari total arus kas", "$pct% of total cashflow"),
                        hiddenText = tr("••% dari total arus kas", "••% of total cashflow"),
                        isHidden = hideAmounts,
                        style = numericType.labelMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(slice.amount),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.bodyMetric,
                    color = accent,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(accent.copy(alpha = if (dimmed) 0.45f else 1f)),
                )
            }
        }
    }
}

@Composable
private fun CategorySliceRow(
    slice: CategorySpendSlice,
    shape: RoundedCornerShape,
    isSelected: Boolean,
    dimmed: Boolean,
    hideAmounts: Boolean,
    onClick: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val colorToken = CategoryCatalog.colorFor(slice.category.colorKey)
    val accent = colorToken.accent(valryColors.isDark)
    val container = colorToken.container(valryColors.isDark)
    val badgeShape = categoryExpressiveShape(slice.category.iconKey)

    val animatedFraction by animateFloatAsState(
        targetValue = slice.percentage.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "slice_bar_fraction",
    )
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) container else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "slice_row_bg",
    )

    val pct = (slice.percentage * 100f).roundToInt().coerceIn(0, 100)
    val titleColor = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            },
        shape = shape,
        color = rowBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(badgeShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceContainerLow else container,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CategoryCatalog.iconFor(slice.category.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.category.localizedName(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PrivacyAnimatedText(
                        visibleText = tr(
                            "${slice.transactionCount} transaksi · $pct%",
                            "${slice.transactionCount} entries · $pct%",
                        ),
                        hiddenText = tr("•• transaksi · ••%", "•• entries · ••%"),
                        isHidden = hideAmounts,
                        style = numericType.labelMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(slice.amount),
                    hiddenText = "Rp ••••••",
                    isHidden = hideAmounts,
                    style = numericType.bodyMetric,
                    color = titleColor,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(accent.copy(alpha = if (dimmed) 0.45f else 1f)),
                )
            }
        }
    }
}
