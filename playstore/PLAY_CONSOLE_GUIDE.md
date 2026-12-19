# Panduan Submit Valry ke Google Play Console (Closed Testing — 12 Tester / 14 Hari)

Panduan ini disusun khusus untuk rilis **Valry v1.9.4** (`versionCode = 24`, package `com.valry.app`, flavor `playstore`).

---

## Ringkasan File & Tautan Penting

| Kebutuhan | Lokasi / URL |
| :--- | :--- |
| **Bundle Play Store (`.aab`)** | https://github.com/ariefmohajerani/valry/releases/download/v1.9.4/valry-v1.9.4-playstore.aab |
| **Ikon Aplikasi (`512×512`)** | `playstore/valry-playstore-icon-512.png` |
| **Feature Graphic (`1024×500`)** | `playstore/feature-graphic-1024x500.png` |
| **Halaman Utama Docs** | `https://ariefmohajerani.github.io/valry/` |
| **URL Kebijakan Privasi** | `https://ariefmohajerani.github.io/valry/privacy-policy.html` |
| **URL Hapus Akun & Data** | `https://ariefmohajerani.github.io/valry/account-deletion.html` |
| **Email Kontak Developer** | `akhmadariefm145@gmail.com` |

---

## Langkah 0 — Aktifkan GitHub Pages

1. Setelah perubahan folder `docs/` sudah di-merge/push ke branch `main`, buka repositori `https://github.com/ariefmohajerani/valry`.
2. Masuk ke **Settings → Pages**.
3. Pada bagian **Build and deployment → Source**, pilih **Deploy from a branch**.
4. Pilih Branch **`main`** dan folder **`/docs`**, lalu klik **Save**.
5. Tunggu 1–2 menit, lalu buka dua URL ini di browser untuk memastikan tampil normal (tidak 404):
   - `https://ariefmohajerani.github.io/valry/privacy-policy.html`
   - `https://ariefmohajerani.github.io/valry/account-deletion.html`

---

## Langkah 1 — Buat Aplikasi Baru di Google Play Console

