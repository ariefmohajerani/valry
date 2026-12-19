package com.valry.app.ui.settings

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valry.app.BuildConfig
import com.valry.app.core.designsystem.component.PrivacyAnimatedText
import com.valry.app.core.designsystem.component.UserProfileAvatar
import com.valry.app.core.designsystem.motion.BoundsHolder
import com.valry.app.core.designsystem.motion.MotionSpecs
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryAccentSeed
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.data.remote.CloudSyncStatus
import com.valry.app.data.repository.AuthStage
import com.valry.app.domain.update.AppVersionHelper
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    preferencesController: ValryPreferencesController,
    onOpenProfileEditor: (Rect?) -> Unit,
    onOpenDailyReminder: (Rect?) -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenThemeSettings: (Rect?) -> Unit,
    onOpenGlassSettings: (Rect?) -> Unit,
    onOpenLanguageSettings: (Rect?) -> Unit,
    onOpenCategories: (Rect?) -> Unit,
    onOpenJsonBackup: (Rect?) -> Unit,
    onRequestClearTransactions: (Rect?) -> Unit,
    onOpenAppUpdate: (Rect?) -> Unit,
    onOpenChangelog: (Rect?) -> Unit,
    onOpenTermsOfUse: (Rect?) -> Unit,
    onOpenPrivacyPolicy: (Rect?) -> Unit,
    onRequestSignOut: (Rect?) -> Unit,
    onConnectGmailFromGuest: (Rect?) -> Unit,
    onReturnToAuthScreen: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = preferencesController.preferences
    val lang = ValryThemeTokens.language
    val valryColors = ValryThemeTokens.colors
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val meSnapshot by viewModel.meSnapshotState.collectAsStateWithLifecycle()
    val authStage by viewModel.authStage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }
    val bottomNavReserve = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.exportTransactionsCsv()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                onShowMessage(
                    if (ok) {
                        lang.pick("Transaksi berhasil diekspor ke CSV", "Transactions exported to CSV")
                    } else {
                        lang.pick("Gagal menyimpan berkas CSV", "Failed to save CSV file")
                    },
                )
            }
        }
    }

    val profileBounds = remember { BoundsHolder() }
    val connectGoogleBounds = remember { BoundsHolder() }
    val reminderBounds = remember { BoundsHolder() }
    val themeBounds = remember { BoundsHolder() }
    val glassBounds = remember { BoundsHolder() }
    val languageBounds = remember { BoundsHolder() }
    val categoryBounds = remember { BoundsHolder() }
    val jsonBackupBounds = remember { BoundsHolder() }
    val clearTransactionsBounds = remember { BoundsHolder() }
    val updateBounds = remember { BoundsHolder() }
    val changelogBounds = remember { BoundsHolder() }
    val termsBounds = remember { BoundsHolder() }
    val privacyBounds = remember { BoundsHolder() }
    val signOutBounds = remember { BoundsHolder() }

    val authProfile = (authStage as? AuthStage.Authenticated)?.profile
    val isLocalGuest = (authStage as? AuthStage.Authenticated)?.isLocalOfflineGuest == true
    val effectiveEmail = authProfile?.email?.ifBlank { prefs.accountEmail } ?: prefs.accountEmail
    val effectivePhotoUrl = authProfile?.photoUrl?.ifBlank { prefs.photoUrl } ?: prefs.photoUrl
    val effectiveDisplayName = prefs.displayName.ifBlank {
        authProfile?.displayName ?: if (isLocalGuest || effectiveEmail.isBlank()) {
            tr("Tamu Valry", "Valry Guest")
        } else {
            tr("Pengguna Valry", "Valry User")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomNavReserve,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "me_header") {
            Text(
                text = "Me",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Account Profile & Live Cloud Sync Card
        item(key = "section_me_account") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { profileBounds.rect = it.boundsInRoot() },
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePress(pressedScale = 0.985f, withHaptic = true) {
                                onOpenProfileEditor(profileBounds.rect)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserProfileAvatar(
                            photoUrl = effectivePhotoUrl,
                            displayName = effectiveDisplayName,
                            size = 56.dp,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveDisplayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (effectiveEmail.isNotBlank() && !isLocalGuest) {
                                    effectiveEmail
                                } else {
                                    tr("Mode Tamu · Tersimpan lokal di HP ini", "Guest Mode · Saved on this phone only")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = tr("Ubah nama panggilan", "Edit display name"),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(9.dp),
                            )
                        }
                    }

                    if (isLocalGuest || effectiveEmail.isBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = valryColors.warningContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhonelinkErase,
                                    contentDescription = null,
                                    tint = valryColors.warning,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(18.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tr(
                                            "Penyimpanan lokal di perangkat ini",
                                            "Local storage on this phone only",
                                        ),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = valryColors.warning,
                                    )
                                    Text(
                                        text = tr(
                                            "Jika pindah HP atau menghapus app sebelum login Google, data Mode Tamu tidak akan terbawa. Hubungkan Google kapan saja dan pilih bawa data yang ada ke Cloud.",
                                            "Switching phones or uninstalling before connecting Google will not carry Guest records over. Link Google anytime and choose to carry your existing data to Cloud.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onConnectGmailFromGuest(connectGoogleBounds.rect) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .onGloballyPositioned { connectGoogleBounds.rect = it.boundsInRoot() },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = tr("Hubungkan Akun Google", "Connect Google Account"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else {
                        val timeText = remember(cloudSyncState.lastSyncedAtMillis) {
                            cloudSyncState.lastSyncedAtMillis?.let { ts ->
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
                            }
                        }
                        val (syncIcon, syncBg, syncFg, syncLabel) = when (cloudSyncState.status) {
                            CloudSyncStatus.SYNCING -> Quad(
                                Icons.Rounded.CloudSync,
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer,
                                tr("Menyinkronkan ke Cloud...", "Syncing with Cloud..."),
                            )
                            CloudSyncStatus.SYNCED -> Quad(
                                Icons.Rounded.CloudDone,
                                valryColors.positiveContainer,
                                valryColors.positive,
                                if (timeText != null) {
                                    tr("Tersinkron · $timeText", "Synced · $timeText")
                                } else {
                                    tr("Tersinkron dengan Firebase", "Synced with Firebase")
                                },
                            )
                            CloudSyncStatus.OFFLINE_PENDING -> Quad(
                                Icons.Rounded.CloudOff,
                                MaterialTheme.colorScheme.tertiaryContainer,
                                MaterialTheme.colorScheme.onTertiaryContainer,
                                tr(
                                    "Offline · ${cloudSyncState.pendingCount} antrean lokal",
                                    "Offline · ${cloudSyncState.pendingCount} queued locally",
                                ),
                            )
                            CloudSyncStatus.OFFLINE_CACHED -> Quad(
                                Icons.Rounded.CloudOff,
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                tr("Offline · Mode cache lokal aktif", "Offline · Local cache active"),
                            )
                            CloudSyncStatus.ERROR -> Quad(
                                Icons.Rounded.CloudOff,
                                valryColors.negativeContainer,
                                valryColors.negative,
                                tr(
                                    "Sync tertunda (${cloudSyncState.pendingCount} lokal)",
                                    "Sync paused (${cloudSyncState.pendingCount} queued)",
                                ),
                            )
                            CloudSyncStatus.NOT_SIGNED_IN -> Quad(
                                Icons.Rounded.CloudOff,
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                tr("Belum terhubung", "Not connected"),
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = syncBg,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = syncIcon,
                                    contentDescription = null,
                                    tint = syncFg,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = syncLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = syncFg,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .tactilePress(withHaptic = true) {
                                            viewModel.triggerCloudSync()
                                            onShowMessage(
                                                if (cloudSyncState.isOnline) {
                                                    lang.pick("Sinkronisasi Cloud dimulai", "Cloud sync started")
                                                } else {
                                                    lang.pick("Sedang offline, perubahan tetap disimpan lokal", "Currently offline, changes cached locally")
                                                },
                                            )
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = tr("Sync", "Sync"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Finance Snapshot Card (Task 4)
        item(key = "section_me_snapshot") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Ringkasan Finansialku", "My Financial Snapshot"))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr("Kekayaan Bersih Total Dompet", "Total Net Worth Across Wallets"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            PrivacyAnimatedText(
                                visibleText = CurrencyFormatter.formatRupiah(meSnapshot.netWorth),
                                hiddenText = "Rp ••••••",
                                isHidden = prefs.hideWalletBalance,
                                style = ValryThemeTokens.numeric.headlineMetric,
                                color = if (meSnapshot.netWorth < 0L) valryColors.negative else MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MeMetricTile(
                                label = tr("Rasio Tabungan", "Savings Rate"),
                                value = meSnapshot.savingsRatePercent?.let { "$it%" } ?: "-",
                                sub = tr("Bulan berjalan", "This month"),
                                valueColor = when {
                                    meSnapshot.savingsRatePercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    meSnapshot.savingsRatePercent!! < 0 -> valryColors.negative
                                    else -> valryColors.positive
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MeMetricTile(
                                label = tr("Konsistensi Catat", "Logging Streak"),
                                value = if (meSnapshot.loggingStreakDays > 0) {
                                    tr("${meSnapshot.loggingStreakDays} hari", "${meSnapshot.loggingStreakDays}d")
                                } else {
                                    "0"
                                },
                                sub = tr(
                                    "${meSnapshot.activeDaysThisMonth} hari aktif bulan ini",
                                    "${meSnapshot.activeDaysThisMonth} active days this month",
                                ),
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePress(withHaptic = true, onClick = onOpenPlanning),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Flag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (meSnapshot.monthlyBudgetLimit > 0L) {
                                                tr(
                                                    "Anggaran Bulan Ini · ${meSnapshot.activeGoalsCount} Tujuan",
                                                    "Monthly Budget · ${meSnapshot.activeGoalsCount} Goals",
                                                )
                                            } else {
                                                tr(
                                                    "Atur Anggaran & ${meSnapshot.activeGoalsCount} Tujuan",
                                                    "Set Budget & ${meSnapshot.activeGoalsCount} Goals",
                                                )
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                meSnapshot.monthlyBudgetProgress?.let { rawProg ->
                                    LinearProgressIndicator(
                                        progress = { rawProg.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(100.dp)),
                                        color = if (rawProg > 1f) valryColors.negative else MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Habits & Privacy Group (Task 4)
        item(key = "section_me_habits") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Kebiasaan & Privasi", "Habits & Privacy"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp),
                        shape = groupedItemShape(0, 2, outerRadius = 24.dp, innerRadius = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Rounded.VisibilityOff,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Sembunyikan Saldo Saat Buka", "Auto-Hide Balances on Launch"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = tr(
                                        "Samarkan angka Beranda & Dompet otomatis tiap kali dibuka",
                                        "Automatically mask Home & Wallet figures at app launch",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = prefs.autoHideOnLaunch,
                                onCheckedChange = { next ->
                                    preferencesController.onToggleAutoHideOnLaunch(next)
                                    if (next) {
                                        preferencesController.onToggleHideWalletBalance(true)
                                    }
                                },
                            )
                        }
                    }

                    SettingsActionRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = tr("Pengingat Catat Harian", "Daily Ledger Reminder"),
                        subtitle = if (prefs.dailyReminderEnabled) {
                            tr(
                                "Aktif · Setiap hari pukul %02d:%02d".format(
                                    prefs.dailyReminderHour,
                                    prefs.dailyReminderMinute,
                                ),
                                "Active · Daily at %02d:%02d".format(
                                    prefs.dailyReminderHour,
                                    prefs.dailyReminderMinute,
                                ),
                            )
                        } else {
                            tr("Nonaktif · Atur pengingat harianmu", "Off · Set a gentle daily nudge")
                        },
                        containerShape = groupedItemShape(1, 2, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenDailyReminder(reminderBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { reminderBounds.rect = it.boundsInRoot() },
                    )
                }
            }
        }

        // Appearance & Preferences Group
        item(key = "section_appearance_preferences") {
            val themeAccentName = if (prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                "Dynamic Color"
            } else {
                prefs.accentSeed.label
            }
            val swatchPreviewColor = if (prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MaterialTheme.colorScheme.primary
            } else if (isDark) {
                prefs.accentSeed.previewDark
            } else {
                prefs.accentSeed.previewLight
            }

            val glassPercent = (prefs.glassIntensity * 100f).roundToInt().coerceIn(0, 100)
            val glassModeShort = when {
                prefs.glassIntensity < 0.35f -> "Frosted"
                prefs.glassIntensity <= 0.70f -> tr("Seimbang", "Balanced")
                else -> "Crystal"
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Tampilan & preferensi", "Appearance & preferences"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.ColorLens,
                        title = tr("Tema & Warna", "Theme & Colors"),
                        subtitle = "${prefs.themeMode.localizedLabel(lang)} · $themeAccentName",
                        containerShape = groupedItemShape(0, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenThemeSettings(themeBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { themeBounds.rect = it.boundsInRoot() },
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatchPreviewColor),
                            )
                        },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = tr("Efek Liquid Glass", "Liquid Glass Effect"),
                        subtitle = "$glassModeShort · $glassPercent%",
                        containerShape = groupedItemShape(1, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenGlassSettings(glassBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { glassBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Language,
                        title = tr("Bahasa", "Language"),
                        subtitle = prefs.language.nativeLabel,
                        containerShape = groupedItemShape(2, 3, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { onOpenLanguageSettings(languageBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { languageBounds.rect = it.boundsInRoot() },
                    )
                }
            }
        }

        // Data Management Group
        item(key = "section_data_management") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Manajemen data", "Data management"))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Category,
                        title = tr("Kelola Kategori", "Manage Categories"),
                        subtitle = tr(
                            "Tambah, ubah, atau arsipkan kategori transaksi",
                            "Add, edit, or archive transaction categories",
                        ),
                        containerShape = groupedItemShape(0, 4, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenCategories(categoryBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { categoryBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.SaveAs,
                        title = tr("Backup & Pulihkan JSON", "JSON Backup & Restore"),
                        subtitle = tr(
                            "Simpan atau pulihkan seluruh data Valry di perangkat",
                            "Save or restore your full Valry data on device",
                        ),
                        containerShape = groupedItemShape(1, 4, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenJsonBackup(jsonBackupBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { jsonBackupBounds.rect = it.boundsInRoot() },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = tr("Ekspor Transaksi ke CSV", "Export Transactions to CSV"),
                        subtitle = tr(
                            "Simpan seluruh catatan ke berkas spreadsheet",
                            "Save your ledger entries to a spreadsheet file",
                        ),
                        containerShape = groupedItemShape(2, 4, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            val prefix = if (lang.code == "en") "valry-transactions" else "valry-transaksi"
                            val fileName = "$prefix-${LocalDate.now()}.csv"
                            csvLauncher.launch(fileName)
                        },
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = tr("Hapus Data Transaksi", "Clear Transaction Data"),
                        subtitle = if (meSnapshot.totalTransactionsCount > 0) {
                            tr(
                                "Kosongkan seluruh ${meSnapshot.totalTransactionsCount} catatan pemasukan & pengeluaran",
                                "Remove all ${meSnapshot.totalTransactionsCount} income & expense entries",
                            )
                        } else {
                            tr(
                                "Belum ada catatan transaksi tersimpan",
                                "No transaction entries recorded",
                            )
                        },
                        containerShape = groupedItemShape(3, 4, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = valryColors.negativeContainer,
                        iconTint = valryColors.negative,
                        onClick = { onRequestClearTransactions(clearTransactionsBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { clearTransactionsBounds.rect = it.boundsInRoot() },
                    )
                }
            }
        }

        // About, Legal & Account Actions Group
        item(key = "section_about_legal") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsSectionHeader(tr("Tentang & legal", "About & legal"))
                val hasAccount = !isLocalGuest && effectiveEmail.isNotBlank()
                val totalRows = 5
                var rowIdx = 0
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val (updateSubtitle, updateBadge) = when (val state = updateState) {
                        AppUpdateUiState.Idle -> if (BuildConfig.ENABLE_SELF_UPDATE) {
                            tr(
                                "Cek & pasang pembaruan langsung dari GitHub",
                                "Check & install updates directly from GitHub",
                            ) to null
                        } else {
                            tr(
                                "Cek versi & catatan perubahan untuk Google Play",
                                "Check latest version & release notes for Google Play",
                            ) to null
                        }
                        AppUpdateUiState.Checking -> tr(
                            "Memeriksa pembaruan terbaru...",
                            "Checking for latest updates...",
                        ) to null
                        is AppUpdateUiState.UpToDate -> tr(
                            "Sudah versi terbaru (v${state.currentVersion})",
                            "Up to date (v${state.currentVersion})",
                        ) to null
                        is AppUpdateUiState.UpdateAvailable -> {
                            val detail = if (BuildConfig.ENABLE_SELF_UPDATE) {
                                val size = AppVersionHelper.formatFileSize(state.release.apkSizeBytes)
                                tr(
                                    "Versi baru ${state.release.tagName} tersedia ($size)",
                                    "New version ${state.release.tagName} available ($size)",
                                )
                            } else {
                                tr(
                                    "Versi baru ${state.release.tagName} tersedia di Google Play",
                                    "New version ${state.release.tagName} available on Google Play",
                                )
                            }
                            detail to tr("Baru", "New")
                        }
                        is AppUpdateUiState.Downloading -> {
                            val pctText = if (state.totalBytes > 0L) {
                                val pct = ((state.downloadedBytes.toDouble() / state.totalBytes) * 100.0)
                                    .roundToInt()
                                    .coerceIn(0, 100)
                                " ($pct%)"
                            } else {
                                ""
                            }
                            tr(
                                "Mengunduh ${state.release.tagName}$pctText...",
                                "Downloading ${state.release.tagName}$pctText...",
                            ) to null
                        }
                        is AppUpdateUiState.ReadyToInstall -> tr(
                            "APK ${state.release.tagName} siap dipasang",
                            "APK ${state.release.tagName} ready to install",
                        ) to tr("Siap", "Ready")
                        is AppUpdateUiState.Error -> tr(
                            "Gagal memeriksa pembaruan · Ketuk untuk coba lagi",
                            "Update check failed · Tap to retry",
                        ) to null
                    }

                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = tr("Periksa Pembaruan", "Check for Updates"),
                        subtitle = updateSubtitle,
                        containerShape = groupedItemShape(rowIdx++, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenAppUpdate(updateBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { updateBounds.rect = it.boundsInRoot() },
                        trailingBadge = updateBadge,
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.Description,
                        title = tr("Catatan Rilis", "Release Notes"),
                        subtitle = "Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        containerShape = groupedItemShape(rowIdx++, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenChangelog(changelogBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { changelogBounds.rect = it.boundsInRoot() },
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.Gavel,
                        title = tr("Ketentuan Penggunaan", "Terms of Use"),
                        subtitle = tr("Aturan pemakaian akun & layanan Valry", "Service rules and account terms"),
                        containerShape = groupedItemShape(rowIdx++, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { onOpenTermsOfUse(termsBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { termsBounds.rect = it.boundsInRoot() },
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = tr("Kebijakan Privasi", "Privacy Policy"),
                        subtitle = tr("Cara penyimpanan lokal & Firebase Cloud", "How Room cache and Cloud Firestore store your data"),
                        containerShape = groupedItemShape(rowIdx++, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                        iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { onOpenPrivacyPolicy(privacyBounds.rect) },
                        modifier = Modifier.onGloballyPositioned { privacyBounds.rect = it.boundsInRoot() },
                    )

                    if (hasAccount) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = tr("Keluar Akun", "Sign Out"),
                            subtitle = tr("Putuskan sesi Gmail pada perangkat ini", "Sign out of Gmail session on this phone"),
                            containerShape = groupedItemShape(rowIdx, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                            iconContainerColor = valryColors.negativeContainer,
                            iconTint = valryColors.negative,
                            onClick = { onRequestSignOut(signOutBounds.rect) },
                            modifier = Modifier.onGloballyPositioned { signOutBounds.rect = it.boundsInRoot() },
                        )
                    } else {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = tr("Ke Halaman Login", "Back to Sign-In Screen"),
                            subtitle = tr("Kembali ke layar awal tanpa menghapus catatan lokal", "Return to sign-in screen while keeping local data"),
                            containerShape = groupedItemShape(rowIdx, totalRows, outerRadius = 24.dp, innerRadius = 6.dp),
                            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onReturnToAuthScreen,
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun MeMetricTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = ValryThemeTokens.numeric.titleMetric.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerShape: RoundedCornerShape,
    iconContainerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .tactilePress(pressedScale = 0.985f, withHaptic = true, onClick = onClick),
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainerColor,
                iconColor = iconTint,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailingBadge != null) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (trailingContent != null) {
                Box(modifier = Modifier.padding(end = 8.dp)) {
                    trailingContent()
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun AccentSeedPickerRow(
    selectedSeed: ValryAccentSeed,
    dynamicColorActive: Boolean,
    isDark: Boolean,
    onSelectSeed: (ValryAccentSeed) -> Unit,
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val lang = ValryThemeTokens.language

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ValryAccentSeed.entries.forEach { seed ->
            val isSelected = !dynamicColorActive && seed == selectedSeed
            val swatchColor = if (isDark) seed.previewDark else seed.previewLight
            val corner by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 14.dp,
                animationSpec = MotionSpecs.ShapeMorphSpring,
                label = "accent_seed_corner",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                animationSpec = MotionSpecs.gentleSpring(),
                label = "accent_seed_border",
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .tactilePress(withHaptic = true, onClick = { onSelectSeed(seed) })
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = lang.pick("Aksen ${seed.label}", "Accent ${seed.label}")
                    },
                shape = RoundedCornerShape(if (animationsEnabled) corner else 14.dp),
                color = swatchColor,
                border = if (isSelected) BorderStroke(2.dp, borderColor) else null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF121318) else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
