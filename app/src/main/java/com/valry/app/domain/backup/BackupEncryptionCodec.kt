package com.valry.app.domain.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.security.SecureRandom
import java.util.Arrays
import java.util.Base64
import java.util.Locale
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupEncryptionSettings(
    val enabled: Boolean = false,
    val keyLast4: String = "",
    val updatedAtMillis: Long = 0L,
) {
    val hasKey: Boolean
        get() = enabled && keyLast4.length == 4
}

class InvalidBackupRecoveryKeyException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

object BackupRecoveryKey {
    // Excludes ambiguous glyphs: 0, O, 1, I, L (31 chars x 24 positions -> ~119 bits entropy).
    const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    const val RAW_LENGTH = 24
    const val GROUP_SIZE = 4

    private val allowedChars = ALPHABET.toHashSet()

    fun generate(random: SecureRandom = SecureRandom()): String {
        val chars = CharArray(RAW_LENGTH) {
            ALPHABET[random.nextInt(ALPHABET.length)]
        }
        return formatNormalized(String(chars))
    }

    fun normalizeOrNull(raw: String): String? {
        val cleaned = buildString(raw.length) {
            raw.trim().uppercase(Locale.ROOT).forEach { ch ->
                if (!ch.isWhitespace() && ch != '-' && ch != '_') {
                    append(ch)
                }
            }
        }
        if (cleaned.length != RAW_LENGTH) return null
        if (cleaned.any { it !in allowedChars }) return null
        return cleaned
    }

    fun format(normalizedOrRaw: String): String {
        val normalized = normalizeOrNull(normalizedOrRaw)
            ?: throw InvalidBackupRecoveryKeyException(
                "Kunci pemulihan harus 24 karakter huruf/angka valid.",
            )
        return formatNormalized(normalized)
    }

    fun maskFromLast4(last4: String): String {
        val tail = last4.trim().uppercase(Locale.ROOT).takeLast(GROUP_SIZE).padStart(GROUP_SIZE, '•')
        return "••••-••••-••••-••••-••••-$tail"
    }

    private fun formatNormalized(normalized: String): String =
        normalized.chunked(GROUP_SIZE).joinToString("-")
}

@Serializable
data class EncryptedBackupEnvelope(
    val format: String = BackupEncryptionCodec.ENCRYPTED_FORMAT_ID,
    val version: Int = BackupEncryptionCodec.CURRENT_VERSION,
    val kdf: String = BackupEncryptionCodec.KDF_ALGORITHM,
    val iterations: Int = BackupEncryptionCodec.DEFAULT_ITERATIONS,
    val cipher: String = BackupEncryptionCodec.CIPHER_ALGORITHM,
    val salt: String,
    val iv: String,
    val ciphertext: String,
)

object BackupEncryptionCodec {
    const val ENCRYPTED_FORMAT_ID = "valry-backup-encrypted"
    const val CURRENT_VERSION = 1
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val DEFAULT_ITERATIONS = 100_000
    const val MIN_ITERATIONS = 10_000
    const val MAX_ITERATIONS = 600_000
    const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    const val KEY_BITS = 256
    const val GCM_TAG_BITS = 128
    const val SALT_BYTES = 16
    const val IV_BYTES = 12

    private val encoderJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val decoderJson = Json {
        ignoreUnknownKeys = true
    }

