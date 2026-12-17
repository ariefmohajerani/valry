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
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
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
    hideAmounts: Boolean = false,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animProgress = remember { Animatable(0f) }
    var hasRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(slices.isNotEmpty(), animationsEnabled) {
        if (!slices.isNotEmpty()) return@LaunchedEffect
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (focusType == TransactionType.EXPENSE) {
                            tr("Distribusi per Kategori", "Spending by Category")
                        } else {
                            tr("Sumber Pemasukan", "Income Sources")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tr("Ketuk ring atau kategori untuk filter", "Tap ring or category to filter"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (selectedSlice != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .tactilePress(withHaptic = true, onClick = { onSelectCategory(null) })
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

            if (slices.isEmpty()) {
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
