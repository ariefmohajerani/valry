package com.valry.app

import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.MonitoredAppConfig
import com.valry.app.domain.notifcapture.NotificationCaptureSettings
import com.valry.app.domain.notifcapture.NotificationDeduplicator
import com.valry.app.domain.notifcapture.PaymentAppCatalog
import com.valry.app.domain.notifcapture.PaymentNotificationParser
import com.valry.app.domain.notifcapture.TransferPairDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCaptureTest {

    private val gopay = PaymentAppCatalog.findByKey("gopay")!!
    private val bca = PaymentAppCatalog.findByKey("bca")!!
    private val mandiri = PaymentAppCatalog.findByKey("mandiri")!!
    private val bri = PaymentAppCatalog.findByKey("bri")!!
    private val dana = PaymentAppCatalog.findByKey("dana")!!
    private val ovo = PaymentAppCatalog.findByKey("ovo")!!
    private val shopeepay = PaymentAppCatalog.findByKey("shopeepay")!!
    private val jago = PaymentAppCatalog.findByKey("jago")!!
    private val seabank = PaymentAppCatalog.findByKey("seabank")!!

    @Test
    fun parsesGopayQrisExpenseWithMerchantAndCategoryHint() {
        val result = PaymentNotificationParser.parse(
            app = gopay,
            title = "Pembayaran Berhasil",
            text = "Pembayaran QRIS di Kopi Kenangan sebesar Rp35.000 berhasil",
        )
        assertNotNull(result)
        assertEquals(35_000L, result!!.amount)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Kopi Kenangan", result.merchant)
        assertEquals("Kopi", result.categoryHintKey)
        assertEquals("Kopi Kenangan · GoPay", result.suggestedNote)
    }

    @Test
    fun parsesIndonesianDecimalsAndIdrCommaFormat() {
        assertEquals(1_250_000L, PaymentNotificationParser.parseRupiahDigits("1.250.000,00"))
        assertEquals(45_000L, PaymentNotificationParser.parseRupiahDigits("45,000.00"))
        assertEquals(35_000L, PaymentNotificationParser.parseRupiahDigits("35000.00"))
        assertNull(PaymentNotificationParser.parseRupiahDigits("50"))
    }

    @Test
    fun parsesBankTransfersAcrossIndonesianProviders() {
        val bcaRes = PaymentNotificationParser.parse(
            app = bca,
            title = "m-BCA",
            text = "Transaksi berhasil. Transfer ke Indomaret sebesar Rp 120.500,00",
        )
        assertEquals(120_500L, bcaRes?.amount)
        assertEquals(TransactionType.EXPENSE, bcaRes?.type)
        assertEquals("Belanja", bcaRes?.categoryHintKey)

        val mandiriRes = PaymentNotificationParser.parse(
            app = mandiri,
            title = "Livin' by Mandiri",
            text = "Pembayaran berhasil Rp250.000 di PLN Mobile",
        )
        assertEquals(250_000L, mandiriRes?.amount)
        assertEquals(TransactionType.EXPENSE, mandiriRes?.type)
        assertEquals("Tagihan", mandiriRes?.categoryHintKey)

        val briRes = PaymentNotificationParser.parse(
            app = bri,
            title = "BRImo",
            text = "Pembelian berhasil IDR 45,000.00 di GoRide",
        )
        assertEquals(45_000L, briRes?.amount)
        assertEquals(TransactionType.EXPENSE, briRes?.type)
        assertEquals("Transport", briRes?.categoryHintKey)
    }

    @Test
    fun parsesEwalletsExpenseAndIncome() {
        val danaRes = PaymentNotificationParser.parse(
            app = dana,
            title = "DANA",
            text = "Pembayaran berhasil Rp28.000 di Warung Padang",
        )
        assertEquals(28_000L, danaRes?.amount)
        assertEquals(TransactionType.EXPENSE, danaRes?.type)
        assertEquals("Makan", danaRes?.categoryHintKey)

        val ovoRes = PaymentNotificationParser.parse(
            app = ovo,
            title = "OVO",
            text = "Kamu menerima dana masuk Rp150.000 dari Budi",
        )
        assertEquals(150_000L, ovoRes?.amount)
        assertEquals(TransactionType.INCOME, ovoRes?.type)
        assertEquals("Budi", ovoRes?.merchant)

        val spayRes = PaymentNotificationParser.parse(
            app = shopeepay,
            title = "ShopeePay",
            text = "Cashback berhasil diterima sebesar Rp10.000",
        )
        assertEquals(10_000L, spayRes?.amount)
        assertEquals(TransactionType.INCOME, spayRes?.type)
        assertEquals("Bonus", spayRes?.categoryHintKey)
    }

    @Test
    fun parsesDigitalBankIncomingTransfersAndInterest() {
        val jagoRes = PaymentNotificationParser.parse(
            app = jago,
            title = "Bank Jago",
            text = "Uang masuk Rp2.500.000 dari PT Contoh Gaji",
        )
        assertEquals(2_500_000L, jagoRes?.amount)
        assertEquals(TransactionType.INCOME, jagoRes?.type)
        assertEquals("Gaji", jagoRes?.categoryHintKey)

        val seabankRes = PaymentNotificationParser.parse(
            app = seabank,
            title = "SeaBank",
            text = "Bunga tabungan Rp12.400 berhasil masuk ke rekening",
        )
        assertEquals(12_400L, seabankRes?.amount)
        assertEquals(TransactionType.INCOME, seabankRes?.type)
    }

    @Test
    fun disambiguatesTopUpBetweenBankAndEwallet() {
        val bankTopUp = PaymentNotificationParser.parse(
            app = bca,
            title = "Transfer Berhasil",
            text = "Top up GoPay sebesar Rp100.000 berhasil",
        )
        assertEquals(100_000L, bankTopUp?.amount)
        assertEquals(TransactionType.EXPENSE, bankTopUp?.type)

        val ewalletTopUp = PaymentNotificationParser.parse(
            app = gopay,
            title = "Top up berhasil",
            text = "Top up Rp100.000 berhasil masuk ke saldo GoPay",
        )
        assertEquals(100_000L, ewalletTopUp?.amount)
        assertEquals(TransactionType.INCOME, ewalletTopUp?.type)
    }

    @Test
    fun ignoresRemainingBalanceAndExtractsTransactionAmount() {
        val result = PaymentNotificationParser.parse(
            app = mandiri,
            title = "Transaksi Berhasil",
            text = "Pembayaran Rp35.000 di Kopi Kenangan berhasil. Sisa saldo Rp465.000",
        )
        assertEquals(35_000L, result?.amount)

        val balanceFirst = PaymentNotificationParser.parse(
            app = bca,
            title = "Transaksi Berhasil",
            text = "Sisa saldo Anda Rp2.000.000. Debit sebesar Rp50.000 berhasil di Alfamart",
        )
        assertEquals(50_000L, balanceFirst?.amount)
    }

    @Test
    fun rejectsOtpPromoFailedPendingAndChatNoise() {
        assertNull(
            PaymentNotificationParser.parse(
                bca,
                "Kode OTP",
                "Jangan berikan kode verifikasi 123456 untuk transaksi Rp500.000",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                gopay,
                "Promo Spesial",
                "Bayar QRIS dapatkan cashback hingga Rp25.000 hari ini!",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                dana,
                "Diskon Voucher",
                "Klaim sekarang potongan hingga Rp15.000 di semua merchant",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                mandiri,
                "Pembayaran Gagal",
                "Pembayaran Rp50.000 gagal karena saldo tidak cukup",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                ovo,
                "Tagihan Jatuh Tempo",
                "Tagihan Rp150.000 belum dibayar, segera bayar sebelum besok",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                gopay,
                "Budi",
                "Besok kita ketemu jam 7 di kantor ya",
            ),
        )
    }

    @Test
    fun deduplicatorBuildsStableNormalizedFingerprint() {
        val fp1 = NotificationDeduplicator.buildFingerprint(
            sourceAppKey = "GoPay",
            type = TransactionType.EXPENSE,
            amount = 35_000L,
            merchant = "Kopi Kenangan!!",
        )
        val fp2 = NotificationDeduplicator.buildFingerprint(
            sourceAppKey = "gopay",
            type = TransactionType.EXPENSE,
            amount = 35_000L,
            merchant = "  kopi   kenangan  ",
        )
        assertEquals(fp1, fp2)
        assertTrue(fp1.startsWith("gopay|EXPENSE|35000|"))
    }

    @Test
    fun transferPairDetectorMatchesCloseOppositeDraftsAcrossApps() {
        val baseTime = 1_700_000_000_000L
        val outDraft = sampleDraft(
            id = 1L,
            appKey = "bca",
            type = TransactionType.EXPENSE,
            amount = 100_000L,
            walletId = 10L,
            detectedAtMillis = baseTime,
        )
        val inDraft = sampleDraft(
            id = 2L,
            appKey = "gopay",
            type = TransactionType.INCOME,
            amount = 100_000L,
            walletId = 20L,
            detectedAtMillis = baseTime + 5_000L,
        )
        val pairs = TransferPairDetector.detectTransferPairs(listOf(outDraft, inDraft))
        assertEquals(1, pairs.size)
        assertEquals(1L, pairs.first().outflowDraft.id)
        assertEquals(2L, pairs.first().inflowDraft.id)
        assertEquals(100_000L, pairs.first().amount)
    }

    @Test
    fun transferPairDetectorRejectsMismatchedAmountExpiredWindowAndSameAppWallet() {
        val baseTime = 1_700_000_000_000L
        val out = sampleDraft(1L, "bca", TransactionType.EXPENSE, 100_000L, 10L, baseTime)
        val diffAmount = sampleDraft(2L, "gopay", TransactionType.INCOME, 99_000L, 20L, baseTime + 1_000L)
        val tooLate = sampleDraft(3L, "gopay", TransactionType.INCOME, 100_000L, 20L, baseTime + 181_000L)
        val sameAppWallet = sampleDraft(4L, "bca", TransactionType.INCOME, 100_000L, 10L, baseTime + 2_000L)

        assertTrue(TransferPairDetector.detectTransferPairs(listOf(out, diffAmount)).isEmpty())
        assertTrue(TransferPairDetector.detectTransferPairs(listOf(out, tooLate)).isEmpty())
        assertTrue(TransferPairDetector.detectTransferPairs(listOf(out, sameAppWallet)).isEmpty())
    }

    @Test
    fun transferPairDetectorGreedilyPairsClosestTimestampsWithoutReuse() {
        val baseTime = 1_700_000_000_000L
        val out1 = sampleDraft(1L, "bca", TransactionType.EXPENSE, 50_000L, 10L, baseTime)
        val inFar = sampleDraft(2L, "gopay", TransactionType.INCOME, 50_000L, 20L, baseTime + 40_000L)
        val inClose = sampleDraft(3L, "dana", TransactionType.INCOME, 50_000L, 30L, baseTime + 3_000L)

        val pairs = TransferPairDetector.detectTransferPairs(listOf(out1, inFar, inClose))
        assertEquals(1, pairs.size)
        assertEquals(3L, pairs.first().inflowDraft.id)
    }

    @Test
    fun settingsDefaultToOffAndEnforceWhitelistOnly() {
        val defaultSettings = NotificationCaptureSettings()
        assertEquals(false, defaultSettings.masterEnabled)
        assertEquals(false, defaultSettings.disclosureAccepted)
        assertNull(defaultSettings.resolveMonitoredPackage("com.whatsapp"))
        assertNull(defaultSettings.resolveMonitoredPackage("com.gojek.gopay"))

        val configured = NotificationCaptureSettings(
            masterEnabled = true,
            disclosureAccepted = true,
            appConfigs = mapOf(
                "gopay" to MonitoredAppConfig(appKey = "gopay", enabled = true, mappedWalletId = 3L),
                "bca" to MonitoredAppConfig(appKey = "bca", enabled = false),
            ),
        )
        assertNull(configured.resolveMonitoredPackage("com.whatsapp"))
        assertNull(configured.resolveMonitoredPackage("com.bca"))
        val resolved = configured.resolveMonitoredPackage("com.gojek.gopay")
        assertNotNull(resolved)
        assertEquals("gopay", resolved!!.first.appKey)
        assertEquals(3L, resolved.second.mappedWalletId)
    }

    @Test
    fun deterministicAutoSaveIdMatchesWithinBucketAndStaysInSafeRange() {
        val fpA = NotificationDeduplicator.buildFingerprint("gopay", TransactionType.EXPENSE, 35_000L, "Kopi Kenangan")
        val fpB = NotificationDeduplicator.buildFingerprint("gopay", TransactionType.EXPENSE, 35_000L, "Mixue")
        val bucketStart = 1_760_000_040_000L // Exact multiple of 120_000L.

        val idPhoneA = NotificationDeduplicator.buildDeterministicAutoSaveId(fpA, bucketStart + 5_000L)
        val idPhoneB = NotificationDeduplicator.buildDeterministicAutoSaveId(fpA, bucketStart + 90_000L)
        val idOtherMerchant = NotificationDeduplicator.buildDeterministicAutoSaveId(fpB, bucketStart + 5_000L)
        val idNextBucket = NotificationDeduplicator.buildDeterministicAutoSaveId(
            fpA,
            bucketStart + NotificationDeduplicator.AUTO_SAVE_BUCKET_MS + 1_000L,
        )

        assertEquals(idPhoneA, idPhoneB)
        assertTrue(idPhoneA != idOtherMerchant)
        assertTrue(idPhoneA != idNextBucket)
        assertTrue(idPhoneA > com.valry.app.core.util.SyncIdGenerator.SEED_MAX_ID)
        assertTrue(idPhoneA <= com.valry.app.core.util.SyncIdGenerator.MAX_SAFE_ID)
    }

    @Test
    fun parsesMyBcaFinancialDiaryEnglishSpentNotification() {
        val result = PaymentNotificationParser.parse(
            app = bca,
            title = "Financial Diary",
            text = "You spent IDR 35,000.00 at Shopping.",
        )
        assertNotNull(result)
        assertEquals(35_000L, result!!.amount)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Shopping", result.merchant)
    }

    @Test
    fun parsesMyBcaEnglishYouReceivedIncomingNotifications() {
        val withSender = PaymentNotificationParser.parse(
            app = bca,
            title = "Financial Diary",
            text = "You Received IDR 250,000.00 from Budi Santoso.",
        )
        assertNotNull(withSender)
        assertEquals(250_000L, withSender!!.amount)
        assertEquals(TransactionType.INCOME, withSender.type)
        assertEquals("Budi Santoso", withSender.merchant)

        val withoutSender = PaymentNotificationParser.parse(
            app = bca,
            title = "myBCA",
            text = "You Received IDR 100,000.00.",
        )
        assertNotNull(withoutSender)
        assertEquals(100_000L, withoutSender!!.amount)
        assertEquals(TransactionType.INCOME, withoutSender.type)
        assertEquals("Transfer Masuk", withoutSender.merchant)
    }

    @Test
    fun parsesShopeePayStandalonePaymentNotificationWithAmountInMiddle() {
        val result = PaymentNotificationParser.parse(
            app = shopeepay,
            title = "Pembayaran sebesar Rp32.400 berhasil",
            text = "Pembayaran sebesar Rp32.400 dengan ShopeePay telah berhasil.",
        )
        assertNotNull(result)
        assertEquals(32_400L, result!!.amount)
        assertEquals(TransactionType.EXPENSE, result.type)
    }

    @Test
    fun parsesShopeePayTopUpNotificationWithoutGenericPossessiveMerchant() {
        val result = PaymentNotificationParser.parse(
            app = shopeepay,
            title = "Isi Saldo Berhasil",
            text = "Pengisian saldo sebesar Rp34.500 telah ditambahkan ke ShopeePay-mu. Saldo saat ini sebesar Rp54.074.",
        )
        assertNotNull(result)
        assertEquals(34_500L, result!!.amount)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals("Top Up", result.merchant)
    }

    @Test
    fun detectsTransferPairWithTopUpAdminFee() {
        val now = 1_760_000_000_000L
        val bcaOut = sampleDraft(
            id = 10L,
            appKey = "bca",
            type = TransactionType.EXPENSE,
            amount = 35_000L,
            walletId = 1L,
            detectedAtMillis = now,
        )
        val spayIn = sampleDraft(
            id = 11L,
            appKey = "shopeepay",
            type = TransactionType.INCOME,
            amount = 34_500L,
            walletId = 2L,
            detectedAtMillis = now + 45_000L,
            merchantOrTitle = "Top Up",
            suggestedNote = "Top Up · ShopeePay",
        )

        val pairs = TransferPairDetector.detectTransferPairs(listOf(bcaOut, spayIn))
        assertEquals(1, pairs.size)
        assertEquals(35_000L, pairs.first().amount)
        assertEquals(34_500L, pairs.first().inflowAmount)
        assertEquals(500L, pairs.first().adminFee)

        val tooLargeDiffIn = sampleDraft(
            id = 12L,
            appKey = "shopeepay",
            type = TransactionType.INCOME,
            amount = 20_000L,
            walletId = 2L,
            detectedAtMillis = now + 45_000L,
            merchantOrTitle = "Top Up",
            suggestedNote = "Top Up · ShopeePay",
        )
        assertTrue(TransferPairDetector.detectTransferPairs(listOf(bcaOut, tooLargeDiffIn)).isEmpty())
    }

    @Test
    fun allSupportedPaymentAppsHaveMatchingBrandColors() {
        val brandColorKeys = com.valry.app.core.designsystem.icon.CategoryCatalog.walletBrandColors
            .map { it.key }
            .toSet()
        assertEquals(PaymentAppCatalog.apps.size, brandColorKeys.size)
        PaymentAppCatalog.apps.forEach { app ->
            assertTrue(
                "Missing brand color token for ${app.appKey}",
                app.appKey in brandColorKeys,
            )
        }
    }

    private fun sampleDraft(
        id: Long,
        appKey: String,
        type: TransactionType,
        amount: Long,
        walletId: Long?,
        detectedAtMillis: Long,
        merchantOrTitle: String = "Sample",
        suggestedNote: String = "Sample",
    ): DetectedTransactionDraft = DetectedTransactionDraft(
        id = id,
        fingerprint = "$appKey|$type|$amount|$id",
        sourceAppKey = appKey,
        sourceAppName = appKey.uppercase(),
        sourcePackage = "pkg.$appKey",
        amount = amount,
        type = type,
        merchantOrTitle = merchantOrTitle,
        suggestedNote = suggestedNote,
        suggestedCategoryId = 1L,
        suggestedWalletId = walletId,
        detectedAtMillis = detectedAtMillis,
        epochDay = 20_000L,
    )
}
