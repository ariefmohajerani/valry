package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.CompactFieldSelectorCard
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.tr
import com.valry.app.domain.model.Wallet

@Composable
fun WalletEditorSheet(
    editingWallet: Wallet?,
    selectedColorKey: String,
    selectedIconKey: String,
    onOpenColorPicker: (Rect?) -> Unit,
    onOpenIconPicker: (Rect?) -> Unit,
    onSave: (name: String, iconKey: String, colorKey: String, initialBalance: Long) -> Unit,
    editingSummary: com.valry.app.domain.model.WalletSummary? = null,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    var name by remember(editingWallet) { mutableStateOf(editingWallet?.name.orEmpty()) }
    var initialBalance by remember(editingWallet) { mutableLongStateOf(editingWallet?.initialBalance ?: 0L) }
    var showNameError by remember { mutableStateOf(false) }

    val colorCardBounds = remember { BoundsHolder() }
    val iconCardBounds = remember { BoundsHolder() }

    val previewToken = CategoryCatalog.colorFor(selectedColorKey)
    val previewAccentTarget = previewToken.accent(isDark)
    val previewContainerTarget = previewToken.container(isDark)
    val previewAccent by animateColorAsState(
        targetValue = previewAccentTarget,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "wallet_preview_accent",
    )
    val previewContainer by animateColorAsState(
        targetValue = previewContainerTarget,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "wallet_preview_container",
    )
    val previewIconOption = remember(selectedIconKey) {
        CategoryCatalog.walletIcons.firstOrNull { it.key == selectedIconKey }
            ?: CategoryCatalog.walletIcons.first()
    }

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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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

        val balanceCheck = com.valry.app.domain.wallet.WalletBalanceValidator.validateInitialBalanceUpdate(
            summary = editingSummary,
            newInitialBalance = initialBalance,
        )
        val isBalanceValid = balanceCheck is com.valry.app.domain.wallet.WalletBalanceCheck.Valid

        NativeAmountInputCard(
            amount = initialBalance,
            onAmountChange = { initialBalance = it },
            label = tr("Saldo Awal", "Starting Balance"),
            amountColor = when {
                !isBalanceValid -> MaterialTheme.colorScheme.error
                initialBalance > 0L -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            autoFocusOnAppear = false,
            imeAction = ImeAction.Done,
            showQuickIncrements = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val resolvedContainer = if (animationsEnabled) previewContainer else previewContainerTarget
            val resolvedAccent = if (animationsEnabled) previewAccent else previewAccentTarget

            CompactFieldSelectorCard(
                caption = tr("Warna Dompet", "Wallet Color"),
                value = previewToken.label,
                iconContainerColor = resolvedContainer,
                leadingDotColor = resolvedAccent,
                badgeShape = CircleShape,
                onClick = { onOpenColorPicker(colorCardBounds.rect) },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { colorCardBounds.rect = it.boundsInRoot() },
            )

            CompactFieldSelectorCard(
                caption = tr("Ikon Dompet", "Wallet Icon"),
                value = previewIconOption.localizedLabel(lang),
                icon = previewIconOption.icon,
                iconContainerColor = resolvedContainer,
                iconTint = resolvedAccent,
                badgeShape = walletExpressiveShape(
                    walletId = editingWallet?.id ?: 0L,
                    fallbackSeed = name.ifBlank { selectedIconKey },
                ),
                onClick = { onOpenIconPicker(iconCardBounds.rect) },
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { iconCardBounds.rect = it.boundsInRoot() },
            )
        }

        com.valry.app.core.designsystem.component.InsufficientBalanceBanner(
            check = balanceCheck,
        )

        Button(
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    showNameError = true
                } else if (isBalanceValid) {
                    onSave(trimmed, selectedIconKey, selectedColorKey, initialBalance)
                }
            },
            enabled = isBalanceValid,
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

