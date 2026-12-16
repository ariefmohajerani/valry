package com.valry.app.ui.analytics.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.util.CurrencyFormatter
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

@Composable
fun CategoryBreakdownCard(
    slices: List<CategorySpendSlice>,
    totalAmount: Long,
    focusType: TransactionType,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val haptic = LocalHapticFeedback.current

    val animProgress = remember(slices) { Animatable(0f) }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    LaunchedEffect(slices, animationsEnabled) {
        if (animationsEnabled) {
            animProgress.snapTo(0.15f)
            animProgress.animateTo(1f, animationSpec = MotionSpecs.ChartMorphSpring)
        } else {
            animProgress.snapTo(1f)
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (focusType == TransactionType.EXPENSE) {
                            "Distribusi per Kategori"
                        } else {
                            "Sumber Pemasukan"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Ketuk ring atau kategori untuk filter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (selectedSlice != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .tactilePress(onClick = { onSelectCategory(null) }),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (slices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Belum ada data kategori di periode ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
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
                            val baseStrokePx = 22.dp.toPx()
                            val selectedStrokePx = 27.dp.toPx()
                            val inset = selectedStrokePx / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)

                            drawArc(
                                color = baseRingTrackColor.copy(alpha = 0.45f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = baseStrokePx),
                            )

                            val progress = animProgress.value
                            arcSegments.forEach { seg ->
                                val isSelected = seg.slice.category.id == selectedCategoryId
                                val colorToken = CategoryCatalog.colorFor(seg.slice.category.colorKey)
                                val sliceColor = colorToken.accent(valryColors.isDark)
                                val alpha = when {
                                    selectedCategoryId == null -> 1f
                                    isSelected -> 1f
                                    else -> 0.28f
                                }
                                drawArc(
                                    color = sliceColor.copy(alpha = alpha),
                                    startAngle = seg.startAngle,
                                    sweepAngle = (seg.sweepAngle * progress).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSelected) selectedStrokePx else baseStrokePx,
                                        cap = StrokeCap.Round,
                                    ),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (selectedSlice != null) {
                                val pct = (selectedSlice.percentage * 100f).roundToInt()
                                Text(
                                    text = selectedSlice.category.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "$pct%",
                                    style = numericType.headlineMetric,
                                    color = CategoryCatalog
                                        .colorFor(selectedSlice.category.colorKey)
                                        .accent(valryColors.isDark),
                                )
                                Text(
                                    text = CurrencyFormatter.formatCompactRupiah(selectedSlice.amount),
                                    style = numericType.labelMetric,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            } else {
                                Text(
                                    text = "Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = CurrencyFormatter.formatCompactRupiah(totalAmount),
                                    style = numericType.headlineMetric,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${slices.size} kategori",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slices.forEach { slice ->
                        CategorySliceRow(
                            slice = slice,
                            isSelected = slice.category.id == selectedCategoryId,
                            dimmed = selectedCategoryId != null && slice.category.id != selectedCategoryId,
                            onClick = { onSelectCategory(slice.category.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySliceRow(
    slice: CategorySpendSlice,
    isSelected: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val colorToken = CategoryCatalog.colorFor(slice.category.colorKey)
    val accent = colorToken.accent(valryColors.isDark)
    val container = colorToken.container(valryColors.isDark)

    val animatedFraction by animateFloatAsState(
        targetValue = slice.percentage.coerceIn(0f, 1f),
        animationSpec = MotionSpecs.ChartMorphSpring,
        label = "slice_bar_fraction",
    )

    val pct = (slice.percentage * 100f).roundToInt().coerceIn(0, 100)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(withHaptic = true, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            container.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (dimmed) 0.55f else 0.85f)
        },
        border = if (isSelected) {
            BorderStroke(1.25.dp, accent.copy(alpha = 0.7f))
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(container),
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
                        text = slice.category.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dimmed) 0.6f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${slice.transactionCount} transaksi · $pct%",
                        style = numericType.labelMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = CurrencyFormatter.formatRupiah(slice.amount),
                    style = numericType.bodyMetric,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dimmed) 0.6f else 1f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .background(accent.copy(alpha = if (dimmed) 0.35f else 1f)),
                )
            }
        }
    }
}
