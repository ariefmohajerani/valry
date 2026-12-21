package com.valry.app

import com.valry.app.domain.security.APP_LOCK_PIN_LENGTH
import com.valry.app.domain.security.AppLockCrypto
import com.valry.app.domain.security.AppLockTimeout
import com.valry.app.domain.security.PIN_SHAPE_POOL_SIZE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockCryptoTest {

    @Test
    fun pinFormatAcceptsExactSixDigitsOnly() {
        assertEquals(6, APP_LOCK_PIN_LENGTH)
        assertTrue(AppLockCrypto.isValidPinFormat("123456"))
        assertTrue(AppLockCrypto.isValidPinFormat("000000"))
        assertFalse(AppLockCrypto.isValidPinFormat("1234"))
        assertFalse(AppLockCrypto.isValidPinFormat("1234567"))
        assertFalse(AppLockCrypto.isValidPinFormat("12a456"))
        assertFalse(AppLockCrypto.isValidPinFormat(""))
    }

    @Test
    fun pbkdf2HashAndVerifyUsesUniqueSalt() {
        val saltA = AppLockCrypto.generateSaltHex()
        val saltB = AppLockCrypto.generateSaltHex()
        assertNotEquals(saltA, saltB)

        val hashA = AppLockCrypto.hashPin("482910", saltA)
        assertTrue(AppLockCrypto.verifyPin("482910", saltA, hashA))
        assertFalse(AppLockCrypto.verifyPin("482911", saltA, hashA))
        assertFalse(AppLockCrypto.verifyPin("482910", saltB, hashA))
        assertFalse(AppLockCrypto.verifyPin("4829", saltA, hashA))
    }

    @Test
    fun shouldRelockRespectsTimeoutModesAndDisabledState() {
        val bg = 100_000L
        assertFalse(AppLockCrypto.shouldRelock(false, true, bg, bg + 500_000L, AppLockTimeout.IMMEDIATE))
        assertFalse(AppLockCrypto.shouldRelock(true, false, bg, bg + 500_000L, AppLockTimeout.IMMEDIATE))
        assertFalse(AppLockCrypto.shouldRelock(true, true, null, bg + 500_000L, AppLockTimeout.IMMEDIATE))

        assertTrue(AppLockCrypto.shouldRelock(true, true, bg, bg, AppLockTimeout.IMMEDIATE))
        assertFalse(AppLockCrypto.shouldRelock(true, true, bg, bg + 59_999L, AppLockTimeout.ONE_MINUTE))
        assertTrue(AppLockCrypto.shouldRelock(true, true, bg, bg + 60_000L, AppLockTimeout.ONE_MINUTE))
        assertFalse(AppLockCrypto.shouldRelock(true, true, bg, bg + 299_999L, AppLockTimeout.FIVE_MINUTES))
        assertTrue(AppLockCrypto.shouldRelock(true, true, bg, bg + 300_000L, AppLockTimeout.FIVE_MINUTES))
    }

    @Test
    fun pickNextPinShapeIndexAvoidsConsecutiveDuplicates() {
        var prev: Int? = null
        repeat(50) { step ->
            val next = AppLockCrypto.pickNextPinShapeIndex(prev) { bound -> step % bound }
            assertTrue(next in 0 until PIN_SHAPE_POOL_SIZE)
            if (prev != null) {
                assertNotEquals(prev, next)
            }
            prev = next
        }
    }
}
