package com.valry.app

import com.valry.app.ui.home.components.SwipeDeleteMechanics
import com.valry.app.ui.navigation.resolveActionGlassSpec
import com.valry.app.ui.navigation.resolveDockGlassSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassAndSwipeMechanicsTest {

    @Test
    fun dockGlassSpecStaysWithinHazeBoundsAndAdaptsDarkAndLightModes() {
        val sampleIntensities = listOf(-0.5f, 0f, 0.22f, 0.52f, 0.78f, 0.84f, 1f, 1.5f)
        for (dark in listOf(false, true)) {
            for (intensity in sampleIntensities) {
                val spec = resolveDockGlassSpec(intensity = intensity, isDark = dark)
                assertTrue(spec.blurRadiusDp >= 0f && spec.blurRadiusDp.isFinite())
                assertTrue(spec.refractionStrength in 0f..1f)
                assertTrue(spec.refractionDisplacementDp >= 0f && spec.refractionDisplacementDp.isFinite())
                assertTrue(spec.edgeWidthDp >= 0f && spec.edgeWidthDp.isFinite())
                assertTrue(spec.refractionHeightFraction in 0f..1f)
                assertTrue(spec.refractionFoldStrength in 0f..1f)
                assertTrue(spec.refractionDetailIntensity in 0f..1f)
                assertTrue(spec.depth in 0f..1f)
                assertTrue(spec.chromaticAberrationStrength in 0f..1f)
                assertTrue(spec.backdropAlpha in 0f..1f)
                assertTrue(spec.tintAlpha in 0f..1f)
                assertTrue(spec.whitePoint in -1f..1f)
                assertTrue(spec.contrast in -1f..1f)
                assertTrue(spec.chromaMultiplier in 0f..2f)
                assertTrue(spec.specularIntensity in 0f..1f)
                assertTrue(spec.ambientResponse in 0f..1f)
                assertTrue(spec.edgeShadowAlpha in 0f..1f)
                assertTrue(spec.rimIntensity in 0f..1f)
                assertTrue(spec.rimWidthDp >= 0f && spec.rimWidthDp.isFinite())
                assertTrue(spec.rimSides in 0f..1f)
                assertTrue(spec.outlineAlpha in 0f..1f)
                assertTrue(spec.outlineTopBottom in 0f..1f)

                if (dark) {
                    assertTrue(spec.whitePoint < 0f)
                } else {
                    assertTrue(spec.whitePoint >= 0f)
                }
            }
        }

        val darkFrosted = resolveDockGlassSpec(intensity = 0.22f, isDark = true)
        val darkCrystal = resolveDockGlassSpec(intensity = 0.84f, isDark = true)
        assertTrue(darkCrystal.blurRadiusDp < darkFrosted.blurRadiusDp)
        assertTrue(darkCrystal.refractionStrength > darkFrosted.refractionStrength)
        assertTrue(darkCrystal.refractionDetailIntensity > darkFrosted.refractionDetailIntensity)
        assertTrue(darkCrystal.tintAlpha < darkFrosted.tintAlpha)
    }

    @Test
    fun actionGlassSpecAdaptsToThemeModeAndIntensity() {
        val sampleIntensities = listOf(-0.3f, 0f, 0.22f, 0.56f, 0.84f, 1f, 1.4f)
        for (dark in listOf(false, true)) {
            for (intensity in sampleIntensities) {
                val spec = resolveActionGlassSpec(intensity = intensity, isDark = dark)
                assertTrue(spec.blurRadiusDp >= 0f && spec.blurRadiusDp.isFinite())
                assertTrue(spec.refractionStrength in 0f..1f)
                assertTrue(spec.refractionDisplacementDp >= 0f && spec.refractionDisplacementDp.isFinite())
                assertTrue(spec.edgeWidthDp >= 0f && spec.edgeWidthDp.isFinite())
                assertTrue(spec.refractionHeightFraction in 0f..1f)
                assertTrue(spec.refractionFoldStrength in 0f..1f)
                assertTrue(spec.refractionDetailIntensity in 0f..1f)
                assertTrue(spec.depth in 0f..1f)
                assertTrue(spec.chromaticAberrationStrength in 0f..1f)
                assertTrue(spec.backdropAlpha in 0f..1f)
                assertTrue(spec.tintAlpha in 0f..1f)
                assertTrue(spec.whitePoint in -1f..1f)
                assertTrue(spec.contrast in -1f..1f)
                assertTrue(spec.chromaMultiplier in 0f..2f)
                assertTrue(spec.specularIntensity in 0f..1f)
                assertTrue(spec.ambientResponse in 0f..1f)
                assertTrue(spec.edgeShadowAlpha in 0f..1f)
                assertTrue(spec.rimIntensity in 0f..1f)
                assertTrue(spec.rimWidthDp >= 0f && spec.rimWidthDp.isFinite())
                assertTrue(spec.rimSides in 0f..1f)
                assertTrue(spec.outlineAlpha in 0f..1f)

                if (dark) {
                    assertTrue(spec.whitePoint < 0f)
                } else {
                    assertTrue(spec.whitePoint >= 0f)
                }
            }
        }

        val lightFrosted = resolveActionGlassSpec(intensity = 0.22f, isDark = false)
        val lightCrystal = resolveActionGlassSpec(intensity = 0.84f, isDark = false)
        assertTrue(lightCrystal.blurRadiusDp < lightFrosted.blurRadiusDp)
        assertTrue(lightCrystal.refractionStrength > lightFrosted.refractionStrength)
        assertTrue(lightCrystal.backdropAlpha < lightFrosted.backdropAlpha)
        assertTrue(lightCrystal.tintAlpha < lightFrosted.tintAlpha)
    }

    @Test
    fun swipeDeleteRequiresDeepSwipeAndComputesSwallowTargetCorrectly() {
        val rowWidth = 1000f
        assertFalse(SwipeDeleteMechanics.nextArmedState(currentlyArmed = false, offsetPx = -150f, rowWidthPx = rowWidth))
        assertFalse(SwipeDeleteMechanics.nextArmedState(currentlyArmed = false, offsetPx = -400f, rowWidthPx = rowWidth))
        assertFalse(SwipeDeleteMechanics.nextArmedState(currentlyArmed = false, offsetPx = -600f, rowWidthPx = rowWidth))

        assertTrue(SwipeDeleteMechanics.nextArmedState(currentlyArmed = false, offsetPx = -680f, rowWidthPx = rowWidth))
        assertTrue(SwipeDeleteMechanics.nextArmedState(currentlyArmed = true, offsetPx = -650f, rowWidthPx = rowWidth))
        assertFalse(SwipeDeleteMechanics.nextArmedState(currentlyArmed = true, offsetPx = -600f, rowWidthPx = rowWidth))

        val dampedOffset = SwipeDeleteMechanics.applyDragDelta(
            currentOffsetPx = -760f,
            deltaPx = -100f,
            rowWidthPx = rowWidth,
        )
        assertEquals(-788f, dampedOffset, 0.01f)

        val cappedOffset = SwipeDeleteMechanics.applyDragDelta(
            currentOffsetPx = -850f,
            deltaPx = -200f,
            rowWidthPx = rowWidth,
        )
        assertEquals(-860f, cappedOffset, 0.01f)

        val releaseOffset = -720f
        val binCenterFromRight = 90f
        assertEquals(
            releaseOffset,
            SwipeDeleteMechanics.swallowTranslationX(releaseOffset, rowWidth, binCenterFromRight, progress = 0f),
            0.01f,
        )
        assertEquals(
            410f,
            SwipeDeleteMechanics.swallowTranslationX(releaseOffset, rowWidth, binCenterFromRight, progress = 1f),
            0.01f,
        )
    }
}
