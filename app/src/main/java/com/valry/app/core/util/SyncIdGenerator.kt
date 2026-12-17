package com.valry.app.core.util

import java.util.concurrent.ThreadLocalRandom

object SyncIdGenerator {
    const val MAX_SAFE_ID: Long = 9_007_199_254_740_991L
    const val SEED_MAX_ID: Long = 1_000_000_000L

    fun nextId(
        nowMillis: Long = System.currentTimeMillis(),
        random12Bit: Int = ThreadLocalRandom.current().nextInt(0, 4096),
    ): Long {
        val tsPart = (nowMillis.coerceAtLeast(1L) and 0x1FFFFFFFFFFL) shl 12
        val randPart = random12Bit.toLong() and 0xFFFL
        return (tsPart or randPart).coerceAtLeast(SEED_MAX_ID + 1L)
    }
}
