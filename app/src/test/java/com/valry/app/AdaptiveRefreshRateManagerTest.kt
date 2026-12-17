package com.valry.app

import com.valry.app.core.util.AdaptiveRefreshRateManager
import com.valry.app.core.util.DisplayModeCandidate
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveRefreshRateManagerTest {

    private val mode60Fhd = DisplayModeCandidate(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f)
    private val mode90Fhd = DisplayModeCandidate(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 90f)
    private val mode120Fhd = DisplayModeCandidate(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f)
    private val mode144Qhd = DisplayModeCandidate(modeId = 4, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 144f)

    @Test
    fun `selects highest matching-resolution refresh rate when uncapped`() {
        val selected = AdaptiveRefreshRateManager.selectAdaptiveDisplayModeId(
            activeMode = mode60Fhd,
            supportedModes = listOf(mode60Fhd, mode90Fhd, mode120Fhd, mode144Qhd),
            isPowerSaveMode = false,
            userMaxRefreshRateHz = null,
        )
        assertEquals(3, selected)
    }

    @Test
    fun `respects 90hz user cap on 120hz panel`() {
        val selected = AdaptiveRefreshRateManager.selectAdaptiveDisplayModeId(
            activeMode = mode60Fhd,
            supportedModes = listOf(mode60Fhd, mode90Fhd, mode120Fhd),
            isPowerSaveMode = false,
            userMaxRefreshRateHz = 90f,
        )
        assertEquals(2, selected)
    }

    @Test
    fun `respects 60hz user setting by keeping system default mode`() {
        val selected = AdaptiveRefreshRateManager.selectAdaptiveDisplayModeId(
            activeMode = mode60Fhd,
            supportedModes = listOf(mode60Fhd, mode90Fhd, mode120Fhd),
            isPowerSaveMode = false,
            userMaxRefreshRateHz = 60f,
        )
        assertEquals(0, selected)
    }

    @Test
    fun `respects battery saver mode by returning system default mode`() {
        val selected = AdaptiveRefreshRateManager.selectAdaptiveDisplayModeId(
            activeMode = mode120Fhd,
            supportedModes = listOf(mode60Fhd, mode90Fhd, mode120Fhd),
            isPowerSaveMode = true,
            userMaxRefreshRateHz = 120f,
        )
        assertEquals(0, selected)
    }

    @Test
    fun `ignores higher refresh modes from different physical resolution`() {
        val selected = AdaptiveRefreshRateManager.selectAdaptiveDisplayModeId(
            activeMode = mode60Fhd,
            supportedModes = listOf(mode60Fhd, mode144Qhd),
            isPowerSaveMode = false,
            userMaxRefreshRateHz = null,
        )
        assertEquals(0, selected)
    }
}
