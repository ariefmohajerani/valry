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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.categoryExpressiveShape
import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditorSheet(
    editingCategory: Category?,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onSave: (name: String, type: TransactionType, iconKey: String, colorKey: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = ValryThemeTokens.colors.isDark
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (editingCategory == null) "Kategori Baru" else "Ubah Kategori",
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
                            text = name.trim().ifEmpty { "Nama Kategori" },
                            style = MaterialTheme.typography.titleSmall,
                            color = previewAccent,
                        )
                    }
                }
            }

            // Type is locked while editing to keep existing transactions consistent.
            if (editingCategory == null) {
                ExpressiveSegmentedControl(
                    items = TransactionType.entries,
                    selectedItem = selectedType,
                    onItemSelected = { selectedType = it },
                    label = { it.label },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                label = { Text("Nama kategori") },
                placeholder = { Text("Misal: Kopi, Langganan, Freelance") },
                isError = showNameError,
                supportingText = if (showNameError) {
                    { Text("Nama kategori tidak boleh kosong") }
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
                    text = "Warna Identitas",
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
                                        contentDescription = "Warna ${token.label}"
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
                    text = "Ikon",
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
                                        contentDescription = "Ikon ${option.label}"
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
                    text = if (editingCategory == null) "Simpan Kategori" else "Perbarui Kategori",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
