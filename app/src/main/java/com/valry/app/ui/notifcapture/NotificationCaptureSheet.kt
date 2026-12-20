package com.valry.app.ui.notifcapture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.notifcapture.NotificationListenerHelper
import com.valry.app.domain.notifcapture.PaymentAppCatalog
import com.valry.app.domain.notifcapture.PaymentAppCategory

@Composable
fun NotificationCaptureSheet(
    state: NotificationCaptureUiState,
    onAcceptDisclosureAndEnable: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onSelectAppWallet: (String, Long) -> Unit,
    onToggleAppAutoSave: (String, Boolean) -> Unit,
    onRunSimulationSingle: () -> Unit,
    onRunSimulationTransferPair: () -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val settings = state.settings
    var selectedFilter by remember { mutableIntStateOf(0) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            onShowMessage(
                lang.pick(
                    "Izin notifikasi ditolak. Draft tetap muncul di Beranda & Transaksi.",
                    "Notification permission denied. Drafts still appear in Home & Transactions.",
                ),
            )
        }
    }

    fun requestPostNotifIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val filteredApps = remember(selectedFilter) {
        when (selectedFilter) {
            1 -> PaymentAppCatalog.apps.filter { it.category == PaymentAppCategory.EWALLET }
            2 -> PaymentAppCatalog.apps.filter { it.category == PaymentAppCategory.BANK }
            else -> PaymentAppCatalog.apps
        }
    }

    val allFilterLabel = tr("Semua", "All")
    val ewalletFilterLabel = tr("E-Wallet", "E-Wallet")
    val bankFilterLabel = tr("Bank", "Bank")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Catat dari Notifikasi", "Capture from Notifications"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Deteksi transaksi 100% lokal di perangkat (opsional)",
                        "100% on-device transaction detection (optional)",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Prominent Disclosure card for Google Play policy & user clarity
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = tr("Pengungkapan Privasi Akses Notifikasi", "Notification Access Privacy Notice"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = tr(
                        "Fitur ini mati secara default. Jika diaktifkan, Valry hanya membaca notifikasi dari aplikasi bank atau e-wallet yang kamu centang di bawah untuk membuat draft transaksi. Chat pribadi, SMS OTP, dan promo diabaikan serta tidak pernah dikirim ke server mana pun.",
                        "This feature is off by default. When enabled, Valry only reads notifications from the bank or e-wallet apps you select below to create transaction drafts. Chats, OTP SMS, and promos are ignored and never leave your device.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!settings.disclosureAccepted) {
                    Button(
                        onClick = {
                            requestPostNotifIfNeeded()
                            onAcceptDisclosureAndEnable()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = tr("Saya Mengerti & Aktifkan", "I Understand & Enable"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        // Master status & Android Notification Access card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (settings.masterEnabled && state.isSystemAccessGranted) {
                valryColors.positiveContainer
            } else if (settings.masterEnabled && !state.isSystemAccessGranted) {
                valryColors.warningContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val statusIcon = when {
                        settings.masterEnabled && state.isSystemAccessGranted -> Icons.Rounded.CheckCircle
                        settings.masterEnabled && !state.isSystemAccessGranted -> Icons.Rounded.WarningAmber
                        else -> Icons.Rounded.NotificationsActive
                    }
                    val statusTint = when {
                        settings.masterEnabled && state.isSystemAccessGranted -> valryColors.positive
                        settings.masterEnabled && !state.isSystemAccessGranted -> valryColors.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusTint,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Pantau Notifikasi Pembayaran", "Monitor Payment Notifications"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when {
                                !settings.disclosureAccepted -> tr(
                                    "Setujui pengungkapan privasi di atas terlebih dulu",
                                    "Accept the privacy notice above first",
                                )
                                !settings.masterEnabled -> tr("Nonaktif", "Off")
                                !state.isSystemAccessGranted -> tr(
                                    "Izin Akses Notifikasi Android belum diberikan",
                                    "Android Notification Access not granted yet",
                                )
                                else -> tr(
                                    "Aktif · ${settings.enabledAppsCount} aplikasi dipantau",
                                    "Active · ${settings.enabledAppsCount} apps monitored",
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.masterEnabled,
                        enabled = settings.disclosureAccepted,
                        onCheckedChange = { enabled ->
                            if (enabled) requestPostNotifIfNeeded()
                            onToggleMaster(enabled)
                        },
                    )
                }

                if (settings.disclosureAccepted && !state.isSystemAccessGranted) {
                    FilledTonalButton(
                        onClick = {
                            val opened = NotificationListenerHelper.openNotificationListenerSettings(context)
                            if (!opened) {
                                onShowMessage(
                                    lang.pick(
                                        "Buka Pengaturan > Akses Notifikasi lalu aktifkan Valry",
                                        "Open Settings > Notification Access and enable Valry",
                                    ),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = tr("Buka Akses Notifikasi Android", "Open Android Notification Access"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        // App whitelist section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("Aplikasi yang Dipantau", "Monitored Apps"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            ExpressiveSegmentedControl(
                items = listOf(0, 1, 2),
                selectedItem = selectedFilter,
                onItemSelected = { selectedFilter = it },
                label = { idx ->
                    when (idx) {
                        1 -> ewalletFilterLabel
                        2 -> bankFilterLabel
                        else -> allFilterLabel
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                filteredApps.forEachIndexed { idx, app ->
                    val cfg = settings.configFor(app.appKey)
                    val isEwallet = app.category == PaymentAppCategory.EWALLET
                    Surface(
                        shape = groupedItemShape(idx, filteredApps.size, outerRadius = 20.dp, innerRadius = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isEwallet) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isEwallet) {
                                            Icons.Rounded.AccountBalanceWallet
                                        } else {
                                            Icons.Rounded.AccountBalance
                                        },
                                        contentDescription = null,
                                        tint = if (isEwallet) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (cfg.enabled) {
                                            val walletName = state.wallets
                                                .firstOrNull { it.id == cfg.mappedWalletId }?.name
                                                ?: tr("Pilih dompet", "Pick wallet")
                                            val mode = if (cfg.autoSave) {
                                                tr("Simpan otomatis", "Auto-save")
                                            } else {
                                                tr("Draft konfirmasi", "Confirm draft")
                                            }
                                            "$walletName · $mode"
                                        } else {
                                            app.packageNames.first()
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Switch(
                                    checked = cfg.enabled,
                                    onCheckedChange = { checked -> onToggleApp(app.appKey, checked) },
                                )
                            }

                            if (cfg.enabled) {
                                if (state.wallets.isNotEmpty()) {
                                    Text(
                                        text = tr("Dompet tujuan", "Target wallet"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(end = 4.dp),
                                    ) {
                                        items(items = state.wallets, key = { it.id }) { wallet ->
                                            FilterChip(
                                                selected = cfg.mappedWalletId == wallet.id,
                                                onClick = { onSelectAppWallet(app.appKey, wallet.id) },
                                                label = {
                                                    Text(
                                                        text = wallet.name,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr(
                                                "Simpan otomatis tanpa konfirmasi",
                                                "Auto-save without prompt",
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = tr(
                                                "Pasangan transfer tetap ditahan untuk ditinjau",
                                                "Transfer pairs still pause for review",
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = cfg.autoSave,
                                        onCheckedChange = { checked -> onToggleAppAutoSave(app.appKey, checked) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tester simulation card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = tr("Uji Coba Deteksi (Simulasi)", "Test Detection (Simulation)"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Kirim contoh notifikasi lokal untuk mencoba antrean Draft, tombol 1-tap, dan deteksi pasangan Transfer.",
                        "Fire sample local notifications to try the Draft queue, 1-tap buttons, and Transfer pair detection.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            requestPostNotifIfNeeded()
                            onRunSimulationSingle()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = tr("Simulasi QRIS", "Sample QRIS"),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            requestPostNotifIfNeeded()
                            onRunSimulationTransferPair()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr("BCA ke GoPay", "BCA to GoPay"),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
        }
    }
}
