package com.valry.app.domain.notifcapture

import com.valry.app.core.util.SyncIdGenerator
import com.valry.app.domain.model.TransactionType

object NotificationDeduplicator {
    const val EXACT_DEDUP_WINDOW_MS = 120_000L
    const val SAME_APP_AMOUNT_DEDUP_WINDOW_MS = 45_000L
    const val CROSS_DEVICE_LEDGER_WINDOW_MS = 180_000L
    const val AUTO_SAVE_BUCKET_MS = 120_000L

    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")

    fun buildFingerprint(
        sourceAppKey: String,
        type: TransactionType,
        amount: Long,
        merchant: String,
    ): String {
        val normApp = sourceAppKey.lowercase().trim()
        val normMerchant = NON_ALNUM_REGEX.replace(merchant.lowercase().trim(), "_")
            .trim('_')
            .take(32)
        return "$normApp|${type.name}|$amount|$normMerchant"
    }

    /**
     * Produces a deterministic transaction ID scoped to a 2-minute bucket and fingerprint hash
     * so simultaneous auto-saves across two signed-in phones overwrite one Firestore document.
     */
    fun buildDeterministicAutoSaveId(
        fingerprint: String,
        postedAtMillis: Long,
    ): Long {
        val bucketMillis = (postedAtMillis.coerceAtLeast(1L) / AUTO_SAVE_BUCKET_MS) * AUTO_SAVE_BUCKET_MS
        var hash = -0x340d631b7bdddcdbL
        for (ch in fingerprint) {
            hash = hash xor ch.code.toLong()
            hash *= 0x100000001b3L
        }
        val hash12Bit = (hash and 0xFFFL).toInt()
        return SyncIdGenerator.nextId(
            nowMillis = bucketMillis,
            random12Bit = hash12Bit,
        )
    }
}
