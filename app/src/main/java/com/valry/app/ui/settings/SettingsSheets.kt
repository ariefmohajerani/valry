package com.valry.app.ui.settings

import android.animation.ValueAnimator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.BuildConfig
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.util.ApkInstallHelper
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import kotlin.math.roundToInt

@Composable
fun ProfileEditorSheet(
    currentDisplayName: String,
    onSaveDisplayName: (String) -> Unit,
) {
    var name by remember(currentDisplayName) { mutableStateOf(currentDisplayName) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Profil Lokal",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Nama tampilan digunakan untuk sapaan di Beranda dan inisial profil. Fitur akun cloud akan hadir pada pembaruan mendatang.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama tampilan (opsional)") },
            placeholder = { Text("Kosongkan untuk sapaan standar") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        Button(
            onClick = { onSaveDisplayName(name.trim()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text("Simpan Profil", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private data class ReleaseLogEntry(
    val version: String,
    val title: String,
    val notes: List<String>,
)

private val releaseHistory = listOf(
    ReleaseLogEntry(
        version = "v1.4.3",
        title = "Dark Mode, Kontrol Liquid Glass & Animasi Hapus ke Tong Sampah",
        notes = listOf(
            "Memperbaiki background Tab Transaksi agar tetap gelap konsisten saat Mode Aplikasi Gelap aktif di sistem Terang.",
            "Menyelaraskan mode malam dock Liquid Glass Haze 2.2.0 dengan tema aplikasi dan menambahkan slider plus preset Frosted, Seimbang, serta Crystal di Pengaturan.",
            "Memperbaiki sensitivitas geser untuk hapus transaksi menjadi 68% lebar kartu disertai animasi tutup tong sampah terbuka dan kartu meluncur masuk ke tong sampah.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.2",
        title = "Pembaruan Langsung & Kunci Rilis Permanen",
        notes = listOf(
            "Menambahkan kunci tanda tangan rilis permanen di CI sehingga seluruh pembaruan mulai v1.4.2+ bisa langsung di-install tanpa uninstall.",
            "Menambahkan fitur Periksa Pembaruan di Tab Pengaturan untuk cek rilis GitHub terbaru, unduh APK dengan progres langsung + verifikasi SHA-256, dan langsung pasang.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.1",
        title = "Filter Transaksi Ringkas & Floating Search",
        notes = listOf(
            "Menyederhanakan bagian atas Tab Transaksi menjadi 1 baris pill filter (Semua, Kategori, Periode, Dompet) yang membuka bottom sheet interaktif.",
            "Menambahkan pill Search mengambang di tengah bawah di atas dock navigasi yang sembunyi otomatis saat scroll dan muncul kembali 0,8 detik setelah berhenti.",
            "Menambahkan 6 mode filter periode transaksi (Semua, Bulan Ini, Bulan-Tahun, Tahun, Tanggal, Rentang) dan grid pilih multi-kategori.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.4.0",
        title = "5-Tab, Dompet, Perencanaan & Pengaturan",
        notes = listOf(
            "Menambahkan Tab Dompet dengan Total Saldo, toggle privasi mata, transfer antar dompet, dan pengurutan akun.",
            "Menambahkan Tab Perencanaan untuk mengelola Anggaran bulanan, Tagihan rutin, dan Tujuan tabungan.",
            "Memindahkan riwayat ke Tab Transaksi dengan pencarian, filter periode, dompet, kategori, dan urutan.",
            "Menggabungkan Beranda dengan Analitik disertai sapaan waktu dan avatar profil standar.",
            "Memindahkan pengaturan tema (Mode Aplikasi, Dynamic Color, Warna Aksen) dan Kelola Kategori ke Tab Pengaturan plus ekspor CSV.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.3.1",
        title = "120Hz Dock Drag, Zero-Bleed Pager & R8 Release",
        notes = listOf(
            "Memperbaiki pill navigasi Liquid Glass agar tidak tersangkut saat digeser.",
            "Menghilangkan bocoran tepi halaman pada HorizontalPager dan memperhalus animasi filter.",
            "Mengaktifkan R8 minify + shrinkResources sehingga ukuran APK jauh lebih ringkas.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.3.0",
        title = "Odometer Angka & Fluid Morph Sheet",
        notes = listOf(
            "Menambahkan animasi digit per-karakter di draw-phase serta transisi bottom sheet container morph.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.2.0",
        title = "Android 17 Material 3 Expressive + Haze 2.2.0",
        notes = listOf(
            "Merancang ulang palet Slate-Indigo + Material You, Connected Group Geometry, dan Liquid Glass Haze 2.2.0.",
        ),
    ),
)

@Composable
fun ChangelogSheet(
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Catatan Rilis Valry",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        releaseHistory.forEach { entry ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${entry.version} · ${entry.title}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    entry.notes.forEach { line ->
                        Text(
                            text = "- $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text("Tutup", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AppUpdateSheet(
    state: AppUpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val valryColors = ValryThemeTokens.colors
    val numericType = ValryThemeTokens.numeric
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pembaruan Aplikasi",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onCheckUpdates,
                enabled = state !is AppUpdateUiState.Checking && state !is AppUpdateUiState.Downloading,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = "Periksa Ulang",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Terpasang: Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Pembaruan v1.4.2+ memakai kunci rilis permanen sehingga data lokal tetap aman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        when (state) {
            AppUpdateUiState.Idle,
            AppUpdateUiState.Checking,
            -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp,
                        )
                        Column {
                            Text(
                                text = "Memeriksa rilis terbaru...",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Menghubungi GitHub Releases untuk mengecek pembaruan APK.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is AppUpdateUiState.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = valryColors.positiveContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = valryColors.positive,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Valry sudah versi terbaru",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = valryColors.positive,
                            )
                            Text(
                                text = "Rilis ${state.latestRelease.tagName} adalah versi paling baru di GitHub.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("Tutup", style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.UpdateAvailable -> {
                val release = state.release
                val sizeLabel = AppVersionHelper.formatFileSize(release.apkSizeBytes)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "Tersedia ${release.tagName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = sizeLabel,
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (release.releaseNotes.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onDownloadUpdate(release) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unduh & Pasang ($sizeLabel)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = { uriHandler.openUri(release.htmlUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buka Halaman Rilis", style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.Downloading -> {
                val hasTotal = state.totalBytes > 0L
                val fraction = if (hasTotal) {
                    (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Mengunduh ${state.release.apkFileName}...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (hasTotal && animationsEnabled) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        } else if (hasTotal) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (hasTotal) "$percent%" else "Mengunduh...",
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (hasTotal) {
                                    "${AppVersionHelper.formatFileSize(state.downloadedBytes)} / ${AppVersionHelper.formatFileSize(state.totalBytes)}"
                                } else {
                                    AppVersionHelper.formatFileSize(state.downloadedBytes)
                                },
                                style = numericType.labelMetric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCancelDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("Batalkan Unduhan", style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.ReadyToInstall -> {
                var needsPermission by remember(state.apkFile) {
                    mutableStateOf(!ApkInstallHelper.canRequestPackageInstalls(context))
                }
                var installFeedback by remember(state.apkFile) { mutableStateOf<String?>(null) }

                fun tryLaunchInstaller() {
                    if (ApkInstallHelper.canRequestPackageInstalls(context)) {
                        needsPermission = false
                        ApkInstallHelper.launchPackageInstaller(context, state.apkFile)
                            .onSuccess {
                                installFeedback = "Pemasang Android dibuka. Ketuk Perbarui atau Instal pada dialog sistem."
                            }
                            .onFailure { err ->
                                installFeedback = err.localizedMessage
                                    ?: "Gagal membuka pemasang sistem Android."
                            }
                    } else {
                        needsPermission = true
                        installFeedback = "Aktifkan izin \"Izinkan dari sumber ini\" untuk Valry terlebih dahulu."
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) {
                    val allowed = ApkInstallHelper.canRequestPackageInstalls(context)
                    needsPermission = !allowed
                    if (allowed) {
                        tryLaunchInstaller()
                    }
                }

                LaunchedEffect(state.installTriggerId, state.apkFile) {
                    if (state.installTriggerId > 0) {
                        tryLaunchInstaller()
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (needsPermission) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        valryColors.positiveContainer
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = if (needsPermission) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                valryColors.positive
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (needsPermission) {
                                    "Izin pemasangan diperlukan"
                                } else {
                                    "APK ${state.release.tagName} siap dipasang"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (needsPermission) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    valryColors.positive
                                },
                            )
                            Text(
                                text = installFeedback ?: if (needsPermission) {
                                    "Android meminta izin satu kali agar Valry bisa membuka pemasang pembaruan."
                                } else {
                                    "Berkas terverifikasi SHA-256 dan siap dipasang langsung."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (needsPermission && !ApkInstallHelper.canRequestPackageInstalls(context)) {
                            permissionLauncher.launch(ApkInstallHelper.createManageUnknownAppSourcesIntent(context))
                        } else {
                            tryLaunchInstaller()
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
                        text = if (needsPermission) {
                            "Izinkan & Pasang Sekarang"
                        } else {
                            "Pasang Sekarang (${state.release.tagName})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = { uriHandler.openUri(state.release.htmlUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buka Halaman Rilis", style = MaterialTheme.typography.labelLarge)
                }
            }

            is AppUpdateUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pembaruan gagal diproses",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val release = state.retryRelease
                        if (release != null) {
                            onDownloadUpdate(release)
                        } else {
                            onCheckUpdates()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("Coba Lagi", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { uriHandler.openUri(state.fallbackUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unduh Manual di Browser", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
