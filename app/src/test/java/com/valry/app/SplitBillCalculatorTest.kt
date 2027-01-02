package com.valry.app

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.domain.splitbill.SplitBillCalculator
import com.valry.app.domain.splitbill.SplitPersonInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitBillCalculatorTest {

    @Test
    fun calculateEqualPreservesExactGrandTotalWithRemainders() {
        val result = SplitBillCalculator.calculateEqual(
            totalBaseAmount = 100_000L,
            participantCount = 3,
            taxPercent = 0.0,
            servicePercent = 0.0,
            discountAmount = 0L,
            language = ValryLanguage.INDONESIAN,
        )
        assertEquals(100_000L, result.grandTotal)
        assertEquals(3, result.shares.size)
        assertEquals(100_000L, result.shares.sumOf { it.finalAmount })
        assertEquals(33_333L, result.myShareAmount)
        assertEquals(33_334L, result.shares.last().finalAmount)
    }

    @Test
    fun calculateByPersonDistributesTaxServiceAndDiscountProportionally() {
        val participants = listOf(
            SplitPersonInput(id = 1, name = "Kamu", baseAmount = 50_000L, isMe = true),
            SplitPersonInput(id = 2, name = "Budi", baseAmount = 100_000L),
            SplitPersonInput(id = 3, name = "Sari", baseAmount = 50_000L),
        )
        val result = SplitBillCalculator.calculateByPerson(
            participants = participants,
            taxPercent = 10.0,
            servicePercent = 5.0,
            discountAmount = 20_000L,
        )
        // Subtotal 200k + 20k tax + 10k service - 20k discount = 210k
        assertEquals(200_000L, result.subtotal)
        assertEquals(20_000L, result.taxAmount)
        assertEquals(10_000L, result.serviceAmount)
        assertEquals(20_000L, result.discountAmount)
        assertEquals(210_000L, result.grandTotal)
        assertEquals(result.grandTotal, result.shares.sumOf { it.finalAmount })
        assertEquals(52_500L, result.myShareAmount)
        assertEquals(105_000L, result.shares[1].finalAmount)
    }

    @Test
    fun formatShareSummaryAndNoteAreCleanAndBilingual() {
        val result = SplitBillCalculator.calculateEqual(
            totalBaseAmount = 120_000L,
            participantCount = 4,
            taxPercent = 10.0,
            language = ValryLanguage.INDONESIAN,
        )
        val summaryId = SplitBillCalculator.formatShareSummary("Makan Siang", result, ValryLanguage.INDONESIAN)
        assertTrue(summaryId.contains("Ringkasan Patungan: Makan Siang"))
        assertTrue(summaryId.contains("Bagian per orang:"))
        assertFalse(summaryId.contains("\u2014"))
        assertFalse(summaryId.contains("\u2013"))

        val summaryEn = SplitBillCalculator.formatShareSummary("", result, ValryLanguage.ENGLISH)
        assertTrue(summaryEn.contains("Split Bill Summary: Split Bill"))
        assertTrue(summaryEn.contains("Share per person:"))

        val noteId = SplitBillCalculator.buildExpenseNote("Makan Siang", 4, ValryLanguage.INDONESIAN)
        assertEquals("Patungan Makan Siang (1/4 orang)", noteId)
        val noteEn = SplitBillCalculator.buildExpenseNote("Lunch", 4, ValryLanguage.ENGLISH)
        assertEquals("Split bill Lunch (1/4 people)", noteEn)
    }
}
