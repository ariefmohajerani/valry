package com.valry.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.theme.ValryThemeTokens
import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.i18n.tr

enum class LegalDocumentType {
    TERMS_OF_USE,
    PRIVACY_POLICY,
}

private data class LegalSection(
    val heading: String,
    val body: String,
)

@Composable
fun LegalDocumentSheet(
    documentType: LegalDocumentType,
    onClose: () -> Unit,
) {
    val lang = ValryThemeTokens.language
    val isTerms = documentType == LegalDocumentType.TERMS_OF_USE
    val sections = if (isTerms) termsSections(lang) else privacySections(lang)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = if (isTerms) Icons.Rounded.Gavel else Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(9.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTerms) {
                        tr("Ketentuan Penggunaan", "Terms of Use")
                    } else {
                        tr("Kebijakan Privasi", "Privacy Policy")
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr("Terakhir diperbarui: 17 Desember 2026", "Last updated: December 17, 2026"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            sections.forEach { section ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun termsSections(lang: ValryLanguage): List<LegalSection> {
    return if (lang == ValryLanguage.ENGLISH) {
        listOf(
            LegalSection(
                heading = "1. Acceptance and Purpose",
                body = "Valry is a personal financial ledger built to record daily income, expenses, wallet balances, categories, budgets, bills, and saving goals. By signing in or creating an account with Gmail, you agree to use the app responsibly for personal bookkeeping.",
            ),
            LegalSection(
                heading = "2. Account Eligibility and Gmail Login",
                body = "Access to cloud-synced Valry accounts currently requires a valid personal Gmail address (@gmail.com). Accounts must complete registration through Sign Up before using Login with Google. You are responsible for safeguarding access to your Google account and device.",
            ),
            LegalSection(
                heading = "3. Offline Recording and Cloud Synchronization",
                body = "Changes you record without an internet connection are cached locally in encrypted app storage (Room SQLite) and uploaded automatically to your private Cloud Firestore space once connectivity returns. Valry is provided as a personal tracking tool and is not licensed financial, tax, or investment advice.",
            ),
            LegalSection(
                heading = "4. Ownership and Portability",
                body = "You retain full ownership of every transaction, category, wallet, and planning goal you record. You may export your ledger to a CSV spreadsheet at any time in Tab Me, or sign out to remove cached workspace data from the device.",
            ),
        )
    } else {
        listOf(
            LegalSection(
                heading = "1. Persetujuan dan Tujuan Penggunaan",
                body = "Valry adalah aplikasi pencatat keuangan pribadi untuk mencatat pemasukan, pengeluaran harian, saldo dompet, kategori, anggaran, tagihan, dan tujuan tabungan. Dengan mendaftar atau masuk menggunakan akun Gmail, kamu menyetujui penggunaan aplikasi untuk pencatatan keuangan pribadi secara wajar.",
            ),
            LegalSection(
                heading = "2. Ketentuan Akun Gmail",
                body = "Pembuatan akun dan masuk ke sinkronisasi cloud Valry saat ini wajib menggunakan akun Gmail aktif (@gmail.com). Email harus didaftarkan melalui halaman Daftar (Sign Up) terlebih dahulu sebelum digunakan pada tombol Masuk dengan Google.",
            ),
            LegalSection(
                heading = "3. Mode Offline dan Sinkronisasi Cloud",
                body = "Setiap transaksi, dompet, kategori, dan perencanaan yang dibuat saat internet mati disimpan lebih dulu di database lokal perangkat (Room SQLite), lalu disinkronkan otomatis ke ruang Cloud Firestore pribadimu begitu internet kembali tersedia. Valry adalah alat bantu catat mandiri dan bukan saran investasi atau pajak profesional.",
            ),
            LegalSection(
                heading = "4. Kepemilikan Data dan Ekspor",
                body = "Seluruh catatan transaksi dan perencanaan sepenuhnya milikmu. Kamu bebas mengekspor semua transaksi ke berkas CSV kapan saja melalui Tab Me, serta keluar dari akun untuk membersihkan cache data lokal di perangkat.",
            ),
        )
    }
}

private fun privacySections(lang: ValryLanguage): List<LegalSection> {
    return if (lang == ValryLanguage.ENGLISH) {
        listOf(
            LegalSection(
                heading = "1. Data Collected",
                body = "When you sign in with Google, Valry stores your Firebase UID, Gmail address, profile display name, Google profile photo URL, and the financial ledger items you choose to create (categories, wallets, transactions, budgets, bills, and goals).",
            ),
            LegalSection(
                heading = "2. How Your Data Is Stored",
                body = "Financial records are stored locally on your phone in Room SQLite for instant offline access and synced to Cloud Firestore under your unique account path (/users/{uid}). Strict Firestore rules restrict read and write access solely to your authenticated UID.",
            ),
            LegalSection(
                heading = "3. Zero Ads and Zero Analytics Trackers",
                body = "Valry does not embed third-party ad networks, behavioral tracking SDKs, or credit-scoring brokers. Your spending history is never sold, shared, or scanned for advertising.",
            ),
            LegalSection(
                heading = "4. External Network Connections",
                body = "Internet connections are used only for Google Sign-In via Firebase Authentication, syncing your ledger with Cloud Firestore, loading your cached Google profile image, and checking optional app updates on GitHub Releases.",
            ),
            LegalSection(
                heading = "5. Your Control",
                body = "You can hide balances visually using Privacy Mode, customize your display nickname at any time, export your ledger to CSV, or sign out in Tab Me to wipe locally cached records from the device.",
            ),
        )
    } else {
        listOf(
            LegalSection(
                heading = "1. Data yang Dikumpulkan",
                body = "Saat masuk dengan Google, Valry menyimpan Firebase UID, alamat Gmail, nama panggilan profil, URL foto profil Google, serta catatan keuangan yang kamu input sendiri (kategori, dompet, transaksi, anggaran, tagihan, dan tujuan tabungan).",
            ),
            LegalSection(
                heading = "2. Penyimpanan Lokal dan Cloud Firestore",
                body = "Data catatan tersimpan di penyimpanan lokal Room SQLite agar aplikasi tetap lancar saat offline dan disinkronkan ke Cloud Firestore pada jalur akun pribadimu (/users/{uid}). Aturan keamanan Firestore membatasi akses baca dan tulis hanya untuk UID milikmu.",
            ),
            LegalSection(
                heading = "3. Bebas Iklan dan Pelacak",
                body = "Valry tidak menggunakan SDK iklan, pelacak perilaku pihak ketiga, atau broker data. Riwayat pengeluaranmu tidak pernah dijual, dibagikan, atau dipindai untuk iklan.",
            ),
            LegalSection(
                heading = "4. Penggunaan Koneksi Internet",
                body = "Akses internet hanya dipakai untuk autentikasi Google melalui Firebase Auth, sinkronisasi data ke Cloud Firestore, memuat foto profil Gmail ke cache lokal, serta memeriksa pembaruan aplikasi di GitHub Releases saat kamu memintanya.",
            ),
            LegalSection(
                heading = "5. Kontrol Penuh di Tanganmu",
                body = "Kamu dapat menyembunyikan nominal layar lewat tombol mata privasi, mengganti nama panggilan kapan saja, mengekspor data ke CSV, atau keluar akun di Tab Me untuk menghapus salinan cache lokal di HP.",
            ),
        )
    }
}
