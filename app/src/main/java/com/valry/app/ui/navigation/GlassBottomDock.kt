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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.DEFAULT_GLASS_INTENSITY
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.domain.model.TransactionType
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.RefractionProfile
import dev.chrisbanes.haze.glass.SurfaceProfile
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer
import dev.chrisbanes.haze.glass.material3.material3
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Immutable
internal data class DockGlassSpec(
    val blurRadiusDp: Float,
    val refractionStrength: Float,
    val refractionDisplacementDp: Float,
    val edgeWidthDp: Float,
    val refractionHeightFraction: Float,
    val refractionFoldStrength: Float,
    val refractionDetailIntensity: Float,
    val depth: Float,
    val chromaticAberrationStrength: Float,
    val backdropAlpha: Float,
    val tintAlpha: Float,
    val whitePoint: Float,
    val contrast: Float,
    val chromaMultiplier: Float,
    val specularIntensity: Float,
    val ambientResponse: Float,
    val edgeShadowAlpha: Float,
    val rimIntensity: Float,
    val rimWidthDp: Float,
    val rimSides: Float,
    val outlineAlpha: Float,
    val outlineTopBottom: Float,
)

@Immutable
internal data class ActionGlassSpec(
    val blurRadiusDp: Float,
    val refractionStrength: Float,
    val refractionDisplacementDp: Float,
    val edgeWidthDp: Float,
    val refractionHeightFraction: Float,
    val refractionFoldStrength: Float,
    val refractionDetailIntensity: Float,
    val depth: Float,
    val chromaticAberrationStrength: Float,
    val backdropAlpha: Float,
    val tintAlpha: Float,
    val whitePoint: Float,
    val contrast: Float,
    val chromaMultiplier: Float,
    val specularIntensity: Float,
    val ambientResponse: Float,
    val edgeShadowAlpha: Float,
    val rimIntensity: Float,
    val rimWidthDp: Float,
    val rimSides: Float,
    val outlineAlpha: Float,
)

internal fun resolveDockGlassSpec(
    intensity: Float,
    isDark: Boolean,
): DockGlassSpec {
    val t = intensity.coerceIn(0f, 1f)
    return if (isDark) {
        DockGlassSpec(
            blurRadiusDp = lerp(20f, 2.2f, t),
            refractionStrength = lerp(0.38f, 0.96f, t).coerceIn(0f, 1f),
            refractionDisplacementDp = lerp(20f, 58f, t),
            edgeWidthDp = lerp(18f, 30f, t),
            refractionHeightFraction = lerp(0.14f, 0.38f, t).coerceIn(0f, 1f),
            refractionFoldStrength = lerp(0.06f, 0.46f, t).coerceIn(0f, 1f),
            refractionDetailIntensity = lerp(0f, 0.76f, t).coerceIn(0f, 1f),
            depth = lerp(0.28f, 0.72f, t).coerceIn(0f, 1f),
            chromaticAberrationStrength = lerp(0f, 0.14f, t).coerceIn(0f, 1f),
            backdropAlpha = lerp(0.62f, 0.20f, t).coerceIn(0f, 1f),
            tintAlpha = lerp(0.72f, 0.30f, t).coerceIn(0f, 1f),
            whitePoint = lerp(-0.26f, -0.15f, t).coerceIn(-1f, 1f),
            contrast = lerp(-0.24f, 0.10f, t).coerceIn(-1f, 1f),
            chromaMultiplier = lerp(1.14f, 1.34f, t).coerceIn(0f, 2f),
            specularIntensity = lerp(0.32f, 0.64f, t).coerceIn(0f, 1f),
            ambientResponse = lerp(0.08f, 0.22f, t).coerceIn(0f, 1f),
            edgeShadowAlpha = 0.42f,
            rimIntensity = lerp(0.24f, 0.56f, t).coerceIn(0f, 1f),
            rimWidthDp = lerp(0.9f, 1.3f, t),
            rimSides = lerp(0.10f, 0.36f, t).coerceIn(0f, 1f),
            outlineAlpha = lerp(0.10f, 0.22f, t).coerceIn(0f, 1f),
            outlineTopBottom = 0.45f,
        )
    } else {
        DockGlassSpec(
            blurRadiusDp = lerp(20f, 2.2f, t),
            refractionStrength = lerp(0.38f, 0.96f, t).coerceIn(0f, 1f),
            refractionDisplacementDp = lerp(20f, 58f, t),
            edgeWidthDp = lerp(18f, 30f, t),
            refractionHeightFraction = lerp(0.14f, 0.38f, t).coerceIn(0f, 1f),
            refractionFoldStrength = lerp(0.06f, 0.46f, t).coerceIn(0f, 1f),
            refractionDetailIntensity = lerp(0f, 0.76f, t).coerceIn(0f, 1f),
            depth = lerp(0.28f, 0.72f, t).coerceIn(0f, 1f),
            chromaticAberrationStrength = lerp(0f, 0.11f, t).coerceIn(0f, 1f),
            backdropAlpha = lerp(0.68f, 0.18f, t).coerceIn(0f, 1f),
            tintAlpha = lerp(0.62f, 0.16f, t).coerceIn(0f, 1f),
            whitePoint = lerp(0.05f, 0.01f, t).coerceIn(-1f, 1f),
            contrast = lerp(-0.08f, 0.10f, t).coerceIn(-1f, 1f),
            chromaMultiplier = lerp(1.08f, 1.24f, t).coerceIn(0f, 2f),
            specularIntensity = lerp(0.42f, 0.72f, t).coerceIn(0f, 1f),
            ambientResponse = lerp(0.14f, 0.28f, t).coerceIn(0f, 1f),
            edgeShadowAlpha = 0.14f,
            rimIntensity = lerp(0.58f, 0.94f, t).coerceIn(0f, 1f),
            rimWidthDp = lerp(0.9f, 1.3f, t),
            rimSides = lerp(0.06f, 0.32f, t).coerceIn(0f, 1f),
            outlineAlpha = 0.22f,
            outlineTopBottom = 0.38f,
        )
    }
}

