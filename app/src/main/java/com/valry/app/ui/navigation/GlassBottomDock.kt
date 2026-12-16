package com.valry.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.SurfaceProfile
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer
import dev.chrisbanes.haze.glass.material3.material3

@Composable
fun GlassBottomDock(
    hazeState: HazeState,
    selectedTab: ValryTab,
    onSelectTab: (ValryTab) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val valryColors = ValryThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val backdropInput = remember(hazeState) { HazeInput.Backdrop(hazeState) }

    val dockShape = remember {
        ContinuousRoundedCornerShape(
            topStart = 32.dp,
            topEnd = 32.dp,
            bottomEnd = 32.dp,
            bottomStart = 32.dp,
        )
    }

    val dockBaseStyle = GlassStyle.regular.material3(
        containerColor = colorScheme.surface.copy(alpha = if (valryColors.isDark) 0.42f else 0.56f),
        tint = valryColors.glassTint,
    )
    val dockStyle = remember(dockBaseStyle, dockShape) {
        dockBaseStyle.then {
            shape(dockShape)
            surfaceProfile(SurfaceProfile.Squircle)
            optics(
                GlassOptics.regular.copy(
                    refractionStrength = 0.78f,
                    refractionDisplacement = 28.dp,
                ),
            )
            chromaticAberrationStrength(0.12f)
        }
    }

    val orbBaseStyle = GlassStyle.regular.material3(
        containerColor = colorScheme.primary.copy(alpha = 0.78f),
        tint = colorScheme.primary.copy(alpha = 0.22f),
    )
    val orbStyle = remember(orbBaseStyle) {
        orbBaseStyle.then {
            shape(CircleShape)
            optics(
                GlassOptics.regular.copy(
                    refractionStrength = 0.84f,
                    refractionDisplacement = 24.dp,
                ),
            )
            chromaticAberrationStrength(0.14f)
            hovered {
                lightingIntensity(0.35f)
                refractionMultiplier(1.02f)
            }
            focused {
                lightingIntensity(0.5f)
                whitePointDelta(0.03f)
            }
            pressed {
                lightingIntensity(0.95f)
                refractionMultiplier(1.08f)
                whitePointDelta(0.04f)
                scale(0.95f)
            }
        }
    }
    val orbInteractionSource = remember { MutableInteractionSource() }

    // Zero mergeDistance shares Haze's stage graph without blending the jade CTA tint into the tab capsule.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .hazeGlassContainer(mergeDistance = 0.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .hazeGlass(
                    input = backdropInput,
                    style = dockStyle,
                    interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                )
                .clip(dockShape)
                .padding(5.dp)
                .selectableGroup(),
        ) {
            val tabs = ValryTab.entries
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = MotionSpecs.spatialSpring(),
                label = "dock_indicator_offset",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(27.dp))
                    .background(
                        colorScheme.primaryContainer.copy(alpha = 0.86f),
                    ),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            colorScheme.onPrimaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        animationSpec = MotionSpecs.gentleSpring(),
                        label = "dock_tab_color",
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
                            modifier = Modifier.size(21.dp),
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
                .hazeGlass(
                    input = backdropInput,
                    style = orbStyle,
                    interactionSource = orbInteractionSource,
                    interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                    interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
                )
                .clip(CircleShape)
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
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
