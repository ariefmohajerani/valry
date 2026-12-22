package com.valry.app.core.util

import com.valry.app.domain.model.TransactionType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    const val MAX_AMOUNT: Long = 999_999_999_999L

    private val indonesianLocale = Locale.forLanguageTag("id-ID")

    private fun groupedInteger(value: Long): String {
        val nf = NumberFormat.getIntegerInstance(indonesianLocale)
        nf.isGroupingUsed = true
        return nf.format(value)
    }

    fun formatGroupedNumber(amount: Long): String = groupedInteger(abs(amount))

    fun formatRupiah(
        amount: Long,
        type: TransactionType? = null,
        includePlusForIncome: Boolean = false,
    ): String {
        val absValue = abs(amount)
        val formattedNumber = groupedInteger(absValue)
        return when {
            amount < 0L -> "-Rp $formattedNumber"
            type == TransactionType.EXPENSE && absValue > 0L -> "-Rp $formattedNumber"
            type == TransactionType.INCOME && includePlusForIncome && absValue > 0L -> "+Rp $formattedNumber"
            else -> "Rp $formattedNumber"
        }
    }

    fun formatSignedNetRupiah(netAmount: Long): String {
        return when {
            netAmount > 0L -> "+Rp ${groupedInteger(netAmount)}"
            netAmount < 0L -> "-Rp ${groupedInteger(abs(netAmount))}"
            else -> "Rp 0"
        }
    }

    fun formatCompactRupiah(amount: Long): String {
        val absValue = abs(amount)
        val sign = if (amount < 0L) "-" else ""
        return when {
            absValue == 0L -> "0"
            absValue < 1_000L -> "${sign}${absValue}"
            absValue < 1_000_000L -> {
                val rb = absValue / 1_000.0
                val text = formatOneDecimalIfNeeded(rb)
                "${sign}${text}rb"
            }
            absValue < 1_000_000_000L -> {
                val jt = absValue / 1_000_000.0
                val text = formatOneDecimalIfNeeded(jt)
                "${sign}${text}jt"
            }
            else -> {
        val m = absValue / 1_000_000_000.0
                val text = formatOneDecimalIfNeeded(m)
                "${sign}${text}M"
            }
        }
    }

    fun formatSignedCompactRupiah(amount: Long): String =
        when {
            amount > 0L -> "+${formatCompactRupiah(amount)}"
            else -> formatCompactRupiah(amount)
        }

    fun parseDigitsToAmount(rawInput: String): Long {
        val digitsOnly = rawInput.filter(Char::isDigit).trimStart('0').take(12)
        if (digitsOnly.isEmpty()) return 0L
        return digitsOnly.toLongOrNull()?.coerceIn(0L, MAX_AMOUNT) ?: MAX_AMOUNT
    }

    private fun formatOneDecimalIfNeeded(value: Double): String {
        val roundedTenths = Math.round(value * 10.0)
        return if (roundedTenths % 10L == 0L) {
            (roundedTenths / 10L).toString()
        } else {
            val whole = roundedTenths / 10L
            val tenth = roundedTenths % 10L
            "$whole,$tenth"
        }
    }
}

object KeypadInputReducer {
    fun appendDigit(currentAmount: Long, digit: Int): Long {
        if (digit !in 0..9) return currentAmount
        if (currentAmount == 0L) return digit.toLong()
        val candidate = currentAmount * 10L + digit
        return if (candidate in 0L..CurrencyFormatter.MAX_AMOUNT) candidate else currentAmount
    }

    fun appendTripleZero(currentAmount: Long): Long {
        if (currentAmount <= 0L) return 0L
        if (currentAmount > CurrencyFormatter.MAX_AMOUNT / 1000L) return currentAmount
        val candidate = currentAmount * 1000L
        return if (candidate <= CurrencyFormatter.MAX_AMOUNT) candidate else currentAmount
    }

    fun backspace(currentAmount: Long): Long {
        return if (currentAmount <= 0L) 0L else currentAmount / 10L
    }

    fun addIncrement(currentAmount: Long, increment: Long): Long {
        if (increment <= 0L) return currentAmount
        val candidate = currentAmount + increment
        return if (candidate in 0L..CurrencyFormatter.MAX_AMOUNT) candidate else CurrencyFormatter.MAX_AMOUNT
    }
}