internal fun resolveActionGlassSpec(
    intensity: Float,
    isDark: Boolean,
): ActionGlassSpec {
    val t = intensity.coerceIn(0f, 1f)
    return ActionGlassSpec(
        blurRadiusDp = lerp(22f, 5f, t),
        refractionStrength = lerp(0.42f, 0.94f, t).coerceIn(0f, 1f),
        refractionDisplacementDp = lerp(18f, 44f, t),
        edgeWidthDp = lerp(14f, 24f, t),
        refractionHeightFraction = lerp(0.16f, 0.36f, t).coerceIn(0f, 1f),
        refractionFoldStrength = lerp(0.08f, 0.40f, t).coerceIn(0f, 1f),
        refractionDetailIntensity = lerp(0f, 0.68f, t).coerceIn(0f, 1f),
        depth = lerp(0.26f, 0.66f, t).coerceIn(0f, 1f),
        chromaticAberrationStrength = lerp(0f, 0.12f, t).coerceIn(0f, 1f),
        backdropAlpha = lerp(0.84f, 0.56f, t).coerceIn(0f, 1f),
        tintAlpha = lerp(0.88f, 0.60f, t).coerceIn(0f, 1f),
        whitePoint = (if (isDark) lerp(-0.18f, -0.09f, t) else lerp(0.05f, 0.02f, t)).coerceIn(-1f, 1f),
        contrast = lerp(-0.04f, 0.10f, t).coerceIn(-1f, 1f),
        chromaMultiplier = lerp(1.10f, 1.26f, t).coerceIn(0f, 2f),
        specularIntensity = lerp(0.36f, 0.68f, t).coerceIn(0f, 1f),
        ambientResponse = (if (isDark) lerp(0.10f, 0.22f, t) else lerp(0.14f, 0.28f, t)).coerceIn(0f, 1f),
        edgeShadowAlpha = if (isDark) 0.38f else 0.16f,
        rimIntensity = lerp(0.34f, 0.72f, t).coerceIn(0f, 1f),
        rimWidthDp = lerp(0.9f, 1.25f, t),
        rimSides = lerp(0.10f, 0.34f, t).coerceIn(0f, 1f),
        outlineAlpha = if (isDark) 0.20f else 0.18f,
    )
}

