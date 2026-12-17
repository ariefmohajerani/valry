package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.valry.app.core.designsystem.motion.MotionSpecs
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

@Stable
private class SheetMetrics {
    var containerRootOffset: Offset = Offset.Zero
    var containerWidthPx: Float = 0f
    var containerHeightPx: Float = 0f
    var sheetLeftInContainer: Float = 0f
    var sheetTopInContainer: Float = 0f
    var sheetHeightPx: Float = 0f
}

@Composable
fun FluidMorphSheet(
    visible: Boolean,
    originBoundsInRoot: Rect?,
    originContainerColor: Color,
    sheetContainerColor: Color,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showOriginPlusIcon: Boolean = false,
    originCornerRadius: Dp = 32.dp,
    onProgressChanged: (Float) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val progressAnim = remember { Animatable(0f) }
    var keepMounted by remember { mutableStateOf(visible) }
    var rememberedOriginBounds by remember { mutableStateOf(originBoundsInRoot) }
    if (originBoundsInRoot != null) {
        rememberedOriginBounds = originBoundsInRoot
    }

    val metrics = remember { SheetMetrics() }
    var pendingVelocityNormalized by remember { mutableFloatStateOf(0f) }
    val overPullScaleY = remember { mutableFloatStateOf(1f) }

    LaunchedEffect(visible) {
        if (visible) {
            keepMounted = true
            pendingVelocityNormalized = 0f
            overPullScaleY.floatValue = 1f
            if (animationsEnabled) {
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = MotionSpecs.SheetMorphOpenSpring,
                ) {
                    onProgressChanged(value)
                }
                onProgressChanged(1f)
            } else {
                progressAnim.snapTo(1f)
                onProgressChanged(1f)
            }
        } else if (keepMounted) {
            val initVel = pendingVelocityNormalized
            pendingVelocityNormalized = 0f
            overPullScaleY.floatValue = 1f
            if (animationsEnabled) {
                progressAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = MotionSpecs.SheetMorphCloseSpring,
                    initialVelocity = initVel,
                ) {
                    onProgressChanged(value)
                }
            } else {
                progressAnim.snapTo(0f)
            }
            onProgressChanged(0f)
            keepMounted = false
        }
    }

    if (!visible && !keepMounted) {
        return
    }

    PredictiveBackHandler(enabled = visible) { backFlow ->
        if (!animationsEnabled) {
            backFlow.collect { }
            onDismissRequest()
            return@PredictiveBackHandler
        }
        try {
            backFlow.collect { event ->
                val backProgress = (1f - event.progress * 0.44f).coerceIn(0.45f, 1f)
                progressAnim.snapTo(backProgress)
                onProgressChanged(backProgress)
            }
            onDismissRequest()
        } catch (_: CancellationException) {
            scope.launch {
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = MotionSpecs.SheetMorphOpenSpring,
                ) {
                    onProgressChanged(value)
                }
                onProgressChanged(1f)
            }
        }
    }

    val originRadiusPx = with(density) { originCornerRadius.toPx() }
    val targetTopRadiusPx = with(density) { 28.dp.toPx() }
    val fallbackSizePx = with(density) { 64.dp.toPx() }
    val fallbackRightMarginPx = with(density) { 20.dp.toPx() }
    val fallbackBottomMarginPx = with(density) { 24.dp.toPx() }
    val outlineBorderColor = MaterialTheme.colorScheme.outlineVariant
    val borderStrokePx = with(density) { 1.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                metrics.containerRootOffset = coords.positionInRoot()
                metrics.containerWidthPx = coords.size.width.toFloat()
                metrics.containerHeightPx = coords.size.height.toFloat()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val scrimAlpha = 0.44f * progressAnim.value.coerceIn(0f, 1f)
                    if (scrimAlpha > 0.002f) {
                        drawRect(Color.Black.copy(alpha = scrimAlpha))
                    }
                }
                .then(
                    if (visible) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(onTap = { onDismissRequest() })
                        }
                    } else {
                        Modifier
                    },
                ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .padding(top = 28.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot() - metrics.containerRootOffset
                    metrics.sheetLeftInContainer = pos.x
                    metrics.sheetTopInContainer = pos.y
                    metrics.sheetHeightPx = coords.size.height.toFloat()
                }
                .graphicsLayer {
                    val p01 = progressAnim.value.coerceIn(0f, 1f)
                    val containerW = metrics.containerWidthPx.coerceAtLeast(size.width)
                    val containerH = metrics.containerHeightPx.coerceAtLeast(size.height)
                    val originRect = resolveOriginRect(
                        rememberedOriginBounds = rememberedOriginBounds,
                        containerRootOffset = metrics.containerRootOffset,
                        containerWidthPx = containerW,
                        containerHeightPx = containerH,
                        fallbackSizePx = fallbackSizePx,
                        fallbackRightMarginPx = fallbackRightMarginPx,
                        fallbackBottomMarginPx = fallbackBottomMarginPx,
                    )
                    val targetW = size.width.coerceAtLeast(1f)
                    val targetH = size.height.coerceAtLeast(1f)
                    val sheetLeft = ((containerW - targetW) / 2f).coerceAtLeast(0f)
                    val sheetTop = (containerH - targetH).coerceAtLeast(0f)
                    val targetCenterX = sheetLeft + targetW / 2f

                    val curW = lerp(originRect.width, targetW, p01).coerceAtLeast(1f)
                    val curH = lerp(originRect.height, targetH, p01).coerceAtLeast(1f)
                    val curCenterX = lerp(originRect.center.x, targetCenterX, p01)
                    val curTop = lerp(originRect.top, sheetTop, p01)

                    translationX = curCenterX - targetCenterX
                    translationY = curTop - sheetTop
                    scaleY = overPullScaleY.floatValue
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    clip = true
                    shape = MorphBoundsShape(
                        clipWidth = curW,
                        clipHeight = curH,
                        topRadiusPx = lerp(originRadiusPx, targetTopRadiusPx, p01),
                        bottomRadiusPx = lerp(originRadiusPx, 0f, p01),
                    )
                }
                .drawBehind {
                    val p01 = progressAnim.value.coerceIn(0f, 1f)
                    val containerW = metrics.containerWidthPx.coerceAtLeast(size.width)
                    val containerH = metrics.containerHeightPx.coerceAtLeast(size.height)
                    val originRect = resolveOriginRect(
                        rememberedOriginBounds = rememberedOriginBounds,
                        containerRootOffset = metrics.containerRootOffset,
                        containerWidthPx = containerW,
                        containerHeightPx = containerH,
                        fallbackSizePx = fallbackSizePx,
                        fallbackRightMarginPx = fallbackRightMarginPx,
                        fallbackBottomMarginPx = fallbackBottomMarginPx,
                    )
                    val curW = lerp(originRect.width, size.width, p01).coerceAtLeast(1f)
                    val curH = lerp(originRect.height, size.height, p01).coerceAtLeast(1f)
                    val roundRect = buildCenteredMorphRoundRect(
                        canvasSize = size,
                        clipWidth = curW,
                        clipHeight = curH,
                        topRadiusPx = lerp(originRadiusPx, targetTopRadiusPx, p01),
                        bottomRadiusPx = lerp(originRadiusPx, 0f, p01),
                    )
                    val outline = Outline.Rounded(roundRect)
                    val blendedColor = lerp(
                        originContainerColor,
                        sheetContainerColor,
                        ((p01 - 0.04f) / 0.52f).coerceIn(0f, 1f),
                    )
                    drawOutline(outline = outline, color = blendedColor)
                    val strokeAlpha = (1f - p01) * 0.35f
                    if (strokeAlpha > 0.01f) {
                        drawOutline(
                            outline = outline,
                            color = outlineBorderColor.copy(alpha = strokeAlpha),
                            style = Stroke(width = borderStrokePx),
                        )
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .graphicsLayer {
                        val p01 = progressAnim.value.coerceIn(0f, 1f)
                        alpha = ((p01 - 0.10f) / 0.42f).coerceIn(0f, 1f)
                        val contentScale = lerp(0.92f, 1f, p01)
                        scaleX = contentScale
                        scaleY = contentScale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    },
            ) {
                // Isolated top handle zone so vertical drag never conflicts with inner scrolls or keypad
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(visible) {
                            if (!visible) return@pointerInput
                            val tracker = VelocityTracker()
                            var cumulativeDrag = 0f
                            detectVerticalDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                    cumulativeDrag = 0f
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    cumulativeDrag += dragAmount
                                    if (cumulativeDrag < 0f) {
                                        overPullScaleY.floatValue = (1f + (-cumulativeDrag * 0.00035f)).coerceAtMost(1.035f)
                                        scope.launch {
                                            progressAnim.snapTo(1f)
                                            onProgressChanged(1f)
                                        }
                                    } else {
                                        overPullScaleY.floatValue = 1f
                                        val travelDist = (metrics.containerHeightPx * 0.42f).coerceAtLeast(240f)
                                        val nextP = (1f - cumulativeDrag / travelDist).coerceIn(0.14f, 1f)
                                        scope.launch {
                                            progressAnim.snapTo(nextP)
                                            onProgressChanged(nextP)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    overPullScaleY.floatValue = 1f
                                    scope.launch {
                                        progressAnim.animateTo(1f, MotionSpecs.SheetMorphOpenSpring) {
                                            onProgressChanged(value)
                                        }
                                        onProgressChanged(1f)
                                    }
                                },
                                onDragEnd = {
                                    overPullScaleY.floatValue = 1f
                                    val velY = tracker.calculateVelocity().y
                                    val travelDist = (metrics.containerHeightPx * 0.42f).coerceAtLeast(240f)
                                    val shouldDismiss = velY > 850f || cumulativeDrag > travelDist * 0.28f
                                    if (shouldDismiss) {
                                        pendingVelocityNormalized = (-velY / travelDist).coerceIn(-8f, 0f)
                                        onDismissRequest()
                                    } else {
                                        scope.launch {
                                            progressAnim.animateTo(1f, MotionSpecs.SheetMorphOpenSpring) {
                                                onProgressChanged(value)
                                            }
                                            onProgressChanged(1f)
                                        }
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f),
                                shape = RoundedCornerShape(100.dp),
                            ),
                    )
                }

                content()
            }

            if (showOriginPlusIcon) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer {
                            val p01 = progressAnim.value.coerceIn(0f, 1f)
                            if (p01 >= 0.38f) {
                                alpha = 0f
                            } else {
                                alpha = (1f - p01 / 0.36f).coerceIn(0f, 1f)
                                val originRect = resolveOriginRect(
                                    rememberedOriginBounds = rememberedOriginBounds,
                                    containerRootOffset = metrics.containerRootOffset,
                                    containerWidthPx = metrics.containerWidthPx,
                                    containerHeightPx = metrics.containerHeightPx,
                                    fallbackSizePx = fallbackSizePx,
                                    fallbackRightMarginPx = fallbackRightMarginPx,
                                    fallbackBottomMarginPx = fallbackBottomMarginPx,
                                )
                                val targetH = metrics.sheetHeightPx.coerceAtLeast(size.height)
                                val curH = lerp(originRect.height, targetH, p01)
                                    .coerceAtLeast(size.height)
                                translationY = (curH / 2f) - (size.height / 2f)
                                rotationZ = p01 * 45f
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

private fun resolveOriginRect(
    rememberedOriginBounds: Rect?,
    containerRootOffset: Offset,
    containerWidthPx: Float,
    containerHeightPx: Float,
    fallbackSizePx: Float,
    fallbackRightMarginPx: Float,
    fallbackBottomMarginPx: Float,
): Rect {
    if (rememberedOriginBounds != null && rememberedOriginBounds.width > 1f && rememberedOriginBounds.height > 1f) {
        return rememberedOriginBounds.translate(-containerRootOffset.x, -containerRootOffset.y)
    }
    val left = (containerWidthPx - fallbackSizePx - fallbackRightMarginPx).coerceAtLeast(0f)
    val top = (containerHeightPx - fallbackSizePx - fallbackBottomMarginPx).coerceAtLeast(0f)
    return Rect(left = left, top = top, right = left + fallbackSizePx, bottom = top + fallbackSizePx)
}

private data class MorphBoundsShape(
    private val clipWidth: Float,
    private val clipHeight: Float,
    private val topRadiusPx: Float,
    private val bottomRadiusPx: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        return Outline.Rounded(
            buildCenteredMorphRoundRect(
                canvasSize = size,
                clipWidth = clipWidth,
                clipHeight = clipHeight,
                topRadiusPx = topRadiusPx,
                bottomRadiusPx = bottomRadiusPx,
            ),
        )
    }
}

private fun buildCenteredMorphRoundRect(
    canvasSize: Size,
    clipWidth: Float,
    clipHeight: Float,
    topRadiusPx: Float,
    bottomRadiusPx: Float,
): RoundRect {
    val w = if (clipWidth > 0f) clipWidth.coerceAtMost(canvasSize.width) else canvasSize.width
    val h = if (clipHeight > 0f) clipHeight.coerceAtMost(canvasSize.height) else canvasSize.height
    val left = ((canvasSize.width - w) / 2f).coerceAtLeast(0f)
    val right = (left + w).coerceAtMost(canvasSize.width)
    val topCorner = CornerRadius(topRadiusPx, topRadiusPx)
    val bottomCorner = CornerRadius(bottomRadiusPx, bottomRadiusPx)
    return RoundRect(
        left = left,
        top = 0f,
        right = right,
        bottom = h,
        topLeftCornerRadius = topCorner,
        topRightCornerRadius = topCorner,
        bottomRightCornerRadius = bottomCorner,
        bottomLeftCornerRadius = bottomCorner,
    )
}
