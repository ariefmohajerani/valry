package com.valry.app.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.ui.navigation.rememberTintedLiquidGlassStyle
import com.valry.app.ui.navigation.resolveActionGlassSpec
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
internal data class WalletCardSurfacePalette(
    val background: Color,
    val content: Color,
    val mutedContent: Color,
    val badgeContainer: Color,
    val borderColor: Color,
    val scrimPillBackground: Color,
    val scrimPillBorder: Color,
    val insufficientPillBackground: Color,
    val insufficientPillContent: Color,
)

internal fun resolveWalletCardSurface(
    colorKey: String,
    isDark: Boolean,
): WalletCardSurfacePalette {
    val base = CategoryCatalog.colorFor(colorKey).accentLight
    val fill = if (isDark) lerp(base, Color.Black, 0.08f) else base
    return WalletCardSurfacePalette(
        background = fill,
        content = Color.White,
        mutedContent = Color.White.copy(alpha = 0.86f),
        badgeContainer = Color.White.copy(alpha = 0.22f),
        borderColor = Color.White.copy(alpha = 0.22f),
        scrimPillBackground = Color.Black.copy(alpha = 0.26f),
        scrimPillBorder = Color.White.copy(alpha = 0.26f),
        insufficientPillBackground = Color(0xFFFFE6E2),
        insufficientPillContent = Color(0xFF8A1C14),
    )
}

internal fun resolveWalletTypeLabel(
    iconKey: String,
    language: ValryLanguage,
): String {
    val option = CategoryCatalog.walletIcons.firstOrNull { it.key == iconKey }
        ?: CategoryCatalog.walletIcons.first()
    return option.localizedLabel(language)
}

@Immutable
internal data class StackCardSlotMetrics(
    val yDp: Float,
    val scale: Float,
    val isExpanded: Boolean,
    val isFrontCollapsed: Boolean,
    val showCompactFooter: Boolean,
)

@Immutable
internal data class StackLayoutResult(
    val slots: List<StackCardSlotMetrics>,
    val totalHeightDp: Float,
)

@Immutable
internal data class FanCardPose(
    val diff: Float,
    val translationXDp: Float,
    val translationYDp: Float,
    val scale: Float,
    val rotationZ: Float,
    val cardAlpha: Float,
    val contentAlpha: Float,
    val zIndex: Float,
)

internal object WalletStackLayoutMath {
    fun computeVerticalStackLayout(
        count: Int,
        expandedIndex: Int,
        drawerHeightDp: Float,
        cardHeightDp: Float = 148f,
        restTopDp: Float = 6f,
        restStepDp: Float = 64f,
        aboveStepDp: Float = 50f,
        belowStepDp: Float = 52f,
        drawerGapDp: Float = 8f,
        belowGapDp: Float = 12f,
    ): StackLayoutResult {
        if (count <= 0) {
            return StackLayoutResult(slots = emptyList(), totalHeightDp = 0f)
        }

        val hasExpanded = expandedIndex in 0 until count
        if (!hasExpanded) {
            val slots = List(count) { i ->
                val scale = if (count == 1) 1f else 0.976f + (i.toFloat() / (count - 1)) * 0.024f
                StackCardSlotMetrics(
                    yDp = restTopDp + i * restStepDp,
                    scale = scale,
                    isExpanded = false,
                    isFrontCollapsed = i == count - 1,
                    showCompactFooter = false,
                )
            }
            val totalHeight = restTopDp + (count - 1) * restStepDp + cardHeightDp + 8f
            return StackLayoutResult(slots = slots, totalHeightDp = totalHeight)
        }

        val k = expandedIndex
        val activeTop = if (k == 0) 2f else k * aboveStepDp + 4f
        val activeBottom = activeTop + cardHeightDp + drawerGapDp + drawerHeightDp
        val slots = List(count) { i ->
            when {
                i < k -> StackCardSlotMetrics(
                    yDp = i * aboveStepDp,
                    scale = 0.976f + (i.toFloat() / (count - 1).coerceAtLeast(1)) * 0.020f,
                    isExpanded = false,
                    isFrontCollapsed = false,
                    showCompactFooter = false,
                )
                i == k -> StackCardSlotMetrics(
                    yDp = activeTop,
                    scale = 1f,
                    isExpanded = true,
                    isFrontCollapsed = false,
                    showCompactFooter = false,
                )
                else -> StackCardSlotMetrics(
                    yDp = activeBottom + belowGapDp + (i - k - 1) * belowStepDp,
                    scale = 0.984f + ((i - k).toFloat() / (count - k).coerceAtLeast(1)) * 0.016f,
                    isExpanded = false,
                    isFrontCollapsed = false,
                    showCompactFooter = i == count - 1,
                )
            }
        }
        val totalHeight = if (k == count - 1) {
            activeBottom + 12f
        } else {
            activeBottom + belowGapDp + (count - k - 2) * belowStepDp + cardHeightDp + 12f
        }
        return StackLayoutResult(slots = slots, totalHeightDp = totalHeight)
    }

