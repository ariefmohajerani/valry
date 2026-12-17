package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.AnimatedHeroAmount
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WalletScreen(
    viewModel: WalletViewModel,
    hideBalance: Boolean,
    onToggleHideBalance: (Boolean) -> Unit,
    onEditWallet: (Wallet, Rect?) -> Unit,
    onTransferClick: (Wallet?, Rect?) -> Unit,
    onViewWalletTransactions: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 148.dp
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val transferBounds = remember { BoundsHolder() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomNavReserve,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "wallet_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Dompet", "Wallets"),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tr(
                            "Kelola akun kas, rekening, dan e-wallet",
                            "Manage cash, bank accounts, and e-wallets",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state.walletSummaries.size >= 2) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onTransferClick(null, transferBounds.rect) },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { transferBounds.rect = it.boundsInRoot() },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Transfer", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item(key = "wallet_total_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("TOTAL SALDO", "TOTAL BALANCE"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )

                        IconButton(
                            onClick = { onToggleHideBalance(!hideBalance) },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hideBalance) {
                                    tr("Tampilkan saldo", "Show balance")
                                } else {
                                    tr("Sembunyikan saldo", "Hide balance")
                                },
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (hideBalance) {
                        Text(
                            text = "Rp •••••••",
                            style = numericType.displayHero,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        AnimatedHeroAmount(
                            amount = state.totalBalance,
                            formattedText = CurrencyFormatter.formatRupiah(state.totalBalance),
                            style = numericType.displayHero,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        if (state.isLoading) {
            item(key = "wallet_loading") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr("Memuat daftar dompet...", "Loading wallets..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = state.walletSummaries,
                key = { _, summary -> summary.wallet.id },
            ) { index, summary ->
                val wallet = summary.wallet
                val isExpanded = state.expandedWalletId == wallet.id
                val colorToken = CategoryCatalog.colorFor(wallet.colorKey)
                val rowBounds = remember { BoundsHolder() }
                val canDelete = state.walletSummaries.size > 1

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { rowBounds.rect = it.boundsInRoot() }
                        .animateItem(
                            placementSpec = MotionSpecs.PlacementSpring,
                        )
                        .tactilePress(pressedScale = 0.988f, withHaptic = true) {
                            viewModel.toggleExpanded(wallet.id)
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colorToken.container(valryColors.isDark)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = CategoryCatalog.iconFor(wallet.iconKey),
                                    contentDescription = null,
                                    tint = colorToken.accent(valryColors.isDark),
                                    modifier = Modifier.size(23.dp),
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wallet.localizedName(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (hideBalance) {
                                        "Rp •••••••"
                                    } else {
                                        CurrencyFormatter.formatRupiah(summary.currentBalance)
                                    },
                                    style = numericType.titleMetric.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) {
                                    tr("Tutup detail dompet", "Close wallet details")
                                } else {
                                    tr("Lihat detail dompet", "Show wallet details")
                                },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )

                            if (state.walletSummaries.size > 1) {
                                Spacer(modifier = Modifier.width(2.dp))
                                val localizedWalletName = wallet.localizedName(lang)
                                val moveUpDesc = tr(
                                    "Naikkan urutan $localizedWalletName",
                                    "Move $localizedWalletName up",
                                )
                                val moveDownDesc = tr(
                                    "Turunkan urutan $localizedWalletName",
                                    "Move $localizedWalletName down",
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .tactilePress(
                                                enabled = index > 0,
                                                withHaptic = true,
                                                onClick = { viewModel.moveWallet(index, -1) },
                                            )
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = moveUpDesc
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (index > 0) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                            },
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .tactilePress(
                                                enabled = index < state.walletSummaries.lastIndex,
                                                withHaptic = true,
                                                onClick = { viewModel.moveWallet(index, 1) },
                                            )
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = moveDownDesc
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = if (index < state.walletSummaries.lastIndex) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                            },
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = if (animationsEnabled) fadeIn() + expandVertically() else fadeIn(),
                            exit = if (animationsEnabled) fadeOut() + shrinkVertically() else fadeOut(),
                        ) {
                            WalletExpandedDetails(
                                summary = summary,
                                hideBalance = hideBalance,
                                canDelete = canDelete,
                                canTransfer = state.walletSummaries.size >= 2,
                                onEdit = { onEditWallet(wallet, rowBounds.rect) },
                                onTransfer = { onTransferClick(wallet, rowBounds.rect) },
                                onViewTransactions = { onViewWalletTransactions(wallet.id) },
                                onDelete = {
                                    viewModel.deleteOrArchiveWallet(
                                        wallet = wallet,
                                        onMessage = onShowMessage,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            if (state.archivedWallets.isNotEmpty()) {
                item(key = "archived_wallets_header") {
                    Text(
                        text = tr(
                            "Dompet Diarsipkan (${state.archivedWallets.size})",
                            "Archived Wallets (${state.archivedWallets.size})",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )
                }

                itemsIndexed(
                    items = state.archivedWallets,
                    key = { _, w -> "archived_${w.id}" },
                ) { index, archived ->
                    val shape = groupedItemShape(
                        index = index,
                        count = state.archivedWallets.size,
                        outerRadius = 22.dp,
                        innerRadius = 6.dp,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = archived.localizedName(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    viewModel.restoreWallet(archived, onShowMessage)
                                },
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("Pulihkan", "Restore"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletExpandedDetails(
    summary: WalletSummary,
    hideBalance: Boolean,
    canDelete: Boolean,
    canTransfer: Boolean,
    onEdit: () -> Unit,
    onTransfer: () -> Unit,
    onViewTransactions: () -> Unit,
    onDelete: () -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = tr("Saldo Awal", "Initial"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (hideBalance) "••••" else CurrencyFormatter.formatCompactRupiah(summary.wallet.initialBalance),
                        style = numericType.labelMetric,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("Masuk", "Income"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (hideBalance) "••••" else "+${CurrencyFormatter.formatCompactRupiah(summary.totalIncome)}",
                        style = numericType.labelMetric,
                        color = valryColors.positive,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = tr("Keluar", "Expense"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (hideBalance) "••••" else "-${CurrencyFormatter.formatCompactRupiah(summary.totalExpense)}",
                        style = numericType.labelMetric,
                        color = valryColors.negative,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Ubah", "Edit"), style = MaterialTheme.typography.labelMedium)
            }

            if (canTransfer) {
                FilledTonalButton(
                    onClick = onTransfer,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Transfer", style = MaterialTheme.typography.labelMedium)
                }
            }

            TextButton(
                onClick = onViewTransactions,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(tr("Riwayat", "History"), style = MaterialTheme.typography.labelMedium)
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = lang.pick(
                            "Hapus dompet ${summary.wallet.name}",
                            "Delete wallet ${summary.wallet.localizedName(lang)}",
                        ),
                        tint = valryColors.negative,
                    )
                }
            }
        }
    }
}
