package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.i18n.tr

@Composable
fun PrivacyEyeToggleButton(
    isHidden: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    activeContainerColor: Color = containerColor,
    activeContentColor: Color = contentColor,
    border: BorderStroke? = null,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val cornerRadius by animateDpAsState(
        targetValue = if (isHidden) 14.dp else 22.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "privacy_eye_corner",
    )
    val resolvedContainer by animateColorAsState(
        targetValue = if (isHidden) activeContainerColor else containerColor,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "privacy_eye_bg",
    )
    val resolvedContent by animateColorAsState(
        targetValue = if (isHidden) activeContentColor else contentColor,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "privacy_eye_fg",
    )

    val blinkScaleY = remember { Animatable(1f) }
    var hasInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(isHidden, animationsEnabled) {
        if (!hasInitialized) {
            hasInitialized = true
            blinkScaleY.snapTo(1f)
            return@LaunchedEffect
        }
        if (!animationsEnabled) {
            blinkScaleY.snapTo(1f)
        } else {
            blinkScaleY.animateTo(
                targetValue = 0.22f,
                animationSpec = spring(dampingRatio = 1f, stiffness = 900f),
            )
            blinkScaleY.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 540f),
            )
        }
    }

    val toggleDesc = if (isHidden) {
        tr("Tampilkan nominal", "Show amounts")
    } else {
        tr("Sembunyikan nominal", "Hide amounts")
    }

    Surface(
        modifier = modifier
            .size(44.dp)
            .tactilePress(pressedScale = 0.90f, withHaptic = true, onClick = onToggle)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = toggleDesc
            },
        shape = RoundedCornerShape(if (animationsEnabled) cornerRadius else 18.dp),
        color = resolvedContainer,
        border = border,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = isHidden,
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (scaleIn(initialScale = 0.6f, animationSpec = MotionSpecs.SpatialSpring) +
                            fadeIn(MotionSpecs.TabEffectsSpring))
                            .togetherWith(
                                scaleOut(targetScale = 0.6f, animationSpec = MotionSpecs.SnappySpring) +
                                    fadeOut(MotionSpecs.TabEffectsSpring),
                            )
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "privacy_eye_icon_morph",
            ) { hidden ->
                Icon(
                    imageVector = if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = resolvedContent,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleY = blinkScaleY.value
                        },
                )
            }
        }
    }
}

@Composable
fun PrivacyAnimatedText(
    visibleText: String,
    isHidden: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    hiddenText: String = "Rp ••••••",
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val hiddenDesc = tr("Nominal disembunyikan", "Amount hidden")

    AnimatedContent(
        targetState = isHidden,
        modifier = modifier,
        transitionSpec = {
            if (!animationsEnabled) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val direction = if (targetState) 1 else -1
                (slideInVertically(MotionSpecs.TabSpatialOffsetSpring) { h -> (h * 0.45f * direction).toInt() } +
                    fadeIn(MotionSpecs.TabEffectsSpring) +
                    scaleIn(initialScale = 0.94f, animationSpec = MotionSpecs.TabSpatialFloatSpring))
                    .togetherWith(
                        slideOutVertically(MotionSpecs.TabSpatialOffsetSpring) { h -> (-h * 0.45f * direction).toInt() } +
                            fadeOut(MotionSpecs.TabEffectsSpring) +
                            scaleOut(targetScale = 0.94f, animationSpec = MotionSpecs.TabSpatialFloatSpring),
                    )
                    .using(SizeTransform(clip = false))
            }
        },
        label = "privacy_animated_text",
    ) { hidden ->
        Text(
            text = if (hidden) hiddenText else visibleText,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            modifier = Modifier.semantics {
                if (hidden) {
                    contentDescription = hiddenDesc
                }
            },
        )
    }
}
