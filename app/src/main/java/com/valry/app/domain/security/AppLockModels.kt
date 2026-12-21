package com.valry.app.domain.security

import androidx.compose.runtime.Immutable
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.random.Random

const val APP_LOCK_PIN_LENGTH = 6
const val PIN_SHAPE_POOL_SIZE = 8

enum class AppLockTimeout(
    val key: String,
    val delayMillis: Long,
) {
    IMMEDIATE("immediate", 0L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    ;

    companion object {
        fun fromKey(key: String?): AppLockTimeout =
            entries.firstOrNull { it.key == key } ?: IMMEDIATE
    }
}

@Immutable
data class AppLockSettings(
    val enabled: Boolean = false,
    val hasPin: Boolean = false,
    val biometricEnabled: Boolean = false,
    val timeout: AppLockTimeout = AppLockTimeout.IMMEDIATE,
)

object AppLockCrypto {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 12_000
    private const val PBKDF2_KEY_BITS = 256

    private val secureRandom = SecureRandom()

    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount.coerceAtLeast(16))
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    fun hashPin(pin: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return derived.toHex()
    }

    fun verifyPin(
        pin: String,
        saltHex: String,
        expectedHashHex: String,
    ): Boolean {
        if (!isValidPinFormat(pin) || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actualBytes = runCatching { hashPin(pin, saltHex).hexToBytes() }.getOrNull() ?: return false
        val expectedBytes = runCatching { expectedHashHex.hexToBytes() }.getOrNull() ?: return false
        if (actualBytes.size != expectedBytes.size) return false
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == APP_LOCK_PIN_LENGTH && pin.all { it.isDigit() }

    fun shouldRelock(
        enabled: Boolean,
        hasPin: Boolean,
        backgroundedAtMillis: Long?,
        nowMillis: Long,
        timeout: AppLockTimeout,
    ): Boolean {
        if (!enabled || !hasPin || backgroundedAtMillis == null) return false
        val elapsed = (nowMillis - backgroundedAtMillis).coerceAtLeast(0L)
        return elapsed >= timeout.delayMillis
    }

    fun pickNextPinShapeIndex(
        previousIndex: Int?,
        randomIndex: (Int) -> Int = { bound -> Random.nextInt(bound) },
    ): Int {
        if (previousIndex == null || previousIndex !in 0 until PIN_SHAPE_POOL_SIZE) {
            return randomIndex(PIN_SHAPE_POOL_SIZE).mod(PIN_SHAPE_POOL_SIZE)
        }
        val offset = randomIndex(PIN_SHAPE_POOL_SIZE - 1).mod(PIN_SHAPE_POOL_SIZE - 1)
        return if (offset >= previousIndex) offset + 1 else offset
    }

    private fun ByteArray.toHex(): String {
        val hexChars = CharArray(size * 2)
        val digits = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }

    private fun String.hexToBytes(): ByteArray {
        val clean = trim()
        require(clean.length % 2 == 0) { "Invalid hex length" }
        val result = ByteArray(clean.length / 2)
        for (i in result.indices) {
            val hi = clean[i * 2].digitToInt(16)
            val lo = clean[i * 2 + 1].digitToInt(16)
            result[i] = ((hi shl 4) or lo).toByte()
        }
        return result
    }
}
