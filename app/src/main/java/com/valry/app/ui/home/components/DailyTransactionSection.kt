package com.valry.app.ui.home.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.DailyTransactionGroup
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal object SwipeDeleteMechanics {
    const val ARM_THRESHOLD_FRACTION = 0.68f
    const val DISARM_THRESHOLD_FRACTION = 0.63f
    const val RUBBER_BAND_START_FRACTION = 0.74f
    const val MAX_DRAG_FRACTION = 0.86f

    fun applyDragDelta(
        currentOffsetPx: Float,
        deltaPx: Float,
        rowWidthPx: Float,
    ): Float {
        if (rowWidthPx <= 0f) return 0f
        val minOffset = -rowWidthPx * MAX_DRAG_FRACTION
        val rubberStart = -rowWidthPx * RUBBER_BAND_START_FRACTION
        val scaledDelta = if (currentOffsetPx < rubberStart && deltaPx < 0f) {
            deltaPx * 0.28f
        } else {
            deltaPx
        }
        return (currentOffsetPx + scaledDelta).coerceIn(minOffset, 0f)
    }

    fun nextArmedState(
        currentlyArmed: Boolean,
        offsetPx: Float,
        rowWidthPx: Float,
    ): Boolean {
        if (rowWidthPx <= 0f) return false
        val fraction = (-offsetPx / rowWidthPx).coerceIn(0f, 1f)
        return if (currentlyArmed) {
            fraction >= DISARM_THRESHOLD_FRACTION
        } else {
            fraction >= ARM_THRESHOLD_FRACTION
        }
    }

    fun swallowTranslationX(
        releaseOffsetPx: Float,
        rowWidthPx: Float,
        binCenterFromRightPx: Float,
        progress: Float,
    ): Float {
        val p = progress.coerceIn(0f, 1f)
        val targetTranslation = (rowWidthPx - binCenterFromRightPx) - rowWidthPx * 0.5f
        return lerp(releaseOffsetPx, targetTranslation, p)
    }
}

private enum class SwallowPhase {
    IDLE,
    DIVING,
    GULPING,
    COLLAPSING,
}

