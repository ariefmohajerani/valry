package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.i18n.tr
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun <T> ExpressiveSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    indicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    horizontalPaddingDp: Int = 12,
) {
    if (items.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val currentItems by rememberUpdatedState(items)
    val currentSelectedItem by rememberUpdatedState(selectedItem)
    val currentOnItemSelected by rememberUpdatedState(onItemSelected)
    val scope = rememberCoroutineScope()

    val leadAnim = remember { Animatable(selectedIndex.toFloat()) }
    val trailAnim = remember { Animatable(selectedIndex.toFloat()) }
    var isDraggingPill by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, isDraggingPill, animationsEnabled) {
        if (!isDraggingPill) {
            val target = selectedIndex.toFloat()
            if (animationsEnabled) {
                launch {
                    leadAnim.animateTo(target, MotionSpecs.LiquidPillLeadFloatSpring)
                }
                launch {
                    trailAnim.animateTo(target, MotionSpecs.LiquidPillTrailFloatSpring)
                }
            } else {
                leadAnim.snapTo(target)
                trailAnim.snapTo(target)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val segmentWidthPx = size.width / items.size.toFloat()
                        val leftIdx = minOf(leadAnim.value, trailAnim.value)
                            .coerceIn(0f, (items.size - 1).toFloat())
                        val rightIdx = maxOf(leadAnim.value, trailAnim.value)
                            .coerceIn(leftIdx, (items.size - 1).toFloat())
                        val leftPx = leftIdx * segmentWidthPx
                        val widthPx = ((rightIdx - leftIdx) + 1f) * segmentWidthPx
                        val pillRadiusPx = 18.dp.toPx()
                        drawRoundRect(
                            color = indicatorColor,
                            topLeft = Offset(leftPx, 0f),
                            size = Size(widthPx, size.height),
                            cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx),
                        )
                    },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(items.size) {
                        var lastEmittedIdx = currentItems.indexOf(currentSelectedItem).coerceAtLeast(0)
                        var latestRaw = lastEmittedIdx.toFloat()
                        try {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDraggingPill = true
                                    lastEmittedIdx = currentItems.indexOf(currentSelectedItem).coerceAtLeast(0)
                                    val raw = ((offset.x / size.width.coerceAtLeast(1).toFloat()) * currentItems.size - 0.5f)
                                        .coerceIn(0f, (currentItems.size - 1).toFloat())
                                    latestRaw = raw
                                    scope.launch {
                                        leadAnim.snapTo(raw)
                                    }
                                    scope.launch {
                                        trailAnim.animateTo(raw, MotionSpecs.LiquidPillTrailFloatSpring)
                                    }
                                    val snapped = raw.roundToInt().coerceIn(0, currentItems.lastIndex)
                                    if (snapped != lastEmittedIdx) {
                                        lastEmittedIdx = snapped
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnItemSelected(currentItems[snapped])
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val raw = ((change.position.x / size.width.coerceAtLeast(1).toFloat()) * currentItems.size - 0.5f)
                                        .coerceIn(0f, (currentItems.size - 1).toFloat())
                                    latestRaw = raw
                                    scope.launch {
                                        leadAnim.snapTo(raw)
                                    }
                                    scope.launch {
                                        trailAnim.animateTo(raw, MotionSpecs.LiquidPillTrailFloatSpring)
                                    }
                                    val snapped = raw.roundToInt().coerceIn(0, currentItems.lastIndex)
                                    if (snapped != lastEmittedIdx) {
                                        lastEmittedIdx = snapped
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnItemSelected(currentItems[snapped])
                                    }
                                },
                                onDragEnd = {
                                    isDraggingPill = false
                                    val snapped = latestRaw.roundToInt().coerceIn(0, currentItems.lastIndex)
                                    currentOnItemSelected(currentItems[snapped])
                                },
                                onDragCancel = {
                                    isDraggingPill = false
                                },
                            )
                        } finally {
                            isDraggingPill = false
                        }
                    },
            ) {
                items.forEach { item ->
                    val isSelected = item == selectedItem
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                        animationSpec = MotionSpecs.gentleSpring(),
                        label = "segmented_label_color",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onItemSelected(item)
                                    }
                                },
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                            )
                            .padding(horizontal = horizontalPaddingDp.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label(item),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedHeroAmount(
    amount: Long,
    formattedText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    isHidden: Boolean = false,
    @Suppress("UNUSED_PARAMETER") maxLines: Int = 1,
) {
    FluidCurrencyDisplay(
        amount = amount,
        formattedText = formattedText,
        style = style,
        color = color,
        textAlignCenter = false,
        isHidden = isHidden,
        hiddenContentDescription = tr("Nominal disembunyikan", "Amount hidden"),
        modifier = modifier,
    )
}

@Composable
fun CompactFieldSelectorCard(
    caption: String,
    value: String,
    iconContainerColor: Color,
    badgeShape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
    leadingDotColor: Color? = null,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$caption: $value"
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(badgeShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                if (leadingDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(leadingDotColor),
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
