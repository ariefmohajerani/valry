package com.valry.app.ui.transaction

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import com.valry.app.domain.model.Wallet

@Composable
fun TransactionCategoryPickerSheet(
    categories: List<Category>,
    currentType: TransactionType,
    selectedCategoryId: Long?,
    onSelectCategory: (Category) -> Unit,
    onCreateCategory: (TransactionType, Rect?) -> Unit,
) {
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val isDark = valryColors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val createBtnBounds = remember { BoundsHolder() }
    val isIncome = currentType == TransactionType.INCOME
    val groupCategories = remember(categories, currentType) {
        categories.filter { it.type == currentType }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = tr("Pilih Kategori", "Choose Category"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = if (isIncome) valryColors.positive else valryColors.negative,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isIncome) {
                                tr("Kategori Pemasukan", "Income Categories")
                            } else {
                                tr("Kategori Pengeluaran", "Expense Categories")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isIncome) valryColors.positive else valryColors.negative,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .onGloballyPositioned { createBtnBounds.rect = it.boundsInRoot() }
                    .tactilePress(
                        withHaptic = true,
                        onClick = { onCreateCategory(currentType, createBtnBounds.rect) },
                    )
                    .semantics { role = Role.Button },
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tr("Baru", "New"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groupCategories.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { category ->
                        val isSelected = category.id == selectedCategoryId
                        val token = CategoryCatalog.colorFor(category.colorKey)
                        val accentColor = token.accent(isDark)
                        val containerColor = token.container(isDark)
                        val badgeShape = categoryExpressiveShape(category.iconKey)
                        val corner by animateDpAsState(
                            targetValue = if (isSelected) 22.dp else 16.dp,
                            animationSpec = MotionSpecs.ShapeMorphSpring,
                            label = "picker_cat_corner",
                        )
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) containerColor else MaterialTheme.colorScheme.surfaceContainer,
                            animationSpec = MotionSpecs.gentleSpring(),
                            label = "picker_cat_bg",
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .tactilePress(withHaptic = true, onClick = { onSelectCategory(category) })
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                },
                            shape = RoundedCornerShape(if (animationsEnabled) corner else 16.dp),
                            color = bg,
                            border = if (isSelected) {
                                BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f))
                            } else {
                                null
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(badgeShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.surfaceContainerLowest
                                            } else {
                                                containerColor
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = CategoryCatalog.iconFor(category.iconKey),
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Text(
                                    text = category.localizedName(lang),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionWalletPickerSheet(
    wallets: List<Wallet>,
    walletBalances: Map<Long, Long>,
    hideBalance: Boolean,
    selectedWalletId: Long?,
    onSelectWallet: (Long) -> Unit,
    expenseAmountForGuard: Long = 0L,
) {
    val lang = ValryThemeTokens.language
    val isDark = ValryThemeTokens.colors.isDark
    val numericType = ValryThemeTokens.numeric
    val stepDp = 62.dp
    val cardHeightDp = 114.dp
    val stackHeight = if (wallets.isEmpty()) {
        0.dp
    } else {
        stepDp * (wallets.size - 1) + cardHeightDp + 6.dp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tr("Sumber Dompet", "Source Wallet"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = tr(
                    "Ketuk kartu dompet untuk langsung pindah ke tengah",
                    "Tap a wallet card to bring it straight to center",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stackHeight),
            ) {
                wallets.forEachIndexed { index, wallet ->
                    val isSelected = wallet.id == selectedWalletId
                    val balance = walletBalances[wallet.id] ?: wallet.initialBalance
                    val isInsufficient = expenseAmountForGuard > 0L && expenseAmountForGuard > balance
                    val palette = com.valry.app.ui.wallet.resolveWalletCardSurface(wallet.colorKey, isDark)
                    val isLast = index == wallets.lastIndex

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeightDp)
                            .align(Alignment.TopCenter)
                            .offset(y = stepDp * index)
                            .tactilePress(pressedScale = 0.986f, withHaptic = true, onClick = { onSelectWallet(wallet.id) })
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = palette.background,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f) else palette.borderColor,
                        ),
                        shadowElevation = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            com.valry.app.ui.wallet.WalletBrandCardHeaderRow(
                                walletId = wallet.id,
                                walletName = wallet.localizedName(lang),
                                walletTypeLabel = com.valry.app.ui.wallet.resolveWalletTypeLabel(wallet.iconKey, lang),
                                iconKey = wallet.iconKey,
                                palette = palette,
                                badgeSize = 32.dp,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    com.valry.app.core.designsystem.component.PrivacyAnimatedText(
                                        visibleText = CurrencyFormatter.formatRupiah(balance),
                                        hiddenText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                        isHidden = hideBalance,
                                        style = numericType.labelMetric.copy(fontWeight = FontWeight.Bold),
                                        color = palette.content,
                                    )
                                    when {
                                        isSelected -> Surface(
                                            shape = RoundedCornerShape(100.dp),
                                            color = androidx.compose.ui.graphics.Color.White,
                                        ) {
                                            Text(
                                                text = tr("Dipilih", "Selected"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.background,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                        isInsufficient -> Surface(
                                            shape = RoundedCornerShape(100.dp),
                                            color = palette.insufficientPillBackground,
                                        ) {
                                            Text(
                                                text = tr("Saldo kurang", "Low balance"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.insufficientPillContent,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (isLast) {
                                Text(
                                    text = if (isSelected) {
                                        tr("Aktif di tengah tumpukan", "Active in center deck")
                                    } else {
                                        tr("Ketuk kartu untuk memakai dompet ini", "Tap card to use this wallet")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

