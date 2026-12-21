package com.valry.app

import com.valry.app.domain.category.CategoryLearningProfile
import com.valry.app.domain.category.SmartCategoryClassifier
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCategoryClassifierTest {

    private val categories = listOf(
        Category(1L, "Makan & Minum", TransactionType.EXPENSE, "restaurant", "amber", true, false, 1),
        Category(2L, "Kopi & Camilan", TransactionType.EXPENSE, "cafe", "ochre", true, false, 2),
        Category(3L, "Transportasi", TransactionType.EXPENSE, "car", "cobalt", true, false, 3),
        Category(4L, "Belanja Harian", TransactionType.EXPENSE, "shopping", "jade", true, false, 4),
        Category(5L, "Tagihan & Utilitas", TransactionType.EXPENSE, "receipt", "coral", true, false, 5),
        Category(6L, "Hiburan", TransactionType.EXPENSE, "movie", "plum", true, false, 6),
        Category(7L, "Kesehatan", TransactionType.EXPENSE, "heart", "rose", true, false, 7),
        Category(8L, "Lainnya", TransactionType.EXPENSE, "other", "slate", true, false, 8),
        Category(9L, "Gaji", TransactionType.INCOME, "payments", "jade", true, false, 9),
        Category(10L, "Proyek & Freelance", TransactionType.INCOME, "work", "teal", true, false, 10),
        Category(11L, "Investasi", TransactionType.INCOME, "trending", "moss", true, false, 11),
        Category(12L, "Bonus & Hadiah", TransactionType.INCOME, "gift", "amber", true, false, 12),
        Category(13L, "Langganan AI", TransactionType.EXPENSE, "other", "indigo", false, false, 13),
    )

    @Test
    fun scoresBuiltInExpenseAndIncomeKeywordsAcrossLanguages() {
        assertEquals(
            2L,
            SmartCategoryClassifier.classify("Kopi Kenangan latte", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            1L,
            SmartCategoryClassifier.classify("Lunch ayam geprek", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            3L,
            SmartCategoryClassifier.classify("Isi bensin pertamina", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            4L,
            SmartCategoryClassifier.classify("Belanja di Indomaret", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            5L,
            SmartCategoryClassifier.classify("Token listrik PLN bulanan", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            6L,
            SmartCategoryClassifier.classify("Nonton bioskop XXI", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            7L,
            SmartCategoryClassifier.classify("Beli obat apotek kimia farma", TransactionType.EXPENSE, categories),
        )
        assertEquals(
            9L,
            SmartCategoryClassifier.classify("Transfer gaji bulanan", TransactionType.INCOME, categories),
        )
        assertEquals(
            10L,
            SmartCategoryClassifier.classify("Invoice freelance desain", TransactionType.INCOME, categories),
        )
        assertEquals(
            11L,
            SmartCategoryClassifier.classify("Dividen saham BBCA", TransactionType.INCOME, categories),
        )
        assertEquals(
            12L,
            SmartCategoryClassifier.classify("Cashback promo akhir bulan", TransactionType.INCOME, categories),
        )
    }

    @Test
    fun matchesCustomCategoryNameDirectly() {
        assertEquals(
            13L,
            SmartCategoryClassifier.classify("Bayar langganan AI bulanan", TransactionType.EXPENSE, categories),
        )
    }

    @Test
    fun ignoresStopWordsAndLearnsCustomMerchantMapping() {
        val tokens = SmartCategoryClassifier.tokenize("Pembayaran QRIS di GoPay Warung Pak Budi berhasil")
        assertFalse(tokens.contains("qris"))
        assertFalse(tokens.contains("gopay"))
        assertFalse(tokens.contains("pembayaran"))
        assertFalse(tokens.contains("di"))
        assertTrue(tokens.contains("warung"))
        assertTrue(tokens.contains("budi"))

        var profile = CategoryLearningProfile()
        profile = SmartCategoryClassifier.recordLearning(profile, "Toko Mitra Jaya", 5L)
        profile = SmartCategoryClassifier.recordLearning(profile, "Toko Mitra Jaya", 5L)
        assertEquals(
            5L,
            SmartCategoryClassifier.classify(
                text = "Toko Mitra Jaya",
                type = TransactionType.EXPENSE,
                categories = categories,
                learningProfile = profile,
            ),
        )
    }

    @Test
    fun learnedCorrectionOverridesDefaultBuiltInKeyword() {
        var profile = CategoryLearningProfile()
        // Teach that "Kopi Tuku kantor" is logged as Work/Project or Food instead of Cafe.
        repeat(2) {
            profile = SmartCategoryClassifier.recordLearning(profile, "Kopi Tuku", 1L)
        }
        assertEquals(
            1L,
            SmartCategoryClassifier.classify(
                text = "Kopi Tuku",
                type = TransactionType.EXPENSE,
                categories = categories,
                learningProfile = profile,
            ),
        )
    }

    @Test
    fun returnsNullWhenConfidenceIsTooLowAndPrunesLearnedKeys() {
        assertNull(
            SmartCategoryClassifier.classify("xyz", TransactionType.EXPENSE, categories),
        )

        var profile = CategoryLearningProfile()
        repeat(10) { idx ->
            profile = SmartCategoryClassifier.recordLearning(profile, "merchant_$idx unik_$idx", 1L, maxKeys = 5)
        }
        assertTrue(profile.tokenCategoryCounts.size <= 5)
    }
}
