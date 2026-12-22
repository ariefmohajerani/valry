package com.valry.app.domain.wallet

import androidx.compose.runtime.Immutable
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Wallet
import kotlinx.serialization.Serializable

@Serializable
enum class TransferFeeMode {
    ADD_TO_OUTFLOW,
    DEDUCT_FROM_INFLOW,
}

@Serializable
data class SavedTransferFeePreference(
    val fee: Long,
    val mode: TransferFeeMode,
)

@Immutable
data class TransferFeeSuggestion(
    val fee: Long,
    val mode: TransferFeeMode,
    val isRemembered: Boolean,
    val isAutoDetected: Boolean,
)

@Immutable
data class TransferBreakdown(
    val transferAmount: Long,
    val adminFee: Long,
    val mode: TransferFeeMode,
    val outflowAmount: Long,
    val inflowAmount: Long,
) {
    val isValid: Boolean
        get() = transferAmount > 0L && adminFee >= 0L && outflowAmount > 0L && inflowAmount > 0L
}

enum class WalletProviderKind {
    CASH,
    GOPAY,
    SHOPEEPAY,
    DANA,
    OVO,
    LINKAJA,
    BCA,
    MANDIRI,
    BRI,
    BNI,
    BSI,
    CIMB,
    PERMATA,
    DANAMON,
    JAGO,
    SEABANK,
    BLU,
    DIGITAL_BANK_OTHER,
    GENERIC_BANK,
    GENERIC_EWALLET,
    UNKNOWN,
}

object TransferAdminFeeResolver {
    const val MAX_ADMIN_FEE: Long = 99_999_999L

    val QUICK_FEE_PRESETS: List<Long> = listOf(0L, 500L, 1_000L, 2_500L, 6_500L)

    private val BCA_WORD_REGEX = Regex("""\bbca\b""")
    private val DANA_WORD_REGEX = Regex("""\bdana\b""")
    private val OVO_WORD_REGEX = Regex("""\bovo\b""")
    private val BRI_WORD_REGEX = Regex("""\bbri\b""")
    private val BNI_WORD_REGEX = Regex("""\bbni\b""")
    private val BSI_WORD_REGEX = Regex("""\bbsi\b""")

    private val TRADITIONAL_BANKS = setOf(
        WalletProviderKind.BCA,
        WalletProviderKind.MANDIRI,
        WalletProviderKind.BRI,
        WalletProviderKind.BNI,
        WalletProviderKind.BSI,
        WalletProviderKind.CIMB,
        WalletProviderKind.PERMATA,
        WalletProviderKind.DANAMON,
        WalletProviderKind.GENERIC_BANK,
    )

    private val DIGITAL_BANKS = setOf(
        WalletProviderKind.JAGO,
        WalletProviderKind.SEABANK,
        WalletProviderKind.BLU,
        WalletProviderKind.DIGITAL_BANK_OTHER,
    )

    private val EWALLETS = setOf(
        WalletProviderKind.GOPAY,
        WalletProviderKind.SHOPEEPAY,
        WalletProviderKind.DANA,
        WalletProviderKind.OVO,
        WalletProviderKind.LINKAJA,
        WalletProviderKind.GENERIC_EWALLET,
    )

    fun pairKey(fromWalletId: Long, toWalletId: Long): String = "${fromWalletId}->${toWalletId}"

    fun resolveProvider(wallet: Wallet): WalletProviderKind {
        when (wallet.colorKey.lowercase().trim()) {
            "gopay" -> return WalletProviderKind.GOPAY
            "dana" -> return WalletProviderKind.DANA
            "ovo" -> return WalletProviderKind.OVO
            "shopeepay" -> return WalletProviderKind.SHOPEEPAY
            "bca" -> return WalletProviderKind.BCA
            "mandiri" -> return WalletProviderKind.MANDIRI
            "bri" -> return WalletProviderKind.BRI
            "bni" -> return WalletProviderKind.BNI
            "bsi" -> return WalletProviderKind.BSI
            "jago" -> return WalletProviderKind.JAGO
            "seabank" -> return WalletProviderKind.SEABANK
            "blu" -> return WalletProviderKind.BLU
        }

        val name = wallet.name.lowercase().trim()
        when {
            name.contains("bca digital") || Regex("""\bblu\b""").containsMatchIn(name) ->
                return WalletProviderKind.BLU
            BCA_WORD_REGEX.containsMatchIn(name) || name.contains("mybca") || name.contains("mbca") ->
                return WalletProviderKind.BCA
            name.contains("tunai") || name.contains("cash") || name.contains("uang tunai") || name == "kas" ->
                return WalletProviderKind.CASH
            name.contains("gopay") || name.contains("go-pay") || name.contains("go pay") || name.contains("gojek") ->
                return WalletProviderKind.GOPAY
            name.contains("shopeepay") || name.contains("shopee pay") || name.contains("spay") || name.contains("shopee") ->
                return WalletProviderKind.SHOPEEPAY
            DANA_WORD_REGEX.containsMatchIn(name) ->
                return WalletProviderKind.DANA
            OVO_WORD_REGEX.containsMatchIn(name) ->
                return WalletProviderKind.OVO
            name.contains("linkaja") || name.contains("link aja") ->
                return WalletProviderKind.LINKAJA
            name.contains("mandiri") || name.contains("livin") ->
                return WalletProviderKind.MANDIRI
            BRI_WORD_REGEX.containsMatchIn(name) || name.contains("brimo") ->
                return WalletProviderKind.BRI
            BNI_WORD_REGEX.containsMatchIn(name) || name.contains("wondr") ->
                return WalletProviderKind.BNI
            BSI_WORD_REGEX.containsMatchIn(name) || name.contains("byond") ->
                return WalletProviderKind.BSI
            name.contains("cimb") || name.contains("octo") ->
                return WalletProviderKind.CIMB
            name.contains("permata") ->
                return WalletProviderKind.PERMATA
            name.contains("danamon") ->
                return WalletProviderKind.DANAMON
            name.contains("jago") ->
                return WalletProviderKind.JAGO
            name.contains("seabank") || name.contains("sea bank") ->
                return WalletProviderKind.SEABANK
            name.contains("neobank") ||
                name.contains("neo bank") ||
                name.contains("bnc") ||
                name.contains("allo") ||
                name.contains("superbank") ||
                name.contains("krom") ||
                name.contains("line bank") ->
                return WalletProviderKind.DIGITAL_BANK_OTHER
        }

        return when (wallet.iconKey.lowercase().trim()) {
            "bank" -> WalletProviderKind.GENERIC_BANK
            "ewallet" -> WalletProviderKind.GENERIC_EWALLET
            else -> WalletProviderKind.UNKNOWN
        }
    }

