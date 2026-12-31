package com.valry.app.ui.wallet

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.icon.ValryColorToken
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.tr

@Composable
fun WalletColorPickerSheet(
    selectedColorKey: String,
    onSelectColor: (String) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Pilih Warna Dompet", "Choose Wallet Color"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = tr("Bank & E-Wallet", "Banks & E-Wallets"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WalletColorGrid(
            tokens = CategoryCatalog.walletBrandColors,
            selectedColorKey = selectedColorKey,
            isDark = isDark,
            animationsEnabled = animationsEnabled,
            columns = 2,
            onSelectColor = onSelectColor,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = tr("Warna Umum", "General Colors"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WalletColorGrid(
            tokens = CategoryCatalog.colors,
            selectedColorKey = selectedColorKey,
            isDark = isDark,
            animationsEnabled = animationsEnabled,
            columns = 3,
            onSelectColor = onSelectColor,
        )
    }
}

@Composable
private fun WalletColorGrid(
    tokens: List<ValryColorToken>,
    selectedColorKey: String,
    isDark: Boolean,
    animationsEnabled: Boolean,
    columns: Int = 3,
    onSelectColor: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        tokens.chunked(columns).forEach { rowTokens ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowTokens.forEach { token ->
                    val isSelected = token.key == selectedColorKey
                    val accent = token.accent(isDark)
                    val container = token.container(isDark)
                    val corner by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 14.dp,
                        animationSpec = MotionSpecs.ShapeMorphSpring,
                        label = "wallet_color_picker_corner",
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .tactilePress(withHaptic = true, onClick = { onSelectColor(token.key) })
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = token.label
                            },
                        shape = RoundedCornerShape(if (animationsEnabled) corner else 16.dp),
                        color = if (isSelected) container else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)) else null,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = container,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = token.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                repeat(columns - rowTokens.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun WalletIconPickerSheet(
    selectedIconKey: String,
    selectedColorKey: String,
    onSelectIcon: (String) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val previewToken = CategoryCatalog.colorFor(selectedColorKey)
    val previewAccent = previewToken.accent(isDark)
    val previewContainer = previewToken.container(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Pilih Ikon Dompet", "Choose Wallet Icon"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        CategoryCatalog.walletIcons.chunked(3).forEach { rowIcons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowIcons.forEach { option ->
                    val isSelected = option.key == selectedIconKey
                    val labelText = option.localizedLabel(lang)
                    val corner by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 14.dp,
                        animationSpec = MotionSpecs.ShapeMorphSpring,
                        label = "wallet_icon_picker_corner",
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) previewContainer else MaterialTheme.colorScheme.surfaceContainer,
                        animationSpec = MotionSpecs.gentleSpring(),
                        label = "wallet_icon_picker_bg",
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .tactilePress(withHaptic = true, onClick = { onSelectIcon(option.key) })
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = labelText
                            },
                        shape = RoundedCornerShape(if (animationsEnabled) corner else 16.dp),
                        color = bgColor,
                        border = if (isSelected) BorderStroke(1.5.dp, previewAccent.copy(alpha = 0.55f)) else null,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) previewAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) previewAccent else MaterialTheme.colorScheme.onSurface,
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
