package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.KeypadInputReducer
import kotlinx.coroutines.delay

@Composable
fun NativeAmountInputCard(
    amount: Long,
    onAmountChange: (Long) -> Unit,
    label: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
    autoFocusOnAppear: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    showQuickIncrements: Boolean = true,
) {
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(autoFocusOnAppear) {
        if (autoFocusOnAppear) {
            delay(180)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "amount_card_border",
    )

    val rawDigits = if (amount > 0L) amount.toString() else ""
    val textFieldValue = TextFieldValue(
        text = rawDigits,
        selection = TextRange(rawDigits.length),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { next ->
                        onAmountChange(CurrencyFormatter.parseDigitsToAmount(next.text))
                    },
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.01f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                        }
                        .semantics {
                            contentDescription = "$label: ${CurrencyFormatter.formatRupiah(amount)}"
                        },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.Transparent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { keyboardController?.hide() },
                        onNext = { keyboardController?.hide() },
                    ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        FluidCurrencyDisplay(
                            amount = amount,
                            formattedText = CurrencyFormatter.formatRupiah(amount),
                            style = ValryThemeTokens.numeric.displayHero,
                            color = amountColor,
                            textAlignCenter = true,
                        )
                        if (isFocused) {
                            Spacer(modifier = Modifier.width(4.dp))
                            AmountFocusCaret(
                                color = MaterialTheme.colorScheme.primary,
                                animationsEnabled = animationsEnabled,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isFocused) {
                            tr("Ketik angka di keyboard HP", "Enter digits on phone keyboard")
                        } else {
                            tr("Ketuk untuk ubah nominal", "Tap to edit amount")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = amount > 0L,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAmountChange(0L)
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = tr("Reset nominal", "Clear amount"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (showQuickIncrements) {
            val quickChips = remember(lang) {
                listOf(
                    10_000L to lang.pick("+10rb", "+10k"),
                    25_000L to lang.pick("+25rb", "+25k"),
                    50_000L to lang.pick("+50rb", "+50k"),
                    100_000L to lang.pick("+100rb", "+100k"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickChips.forEach { (increment, chipLabel) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .tactilePress(
                                withHaptic = true,
                                onClick = {
                                    onAmountChange(KeypadInputReducer.addIncrement(amount, increment))
                                },
                            )
                            .semantics {
                                role = Role.Button
                                contentDescription = chipLabel
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountFocusCaret(
    color: Color,
    animationsEnabled: Boolean,
) {
    val alpha = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "amount_caret_blink")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 560),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "amount_caret_alpha",
        )
        animated
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .width(2.dp)
            .height(28.dp)
            .alpha(alpha)
            .background(color, RoundedCornerShape(2.dp)),
    )
}
