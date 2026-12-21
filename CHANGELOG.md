# Changelog

Riwayat pembaruan resmi **Tiktok Cleaner** beserta daftar fitur baru dan perbaikan di tiap versi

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
