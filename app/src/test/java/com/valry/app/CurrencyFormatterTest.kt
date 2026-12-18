package com.valry.app

import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun formatRupiah_formatsStandardAndSignedValues() {
        assertEquals("Rp 0", CurrencyFormatter.formatRupiah(0L))
        assertEquals("Rp 125.000", CurrencyFormatter.formatRupiah(125_000L))
        assertEquals(
            "-Rp 45.000",
            CurrencyFormatter.formatRupiah(45_000L, type = TransactionType.EXPENSE),
        )
        assertEquals(
            "+Rp 5.500.000",
            CurrencyFormatter.formatRupiah(
                5_500_000L,
                type = TransactionType.INCOME,
                includePlusForIncome = true,
            ),
        )
        assertEquals(
            "Rp 5.500.000",
            CurrencyFormatter.formatRupiah(
                5_500_000L,
                type = TransactionType.INCOME,
                includePlusForIncome = false,
            ),
        )
    }

    @Test
    fun formatSignedNetRupiah_handlesPositiveNegativeAndZero() {
        assertEquals("Rp 0", CurrencyFormatter.formatSignedNetRupiah(0L))
        assertEquals("+Rp 250.000", CurrencyFormatter.formatSignedNetRupiah(250_000L))
        assertEquals("-Rp 75.500", CurrencyFormatter.formatSignedNetRupiah(-75_500L))
    }

    @Test
    fun formatCompactRupiah_formatsChartLabelsCorrectly() {
        assertEquals("0", CurrencyFormatter.formatCompactRupiah(0L))
        assertEquals("750", CurrencyFormatter.formatCompactRupiah(750L))
        assertEquals("45rb", CurrencyFormatter.formatCompactRupiah(45_000L))
        assertEquals("1,2jt", CurrencyFormatter.formatCompactRupiah(1_240_000L))
        assertEquals("15jt", CurrencyFormatter.formatCompactRupiah(15_000_000L))
        assertEquals("2,5M", CurrencyFormatter.formatCompactRupiah(2_500_000_000L))
    }

    @Test
    fun formatSignedCompactRupiah_formatsPositiveNegativeAndZero() {
        assertEquals("0", CurrencyFormatter.formatSignedCompactRupiah(0L))
        assertEquals("+341rb", CurrencyFormatter.formatSignedCompactRupiah(341_000L))
        assertEquals("-341rb", CurrencyFormatter.formatSignedCompactRupiah(-341_000L))
        assertEquals("+1,2jt", CurrencyFormatter.formatSignedCompactRupiah(1_240_000L))
        assertEquals("-2,5jt", CurrencyFormatter.formatSignedCompactRupiah(-2_500_000L))
    }

    @Test
    fun keypadInputReducer_handlesDigitsTripleZeroBackspaceQuickAddAndMaxCap() {
        var amount = 0L
        amount = KeypadInputReducer.appendTripleZero(amount)
        assertEquals(0L, amount)

        amount = KeypadInputReducer.appendDigit(amount, 3)
        amount = KeypadInputReducer.appendDigit(amount, 5)
        amount = KeypadInputReducer.appendTripleZero(amount)
        assertEquals(35_000L, amount)

        amount = KeypadInputReducer.addIncrement(amount, 25_000L)
        assertEquals(60_000L, amount)

        amount = KeypadInputReducer.backspace(amount)
        assertEquals(6_000L, amount)

        // Cap protection
        val nearMax = CurrencyFormatter.MAX_AMOUNT - 100L
        assertEquals(nearMax, KeypadInputReducer.appendDigit(nearMax, 9))
        assertEquals(nearMax, KeypadInputReducer.appendTripleZero(nearMax))
        assertEquals(
            CurrencyFormatter.MAX_AMOUNT,
            KeypadInputReducer.addIncrement(nearMax, 50_000L),
        )
    }

    @Test
    fun parseDigitsToAmount_stripsFormattingLeadingZerosAndAppliesCap() {
        assertEquals(0L, CurrencyFormatter.parseDigitsToAmount(""))
        assertEquals(0L, CurrencyFormatter.parseDigitsToAmount("abc.,"))
        assertEquals(500L, CurrencyFormatter.parseDigitsToAmount("000500"))
        assertEquals(1_250_000L, CurrencyFormatter.parseDigitsToAmount("1.250.000"))
        assertEquals(
            CurrencyFormatter.MAX_AMOUNT,
            CurrencyFormatter.parseDigitsToAmount("999999999999999"),
        )
    }
}
