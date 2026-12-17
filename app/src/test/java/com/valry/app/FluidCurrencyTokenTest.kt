package com.valry.app

import com.valry.app.core.designsystem.component.CurrencyTokenKind
import com.valry.app.core.designsystem.component.buildCurrencyGlyphTokens
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class FluidCurrencyTokenTest {

    @Test
    fun `zero rupiah yields anchored prefix and first digit slot`() {
        val tokens = buildCurrencyGlyphTokens(CurrencyFormatter.formatRupiah(0L))
        assertEquals(
            listOf(
                "rp" to "Rp ",
                "d_0" to "0",
            ),
            tokens.map { it.id to it.text },
        )
        assertEquals(CurrencyTokenKind.PREFIX_RP, tokens[0].kind)
        assertEquals(CurrencyTokenKind.DIGIT, tokens[1].kind)
    }

    @Test
    fun `thousands separator preserves group rank id across powers of ten`() {
        val fiveTwoHundred = buildCurrencyGlyphTokens(CurrencyFormatter.formatRupiah(5_200L))
        val fiftyTwoThousand = buildCurrencyGlyphTokens(CurrencyFormatter.formatRupiah(52_000L))
        val fiveTwoHundredThousand = buildCurrencyGlyphTokens(CurrencyFormatter.formatRupiah(520_000L))
        val fivePointTwoMillion = buildCurrencyGlyphTokens(CurrencyFormatter.formatRupiah(5_200_000L))

        assertEquals(listOf("sep_1"), fiveTwoHundred.filter { it.kind == CurrencyTokenKind.SEPARATOR }.map { it.id })
        assertEquals(listOf("sep_1"), fiftyTwoThousand.filter { it.kind == CurrencyTokenKind.SEPARATOR }.map { it.id })
        assertEquals(listOf("sep_1"), fiveTwoHundredThousand.filter { it.kind == CurrencyTokenKind.SEPARATOR }.map { it.id })
        assertEquals(listOf("sep_2", "sep_1"), fivePointTwoMillion.filter { it.kind == CurrencyTokenKind.SEPARATOR }.map { it.id })
    }

    @Test
    fun `signed expense and income keep prefix rp anchored separately from sign`() {
        val expenseTokens = buildCurrencyGlyphTokens(
            CurrencyFormatter.formatRupiah(50_000L, type = TransactionType.EXPENSE),
        )
        val incomeTokens = buildCurrencyGlyphTokens(
            CurrencyFormatter.formatRupiah(50_000L, type = TransactionType.INCOME, includePlusForIncome = true),
        )

        assertEquals("sign" to "-", expenseTokens[0].id to expenseTokens[0].text)
        assertEquals("rp" to "Rp ", expenseTokens[1].id to expenseTokens[1].text)
        assertEquals("sign" to "+", incomeTokens[0].id to incomeTokens[0].text)
        assertEquals("rp" to "Rp ", incomeTokens[1].id to incomeTokens[1].text)
    }

    @Test
    fun `masked currency string keeps rp prefix and bullet glyph ids`() {
        val maskedTokens = buildCurrencyGlyphTokens("Rp ••••••")

        assertEquals(7, maskedTokens.size)
        assertEquals("rp" to "Rp ", maskedTokens[0].id to maskedTokens[0].text)
        for (i in 0 until 6) {
            assertEquals("d_$i" to "•", maskedTokens[i + 1].id to maskedTokens[i + 1].text)
        }
    }
}
