package com.valry.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

internal enum class CurrencyTokenKind {
    SIGN,
    PREFIX_RP,
    DIGIT,
    SEPARATOR,
}

internal data class CurrencyGlyphToken(
    val id: String,
    val text: String,
    val kind: CurrencyTokenKind,
)

internal fun buildCurrencyGlyphTokens(formattedText: String): List<CurrencyGlyphToken> {
    if (formattedText.isEmpty()) return emptyList()

    val tokens = ArrayList<CurrencyGlyphToken>(formattedText.length)
    var index = 0

    if (formattedText[0] == '-' || formattedText[0] == '+') {
        tokens += CurrencyGlyphToken(
            id = "sign",
            text = formattedText[0].toString(),
            kind = CurrencyTokenKind.SIGN,
        )
        index = 1
    }

    if (formattedText.startsWith("Rp ", startIndex = index)) {
        tokens += CurrencyGlyphToken(
            id = "rp",
            text = "Rp ",
            kind = CurrencyTokenKind.PREFIX_RP,
        )
        index += 3
    } else if (formattedText.startsWith("Rp", startIndex = index)) {
        tokens += CurrencyGlyphToken(
            id = "rp",
            text = "Rp",
            kind = CurrencyTokenKind.PREFIX_RP,
        )
        index += 2
    }

    val numericPart = formattedText.substring(index)
    val totalSeps = numericPart.count { it == '.' || it == ',' }
    var digitIdx = 0
    var sepSeen = 0

    for (ch in numericPart) {
        if (ch == '.' || ch == ',') {
            val rank = totalSeps - sepSeen
            sepSeen++
            tokens += CurrencyGlyphToken(
                id = "sep_$rank",
                text = ch.toString(),
                kind = CurrencyTokenKind.SEPARATOR,
            )
        } else {
            tokens += CurrencyGlyphToken(
                id = "d_$digitIdx",
                text = ch.toString(),
                kind = CurrencyTokenKind.DIGIT,
            )
            digitIdx++
        }
    }

    return tokens
}

private class AnimatedGlyphState(
    val id: String,
    val kind: CurrencyTokenKind,
    var currentText: String,
    var outgoingText: String? = null,
    var targetWidth: Float = 0f,
    var localX: Float = 0f,
    var vLocalX: Float = 0f,
    var targetLocalX: Float = 0f,
    var visualWidth: Float = 0f,
    var vVisualWidth: Float = 0f,
    var enterProgress: Float = 1f,
    var vEnterProgress: Float = 0f,
    var alpha: Float = 1f,
    var vAlpha: Float = 0f,
    var rollProgress: Float = 1f,
    var vRollProgress: Float = 0f,
    var rollDirection: Int = 1,
    var rollDelaySec: Float = 0f,
    var enterDelaySec: Float = 0f,
    var isExiting: Boolean = false,
)

private class CurrencyEngineState(
    var previousAmount: Long = 0L,
    var hasInitialized: Boolean = false,
    var lastFormattedText: String = "",
    var renderOrder: MutableList<AnimatedGlyphState> = mutableListOf(),
    var fitScale: Float = 1f,
    var vFitScale: Float = 0f,
    var targetFitScale: Float = 1f,
    var containerWidthPx: Float = 0f,
)

