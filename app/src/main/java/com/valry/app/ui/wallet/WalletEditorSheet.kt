package com.valry.app.ui.wallet

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.CompactFieldSelectorCard
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.component.InsufficientBalanceBanner
import com.valry.app.core.designsystem.component.NativeAmountInputCard
import com.valry.app.core.designsystem.icon.CategoryCatalog
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.theme.DEFAULT_GLASS_INTENSITY
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.walletExpressiveShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.Wallet
import com.valry.app.domain.model.WalletSummary
import com.valry.app.domain.wallet.WalletBalanceCheck
import com.valry.app.domain.wallet.WalletBalanceValidator
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun WalletEditorSheet(
    editingWallet: Wallet?,
    selectedColorKey: String,
    selectedIconKey: String,
    onOpenColorPicker: (Rect?) -> Unit,
    onOpenIconPicker: (Rect?) -> Unit,
    onSave: (name: String, iconKey: String, colorKey: String, initialBalance: Long) -> Unit,
    editingSummary: WalletSummary? = null,
    hideBalance: Boolean = false,
    glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
) {
    val isDark = ValryThemeTokens.colors.isDark
    val lang = ValryThemeTokens.language
    val numericType = ValryThemeTokens.numeric
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val sheetHazeState = rememberHazeState()

    var name by remember(editingWallet) { mutableStateOf(editingWallet?.name.orEmpty()) }
    var initialBalance by remember(editingWallet) { mutableLongStateOf(editingWallet?.initialBalance ?: 0L) }
    var showNameError by remember { mutableStateOf(false) }

    val colorCardBounds = remember { BoundsHolder() }
    val iconCardBounds = remember { BoundsHolder() }

    val previewToken = CategoryCatalog.colorFor(selectedColorKey)
    val previewSurfacePalette = resolveWalletCardSurface(selectedColorKey, isDark)
    val previewCardBg by animateColorAsState(
        targetValue = previewSurfacePalette.background,
        animationSpec = MotionSpecs.gentleSpring(),
        label = "wallet_live_card_bg",
    )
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

    val balanceCheck = WalletBalanceValidator.validateInitialBalanceUpdate(
        summary = editingSummary,
        newInitialBalance = initialBalance,
    )
    val isBalanceValid = balanceCheck is WalletBalanceCheck.Valid
    val resolvedCardBg = if (animationsEnabled) previewCardBg else previewSurfacePalette.background
    val previewDisplayName = name.trim().ifBlank { tr("Dompet Baru", "New Wallet") }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeSource(state = sheetHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 86.dp),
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

            // Live brand card preview reflecting name, balance, color, icon, and MD3 shape
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
                shape = RoundedCornerShape(22.dp),
                color = resolvedCardBg,
                border = BorderStroke(1.dp, previewSurfacePalette.borderColor),
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    WalletBrandCardHeaderRow(
                        walletId = editingWallet?.id ?: 0L,
                        walletName = previewDisplayName,
                        walletTypeLabel = previewIconOption.localizedLabel(lang),
                        iconKey = selectedIconKey,
                        palette = previewSurfacePalette,
                        badgeSize = 36.dp,
                        nameAlpha = if (name.isBlank()) 0.84f else 1f,
                    ) {
                        WalletBrandCardScrimPill(
                            text = previewToken.label,
                            palette = previewSurfacePalette,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Saldo awal", "Starting balance"),
                                style = MaterialTheme.typography.labelSmall,
                                color = previewSurfacePalette.mutedContent,
                            )
                            FluidCurrencyDisplay(
                                amount = initialBalance,
                                formattedText = CurrencyFormatter.formatRupiah(initialBalance),
                                style = numericType.titleMetric.copy(fontWeight = FontWeight.Bold),
                                color = previewSurfacePalette.content,
                                textAlignCenter = false,
                                isHidden = hideBalance,
                                hiddenMaskText = "Rp \u2022\u2022\u2022\u2022\u2022\u2022",
                                hiddenContentDescription = tr("Saldo disembunyikan", "Balance hidden"),
                            )
                        }
                        Text(
                            text = tr("Pratinjau kartu", "Card preview"),
                            style = MaterialTheme.typography.labelSmall,
                            color = previewSurfacePalette.mutedContent,
                        )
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
                label = { Text(tr("Nama dompet", "Wallet name")) },
                placeholder = { Text(tr("Misal: BCA, GoPay, Dana, Tunai", "e.g. Cash, Bank Account, E-Wallet")) },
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
                    caption = tr("Warna", "Color"),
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
                    caption = tr("Ikon", "Icon"),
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

            InsufficientBalanceBanner(
                check = balanceCheck,
            )
        }

        LiquidGlassSheetSaveButton(
            text = if (editingWallet == null) {
                tr("Simpan Dompet", "Save Wallet")
            } else {
                tr("Perbarui Dompet", "Update Wallet")
            },
            enabled = isBalanceValid,
            hazeState = sheetHazeState,
            glassIntensity = glassIntensity,
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    showNameError = true
                } else if (isBalanceValid) {
                    onSave(trimmed, selectedIconKey, selectedColorKey, initialBalance)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}
