package com.valry.app

import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.ui.navigation.ValryTab
import com.valry.app.domain.model.AnalyticsPeriod
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.Transaction
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.transaction.TransactionFilterCriteria
import com.valry.app.domain.transaction.TransactionFilterEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ValryLocalizationTest {

    @Test
    fun languageFromCodeFallsBackToIndonesian() {
        assertEquals(ValryLanguage.INDONESIAN, ValryLanguage.fromCode("id"))
        assertEquals(ValryLanguage.ENGLISH, ValryLanguage.fromCode("en"))
        assertEquals(ValryLanguage.INDONESIAN, ValryLanguage.fromCode(null))
        assertEquals(ValryLanguage.INDONESIAN, ValryLanguage.fromCode("fr"))
        assertEquals("Halo", ValryLanguage.INDONESIAN.pick("Halo", "Hello"))
        assertEquals("Hello", ValryLanguage.ENGLISH.pick("Halo", "Hello"))
    }

    @Test
    fun localizedNamesTranslateDefaultsWhilePreservingCustomNames() {
        val foodCategory = Category(
            id = 1L,
            name = "Makan & Minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorKey = "coral",
            isDefault = true,
        )
        val customCategory = Category(
            id = 2L,
            name = "Hobi Kamera",
            type = TransactionType.EXPENSE,
            iconKey = "camera",
            colorKey = "indigo",
            isDefault = false,
        )
        val cashWallet = Wallet(
            id = 1L,
            name = "Tunai",
            iconKey = "payments",
            colorKey = "sage",
            initialBalance = 0L,
        )
        val customWallet = Wallet(
            id = 2L,
            name = "Tabungan Rumah",
            iconKey = "account_balance",
            colorKey = "cobalt",
            initialBalance = 0L,
        )

        assertEquals("Makan & Minum", foodCategory.localizedName(ValryLanguage.INDONESIAN))
        assertEquals("Food & Drink", foodCategory.localizedName(ValryLanguage.ENGLISH))
        assertEquals("Hobi Kamera", customCategory.localizedName(ValryLanguage.ENGLISH))

        assertEquals("Tunai", cashWallet.localizedName(ValryLanguage.INDONESIAN))
        assertEquals("Cash", cashWallet.localizedName(ValryLanguage.ENGLISH))
        assertEquals("Tabungan Rumah", customWallet.localizedName(ValryLanguage.ENGLISH))
    }

    @Test
    fun transactionSearchMatchesBothIndonesianRawNamesAndEnglishAliases() {
        val today = LocalDate.of(2026, 12, 17)
        val todayEpoch = today.toEpochDay()
        val foodCategory = Category(
            id = 1L,
            name = "Makan & Minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorKey = "coral",
        )
        val salaryCategory = Category(
            id = 2L,
            name = "Gaji",
            type = TransactionType.INCOME,
            iconKey = "work",
            colorKey = "sage",
        )
        val bankWallet = Wallet(
            id = 10L,
            name = "Rekening Bank",
            iconKey = "account_balance",
            colorKey = "cobalt",
            initialBalance = 0L,
        )
        val cashWallet = Wallet(
            id = 11L,
            name = "Tunai",
            iconKey = "payments",
            colorKey = "sage",
            initialBalance = 0L,
        )

        val lunchTx = Transaction(
            id = 100L,
            amount = 45_000L,
            type = TransactionType.EXPENSE,
            category = foodCategory,
            wallet = cashWallet,
            note = "Nasi Padang",
            epochDay = todayEpoch,
            createdAtMillis = 1000L,
        )
        val paydayTx = Transaction(
            id = 101L,
            amount = 8_000_000L,
            type = TransactionType.INCOME,
            category = salaryCategory,
            wallet = bankWallet,
            note = "Bulanan",
            epochDay = todayEpoch,
            createdAtMillis = 2000L,
        )
        val list = listOf(lunchTx, paydayTx)

        val foodMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = list,
            criteria = TransactionFilterCriteria(searchQuery = "Food & Drink"),
            today = today,
        )
        assertEquals(listOf(lunchTx), foodMatch)

        val cashMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = list,
            criteria = TransactionFilterCriteria(searchQuery = "Cash"),
            today = today,
        )
        assertEquals(listOf(lunchTx), cashMatch)

        val bankMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = list,
            criteria = TransactionFilterCriteria(searchQuery = "Bank Account"),
            today = today,
        )
        assertEquals(listOf(paydayTx), bankMatch)

        val salaryMatch = TransactionFilterEngine.filterAndSort(
            allTransactions = list,
            criteria = TransactionFilterCriteria(searchQuery = "Salary"),
            today = today,
        )
        assertEquals(listOf(paydayTx), salaryMatch)
    }

    @Test
    fun settingsTabUsesMeLabelAcrossBothLanguagesAndIconOptionsLocalize() {
        assertEquals("Me", ValryTab.SETTINGS.localizedLabel(ValryLanguage.INDONESIAN))
        assertEquals("Me", ValryTab.SETTINGS.localizedLabel(ValryLanguage.ENGLISH))

        val firstIcon = CategoryCatalog.icons.first()
        assertEquals("Makan", firstIcon.localizedLabel(ValryLanguage.INDONESIAN))
        assertEquals("Food", firstIcon.localizedLabel(ValryLanguage.ENGLISH))
    }

    @Test
    fun analyticsPeriodAndFullDateLocalizeAcrossBothLanguages() {
        assertEquals("Hari Ini", AnalyticsPeriod.TODAY.localizedLabel(ValryLanguage.INDONESIAN))
        assertEquals("Today", AnalyticsPeriod.TODAY.localizedLabel(ValryLanguage.ENGLISH))
        assertEquals("Bulan Ini", AnalyticsPeriod.MONTH.localizedLabel(ValryLanguage.INDONESIAN))
        assertEquals("Month", AnalyticsPeriod.MONTH.localizedLabel(ValryLanguage.ENGLISH))

        val sampleDate = LocalDate.of(2026, 12, 18)
        val enDate = DateRangeHelper.formatFullDayAndDate(sampleDate, ValryLanguage.ENGLISH)
        val idDate = DateRangeHelper.formatFullDayAndDate(sampleDate, ValryLanguage.INDONESIAN)
        assertEquals("Fri, Dec 18, 2026", enDate)
        org.junit.Assert.assertTrue(idDate.contains("18"))
        org.junit.Assert.assertTrue(idDate.contains("2026"))
        org.junit.Assert.assertNotEquals(enDate, idDate)
    }
}
