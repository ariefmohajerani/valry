package com.valry.app.core.designsystem.motion

import android.animation.ValueAnimator
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

@Stable
class BoundsHolder(var rect: Rect? = null)

object MotionSpecs {
    val SpatialSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 420f,
    )

    val SnappySpring = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = 600f,
    )

    val ChartMorphSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 260f,
    )

    val GentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val TabSpatialFloatSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 340f,
    )

    val TabSpatialOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 340f,
    )

    val TabEffectsSpring: SpringSpec<Float> = spring(
        dampingRatio = 1f,
        stiffness = 500f,
    )

    val LiquidPillLeadSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.74f,
        stiffness = 460f,
    )

    val LiquidPillTrailSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.82f,
        stiffness = 300f,
    )

    val LiquidPillLeadFloatSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 520f,
    )

    val LiquidPillTrailFloatSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = 340f,
    )

    val ShapeMorphSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.72f,
        stiffness = 520f,
    )

    val PlacementSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.80f,
        stiffness = 380f,
    )

    val DigitRollSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.78f,
        stiffness = 520f,
    )

    val TabPagerSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = 380f,
    )

    val SheetMorphOpenSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.84f,
        stiffness = 360f,
    )

    val SheetMorphCloseSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.92f,
        stiffness = 500f,
    )

    val KeyPressDownSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1600f,
    )

    val KeyReleaseSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.62f,
        stiffness = 520f,
    )

    val ScrubBeadSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 620f,
    )

    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 420f,
    )

    fun <T> gentleSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

fun Modifier.tactilePress(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    withHaptic: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by resolvedInteractionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val targetScale = if (animationsEnabled && isPressed && enabled) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (isPressed) MotionSpecs.KeyPressDownSpring else MotionSpecs.KeyReleaseSpring,
        label = "tactile_scale",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = resolvedInteractionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = {
                if (withHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        )
}
