package com.valry.app.domain.notifcapture

import com.valry.app.domain.model.TransactionType
import kotlin.math.abs

object TransferPairDetector {
    const val DEFAULT_TRANSFER_WINDOW_MS = 180_000L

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
                if (outflow.amount != inflow.amount) continue
                val diff = abs(outflow.detectedAtMillis - inflow.detectedAtMillis)
                if (diff > windowMillis) continue
                val differentApp = outflow.sourceAppKey != inflow.sourceAppKey
                val differentWallet = outflow.suggestedWalletId != null &&
                    inflow.suggestedWalletId != null &&
                    outflow.suggestedWalletId != inflow.suggestedWalletId
                if (!differentApp && !differentWallet) continue
                candidateEdges.add(
                    TransferPairCandidate(
                        outflowDraft = outflow,
                        inflowDraft = inflow,
                        amount = outflow.amount,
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
        for (edge in candidateEdges.sortedBy { it.timeDiffMillis }) {
            if (edge.outflowDraft.id in usedIds || edge.inflowDraft.id in usedIds) continue
            usedIds.add(edge.outflowDraft.id)
            usedIds.add(edge.inflowDraft.id)
            selected.add(edge)
        }
        return selected
    }
}
