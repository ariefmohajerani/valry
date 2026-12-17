package com.valry.app.ui.settings

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.BuildConfig
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
import com.valry.app.core.designsystem.motion.tactilePress
import com.valry.app.core.designsystem.theme.ValryPreferencesController
import com.valry.app.core.designsystem.theme.ValryThemeMode
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.designsystem.theme.groupedItemShape
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.localizedLabel
import com.valry.app.core.i18n.pick
import com.valry.app.core.i18n.tr
import com.valry.app.core.util.ApkInstallHelper
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ThemeSettingsSheet(
    preferencesController: ValryPreferencesController,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
) {
    val prefs = preferencesController.preferences
    val lang = ValryThemeTokens.language
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ValryThemeMode.SYSTEM -> systemDark
        ValryThemeMode.LIGHT -> false
        ValryThemeMode.DARK -> true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = tr("Tema & Warna", "Theme & Colors"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Brightness6,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Mode Aplikasi", "App Theme"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            ExpressiveSegmentedControl(
                items = ValryThemeMode.entries,
                selectedItem = prefs.themeMode,
                onItemSelected = preferencesController.onSelectThemeMode,
                label = { it.localizedLabel(lang) },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic Color",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(
                                "Ambil warna dari wallpaper (Android 12+)",
                                "Match colors from wallpaper (Android 12+)",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = prefs.dynamicColorEnabled,
                        onCheckedChange = { next ->
                            preferencesController.onToggleDynamicColor(next)
                            onShowMessage(
                                if (next) {
                                    lang.pick("Dynamic Color diaktifkan", "Dynamic Color enabled")
                                } else {
                                    lang.pick(
                                        "Menggunakan palet ${prefs.accentSeed.label}",
                                        "Using ${prefs.accentSeed.label} palette",
                                    )
                                },
                            )
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ColorLens,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = tr("Accent Color", "Accent Color"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (prefs.dynamicColorEnabled) {
                            tr("Ketuk warna untuk memakai palet Valry", "Tap a color to apply Valry palette")
                        } else {
                            tr("Aktif: ${prefs.accentSeed.label}", "Active: ${prefs.accentSeed.label}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AccentSeedPickerRow(
                selectedSeed = prefs.accentSeed,
                dynamicColorActive = prefs.dynamicColorEnabled,
                isDark = isDark,
                onSelectSeed = { seed ->
                    if (prefs.dynamicColorEnabled) {
                        preferencesController.onToggleDynamicColor(false)
                    }
                    preferencesController.onSelectAccentSeed(seed)
                    onShowMessage(
                        lang.pick("Palet ${seed.label} diterapkan", "${seed.label} palette applied"),
                    )
                },
            )
        }

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassSettingsSheet(
    glassIntensity: Float,
    onUpdateGlassIntensity: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val glassPercent = (glassIntensity * 100f).roundToInt().coerceIn(0, 100)
    val glassModeLabel = when {
        glassIntensity < 0.35f -> tr("Frosted halus · Blur pekat", "Soft Frosted · Dense blur")
        glassIntensity <= 0.70f -> tr("Seimbang · Refraksi lembut", "Balanced · Soft refraction")
        else -> tr("Crystal Liquid · Refraksi & kilau tajam", "Crystal Liquid · Crisp refraction & shine")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Efek Liquid Glass", "Liquid Glass Effect"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = glassModeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$glassPercent%",
                style = ValryThemeTokens.numeric.titleMetric,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        val sliderState = rememberSliderState(
            value = glassIntensity,
        )
        LaunchedEffect(glassIntensity) {
            if (abs(sliderState.value - glassIntensity) > 0.005f) {
                sliderState.value = glassIntensity
            }
        }
        Slider(
            state = sliderState,
            onValueChange = { next ->
                sliderState.value = next
                onUpdateGlassIntensity(next)
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = lang.pick(
                        "Intensitas efek Liquid Glass $glassPercent persen",
                        "Liquid Glass intensity $glassPercent percent",
                    )
                },
        )

        val presets = listOf(
            "Frosted" to 0.22f,
            tr("Seimbang", "Balanced") to 0.52f,
            "Crystal" to 0.84f,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { (presetLabel, presetValue) ->
                val isActive = glassIntensity in (presetValue - 0.06f)..(presetValue + 0.06f)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isActive) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .tactilePress(
                            withHaptic = true,
                            onClick = { onUpdateGlassIntensity(presetValue) },
                        )
                        .semantics {
                            role = Role.RadioButton
                            selected = isActive
                            contentDescription = "Preset Liquid Glass $presetLabel"
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = presetLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        Text(
            text = tr(
                "Mengatur pembiasan optik dan transparansi dock navigasi serta tombol aksi mengambang.",
                "Controls optical refraction and translucency on the navigation dock and floating action buttons.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LanguageSettingsSheet(
    currentLanguage: ValryLanguage,
    onSelectLanguage: (ValryLanguage) -> Unit,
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
            text = tr("Pilih Bahasa", "Choose Language"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = tr(
                "Semua tab, tanggal, kategori bawaan, dan dialog langsung mengikuti pilihan ini.",
                "All tabs, dates, default categories, and sheets switch immediately.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val entries = ValryLanguage.entries
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            entries.forEachIndexed { index, languageOption ->
                val isSelected = languageOption == currentLanguage
                val shape = groupedItemShape(index, entries.size, outerRadius = 22.dp, innerRadius = 6.dp)
                val subtitle = when (languageOption) {
                    ValryLanguage.INDONESIAN -> tr(
                        "Tampilkan seluruh aplikasi dalam Bahasa Indonesia",
                        "Display the entire app in Indonesian",
                    )
                    ValryLanguage.ENGLISH -> tr(
                        "Tampilkan seluruh aplikasi dalam Bahasa Inggris",
                        "Display the entire app in English",
                    )
                }

                Surface(
                    shape = shape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .tactilePress(withHaptic = true, onClick = { onSelectLanguage(languageOption) })
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = languageOption.nativeLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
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
            Text(tr("Selesai", "Done"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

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
            text = tr("Profil Lokal", "Local Profile"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = tr(
                "Nama tampilan digunakan untuk sapaan di Beranda dan inisial profil. Fitur akun cloud akan hadir pada pembaruan mendatang.",
                "Display name is used for your Home greeting and avatar initial. Cloud account sync is coming in a future release.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Nama tampilan (opsional)", "Display name (optional)")) },
            placeholder = { Text(tr("Kosongkan untuk sapaan standar", "Leave empty for default greeting")) },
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
            Text(tr("Simpan Profil", "Save Profile"), style = MaterialTheme.typography.labelLarge)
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
        version = "v1.5.1",
        title = "Header Sticky Beranda, Privasi Beranimasi & Refresh Rate Adaptif",
        notes = listOf(
            "Menambahkan transisi scroll mulus pada kartu Pengeluaran & Pemasukan di Beranda agar menyusut lalu menempel sebagai sticky header ringkas di atas layar.",
            "Menghadirkan tombol mata privasi beranimasi di Beranda dan menyamakan animasi buka-tutup nominal di seluruh metrik Beranda (ringkasan, dompet, tren harian, donat kategori) dan Tab Dompet.",
            "Mengaktifkan dukungan refresh rate adaptif (90Hz / 120Hz / 144Hz / LTPO) mengikuti mode layar dan pengaturan perangkat serta tetap hemat saat Battery Saver aktif.",
            "Mengganti pemilih ganda Pengeluaran/Pemasukan di sheet transaksi dan kategori menjadi badge status kontekstual sesuai anak FAB Speed-Dial yang dipilih.",
        ),
    ),
    ReleaseLogEntry(
        version = "v1.5.0",
        title = "Nominal Merah, Liquid Glass Speed-Dial & Pengaturan Ringkas Bilingual",
        notes = listOf(
            "Menampilkan warna merah semantik untuk seluruh nominal pengeluaran harian dan angka aktif di form transaksi.",
            "Menyederhanakan pemilihan Kategori (dengan pengelompokan Pengeluaran/Pemasukan) dan Sumber Dompet menjadi 1 baris ringkas yang membuka sheet khusus.",
            "Mengupgrade seluruh tombol aksi mengambang dan pill Search menjadi Accent-Tinted Liquid Glass Haze 2.2.0 dengan tombol + Speed-Dial Pengeluaran/Pemasukan.",
            "Mengelompokkan menu Tab Pengaturan ke bottom sheet khusus serta menambahkan pilihan Bahasa Indonesia dan English aktif menyeluruh.",
        ),
    ),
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
            text = tr("Catatan Rilis Valry", "Valry Release Notes"),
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
            Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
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
    val lang = ValryThemeTokens.language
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
                text = tr("Pembaruan Aplikasi", "App Updates"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onCheckUpdates,
                enabled = state !is AppUpdateUiState.Checking && state !is AppUpdateUiState.Downloading,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = tr("Periksa Ulang", "Recheck"),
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
                        text = tr(
                            "Terpasang: Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            "Installed: Valry v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tr(
                            "Pembaruan v1.4.2+ memakai kunci rilis permanen sehingga data lokal tetap aman.",
                            "Updates since v1.4.2 use a permanent release key so local data upgrades in-place.",
                        ),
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
                                text = tr("Memeriksa rilis terbaru...", "Checking for latest release..."),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Menghubungi GitHub Releases untuk mengecek pembaruan APK.",
                                    "Contacting GitHub Releases to check for APK updates.",
                                ),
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
                                text = tr("Valry sudah versi terbaru", "Valry is up to date"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = valryColors.positive,
                            )
                            Text(
                                text = tr(
                                    "Rilis ${state.latestRelease.tagName} adalah versi paling baru di GitHub.",
                                    "Release ${state.latestRelease.tagName} is the latest version on GitHub.",
                                ),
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
                    Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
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
                                    text = tr("Tersedia ${release.tagName}", "Available ${release.tagName}"),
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
                        text = tr("Unduh & Pasang ($sizeLabel)", "Download & Install ($sizeLabel)"),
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
                    Text(tr("Buka Halaman Rilis", "Open Release Page"), style = MaterialTheme.typography.labelLarge)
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
                            text = tr(
                                "Mengunduh ${state.release.apkFileName}...",
                                "Downloading ${state.release.apkFileName}...",
                            ),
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
                                text = if (hasTotal) "$percent%" else tr("Mengunduh...", "Downloading..."),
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
                    Text(tr("Batalkan Unduhan", "Cancel Download"), style = MaterialTheme.typography.labelLarge)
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
                                installFeedback = lang.pick(
                                    "Pemasang Android dibuka. Ketuk Perbarui atau Instal pada dialog sistem.",
                                    "Android installer opened. Tap Update or Install in the system prompt.",
                                )
                            }
                            .onFailure { err ->
                                installFeedback = err.localizedMessage ?: lang.pick(
                                    "Gagal membuka pemasang sistem Android.",
                                    "Unable to launch the Android system installer.",
                                )
                            }
                    } else {
                        needsPermission = true
                        installFeedback = lang.pick(
                            "Aktifkan izin \"Izinkan dari sumber ini\" untuk Valry terlebih dahulu.",
                            "Enable \"Allow from this source\" for Valry first.",
                        )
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
                                    tr("Izin pemasangan diperlukan", "Install permission required")
                                } else {
                                    tr(
                                        "APK ${state.release.tagName} siap dipasang",
                                        "APK ${state.release.tagName} ready to install",
                                    )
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
                                    tr(
                                        "Android meminta izin satu kali agar Valry bisa membuka pemasang pembaruan.",
                                        "Android requires a one-time permission so Valry can launch updates.",
                                    )
                                } else {
                                    tr(
                                        "Berkas terverifikasi SHA-256 dan siap dipasang langsung.",
                                        "SHA-256 verified and ready for direct install.",
                                    )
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
                            tr("Izinkan & Pasang Sekarang", "Allow & Install Now")
                        } else {
                            tr("Pasang Sekarang (${state.release.tagName})", "Install Now (${state.release.tagName})")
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
                    Text(tr("Buka Halaman Rilis", "Open Release Page"), style = MaterialTheme.typography.labelLarge)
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
                                text = tr("Pembaruan gagal diproses", "Update failed"),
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
                    Text(tr("Coba Lagi", "Retry"), style = MaterialTheme.typography.labelLarge)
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
                    Text(tr("Unduh Manual di Browser", "Download Manually in Browser"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
