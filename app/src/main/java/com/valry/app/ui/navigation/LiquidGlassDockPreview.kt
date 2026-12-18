package com.valry.app.ui.navigation

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.tr
import dev.chrisbanes.haze.HazeInput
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
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LiquidGlassDockPreviewCard(
    glassIntensity: Float,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val valryColors = ValryThemeTokens.colors
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val previewHazeState = rememberHazeState()
    val backdropInput = remember(previewHazeState) { HazeInput.Backdrop(previewHazeState) }

    var previewTab by remember { mutableStateOf(ValryTab.HOME) }
    var fabPulseTick by remember { mutableIntStateOf(0) }

    val quantizedIntensity = remember(glassIntensity) {
        (glassIntensity.coerceIn(0f, 1f) * 100f).roundToInt() / 100f
    }
    val glassPercent = (quantizedIntensity * 100f).roundToInt()
    val modeTitle = when {
        quantizedIntensity < 0.35f -> tr("Frosted · Blur pekat", "Frosted · Dense blur")
        quantizedIntensity <= 0.70f -> tr("Seimbang · Refraksi halus", "Balanced · Soft refraction")
        else -> tr("Crystal · Bening tajam", "Crystal · Crisp optical clear")
    }

    val glassSpec = remember(quantizedIntensity, valryColors.isDark) {
        resolveDockGlassSpec(intensity = quantizedIntensity, isDark = valryColors.isDark)
    }
    val actionGlassSpec = remember(quantizedIntensity, valryColors.isDark) {
        resolveActionGlassSpec(intensity = quantizedIntensity, isDark = valryColors.isDark)
    }

    val dockShape = remember {
        ContinuousRoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp,
            bottomStart = 24.dp,
        )
    }
    val fabShape = remember {
        ContinuousRoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomEnd = 16.dp,
            bottomStart = 16.dp,
        )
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

    val fabStyle = rememberTintedLiquidGlassStyle(
        shape = fabShape,
        containerBaseColor = colorScheme.primaryContainer,
        tintBaseColor = colorScheme.primaryContainer,
        spec = actionGlassSpec,
        isDark = valryColors.isDark,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = modeTitle,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$glassPercent%",
                style = numericType.labelMetric,
                color = colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            val glowPrimary = colorScheme.primary.copy(alpha = if (valryColors.isDark) 0.30f else 0.22f)
            val glowPositive = valryColors.positive.copy(alpha = if (valryColors.isDark) 0.26f else 0.20f)
            val glowNegative = valryColors.negative.copy(alpha = if (valryColors.isDark) 0.26f else 0.20f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.surfaceContainer)
                    .hazeSource(state = previewHazeState),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowPrimary, Color.Transparent),
                            center = Offset(size.width * 0.16f, size.height * 0.22f),
                            radius = size.width * 0.45f,
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.22f),
                        radius = size.width * 0.45f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowPositive, Color.Transparent),
                            center = Offset(size.width * 0.26f, size.height * 0.85f),
                            radius = size.width * 0.42f,
                        ),
                        center = Offset(size.width * 0.26f, size.height * 0.85f),
                        radius = size.width * 0.42f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowNegative, Color.Transparent),
                            center = Offset(size.width * 0.82f, size.height * 0.78f),
                            radius = size.width * 0.42f,
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.78f),
                        radius = size.width * 0.42f,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerLowest.copy(alpha = if (valryColors.isDark) 0.78f else 0.90f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(valryColors.positiveContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SouthWest,
                                        contentDescription = null,
                                        tint = valryColors.positive,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = tr("Gaji Bulanan", "Monthly Salary"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "+Rp 4,5jt",
                                style = numericType.labelMetric,
                                color = valryColors.positive,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerLowest.copy(alpha = if (valryColors.isDark) 0.78f else 0.90f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(valryColors.negativeContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Coffee,
                                        contentDescription = null,
                                        tint = valryColors.negative,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = tr("Kopi & Makan", "Coffee & Lunch"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "-Rp 185rb",
                                style = numericType.labelMetric,
                                color = valryColors.negative,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(valryColors.positive.copy(alpha = if (valryColors.isDark) 0.42f else 0.34f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colorScheme.primary.copy(alpha = if (valryColors.isDark) 0.46f else 0.36f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(valryColors.negative.copy(alpha = if (valryColors.isDark) 0.44f else 0.34f)),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val fabInteraction = remember { MutableInteractionSource() }
                val fabIconRotate by animateFloatAsState(
                    targetValue = if (fabPulseTick % 2 == 1) 45f else 0f,
                    animationSpec = MotionSpecs.SnappySpring,
                    label = "preview_fab_rotate",
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .hazeGlass(
                            input = backdropInput,
                            style = fabStyle,
                            interactionSource = fabInteraction,
                            interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                            interactionTransformPivot = GlassTransformPivot.Pointer,
                            interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                        )
                        .tactilePress(withHaptic = true) {
                            fabPulseTick += 1
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Preview tombol tambah"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                rotationZ = fabIconRotate
                            },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
                        .padding(4.dp)
                        .selectableGroup(),
                ) {
                    val tabs = ValryTab.entries
                    val selectedIndex = tabs.indexOf(previewTab).coerceAtLeast(0)
                    val leadAnim = remember { Animatable(selectedIndex.toFloat()) }
                    val trailAnim = remember { Animatable(selectedIndex.toFloat()) }

                    LaunchedEffect(selectedIndex, animationsEnabled) {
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
                                val pillRadiusPx = 20.dp.toPx()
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
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = tab == previewTab
                            val iconTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    colorScheme.onSecondaryContainer
                                } else if (valryColors.isDark) {
                                    colorScheme.onSurface.copy(alpha = 0.85f)
                                } else {
                                    colorScheme.onSurface
                                },
                                animationSpec = MotionSpecs.gentleSpring(),
                                label = "preview_tab_tint",
                            )
                            val tabInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(20.dp))
                                    .selectable(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            previewTab = tab
                                        },
                                        role = Role.Tab,
                                        interactionSource = tabInteraction,
                                        indication = LocalIndication.current,
                                    )
                                    .semantics {
                                        contentDescription = tab.localizedLabel(lang)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
