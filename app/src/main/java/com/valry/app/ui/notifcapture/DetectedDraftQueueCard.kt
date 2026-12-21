package com.valry.app.ui.notifcapture

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.DateRangeHelper
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.notifcapture.DetectedTransactionDraft
import com.valry.app.domain.notifcapture.TransferPairCandidate

@Composable
fun DetectedDraftQueueCard(
    pendingDrafts: List<DetectedTransactionDraft>,
    transferPairs: List<TransferPairCandidate>,
    wallets: List<Wallet>,
    hideAmounts: Boolean,
    onApproveDraft: (DetectedTransactionDraft) -> Unit,
    onEditDraft: (DetectedTransactionDraft) -> Unit,
    onDismissDraft: (Long) -> Unit,
    onDismissAll: () -> Unit,
    onMergeTransferPair: (TransferPairCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pendingDrafts.isEmpty()) return

    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    var showAll by remember(pendingDrafts.size) { mutableStateOf(false) }

    val visibleDrafts = remember(pendingDrafts, showAll) {
        if (showAll) pendingDrafts else pendingDrafts.take(3)
    }
    val walletById = remember(wallets) { wallets.associateBy { it.id } }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(MotionSpecs.gentleSpring()),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            "Draft Terdeteksi (${pendingDrafts.size})",
                            "Detected Drafts (${pendingDrafts.size})",
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tr(
                            "Periksa sebelum masuk ke catatan utama",
                            "Review before saving to your main ledger",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pendingDrafts.size > 1) {
                    TextButton(
                        onClick = onDismissAll,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text(
                            text = tr("Abaikan", "Clear"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            transferPairs.forEach { pair ->
                val amountText = if (hideAmounts) "Rp ••••••" else CurrencyFormatter.formatRupiah(pair.amount)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = tr(
                                    "Mungkin Transfer: ${pair.outflowDraft.sourceAppName} ke ${pair.inflowDraft.sourceAppName}",
                                    "Possible Transfer: ${pair.outflowDraft.sourceAppName} to ${pair.inflowDraft.sourceAppName}",
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = amountText,
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = if (pair.adminFee > 0L) {
                                if (hideAmounts) {
                                    tr(
                                        "Nominal keluar dan masuk berbeda karena biaya admin. Gabungkan agar saldo kedua dompet akurat.",
                                        "Outflow and inflow differ due to an admin fee. Merge to keep both wallet balances accurate.",
                                    )
                                } else {
                                    val outText = CurrencyFormatter.formatRupiah(pair.amount)
                                    val inText = CurrencyFormatter.formatRupiah(pair.inflowAmount)
                                    val feeText = CurrencyFormatter.formatRupiah(pair.adminFee)
                                    tr(
                                        "Keluar $outText, masuk $inText (admin $feeText). Gabungkan agar saldo kedua dompet akurat.",
                                        "Outflow $outText, inflow $inText ($feeText fee). Merge to keep both wallet balances accurate.",
                                    )
                                }
                            } else {
                                tr(
                                    "Dua notifikasi nominal sama berdekatan terdeteksi. Gabungkan agar tidak tercatat dobel.",
                                    "Two matching notifications arrived close together. Merge to avoid double-counting.",
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Button(
                            onClick = { onMergeTransferPair(pair) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Gabung Jadi Transfer", "Merge as Transfer"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                visibleDrafts.forEachIndexed { idx, draft ->
                    val isIncome = draft.type == TransactionType.INCOME
                    val badgeContainer = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer
                    val badgeTint = if (isIncome) valryColors.positive else valryColors.negative
                    val walletName = draft.suggestedWalletId?.let { walletById[it]?.name }
                    val amountText = if (hideAmounts) {
                        "Rp ••••••"
                    } else {
                        CurrencyFormatter.formatRupiah(
                            amount = draft.amount,
                            type = draft.type,
                            includePlusForIncome = true,
                        )
                    }

                    Surface(
                        shape = groupedItemShape(idx, visibleDrafts.size, outerRadius = 18.dp, innerRadius = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(badgeContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                                        contentDescription = null,
                                        tint = badgeTint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.merchantOrTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val formattedTime = remember(draft.detectedAtMillis, lang) {
                                        DateRangeHelper.formatDraftTimestamp(
                                            detectedAtMillis = draft.detectedAtMillis,
                                            language = lang,
                                        )
                                    }
                                    val simLabel = tr("Simulasi", "Simulation")
                                    val sourceSubtitle = buildString {
                                        append(draft.sourceAppName)
                                        if (!walletName.isNullOrBlank() &&
                                            !walletName.equals(draft.sourceAppName, ignoreCase = true)
                                        ) {
                                            append(" · ")
                                            append(walletName)
                                        }
                                        append(" · ")
                                        append(formattedTime)
                                        if (draft.isSimulation) {
                                            append(" · ")
                                            append(simLabel)
                                        }
                                    }
                                    Text(
                                        text = sourceSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = amountText,
                                    style = numericType.titleMetric,
                                    color = badgeTint,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = { onApproveDraft(draft) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("Simpan", "Save"),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onEditDraft(draft) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("Edit", "Edit"),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                                TextButton(
                                    onClick = { onDismissDraft(draft.id) },
                                    modifier = Modifier.heightIn(min = 40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr("Abaikan draft", "Dismiss draft"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pendingDrafts.size > 3) {
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 40.dp),
                ) {
                    Text(
                        text = if (showAll) {
                            tr("Ringkas", "Show less")
                        } else {
                            tr(
                                "Lihat ${pendingDrafts.size - 3} draft lainnya",
                                "Show ${pendingDrafts.size - 3} more drafts",
                            )
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
