package com.valry.app

import com.valry.app.core.designsystem.theme.WALLET_SHAPE_POOL_SIZE
import com.valry.app.core.designsystem.theme.walletExpressiveShapeIndex
import com.valry.app.core.util.SyncIdGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletExpressiveShapeTest {

    @Test
    fun walletShapeIndexIsDeterministicForSameId() {
        val id = 1_750_000_000_000L
        val first = walletExpressiveShapeIndex(walletId = id, fallbackSeed = "GoPay")
        val second = walletExpressiveShapeIndex(walletId = id, fallbackSeed = "Different")
        assertEquals(first, second)
        assertTrue(first in 0 until WALLET_SHAPE_POOL_SIZE)
    }

    @Test
    fun defaultSeedWalletsMapToDistinctShapes() {
        val indices = listOf(1L, 2L, 3L).map { walletExpressiveShapeIndex(it) }
        assertEquals(3, indices.toSet().size)
        indices.forEach { idx -> assertTrue(idx in 0 until WALLET_SHAPE_POOL_SIZE) }
    }

    @Test
    fun syntheticWalletIdsSpreadAcrossMultipleShapes() {
        val baseMillis = 1_760_000_000_000L
        val indices = (0 until 24).map { step ->
            val id = SyncIdGenerator.nextId(nowMillis = baseMillis + step * 3_137L, random12Bit = step * 131)
            walletExpressiveShapeIndex(id)
        }
        assertTrue(indices.all { it in 0 until WALLET_SHAPE_POOL_SIZE })
        assertTrue("Expected varied shapes across wallets, got $indices", indices.toSet().size >= 5)
    }

    @Test
    fun unsavedWalletUsesNormalizedFallbackSeed() {
        val a = walletExpressiveShapeIndex(walletId = 0L, fallbackSeed = "  GoPay ")
        val b = walletExpressiveShapeIndex(walletId = 0L, fallbackSeed = "gopay")
        assertEquals(a, b)
        assertTrue(a in 0 until WALLET_SHAPE_POOL_SIZE)
    }
}
