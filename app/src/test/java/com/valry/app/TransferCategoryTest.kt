package com.valry.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.localizedName
import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.domain.category.SmartCategoryClassifier
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.PaymentAppCatalog
import com.valry.app.domain.notifcapture.PaymentNotificationParser
import com.valry.app.domain.wallet.TransferCategoryResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferCategoryTest {

    private val customTopUpIncome = CategoryEntity(
        id = 1001L,
        name = "Top up",
        type = TransactionType.INCOME,
        iconKey = "ewallet",
        colorKey = "coral",
        isDefault = false,
        sortOrder = 99,
    )

    private val allSeedsWithCustomTopUp = DefaultCategories.initialSeeds + customTopUpIncome

    @Test
    fun defaultSeedsIncludeDedicatedTransferOutAndTransferInCategories() {
        val outSeed = DefaultCategories.initialSeeds.firstOrNull { it.id == DefaultCategories.TRANSFER_OUT_ID }
        val inSeed = DefaultCategories.initialSeeds.firstOrNull { it.id == DefaultCategories.TRANSFER_IN_ID }

        assertNotNull(outSeed)
        assertEquals("Transfer Keluar", outSeed!!.name)
        assertEquals(TransactionType.EXPENSE, outSeed.type)
        assertEquals("transfer_out", outSeed.iconKey)
        assertTrue(outSeed.isDefault)

        assertNotNull(inSeed)
        assertEquals("Transfer Masuk", inSeed!!.name)
        assertEquals(TransactionType.INCOME, inSeed.type)
        assertEquals("transfer_in", inSeed.iconKey)
        assertTrue(inSeed.isDefault)
    }

    @Test
    fun categoryCatalogAndStringsExposeTransferIconsAndEnglishLabels() {
        val transferOutOpt = CategoryCatalog.icons.firstOrNull { it.key == "transfer_out" }
        val transferInOpt = CategoryCatalog.icons.firstOrNull { it.key == "transfer_in" }
        val transferOpt = CategoryCatalog.icons.firstOrNull { it.key == "transfer" }

        assertEquals(Icons.Rounded.NorthEast, transferOutOpt?.icon)
        assertEquals(Icons.Rounded.SouthWest, transferInOpt?.icon)
        assertEquals(Icons.Rounded.SwapHoriz, transferOpt?.icon)

        assertEquals("Transfer Out", transferOutOpt?.localizedLabel(ValryLanguage.ENGLISH))
        assertEquals("Transfer In", transferInOpt?.localizedLabel(ValryLanguage.ENGLISH))
        assertEquals("Transfer", transferOpt?.localizedLabel(ValryLanguage.ENGLISH))

        assertEquals("Transfer Out", DefaultCategories.transferOutSeed.toDomain().localizedName(ValryLanguage.ENGLISH))
        assertEquals("Transfer In", DefaultCategories.transferInSeed.toDomain().localizedName(ValryLanguage.ENGLISH))
        assertEquals("Transfer Keluar", DefaultCategories.transferOutSeed.toDomain().localizedName(ValryLanguage.INDONESIAN))
        assertEquals("Transfer Masuk", DefaultCategories.transferInSeed.toDomain().localizedName(ValryLanguage.INDONESIAN))
    }

    @Test
    fun resolverPrefersDedicatedTransferCategoriesOverFallbackAndCustomIncome() {
        assertEquals(
            DefaultCategories.TRANSFER_OUT_ID,
            TransferCategoryResolver.resolveTransferCategoryId(allSeedsWithCustomTopUp, TransactionType.EXPENSE),
        )
        assertEquals(
            DefaultCategories.TRANSFER_IN_ID,
            TransferCategoryResolver.resolveTransferCategoryId(allSeedsWithCustomTopUp, TransactionType.INCOME),
        )

        val archivedTransfer = allSeedsWithCustomTopUp.map {
            if (it.id == DefaultCategories.TRANSFER_OUT_ID || it.id == DefaultCategories.TRANSFER_IN_ID) {
                it.copy(isArchived = true)
            } else {
                it
            }
        }
        assertNull(TransferCategoryResolver.resolveStrictTransferCategoryId(archivedTransfer, TransactionType.EXPENSE))
        assertNull(TransferCategoryResolver.resolveStrictTransferCategoryId(archivedTransfer, TransactionType.INCOME))
        assertEquals(
            8L,
            TransferCategoryResolver.resolveTransferCategoryId(archivedTransfer, TransactionType.EXPENSE),
        )
        assertEquals(
            1001L,
            TransferCategoryResolver.resolveTransferCategoryId(archivedTransfer, TransactionType.INCOME),
        )
    }

    @Test
    fun legacyBackfillMigratesOnlyTransferKeAndTransferDariTransactions() {
        val txs = listOf(
            TransactionEntity(1L, 155_000L, TransactionType.EXPENSE, 8L, 2L, "Transfer ke Shopeepay", 20_000L, 1_000L),
            TransactionEntity(2L, 155_000L, TransactionType.INCOME, 1001L, 3L, "Transfer dari BCA", 20_000L, 1_001L),
            TransactionEntity(3L, 500L, TransactionType.EXPENSE, 8L, 2L, "Admin Topup Shopeepay", 20_000L, 1_002L),
            TransactionEntity(4L, 32_400L, TransactionType.EXPENSE, 1L, 3L, "Beli Makan Malem", 20_000L, 1_003L),
            TransactionEntity(5L, 50_000L, TransactionType.EXPENSE, DefaultCategories.TRANSFER_OUT_ID, 2L, "Transfer ke GoPay", 20_000L, 1_004L),
            TransactionEntity(6L, 50_000L, TransactionType.INCOME, DefaultCategories.TRANSFER_IN_ID, 3L, "Transfer dari BCA", 20_000L, 1_005L),
        )

        val updates = TransferCategoryResolver.findLegacyTransferBackfillUpdates(
            transactions = txs,
            transferOutCategoryId = DefaultCategories.TRANSFER_OUT_ID,
            transferInCategoryId = DefaultCategories.TRANSFER_IN_ID,
        )

        assertEquals(2, updates.size)
        assertEquals(1L, updates[0].id)
        assertEquals(DefaultCategories.TRANSFER_OUT_ID, updates[0].categoryId)
        assertEquals(2L, updates[1].id)
        assertEquals(DefaultCategories.TRANSFER_IN_ID, updates[1].categoryId)
    }

    @Test
    fun classifierMapsStandaloneTopUpWithoutRegressingSalaryTransfers() {
        val domainCategories = DefaultCategories.initialSeeds.map { it.toDomain() }

        assertEquals(
            DefaultCategories.TRANSFER_OUT_ID,
            SmartCategoryClassifier.classify("Top up GoPay", TransactionType.EXPENSE, domainCategories),
        )
        assertEquals(
            DefaultCategories.TRANSFER_IN_ID,
            SmartCategoryClassifier.classify("Top Up · ShopeePay", TransactionType.INCOME, domainCategories),
        )
        assertEquals(
            9L,
            SmartCategoryClassifier.classify("Transfer gaji bulanan", TransactionType.INCOME, domainCategories),
        )
    }

    @Test
    fun parserAssignsTransferHintsForTopUpWhilePreservingMerchantHints() {
        val bca = PaymentAppCatalog.findByKey("bca")!!
        val shopeepay = PaymentAppCatalog.findByKey("shopeepay")!!

        val bankTopUp = PaymentNotificationParser.parse(
            app = bca,
            title = "Transfer Berhasil",
            text = "Top up GoPay sebesar Rp100.000 berhasil",
        )
        assertEquals("Transfer Keluar", bankTopUp?.categoryHintKey)

        val spayTopUp = PaymentNotificationParser.parse(
            app = shopeepay,
            title = "Isi Saldo Berhasil",
            text = "Pengisian saldo sebesar Rp34.500 telah ditambahkan ke ShopeePay-mu.",
        )
        assertEquals("Transfer Masuk", spayTopUp?.categoryHintKey)

        val indomaretTransfer = PaymentNotificationParser.parse(
            app = bca,
            title = "m-BCA",
            text = "Transaksi berhasil. Transfer ke Indomaret sebesar Rp 120.500,00",
        )
        assertEquals("Belanja", indomaretTransfer?.categoryHintKey)
    }

    @Test
    fun isTransferCategoryMatchesSeedIdsAndNamesWithoutMatchingCustomIconReuse() {
        val outSeed = DefaultCategories.transferOutSeed
        val inSeed = DefaultCategories.transferInSeed
        val recreatedOut = CategoryEntity(
            id = 2001L,
            name = "Transfer Out",
            type = TransactionType.EXPENSE,
            iconKey = "other",
            colorKey = "indigo",
        )
        val recreatedIn = CategoryEntity(
            id = 2002L,
            name = "  transfer masuk ",
            type = TransactionType.INCOME,
            iconKey = "other",
            colorKey = "teal",
        )
        val customIconReuse = CategoryEntity(
            id = 2003L,
            name = "Kirim Ortu",
            type = TransactionType.EXPENSE,
            iconKey = "transfer_out",
            colorKey = "rose",
        )
        val normalFood = DefaultCategories.initialSeeds.first { it.id == 1L }

        assertTrue(TransferCategoryResolver.isTransferCategory(outSeed))
        assertTrue(TransferCategoryResolver.isTransferCategory(inSeed))
        assertTrue(TransferCategoryResolver.isTransferCategory(recreatedOut))
        assertTrue(TransferCategoryResolver.isTransferCategory(recreatedIn))
        assertTrue(TransferCategoryResolver.isTransferCategory(outSeed.toDomain()))
        assertTrue(TransferCategoryResolver.isTransferCategory(inSeed.toDomain()))

        val customTx = com.valry.app.domain.model.Transaction(
            id = 99L,
            amount = 500_000L,
            type = TransactionType.EXPENSE,
            category = customIconReuse.toDomain(),
            note = "Uang bulanan ortu",
            epochDay = 20_400L,
            createdAtMillis = 1_000L,
        )
        val transferTx = customTx.copy(id = 100L, category = outSeed.toDomain())

        org.junit.Assert.assertFalse(TransferCategoryResolver.isTransferCategory(customIconReuse))
        org.junit.Assert.assertFalse(TransferCategoryResolver.isTransferCategory(normalFood))
        org.junit.Assert.assertFalse(TransferCategoryResolver.isInternalTransfer(customTx))
        assertTrue(TransferCategoryResolver.isInternalTransfer(transferTx))
    }

    @Test
    fun resolveAdminFeeCategoryIdPrefersLainnyaAndNeverReturnsTransferCategory() {
        assertEquals(
            8L,
            TransferCategoryResolver.resolveAdminFeeCategoryId(DefaultCategories.initialSeeds),
        )

        val archivedLainnya = DefaultCategories.initialSeeds.map {
            if (it.id == 8L) it.copy(isArchived = true) else it
        }
        val fallbackId = TransferCategoryResolver.resolveAdminFeeCategoryId(archivedLainnya)
        assertNotNull(fallbackId)
        assertTrue(fallbackId != DefaultCategories.TRANSFER_OUT_ID)

        val onlyTransferExpense = listOf(
            DefaultCategories.transferOutSeed,
            DefaultCategories.transferInSeed,
        )
        assertNull(TransferCategoryResolver.resolveAdminFeeCategoryId(onlyTransferExpense))
    }
}
