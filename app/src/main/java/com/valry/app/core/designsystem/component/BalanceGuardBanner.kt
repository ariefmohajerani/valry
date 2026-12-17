package com.valry.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.wallet.BalanceRejectionReason
import com.valry.app.domain.wallet.WalletBalanceCheck

@Composable
fun InsufficientBalanceBanner(
    check: WalletBalanceCheck,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = check is WalletBalanceCheck.InsufficientBalance,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        if (check is WalletBalanceCheck.InsufficientBalance) {
            val title = when (check.reason) {
                BalanceRejectionReason.TRANSACTION_OUTFLOW,
                BalanceRejectionReason.BILL_PAYMENT_OUTFLOW,
                -> tr("Saldo dompet tidak cukup", "Insufficient wallet balance")
                BalanceRejectionReason.TRANSFER_OUTFLOW ->
                    tr("Saldo dompet asal tidak cukup", "Insufficient source wallet balance")
                BalanceRejectionReason.SOURCE_WALLET_REVERSAL ->
                    tr("Dompet lama akan menjadi minus", "Previous wallet would turn negative")
                BalanceRejectionReason.INITIAL_BALANCE_TOO_LOW ->
                    tr("Saldo awal terlalu rendah", "Initial balance is too low")
            }
            val availableText = CurrencyFormatter.formatRupiah(check.availableBalance)
            val requiredText = CurrencyFormatter.formatRupiah(check.requiredAmount)
            val shortfallText = CurrencyFormatter.formatRupiah(check.shortfall)
            val body = when (check.reason) {
                BalanceRejectionReason.INITIAL_BALANCE_TOO_LOW -> tr(
                    "Dompet ${check.walletName} minimal butuh saldo awal $requiredText untuk menutup pengeluaran tercatat.",
                    "Wallet ${check.walletName} needs at least $requiredText initial balance to cover recorded expenses.",
                )
                BalanceRejectionReason.SOURCE_WALLET_REVERSAL -> tr(
                    "Memindahkan transaksi ini membuat saldo ${check.walletName} kurang $shortfallText.",
                    "Moving this transaction leaves ${check.walletName} short by $shortfallText.",
                )
                else -> tr(
                    "Saldo ${check.walletName} tersedia $availableText, kurang $shortfallText agar tidak minus.",
                    "${check.walletName} has $availableText available, short by $shortfallText to stay non-negative.",
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }
    }
}

fun formatInsufficientBalanceMessage(
    check: WalletBalanceCheck.InsufficientBalance,
    isEnglish: Boolean,
): String {
    val availableText = CurrencyFormatter.formatRupiah(check.availableBalance)
    val requiredText = CurrencyFormatter.formatRupiah(check.requiredAmount)
    val shortfallText = CurrencyFormatter.formatRupiah(check.shortfall)
    return when (check.reason) {
        BalanceRejectionReason.INITIAL_BALANCE_TOO_LOW -> if (isEnglish) {
            "Wallet ${check.walletName} needs at least $requiredText initial balance."
        } else {
            "Saldo awal dompet ${check.walletName} minimal $requiredText."
        }
        else -> if (isEnglish) {
            "Insufficient balance in ${check.walletName} ($availableText available, short $shortfallText)."
        } else {
            "Saldo dompet ${check.walletName} tidak cukup (tersedia $availableText, kurang $shortfallText)."
        }
    }
}
