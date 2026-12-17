package com.valry.app.ui.navigation

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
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

@Immutable
data class DockFabConfig(
    val visible: Boolean,
    val icon: ImageVector,
    val label: String?,
    val accessibilityLabel: String,
    val isExpanded: Boolean,
)

@Composable
fun rememberDockFabConfig(
    selectedTab: ValryTab,
    planningActionLabel: String,
    isSheetExpanded: Boolean,
): DockFabConfig {
    return remember(selectedTab, planningActionLabel, isSheetExpanded) {
        when (selectedTab) {
            ValryTab.HOME, ValryTab.TRANSACTIONS -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.Add,
                label = null,
                accessibilityLabel = "Catat Transaksi Baru",
                isExpanded = isSheetExpanded,
            )
            ValryTab.WALLETS -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.AddCard,
                label = null,
                accessibilityLabel = "Tambah Dompet Baru",
                isExpanded = isSheetExpanded,
            )
            ValryTab.PLANNING -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.Edit,
                label = planningActionLabel,
                accessibilityLabel = planningActionLabel,
                isExpanded = isSheetExpanded,
            )
            ValryTab.SETTINGS -> DockFabConfig(
                visible = false,
                icon = Icons.Rounded.Add,
                label = null,
                accessibilityLabel = "",
                isExpanded = false,
            )
        }
    }
}

@Composable
fun GlassBottomDock(
    hazeState: HazeState,
    selectedTab: ValryTab,
    fabConfig: DockFabConfig,
    onSelectTab: (ValryTab) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    fabMorphProgress: () -> Float = { 0f },
    onFabBoundsChanged: (Rect) -> Unit = {},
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
            refractionDisplacement = 26.dp,
        )
    }

    val dockBaseStyle = GlassStyle.regular.material3(
        containerColor = colorScheme.surface.copy(alpha = if (valryColors.isDark) 0.48f else 0.64f),
        tint = valryColors.glassTint,
    )
    val dockStyle = remember(dockBaseStyle, dockShape, sharedOptics) {
        dockBaseStyle.then {
            shape(dockShape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(sharedOptics)
            pressed {
                lightingIntensity(0.70f)
                refractionMultiplier(1.04f)
                whitePointDelta(0.03f)
                scale(1.01f)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = fabConfig.visible,
            enter = if (animationsEnabled) {
                scaleIn(MotionSpecs.SpatialSpring, initialScale = 0.8f) + fadeIn(MotionSpecs.TabEffectsSpring)
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                scaleOut(MotionSpecs.SnappySpring, targetScale = 0.8f) + fadeOut(MotionSpecs.TabEffectsSpring)
            } else {
                ExitTransition.None
            },
        ) {
            ContextualDockFab(
                config = fabConfig,
                animationsEnabled = animationsEnabled,
                fabMorphProgress = fabMorphProgress,
                onBoundsChanged = onFabBoundsChanged,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFabClick()
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .hazeGlassContainer(
                    mergeDistance = 0.dp,
                    memberReducedMotionPolicy = GlassReducedMotionPolicy.System,
                )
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

            val pillColor = colorScheme.secondaryContainer.copy(alpha = if (valryColors.isDark) 0.88f else 0.94f)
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
                    // Key drag detector by tabs.size so state flips inside tabs never cancel gesture tracking mid-swipe.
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
                        targetValue = if (animationsEnabled && isSelected) 1.14f else 1f,
                        animationSpec = MotionSpecs.SpatialSpring,
                        label = "dock_tab_icon_scale",
                    )
                    val tabInteractionSource = remember { MutableInteractionSource() }

                    Box(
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
                            )
                            .semantics {
                                contentDescription = tab.label
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextualDockFab(
    config: DockFabConfig,
    animationsEnabled: Boolean,
    fabMorphProgress: () -> Float,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val rotation by animateFloatAsState(
        targetValue = if (animationsEnabled && config.isExpanded && config.label == null) 45f else 0f,
        animationSpec = MotionSpecs.SpatialSpring,
        label = "contextual_fab_rotation",
    )

    Surface(
        modifier = Modifier
            .heightIn(min = 56.dp)
            .widthIn(min = 56.dp)
            .animateContentSize(MotionSpecs.spatialSpring())
            .onGloballyPositioned { coords ->
                onBoundsChanged(coords.boundsInRoot())
            }
            .graphicsLayer {
                alpha = (1f - fabMorphProgress() * 18f).coerceIn(0f, 1f)
            }
            .focusable(interactionSource = interactionSource)
            .tactilePress(
                pressedScale = 0.94f,
                withHaptic = true,
                interactionSource = interactionSource,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = config.accessibilityLabel
            },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 4.dp,
    ) {
        AnimatedContent(
            targetState = config.label,
            transitionSpec = {
                if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(MotionSpecs.TabEffectsSpring)
                        .togetherWith(fadeOut(MotionSpecs.TabEffectsSpring))
                        .using(SizeTransform(clip = false))
                }
            },
            label = "contextual_fab_content",
        ) { labelText ->
            Row(
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .padding(horizontal = if (labelText != null) 18.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = config.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            rotationZ = rotation
                        },
                )
                if (labelText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}