    fun suggestBuiltIn(fromWallet: Wallet, toWallet: Wallet): TransferFeeSuggestion {
        val from = resolveProvider(fromWallet)
        val to = resolveProvider(toWallet)

        val fromTraditional = from in TRADITIONAL_BANKS
        val fromDigital = from in DIGITAL_BANKS
        val fromEwallet = from in EWALLETS
        val toBank = to in TRADITIONAL_BANKS || to in DIGITAL_BANKS
        val toEwallet = to in EWALLETS

        return when {
            from == to -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = false,
            )
            from == WalletProviderKind.CASH || to == WalletProviderKind.CASH -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            from == WalletProviderKind.SEABANK && to == WalletProviderKind.SHOPEEPAY -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            fromDigital -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = toBank || toEwallet,
            )
            fromTraditional && to == WalletProviderKind.SHOPEEPAY -> TransferFeeSuggestion(
                fee = 500L,
                mode = TransferFeeMode.DEDUCT_FROM_INFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            fromTraditional && to == WalletProviderKind.DANA -> TransferFeeSuggestion(
                fee = 500L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            fromTraditional && (
                to == WalletProviderKind.GOPAY ||
                    to == WalletProviderKind.OVO ||
                    to == WalletProviderKind.LINKAJA ||
                    to == WalletProviderKind.GENERIC_EWALLET
                ) -> TransferFeeSuggestion(
                fee = 1_000L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            fromTraditional && toBank -> TransferFeeSuggestion(
                fee = 2_500L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            from == WalletProviderKind.SHOPEEPAY && to == WalletProviderKind.SEABANK -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            fromEwallet && (toBank || toEwallet) -> TransferFeeSuggestion(
                fee = 2_500L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = true,
            )
            else -> TransferFeeSuggestion(
                fee = 0L,
                mode = TransferFeeMode.ADD_TO_OUTFLOW,
                isRemembered = false,
                isAutoDetected = false,
            )
        }
    }

    fun suggest(
        fromWallet: Wallet,
        toWallet: Wallet,
        remembered: Map<String, SavedTransferFeePreference>,
    ): TransferFeeSuggestion {
        val pref = remembered[pairKey(fromWallet.id, toWallet.id)]
        if (pref != null) {
            return TransferFeeSuggestion(
                fee = pref.fee.coerceIn(0L, MAX_ADMIN_FEE),
                mode = pref.mode,
                isRemembered = true,
                isAutoDetected = false,
            )
        }
        return suggestBuiltIn(fromWallet, toWallet)
    }

    fun calculateBreakdown(
        transferAmount: Long,
        adminFee: Long,
        mode: TransferFeeMode,
    ): TransferBreakdown {
        val cleanAmount = transferAmount.coerceAtLeast(0L)
        val cleanFee = adminFee.coerceIn(0L, MAX_ADMIN_FEE)
        return when (mode) {
            TransferFeeMode.ADD_TO_OUTFLOW -> TransferBreakdown(
                transferAmount = cleanAmount,
                adminFee = cleanFee,
                mode = mode,
                outflowAmount = cleanAmount + cleanFee,
                inflowAmount = cleanAmount,
            )
            TransferFeeMode.DEDUCT_FROM_INFLOW -> TransferBreakdown(
                transferAmount = cleanAmount,
                adminFee = cleanFee,
                mode = mode,
                outflowAmount = cleanAmount,
                inflowAmount = (cleanAmount - cleanFee).coerceAtLeast(0L),
            )
        }
    }

    fun formatTransferNote(rawNote: String, adminFee: Long): String {
        val trimmed = rawNote.trim()
        if (adminFee <= 0L) return trimmed
        val formattedFee = CurrencyFormatter.formatRupiah(adminFee)
        return when {
            trimmed.isEmpty() -> "Admin $formattedFee"
            trimmed.contains("admin", ignoreCase = true) -> trimmed
            else -> "$trimmed (admin $formattedFee)"
        }
    }
}