    fun wrapFanDiff(
        cardIndex: Int,
        continuousPos: Float,
        count: Int,
    ): Float {
        if (count <= 1) return 0f
        if (count == 2) {
            return (cardIndex.toFloat() - continuousPos).coerceIn(-1f, 1f)
        }
        var d = ((cardIndex - continuousPos) % count + count) % count
        if (d > count / 2f) {
            d -= count
        }
        return d
    }

    fun computeFanCardPose(
        cardIndex: Int,
        continuousPos: Float,
        count: Int,
    ): FanCardPose {
        val diff = wrapFanDiff(cardIndex, continuousPos, count)
        val d = diff.coerceIn(-2f, 2f)
        val ad = abs(d)
        return if (ad <= 1f) {
            FanCardPose(
                diff = diff,
                translationXDp = d * 36f,
                translationYDp = ad * 5f,
                scale = 1f - ad * 0.10f,
                rotationZ = d * 3.8f,
                cardAlpha = 1f - ad * 0.06f,
                contentAlpha = (1f - ad * 1.85f).coerceIn(0f, 1f),
                zIndex = if (ad < 0.45f) 30f else 20f,
            )
        } else {
            val sign = if (d >= 0f) 1f else -1f
            val t = (ad - 1f).coerceAtMost(1f)
            FanCardPose(
                diff = diff,
                translationXDp = sign * (36f - t * 14f),
                translationYDp = 5f + t * 5f,
                scale = 0.90f - t * 0.09f,
                rotationZ = sign * (3.8f - t * 1.8f),
                cardAlpha = (0.94f * (1f - t * 1.35f)).coerceAtLeast(0f),
                contentAlpha = 0f,
                zIndex = 10f,
            )
        }
    }
}

@Composable
internal fun WalletBrandCardScrimPill(
    text: String,
    palette: WalletCardSurfacePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(100.dp),
        color = palette.scrimPillBackground,
        border = BorderStroke(1.dp, palette.scrimPillBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun WalletBrandCardHeaderRow(
    walletId: Long,
    walletName: String,
    walletTypeLabel: String,
    iconKey: String,
    palette: WalletCardSurfacePalette,
    badgeSize: Dp = 36.dp,
    nameAlpha: Float = 1f,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(walletExpressiveShape(walletId = walletId, fallbackSeed = walletName.ifBlank { iconKey }))
                    .background(palette.badgeContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconFor(iconKey),
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(badgeSize * 0.52f),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = walletName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.content.copy(alpha = nameAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = walletTypeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}

@Composable
internal fun LiquidGlassSheetSaveButton(
    text: String,
    enabled: Boolean,
    hazeState: HazeState,
    glassIntensity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val colorScheme = MaterialTheme.colorScheme
    val quantizedIntensity = remember(glassIntensity) {
        (glassIntensity.coerceIn(0f, 1f) * 100f).roundToInt() / 100f
    }

    if (!enabled || quantizedIntensity <= 0.01f) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val backdropInput = remember(hazeState) { HazeInput.Backdrop(hazeState) }
    val shape = remember {
        ContinuousRoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp,
            bottomStart = 24.dp,
        )
    }
    val actionSpec = remember(quantizedIntensity, isDark) {
        val base = resolveActionGlassSpec(intensity = quantizedIntensity, isDark = isDark)
        base.copy(
            backdropAlpha = base.backdropAlpha.coerceAtLeast(0.84f),
            tintAlpha = base.tintAlpha.coerceAtLeast(0.84f),
        )
    }
    val glassStyle = rememberTintedLiquidGlassStyle(
        shape = shape,
        containerBaseColor = colorScheme.primary,
        tintBaseColor = colorScheme.primary,
        spec = actionSpec,
        isDark = isDark,
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .hazeGlass(
                input = backdropInput,
                style = glassStyle,
                interactionSource = interactionSource,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Pointer,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
            )
            .clip(shape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = true,
                onClick = onClick,
            )
            .semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}