@Composable
internal fun rememberTintedLiquidGlassStyle(
    shape: ContinuousRoundedCornerShape,
    containerBaseColor: Color,
    tintBaseColor: Color,
    spec: ActionGlassSpec,
    isDark: Boolean,
): GlassStyle {
    val baseStyle = GlassStyle.regular.material3(
        containerColor = containerBaseColor.copy(alpha = spec.backdropAlpha),
        tint = tintBaseColor.copy(alpha = spec.tintAlpha),
    )
    return remember(baseStyle, shape, spec, isDark) {
        val opticsSpec = GlassOptics.regular.copy(
            refractionStrength = spec.refractionStrength,
            refractionHeightFraction = spec.refractionHeightFraction,
            refractionDisplacement = spec.refractionDisplacementDp.dp,
            depth = OpticalSizeValue.Fixed(spec.depth),
            blurRadius = OpticalSizeValue.Fixed(spec.blurRadiusDp.dp),
            refractionFoldStrength = spec.refractionFoldStrength,
            refractionDetailIntensity = spec.refractionDetailIntensity,
            refractionProfile = RefractionProfile.Edge(spec.edgeWidthDp.dp),
        )
        val outlineColor = if (isDark) {
            Color.White.copy(alpha = spec.outlineAlpha)
        } else {
            Color.Black.copy(alpha = spec.outlineAlpha)
        }
        baseStyle.then {
            shape(shape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(opticsSpec)
            specularIntensity(spec.specularIntensity)
            ambientResponse(spec.ambientResponse)
            edgeShadow(Color.Black.copy(alpha = spec.edgeShadowAlpha))
            contrast(spec.contrast)
            whitePoint(spec.whitePoint)
            chromaMultiplier(spec.chromaMultiplier)
            chromaticAberrationStrength(spec.chromaticAberrationStrength)
            rimHighlight(
                intensity = spec.rimIntensity,
                width = spec.rimWidthDp.dp,
                sides = spec.rimSides,
            )
            edgeOutline(
                color = outlineColor,
                width = 0.8.dp,
                topAndBottomStrength = 0.42f,
            )
            pressed {
                lightingIntensity(if (isDark) 0.62f else 0.86f)
                refractionMultiplier(1.08f)
                whitePointDelta(if (isDark) 0.03f else 0.05f)
                scale(0.95f)
            }
        }
    }
}

@Immutable
data class DockFabConfig(
    val visible: Boolean,
    val icon: ImageVector,
    val label: String?,
    val accessibilityLabel: String,
    val isExpanded: Boolean,
    val isSpeedDial: Boolean,
)

@Composable
fun rememberDockFabConfig(
    selectedTab: ValryTab,
    planningActionLabel: String,
    isSheetExpanded: Boolean,
    isSpeedDialExpanded: Boolean,
): DockFabConfig {
    val lang = ValryThemeTokens.language
    return remember(selectedTab, planningActionLabel, isSheetExpanded, isSpeedDialExpanded, lang) {
        when (selectedTab) {
            ValryTab.HOME, ValryTab.TRANSACTIONS -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.Add,
                label = null,
                accessibilityLabel = if (isSpeedDialExpanded) {
                    lang.pick("Tutup pilihan transaksi", "Close transaction actions")
                } else {
                    lang.pick("Catat Transaksi Baru", "Add New Transaction")
                },
                isExpanded = isSheetExpanded || isSpeedDialExpanded,
                isSpeedDial = true,
            )
            ValryTab.WALLETS -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.AddCard,
                label = null,
                accessibilityLabel = lang.pick("Tambah Dompet Baru", "Add New Wallet"),
                isExpanded = isSheetExpanded,
                isSpeedDial = false,
            )
            ValryTab.PLANNING -> DockFabConfig(
                visible = true,
                icon = Icons.Rounded.Edit,
                label = planningActionLabel,
                accessibilityLabel = planningActionLabel,
                isExpanded = isSheetExpanded,
                isSpeedDial = false,
            )
            ValryTab.SETTINGS -> DockFabConfig(
                visible = false,
                icon = Icons.Rounded.Add,
                label = null,
                accessibilityLabel = "",
                isExpanded = false,
                isSpeedDial = false,
            )
        }
    }
}

