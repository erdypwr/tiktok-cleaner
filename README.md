<div align="center">

<h1><img src="docs/logo.svg" width="32" align="absmiddle" alt="Tiktok Cleaner Logo" /> Tiktok Cleaner</h1>

**Alat bantu Android untuk mengelola dan membersihkan daftar Mengikuti di aplikasi TikTok resmi secara otomatis**

![Version](https://img.shields.io/badge/versi-1.2.5-25F4EE?style=flat-square)
![Android](https://img.shields.io/badge/Android-7.0%2B-FE2C55?style=flat-square)
![License](https://img.shields.io/badge/lisensi-MIT-green?style=flat-square)

[Unduh APK](https://github.com/erdypwr/tiktok-cleaner/releases/latest) · [Cara Pakai](#cara-pakai-di-hp) · [Fitur Utama](#fitur-utama) · [Riwayat Versi](CHANGELOG.md) · [Lisensi](LICENSE)

</div>

---

Mendukung **TikTok Indonesia** (`com.ss.android.ugc.trill`) maupun **TikTok Global** (`com.zhiliaoapp.musically`). Aplikasi berjalan 100% lokal lewat Accessibility Service, dan izin internet hanya dipakai opsional untuk mengecek pembaruan versi

## Demo Aplikasi

https://github.com/user-attachments/assets/aad99897-2748-44ca-b55b-748637111b0c

## Cara Kerja

| Tahap | Yang Terjadi di Layar | Pengaman Otomatis |
| :--- | :--- | :--- |
| **1. Persiapan** | Atur target unfollow, jeda aman, dan Whitelist di aplikasi | Mode Simulasi aktif default agar aman untuk uji coba awal |
| **2. Mulai** | Buka TikTok > Profil > **Mengikuti**, lalu tekan **Mulai** di panel mengambang | Cek otomatis memastikan Anda berada di halaman daftar Mengikuti |
| **3. Pindai & Filter** | Aplikasi membaca nama akun dan tombol `Mengikuti` yang terlihat di layar | Akun di Whitelist atau berstatus **Teman** otomatis dilewati |
| **4. Eksekusi & Scroll** | Mengetuk `Mengikuti` (+ konfirmasi `Batal mengikuti` jika muncul), lalu scroll otomatis | Berhenti seketika jika muncul captcha, limit, atau keluar dari TikTok |

## Fitur Utama
- **Deteksi Langsung Tombol Mengikuti:** Mengetuk tombol `Mengikuti`, `Following`, atau `Teman` di sisi kanan daftar dan menangani pop-up konfirmasi secara otomatis
- **Target dan Kecepatan Fleksibel:** Target bebas (`0` untuk semua), tombol stepper `-` dan `+`, estimasi waktu selesai, serta 3 preset kecepatan (**Santai**, **Normal**, **Cepat**)
- **Whitelist dan Filter:** Mengecualikan akun berdasarkan nama tampilan atau `@username` (termasuk teks emoji, Arab, dan Jepang) serta opsi melewati akun **Teman**
- **Mode Scan & Checklist Manual:** Pindai daftar Mengikuti terlebih dahulu lalu pilih manual akun yang akan di-unfollow, serta opsi **Ingat Akun Dilewati**
- **Batas Sesi & Cooldown Aman:** Otomatis beristirahat **5 menit** setiap mencapai **125 akun** (dapat disesuaikan) agar lebih aman dari limit TikTok
- **Statistik Sesi & Total:** Memantau jumlah unfollow, dilewati, dan gagal secara *real-time* di layar utama maupun panel mengambang
- **Mode Simulasi:** Uji deteksi di layar TikTok tanpa melakukan unfollow asli
- **Panel Mengambang:** Kontrol `Mulai`, `Jeda`, `Stop`, mode mini kapsul, tombol kembali ke aplikasi, serta penyimpanan posisi geser terakhir
- **Cek Pembaruan In-App:** Memeriksa versi baru melalui `version.json` dan mengarahkan unduhan APK ke browser resmi GitHub Releases

## Cara Pakai di HP
1. Pasang APK rilis terbaru pada perangkat Android 7.0 atau lebih baru
2. Buka **Tiktok Cleaner**, lalu setujui dialog privasi
3. Ketuk kartu **Aksesibilitas** dan **Overlay** di bagian atas untuk mengaktifkan kedua izin
4. Atur jumlah target dan Whitelist, lalu biarkan **Mode Simulasi** aktif untuk percobaan pertama
5. Tekan **Simpan & Jalankan di TikTok**, buka Profil > tab **Mengikuti**, lalu tekan **Mulai** di panel mengambang

> [!NOTE]
> **Muncul tulisan "Aplikasi berbahaya diblokir"?**
> Tenang, itu bukan virus. Karena tidak rilis di Play Store, sistem **Play Protect** otomatis menahannya, peringatan ini wajar muncul saat memasang file APK dari GitHub. Supaya bisa langsung terpasang:
>
> - Buka **Google Play Store**, lalu tekan **foto profil** di pojok kanan atas.
> - Pilih **Play Protect**, lalu tekan ikon **⚙️** di pojok kanan atas.
> - Matikan **Pindai aplikasi dengan Play Protect**.
> - Coba pasang lagi APK **Tiktok Cleaner**. Setelah terpasang, **Play Protect**-nya bisa diaktifkan kembali.

<details>
<summary><b>Kendala Izin di Android 13+ atau HP Samsung? Klik untuk panduan</b></summary>

- **Android 13+ (Restricted settings):** Jika saklar Aksesibilitas tidak bisa digeser, buka **Pengaturan HP > Aplikasi > Tiktok Cleaner > ikon titik tiga di pojok kanan atas > Izinkan pengaturan terbatas**, lalu aktifkan kembali Aksesibilitas
- **HP Samsung (One UI):** Atur **Pengaturan > Aplikasi > Tiktok Cleaner > Baterai > Tidak dibatasi** agar layanan tidak dimatikan sistem saat berjalan di latar belakang

</details>

## Struktur Proyek

```text
tiktok-cleaner/
├── .github/
│   ├── ISSUE_TEMPLATE/       # Template laporan bug & permintaan fitur
│   ├── workflows/            # GitHub Actions CI & auto-release APK
│   └── PULL_REQUEST_TEMPLATE.md
├── app/
│   ├── src/main/             # Kode Kotlin, layout XML, resource, & manifest
│   └── src/test/             # Unit test (CleanerSettingsTest)
├── .gitignore                # Filter keystore, build outputs, & file lokal
├── CHANGELOG.md              # Catatan perubahan tiap versi
├── LICENSE                   # Lisensi MIT
├── README.md                 # Dokumentasi utama proyek
└── version.json              # Manifest versi untuk cek pembaruan in-app
```

## Lisensi
Proyek ini menggunakan lisensi [MIT](LICENSE)
