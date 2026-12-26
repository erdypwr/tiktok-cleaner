# Changelog

Riwayat pembaruan resmi **Tiktok Cleaner** beserta daftar fitur baru dan perbaikan di tiap versi

## [1.2.5] - 2026-12-26
### Ditambahkan
- **Mode Scan & Checklist Manual:** Pindai daftar Mengikuti terlebih dahulu, lalu pilih akun mana saja yang ingin di-unfollow sebelum eksekusi
- **Ingat Akun yang Dilewati:** Opsi menyimpan riwayat akun yang dilewati agar tidak dipindai ulang di sesi berikutnya
- **Statistik Sesi & Total:** Pelacakan jumlah unfollow, dilewati, dan gagal secara langsung di aplikasi maupun panel mengambang
- **Demo Aplikasi Landscape:** Penambahan preview demo `1280×720` (GIF & MP4 dengan voiceover) pada `README.md`

### Diubah
- Mengubah default batas sesi cooldown menjadi **125 akun** dengan durasi istirahat **5 menit**

### Diperbaiki
- Mengarahkan unduhan pembaruan ke browser (`GitHub Releases`) dan menghapus izin `REQUEST_INSTALL_PACKAGES` untuk mengurangi blokir Play Protect
- Menambahkan *fallback* signing ke debug keystore di `build.gradle.kts` saat secrets keystore rilis belum diatur agar APK selalu ter-sign dan bisa diinstal
- Memperbaiki path lampiran debug APK (`Tiktok-Cleaner-debug.apk`) pada workflow GitHub Release

## [1.1.0] - 2026-12-22
### Ditambahkan
- Deteksi langsung tombol **Mengikuti** / **Following** / **Teman** di layar daftar Mengikuti TikTok (menggantikan alur lama tombol More `...`)
- Deteksi otomatis halaman aktif (berhenti aman jika keluar dari TikTok atau halaman Mengikuti)
- Tampilan Material 3 gelap baru dengan *Hero Card*, *Segmented Button* urutan proses, *Sticky Bottom Bar*, tombol `⚙` & `✕` pada panel mengambang, serta *Adaptive Icon* baru
- Preset kecepatan jeda (**Santai**, **Normal**, **Cepat**), estimasi waktu selesai otomatis, dan peringatan jeda `< 4` detik
- Fitur **Cek Pembaruan In-App** via `version.json` / GitHub Releases dengan progress bar unduhan dan dialog *Apa yang Baru*
- Dialog **Privasi & Ketentuan Penggunaan** saat pertama kali membuka aplikasi
- GitHub Actions CI & auto-release, template issue, dan unit test `CleanerSettingsTest`

### Diperbaiki
- Urutan pembacaan baris `flattenNodes` (BFS) & normalisasi Unicode (emoji, Arab, Jepang) pada ekstraksi nama dan Whitelist
- Penanganan nama tampilan kembar, penyimpanan posisi panel mengambang, dan pembersihan referensi view saat panel ditutup
- Perbaikan jarak & kecepatan scroll (`44%` tinggi layar) agar tidak ada baris yang terlewat saat scroll
- `android:allowBackup="false"` dan pemindahan kredensial keystore ke environment variable

## [1.0.0] - 2026-12-21
- Rilis awal berbasis Accessibility Service & Floating Overlay untuk manajemen daftar pengikut TikTok
