package com.valry.app.domain.notifcapture

import com.valry.app.domain.model.TransactionType

object NotificationDeduplicator {
    const val EXACT_DEDUP_WINDOW_MS = 120_000L
    const val SAME_APP_AMOUNT_DEDUP_WINDOW_MS = 45_000L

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
}
