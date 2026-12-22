package com.valry.app

import com.valry.app.domain.model.Wallet
import com.valry.app.domain.wallet.SavedTransferFeePreference
import com.valry.app.domain.wallet.TransferAdminFeeResolver
import com.valry.app.domain.wallet.TransferFeeMode
import com.valry.app.domain.wallet.WalletProviderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferAdminFeeResolverTest {

    private fun wallet(
        id: Long,
        name: String,
        colorKey: String = "indigo",
        iconKey: String = "wallet",
    ) = Wallet(
        id = id,
        name = name,
        iconKey = iconKey,
        colorKey = colorKey,
        initialBalance = 500_000L,
    )

    @Test
    fun resolvesProvidersByColorKeyNameAndIconFallback() {
        assertEquals(WalletProviderKind.BCA, TransferAdminFeeResolver.resolveProvider(wallet(1, "Rekening Utama", colorKey = "bca")))
        assertEquals(WalletProviderKind.BLU, TransferAdminFeeResolver.resolveProvider(wallet(2, "blu by BCA Digital", colorKey = "indigo")))
        assertEquals(WalletProviderKind.BCA, TransferAdminFeeResolver.resolveProvider(wallet(3, "myBCA", colorKey = "indigo")))
        assertEquals(WalletProviderKind.UNKNOWN, TransferAdminFeeResolver.resolveProvider(wallet(4, "Perdana", colorKey = "indigo", iconKey = "wallet")))
        assertEquals(WalletProviderKind.GENERIC_BANK, TransferAdminFeeResolver.resolveProvider(wallet(5, "Bank Lokal", colorKey = "indigo", iconKey = "bank")))
        assertEquals(WalletProviderKind.GENERIC_EWALLET, TransferAdminFeeResolver.resolveProvider(wallet(6, "Dompet Digital", colorKey = "indigo", iconKey = "ewallet")))
        assertEquals(WalletProviderKind.CASH, TransferAdminFeeResolver.resolveProvider(wallet(7, "Tunai")))
    }

    @Test
    fun suggestsBuiltInFeesAndModesForIndonesianPairs() {
        val bca = wallet(1, "BCA", colorKey = "bca")
        val mandiri = wallet(2, "Mandiri", colorKey = "mandiri")
        val gopay = wallet(3, "GoPay", colorKey = "gopay")
        val shopeepay = wallet(4, "ShopeePay", colorKey = "shopeepay")
        val dana = wallet(5, "DANA", colorKey = "dana")
        val ovo = wallet(6, "OVO", colorKey = "ovo")
        val seabank = wallet(7, "SeaBank", colorKey = "seabank")
        val jago = wallet(8, "Jago", colorKey = "jago")
        val blu = wallet(9, "blu", colorKey = "blu")
        val cash = wallet(10, "Cash")

        val bcaToSpay = TransferAdminFeeResolver.suggestBuiltIn(bca, shopeepay)
        assertEquals(500L, bcaToSpay.fee)
        assertEquals(TransferFeeMode.DEDUCT_FROM_INFLOW, bcaToSpay.mode)
        assertTrue(bcaToSpay.isAutoDetected)

        val bcaToGopay = TransferAdminFeeResolver.suggestBuiltIn(bca, gopay)
        assertEquals(1_000L, bcaToGopay.fee)
        assertEquals(TransferFeeMode.ADD_TO_OUTFLOW, bcaToGopay.mode)

        val bcaToOvo = TransferAdminFeeResolver.suggestBuiltIn(bca, ovo)
        assertEquals(1_000L, bcaToOvo.fee)
        assertEquals(TransferFeeMode.ADD_TO_OUTFLOW, bcaToOvo.mode)

        val bcaToDana = TransferAdminFeeResolver.suggestBuiltIn(bca, dana)
        assertEquals(500L, bcaToDana.fee)
        assertEquals(TransferFeeMode.ADD_TO_OUTFLOW, bcaToDana.mode)

        val bcaToMandiri = TransferAdminFeeResolver.suggestBuiltIn(bca, mandiri)
        assertEquals(2_500L, bcaToMandiri.fee)
        assertEquals(TransferFeeMode.ADD_TO_OUTFLOW, bcaToMandiri.mode)

        val seaToSpay = TransferAdminFeeResolver.suggestBuiltIn(seabank, shopeepay)
        assertEquals(0L, seaToSpay.fee)
        assertEquals(TransferFeeMode.DEDUCT_FROM_INFLOW, seaToSpay.mode)

        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(seabank, bca).fee)
        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(jago, bca).fee)
        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(blu, bca).fee)
        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(cash, bca).fee)
        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(bca, cash).fee)
        assertEquals(0L, TransferAdminFeeResolver.suggestBuiltIn(shopeepay, seabank).fee)
        assertEquals(2_500L, TransferAdminFeeResolver.suggestBuiltIn(gopay, bca).fee)
    }

    @Test
    fun rememberedPreferenceOverridesBuiltInSuggestion() {
        val bca = wallet(1, "BCA", colorKey = "bca")
        val gopay = wallet(2, "GoPay", colorKey = "gopay")
        val remembered = mapOf(
            TransferAdminFeeResolver.pairKey(1, 2) to SavedTransferFeePreference(
                fee = 1_500L,
                mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
            ),
        )

        val suggestion = TransferAdminFeeResolver.suggest(bca, gopay, remembered)
        assertEquals(1_500L, suggestion.fee)
        assertEquals(TransferFeeMode.DEDUCT_FROM_INFLOW, suggestion.mode)
        assertTrue(suggestion.isRemembered)
        assertFalse(suggestion.isAutoDetected)
    }

    @Test
    fun calculatesBreakdownForBothModesAndRejectsExcessiveDeductedFee() {
        val added = TransferAdminFeeResolver.calculateBreakdown(
            transferAmount = 35_000L,
            adminFee = 500L,
            mode = TransferFeeMode.ADD_TO_OUTFLOW,
        )
        assertTrue(added.isValid)
        assertEquals(35_500L, added.outflowAmount)
        assertEquals(35_000L, added.inflowAmount)

        val deducted = TransferAdminFeeResolver.calculateBreakdown(
            transferAmount = 35_000L,
            adminFee = 500L,
            mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
        )
        assertTrue(deducted.isValid)
        assertEquals(35_000L, deducted.outflowAmount)
        assertEquals(34_500L, deducted.inflowAmount)

        val invalidEqual = TransferAdminFeeResolver.calculateBreakdown(
            transferAmount = 500L,
            adminFee = 500L,
            mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
        )
        assertFalse(invalidEqual.isValid)
        assertEquals(0L, invalidEqual.inflowAmount)

        val invalidExceed = TransferAdminFeeResolver.calculateBreakdown(
            transferAmount = 1_000L,
            adminFee = 2_500L,
            mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
        )
        assertFalse(invalidExceed.isValid)
    }

    @Test
    fun formatsTransferNoteWithAdminFeeWithoutDuplicatingAdminText() {
        assertEquals("Topup", TransferAdminFeeResolver.formatTransferNote("Topup", 0L))
        assertEquals("", TransferAdminFeeResolver.formatTransferNote("  ", 0L))
        assertEquals("Admin Rp 500", TransferAdminFeeResolver.formatTransferNote("", 500L))
        assertEquals("Topup (admin Rp 500)", TransferAdminFeeResolver.formatTransferNote("Topup", 500L))
        assertEquals("Topup admin 1000", TransferAdminFeeResolver.formatTransferNote("Topup admin 1000", 1_000L))
    }
}
