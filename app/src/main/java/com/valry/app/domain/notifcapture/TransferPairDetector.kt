package com.valry.app.domain.notifcapture

import com.valry.app.domain.model.TransactionType
import kotlin.math.abs

object TransferPairDetector {
    const val DEFAULT_TRANSFER_WINDOW_MS = 180_000L
    const val MAX_TRANSFER_ADMIN_FEE = 6_500L
    const val MIN_FEE_PAIR_INFLOW_AMOUNT = 5_000L

    private val COMMON_ADMIN_FEES = setOf(500L, 1_000L, 1_500L, 2_000L, 2_500L, 3_000L, 6_500L)
    private val TRANSFER_OR_TOPUP_HINTS = listOf(
        "top up",
        "top-up",
        "topup",
        "isi saldo",
        "pengisian saldo",
        "transfer",
    )

    internal fun computeAdminFeeIfCompatible(
        outflow: DetectedTransactionDraft,
        inflow: DetectedTransactionDraft,
        windowMillis: Long = DEFAULT_TRANSFER_WINDOW_MS,
    ): Long? {
        if (outflow.type != TransactionType.EXPENSE || inflow.type != TransactionType.INCOME) {
            return null
        }
        val diff = abs(outflow.detectedAtMillis - inflow.detectedAtMillis)
        if (diff > windowMillis) return null

        val differentApp = outflow.sourceAppKey != inflow.sourceAppKey
        val differentWallet = outflow.suggestedWalletId != null &&
            inflow.suggestedWalletId != null &&
            outflow.suggestedWalletId != inflow.suggestedWalletId
        if (!differentApp && !differentWallet) return null

        if (outflow.amount == inflow.amount) return 0L

        val fee = outflow.amount - inflow.amount
        if (fee !in 1L..MAX_TRANSFER_ADMIN_FEE || inflow.amount < MIN_FEE_PAIR_INFLOW_AMOUNT) {
            return null
        }

        val inflowIsEwallet = PaymentAppCatalog.findByKey(inflow.sourceAppKey)?.category == PaymentAppCategory.EWALLET
        val hasTransferOrTopUpHint = listOf(
            outflow.merchantOrTitle,
            outflow.suggestedNote,
            inflow.merchantOrTitle,
            inflow.suggestedNote,
        ).any { text ->
            val lower = text.lowercase()
            TRANSFER_OR_TOPUP_HINTS.any { hint -> lower.contains(hint) }
        }

        return if (hasTransferOrTopUpHint && (inflowIsEwallet || fee in COMMON_ADMIN_FEES)) {
            fee
        } else {
            null
        }
    }

    fun isCompatiblePair(
        first: DetectedTransactionDraft,
        second: DetectedTransactionDraft,
        windowMillis: Long = DEFAULT_TRANSFER_WINDOW_MS,
    ): Boolean = computeAdminFeeIfCompatible(first, second, windowMillis) != null ||
        computeAdminFeeIfCompatible(second, first, windowMillis) != null

    fun detectTransferPairs(
        pendingDrafts: List<DetectedTransactionDraft>,
        windowMillis: Long = DEFAULT_TRANSFER_WINDOW_MS,
    ): List<TransferPairCandidate> {
        if (pendingDrafts.size < 2) return emptyList()

        val outflows = pendingDrafts.filter { it.type == TransactionType.EXPENSE }
        val inflows = pendingDrafts.filter { it.type == TransactionType.INCOME }
        if (outflows.isEmpty() || inflows.isEmpty()) return emptyList()

        val candidateEdges = mutableListOf<TransferPairCandidate>()
        for (outflow in outflows) {
            for (inflow in inflows) {
                val fee = computeAdminFeeIfCompatible(outflow, inflow, windowMillis) ?: continue
                val diff = abs(outflow.detectedAtMillis - inflow.detectedAtMillis)
                candidateEdges.add(
                    TransferPairCandidate(
                        outflowDraft = outflow,
                        inflowDraft = inflow,
                        amount = outflow.amount,
                        inflowAmount = inflow.amount,
                        adminFee = fee,
                        fromWalletId = outflow.suggestedWalletId,
                        toWalletId = inflow.suggestedWalletId,
                        timeDiffMillis = diff,
                    ),
                )
            }
        }

        if (candidateEdges.isEmpty()) return emptyList()

        val usedIds = HashSet<Long>()
        val selected = mutableListOf<TransferPairCandidate>()
        val sortedEdges = candidateEdges.sortedWith(
            compareBy<TransferPairCandidate>(
                { it.adminFee > 0L },
                { it.timeDiffMillis },
                { it.adminFee },
            ),
        )
        for (edge in sortedEdges) {
            if (edge.outflowDraft.id in usedIds || edge.inflowDraft.id in usedIds) continue
            usedIds.add(edge.outflowDraft.id)
            usedIds.add(edge.inflowDraft.id)
            selected.add(edge)
        }
        return selected
    }
}
