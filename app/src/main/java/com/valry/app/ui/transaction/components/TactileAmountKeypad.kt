package com.valry.app.ui.transaction.components

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.tr

private val quickIncrementAmounts = listOf(10_000L, 25_000L, 50_000L, 100_000L)

@Composable
fun TactileAmountKeypad(
    onDigitTap: (Int) -> Unit,
    onTripleZeroTap: () -> Unit,
    onBackspaceTap: () -> Unit,
    onClearAmount: () -> Unit,
    onQuickIncrementTap: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickIncrementAmounts.forEach { amount ->
                val thousands = amount / 1_000L
                val label = tr("+${thousands}rb", "+${thousands}k")
                QuickIncrementChip(
                    label = label,
                    onClick = { onQuickIncrementTap(amount) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        val rows = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6),
            listOf(7, 8, 9),
        )

        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowDigits.forEach { digit ->
                    KeypadButton(
                        label = digit.toString(),
                        onClick = { onDigitTap(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeypadButton(
                label = "000",
                onClick = onTripleZeroTap,
                modifier = Modifier.weight(1f),
            )
            KeypadButton(
                label = "0",
                onClick = { onDigitTap(0) },
                modifier = Modifier.weight(1f),
            )
            BackspaceKeypadButton(
                onClick = onBackspaceTap,
                onLongClick = onClearAmount,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickIncrementChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedCorner by animateDpAsState(
        targetValue = if (isPressed) 22.dp else 14.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "quick_chip_corner",
    )
    val cornerRadius = if (animationsEnabled) animatedCorner else 14.dp
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "quick_chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "quick_chip_fg",
    )

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .tactilePress(
                withHaptic = true,
                interactionSource = interactionSource,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = ValryThemeTokens.numeric.labelMetric,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedCorner by animateDpAsState(
        targetValue = if (isPressed) 25.dp else 16.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "keypad_corner",
    )
    val cornerRadius = if (animationsEnabled) animatedCorner else 16.dp
    val keyBg by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "keypad_bg",
    )
    val keyFg by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "keypad_fg",
    )

    Surface(
        modifier = modifier
            .height(50.dp)
            .tactilePress(
                pressedScale = 0.94f,
                withHaptic = true,
                interactionSource = interactionSource,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = keyBg,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = ValryThemeTokens.numeric.keypadDigit,
                color = keyFg,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceKeypadButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedCorner by animateDpAsState(
        targetValue = if (isPressed) 25.dp else 20.dp,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "backspace_corner",
    )
    val cornerRadius = if (animationsEnabled) animatedCorner else 20.dp
    val scale by animateFloatAsState(
        targetValue = if (animationsEnabled && isPressed) 0.94f else 1f,
        animationSpec = if (isPressed) MotionSpecs.KeyPressDownSpring else MotionSpecs.KeyReleaseSpring,
        label = "backspace_scale",
    )

    Surface(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = tr("Hapus digit", "Delete digit"),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
