package com.valry.app.domain.splitbill

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.CurrencyFormatter
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

enum class SplitMode {
    EQUAL,
    BY_PERSON,
}

data class SplitPersonInput(
    val id: Int,
    val name: String,
    val baseAmount: Long,
    val isMe: Boolean = false,
)

data class SplitParticipantShare(
    val id: Int,
    val name: String,
    val baseAmount: Long,
    val extraAdjustment: Long,
    val finalAmount: Long,
    val isMe: Boolean,
)

data class SplitBillResult(
    val subtotal: Long,
    val taxAmount: Long,
    val serviceAmount: Long,
    val discountAmount: Long,
    val grandTotal: Long,
    val shares: List<SplitParticipantShare>,
    val myShareAmount: Long,
)

object SplitBillCalculator {
    const val MIN_EQUAL_PARTICIPANTS = 2
    const val MAX_EQUAL_PARTICIPANTS = 20
    const val MAX_NAMED_PARTICIPANTS = 12
    const val MAX_PERCENT = 100.0

    fun calculateEqual(
        totalBaseAmount: Long,
        participantCount: Int,
        taxPercent: Double = 0.0,
        servicePercent: Double = 0.0,
        discountAmount: Long = 0L,
        participantNames: List<String> = emptyList(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): SplitBillResult {
        val safeBase = totalBaseAmount.coerceAtLeast(0L)
        val count = participantCount.coerceIn(MIN_EQUAL_PARTICIPANTS, MAX_EQUAL_PARTICIPANTS)
        val safeTaxPct = taxPercent.coerceIn(0.0, MAX_PERCENT)
        val safeServicePct = servicePercent.coerceIn(0.0, MAX_PERCENT)
        val taxAmount = (safeBase * safeTaxPct / 100.0).roundToLong()
        val serviceAmount = (safeBase * safeServicePct / 100.0).roundToLong()
        val preDiscount = safeBase + taxAmount + serviceAmount
        val clampedDiscount = discountAmount.coerceIn(0L, preDiscount)
        val grandTotal = (preDiscount - clampedDiscount).coerceAtLeast(0L)

        val basePerPerson = safeBase / count
        val baseRemainder = safeBase % count
        val sharePerPerson = grandTotal / count
        val shareRemainder = grandTotal % count

        val shares = (0 until count).map { idx ->
            val defaultName = when {
                idx == 0 && language == ValryLanguage.ENGLISH -> "You"
                idx == 0 -> "Kamu"
                language == ValryLanguage.ENGLISH -> "Friend $idx"
                else -> "Teman $idx"
            }
            val resolvedName = participantNames.getOrNull(idx)?.trim().orEmpty().ifEmpty { defaultName }
            val hasBaseRem = idx >= count - baseRemainder.toInt()
            val hasShareRem = idx >= count - shareRemainder.toInt()
            val personBase = basePerPerson + if (hasBaseRem) 1L else 0L
            val personFinal = sharePerPerson + if (hasShareRem) 1L else 0L
            SplitParticipantShare(
                id = idx + 1,
                name = resolvedName,
                baseAmount = personBase,
                extraAdjustment = personFinal - personBase,
                finalAmount = personFinal,
                isMe = idx == 0,
            )
        }

        val myShare = shares.firstOrNull { it.isMe }?.finalAmount ?: 0L
        return SplitBillResult(
            subtotal = safeBase,
            taxAmount = taxAmount,
            serviceAmount = serviceAmount,
            discountAmount = clampedDiscount,
            grandTotal = grandTotal,
            shares = shares,
            myShareAmount = myShare,
        )
    }

    fun calculateByPerson(
        participants: List<SplitPersonInput>,
        taxPercent: Double = 0.0,
        servicePercent: Double = 0.0,
        discountAmount: Long = 0L,
    ): SplitBillResult {
        if (participants.isEmpty()) {
            return SplitBillResult(0L, 0L, 0L, 0L, 0L, emptyList(), 0L)
        }
        val cleanInputs = participants.map { it.copy(baseAmount = it.baseAmount.coerceAtLeast(0L)) }
        val subtotal = cleanInputs.sumOf { it.baseAmount }
        val safeTaxPct = taxPercent.coerceIn(0.0, MAX_PERCENT)
        val safeServicePct = servicePercent.coerceIn(0.0, MAX_PERCENT)
        val taxAmount = (subtotal * safeTaxPct / 100.0).roundToLong()
        val serviceAmount = (subtotal * safeServicePct / 100.0).roundToLong()
        val preDiscount = subtotal + taxAmount + serviceAmount
        val clampedDiscount = discountAmount.coerceIn(0L, preDiscount)
        val grandTotal = (preDiscount - clampedDiscount).coerceAtLeast(0L)

        if (subtotal == 0L || grandTotal == 0L) {
            val shares = cleanInputs.map { input ->
                SplitParticipantShare(
                    id = input.id,
                    name = input.name.ifBlank { if (input.isMe) "Kamu" else "Teman" },
                    baseAmount = input.baseAmount,
                    extraAdjustment = -input.baseAmount,
                    finalAmount = 0L,
                    isMe = input.isMe,
                )
            }
            return SplitBillResult(
                subtotal = subtotal,
                taxAmount = taxAmount,
                serviceAmount = serviceAmount,
                discountAmount = clampedDiscount,
                grandTotal = grandTotal,
                shares = shares,
                myShareAmount = 0L,
            )
        }

        // Largest-remainder apportionment guarantees sum(finalAmount) == grandTotal with non-negative shares.
        val rawShares = cleanInputs.mapIndexed { index, input ->
            val exact = input.baseAmount.toDouble() * grandTotal.toDouble() / subtotal.toDouble()
            val floored = floor(exact).toLong().coerceAtLeast(0L)
            Triple(index, floored, exact - floored.toDouble())
        }
        val flooredSum = rawShares.sumOf { it.second }
        val remainder = (grandTotal - flooredSum).toInt().coerceAtLeast(0)
        val bonusIndices = rawShares
            .sortedWith(compareByDescending<Triple<Int, Long, Double>> { it.third }.thenByDescending { it.first })
            .take(remainder)
            .mapTo(HashSet()) { it.first }

        val shares = cleanInputs.mapIndexed { index, input ->
            val finalAmount = rawShares[index].second + if (index in bonusIndices) 1L else 0L
            SplitParticipantShare(
                id = input.id,
                name = input.name.ifBlank { if (input.isMe) "Kamu" else "Teman" },
                baseAmount = input.baseAmount,
                extraAdjustment = finalAmount - input.baseAmount,
                finalAmount = finalAmount,
                isMe = input.isMe,
            )
        }

        val myShare = shares.firstOrNull { it.isMe }?.finalAmount ?: shares.first().finalAmount
        return SplitBillResult(
            subtotal = subtotal,
            taxAmount = taxAmount,
            serviceAmount = serviceAmount,
            discountAmount = clampedDiscount,
            grandTotal = grandTotal,
            shares = shares,
            myShareAmount = myShare,
        )
    }

    fun formatShareSummary(
        title: String,
        result: SplitBillResult,
        language: ValryLanguage,
    ): String {
        val isEn = language == ValryLanguage.ENGLISH
        val cleanTitle = title.trim().ifEmpty {
            if (isEn) "Split Bill" else "Patungan"
        }
        return buildString {
            append(if (isEn) "Split Bill Summary: " else "Ringkasan Patungan: ")
            append(cleanTitle)
            append('\n')
            append(if (isEn) "Subtotal: " else "Subtotal: ")
            append(CurrencyFormatter.formatRupiah(result.subtotal))
            if (result.taxAmount > 0L) {
                append('\n')
                append(if (isEn) "Tax: +" else "Pajak: +")
                append(CurrencyFormatter.formatRupiah(result.taxAmount))
            }
            if (result.serviceAmount > 0L) {
                append('\n')
                append(if (isEn) "Service: +" else "Service: +")
                append(CurrencyFormatter.formatRupiah(result.serviceAmount))
            }
            if (result.discountAmount > 0L) {
                append('\n')
                append(if (isEn) "Discount: -" else "Diskon: -")
                append(CurrencyFormatter.formatRupiah(result.discountAmount))
            }
            append('\n')
            append(if (isEn) "Total: " else "Total: ")
            append(CurrencyFormatter.formatRupiah(result.grandTotal))
            append("\n\n")
            append(if (isEn) "Share per person:" else "Bagian per orang:")
            for (share in result.shares) {
                append('\n')
                append("- ")
                append(share.name)
                append(": ")
                append(CurrencyFormatter.formatRupiah(share.finalAmount))
            }
        }
    }

    fun buildExpenseNote(
        title: String,
        participantCount: Int,
        language: ValryLanguage,
    ): String {
        val count = participantCount.coerceAtLeast(1)
        val cleanTitle = title.trim()
        val raw = if (language == ValryLanguage.ENGLISH) {
            if (cleanTitle.isEmpty()) "Split bill (1/$count people)"
            else "Split bill $cleanTitle (1/$count people)"
        } else {
            if (cleanTitle.isEmpty()) "Patungan (1/$count orang)"
            else "Patungan $cleanTitle (1/$count orang)"
        }
        return raw.take(80)
    }

    fun parsePercent(raw: String): Double {
        val normalized = raw.trim().replace(',', '.')
        val parsed = normalized.toDoubleOrNull() ?: return 0.0
        if (parsed.isNaN() || parsed.isInfinite()) return 0.0
        return abs(parsed).coerceIn(0.0, MAX_PERCENT)
    }
}
