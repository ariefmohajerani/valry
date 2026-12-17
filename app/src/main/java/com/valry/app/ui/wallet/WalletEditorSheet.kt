package com.valry.app.ui.wallet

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.domain.model.Wallet
import com.valry.app.ui.transaction.components.TactileAmountKeypad

@Composable
fun WalletEditorSheet(
    editingWallet: Wallet?,
    onSave: (name: String, iconKey: String, colorKey: String, initialBalance: Long) -> Unit,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var name by remember(editingWallet) { mutableStateOf(editingWallet?.name.orEmpty()) }
    var iconKey by remember(editingWallet) { mutableStateOf(editingWallet?.iconKey ?: "wallet") }
    var colorKey by remember(editingWallet) { mutableStateOf(editingWallet?.colorKey ?: "indigo") }
    var initialBalance by remember(editingWallet) { mutableLongStateOf(editingWallet?.initialBalance ?: 0L) }
    var showNameError by remember { mutableStateOf(false) }

    val previewToken = CategoryCatalog.colorFor(colorKey)
    val previewAccent by animateColorAsState(
        targetValue = previewToken.accent(isDark),
        animationSpec = MotionSpecs.gentleSpring(),
        label = "wallet_preview_accent",
    )
    val previewContainer by animateColorAsState(
        targetValue = previewToken.container(isDark),
        animationSpec = MotionSpecs.gentleSpring(),
        label = "wallet_preview_container",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = if (editingWallet == null) {
                tr("Dompet Baru", "New Wallet")
            } else {
                tr("Ubah Dompet", "Edit Wallet")
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { input ->
                if (input.length <= 24) {
                    name = input
                    if (showNameError && input.isNotBlank()) showNameError = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Nama dompet", "Wallet name")) },
            placeholder = { Text(tr("Misal: BCA, Gopay, Dana, Tunai", "e.g. Cash, Bank Account, E-Wallet")) },
            isError = showNameError,
            supportingText = if (showNameError) {
                { Text(tr("Nama dompet tidak boleh kosong", "Wallet name cannot be empty")) }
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tr("Saldo Awal", "Starting Balance"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                FluidCurrencyDisplay(
                    amount = initialBalance,
                    formattedText = CurrencyFormatter.formatRupiah(initialBalance),
                    style = ValryThemeTokens.numeric.displayHero,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlignCenter = true,
                )
            }
        }

        TactileAmountKeypad(
            onDigitTap = { digit -> initialBalance = KeypadInputReducer.appendDigit(initialBalance, digit) },
            onTripleZeroTap = { initialBalance = KeypadInputReducer.appendTripleZero(initialBalance) },
            onBackspaceTap = { initialBalance = KeypadInputReducer.backspace(initialBalance) },
            onClearAmount = { initialBalance = 0L },
            onQuickIncrementTap = { inc -> initialBalance = KeypadInputReducer.addIncrement(initialBalance, inc) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("Warna Dompet", "Wallet Color"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CategoryCatalog.colors.chunked(4).forEach { rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowColors.forEach { token ->
                        val isSelected = token.key == colorKey
                        val swatchAccent = token.accent(isDark)
                        val swatchContainer = token.container(isDark)
                        val animatedRadius by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 12.dp,
                            animationSpec = MotionSpecs.ShapeMorphSpring,
                            label = "wallet_swatch_corner",
                        )
                        val cornerRadius = if (animationsEnabled) animatedRadius else 14.dp

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .tactilePress(withHaptic = true, onClick = { colorKey = token.key })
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
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = swatchAccent)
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
            CategoryCatalog.walletIcons.chunked(4).forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowIcons.forEach { option ->
                        val isSelected = option.key == iconKey
                        val animatedRadius by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 12.dp,
                            animationSpec = MotionSpecs.ShapeMorphSpring,
                            label = "wallet_icon_corner",
                        )
                        val tileBg by animateColorAsState(
                            targetValue = if (isSelected) previewContainer else MaterialTheme.colorScheme.surfaceContainer,
                            animationSpec = MotionSpecs.gentleSpring(),
                            label = "wallet_icon_bg",
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .tactilePress(withHaptic = true, onClick = { iconKey = option.key })
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                    contentDescription = lang.pick("Ikon ${option.label}", "Icon ${option.label}")
                                },
                            shape = RoundedCornerShape(if (animationsEnabled) animatedRadius else 14.dp),
                            color = tileBg,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) previewAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    showNameError = true
                } else {
                    onSave(trimmed, iconKey, colorKey, initialBalance)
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
                text = if (editingWallet == null) {
                    tr("Simpan Dompet", "Save Wallet")
                } else {
                    tr("Perbarui Dompet", "Update Wallet")
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
