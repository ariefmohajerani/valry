package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.component.InsufficientBalanceBanner
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import com.valry.app.domain.wallet.WalletCloseDecision
import java.time.LocalDate

enum class WalletCloseMode {
    TRANSFER_FIRST,
    ARCHIVE_DIRECT,
}

@Composable
fun WalletDeleteSheet(
    targetSummary: WalletSummary,
    activeSummaries: List<WalletSummary>,
    hideBalance: Boolean,
    onTransferAndArchive: (toWallet: Wallet, amount: Long, note: String, epochDay: Long) -> Unit,
    onArchiveOrDeleteDirect: (forceArchive: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val plan = remember(targetSummary, activeSummaries) {
        WalletBalanceValidator.buildClosePlan(
            targetSummary = targetSummary,
            allActiveSummaries = activeSummaries,
        )
    }

    val walletName = targetSummary.wallet.localizedName(lang)
    val walletColorToken = CategoryCatalog.colorFor(targetSummary.wallet.colorKey)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = tr("Tutup atau Hapus Dompet", "Close or Remove Wallet"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(walletExpressiveShape(targetSummary.wallet.id, targetSummary.wallet.name))
                        .background(walletColorToken.container(valryColors.isDark)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CategoryCatalog.iconFor(targetSummary.wallet.iconKey),
                        contentDescription = null,
                        tint = walletColorToken.accent(valryColors.isDark),
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = walletName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tr(
                            "${targetSummary.transactionCount} transaksi tercatat",
                            "${targetSummary.transactionCount} recorded transactions",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                PrivacyAnimatedText(
                    visibleText = CurrencyFormatter.formatRupiah(targetSummary.currentBalance),
                    hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                    isHidden = hideBalance,
                    style = numericType.titleMetric.copy(fontWeight = FontWeight.Bold),
                    color = if (targetSummary.currentBalance < 0L) {
                        valryColors.negative
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }

        if (plan.decision == WalletCloseDecision.OFFER_TRANSFER_OR_ARCHIVE) {
            Text(
                text = tr(
                    "Dompet ini masih memiliki saldo aktif. Pilih apakah ingin memindahkan saldo ke dompet lain terlebih dahulu atau langsung mengarsipkannya.",
                    "This wallet still holds an active balance. Choose whether to transfer the funds to another wallet first or archive it as-is.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            var closeMode by remember(targetSummary.wallet.id) {
                mutableStateOf(WalletCloseMode.TRANSFER_FIRST)
            }

            ExpressiveSegmentedControl(
                items = WalletCloseMode.entries,
                selectedItem = closeMode,
                onItemSelected = { closeMode = it },
                label = { mode ->
                    when (mode) {
                        WalletCloseMode.TRANSFER_FIRST -> lang.pick("Pindahkan Saldo", "Transfer Balance")
                        WalletCloseMode.ARCHIVE_DIRECT -> lang.pick("Arsipkan Saja", "Archive Only")
                    }
                },
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
                horizontalPaddingDp = 4,
            )

            AnimatedContent(
                targetState = closeMode,
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(MotionSpecs.TabEffectsSpring) +
                            slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { fullWidth -> dir * fullWidth / 5 })
                            .togetherWith(
                                fadeOut(MotionSpecs.TabEffectsSpring) +
                                    slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { fullWidth -> -dir * fullWidth / 6 },
                            )
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "wallet_close_mode_transition",
            ) { mode ->
                when (mode) {
                    WalletCloseMode.TRANSFER_FIRST -> {
                        val defaultToId = plan.defaultDestinationWalletId
                            ?: plan.destinationWallets.first().wallet.id
                        var selectedToId by remember(plan) { mutableLongStateOf(defaultToId) }
                        var useCustomAmount by remember(targetSummary.wallet.id) { mutableStateOf(false) }
                        var customAmount by remember(plan.transferableBalance) {
                            mutableLongStateOf(plan.transferableBalance)
                        }

                        val effectiveAmount = if (useCustomAmount && !hideBalance) {
                            customAmount
                        } else {
                            plan.transferableBalance
                        }
                        val selectedDest = plan.destinationWallets.firstOrNull { it.wallet.id == selectedToId }
                            ?: plan.destinationWallets.first()
                        val balanceCheck = WalletBalanceValidator.validateTransfer(
                            fromWalletSummary = targetSummary,
                            toWalletId = selectedDest.wallet.id,
                            amount = effectiveAmount,
                        )
                        val canConfirmTransfer = effectiveAmount > 0L &&
                            selectedDest.wallet.id != targetSummary.wallet.id &&
                            balanceCheck is WalletBalanceCheck.Valid

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr("Pilih Dompet Tujuan", "Select Destination Wallet"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!hideBalance) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .tactilePress(withHaptic = true) {
                                                val nextCustom = !useCustomAmount
                                                useCustomAmount = nextCustom
                                                if (!nextCustom) {
                                                    customAmount = plan.transferableBalance
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (useCustomAmount) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = if (useCustomAmount) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                            Text(
                                                text = if (useCustomAmount) {
                                                    tr("Semua Saldo", "Full Balance")
                                                } else {
                                                    tr("Ubah Nominal", "Custom Amount")
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (useCustomAmount) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                plan.destinationWallets.forEachIndexed { index, dest ->
                                    val isSelected = dest.wallet.id == selectedDest.wallet.id
                                    val destColor = CategoryCatalog.colorFor(dest.wallet.colorKey)
                                    val shape = groupedItemShape(
                                        index = index,
                                        count = plan.destinationWallets.size,
                                        outerRadius = 22.dp,
                                        innerRadius = 6.dp,
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 60.dp)
                                            .tactilePress(withHaptic = true) {
                                                selectedToId = dest.wallet.id
                                            }
                                            .semantics {
                                                role = Role.RadioButton
                                                selected = isSelected
                                            },
                                        shape = shape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = if (isSelected) {
                                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                        } else {
                                            null
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(walletExpressiveShape(dest.wallet.id, dest.wallet.name))
                                                    .background(destColor.container(valryColors.isDark)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = CategoryCatalog.iconFor(dest.wallet.iconKey),
                                                    contentDescription = null,
                                                    tint = destColor.accent(valryColors.isDark),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dest.wallet.localizedName(lang),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                PrivacyAnimatedText(
                                                    visibleText = tr(
                                                        "Saldo saat ini: ${CurrencyFormatter.formatRupiah(dest.currentBalance)}",
                                                        "Current balance: ${CurrencyFormatter.formatRupiah(dest.currentBalance)}",
                                                    ),
                                                    hiddenText = tr(
                                                        "Saldo saat ini: Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                                        "Current balance: Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                                    ),
                                                    isHidden = hideBalance,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (isSelected && effectiveAmount > 0L) {
                                                    val projectedBalance = dest.currentBalance + effectiveAmount
                                                    Text(
                                                        text = if (hideBalance) {
                                                            tr(
                                                                "Setelah transfer: Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                                                "After transfer: Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                                            )
                                                        } else {
                                                            tr(
                                                                "Setelah transfer: ${CurrencyFormatter.formatRupiah(projectedBalance)}",
                                                                "After transfer: ${CurrencyFormatter.formatRupiah(projectedBalance)}",
                                                            )
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontFeatureSettings = "tnum",
                                                        ),
                                                        color = valryColors.positive,
                                                    )
                                                }
                                            }

                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = useCustomAmount && !hideBalance,
                                enter = if (animationsEnabled) fadeIn() + expandVertically() else fadeIn(),
                                exit = if (animationsEnabled) fadeOut() + shrinkVertically() else fadeOut(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NativeAmountInputCard(
                                        amount = customAmount,
                                        onAmountChange = { customAmount = it },
                                        label = tr("Nominal Dipindahkan", "Amount to Transfer"),
                                        amountColor = when {
                                            balanceCheck is WalletBalanceCheck.InsufficientBalance ->
                                                MaterialTheme.colorScheme.error
                                            customAmount > 0L -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        autoFocusOnAppear = true,
                                        showQuickIncrements = false,
                                    )

                                    InsufficientBalanceBanner(check = balanceCheck)

                                    if (customAmount in 1L until plan.transferableBalance) {
                                        val remaining = plan.transferableBalance - customAmount
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                        ) {
                                            Text(
                                                text = tr(
                                                    "Sisa saldo ${CurrencyFormatter.formatRupiah(remaining)} tetap tersimpan aman bersama dompet \"$walletName\" di arsip sampai dipulihkan.",
                                                    "The remaining ${CurrencyFormatter.formatRupiah(remaining)} stays archived safely with \"$walletName\" until restored.",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCancel,
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = tr("Batal", "Cancel"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (canConfirmTransfer) {
                                            onTransferAndArchive(
                                                selectedDest.wallet,
                                                effectiveAmount,
                                                lang.pick("Penutupan dompet", "Wallet closure"),
                                                LocalDate.now().toEpochDay(),
                                            )
                                        }
                                    },
                                    enabled = canConfirmTransfer,
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Transfer & Arsipkan", "Transfer & Archive"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    WalletCloseMode.ARCHIVE_DIRECT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = tr(
                                            "Dompet \"$walletName\" beserta seluruh saldonya akan dipindahkan ke bagian Dompet Diarsipkan tanpa transfer dana. Dompet arsip tidak masuk ke Total Saldo aktif, dan bisa dipulihkan kapan saja lewat tombol Pulihkan.",
                                            "\"$walletName\" and its balance will move straight to Archived Wallets without transferring funds. Archived wallets are excluded from active Total Balance and can be restored anytime.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCancel,
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = tr("Batal", "Cancel"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Button(
                                    onClick = { onArchiveOrDeleteDirect(true) },
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Arsipkan Dompet", "Archive Wallet"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val isDirectDelete = plan.decision == WalletCloseDecision.DELETE_EMPTY_UNUSED
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isDirectDelete) Icons.Rounded.Info else Icons.Rounded.Archive,
                        contentDescription = null,
                        tint = if (isDirectDelete) valryColors.negative else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isDirectDelete) {
                            tr(
                                "Dompet \"$walletName\" belum memiliki transaksi dan bersaldo Rp 0 sehingga akan dihapus permanen.",
                                "\"$walletName\" has no recorded transactions and a Rp 0 balance, so it will be removed permanently.",
                            )
                        } else {
                            tr(
                                "Dompet \"$walletName\" memiliki riwayat atau saldo awal yang perlu dijaga, sehingga akan dipindahkan ke Dompet Diarsipkan dan bisa dipulihkan kapan saja.",
                                "\"$walletName\" holds ledger history or opening balance records, so it will move to Archived Wallets and can be restored anytime.",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(0.85f)
                        .height(52.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = tr("Batal", "Cancel"),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = { onArchiveOrDeleteDirect(!isDirectDelete) },
                    modifier = Modifier
                        .weight(1.45f)
                        .height(52.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDirectDelete) {
                            valryColors.negative
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isDirectDelete) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                    ),
                ) {
                    Icon(
                        imageVector = if (isDirectDelete) Icons.Rounded.DeleteOutline else Icons.Rounded.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDirectDelete) {
                            tr("Hapus Dompet", "Delete Wallet")
                        } else {
                            tr("Arsipkan Dompet", "Archive Wallet")
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
