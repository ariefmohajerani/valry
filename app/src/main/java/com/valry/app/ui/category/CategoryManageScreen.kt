package com.valry.app.ui.category

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryManageScreen(
    viewModel: CategoryViewModel,
    onCreateCategoryClick: (TransactionType, Rect?) -> Unit,
    onEditCategoryClick: (Category, Rect?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = ValryThemeTokens.language
    val bottomPadding = if (onClose != null) {
        24.dp
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp
    }
    val addBtnBounds = remember { BoundsHolder() }

    LazyColumn(
        modifier = modifier
            .then(
                if (onClose != null) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                },
            ),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = if (onClose != null) 4.dp else 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "category_header") {
            Column(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Kategori", "Categories"),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(
                                "Sesuaikan pos keuangan sesuai kebutuhanmu",
                                "Customize money categories to match your routine",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .onGloballyPositioned { addBtnBounds.rect = it.boundsInRoot() }
                            .tactilePress(
                                withHaptic = true,
                                onClick = { onCreateCategoryClick(state.selectedType, addBtnBounds.rect) },
                            )
                            .semantics { role = Role.Button },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("Tambah", "Add"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }

                    if (onClose != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("Tutup daftar kategori", "Close categories"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                ExpressiveSegmentedControl(
                    items = TransactionType.entries,
                    selectedItem = state.selectedType,
                    onItemSelected = viewModel::selectType,
                    label = { it.localizedLabel(lang) },
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.isLoading) {
            item(key = "categories_loading") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr("Memuat daftar kategori...", "Loading categories..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else if (state.activeCategories.isEmpty()) {
            item(key = "categories_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tr("Belum ada kategori aktif", "No active categories yet"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr(
                                "Ketuk Tambah untuk membuat kategori baru atau pulihkan dari arsip.",
                                "Tap Add to create a category or restore an archived one.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = state.activeCategories,
                key = { _, category -> category.id },
            ) { index, category ->
                val canDelete = state.activeCategories.size > 1
                val rowShape = groupedItemShape(
                    index = index,
                    count = state.activeCategories.size,
                    outerRadius = 26.dp,
                    innerRadius = 6.dp,
                )
                val rowBounds = remember { BoundsHolder() }
                CategoryRowCard(
                    category = category,
                    shape = rowShape,
                    canDelete = canDelete,
                    onEditClick = { onEditCategoryClick(category, rowBounds.rect) },
                    onDeleteClick = {
                        viewModel.deleteOrArchiveCategory(
                            category = category,
                            onResultMessage = onShowMessage,
                        )
                    },
                    modifier = Modifier
                        .onGloballyPositioned { rowBounds.rect = it.boundsInRoot() }
                        .animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = MotionSpecs.PlacementSpring,
                            fadeOutSpec = tween(180),
                        ),
                )
            }
        }

        if (state.archivedCategories.isNotEmpty()) {
            item(key = "archived_section") {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .tactilePress(onClick = viewModel::toggleArchivedExpanded)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr(
                                    "Kategori Diarsipkan (${state.archivedCategories.size})",
                                    "Archived Categories (${state.archivedCategories.size})",
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = if (state.isArchivedExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = if (state.isArchivedExpanded) {
                                    tr("Tutup arsip", "Collapse archive")
                                } else {
                                    tr("Buka arsip", "Expand archive")
                                },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = state.isArchivedExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                state.archivedCategories.forEachIndexed { index, archived ->
                                    val archivedShape = groupedItemShape(
                                        index = index,
                                        count = state.archivedCategories.size,
                                        outerRadius = 18.dp,
                                        innerRadius = 6.dp,
                                    )
                                    ArchivedCategoryRow(
                                        category = archived,
                                        shape = archivedShape,
                                        onRestoreClick = {
                                            viewModel.restoreCategory(
                                                category = archived,
                                                onResultMessage = onShowMessage,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRowCard(
    category: Category,
    shape: RoundedCornerShape,
    canDelete: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val colorToken = CategoryCatalog.colorFor(category.colorKey)
    val accent = colorToken.accent(isDark)
    val container = colorToken.container(isDark)
    val badgeShape = categoryExpressiveShape(category.iconKey)
    val displayName = category.localizedName(lang)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, onClick = onEditClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconFor(category.iconKey),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (category.isDefault) tr("Bawaan", "Default") else tr("Kustom", "Custom"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = lang.pick("Ubah $displayName", "Edit $displayName"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            if (canDelete) {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = lang.pick("Hapus $displayName", "Delete $displayName"),
                        tint = ValryThemeTokens.colors.negative,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedCategoryRow(
    category: Category,
    shape: RoundedCornerShape,
    onRestoreClick: () -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val colorToken = CategoryCatalog.colorFor(category.colorKey)
    val badgeShape = categoryExpressiveShape(category.iconKey)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(badgeShape)
                    .background(colorToken.container(isDark)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconFor(category.iconKey),
                    contentDescription = null,
                    tint = colorToken.accent(isDark),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = category.localizedName(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onRestoreClick) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Pulihkan", "Restore"))
            }
        }
    }
}
