package com.valry.app.domain.notifcapture

import androidx.compose.runtime.Immutable
import com.valry.app.domain.model.TransactionType
import kotlinx.serialization.Serializable

enum class PaymentAppCategory {
    BANK,
    EWALLET,
}

@Immutable
data class SupportedPaymentApp(
    val appKey: String,
    val displayName: String,
    val shortLabel: String,
    val category: PaymentAppCategory,
    val packageNames: Set<String>,
    val defaultWalletHint: String,
)

object PaymentAppCatalog {
    val apps: List<SupportedPaymentApp> = listOf(
        SupportedPaymentApp(
            appKey = "gopay",
            displayName = "GoPay / Gojek",
            shortLabel = "GoPay",
            category = PaymentAppCategory.EWALLET,
            packageNames = setOf("com.gojek.gopay", "com.gojek.app"),
            defaultWalletHint = "E-Wallet",
        ),
        SupportedPaymentApp(
            appKey = "dana",
            displayName = "DANA",
            shortLabel = "DANA",
            category = PaymentAppCategory.EWALLET,
            packageNames = setOf("id.dana"),
            defaultWalletHint = "E-Wallet",
        ),
        SupportedPaymentApp(
            appKey = "ovo",
            displayName = "OVO",
            shortLabel = "OVO",
            category = PaymentAppCategory.EWALLET,
            packageNames = setOf("ovo.id"),
            defaultWalletHint = "E-Wallet",
        ),
        SupportedPaymentApp(
            appKey = "shopeepay",
            displayName = "ShopeePay / Shopee",
            shortLabel = "ShopeePay",
            category = PaymentAppCategory.EWALLET,
            packageNames = setOf("com.shopeepay.id", "com.shopee.id"),
            defaultWalletHint = "E-Wallet",
        ),
        SupportedPaymentApp(
            appKey = "bca",
            displayName = "BCA mobile / myBCA",
            shortLabel = "BCA",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("com.bca", "com.bca.mybca.omni.android"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "mandiri",
            displayName = "Livin' by Mandiri",
            shortLabel = "Mandiri",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("id.bmri.livin"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "bri",
            displayName = "BRImo (BRI)",
            shortLabel = "BRImo",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("id.co.bri.brimo"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "bni",
            displayName = "wondr / BNI Mobile",
            shortLabel = "BNI",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("id.bni.wondr", "src.com.bni"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "bsi",
            displayName = "BYOND / BSI Mobile",
            shortLabel = "BSI",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("co.id.bankbsi.superapp", "com.bsm.activity2"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "jago",
            displayName = "Bank Jago",
            shortLabel = "Jago",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("com.jago.digitalBanking"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "seabank",
            displayName = "SeaBank",
            shortLabel = "SeaBank",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("id.co.bankbkemobile.digitalbank"),
            defaultWalletHint = "Bank",
        ),
        SupportedPaymentApp(
            appKey = "blu",
            displayName = "blu by BCA Digital",
            shortLabel = "blu",
            category = PaymentAppCategory.BANK,
            packageNames = setOf("com.bcadigital.blu"),
            defaultWalletHint = "Bank",
        ),
    )

    private val byKey: Map<String, SupportedPaymentApp> = apps.associateBy { it.appKey }

    private val byPackage: Map<String, SupportedPaymentApp> = buildMap {
        apps.forEach { app ->
            app.packageNames.forEach { pkg -> put(pkg, app) }
        }
    }

    fun findByKey(appKey: String): SupportedPaymentApp? = byKey[appKey]

    fun findByPackage(packageName: String): SupportedPaymentApp? = byPackage[packageName]
}

@Serializable
data class MonitoredAppConfig(
    val appKey: String,
    val enabled: Boolean = false,
    val mappedWalletId: Long? = null,
    val autoSave: Boolean = false,
)

@Immutable
data class NotificationCaptureSettings(
    val masterEnabled: Boolean = false,
    val disclosureAccepted: Boolean = false,
    val appConfigs: Map<String, MonitoredAppConfig> = emptyMap(),
) {
    val enabledAppsCount: Int
        get() = appConfigs.values.count { it.enabled }

    fun configFor(appKey: String): MonitoredAppConfig =
        appConfigs[appKey] ?: MonitoredAppConfig(appKey = appKey)

    fun resolveMonitoredPackage(packageName: String): Pair<SupportedPaymentApp, MonitoredAppConfig>? {
        if (!masterEnabled) return null
        val app = PaymentAppCatalog.findByPackage(packageName) ?: return null
        val config = configFor(app.appKey)
        if (!config.enabled) return null
        return app to config
    }
}

@Immutable
data class DetectedTransactionDraft(
    val id: Long,
    val fingerprint: String,
    val sourceAppKey: String,
    val sourceAppName: String,
    val sourcePackage: String,
    val amount: Long,
    val type: TransactionType,
    val merchantOrTitle: String,
    val suggestedNote: String,
    val suggestedCategoryId: Long?,
    val suggestedWalletId: Long?,
    val detectedAtMillis: Long,
    val epochDay: Long,
    val isSimulation: Boolean = false,
)

@Immutable
data class TransferPairCandidate(
    val outflowDraft: DetectedTransactionDraft,
    val inflowDraft: DetectedTransactionDraft,
    val amount: Long,
    val inflowAmount: Long = amount,
    val adminFee: Long = 0L,
    val fromWalletId: Long?,
    val toWalletId: Long?,
    val timeDiffMillis: Long,
)

data class ParsedPaymentNotification(
    val amount: Long,
    val type: TransactionType,
    val merchant: String,
    val suggestedNote: String,
    val categoryHintKey: String?,
)
