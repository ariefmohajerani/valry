package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UnfoldLess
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.core.designsystem.component.AnimatedHeroAmount
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.PrivacyEyeToggleButton
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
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
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WalletScreen(
    viewModel: WalletViewModel,
    hideBalance: Boolean,
    onToggleHideBalance: (Boolean) -> Unit,
    onEditWallet: (Wallet, Rect?) -> Unit,
    onTransferClick: (Wallet?, Rect?) -> Unit,
    onDeleteWalletClick: (WalletSummary, Rect?) -> Unit,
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
    val lazyListState = rememberLazyListState()

    val expandedIndex = remember(state.walletSummaries, state.expandedWalletId) {
        state.walletSummaries.indexOfFirst { it.wallet.id == state.expandedWalletId }
    }

    LaunchedEffect(state.expandedWalletId) {
        if (state.expandedWalletId != null && expandedIndex >= 2) {
            delay(80)
            lazyListState.animateScrollToItem(index = 2)
        }
    }

    LazyColumn(
        state = lazyListState,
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            "${state.walletSummaries.size} dompet aktif",
                            "${state.walletSummaries.size} active accounts",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(
                        visible = state.expandedWalletId != null,
                        enter = if (animationsEnabled) fadeIn(MotionSpecs.gentleSpring()) + scaleIn(initialScale = 0.85f) else fadeIn(),
                        exit = if (animationsEnabled) fadeOut(MotionSpecs.gentleSpring()) + scaleOut(targetScale = 0.85f) else fadeOut(),
                    ) {
                        IconButton(
                            onClick = {
                                state.expandedWalletId?.let { viewModel.toggleExpanded(it) }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(16.dp),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UnfoldLess,
                                contentDescription = tr("Tumpuk semua kartu", "Collapse all cards"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (state.walletSummaries.size >= 2) {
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
                        .padding(horizontal = 20.dp, vertical = 18.dp),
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

                        PrivacyEyeToggleButton(
                            isHidden = hideBalance,
                            onToggle = { onToggleHideBalance(!hideBalance) },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            activeContainerColor = MaterialTheme.colorScheme.primary,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f),
                            ),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    AnimatedHeroAmount(
                        amount = state.totalBalance,
                        formattedText = CurrencyFormatter.formatRupiah(state.totalBalance),
                        style = numericType.displayHero,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        isHidden = hideBalance,
                    )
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
            item(key = "wallet_card_stack") {
                WalletVerticalCardStack(
                    summaries = state.walletSummaries,
                    totalBalance = state.totalBalance,
                    expandedWalletId = state.expandedWalletId,
                    hideBalance = hideBalance,
                    animationsEnabled = animationsEnabled,
                    onToggleExpand = viewModel::toggleExpanded,
                    onMoveWallet = viewModel::moveWallet,
                    onEditWallet = onEditWallet,
                    onTransferClick = onTransferClick,
                    onViewWalletTransactions = onViewWalletTransactions,
                    onDeleteWalletClick = onDeleteWalletClick,
                )
            }

            if (state.archivedWalletSummaries.isNotEmpty()) {
                item(key = "archived_wallets_header") {
                    Text(
                        text = tr(
                            "Dompet Diarsipkan (${state.archivedWalletSummaries.size})",
                            "Archived Wallets (${state.archivedWalletSummaries.size})",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )
                }

                itemsIndexed(
                    items = state.archivedWalletSummaries,
                    key = { _, summary -> "archived_${summary.wallet.id}" },
                ) { index, archivedSummary ->
                    val archived = archivedSummary.wallet
                    val colorToken = CategoryCatalog.colorFor(archived.colorKey)
                    val shape = groupedItemShape(
                        index = index,
                        count = state.archivedWalletSummaries.size,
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
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(walletExpressiveShape(archived.id, archived.name))
                                    .background(colorToken.container(valryColors.isDark)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = CategoryCatalog.iconFor(archived.iconKey),
                                    contentDescription = null,
                                    tint = colorToken.accent(valryColors.isDark),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = archived.localizedName(lang),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PrivacyAnimatedText(
                                    visibleText = CurrencyFormatter.formatRupiah(archivedSummary.currentBalance),
                                    hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                    isHidden = hideBalance,
                                    style = numericType.labelMetric,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = {
                                    viewModel.restoreWallet(archived, lang, onShowMessage)
                                },
                                modifier = Modifier.heightIn(min = 44.dp),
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
private fun WalletVerticalCardStack(
    summaries: List<WalletSummary>,
    totalBalance: Long,
    expandedWalletId: Long?,
    hideBalance: Boolean,
    animationsEnabled: Boolean,
    onToggleExpand: (Long) -> Unit,
    onMoveWallet: (Int, Int) -> Unit,
    onEditWallet: (Wallet, Rect?) -> Unit,
    onTransferClick: (Wallet?, Rect?) -> Unit,
    onViewWalletTransactions: (Long) -> Unit,
    onDeleteWalletClick: (WalletSummary, Rect?) -> Unit,
) {
    if (summaries.isEmpty()) return

    val density = LocalDensity.current
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric

    var movingWalletId by remember { mutableStateOf<Long?>(null) }
    var measuredDrawerHeightDp by remember { mutableFloatStateOf(166f) }

    LaunchedEffect(movingWalletId) {
        if (movingWalletId != null) {
            delay(380)
            movingWalletId = null
        }
    }

    val expandedIndex = summaries.indexOfFirst { it.wallet.id == expandedWalletId }
    val layout = WalletStackLayoutMath.computeVerticalStackLayout(
        count = summaries.size,
        expandedIndex = expandedIndex,
        drawerHeightDp = measuredDrawerHeightDp,
    )

    val heightSpring = remember(animationsEnabled) {
        if (animationsEnabled) spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.86f, stiffness = 390f) else snap()
    }
    val floatSpatialSpring = remember(animationsEnabled) {
        if (animationsEnabled) spring<Float>(dampingRatio = 0.86f, stiffness = 390f) else snap()
    }
    val floatEffectsSpring = remember(animationsEnabled) {
        if (animationsEnabled) spring<Float>(dampingRatio = 1f, stiffness = 520f) else snap()
    }

    val animatedTotalHeight by animateDpAsState(
        targetValue = layout.totalHeightDp.dp,
        animationSpec = heightSpring,
        label = "wallet_stack_total_height",
    )

    val canDelete = summaries.size > 1
    val canTransfer = summaries.size >= 2

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedTotalHeight),
    ) {
        summaries.forEachIndexed { index, summary ->
            val wallet = summary.wallet
            val slot = layout.slots[index]
            val palette = resolveWalletCardSurface(wallet.colorKey, isDark)
            val sharePct = if (totalBalance > 0L) {
                ((summary.currentBalance.toDouble() / totalBalance.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                0
            }

            key(wallet.id) {
                val cardBounds = remember { BoundsHolder() }
                val animatedY by animateFloatAsState(
                    targetValue = slot.yDp,
                    animationSpec = floatSpatialSpring,
                    label = "wallet_stack_y_${wallet.id}",
                )
                val animatedScale by animateFloatAsState(
                    targetValue = slot.scale,
                    animationSpec = floatSpatialSpring,
                    label = "wallet_stack_scale_${wallet.id}",
                )
                val expandProgress by animateFloatAsState(
                    targetValue = if (slot.isExpanded) 1f else 0f,
                    animationSpec = floatEffectsSpring,
                    label = "wallet_stack_expand_${wallet.id}",
                )
                val heroProgress by animateFloatAsState(
                    targetValue = if (slot.isExpanded || slot.isFrontCollapsed) 1f else 0f,
                    animationSpec = floatEffectsSpring,
                    label = "wallet_stack_hero_${wallet.id}",
                )
                val topShareAlpha by animateFloatAsState(
                    targetValue = if (slot.isFrontCollapsed) 1f else 0f,
                    animationSpec = floatEffectsSpring,
                    label = "wallet_stack_top_share_${wallet.id}",
                )
                val compactFooterAlpha by animateFloatAsState(
                    targetValue = if (slot.showCompactFooter) 1f else 0f,
                    animationSpec = floatEffectsSpring,
                    label = "wallet_stack_compact_${wallet.id}",
                )

                val peekBalanceAlpha = (1f - maxOf(heroProgress, expandProgress) * 2.4f).coerceIn(0f, 1f)
                val closePillAlpha = ((expandProgress - 0.36f) / 0.64f).coerceIn(0f, 1f)
                val heroHintAlpha = (heroProgress * (1f - expandProgress * 2.2f)).coerceIn(0f, 1f)
                val slotZ = if (movingWalletId == wallet.id) 40f else 10f + index * 2f

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(slotZ)
                        .graphicsLayer {
                            translationY = with(density) { animatedY.dp.toPx() }
                            scaleX = animatedScale
                            scaleY = animatedScale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        },
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .zIndex(2f)
                            .onGloballyPositioned { cardBounds.rect = it.boundsInRoot() }
                            .tactilePress(pressedScale = 0.986f, withHaptic = true) {
                                onToggleExpand(wallet.id)
                            },
                        shape = RoundedCornerShape(22.dp),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.borderColor),
                        shadowElevation = if (slot.isExpanded) 8.dp else 4.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            WalletBrandCardHeaderRow(
                                walletId = wallet.id,
                                walletName = wallet.localizedName(lang),
                                walletTypeLabel = if (expandProgress > 0.5f) {
                                    "${resolveWalletTypeLabel(wallet.iconKey, lang)} · $sharePct%"
                                } else {
                                    resolveWalletTypeLabel(wallet.iconKey, lang)
                                },
                                iconKey = wallet.iconKey,
                                palette = palette,
                                badgeSize = 34.dp,
                            ) {
                                Box(contentAlignment = Alignment.CenterEnd) {
                                    if (peekBalanceAlpha > 0.02f) {
                                        PrivacyAnimatedText(
                                            visibleText = CurrencyFormatter.formatRupiah(summary.currentBalance),
                                            hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                            isHidden = hideBalance,
                                            style = numericType.titleMetric.copy(fontWeight = FontWeight.Bold),
                                            color = palette.content,
                                            modifier = Modifier.graphicsLayer { alpha = peekBalanceAlpha },
                                        )
                                    }
                                    if (topShareAlpha > 0.02f) {
                                        Text(
                                            text = "$sharePct% ${tr("total", "total")}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.mutedContent,
                                            maxLines = 1,
                                            modifier = Modifier.graphicsLayer { alpha = topShareAlpha },
                                        )
                                    }
                                    if (closePillAlpha > 0.02f) {
                                        WalletBrandCardScrimPill(
                                            text = tr("Tutup", "Close"),
                                            palette = palette,
                                            modifier = Modifier.graphicsLayer {
                                                alpha = closePillAlpha
                                                val s = 0.90f + 0.10f * closePillAlpha
                                                scaleX = s
                                                scaleY = s
                                            },
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (heroProgress > 0.02f) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer { alpha = heroProgress },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            Column {
                                                Text(
                                                    text = tr("Saldo saat ini", "Current balance"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedContent,
                                                )
                                                PrivacyAnimatedText(
                                                    visibleText = CurrencyFormatter.formatRupiah(summary.currentBalance),
                                                    hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                                    isHidden = hideBalance,
                                                    style = numericType.titleMetric.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = palette.content,
                                                )
                                            }
                                            if (heroHintAlpha > 0.02f) {
                                                Text(
                                                    text = tr("Ketuk detail", "Tap for details"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.mutedContent,
                                                    modifier = Modifier.graphicsLayer { alpha = heroHintAlpha },
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(Color.White.copy(alpha = 0.22f)),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((sharePct / 100f).coerceIn(0.08f, 1f))
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(Color.White),
                                            )
                                        }
                                    }
                                }

                                if (compactFooterAlpha > 0.02f) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer { alpha = compactFooterAlpha },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "$sharePct% ${tr("dari total saldo", "of total balance")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.mutedContent,
                                            )
                                            Text(
                                                text = tr("Ketuk detail", "Tap for details"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.mutedContent,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(Color.White.copy(alpha = 0.22f)),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((sharePct / 100f).coerceIn(0.08f, 1f))
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(Color.White),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (expandProgress > 0.01f) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                                .graphicsLayer {
                                    alpha = expandProgress
                                    translationY = with(density) { ((1f - expandProgress) * -48f).dp.toPx() }
                                    val s = 0.96f + 0.04f * expandProgress
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                }
                                .onSizeChanged { size ->
                                    if (slot.isExpanded && size.height > 0) {
                                        val hDp = with(density) { size.height.toDp().value }
                                        if (kotlin.math.abs(hDp - measuredDrawerHeightDp) > 2f) {
                                            measuredDrawerHeightDp = hDp
                                        }
                                    }
                                },
                        ) {
                            WalletExpandedDetailsDrawer(
                                summary = summary,
                                index = index,
                                totalCount = summaries.size,
                                hideBalance = hideBalance,
                                canDelete = canDelete,
                                canTransfer = canTransfer,
                                onEdit = { onEditWallet(wallet, cardBounds.rect) },
                                onTransfer = { onTransferClick(wallet, cardBounds.rect) },
                                onViewTransactions = { onViewWalletTransactions(wallet.id) },
                                onMove = { delta ->
                                    movingWalletId = wallet.id
                                    onMoveWallet(index, delta)
                                },
                                onDelete = { bounds ->
                                    onDeleteWalletClick(summary, bounds ?: cardBounds.rect)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletExpandedDetailsDrawer(
    summary: WalletSummary,
    index: Int,
    totalCount: Int,
    hideBalance: Boolean,
    canDelete: Boolean,
    canTransfer: Boolean,
    onEdit: () -> Unit,
    onTransfer: () -> Unit,
    onViewTransactions: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: (Rect?) -> Unit,
) {
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val lang = ValryThemeTokens.language
    val deleteBounds = remember { BoundsHolder() }
    val localizedName = summary.wallet.localizedName(lang)
    val canMoveUp = index > 0
    val canMoveDown = index < totalCount - 1

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = tr("Saldo Awal", "Initial"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PrivacyAnimatedText(
                        visibleText = CurrencyFormatter.formatCompactRupiah(summary.wallet.initialBalance),
                        hiddenText = "\u2022\u2022\u2022\u2022",
                        isHidden = hideBalance,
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
                    PrivacyAnimatedText(
                        visibleText = "+${CurrencyFormatter.formatCompactRupiah(summary.totalIncome)}",
                        hiddenText = "\u2022\u2022\u2022\u2022",
                        isHidden = hideBalance,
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
                    PrivacyAnimatedText(
                        visibleText = "-${CurrencyFormatter.formatCompactRupiah(summary.totalExpense)}",
                        hiddenText = "\u2022\u2022\u2022\u2022",
                        isHidden = hideBalance,
                        style = numericType.labelMetric,
                        color = valryColors.negative,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("Ubah", "Edit"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (canTransfer) {
                    FilledTonalButton(
                        onClick = onTransfer,
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Transfer",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onViewTransactions,
                    modifier = Modifier
                        .weight(1.08f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("Riwayat", "History"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val moveUpDesc = tr("Naikkan urutan $localizedName", "Move $localizedName up")
                    val moveDownDesc = tr("Turunkan urutan $localizedName", "Move $localizedName down")
                    if (totalCount > 1) {
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .tactilePress(
                                    enabled = canMoveUp,
                                    withHaptic = true,
                                    onClick = { onMove(-1) },
                                )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = moveUpDesc
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (canMoveUp) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .tactilePress(
                                    enabled = canMoveDown,
                                    withHaptic = true,
                                    onClick = { onMove(1) },
                                )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = moveDownDesc
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (canMoveDown) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = tr("Posisi #${index + 1}", "Position #${index + 1}"),
                        style = numericType.labelMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }

                if (canDelete) {
                    TextButton(
                        onClick = { onDelete(deleteBounds.rect) },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { deleteBounds.rect = it.boundsInRoot() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = valryColors.negative,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr("Hapus", "Delete"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = valryColors.negative,
                        )
                    }
                }
            }
        }
    }
}
