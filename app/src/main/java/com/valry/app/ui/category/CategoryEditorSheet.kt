package com.valry.app.ui.category

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType

@Composable
fun CategoryEditorSheet(
    editingCategory: Category?,
    initialType: TransactionType,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
    onSave: (name: String, type: TransactionType, iconKey: String, colorKey: String) -> Unit,
    lockType: Boolean = false,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var name by remember(editingCategory) {
        mutableStateOf(editingCategory?.name.orEmpty())
    }
    var selectedType by remember(editingCategory, initialType) {
        mutableStateOf(editingCategory?.type ?: initialType)
    }
    var selectedIconKey by remember(editingCategory) {
        mutableStateOf(editingCategory?.iconKey ?: CategoryCatalog.icons.first().key)
    }
    var selectedColorKey by remember(editingCategory) {
        mutableStateOf(editingCategory?.colorKey ?: CategoryCatalog.colors.first().key)
    }
    var showNameError by remember { mutableStateOf(false) }

    val previewToken = CategoryCatalog.colorFor(selectedColorKey)
    val previewAccent by animateColorAsState(
        targetValue = previewToken.accent(isDark),
        animationSpec = MotionSpecs.gentleSpring(),
        label = "editor_preview_accent",
    )
    val previewContainer by animateColorAsState(
        targetValue = previewToken.container(isDark),
        animationSpec = MotionSpecs.gentleSpring(),
        label = "editor_preview_container",
    )
    val previewBadgeShape = categoryExpressiveShape(selectedIconKey)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
            Text(
                text = if (editingCategory == null) {
                    tr("Kategori Baru", "New Category")
                } else {
                    tr("Ubah Kategori", "Edit Category")
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = previewContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(previewBadgeShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CategoryCatalog.iconFor(selectedIconKey),
                                contentDescription = null,
                                tint = previewAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = name.trim().ifEmpty { tr("Nama Kategori", "Category Name") },
                            style = MaterialTheme.typography.titleSmall,
                            color = previewAccent,
                        )
                    }
                }
            }

            // Type is locked while editing or when launched inline from a transaction picker.
            if (editingCategory == null && !lockType) {
                ExpressiveSegmentedControl(
                    items = TransactionType.entries,
                    selectedItem = selectedType,
                    onItemSelected = { selectedType = it },
                    label = { it.localizedLabel(lang) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val valryColors = ValryThemeTokens.colors
                val isIncome = selectedType == TransactionType.INCOME
                val badgeBg = if (isIncome) valryColors.positiveContainer else valryColors.negativeContainer
                val badgeFg = if (isIncome) valryColors.positive else valryColors.negative
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = badgeBg,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = selectedType.localizedLabel(lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeFg,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { input ->
                    if (input.length <= 24) {
                        name = input
                        if (showNameError && input.isNotBlank()) showNameError = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(tr("Nama kategori", "Category name")) },
                placeholder = { Text(tr("Misal: Kopi, Langganan, Freelance", "e.g. Coffee, Subscriptions, Freelance")) },
                isError = showNameError,
                supportingText = if (showNameError) {
                    { Text(tr("Nama kategori tidak boleh kosong", "Category name cannot be empty")) }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("Warna Identitas", "Identity Color"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CategoryCatalog.colors.chunked(4).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowColors.forEach { token ->
                            val isSelected = token.key == selectedColorKey
                            val swatchAccent = token.accent(isDark)
                            val swatchContainer = token.container(isDark)
                            val animatedRadius by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 12.dp,
                                animationSpec = MotionSpecs.ShapeMorphSpring,
                                label = "swatch_corner",
                            )
                            val cornerRadius = if (animationsEnabled) {
                                animatedRadius
                            } else if (isSelected) {
                                24.dp
                            } else {
                                12.dp
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tactilePress(
                                        withHaptic = true,
                                        onClick = { selectedColorKey = token.key },
                                    )
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                        contentDescription = lang.pick("Warna ${token.label}", "Color ${token.label}")
                                    },
                                shape = RoundedCornerShape(cornerRadius),
                                color = swatchContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = swatchAccent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(swatchAccent),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("Ikon", "Icon"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CategoryCatalog.icons.chunked(4).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowIcons.forEach { option ->
                            val isSelected = option.key == selectedIconKey
                            val animatedRadius by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 12.dp,
                                animationSpec = MotionSpecs.ShapeMorphSpring,
                                label = "icon_tile_corner",
                            )
                            val cornerRadius = if (animationsEnabled) {
                                animatedRadius
                            } else if (isSelected) {
                                24.dp
                            } else {
                                12.dp
                            }
                            val tileBg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    previewContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                animationSpec = MotionSpecs.gentleSpring(),
                                label = "icon_tile_bg",
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tactilePress(
                                        withHaptic = true,
                                        onClick = { selectedIconKey = option.key },
                                    )
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                        contentDescription = lang.pick("Ikon ${option.label}", "Icon ${option.label}")
                                    },
                                shape = RoundedCornerShape(cornerRadius),
                                color = tileBg,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            previewAccent
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showNameError = true
                    } else {
                        onSave(trimmed, selectedType, selectedIconKey, selectedColorKey)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = if (editingCategory == null) {
                        tr("Simpan Kategori", "Save Category")
                    } else {
                        tr("Perbarui Kategori", "Update Category")
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
    }
}
