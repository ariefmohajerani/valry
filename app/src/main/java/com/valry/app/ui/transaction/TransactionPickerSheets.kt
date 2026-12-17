package com.valry.app.ui.transaction

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedLabel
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
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    var activeGroup by remember(currentType) { mutableStateOf(currentType) }
    val createBtnBounds = remember { BoundsHolder() }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Pilih Kategori", "Choose Category"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Kelompok Pengeluaran atau Pemasukan",
                        "Grouped by Expense or Income",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .onGloballyPositioned { createBtnBounds.rect = it.boundsInRoot() }
                    .tactilePress(
                        withHaptic = true,
                        onClick = { onCreateCategory(activeGroup, createBtnBounds.rect) },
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

        ExpressiveSegmentedControl(
            items = TransactionType.entries,
            selectedItem = activeGroup,
            onItemSelected = { activeGroup = it },
            label = { it.localizedLabel(lang) },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedContent(
            targetState = activeGroup,
            transitionSpec = {
                if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val direction = if (targetState == TransactionType.INCOME) 1 else -1
                    (slideInHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (it * 0.22f * direction).toInt() } +
                        fadeIn(MotionSpecs.TabEffectsSpring))
                        .togetherWith(
                            slideOutHorizontally(MotionSpecs.TabSpatialOffsetSpring) { (-it * 0.22f * direction).toInt() } +
                                fadeOut(MotionSpecs.TabEffectsSpring),
                        )
                        .using(SizeTransform(clip = false))
                }
            },
            label = "category_picker_group_transition",
        ) { targetGroup ->
            val groupCategories = remember(categories, targetGroup) {
                categories.filter { it.type == targetGroup }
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
}

@Composable
fun TransactionWalletPickerSheet(
    wallets: List<Wallet>,
    walletBalances: Map<Long, Long>,
    hideBalance: Boolean,
    selectedWalletId: Long?,
    onSelectWallet: (Long) -> Unit,
) {
    val lang = ValryThemeTokens.language
    val isDark = ValryThemeTokens.colors.isDark
    val numericType = ValryThemeTokens.numeric

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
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
                    "Pilih akun kas, bank, atau e-wallet untuk transaksi ini",
                    "Choose the cash, bank, or e-wallet account for this entry",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            wallets.forEachIndexed { index, wallet ->
                val isSelected = wallet.id == selectedWalletId
                val token = CategoryCatalog.colorFor(wallet.colorKey)
                val accentColor = token.accent(isDark)
                val containerColor = token.container(isDark)
                val shape = groupedItemShape(
                    index = index,
                    count = wallets.size,
                    outerRadius = 24.dp,
                    innerRadius = 6.dp,
                )
                val balance = walletBalances[wallet.id] ?: wallet.initialBalance

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .tactilePress(withHaptic = true, onClick = { onSelectWallet(wallet.id) })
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
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(containerColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CategoryCatalog.iconFor(wallet.iconKey),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wallet.localizedName(lang),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = if (hideBalance) "Rp ••••••" else CurrencyFormatter.formatRupiah(balance),
                                style = numericType.labelMetric,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
