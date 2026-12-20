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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.valry.app.core.designsystem.component.ExpressiveSegmentedControl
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
    var activeDoc by remember(documentType) { mutableStateOf(documentType) }
    val isTerms = activeDoc == LegalDocumentType.TERMS_OF_USE
    val sections = if (isTerms) termsSections(lang) else privacySections(lang)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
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
                    text = tr("Ketentuan & Privasi", "Terms & Privacy"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr("Terakhir diperbarui: 18 Desember 2026", "Last updated: December 18, 2026"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val termsLabel = tr("Ketentuan", "Terms")
        val privacyLabel = tr("Privasi", "Privacy")
        ExpressiveSegmentedControl(
            items = listOf(LegalDocumentType.TERMS_OF_USE, LegalDocumentType.PRIVACY_POLICY),
            selectedItem = activeDoc,
            onItemSelected = { activeDoc = it },
            label = { doc ->
                if (doc == LegalDocumentType.TERMS_OF_USE) termsLabel else privacyLabel
            },
            modifier = Modifier.fillMaxWidth(),
        )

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
                body = "Valry is a personal financial ledger built to record daily income, expenses, wallet balances, categories, budgets, bills, and saving goals. By using Guest Mode or signing in with Gmail, you agree to use the app responsibly for personal bookkeeping.",
            ),
            LegalSection(
                heading = "2. Guest Mode and Google Account Sync",
                body = "You may explore Valry in Guest Mode without creating a cloud account. Guest Mode records stay locally on your current device and will not carry over if you switch phones, reset the device, or uninstall the app. Connecting a valid personal Gmail address (@gmail.com) lets you back up and optionally migrate existing local Guest records to Cloud Firestore.",
            ),
            LegalSection(
                heading = "3. Offline Recording and Cloud Synchronization",
                body = "Changes you record without an internet connection are cached locally in app storage (Room SQLite) and uploaded automatically to your private Cloud Firestore space once signed in and online. Valry is provided as a personal tracking tool and is not licensed financial, tax, or investment advice.",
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
                body = "Valry adalah aplikasi pencatat keuangan pribadi untuk mencatat pemasukan, pengeluaran harian, saldo dompet, kategori, anggaran, tagihan, dan tujuan tabungan. Dengan memakai Mode Tamu atau masuk menggunakan akun Gmail, kamu menyetujui penggunaan aplikasi untuk pencatatan keuangan pribadi secara wajar.",
            ),
            LegalSection(
                heading = "2. Mode Tamu dan Akun Gmail",
                body = "Kamu dapat mencoba Valry lewat Mode Tamu tanpa mendaftar akun cloud terlebih dahulu. Data Mode Tamu hanya disimpan di HP saat ini dan tidak akan terbawa jika pindah perangkat, reset HP, atau menghapus aplikasi. Saat siap, menghubungkan akun Gmail aktif (@gmail.com) memungkinkan pencadangan serta opsi membawa catatan Mode Tamu ke Cloud Firestore.",
            ),
            LegalSection(
                heading = "3. Mode Offline dan Sinkronisasi Cloud",
                body = "Setiap transaksi, dompet, kategori, dan perencanaan yang dibuat saat internet mati disimpan lebih dulu di database lokal perangkat (Room SQLite), lalu disinkronkan otomatis ke ruang Cloud Firestore pribadimu begitu akun terhubung dan internet kembali tersedia. Valry adalah alat bantu catat mandiri dan bukan saran investasi atau pajak profesional.",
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
                body = "In Guest Mode, Valry does not send your ledger or personal identity to any cloud server; records remain strictly on your device. When you sign in with Google, Valry stores your Firebase UID, Gmail address, profile display name, Google profile photo URL, and your chosen ledger items.",
            ),
            LegalSection(
                heading = "2. How Your Data Is Stored",
                body = "Financial records are stored locally on your phone in Room SQLite for instant offline access and synced to Cloud Firestore under your unique account path (/users/{uid}) only after you connect Google. Strict Firestore rules restrict read and write access solely to your authenticated UID.",
            ),
            LegalSection(
                heading = "3. Zero Ads and Zero Analytics Trackers",
                body = "Valry does not embed third-party ad networks, behavioral tracking SDKs, or credit-scoring brokers. Your spending history is never sold, shared, or scanned for advertising.",
            ),
            LegalSection(
                heading = "4. Optional Payment Notification Detection",
                body = "If you explicitly enable Capture from Notifications (off by default) and grant Android Notification Access (BIND_NOTIFICATION_LISTENER_SERVICE), Valry reads only notifications from the bank or e-wallet apps you select to prepare local transaction drafts. Personal chats, OTP SMS, and promos are ignored. Parsing runs 100% on-device and raw notification text is never sent to any server or AI service.",
            ),
            LegalSection(
                heading = "5. External Network Connections",
                body = "Internet connections are used only for Google Sign-In via Firebase Authentication, syncing your ledger with Cloud Firestore, optional Deep Gemini Analysis requests, loading your cached Google profile image, and checking optional app updates on GitHub Releases.",
            ),
            LegalSection(
                heading = "6. Your Control",
                body = "You can hide balances visually using Privacy Mode, customize your display nickname at any time, choose whether to carry over Guest data when connecting Google, revoke notification access at any time, export your ledger to CSV or JSON, or sign out in Tab Me.",
            ),
        )
    } else {
        listOf(
            LegalSection(
                heading = "1. Data yang Dikumpulkan",
                body = "Dalam Mode Tamu, Valry tidak mengirim identitas maupun catatan keuanganmu ke server cloud; seluruh data tersimpan lokal di HP. Saat masuk dengan Google, Valry menyimpan Firebase UID, alamat Gmail, nama panggilan profil, URL foto profil Google, serta catatan keuangan yang kamu input.",
            ),
            LegalSection(
                heading = "2. Penyimpanan Lokal dan Cloud Firestore",
                body = "Data catatan tersimpan di penyimpanan lokal Room SQLite agar aplikasi tetap lancar saat offline dan hanya disinkronkan ke Cloud Firestore (/users/{uid}) setelah kamu menghubungkan akun Google. Aturan keamanan Firestore membatasi akses baca dan tulis hanya untuk UID milikmu.",
            ),
            LegalSection(
                heading = "3. Bebas Iklan dan Pelacak",
                body = "Valry tidak menggunakan SDK iklan, pelacak perilaku pihak ketiga, atau broker data. Riwayat pengeluaranmu tidak pernah dijual, dibagikan, atau dipindai untuk iklan.",
            ),
            LegalSection(
                heading = "4. Deteksi Notifikasi Pembayaran Opsional",
                body = "Jika kamu secara sadar mengaktifkan Catat dari Notifikasi (mati secara default) dan memberi izin Akses Notifikasi Android (BIND_NOTIFICATION_LISTENER_SERVICE), Valry hanya membaca notifikasi dari aplikasi bank atau e-wallet yang kamu centang untuk membuat draft transaksi lokal. Chat pribadi, SMS OTP, dan promo diabaikan. Pemrosesan berjalan 100% di perangkat dan teks notifikasi mentah tidak pernah dikirim ke server atau layanan AI mana pun.",
            ),
            LegalSection(
                heading = "5. Penggunaan Koneksi Internet",
                body = "Akses internet hanya dipakai untuk autentikasi Google melalui Firebase Auth, sinkronisasi data ke Cloud Firestore, analisis opsional Deep Gemini Analysis, memuat foto profil Gmail ke cache lokal, serta memeriksa pembaruan aplikasi di GitHub Releases saat kamu memintanya.",
            ),
            LegalSection(
                heading = "6. Kontrol Penuh di Tanganmu",
                body = "Kamu dapat menyembunyikan nominal layar lewat tombol mata privasi, mengganti nama panggilan kapan saja, memilih membawa atau membersihkan data Tamu saat login Google, mencabut izin akses notifikasi kapan saja, mengekspor data ke CSV atau JSON, atau keluar akun di Tab Me.",
            ),
        )
    }
}
