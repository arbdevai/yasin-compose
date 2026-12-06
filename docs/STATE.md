# Project State & Session Memory — Al-Qur'an Pro (Migrasi Yasin)

## Status Saat Ini
- **Fase Aktif:** Bagian 1 — Home Screen 1:1 (SELESAI di lokal, belum push, belum ada APK)
- **Versi:** 11.2.9 (versionCode 19, disamakan dengan update.json repo web)
- **Status CI Terakhir:** Belum ada repo tujuan, belum push, belum ada CI run.
- **Aturan user 2026-12-06:** Setelah Bagian 1 lolos verify di lokal, JANGAN lanjut ke halaman lain. APK Bagian 1 dikirim ke chat dulu untuk dicek visual 1:1 sebelum Bagian 2 dimulai.

## Fitur yang Selesai Tuntas (Bagian 1)
- [x] Scaffold proyek Compose (com.alquran.pro) via init_compose_project.py
- [x] Version 11.2.9 / versionCode 19 di app/build.gradle.kts
- [x] Manifest activity theme diganti Light -> Theme.Material.NoActionBar (default dark web)
- [x] YasinTheme: token warna dark/light persis CSS, aksen oranye #FF9F0A solid, hero gradient, gradien tile
- [x] HomeData: 8 kutipan verbatim dari homeQuotes index.html, 9 tile, 2 quick action, 5 tab
- [x] HomeViewModel: StateFlow quote + tab, acak tanpa ulangi kutipan sebelumnya per sesi (padanan sessionStorage web)
- [x] HomeScreen: TopBar 54px, HomeHero, QuickStrip, SectionLabel, AppGrid 2 kolom, TabBar 65px
- [x] MainActivity: Scaffold + BackHandler (back sistem -> tab Home), tanpa tombol back di layar

## Yang 1:1 vs Yang Masih Perkiraan
- **1:1 dari CSS:** semua warna hex, radius, padding, min-height, ukuran font (rem -> sp), urutan tile/tab, teks tile/deskripsi, 8 kutipan Arab + arti + referensi.
- **Perkiraan, wajib dicek visual di APK:**
  1. **Blur glass navbar/tab bar:** Compose tidak punya backdrop-filter blur 30px seperti CSS. Yang dipakai sekarang warna glass asli rgba(28,28,30,0.65) tanpa blur. Kalau di APK terlihat terlalu datar, opsi Bagian 2: blur via graphicsLayer / Haze (dependensi baru, perlu approval) atau biarkan solid-transparan ini.
  2. **Arah gradien:** CSS 135deg/145deg tidak ada padanan derajat di Brush.linearGradient; dipakai diagonal kiri-atas -> kanan-bawah. Perbedaan arah kecil, cek visual.
  3. **Font Inter + Amiri BELUM dibundle:** belum ada file TTF di res/font. Sekarang fallback FontFamily.Default (latin) dan FontFamily.Serif (Arab). Sebelum rilis, unduh Inter + Amiri (lisensi OFL) dan pasang FontFamily asli.
  4. **Ikon Material vs Bootstrap Icons:** padanan terdekat (mis. Tasbih: bi-heptagon-fill -> TouchApp; tidak ada heptagon di Material). Cek visual apakah ikon Tasbih masih masuk akal.
  5. **Hero watermark "۞" 120sp + lingkaran border 32px:** posisi offset mengikuti CSS (::before/::after); di layar kecil bisa terpotong berbeda dari web — cek visual.
  6. **Shadow hero:** CSS 0 18px 42px rgba(0,0,0,0.26); Compose dipakai shadow 12.dp — perkiraan.
- **Diskrepansi sumber yang sudah diselesaikan:** laporan browser bilang 10 kutipan, source web berisi 8 — dipakai 8 dari source. Laporan browser baca dialog update v2.4.1, update.json repo bilang 11.2.9 — dipakai repo HEAD.

## Bug Web yang Jangan Diulang di Native
- Popup update muncul terus di web karena `lastAppVersion` di localStorage tidak pernah ditulis (index.html:1460, hanya dibaca). Di native, bandingkan BuildConfig.VERSION_CODE langsung, dan tampilkan update maksimal sekali per versi.

## Tugas Aktif Selanjutnya (Next Actions)
1. Tentukan repo tujuan dengan user (baru arbdevai/yasin-compose atau lain) + minta approval push.
2. Push Bagian 1, pantau CI GitHub Actions sampai hijau, kirim link APK ke chat untuk dicek visual 1:1 user.
3. Setelah user approve visual Home, baru mulai Bagian 2 (Al-Qur'an + Jadwal).
4. Sebelum rilis: bundle font Inter + Amiri, putuskan soal blur glass.

## Catatan Bug Terselesaikan & Workaround
- **CI run 47621241494 (2026-12-06, commit 7265334 "Release v11.2.9") GAGAL di `:app:mergeReleaseResources`:** AAPT `Failed to flatten XML for resource 'app_name' — Invalid unicode escape sequence in string`. Penyebab: `strings.xml` berisi `Al-Qur'an Pro` dengan apostrof lurus yang TIDAK di-escape — di Android string resource apostrof wajib `\'`. Perbaikan: `Al-Qur\'an Pro`. Aturan: jangan pernah pakai apostrof mentah di `res/values/*.xml`; cek juga jangan ada kutip unicode (U+2019) di res.
- **Koreksi 1:1 kecil (2026-12-06, sebelum APK pertama):** padding konten Home 12dp -> 16dp (web `.page` padding 16px); border navbar/tab bar yang tadinya keliling diganti divider 0.5dp hanya bawah/atas (web `border-bottom` / `border-top` 0.5px).

## Status CI Terakhir (update)
- Run 47621241494 gagal (mergeReleaseResources, app_name apostrof). Perbaikan sudah di-push sebagai commit lanjutan; menunggu run berikutnya hijau.
