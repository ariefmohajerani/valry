package com.valry.app.core.designsystem.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.theme.ValryThemeTokens

@Stable
data class LiquidBackdropState(
    val layer: GraphicsLayer,
    val hostPositionInRoot: Offset,
)

val LocalLiquidBackdrop = staticCompositionLocalOf<LiquidBackdropState?> { null }

/**
 * Two-sibling-layer host preventing recursive GraphicsLayer draws.
 * Bottom sibling captures screen content into [backdropLayer];
 * Top sibling overlays read [LocalLiquidBackdrop] and sample the offset-translated backdrop.
 */
@Composable
fun LiquidGlassHost(
    modifier: Modifier = Modifier,
    overlays: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdropLayer = rememberGraphicsLayer()
    var hostPosition by remember { mutableStateOf(Offset.Zero) }
    val backdropState = remember(backdropLayer, hostPosition) {
        LiquidBackdropState(
            layer = backdropLayer,
            hostPositionInRoot = hostPosition,
        )
    }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            hostPosition = coords.positionInRoot()
        },
    ) {
        // Layer 1 (Bottom sibling): Main scrollable screen content recorded into backdropLayer
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    backdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropLayer)
                },
            content = content,
        )

        // Layer 2 (Top sibling): Floating Liquid Glass overlays
        CompositionLocalProvider(LocalLiquidBackdrop provides backdropState) {
            Box(
                modifier = Modifier.matchParentSize(),
                content = overlays,
            )
        }
    }
}

private const val LIQUID_RIM_AGSL = """
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uIsDark;

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0, 1.0));
    float radius = clamp(uCornerRadius, 1.0, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float2 q = abs(p) - halfSize + float2(radius, radius);
    float dist = length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - radius;

    float innerDist = max(-dist, 0.0);
    float rimBand = smoothstep(5.5, 0.0, innerDist);

    float2 normPos = p / halfSize;
    float diagLight = clamp(0.5 - 0.55 * (normPos.x * 0.65 + normPos.y * 0.75), 0.0, 1.0);
    float sheenIntensity = (uIsDark > 0.5) ? 0.09 : 0.22;
    float rimScale = (uIsDark > 0.5) ? 0.42 : 0.85;

    float sheenBand = smoothstep(0.60, 1.0, diagLight) * sheenIntensity;
    float rimStrength = rimBand * (0.12 + 0.34 * diagLight) * rimScale;

    float alpha = clamp(sheenBand + rimStrength, 0.0, 0.42);
    return half4(half3(alpha), half(alpha));
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberLiquidRimShader(): RuntimeShader {
    return remember { RuntimeShader(LIQUID_RIM_AGSL) }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadiusHint: Dp = 28.dp,
    blurRadius: Dp = 24.dp,
    elevation: Dp = 14.dp,
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassColors = ValryThemeTokens.colors
    val density = LocalDensity.current
    val backdropState = LocalLiquidBackdrop.current
    val supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null
    val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val blurPx = with(density) { blurRadius.toPx() }
    val cornerPx = with(density) { cornerRadiusHint.toPx() }

    var surfacePosition by remember { mutableStateOf(Offset.Zero) }
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

    val resolvedTint = tintColor ?: if (supportsHardwareBlur) {
        glassColors.glassTint
    } else {
        glassColors.glassFallbackTint
    }

    val specularBorderBrush = remember(glassColors.glassBorderTop, glassColors.glassBorderBottom) {
        Brush.linearGradient(
            colors = listOf(
                glassColors.glassBorderTop,
                glassColors.glassBorderBottom,
                glassColors.glassBorderTop.copy(alpha = glassColors.glassBorderTop.alpha * 0.55f),
            ),
        )
    }

    val fallbackSheenBrush = remember(glassColors.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glassColors.isDark) 0.10f else 0.32f),
                Color.Transparent,
            ),
        )
    }

    val agslShader = if (supportsAgsl) rememberLiquidRimShader() else null

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = glassColors.glassShadow,
                spotColor = glassColors.glassShadow,
            )
            .clip(shape)
            .onGloballyPositioned { coords ->
                surfacePosition = coords.positionInRoot()
                surfaceSize = coords.size
            },
    ) {
        // Real-time blurred backdrop slice (API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                        }
                    }
                    .drawBehind {
                        val layer = backdropState.layer
                        if (layer.size.width > 0 && layer.size.height > 0) {
                            val dx = -(surfacePosition.x - backdropState.hostPositionInRoot.x)
                            val dy = -(surfacePosition.y - backdropState.hostPositionInRoot.y)
                            translate(left = dx, top = dy) {
                                drawLayer(layer)
                            }
                        }
                    },
            )
        }

        // Translucent adaptive M3 glass tint
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(resolvedTint),
        )

        // AGSL RuntimeShader optical rim & specular sheen (API 33+) or gradient fallback (API 26-32)
        if (agslShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        if (size.width > 0f && size.height > 0f) {
                            agslShader.setFloatUniform("uSize", size.width, size.height)
                            agslShader.setFloatUniform("uCornerRadius", cornerPx)
                            agslShader.setFloatUniform(
                                "uIsDark",
                                if (glassColors.isDark) 1f else 0f,
                            )
                            drawRect(brush = ShaderBrush(agslShader))
                        }
                    },
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fallbackSheenBrush),
            )
        }

        // Crisp 1.dp diagonal specular rim + Foreground content
        Box(
            modifier = Modifier
                .border(width = 1.dp, brush = specularBorderBrush, shape = shape),
            content = content,
        )
    }
}
