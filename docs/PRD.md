# Product Requirement Document (PRD) — Al-Qur'an Pro (Migrasi Yasin)

## 1. Identitas Aplikasi
- **Nama Aplikasi:** Al-Qur'an Pro
- **Package Name:** com.alquran.pro (sama dengan APK web lama, update seamless tanpa uninstall — update.json repo web)
- **Version:** 11.2.21 (versionCode 31; cluster menu Tahlil lengkap 1:1 web — lihat docs/STATE.md)
- **Min SDK / Target SDK:** 26 / 36
- **Arsitektur:** Single-Activity, Jetpack Compose Material3. Data -> ViewModel (StateFlow) -> UI.
- **Sumber desain:** Sahalarbani/yasin (web WebView) -> Kotlin native 1:1. Token persis di `~/workspace/yasin-migration/DESIGN-TOKENS.md`. JANGAN redesign.

## 2. Lingkup Migrasi (Per Bagian)
- **Bagian 1 — Home saja (ini):** HomeHero, QuickStrip, section MENU UTAMA, AppGrid 2 kolom 9 tile, Bottom Tab Bar 5 item, TopBar navbar. Default dark mode.
- **Bagian 2a — In-App Update (selesai, v11.2.14, ROMBAK dari update.json):** deteksi via GitHub Releases API arbdevai/yasin-compose (tag SemVer numerik, aset per ABI), panel Log Pembaruan 1:1 web, izin install di popup awal, download OkHttp streaming ke .part + verifikasi 4 lapis isApkValid(), install via FileProvider. update.json TIDAK dipakai lagi.
- **Bagian 2 (selesai, v11.2.15):** Al-Qur'an (daftar 114 surah Equran.id + detail ayat + tafsir + audio murottal per ayat + bookmark + Cari Ayat/MyQuran deep search), Jadwal Sholat (MyQuran v2, jam + countdown, pilih kota, toggle Azan Otomatis + slider volume tersimpan; penjadwalan azan AlarmManager belum).
- **Bagian 3 (selesai):** Tasbih selesai v11.2.20 (counter + preset/kustom, riwayat 2 lapis, zen, lock + tombol volume, suara klik/getar, modal pengaturan/database JSON). Cluster Tahlil selesai v11.2.21: tab Tahlil (47 bacaan), Hadroh (16 nama + Lanjut Tahlil scroll/highlight bacaan ke-4), Yasin & Tahlil (seksi Yasin 83 ayat cache Qur'an existing + seksi Tahlil, toolbar A-/A+), Doa Tahlil (7 segmen, toolbar Home/Yasin/A-/A+). Data tahlil/hadroh/doa = aset JSON lokal di APK, selalu offline.
- **Bagian Kalender (selesai, v11.2.19):** Kalender Hijriah & Masehi (konversi Hijriah lokal HijrahDate + koreksi NU/Hilal -3..+3, libur guangrei cache file persisten cache-first, acara Islam offline) + Kalender Jawa (weton/pasaran/neptu lokal persis web, libur & cuti bersama 2026 offline). Navigasi: destinasi halaman dipisah dari tab bawah (AppDestination); halaman tile bukan tab, tidak ada tab aktif.
- **Bagian 4 (belum mulai):** Pengaturan, Bookmark.

## 3. Desain Home 1:1 (dari index.html)
- Dark default: bg #000000, kartu #1C1C1E, teks #FFFFFF, muted rgba(235,235,245,0.6). Light tersedia di CSS (#F2F2F7 / #FFFFFF), tidak aktif default.
- Aksen: #FF9F0A oranye solid (CSS `--ios-blue`, namanya menyesatkan). Hijau #34C759, merah #FF3B30, kuning #FF9500.
- Hero: gradient #085F63 -> #087F67 56% -> #099268, radius 32, min-height 250, padding 22, watermark "۞" 7.5rem, lingkaran border 32px, kicker 0.72rem/800, quote Arab Amiri 1.75rem lh 1.85 rata kanan, arti 0.88rem lh 1.55, status pill, refresh note "Berganti tiap dibuka".
- QuickStrip 2 tombol (Cari Surah, Hafalan), radius 18, padding 13x14, font 0.92rem/800.
- AppGrid 2 kolom, gap 12, tile radius 24, min-height 132, padding 16, ikon 46x46 radius 14 gradient 145deg per warna, nama 1.02rem/800, deskripsi 0.78rem. 9 tile urutan web: Al-Qur'an, Jadwal, Tasbih, Yasin & Tahlil, Doa Tahlil, Hadroh, Kalender, Kalender Jawa, Pengaturan.
- Navbar 54px, tab bar 65px + safe-area, 5 tab (Home, Qur'an, Tahlil, Tasbih, Jadwal), ikon 1.5rem, label 0.65rem.
- Font: Inter (sans) + Amiri (Arab).
- Kutipan hero: 8 kutipan asli dari `homeQuotes` di index.html, acak tiap buka, tidak mengulang kutipan sebelumnya dalam satu sesi.

## 4. Aturan Desain Proyek Ini (menang atas aturan generik skill)
- Glass/blur HANYA di navbar + tab bar (+ pill/toast/toolbar di halaman lain), persis penempatan aslinya. Larangan navy #0F172A tetap berlaku.
- Aksen SELALU solid. Jangan pernah tint transparan (`copy(alpha=...)`) pada kartu/tile/hero/tombol/status aksen.
- Tidak ada tombol back di layar; navigasi pakai BackHandler sistem.
- Teks ukuran NORMAL, bukan raksasa. List padat, hanya info penting.
- Nol emoji, nol pulsing dot, nol dekorasi tanpa fungsi. Ikon vektor Material resmi.
- Microcopy lugas, sama seperti teks web aslinya.

## 5. Kebutuhan Teknis
- Data Quran/Jadwal: Equran.id + MyQuran API. Tahlil/Hadroh/Doa: aset lokal tahlil.json / hadroh.json / doa-tahlil.json di APK (offline); Surah Yasin memakai cache Qur'an existing surah_36.json cache-first.
- Storage: DataStore untuk preferensi (aksen, qori, volume azan), Room bila perlu bookmark (Bagian 2+).
- Update checker: deteksi via GitHub Releases API arbdevai/yasin-compose (tag SemVer numerik, aset per ABI); update.json TIDAK dipakai lagi. JANGAN ulangi bug web (lastAppVersion tidak pernah ditulis sehingga popup muncul terus di web).

## 6. Batasan
- Jangan build Gradle lokal. Build hanya via GitHub Actions CI.
- Jangan push sebelum repo tujuan + approval push dari user.
- Bagian 1 berhenti di Home; APK Bagian 1 dicek visual user dulu sebelum Bagian 2.
