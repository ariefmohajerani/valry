package com.valry.app

import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.ui.wallet.WalletStackLayoutMath
import com.valry.app.ui.wallet.resolveWalletCardSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WalletCardStackMathTest {

    @Test
    fun verticalStack_emptyAndSingleWallet() {
        val empty = WalletStackLayoutMath.computeVerticalStackLayout(
            count = 0,
            expandedIndex = -1,
            drawerHeightDp = 160f,
        )
        assertTrue(empty.slots.isEmpty())
        assertEquals(0f, empty.totalHeightDp, 0.001f)

        val single = WalletStackLayoutMath.computeVerticalStackLayout(
            count = 1,
            expandedIndex = -1,
            drawerHeightDp = 160f,
        )
        assertEquals(1, single.slots.size)
        assertEquals(1f, single.slots[0].scale, 0.001f)
        assertTrue(single.slots[0].isFrontCollapsed)
        assertFalse(single.slots[0].isExpanded)
    }

    @Test
    fun verticalStack_collapsedOrderAndTotalHeight() {
        val res = WalletStackLayoutMath.computeVerticalStackLayout(
            count = 5,
            expandedIndex = -1,
            drawerHeightDp = 160f,
            cardHeightDp = 148f,
            restTopDp = 6f,
            restStepDp = 64f,
        )
        assertEquals(5, res.slots.size)
        for (i in 1 until res.slots.size) {
            assertTrue("Expected slot $i below slot ${i - 1}", res.slots[i].yDp > res.slots[i - 1].yDp)
        }
        assertFalse(res.slots[0].isFrontCollapsed)
        assertTrue(res.slots[4].isFrontCollapsed)
        assertEquals(6f + 4 * 64f + 148f + 8f, res.totalHeightDp, 0.001f)
    }

    @Test
    fun verticalStack_expandedMiddleCardStaysInPlace() {
        val res = WalletStackLayoutMath.computeVerticalStackLayout(
            count = 5,
            expandedIndex = 2,
            drawerHeightDp = 166f,
            cardHeightDp = 148f,
            aboveStepDp = 50f,
            belowStepDp = 52f,
            drawerGapDp = 8f,
            belowGapDp = 12f,
        )
        for (i in 1 until res.slots.size) {
            assertTrue("Cards must remain strictly ordered in place", res.slots[i].yDp > res.slots[i - 1].yDp)
        }
        assertTrue(res.slots[2].isExpanded)
        assertEquals(1f, res.slots[2].scale, 0.001f)
        assertFalse(res.slots[0].isExpanded)
        assertFalse(res.slots[4].isFrontCollapsed)
        assertTrue(res.slots[4].showCompactFooter)

        val activeBottom = res.slots[2].yDp + 148f + 8f + 166f
        assertTrue(res.slots[3].yDp >= activeBottom + 12f - 0.001f)
    }

    @Test
    fun verticalStack_expandedLastCardHeightCoversDrawer() {
        val res = WalletStackLayoutMath.computeVerticalStackLayout(
            count = 5,
            expandedIndex = 4,
            drawerHeightDp = 172f,
            cardHeightDp = 148f,
            drawerGapDp = 8f,
        )
        assertTrue(res.slots[4].isExpanded)
        val expectedBottom = res.slots[4].yDp + 148f + 8f + 172f + 12f
        assertEquals(expectedBottom, res.totalHeightDp, 0.001f)
    }

    @Test
    fun fanDeck_wrapDiffHandlesCircularWrapAndEdges() {
        assertEquals(0f, WalletStackLayoutMath.wrapFanDiff(0, 0f, 1), 0.001f)
        assertEquals(1f, WalletStackLayoutMath.wrapFanDiff(1, 0f, 2), 0.001f)
        assertEquals(-1f, WalletStackLayoutMath.wrapFanDiff(0, 1f, 2), 0.001f)

        // Shortest distance across index 0 <-> 4 for 5 wallets
        assertEquals(-1f, WalletStackLayoutMath.wrapFanDiff(4, 0f, 5), 0.001f)
        assertEquals(1f, WalletStackLayoutMath.wrapFanDiff(0, 4f, 5), 0.001f)
        assertEquals(-1f, WalletStackLayoutMath.wrapFanDiff(1, 2f, 5), 0.001f)
        assertEquals(1f, WalletStackLayoutMath.wrapFanDiff(3, 2f, 5), 0.001f)
    }

    @Test
    fun fanDeck_poseSymmetryAndTuck() {
        val center = WalletStackLayoutMath.computeFanCardPose(cardIndex = 2, continuousPos = 2f, count = 5)
        val left = WalletStackLayoutMath.computeFanCardPose(cardIndex = 1, continuousPos = 2f, count = 5)
        val right = WalletStackLayoutMath.computeFanCardPose(cardIndex = 3, continuousPos = 2f, count = 5)
        val far = WalletStackLayoutMath.computeFanCardPose(cardIndex = 0, continuousPos = 2f, count = 5)

        assertEquals(0f, center.translationXDp, 0.001f)
        assertEquals(1f, center.scale, 0.001f)
        assertEquals(0f, center.rotationZ, 0.001f)
        assertEquals(30f, center.zIndex, 0.001f)
        assertEquals(1f, center.contentAlpha, 0.001f)

        assertEquals(-36f, left.translationXDp, 0.001f)
        assertEquals(36f, right.translationXDp, 0.001f)
        assertEquals(abs(left.rotationZ), abs(right.rotationZ), 0.001f)
        assertEquals(20f, left.zIndex, 0.001f)
        assertEquals(20f, right.zIndex, 0.001f)
        assertEquals(0f, left.contentAlpha, 0.001f)
        assertEquals(0f, right.contentAlpha, 0.001f)

        assertEquals(10f, far.zIndex, 0.001f)
        assertEquals(0f, far.cardAlpha, 0.001f)
    }

    @Test
    fun walletCardSurface_supportsAllCatalogColors() {
        val allKeys = (CategoryCatalog.colors + CategoryCatalog.walletBrandColors).map { it.key }
        assertTrue(allKeys.size >= 24)
        allKeys.forEach { key ->
            val light = resolveWalletCardSurface(key, isDark = false)
            val dark = resolveWalletCardSurface(key, isDark = true)
            assertEquals(1f, light.background.alpha, 0.001f)
            assertEquals(1f, dark.background.alpha, 0.001f)
        }
    }
}
