package com.valry.app.ui.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.FluidCurrencyDisplay
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.localizedName
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.core.util.KeypadInputReducer
import com.valry.app.domain.model.Wallet
import com.valry.app.ui.transaction.components.TactileAmountKeypad
import java.time.LocalDate

@Composable
fun WalletTransferSheet(
    wallets: List<Wallet>,
    initialFromWallet: Wallet?,
    walletSummaries: List<com.valry.app.domain.model.WalletSummary> = emptyList(),
    initialToWalletId: Long? = null,
    initialAmount: Long = 0L,
    initialNote: String = "",
    onConfirmTransfer: (fromWallet: Wallet, toWallet: Wallet, amount: Long, note: String, epochDay: Long) -> Unit,
) {
    if (wallets.size < 2) return
    val defaultFrom = initialFromWallet?.id ?: wallets.first().id
    val defaultTo = initialToWalletId
        ?.takeIf { candidate -> candidate != defaultFrom && wallets.any { it.id == candidate } }
        ?: wallets.first { it.id != defaultFrom }.id
    var fromId by remember(wallets, defaultFrom) { mutableLongStateOf(defaultFrom) }
    var toId by remember(wallets, defaultFrom, defaultTo) { mutableLongStateOf(defaultTo) }
    var amount by remember(initialAmount) { mutableLongStateOf(initialAmount.coerceAtLeast(0L)) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }

    val fromWallet = wallets.firstOrNull { it.id == fromId } ?: wallets.first()
    val toWallet = wallets.firstOrNull { it.id == toId } ?: wallets.first { it.id != fromWallet.id }
    val fromSummary = walletSummaries.firstOrNull { it.wallet.id == fromWallet.id }
    val balanceCheck = com.valry.app.domain.wallet.WalletBalanceValidator.validateTransfer(
        fromWalletSummary = fromSummary,
        toWalletId = toWallet.id,
        amount = amount,
    )
    val canConfirm = fromWallet.id != toWallet.id &&
        amount > 0L &&
        balanceCheck is com.valry.app.domain.wallet.WalletBalanceCheck.Valid

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Transfer Antar Dompet", "Transfer Between Wallets"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Dari Dompet", "From Wallet"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (fromSummary != null) {
                    Text(
                        text = tr(
                            "Saldo: ${CurrencyFormatter.formatRupiah(fromSummary.currentBalance)}",
                            "Balance: ${CurrencyFormatter.formatRupiah(fromSummary.currentBalance)}",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(wallets, key = { "from_${it.id}" }) { wallet ->
                    TransferWalletChip(
                        wallet = wallet,
                        selected = wallet.id == fromWallet.id,
                        onClick = {
                            fromId = wallet.id
                            if (toId == wallet.id) {
                                toId = wallets.first { it.id != wallet.id }.id
                            }
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = tr("Ke Dompet", "To Wallet"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(wallets.filter { it.id != fromWallet.id }, key = { "to_${it.id}" }) { wallet ->
                    TransferWalletChip(
                        wallet = wallet,
                        selected = wallet.id == toWallet.id,
                        onClick = { toId = wallet.id },
                    )
                }
            }
        }

        com.valry.app.core.designsystem.component.NativeAmountInputCard(
            amount = amount,
            onAmountChange = { amount = it },
            label = tr("Nominal Transfer", "Transfer Amount"),
            amountColor = when {
                balanceCheck is com.valry.app.domain.wallet.WalletBalanceCheck.InsufficientBalance ->
                    MaterialTheme.colorScheme.error
                amount > 0L -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            autoFocusOnAppear = false,
            showQuickIncrements = true,
        )

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 60) note = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Catatan transfer (opsional)", "Transfer note (optional)")) },
            placeholder = { Text(tr("Misal: Top up e-wallet", "e.g. Top up e-wallet")) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        com.valry.app.core.designsystem.component.InsufficientBalanceBanner(
            check = balanceCheck,
        )

        Button(
            onClick = {
                if (canConfirm) {
                    onConfirmTransfer(fromWallet, toWallet, amount, note, LocalDate.now().toEpochDay())
                }
            },
            enabled = canConfirm,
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
                text = tr("Transfer Dana", "Transfer Funds"),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun TransferWalletChip(
    wallet: Wallet,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .tactilePress(withHaptic = true, onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(if (selected) 22.dp else 14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = wallet.localizedName(lang),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