1. Buka [Google Play Console](https://play.google.com/console) dan masuk dengan akun developer kamu.
2. Klik **Create app**.
3. Isi detail awal:
   - **App name:** `Valry`
   - **Default language:** `Indonesian (id)` (nanti bahasa Inggris ditambahkan sebagai terjemahan)
   - **App or game:** `App`
   - **Free or paid:** `Free`
4. Centang pernyataan **Developer Program Policies** dan **US export laws**, lalu klik **Create app**.

---

## Langkah 2 — Isi Main Store Listing (Siap Copy-Paste)

Masuk ke **Grow users → Store presence → Main store listing**.

### Bahasa Indonesia (`id`) — Default
- **App name** *(maks. 30 karakter)*:
  ```text
  Valry
  ```
- **Short description** *(maks. 80 karakter — 73 karakter)*:
  ```text
  Catat pemasukan, pengeluaran, dompet, dan anggaran harian secara offline.
  ```
- **Full description** *(maks. 4.000 karakter)*:
  ```text
  Valry adalah aplikasi pencatat keuangan pribadi Android yang bekerja langsung secara offline menggunakan penyimpanan lokal (Room SQLite) dengan opsi sinkronisasi Cloud Firestore melalui akun Google.

  Fitur Utama:
  - Mode Tamu & Sinkronisasi Google Opsional: Mulai mencatat langsung lewat Mode Tamu di perangkat, atau hubungkan akun Gmail untuk mencadangkan dan menyinkronkan data ke cloud. Saat naik ke akun Google, kamu bisa memilih membawa catatan lokal atau memulai bersih.
  - Beranda & Ringkasan Arus Kas: Pantau arus kas untuk periode Hari Ini, 7 Hari, Bulan Ini, dan 3 Bulan dengan pilihan fokus Pengeluaran, Pemasukan, atau Total (Pemasukan dikurangi Pengeluaran), grafik tren, dan breakdown kategori.
  - Smart Insight Lokal & Deep Gemini Analysis: Insight harian berjalan langsung di perangkat tanpa kuota API dan tetap bekerja offline. Saat diperlukan, analisis lanjutan opsional tersedia menggunakan ringkasan agregat singkat dengan cadangan lokal bila sedang offline.
  - Riwayat Transaksi & Pencarian Cepat: Catatan dikelompokkan per tanggal dengan total bersih harian, filter multi-kategori, periode, dan dompet, pencarian cepat, serta geser untuk menghapus dengan opsi urungkan (undo).
  - Multi-Dompet dengan Penjaga Saldo: Kelola uang tunai, rekening bank, dan e-wallet. Sistem menjaga agar saldo dompet tidak turun di bawah Rp 0 saat mencatat transaksi, transfer, atau membayar tagihan. Termasuk alur tutup dompet dengan opsi transfer sisa saldo atau arsip.
  - Perencanaan Bulanan: Atur anggaran per kategori, pantau jadwal tagihan bulanan, dan catat progres tujuan tabungan dalam satu halaman.
  - Privasi & Kontrol Data: Sembunyikan nominal layar kapan saja lewat mode privasi, atur pengingat pencatatan harian sesuai jam pilihanmu, ekspor seluruh transaksi ke CSV, atau hapus seluruh riwayat transaksi dari Tab Me.

  Privasi & Transparansi:
  - Bebas iklan dan bebas pelacak perilaku pihak ketiga.
  - Valry adalah alat pencatatan mandiri, bukan layanan perbankan, dompet digital penyimpan uang sungguhan, pinjaman, atau penasihat investasi berlisensi.
  - Tidak terhubung ke rekening bank maupun membaca SMS transaksi.
  ```

### English (`en-US`) — Tambahkan lewat *Manage translations*
- **App name:**
  ```text
  Valry
  ```
- **Short description** *(max 80 chars — 76 chars)*:
  ```text
  Log daily income, expenses, wallets, and budgets offline with optional sync.
  ```
- **Full description:**
  ```text
  Valry is an offline-first Android personal finance ledger backed by local Room SQLite storage with optional Google-authenticated Cloud Firestore sync.

  Key Features:
  - Guest Mode & Optional Google Sync: Start logging immediately on your device in Guest Mode, or connect a Gmail account to back up and sync records to the cloud. When upgrading to Google, choose whether to carry over local data or start clean.
  - Home Cashflow Summary: Track Today, 7 Days, Month, and 3 Months across Expenses, Income, and Total (Income minus Expenses) with trend charts and category breakdowns.
  - On-Device Smart Insight & Optional Deep Gemini Analysis: Daily insights run locally without API calls and work offline. When requested, optional deeper analysis summarizes compact aggregated figures with a local fallback when offline.
  - Searchable Transaction History: Daily grouped entries with signed net daily headers, multi-category, period, and wallet filters, quick search, and swipe-to-delete with undo.
  - Multi-Wallet Management with Non-Negative Guard: Track cash, bank accounts, and e-wallets. Built-in validation keeps wallet balances at or above Rp 0 across transactions, transfers, and bill payments, with balance-transfer closure and archiving.
  - Monthly Planning: Manage category budgets, recurring bill schedules, and saving goal progress in one place.
  - Privacy & Portability: Mask on-screen balances anytime, schedule custom daily logging reminders, export transactions to CSV, or clear transaction history from Tab Me.

  Privacy & Transparency:
  - Zero ads and zero third-party behavioral tracking SDKs.
  - Valry is a manual bookkeeping tool, not a bank, stored-value digital wallet, lending service, or licensed investment advisor.
  - Does not connect to bank accounts or read SMS messages.
  ```

### Checklist Aset Grafis
- [x] **App icon (`512×512` PNG, tanpa alpha berlebihan):** `playstore/valry-playstore-icon-512.png`
- [x] **Feature graphic (`1024×500` 24-bit RGB PNG, tanpa alpha):** `playstore/feature-graphic-1024x500.png`
- [ ] **Phone screenshots (min. 2, saran 4–6 layar, rasio 16:9 atau 9:16):** Ambil langsung dari HP/emulator menggunakan build `playstore` (misalnya: Beranda, Transaksi, Dompet, Perencanaan, dan Tab Me). Pastikan tidak ada data sensitif/pribadi di screenshot — gunakan Mode Tamu + data sampel.

### Contact Details di Store Settings
Masuk ke **Grow users → Store presence → Store settings**:
- **App category:** `Finance`
- **Email address:** `akhmadariefm145@gmail.com`
- **Website (opsional):** `https://ariefmohajerani.github.io/valry/`

---

## Langkah 3 — Isi Semua Formulir *App Content*

Masuk ke **Policy and programs → App content** dan selesaikan setiap bagian:

### 1. Privacy policy
Tempel URL publik:
```text
https://ariefmohajerani.github.io/valry/privacy-policy.html
```

### 2. App access
Pilih: **`All or some functionality is restricted`** → lalu klik **Add instructions** (atau jika seluruh fitur inti dianggap terbuka via Guest Mode, tetap beri instruksi jelas agar reviewer Google tidak bingung di layar login):
- **Name:** `Guest Mode (No Login Required)`
- **Username / Email:** *(kosongkan)*
- **Password:** *(kosongkan)*
- **Any other instructions:**
  ```text
  Valry supports full offline testing without creating an account. On the welcome screen, tap "Masuk sebagai Tamu" (or "Continue as Guest") to access every core screen immediately (Home, Transactions, Wallets, Planning, and Tab Me). Sample data can be loaded directly from the Home screen in Guest Mode. Google Sign-In is optional for cloud sync only.
  ```

### 3. Ads
Pilih: **`No, my app does not contain ads`**.

### 4. Content rating (IARC)
- Masukkan email developer: `akhmadariefm145@gmail.com`
- Pilih kategori: **`Utility, Productivity, Communication, or Other`**
- Jawab **`No`** untuk semua pertanyaan terkait kekerasan, konten dewasa, bahasa kasar, zat terlarang, perjudian, pembelian item digital, berbagi lokasi presisi, dan interaksi antar-pengguna.
- Klik **Save → Submit**.

### 5. Target audience and content
- **Target age group:** Pilih **`18 and over`** (atau **`13–15, 16–17, 18 and over`**). **Jangan** centang kelompok di bawah 13 tahun kecuali aplikasi memang ditujukan khusus untuk anak-anak.
- **Appeal to children:** `No`.

### 6. News, COVID-19, Government, & Health Apps
- **News apps:** `No`
- **Government apps:** `No`
- **Health apps:** `My app does not have any health features`

### 7. Financial features
Valry hanya mencatat data keuangan secara manual oleh pengguna — **tidak** memproses uang sungguhan, tidak memberi pinjaman, bukan bank/dompet digital penyimpan dana, bukan trading/kripto, dan bukan penasihat investasi berlisensi.
- Pilih: **`My app doesn't provide any financial features`** *(jika opsi di Play Console hanya mencantumkan layanan finansial berlisensi seperti personal loans, banking, crypto, money transfer, atau investment advice)*.
- Pastikan di Store Listing jelas tertulis bahwa Valry adalah alat pencatat keuangan manual (*personal expense tracker / ledger*).

### 8. Data safety
Ikuti tabel jawaban ini agar konsisten dengan kode Valry (`Room`, `Firebase Auth`, `Cloud Firestore`, `Firebase AI Logic`, `Play Integrity`):

- **Does your app collect or share any of the required user data types?** → **`Yes`**
- **Is all of the user data collected by your app encrypted in transit?** → **`Yes`** (HTTPS/TLS)
- **Do you provide a way for users to request that their data is deleted?** → **`Yes`**
  - **Delete account URL:** `https://ariefmohajerani.github.io/valry/account-deletion.html`
- **Does your app allow users to create an account?** → **`Yes`** (login Google/Gmail opsional via Firebase Auth)

Pilih tipe data berikut (semua **Collected**, **Not Shared** ke pihak ketiga untuk iklan/pelacakan):

| Kategori | Tipe Data | Collected? | Shared? | Opsional? | Tujuan (Purpose) |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Personal info** | Name (nama tampilan profil) | Yes | No | Yes *(hanya jika login Google)* | App functionality, Account management |
| **Personal info** | Email address (Gmail) | Yes | No | Yes *(hanya jika login Google)* | App functionality, Account management |
| **Personal info** | User IDs (Firebase UID) | Yes | No | Yes *(hanya jika login Google)* | App functionality, Account management |
| **Financial info** | Other financial info *(catatan transaksi/saldo input manual)* | Yes | No | Yes *(hanya tersinkronisasi jika login Google; Mode Tamu tetap lokal di perangkat)* | App functionality |
| **App info and performance** | Diagnostics / App integrity *(Firebase App Check & Play Integrity)* | Yes | No | No | Fraud prevention, security, and compliance |

> *Catatan foto profil Google:* URL foto profil disimpan untuk `Account management` / `App functionality` bila kamu memilih mendeklarasikannya di bawah **Photos and videos** atau cukup dicakup sebagai metadata profil Google sesuai pertanyaan aktif Play Console. Pastikan **tidak ada** data yang dicentang untuk **Advertising or marketing** maupun **Analytics**.

### 9. Advertising ID
- **Does your app use advertising ID?** → **`No`**.

---

## Langkah 4 — Upload `.aab` ke Closed Testing & Ambil Link Beta Test

1. Download **`valry-v1.9.4-playstore.aab`** dari halaman GitHub Releases:
   `https://github.com/ariefmohajerani/valry/releases/download/v1.9.4/valry-v1.9.4-playstore.aab`
2. Di Play Console, buka **Test and release → Testing → Closed testing**.
3. Di jalur **Closed testing - Alpha** (atau buat track baru), klik **Manage track → Create new release**.
4. Jika muncul prompt **Play App Signing**, biarkan Google mengelola kunci tanda tangan distribusi (**Use Google-generated key** / ikuti default Play Console). File `.aab` dari GitHub Releases sudah ditandatangani dengan keystore upload resmi kamu.
5. Drag & drop file `valry-v1.9.4-playstore.aab`.
6. Isi **Release name:** `1.9.4 (24)`.
7. Isi **Release notes**:
   ```xml
   <id>
   Rilis pengujian tertutup awal Valry v1.9.4:
   - Mode Tamu lokal & sinkronisasi opsional akun Google (Cloud Firestore)
   - Beranda 4 blok ringkas dengan Smart Insight lokal & Deep Gemini Analysis opsional
   - Riwayat transaksi dengan ringkasan nominal bersih harian & filter lengkap
   - Multi-dompet dengan penjaga saldo non-negatif & arsip dompet
   - Perencanaan anggaran, tagihan, tujuan tabungan, dan ekspor CSV
   </id>
   <en-US>
   Initial Valry v1.9.4 closed testing release:
   - Local Guest Mode and optional Google Cloud Firestore sync
   - Streamlined 4-block Home with on-device Smart Insight and optional Deep Gemini Analysis
   - Transaction history with signed net daily headers and full filtering
   - Multi-wallet tracking with non-negative balance guard and wallet archive
   - Monthly budgets, bills, saving goals, and CSV export
   </en-US>
   ```
8. Klik **Next → Save**. (Jika ada peringatan minor seperti *deobfuscation file* opsional, kamu bisa lanjut atau unggah mapping R8 bila tersedia.)

### Tambahkan Minimal 12 Tester
1. Masih di halaman **Closed testing**, buka tab **Countries / regions**, tambahkan **Indonesia** (dan negara lain bila perlu).
2. Buka tab **Testers**.
3. Pilih salah satu metode:
   - **Email lists:** Klik **Create email list**, beri nama mis. `Valry Beta 1`, masukkan minimal **12 alamat Gmail** tester (disarankan 14–16 agar aman jika ada yang keluar di tengah jalan), lalu **Save changes** dan centang list tersebut.
   - **Google Groups:** Lebih fleksibel bila tester terus bertambah; masukkan alamat Google Group kamu.
4. Klik **Save**.

### Kirim ke Review & Ambil Link Beta Test
1. Buka menu **Publishing overview**, lalu klik **Send changes for review**.
2. Tunggu status review Google Play selesai (biasanya beberapa jam hingga 1–3 hari kerja untuk rilis pertama).
3. Setelah status menjadi **Available to selected testers**, kembali ke **Closed testing → Manage track → Testers**.
4. Di bagian **How testers join your test**, salin link:
   - **Join on the web** (untuk dibuka dari browser mana pun)
   - **Join on Android** (langsung membuka halaman Play Store di HP Android)
5. Bagikan link tersebut kepada minimal 12 tester. Pastikan mereka:
   - Klik **Become a tester / Accept invite** (status *opt-in*).
   - Mengunduh dan memasang aplikasi Valry dari link Play Store tersebut.
   - Mempertahankan status *opt-in* (tidak uninstall / keluar program) selama **14 hari berturut-turut** agar tombol **Apply for production** terbuka.