@Composable
fun DailyTransactionSection(
    group: DailyTransactionGroup,
    onTransactionClick: (Transaction, Rect?) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val headerLabel = remember(group.epochDay, lang) {
        DateRangeHelper.formatRelativeDayHeader(group.epochDay, language = lang)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (group.dailyExpenseTotal > 0L && group.dailyIncomeTotal > 0L) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "+${CurrencyFormatter.formatRupiah(group.dailyIncomeTotal)}",
                        style = numericType.labelMetric,
                        color = valryColors.positive,
                    )
                    Text(
                        text = "-${CurrencyFormatter.formatRupiah(group.dailyExpenseTotal)}",
                        style = numericType.labelMetric,
                        color = valryColors.negative,
                    )
                }
            } else if (group.dailyExpenseTotal > 0L) {
                Text(
                    text = "-${CurrencyFormatter.formatRupiah(group.dailyExpenseTotal)}",
                    style = numericType.labelMetric,
                    color = valryColors.negative,
                )
            } else if (group.dailyIncomeTotal > 0L) {
                Text(
                    text = "+${CurrencyFormatter.formatRupiah(group.dailyIncomeTotal)}",
                    style = numericType.labelMetric,
                    color = valryColors.positive,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            group.transactions.forEachIndexed { index, tx ->
                key(tx.id) {
                    val itemShape = groupedItemShape(
                        index = index,
                        count = group.transactions.size,
                        outerRadius = 26.dp,
                        innerRadius = 6.dp,
                    )
                    SwipeableTransactionRow(
                        transaction = tx,
                        shape = itemShape,
                        onClick = { bounds -> onTransactionClick(tx, bounds) },
                        onDelete = { onDeleteTransaction(tx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableTransactionRow(
    transaction: Transaction,
    shape: RoundedCornerShape,
    onClick: (Rect?) -> Unit,
    onDelete: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    var isArmed by remember { mutableStateOf(false) }
    var swallowPhase by remember { mutableStateOf(SwallowPhase.IDLE) }
    var isRowVisible by remember { mutableStateOf(true) }
    var releaseOffsetPx by remember { mutableFloatStateOf(0f) }

    val offsetX = remember { Animatable(0f) }
    val swallowProgress = remember { Animatable(0f) }
    val swallowLidAngle = remember { Animatable(0f) }
    val gulpScale = remember { Animatable(1f) }

    val binCenterFromRightPx = with(density) { 42.dp.toPx() }
    val arcLiftPx = with(density) { 10.dp.toPx() }

    val swipeFraction = if (rowWidthPx > 0f) {
        (-offsetX.value / rowWidthPx).coerceIn(0f, 1f)
    } else {
        0f
    }

    val dragLidTarget = when {
        swallowPhase != SwallowPhase.IDLE -> 0f
        isArmed -> 28f
        swipeFraction > 0.08f -> lerp(0f, 14f, (swipeFraction / SwipeDeleteMechanics.ARM_THRESHOLD_FRACTION).coerceIn(0f, 1f))
        else -> 0f
    }
    val dragLidAngle by animateFloatAsState(
        targetValue = dragLidTarget,
        animationSpec = MotionSpecs.SnappySpring,
        label = "trash_lid_drag_angle",
    )

    val effectiveLidAngle = if (swallowPhase == SwallowPhase.IDLE) dragLidAngle else swallowLidAngle.value
    val effectiveBinScale = if (swallowPhase == SwallowPhase.IDLE) {
        if (isArmed) 1.08f else lerp(0.84f, 1f, (swipeFraction / 0.3f).coerceIn(0f, 1f))
    } else {
        gulpScale.value
    }

    val draggableState = rememberDraggableState { delta ->
        if (swallowPhase != SwallowPhase.IDLE || !isRowVisible) return@rememberDraggableState
        val nextOffset = SwipeDeleteMechanics.applyDragDelta(
            currentOffsetPx = offsetX.targetValue,
            deltaPx = delta,
            rowWidthPx = rowWidthPx,
        )
        val nextArmed = SwipeDeleteMechanics.nextArmedState(
            currentlyArmed = isArmed,
            offsetPx = nextOffset,
            rowWidthPx = rowWidthPx,
        )
        if (nextArmed != isArmed) {
            isArmed = nextArmed
            haptic.performHapticFeedback(
                if (nextArmed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
            )
        }
        scope.launch {
            offsetX.snapTo(nextOffset)
        }
    }

    AnimatedVisibility(
        visible = isRowVisible,
        exit = shrinkVertically(MotionSpecs.gentleSpring()) + fadeOut(MotionSpecs.gentleSpring()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(shape)
                .onSizeChanged { size ->
                    rowWidthPx = size.width.toFloat()
                }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = swallowPhase == SwallowPhase.IDLE && isRowVisible,
                    onDragStopped = {
                        val currentOffset = offsetX.targetValue
                        val armedOnRelease = SwipeDeleteMechanics.nextArmedState(
                            currentlyArmed = isArmed,
                            offsetPx = currentOffset,
                            rowWidthPx = rowWidthPx,
                        )
                        if (!armedOnRelease) {
                            isArmed = false
                            offsetX.animateTo(0f, MotionSpecs.SpatialSpring)
                        } else if (!animationsEnabled) {
                            swallowPhase = SwallowPhase.COLLAPSING
                            isRowVisible = false
                            onDelete()
                        } else {
                            releaseOffsetPx = currentOffset
                            swallowPhase = SwallowPhase.DIVING
                            coroutineScope {
                                launch { swallowLidAngle.snapTo(dragLidAngle) }
                                launch { swallowLidAngle.animateTo(44f, MotionSpecs.SpatialSpring) }
                                launch {
                                    swallowProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = 230,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )
                                }
                            }
                            swallowPhase = SwallowPhase.GULPING
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            coroutineScope {
                                launch { swallowLidAngle.animateTo(0f, MotionSpecs.SnappySpring) }
                                launch {
                                    gulpScale.snapTo(1.18f)
                                    gulpScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.55f,
                                            stiffness = 560f,
                                        ),
                                    )
                                }
                            }
                            delay(60L)
                            swallowPhase = SwallowPhase.COLLAPSING
                            isRowVisible = false
                            delay(140L)
                            onDelete()
                        }
                    },
                ),
        ) {
            val showBackground = swipeFraction > 0.005f || swallowPhase != SwallowPhase.IDLE
            if (showBackground) {
                val bgAlpha = if (swallowPhase != SwallowPhase.IDLE) {
                    1f
                } else {
                    (swipeFraction * 2.8f).coerceIn(0f, 1f)
                }
                val trashContainerColor = if (isArmed || swallowPhase != SwallowPhase.IDLE) {
                    valryColors.negative
                } else {
                    valryColors.negative.copy(alpha = 0.14f)
                }
                val trashTintColor = if (isArmed || swallowPhase != SwallowPhase.IDLE) {
                    MaterialTheme.colorScheme.onError
                } else {
                    valryColors.negative
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(valryColors.negativeContainer.copy(alpha = bgAlpha))
                        .padding(end = 18.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (swallowPhase == SwallowPhase.IDLE && swipeFraction > 0.18f) {
                            Text(
                                text = if (isArmed) {
                                    tr("Lepas untuk hapus", "Release to delete")
                                } else {
                                    tr("Geser penuh", "Swipe further")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isArmed) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = valryColors.negative,
                            )
                        }
                        AnimatedTrashBin(
                            lidOpenDegrees = effectiveLidAngle,
                            binScale = effectiveBinScale,
                            tint = trashTintColor,
                            containerColor = trashContainerColor,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer {
                        if (swallowPhase == SwallowPhase.DIVING) {
                            val p = swallowProgress.value
                            translationX = SwipeDeleteMechanics.swallowTranslationX(
                                releaseOffsetPx = releaseOffsetPx,
                                rowWidthPx = rowWidthPx,
                                binCenterFromRightPx = binCenterFromRightPx,
                                progress = p,
                            )
                            translationY = -arcLiftPx * sin(p * PI).toFloat()
                            val shrink = lerp(1f, 0.06f, p)
                            scaleX = shrink
                            scaleY = lerp(1f, 0.09f, p)
                            rotationZ = lerp(0f, 15f, p)
                            alpha = if (p < 0.72f) 1f else lerp(1f, 0f, (p - 0.72f) / 0.28f)
                        } else if (swallowPhase == SwallowPhase.GULPING || swallowPhase == SwallowPhase.COLLAPSING) {
                            alpha = 0f
                            scaleX = 0f
                            scaleY = 0f
                        } else {
                            translationX = offsetX.value
                        }
                    },
            ) {
                TransactionRowContent(
                    transaction = transaction,
                    shape = shape,
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun AnimatedTrashBin(
    lidOpenDegrees: Float,
    binScale: Float,
    tint: Color,
    containerColor: Color,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = binScale
                scaleY = binScale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val bodyTop = h * 0.36f
            val bodyBottom = h * 0.88f
            val topLeftX = w * 0.23f
            val topRightX = w * 0.77f
            val bottomLeftX = w * 0.29f
            val bottomRightX = w * 0.71f
            val cornerR = w * 0.08f

            val bodyPath = Path().apply {
                moveTo(topLeftX, bodyTop)
                lineTo(topRightX, bodyTop)
                lineTo(bottomRightX, bodyBottom - cornerR)
                quadraticTo(bottomRightX, bodyBottom, bottomRightX - cornerR, bodyBottom)
                lineTo(bottomLeftX + cornerR, bodyBottom)
                quadraticTo(bottomLeftX, bodyBottom, bottomLeftX, bodyBottom - cornerR)
                close()
            }
            drawPath(path = bodyPath, color = tint)

            val grooveStroke = 1.7.dp.toPx()
            drawLine(
                color = containerColor,
                start = Offset(w * 0.42f, h * 0.47f),
                end = Offset(w * 0.44f, h * 0.77f),
                strokeWidth = grooveStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = containerColor,
                start = Offset(w * 0.58f, h * 0.47f),
                end = Offset(w * 0.56f, h * 0.77f),
                strokeWidth = grooveStroke,
                cap = StrokeCap.Round,
            )

            // Hinge sits at the right edge of the rim so +degrees swings the lid upward toward the incoming card.
            val lidY = h * 0.25f
            val lidRightX = w * 0.82f
            rotate(
                degrees = lidOpenDegrees,
                pivot = Offset(x = lidRightX, y = lidY),
            ) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, lidY - h * 0.045f),
                    size = Size(w * 0.64f, h * 0.09f),
                    cornerRadius = CornerRadius(h * 0.045f, h * 0.045f),
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.39f, h * 0.11f),
                    size = Size(w * 0.22f, h * 0.10f),
                    cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun TransactionRowContent(
    transaction: Transaction,
    shape: RoundedCornerShape,
    onClick: (Rect?) -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val colorToken = CategoryCatalog.colorFor(transaction.category.colorKey)
    val iconVector = CategoryCatalog.iconFor(transaction.category.iconKey)
    val badgeShape = categoryExpressiveShape(transaction.category.iconKey)
    val rowBounds = remember { BoundsHolder() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowBounds.rect = it.boundsInRoot() }
            .tactilePress(pressedScale = 0.985f, onClick = { onClick(rowBounds.rect) }),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(colorToken.container(valryColors.isDark)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = colorToken.accent(valryColors.isDark),
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.category.localizedName(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOfNotNull(
                    transaction.wallet?.localizedName(lang)?.takeIf { it.isNotBlank() },
                    transaction.note.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            val amountColor = if (transaction.type == TransactionType.INCOME) {
                valryColors.positive
            } else {
                valryColors.negative
            }

            Text(
                text = CurrencyFormatter.formatRupiah(
                    amount = transaction.amount,
                    type = transaction.type,
                    includePlusForIncome = true,
                ),
                style = numericType.bodyMetric,
                color = amountColor,
            )
        }
    }
}
