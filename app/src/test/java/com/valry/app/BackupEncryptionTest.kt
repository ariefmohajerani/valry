package com.valry.app

import com.valry.app.domain.backup.BackupBudget
import com.valry.app.domain.backup.BackupCategory
import com.valry.app.domain.backup.BackupEncryptionCodec
import com.valry.app.domain.backup.BackupPlannedBill
import com.valry.app.domain.backup.BackupRecoveryKey
import com.valry.app.domain.backup.BackupSavingGoal
import com.valry.app.domain.backup.BackupTransaction
import com.valry.app.domain.backup.BackupWallet
import com.valry.app.domain.backup.EncryptedBackupEnvelope
import com.valry.app.domain.backup.InvalidBackupRecoveryKeyException
import com.valry.app.domain.backup.ValryBackupPayload
import com.valry.app.domain.backup.ValryJsonBackupCodec
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class BackupEncryptionTest {

    private val testJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private fun samplePayload(): ValryBackupPayload = ValryBackupPayload(
        appVersion = "1.9.14",
        exportedAtMillis = 1_766_600_000_000L,
        categories = listOf(
            BackupCategory(
                id = 1L,
                name = "Makan & Minum",
                type = "EXPENSE",
                iconKey = "restaurant",
                colorKey = "coral",
                isDefault = true,
                isArchived = false,
                sortOrder = 1,
            ),
        ),
        wallets = listOf(
            BackupWallet(
                id = 1L,
                name = "BCA Rahasia",
                iconKey = "bank",
                colorKey = "bca",
                initialBalance = 12_500_000L,
                isArchived = false,
                sortOrder = 1,
            ),
        ),
        transactions = listOf(
            BackupTransaction(
                id = 10L,
                amount = 185_000L,
                type = "EXPENSE",
                categoryId = 1L,
                walletId = 1L,
                note = "Makan malam rahasia keluarga",
                epochDay = 20_445L,
                createdAtMillis = 1_766_590_000_000L,
            ),
        ),
        budgets = listOf(
            BackupBudget(id = 2L, yearMonth = "2026-12", categoryId = 1L, limitAmount = 2_000_000L),
        ),
        plannedBills = listOf(
            BackupPlannedBill(
                id = 3L,
                title = "Listrik Rumah",
                amount = 450_000L,
                categoryId = 1L,
                dueEpochDay = 20_450L,
            ),
        ),
        savingGoals = listOf(
            BackupSavingGoal(
                id = 4L,
                title = "Dana Darurat",
                targetAmount = 20_000_000L,
                currentAmount = 5_000_000L,
                iconKey = "savings",
                colorKey = "emerald",
                targetEpochDay = 20_800L,
                createdAtMillis = 1_765_000_000_000L,
            ),
        ),
    )

    @Test
    fun generateProduces24UnambiguousCharsGroupedByFour() {
        val key1 = BackupRecoveryKey.generate()
        val key2 = BackupRecoveryKey.generate()
        val pattern = Regex("^[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{4}(-[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{4}){5}$")

        assertTrue("Expected grouped key format, got $key1", key1.matches(pattern))
        assertTrue("Expected grouped key format, got $key2", key2.matches(pattern))
        assertNotEquals(key1, key2)
        listOf('0', 'O', '1', 'I', 'L').forEach { forbidden ->
            assertFalse("Key must not contain '$forbidden'", key1.contains(forbidden))
            assertFalse("Key must not contain '$forbidden'", key2.contains(forbidden))
        }
    }

    @Test
    fun normalizeHandlesFormattingAndRejectsInvalidKeys() {
        val key = BackupRecoveryKey.generate()
        val expected = key.replace("-", "")
        val messy = "  ${key.lowercase().replace("-", "  - ")} \n"

        assertEquals(expected, BackupRecoveryKey.normalizeOrNull(messy))
        assertEquals(key, BackupRecoveryKey.format(messy))
        assertNull(BackupRecoveryKey.normalizeOrNull("SHORT-KEY"))
        assertNull(BackupRecoveryKey.normalizeOrNull("0000-0000-0000-0000-0000-0000"))
        assertNull(BackupRecoveryKey.normalizeOrNull("OOOO-IIII-LLLL-2222-3333-4444"))
        assertNull(BackupRecoveryKey.normalizeOrNull("2345-6789-ABCD-EFGH-JKMN-PQR1"))
    }

    @Test
    fun maskShowsOnlyLastFourCharacters() {
        val masked = BackupRecoveryKey.maskFromLast4("f6yc")
        assertEquals("••••-••••-••••-••••-••••-F6YC", masked)
    }

    @Test
    fun encryptDecryptRoundTripHidesPlaintextAndAcceptsUnformattedKey() {
        val key = BackupRecoveryKey.generate()
        val original = samplePayload()
        val plainJson = ValryJsonBackupCodec.encode(original)

        val encrypted = BackupEncryptionCodec.encryptPayloadJson(
            plainJson = plainJson,
            recoveryKey = key,
            iterations = 10_000,
        )

        assertTrue(BackupEncryptionCodec.isEncryptedBackupJson(encrypted))
        assertFalse(BackupEncryptionCodec.isEncryptedBackupJson(plainJson))
        assertFalse(BackupEncryptionCodec.isEncryptedBackupJson("not json"))
        assertFalse(encrypted.contains("BCA Rahasia"))
        assertFalse(encrypted.contains("Makan malam rahasia keluarga"))
        assertFalse(encrypted.contains("Listrik Rumah"))

        val decryptedFormatted = BackupEncryptionCodec.decryptPayloadJson(encrypted, key).getOrThrow()
        assertEquals(original, ValryJsonBackupCodec.decodeAndValidate(decryptedFormatted).getOrThrow())

        val lowercaseNoDashes = "  ${key.lowercase().replace("-", " ")}  "
        val decryptedLoose = BackupEncryptionCodec.decryptPayloadJson(encrypted, lowercaseNoDashes).getOrThrow()
        assertEquals(original, ValryJsonBackupCodec.decodeAndValidate(decryptedLoose).getOrThrow())
    }

    @Test
    fun encryptingSamePayloadTwiceProducesFreshSaltIvAndCiphertext() {
        val key = BackupRecoveryKey.generate()
        val plainJson = ValryJsonBackupCodec.encode(samplePayload())

        val firstRaw = BackupEncryptionCodec.encryptPayloadJson(plainJson, key, iterations = 10_000)
        val secondRaw = BackupEncryptionCodec.encryptPayloadJson(plainJson, key, iterations = 10_000)

        val env1 = testJson.decodeFromString(EncryptedBackupEnvelope.serializer(), firstRaw)
        val env2 = testJson.decodeFromString(EncryptedBackupEnvelope.serializer(), secondRaw)

        assertNotEquals(env1.salt, env2.salt)
        assertNotEquals(env1.iv, env2.iv)
        assertNotEquals(env1.ciphertext, env2.ciphertext)
    }

    @Test
    fun wrongRecoveryKeyThrowsInvalidBackupRecoveryKeyException() {
        val key = BackupRecoveryKey.generate()
        val otherKey = generateDifferentKey(key)
        val plainJson = ValryJsonBackupCodec.encode(samplePayload())
        val encrypted = BackupEncryptionCodec.encryptPayloadJson(plainJson, key, iterations = 10_000)

        val result = BackupEncryptionCodec.decryptPayloadJson(encrypted, otherKey)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is InvalidBackupRecoveryKeyException)
    }

    @Test
    fun tamperedCiphertextAndTamperedIterationsBothFailAuthentication() {
        val key = BackupRecoveryKey.generate()
        val plainJson = ValryJsonBackupCodec.encode(samplePayload())
        val encrypted = BackupEncryptionCodec.encryptPayloadJson(plainJson, key, iterations = 10_000)
        val env = testJson.decodeFromString(EncryptedBackupEnvelope.serializer(), encrypted)

        val ctBytes = Base64.getDecoder().decode(env.ciphertext)
        ctBytes[0] = (ctBytes[0].toInt() xor 0xFF).toByte()
        val tamperedCtJson = testJson.encodeToString(
            EncryptedBackupEnvelope.serializer(),
            env.copy(ciphertext = Base64.getEncoder().encodeToString(ctBytes)),
        )
        val ctResult = BackupEncryptionCodec.decryptPayloadJson(tamperedCtJson, key)
        assertTrue(ctResult.isFailure)
        assertTrue(ctResult.exceptionOrNull() is InvalidBackupRecoveryKeyException)

        val tamperedIterJson = testJson.encodeToString(
            EncryptedBackupEnvelope.serializer(),
            env.copy(iterations = 10_001),
        )
        val iterResult = BackupEncryptionCodec.decryptPayloadJson(tamperedIterJson, key)
        assertTrue(iterResult.isFailure)
        assertTrue(iterResult.exceptionOrNull() is InvalidBackupRecoveryKeyException)
    }

    @Test
    fun invalidEnvelopeMetadataAndIterationsAreRejected() {
        val key = BackupRecoveryKey.generate()
        val plainJson = ValryJsonBackupCodec.encode(samplePayload())
        val encrypted = BackupEncryptionCodec.encryptPayloadJson(plainJson, key, iterations = 10_000)
        val env = testJson.decodeFromString(EncryptedBackupEnvelope.serializer(), encrypted)

        val badVersion = testJson.encodeToString(EncryptedBackupEnvelope.serializer(), env.copy(version = 99))
        val badCipher = testJson.encodeToString(EncryptedBackupEnvelope.serializer(), env.copy(cipher = "AES/ECB/PKCS5Padding"))
        val zeroIter = testJson.encodeToString(EncryptedBackupEnvelope.serializer(), env.copy(iterations = 0))
        val hugeIter = testJson.encodeToString(EncryptedBackupEnvelope.serializer(), env.copy(iterations = 99_999_999))

        assertNotNull(BackupEncryptionCodec.decryptPayloadJson(badVersion, key).exceptionOrNull())
        assertNotNull(BackupEncryptionCodec.decryptPayloadJson(badCipher, key).exceptionOrNull())
        assertNotNull(BackupEncryptionCodec.decryptPayloadJson(zeroIter, key).exceptionOrNull())
        assertNotNull(BackupEncryptionCodec.decryptPayloadJson(hugeIter, key).exceptionOrNull())
    }

    private fun generateDifferentKey(existing: String): String {
        var candidate = BackupRecoveryKey.generate()
        while (candidate == existing) {
            candidate = BackupRecoveryKey.generate()
        }
        return candidate
    }
}
