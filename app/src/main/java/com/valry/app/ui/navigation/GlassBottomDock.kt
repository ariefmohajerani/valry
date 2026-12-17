package com.valry.app.ui.navigation

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.SurfaceProfile
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer
import dev.chrisbanes.haze.glass.material3.material3
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun GlassBottomDock(
    hazeState: HazeState,
    selectedTab: ValryTab,
    isQuickAddExpanded: Boolean,
    onSelectTab: (ValryTab) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbMorphProgress: () -> Float = { 0f },
    onQuickAddBoundsChanged: (Rect) -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val valryColors = ValryThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val backdropInput = remember(hazeState) { HazeInput.Backdrop(hazeState) }
    val scope = rememberCoroutineScope()

    val dockShape = remember {
        ContinuousRoundedCornerShape(
            topStart = 32.dp,
            topEnd = 32.dp,
            bottomEnd = 32.dp,
            bottomStart = 32.dp,
        )
    }

    val sharedOptics = remember {
        GlassOptics.regular.copy(
            refractionStrength = 0.78f,
            refractionDisplacement = 28.dp,
        )
    }

    val dockBaseStyle = GlassStyle.regular.material3(
        containerColor = colorScheme.surface.copy(alpha = if (valryColors.isDark) 0.44f else 0.60f),
        tint = valryColors.glassTint,
    )
    val dockStyle = remember(dockBaseStyle, dockShape, sharedOptics) {
        dockBaseStyle.then {
            shape(dockShape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(sharedOptics)
            pressed {
                lightingIntensity(0.72f)
                refractionMultiplier(1.05f)
                whitePointDelta(0.03f)
                scale(1.015f)
            }
        }
    }

    val orbBaseStyle = GlassStyle.regular.material3(
        containerColor = colorScheme.primaryContainer.copy(alpha = if (valryColors.isDark) 0.76f else 0.84f),
        tint = colorScheme.primary.copy(alpha = 0.16f),
    )
    val orbStyle = remember(orbBaseStyle, sharedOptics) {
        orbBaseStyle.then {
            shape(CircleShape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(sharedOptics)
            hovered {
                lightingIntensity(0.40f)
                refractionMultiplier(1.03f)
            }
            focused {
                lightingIntensity(0.55f)
                whitePointDelta(0.03f)
            }
            pressed {
                lightingIntensity(0.92f)
                refractionMultiplier(1.08f)
                whitePointDelta(0.04f)
                scale(1.08f)
            }
        }
    }
    val orbInteractionSource = remember { MutableInteractionSource() }
    val addIconRotation by animateFloatAsState(
        targetValue = if (animationsEnabled && isQuickAddExpanded) 45f else 0f,
        animationSpec = MotionSpecs.SpatialSpring,
        label = "quick_add_rotation",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .hazeGlassContainer(
                mergeDistance = 0.dp,
                memberReducedMotionPolicy = GlassReducedMotionPolicy.System,
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .hazeGlass(
                    input = backdropInput,
                    style = dockStyle,
                    interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                    interactionTransformPivot = GlassTransformPivot.Pointer,
                    interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                )
                .padding(5.dp)
                .selectableGroup(),
        ) {
            val tabs = ValryTab.entries
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
            val currentSelectedTab by rememberUpdatedState(selectedTab)
            val currentOnSelectTab by rememberUpdatedState(onSelectTab)
            val leadAnim = remember { Animatable(selectedIndex.toFloat()) }
            val trailAnim = remember { Animatable(selectedIndex.toFloat()) }
            var isDraggingDock by remember { mutableStateOf(false) }

            LaunchedEffect(selectedIndex, isDraggingDock, animationsEnabled) {
                if (!isDraggingDock) {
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

            val pillColor = colorScheme.secondaryContainer.copy(alpha = if (valryColors.isDark) 0.88f else 0.92f)
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val tabWidthPx = size.width / tabs.size.toFloat()
                        val leftIdx = minOf(leadAnim.value, trailAnim.value)
                            .coerceIn(0f, (tabs.size - 1).toFloat())
                        val rightIdx = maxOf(leadAnim.value, trailAnim.value)
                            .coerceIn(leftIdx, (tabs.size - 1).toFloat())
                        val leftPx = leftIdx * tabWidthPx
                        val widthPx = ((rightIdx - leftIdx) + 1f) * tabWidthPx
                        val pillRadiusPx = 27.dp.toPx()
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(leftPx, 0f),
                            size = Size(widthPx, size.height),
                            cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx),
                        )
                    },
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabs.size) {
                        var lastEmittedIdx = tabs.indexOf(currentSelectedTab).coerceAtLeast(0)
                        var latestRaw = lastEmittedIdx.toFloat()
                        try {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDraggingDock = true
                                    lastEmittedIdx = tabs.indexOf(currentSelectedTab).coerceAtLeast(0)
                                    val raw = ((offset.x / size.width.coerceAtLeast(1).toFloat()) * tabs.size - 0.5f)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    latestRaw = raw
                                    scope.launch {
                                        leadAnim.snapTo(raw)
                                    }
                                    scope.launch {
                                        trailAnim.animateTo(raw, MotionSpecs.LiquidPillTrailFloatSpring)
                                    }
                                    val snapped = raw.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (snapped != lastEmittedIdx) {
                                        lastEmittedIdx = snapped
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelectTab(tabs[snapped])
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val raw = ((change.position.x / size.width.coerceAtLeast(1).toFloat()) * tabs.size - 0.5f)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    latestRaw = raw
                                    scope.launch {
                                        leadAnim.snapTo(raw)
                                    }
                                    scope.launch {
                                        trailAnim.animateTo(raw, MotionSpecs.LiquidPillTrailFloatSpring)
                                    }
                                    val snapped = raw.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (snapped != lastEmittedIdx) {
                                        lastEmittedIdx = snapped
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelectTab(tabs[snapped])
                                    }
                                },
                                onDragEnd = {
                                    isDraggingDock = false
                                    val snapped = latestRaw.roundToInt().coerceIn(0, tabs.lastIndex)
                                    currentOnSelectTab(tabs[snapped])
                                },
                                onDragCancel = {
                                    isDraggingDock = false
                                },
                            )
                        } finally {
                            isDraggingDock = false
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            colorScheme.onSecondaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        animationSpec = MotionSpecs.gentleSpring(),
                        label = "dock_tab_color",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (animationsEnabled && isSelected) 1.12f else 1f,
                        animationSpec = MotionSpecs.SpatialSpring,
                        label = "dock_tab_icon_scale",
                    )
                    val tabInteractionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(27.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                },
                                role = Role.Tab,
                                interactionSource = tabInteractionSource,
                                indication = LocalIndication.current,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .onGloballyPositioned { coords ->
                    onQuickAddBoundsChanged(coords.boundsInRoot())
                }
                .hazeGlass(
                    input = backdropInput,
                    style = orbStyle,
                    interactionSource = orbInteractionSource,
                    interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                    interactionTransformPivot = GlassTransformPivot.Pointer,
                    interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                )
                .focusable(interactionSource = orbInteractionSource)
                .clickable(
                    interactionSource = orbInteractionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickAddClick()
                    },
                )
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Catat Transaksi Baru"
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Tambah Transaksi",
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        rotationZ = addIconRotation
                        alpha = (1f - orbMorphProgress() * 20f).coerceIn(0f, 1f)
                    },
            )
        }
    }
}