    fun isEncryptedBackupJson(rawJson: String): Boolean {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            val root = decoderJson.parseToJsonElement(trimmed) as? JsonObject ?: return@runCatching false
            val formatPrimitive = root["format"] as? JsonPrimitive ?: return@runCatching false
            formatPrimitive.isString && formatPrimitive.contentOrNull == ENCRYPTED_FORMAT_ID
        }.getOrDefault(false)
    }

    fun encryptPayloadJson(
        plainJson: String,
        recoveryKey: String,
        iterations: Int = DEFAULT_ITERATIONS,
        random: SecureRandom = SecureRandom(),
    ): String {
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Jumlah iterasi enkripsi tidak didukung."
        }
        val normalizedKey = BackupRecoveryKey.normalizeOrNull(recoveryKey)
            ?: throw InvalidBackupRecoveryKeyException(
                "Kunci pemulihan harus 24 karakter huruf/angka valid.",
            )

        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val aad = buildAad(
            format = ENCRYPTED_FORMAT_ID,
            version = CURRENT_VERSION,
            kdf = KDF_ALGORITHM,
            iterations = iterations,
            cipher = CIPHER_ALGORITHM,
        )

        val keyChars = normalizedKey.toCharArray()
        val keyBytes = deriveKeyBytes(keyChars, salt, iterations)
        val ciphertext = try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad)
            cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        } finally {
            Arrays.fill(keyChars, '\u0000')
            Arrays.fill(keyBytes, 0.toByte())
        }

        val b64Encoder = Base64.getEncoder()
        val envelope = EncryptedBackupEnvelope(
            format = ENCRYPTED_FORMAT_ID,
            version = CURRENT_VERSION,
            kdf = KDF_ALGORITHM,
            iterations = iterations,
            cipher = CIPHER_ALGORITHM,
            salt = b64Encoder.encodeToString(salt),
            iv = b64Encoder.encodeToString(iv),
            ciphertext = b64Encoder.encodeToString(ciphertext),
        )
        return encoderJson.encodeToString(EncryptedBackupEnvelope.serializer(), envelope)
    }

    fun decryptPayloadJson(
        rawEnvelopeJson: String,
        recoveryKey: String,
    ): Result<String> = runCatching {
        val trimmed = rawEnvelopeJson.trim()
        require(trimmed.isNotEmpty()) { "Berkas backup kosong." }

        val envelope = try {
            decoderJson.decodeFromString(EncryptedBackupEnvelope.serializer(), trimmed)
        } catch (err: Throwable) {
            throw IllegalArgumentException("Format berkas backup terenkripsi tidak valid.", err)
        }

        require(envelope.format == ENCRYPTED_FORMAT_ID) {
            "Berkas ini bukan backup terenkripsi resmi Valry."
        }
        require(envelope.version == CURRENT_VERSION) {
            "Versi enkripsi backup (${envelope.version}) belum didukung oleh versi aplikasi ini."
        }
        require(envelope.kdf == KDF_ALGORITHM) {
            "Algoritma derivasi kunci backup tidak didukung."
        }
        require(envelope.cipher == CIPHER_ALGORITHM) {
            "Algoritma enkripsi backup tidak didukung."
        }
        require(envelope.iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Parameter iterasi enkripsi backup tidak valid."
        }

        val normalizedKey = BackupRecoveryKey.normalizeOrNull(recoveryKey)
            ?: throw InvalidBackupRecoveryKeyException(
                "Kunci pemulihan harus 24 karakter huruf/angka valid.",
            )

        val b64Decoder = Base64.getDecoder()
        val salt = decodeBase64(envelope.salt, "salt")
        val iv = decodeBase64(envelope.iv, "iv")
        val ciphertext = decodeBase64(envelope.ciphertext, "ciphertext")

        require(salt.size == SALT_BYTES) { "Data salt backup terenkripsi tidak valid." }
        require(iv.size == IV_BYTES) { "Data IV backup terenkripsi tidak valid." }
        require(ciphertext.size > GCM_TAG_BITS / 8) { "Isi backup terenkripsi tidak lengkap atau rusak." }

        val aad = buildAad(
            format = envelope.format,
            version = envelope.version,
            kdf = envelope.kdf,
            iterations = envelope.iterations,
            cipher = envelope.cipher,
        )

        val keyChars = normalizedKey.toCharArray()
        val keyBytes = deriveKeyBytes(keyChars, salt, envelope.iterations)
        val plainBytes = try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad)
            cipher.doFinal(ciphertext)
        } catch (err: AEADBadTagException) {
            throw InvalidBackupRecoveryKeyException(
                "Kunci pemulihan salah atau berkas backup rusak.",
                err,
            )
        } finally {
            Arrays.fill(keyChars, '\u0000')
            Arrays.fill(keyBytes, 0.toByte())
        }

        String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKeyBytes(
        keyChars: CharArray,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray {
        val spec = PBEKeySpec(keyChars, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun decodeBase64(encoded: String, field: String): ByteArray {
        return try {
            Base64.getDecoder().decode(encoded.trim())
        } catch (err: IllegalArgumentException) {
            throw IllegalArgumentException("Data $field backup terenkripsi tidak valid.", err)
        }
    }

    private fun buildAad(
        format: String,
        version: Int,
        kdf: String,
        iterations: Int,
        cipher: String,
    ): ByteArray {
        return "$format:v$version:$kdf:$iterations:$cipher".toByteArray(Charsets.UTF_8)
    }
}