@Composable
fun GlassBottomDock(
    hazeState: HazeState,
    selectedTab: ValryTab,
    fabConfig: DockFabConfig,
    isSpeedDialExpanded: Boolean,
    onSelectTab: (ValryTab) -> Unit,
    onFabClick: () -> Unit,
    onSelectQuickTransactionType: (TransactionType, Rect?, Color) -> Unit,
    modifier: Modifier = Modifier,
    glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    fabMorphProgress: () -> Float = { 0f },
    onFabBoundsChanged: (Rect) -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val valryColors = ValryThemeTokens.colors
    val lang = ValryThemeTokens.language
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

    val quantizedIntensity = remember(glassIntensity) {
        (glassIntensity.coerceIn(0f, 1f) * 100f).roundToInt() / 100f
    }
    val glassSpec = remember(quantizedIntensity, valryColors.isDark) {
        resolveDockGlassSpec(intensity = quantizedIntensity, isDark = valryColors.isDark)
    }
    val actionGlassSpec = remember(quantizedIntensity, valryColors.isDark) {
        resolveActionGlassSpec(intensity = quantizedIntensity, isDark = valryColors.isDark)
    }
    val dockTintColor = if (valryColors.isDark) {
        Color(0xFF0B0D13).copy(alpha = glassSpec.tintAlpha)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = glassSpec.tintAlpha)
    }
    val dockBackdropColor = if (valryColors.isDark) {
        Color(0xFF0E1016).copy(alpha = glassSpec.backdropAlpha)
    } else {
        colorScheme.surface.copy(alpha = glassSpec.backdropAlpha)
    }

    val dockBaseStyle = GlassStyle.regular.material3(
        containerColor = dockBackdropColor,
        tint = dockTintColor,
    )
    val dockStyle = remember(
        dockBaseStyle,
        dockShape,
        glassSpec,
        valryColors.isDark,
    ) {
        val opticsSpec = GlassOptics.regular.copy(
            refractionStrength = glassSpec.refractionStrength,
            refractionHeightFraction = glassSpec.refractionHeightFraction,
            refractionDisplacement = glassSpec.refractionDisplacementDp.dp,
            depth = OpticalSizeValue.Fixed(glassSpec.depth),
            blurRadius = OpticalSizeValue.Fixed(glassSpec.blurRadiusDp.dp),
            refractionFoldStrength = glassSpec.refractionFoldStrength,
            refractionDetailIntensity = glassSpec.refractionDetailIntensity,
            refractionProfile = RefractionProfile.Edge(glassSpec.edgeWidthDp.dp),
        )
        val outlineColor = if (valryColors.isDark) {
            Color.White.copy(alpha = glassSpec.outlineAlpha)
        } else {
            Color.Black.copy(alpha = glassSpec.outlineAlpha)
        }
        dockBaseStyle.then {
            shape(dockShape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(opticsSpec)
            specularIntensity(glassSpec.specularIntensity)
            ambientResponse(glassSpec.ambientResponse)
            edgeShadow(Color.Black.copy(alpha = glassSpec.edgeShadowAlpha))
            contrast(glassSpec.contrast)
            whitePoint(glassSpec.whitePoint)
            chromaMultiplier(glassSpec.chromaMultiplier)
            chromaticAberrationStrength(glassSpec.chromaticAberrationStrength)
            rimHighlight(
                intensity = glassSpec.rimIntensity,
                width = glassSpec.rimWidthDp.dp,
                sides = glassSpec.rimSides,
            )
            edgeOutline(
                color = outlineColor,
                width = 0.8.dp,
                topAndBottomStrength = glassSpec.outlineTopBottom,
            )
            pressed {
                lightingIntensity(if (valryColors.isDark) 0.56f else 0.78f)
                refractionMultiplier(1.06f)
                whitePointDelta(if (valryColors.isDark) 0.02f else 0.04f)
                scale(1.012f)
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
            visible = fabConfig.visible && fabConfig.isSpeedDial && isSpeedDialExpanded,
            enter = if (animationsEnabled) {
                fadeIn(MotionSpecs.gentleSpring()) +
                    slideInVertically(MotionSpecs.spatialSpring()) { it / 2 }
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                fadeOut(MotionSpecs.TabEffectsSpring) +
                    slideOutVertically(MotionSpecs.PlacementSpring) { it / 2 }
            } else {
                ExitTransition.None
            },
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedDialChildGlassFab(
                    label = tr("Pemasukan", "Income"),
                    icon = Icons.Rounded.SouthWest,
                    containerBaseColor = valryColors.positiveContainer,
                    contentColor = valryColors.positive,
                    backdropInput = backdropInput,
                    spec = actionGlassSpec,
                    isDark = valryColors.isDark,
                    onClick = { bounds ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectQuickTransactionType(
                            TransactionType.INCOME,
                            bounds,
                            valryColors.positiveContainer,
                        )
                    },
                )
                SpeedDialChildGlassFab(
                    label = tr("Pengeluaran", "Expense"),
                    icon = Icons.Rounded.NorthEast,
                    containerBaseColor = valryColors.negativeContainer,
                    contentColor = valryColors.negative,
                    backdropInput = backdropInput,
                    spec = actionGlassSpec,
                    isDark = valryColors.isDark,
                    onClick = { bounds ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectQuickTransactionType(
                            TransactionType.EXPENSE,
                            bounds,
                            valryColors.negativeContainer,
                        )
                    },
                )
            }
        }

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
                isSpeedDialExpanded = fabConfig.isSpeedDial && isSpeedDialExpanded,
                animationsEnabled = animationsEnabled,
                backdropInput = backdropInput,
                actionGlassSpec = actionGlassSpec,
                isDark = valryColors.isDark,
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

            val pillColor = colorScheme.secondaryContainer.copy(
                alpha = if (valryColors.isDark) {
                    lerp(0.88f, 0.72f, quantizedIntensity)
                } else {
                    lerp(0.94f, 0.80f, quantizedIntensity)
                },
            )
            val pillRimColor = if (valryColors.isDark) {
                Color.White.copy(alpha = lerp(0.08f, 0.22f, quantizedIntensity))
            } else {
                Color.White.copy(alpha = lerp(0.35f, 0.65f, quantizedIntensity))
            }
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
                        drawRoundRect(
                            color = pillRimColor,
                            topLeft = Offset(leftPx + 0.5.dp.toPx(), 0.5.dp.toPx()),
                            size = Size(
                                (widthPx - 1.dp.toPx()).coerceAtLeast(1f),
                                (size.height - 1.dp.toPx()).coerceAtLeast(1f),
                            ),
                            cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx),
                            style = Stroke(width = 1.dp.toPx()),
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
                    val tabLabel = tab.localizedLabel(lang)
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            colorScheme.onSecondaryContainer
                        } else if (valryColors.isDark) {
                            colorScheme.onSurface.copy(alpha = 0.82f)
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
                                contentDescription = tabLabel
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
private fun SpeedDialChildGlassFab(
    label: String,
    icon: ImageVector,
    containerBaseColor: Color,
    contentColor: Color,
    backdropInput: HazeInput,
    spec: ActionGlassSpec,
    isDark: Boolean,
    onClick: (Rect?) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val boundsHolder = remember { BoundsHolder() }
    val pillShape = remember {
        ContinuousRoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomEnd = 20.dp,
            bottomStart = 20.dp,
        )
    }
    val glassStyle = rememberTintedLiquidGlassStyle(
        shape = pillShape,
        containerBaseColor = containerBaseColor,
        tintBaseColor = containerBaseColor,
        spec = spec,
        isDark = isDark,
    )

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .onGloballyPositioned { boundsHolder.rect = it.boundsInRoot() }
            .hazeGlass(
                input = backdropInput,
                style = glassStyle,
                interactionSource = interactionSource,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Pointer,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
            )
            .clip(pillShape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(boundsHolder.rect) },
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun ContextualDockFab(
    config: DockFabConfig,
    isSpeedDialExpanded: Boolean,
    animationsEnabled: Boolean,
    backdropInput: HazeInput,
    actionGlassSpec: ActionGlassSpec,
    isDark: Boolean,
    fabMorphProgress: () -> Float,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val targetCorner = if (isSpeedDialExpanded) 28.dp else 22.dp
    val corner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = MotionSpecs.ShapeMorphSpring,
        label = "contextual_fab_corner",
    )
    val effectiveCorner = if (animationsEnabled) corner else targetCorner
    val fabShape = remember(effectiveCorner) {
        ContinuousRoundedCornerShape(
            topStart = effectiveCorner,
            topEnd = effectiveCorner,
            bottomEnd = effectiveCorner,
            bottomStart = effectiveCorner,
        )
    }

    val containerTarget by animateColorAsState(
        targetValue = if (isSpeedDialExpanded) {
            colorScheme.secondaryContainer
        } else {
            colorScheme.primaryContainer
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "contextual_fab_bg",
    )
    val contentTarget by animateColorAsState(
        targetValue = if (isSpeedDialExpanded) {
            colorScheme.onSecondaryContainer
        } else {
            colorScheme.onPrimaryContainer
        },
        animationSpec = MotionSpecs.gentleSpring(),
        label = "contextual_fab_fg",
    )
    val glassStyle = rememberTintedLiquidGlassStyle(
        shape = fabShape,
        containerBaseColor = containerTarget,
        tintBaseColor = containerTarget,
        spec = actionGlassSpec,
        isDark = isDark,
    )

    val targetRotation = when {
        !animationsEnabled -> 0f
        isSpeedDialExpanded -> 135f
        config.isExpanded && config.label == null -> 45f
        else -> 0f
    }
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = MotionSpecs.SpatialSpring,
        label = "contextual_fab_rotation",
    )

    Box(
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
            .hazeGlass(
                input = backdropInput,
                style = glassStyle,
                interactionSource = interactionSource,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Pointer,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
            )
            .clip(fabShape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = config.accessibilityLabel
            },
        contentAlignment = Alignment.Center,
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
                    tint = contentTarget,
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
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = contentTarget,
                    )
                }
            }
        }
    }
}
