package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs

@Immutable
private data class HeroAmountState(
    val amount: Long,
    val formattedText: String,
)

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

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = maxWidth / items.size
        val targetOffset = segmentWidth * selectedIndex
        val leadX by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = MotionSpecs.LiquidPillLeadSpring,
            label = "segmented_lead_x",
        )
        val trailX by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = MotionSpecs.LiquidPillTrailSpring,
            label = "segmented_trail_x",
        )
        val pillLeft = if (animationsEnabled) minOf(leadX, trailX) else targetOffset
        val pillWidth = if (animationsEnabled) {
            (maxOf(leadX, trailX) - pillLeft + segmentWidth).coerceAtLeast(segmentWidth)
        } else {
            segmentWidth
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = pillLeft)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(indicatorColor),
            )

            Row(modifier = Modifier.fillMaxWidth()) {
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
    maxLines: Int = 1,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val displayState = remember(amount, formattedText) {
        HeroAmountState(amount = amount, formattedText = formattedText)
    }

    AnimatedContent(
        targetState = displayState,
        modifier = modifier,
        transitionSpec = {
            if (!animationsEnabled) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val increasing = targetState.amount >= initialState.amount
                val enter = slideInVertically(animationSpec = MotionSpecs.DigitRollSpring) { height ->
                    if (increasing) height / 2 else -height / 2
                } + fadeIn(animationSpec = MotionSpecs.TabEffectsSpring) +
                    scaleIn(initialScale = 0.94f, animationSpec = MotionSpecs.TabSpatialFloatSpring)
                val exit = slideOutVertically(animationSpec = MotionSpecs.DigitRollSpring) { height ->
                    if (increasing) -height / 2 else height / 2
                } + fadeOut(animationSpec = MotionSpecs.TabEffectsSpring) +
                    scaleOut(targetScale = 0.96f, animationSpec = MotionSpecs.TabSpatialFloatSpring)
                (enter togetherWith exit).using(SizeTransform(clip = false))
            }
        },
        label = "animated_hero_amount",
    ) { state ->
        Text(
            text = state.formattedText,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