@Composable
fun FluidCurrencyDisplay(
    amount: Long,
    formattedText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlignCenter: Boolean = true,
    isHidden: Boolean = false,
    hiddenMaskText: String = "Rp ••••••",
    hiddenContentDescription: String = "Nominal disembunyikan",
) {
    val resolvedStyle = remember(style) {
        style.copy(fontFeatureSettings = "tnum")
    }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val displayFormattedText = if (isHidden) hiddenMaskText else formattedText

    val layoutCache = remember(textMeasurer, resolvedStyle) {
        HashMap<String, TextLayoutResult>()
    }
    fun measureToken(text: String): TextLayoutResult {
        return layoutCache.getOrPut(text) {
            textMeasurer.measure(text = text, style = resolvedStyle, maxLines = 1, softWrap = false)
        }
    }

    val sampleLayout = remember(textMeasurer, resolvedStyle) {
        measureToken("Rp 0")
    }
    val lineHeightPx = sampleLayout.size.height.toFloat().coerceAtLeast(1f)
    val lineHeightDp = with(density) { sampleLayout.size.height.toDp() }

    val engine = remember { CurrencyEngineState() }
    var animationGeneration by remember { mutableIntStateOf(0) }
    var previousFormatted by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var drawTick by remember { mutableIntStateOf(0) }

    val activeTokens = remember(displayFormattedText) { buildCurrencyGlyphTokens(displayFormattedText) }

    // Reconcile tokens whenever displayed text or amount changes
    val textChanged = engine.lastFormattedText != displayFormattedText || previousFormatted != amount
    if (textChanged) {
        previousFormatted = amount
        val totalDirection = when {
            !engine.hasInitialized -> 1
            amount > engine.previousAmount -> 1
            amount < engine.previousAmount -> -1
            else -> 1
        }
        engine.previousAmount = amount
        engine.lastFormattedText = displayFormattedText

        val existingById = engine.renderOrder.associateBy { it.id }

        if (!engine.hasInitialized || !animationsEnabled) {
            val nextOrder = ArrayList<AnimatedGlyphState>(activeTokens.size)
            var cursor = 0f
            for (token in activeTokens) {
                val width = measureToken(token.text).size.width.toFloat()
                val glyph = AnimatedGlyphState(
                    id = token.id,
                    kind = token.kind,
                    currentText = token.text,
                    targetWidth = width,
                    localX = cursor,
                    targetLocalX = cursor,
                    visualWidth = width,
                    enterProgress = 1f,
                    alpha = 1f,
                    rollProgress = 1f,
                )
                nextOrder += glyph
                cursor += width
            }
            engine.renderOrder = nextOrder
            engine.hasInitialized = true
            val widthPx = engine.containerWidthPx
            val fit = if (widthPx > 0f && cursor > widthPx) {
                (widthPx / cursor).coerceIn(0.45f, 1f)
            } else {
                1f
            }
            engine.targetFitScale = fit
            engine.fitScale = fit
            engine.vFitScale = 0f
        } else {
            val nextOrder = ArrayList<AnimatedGlyphState>(activeTokens.size + 4)
            val newTokenIds = activeTokens.asSequence().map { it.id }.toHashSet()
            val lastIndexBeforeExiting = HashMap<String, Int>()
            engine.renderOrder.forEachIndexed { idx, state ->
                if (state.id in newTokenIds) {
                    lastIndexBeforeExiting[state.id] = idx
                }
            }

            // Collect exiting glyphs sorted roughly by their prior visual placement
            val exitingGlyphs = engine.renderOrder.filter { it.id !in newTokenIds }
            var exitingPointer = 0

            fun appendExitingBefore(anchorId: String?, cursorSoFar: Float): Float {
                val anchorOldIdx = if (anchorId != null) lastIndexBeforeExiting[anchorId] ?: Int.MAX_VALUE else Int.MAX_VALUE
                var c = cursorSoFar
                while (exitingPointer < exitingGlyphs.size) {
                    val ex = exitingGlyphs[exitingPointer]
                    val exOldIdx = engine.renderOrder.indexOf(ex)
                    if (exOldIdx < anchorOldIdx) {
                        if (!ex.isExiting) {
                            ex.isExiting = true
                            ex.enterDelaySec = 0f
                            ex.rollDelaySec = 0f
                            ex.rollDirection = totalDirection
                        }
                        ex.targetWidth = 0f
                        ex.targetLocalX = c
                        c += ex.visualWidth
                        nextOrder += ex
                        exitingPointer++
                    } else {
                        break
                    }
                }
                return c
            }

            var enterBatchOrder = 0
            var maskRollOrder = 0
            var cursor = 0f

            for (token in activeTokens) {
                cursor = appendExitingBefore(token.id, cursor)
                val tokenWidth = measureToken(token.text).size.width.toFloat()
                val prev = existingById[token.id]
                if (prev != null) {
                    if (prev.currentText != token.text) {
                        prev.outgoingText = prev.currentText
                        prev.currentText = token.text
                        prev.rollProgress = 0f
                        prev.vRollProgress = 0f
                        val isPrivacyRoll = prev.outgoingText == "•" || token.text == "•"
                        if (isPrivacyRoll) {
                            prev.rollDirection = if (token.text == "•") 1 else -1
                            prev.rollDelaySec = (maskRollOrder++ * 0.012f).coerceAtMost(0.06f)
                        } else {
                            prev.rollDelaySec = 0f
                            val prevNum = prev.outgoingText?.firstOrNull()?.digitToIntOrNull()
                            val newNum = token.text.firstOrNull()?.digitToIntOrNull()
                            prev.rollDirection = when {
                                token.text == "0" && prev.id == "d_0" -> -1
                                engine.previousAmount > 0L && prevNum != null && newNum != null -> {
                                    if (totalDirection != 0) totalDirection else if (newNum >= prevNum) 1 else -1
                                }
                                else -> totalDirection
                            }
                        }
                    }
                    if (prev.isExiting) {
                        prev.isExiting = false
                        prev.enterDelaySec = 0f
                    }
                    prev.targetWidth = tokenWidth
                    prev.targetLocalX = cursor
                    cursor += prev.visualWidth
                    nextOrder += prev
                } else {
                    val delay = if (token.kind == CurrencyTokenKind.DIGIT) {
                        (enterBatchOrder++ * 0.018f).coerceAtMost(0.072f)
                    } else {
                        0f
                    }
                    val fresh = AnimatedGlyphState(
                        id = token.id,
                        kind = token.kind,
                        currentText = token.text,
                        targetWidth = tokenWidth,
                        localX = cursor,
                        targetLocalX = cursor,
                        visualWidth = 0f,
                        enterProgress = 0f,
                        alpha = 0f,
                        rollProgress = 1f,
                        rollDirection = if (token.text == "•") 1 else totalDirection,
                        enterDelaySec = delay,
                    )
                    nextOrder += fresh
                    cursor += fresh.visualWidth
                }
            }
            appendExitingBefore(null, cursor)
            engine.renderOrder = nextOrder
            animationGeneration++
        }
    }

    LaunchedEffect(animationGeneration, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect

        var lastNanos = 0L
        while (true) {
            val frameDone = withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    1f / 120f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(1f / 240f, 1f / 30f)
                }
                lastNanos = frameNanos

                // Recompute canonical cursor positions cleanly on every step
                var targetTotalWidth = 0f
                var cursor = 0f
                for (g in engine.renderOrder) {
                    g.targetLocalX = cursor
                    cursor += g.visualWidth
                    if (!g.isExiting) {
                        targetTotalWidth += g.targetWidth
                    }
                }

                val widthPx = engine.containerWidthPx
                engine.targetFitScale = if (widthPx > 0f && targetTotalWidth > widthPx) {
                    (widthPx / targetTotalWidth).coerceIn(0.45f, 1f)
                } else {
                    1f
                }

                var anyActive = false

                if (abs(engine.fitScale - engine.targetFitScale) > 0.001f || abs(engine.vFitScale) > 0.005f) {
                    val nextFit = stepSpring(
                        value = engine.fitScale,
                        velocity = engine.vFitScale,
                        target = engine.targetFitScale,
                        stiffness = 520f,
                        dampingRatio = 0.88f,
                        dt = dt,
                    )
                    engine.fitScale = nextFit.first
                    engine.vFitScale = nextFit.second
                    anyActive = true
                } else {
                    engine.fitScale = engine.targetFitScale
                    engine.vFitScale = 0f
                }

                for (g in engine.renderOrder) {
                    if (g.enterDelaySec > 0f) {
                        g.localX = g.targetLocalX
                        g.enterDelaySec = (g.enterDelaySec - dt).coerceAtLeast(0f)
                        anyActive = true
                        continue
                    }

                    val targetW = if (g.isExiting) 0f else g.targetWidth
                    val targetAlpha = if (g.isExiting) 0f else 1f
                    val targetEnter = if (g.isExiting) 0f else 1f

                    if (abs(g.visualWidth - targetW) > 0.25f || abs(g.vVisualWidth) > 1f) {
                        val nextW = stepSpring(
                            value = g.visualWidth,
                            velocity = g.vVisualWidth,
                            target = targetW,
                            stiffness = if (g.isExiting) 760f else 620f,
                            dampingRatio = if (g.isExiting) 0.94f else 0.86f,
                            dt = dt,
                        )
                        g.visualWidth = nextW.first.coerceAtLeast(0f)
                        g.vVisualWidth = nextW.second
                        anyActive = true
                    } else {
                        g.visualWidth = targetW
                        g.vVisualWidth = 0f
                    }

                    if (abs(g.localX - g.targetLocalX) > 0.25f || abs(g.vLocalX) > 1f) {
                        val nextX = stepSpring(
                            value = g.localX,
                            velocity = g.vLocalX,
                            target = g.targetLocalX,
                            stiffness = 620f,
                            dampingRatio = 0.88f,
                            dt = dt,
                        )
                        g.localX = nextX.first
                        g.vLocalX = nextX.second
                        anyActive = true
                    } else {
                        g.localX = g.targetLocalX
                        g.vLocalX = 0f
                    }

                    if (abs(g.enterProgress - targetEnter) > 0.002f || abs(g.vEnterProgress) > 0.01f) {
                        val nextE = stepSpring(
                            value = g.enterProgress,
                            velocity = g.vEnterProgress,
                            target = targetEnter,
                            stiffness = if (g.isExiting) 720f else 540f,
                            dampingRatio = if (g.isExiting) 0.92f else 0.78f,
                            dt = dt,
                        )
                        g.enterProgress = nextE.first
                        g.vEnterProgress = nextE.second
                        anyActive = true
                    } else {
                        g.enterProgress = targetEnter
                        g.vEnterProgress = 0f
                    }

                    if (abs(g.alpha - targetAlpha) > 0.003f || abs(g.vAlpha) > 0.01f) {
                        val nextA = stepSpring(
                            value = g.alpha,
                            velocity = g.vAlpha,
                            target = targetAlpha,
                            stiffness = 780f,
                            dampingRatio = 0.96f,
                            dt = dt,
                        )
                        g.alpha = nextA.first.coerceIn(0f, 1f)
                        g.vAlpha = nextA.second
                        anyActive = true
                    } else {
                        g.alpha = targetAlpha
                        g.vAlpha = 0f
                    }

                    if (g.outgoingText != null) {
                        if (g.rollDelaySec > 0f) {
                            g.rollDelaySec = (g.rollDelaySec - dt).coerceAtLeast(0f)
                            anyActive = true
                        } else if (abs(g.rollProgress - 1f) > 0.003f || abs(g.vRollProgress) > 0.01f) {
                            val nextR = stepSpring(
                                value = g.rollProgress,
                                velocity = g.vRollProgress,
                                target = 1f,
                                stiffness = 560f,
                                dampingRatio = 0.80f,
                                dt = dt,
                            )
                            g.rollProgress = nextR.first
                            g.vRollProgress = nextR.second
                            anyActive = true
                        } else {
                            g.rollProgress = 1f
                            g.vRollProgress = 0f
                            g.outgoingText = null
                        }
                    }
                }

                engine.renderOrder.removeAll { g ->
                    g.isExiting && g.alpha <= 0.005f && g.visualWidth <= 0.5f
                }

                drawTick++
                !anyActive
            }
            if (frameDone) break
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(lineHeightDp)
            .semantics {
                contentDescription = if (isHidden) hiddenContentDescription else formattedText
            },
    ) {
        // Read drawTick inside Canvas scope so state reads invalidate draw only (no recomposition)
        @Suppress("UNUSED_EXPRESSION")
        drawTick

        val firstContainerWidth = engine.containerWidthPx == 0f && size.width > 0f
        engine.containerWidthPx = size.width
        val totalTargetWidth = engine.renderOrder.fold(0f) { acc, g ->
            if (!g.isExiting) acc + g.targetWidth else acc
        }.coerceAtLeast(1f)
        if (firstContainerWidth && totalTargetWidth > size.width) {
            val initialFit = (size.width / totalTargetWidth).coerceIn(0.45f, 1f)
            engine.fitScale = initialFit
            engine.targetFitScale = initialFit
        }
        val totalRenderedWidth = engine.renderOrder.fold(0f) { acc, g -> acc + g.visualWidth }
            .coerceAtLeast(1f)
        val unclippedFit = if (size.width > 0f && !animationsEnabled) {
            (size.width / totalRenderedWidth).coerceIn(0.45f, 1f)
        } else {
            engine.fitScale
        }
        val activeScale = unclippedFit.coerceIn(0.45f, 1f)
        val originX = if (textAlignCenter) {
            ((size.width - totalRenderedWidth * activeScale) / 2f).coerceAtLeast(0f)
        } else {
            0f
        }

        val travelPx = lineHeightPx * 0.52f

        clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
            withTransform({
                translate(left = originX, top = 0f)
                scale(scaleX = activeScale, scaleY = activeScale, pivot = Offset(0f, size.height / 2f))
            }) {
                for (g in engine.renderOrder) {
                    val alpha = g.alpha.coerceIn(0f, 1f)
                    if (alpha <= 0.004f) continue

                    val currentLayout = measureToken(g.currentText)
                    val baseY = (size.height - currentLayout.size.height) / 2f

                    val enterOffsetY = if (g.isExiting) {
                        (1f - g.enterProgress) * (travelPx * 0.65f)
                    } else {
                        (1f - g.enterProgress) * (travelPx * 0.55f)
                    }

                    val outText = g.outgoingText
                    if (outText != null && g.rollProgress < 0.998f) {
                        val p = g.rollProgress.coerceIn(0f, 1.15f)
                        val dir = if (g.rollDirection >= 0) 1f else -1f
                        val outLayout = measureToken(outText)
                        val outY = baseY + enterOffsetY - dir * p * travelPx
                        val inY = baseY + enterOffsetY + dir * (1f - p) * travelPx

                        val outAlpha = (alpha * (1f - (p * 1.15f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
                        val inAlpha = (alpha * (p * 1.1f).coerceIn(0f, 1f)).coerceIn(0f, 1f)

                        if (outAlpha > 0.004f) {
                            drawText(
                                textLayoutResult = outLayout,
                                color = color.copy(alpha = color.alpha * outAlpha),
                                topLeft = Offset(g.localX, outY),
                            )
                        }
                        if (inAlpha > 0.004f) {
                            drawText(
                                textLayoutResult = currentLayout,
                                color = color.copy(alpha = color.alpha * inAlpha),
                                topLeft = Offset(g.localX, inY),
                            )
                        }
                    } else {
                        drawText(
                            textLayoutResult = currentLayout,
                            color = color.copy(alpha = color.alpha * alpha),
                            topLeft = Offset(g.localX, baseY + enterOffsetY),
                        )
                    }
                }
            }
        }
    }
}

private fun stepSpring(
    value: Float,
    velocity: Float,
    target: Float,
    stiffness: Float,
    dampingRatio: Float,
    dt: Float,
    subSteps: Int = 2,
): Pair<Float, Float> {
    val subDt = dt / subSteps
    val omega = sqrt(stiffness)
    val c = 2f * dampingRatio * omega
    var x = value
    var v = velocity
    repeat(subSteps) {
        val displacement = x - target
        val accel = -stiffness * displacement - c * v
        v += accel * subDt
        x += v * subDt
    }
    if (abs(PI.toFloat()) > 0f && !x.isFinite()) return target to 0f
    return x to v
}
