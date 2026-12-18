package com.valry.app

import com.valry.app.ui.home.HomeAnalyticsTab
import com.valry.app.ui.home.components.computeCashflowHeaderCollapseProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeHeaderCollapseTest {

    @Test
    fun `returns zero before summary card reaches handoff threshold`() {
        val farBelow = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 0,
            summaryItemIndex = 1,
            summaryItemOffsetPx = 120,
            summaryItemSizePx = 220,
        )
        val aboveThreshold = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 0,
            summaryItemIndex = 1,
            summaryItemOffsetPx = 30,
            summaryItemSizePx = 200,
        )
        assertEquals(0f, farBelow, 0.0001f)
        assertEquals(0f, aboveThreshold, 0.0001f)
    }

    @Test
    fun `starts gentle transition when summary card reaches top of viewport`() {
        val progress = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 1,
            summaryItemIndex = 1,
            summaryItemOffsetPx = 0,
            summaryItemSizePx = 200,
        )
        assertTrue(progress > 0f && progress < 0.3f)
    }

    @Test
    fun `increases monotonically while scrolling summary card off top`() {
        val early = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 1,
            summaryItemIndex = 1,
            summaryItemOffsetPx = -40,
            summaryItemSizePx = 200,
        )
        val mid = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 1,
            summaryItemIndex = 1,
            summaryItemOffsetPx = -100,
            summaryItemSizePx = 200,
        )
        val late = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 1,
            summaryItemIndex = 1,
            summaryItemOffsetPx = -180,
            summaryItemSizePx = 200,
        )

        assertTrue(early in 0f..1f)
        assertTrue(mid > 0f && mid < 1f)
        assertTrue(late >= mid && late <= 1f)
    }

    @Test
    fun `returns one once scrolled past summary card index`() {
        val progress = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 2,
            summaryItemIndex = 1,
            summaryItemOffsetPx = null,
            summaryItemSizePx = null,
        )
        assertEquals(1f, progress, 0.0001f)
    }

    @Test
    fun `handles zero or missing summary size safely within unit bounds`() {
        val progress = computeCashflowHeaderCollapseProgress(
            firstVisibleItemIndex = 1,
            summaryItemIndex = 1,
            summaryItemOffsetPx = -50,
            summaryItemSizePx = 0,
        )
        assertTrue(progress.isFinite() && progress in 0f..1f)
    }

    @Test
    fun `consolidated analytics switcher lists Trend before Category`() {
        assertEquals(listOf(HomeAnalyticsTab.TREND, HomeAnalyticsTab.CATEGORY), HomeAnalyticsTab.entries)
    }
}
