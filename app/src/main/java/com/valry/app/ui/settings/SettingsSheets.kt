package com.valry.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
