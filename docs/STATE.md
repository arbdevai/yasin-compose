# Project State & Session Memory — Al-Qur'an Pro (Migrasi Yasin)

## Cluster Menu Tahlil (2026-12-20, v11.2.21)
- Perintah parent: cluster menu Tahlil lengkap 1:1 web, rilis APK
  baru. Pengaturan/Bookmark/Hafalan/azan TIDAK dimulai.
- NAVIGASI: AppDestination + TAHLIL (tab bawah, tab Tahlil aktif),
  YASIN_TAHLIL / DOA_TAHLIL / HADROH (halaman tile, tidak ada tab
  aktif). Tile Home "Yasin & Tahlil" / "Doa Tahlil" / "Hadroh"
  jalan. Back sistem dari keempatnya kembali Home — termasuk
  Hadroh yang dibuka dari tab Tahlil (pilihan bersih, tanpa
  back-stack antarhalaman, konsisten halaman tile lain).
- File baru ui/tahlil/: TahlilData.kt (model + loader aset),
  TahlilViewModel.kt (state, font prefs, fokus bacaan, Yasin
  cache-first), TahlilScreens.kt (4 layar + feature-hero +
  reading-card + toolbar mengambang). Aset baru app/src/main/
  assets/: tahlil.json + doa-tahlil.json + hadroh.json disalin
  APA ADANYA dari repo web (md5 identik), dibaca lokal, selalu
  offline, tidak pernah fetch. Tombol web "Simpan Tahlil Offline"
  tidak di-port (data sudah di APK).
- TAB TAHLIL 1:1 #tahlilPage: feature-hero min-height 138 radius
  24 padding 18 radial+linear #075E54->#087F67 58%->#10A37F
  watermark ۞ 7rem, kicker RUANG BACAAN, "Bacaan Tahlil",
  "47 bacaan · Tahlil lengkap". 47 verse-card padding 17 radius
  20 gap 12: judul oranye bold kalau ada (43), Arab 2rem/32sp
  lh 2.05 rata kanan, latin oranye 0.86rem kalau ada (4 pertama,
  key latin memang absen di 43 item lain — default model),
  terjemahan muted 0.88rem. Bacaan indeks 3 berisi tombol lebar
  "Buka Daftar Hadroh" bg gray-fill -> halaman Hadroh.
- HADROH 1:1 #hadrohPage: hero sama (PANDUAN BACAAN / Daftar
  Hadroh / Panduan ringkas · Siap dibaca), 16 kartu ios-card teks
  tengah dari hadroh.json (hanya field nama; field ayah web tidak
  ada di data tapi tetap didukung render), tombol bawah "Lanjut
  Tahlil" oranye solid -> tab Tahlil scroll ke bacaan indeks 3 +
  highlight border oranye (web navigateTo('tahlilPage', 3);
  cacat web loadTahlil return-awal saat sudah termuat sehingga
  scroll tidak jalan TIDAK di-port). Tab Tahlil dibuka biasa =
  fokus dibersihkan, tanpa highlight.
- YASIN & TAHLIL 1:1 yasin-tahlil.html: reading-hero kicker
  RUANG BACAAN, Yasin="Surah Yasin"/83 ayat · Makkiyah,
  Tahlil="Bacaan Tahlil"/47 bacaan · Tahlil lengkap. Reading-card
  radius 20 padding 18x16 gap 14: badge pill "Ayat {n}" /
  "Bacaan {no}" oranye (bg accent-soft web), judul kanan oranye,
  Arab lh 2.05 rata kanan, latin oranye 0.86rem, arti muted
  0.88rem. Toolbar pill kaca mengambang di atas tab bar bawah
  [Yasin][Tahlil][Doa][A-][A+], seksi aktif oranye solid teks
  putih, Doa -> Doa Tahlil. A-/A+ langkah 0.2rem min 1.4 max 3.4
  default 2, prefs "yasin_tahlil" key yasinTahlilFontSize (rem,
  1rem=16sp). Masuk halaman selalu seksi Yasin (web load awal);
  ganti seksi scroll ke atas. Audio/mini player tidak ada di web
  halaman ini, tidak ditambah.
- DOA TAHLIL 1:1 doa-tahlil.html: hero RUANG DOA / Doa Tahlil /
  "{n} bagian · Doa tahlil", 7 kartu segmen badge "Bagian {i+1}"
  + judul kanan + Arab/latin/terjemahan, toolbar
  [Home][Yasin][A-][A+] (Yasin -> Yasin & Tahlil seksi Yasin,
  Home -> Home), font pref terpisah doaTahlilFontSize.
  segment_id data berupa string, bukan int.
- SURAH YASIN: cache Qur'an existing filesDir/quran_cache/
  surah_36.json cache-first pola v11.2.17 (cache tampil langsung,
  refresh background menimpa cache; offline + cache = badge
  offline; offline tanpa cache = pesan error + Coba lagi).
  Tidak ada cache kedua. Sudah termuat tidak fetch ulang tiap
  ganti seksi.
- Aksen oranye solid #FF9F0A (standalone web biru di-sync
  appAccentColor oranye). Tanpa TopBar/back layar, hero Scaffold
  inset + 2dp tanpa statusBarsPadding, dark bg #000 kartu
  #1C1C1E, ikon Material, nol emoji. Ruang bawah daftar bacaan
  84dp supaya kartu terakhir tidak tertutup toolbar.
- v11.2.21 (versionCode 31) — cluster Tahlil selesai.
- **Status CI:** Run 50647274866 HIJAU (2026-12-20, commit 567b329
  "Release v11.2.21", percobaan pertama). Release v11.2.21 terbit:
  https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.21 —
  APK arm64-v8a 13.808.259 byte (~13,17 MB) + armeabi-v7a
  13.807.343 byte (~13,17 MB), terverifikasi via API GitHub.
  Verify lokal 0 hard error sebelum push.

## Mini Player + Putar Semua + Repeat/Infinite (2026-12-06, v11.2.18)
- Perintah parent: mini player 1:1 web, jangan ubah halaman lain,
  jangan ubah fondasi offline/qori v11.2.17.
- File diubah: ui/quran/QuranViewModel.kt (mesin audio ditulis ulang
  jadi 1:1 web), ui/quran/QuranScreen.kt (MiniPlayer + DetailToolbar
  + highlight + font Arab dinamis), app/build.gradle.kts (28/11.2.18),
  docs/PRD.md + docs/STATE.md ini.
- Mesin murottal (PlayerState: visible, preparing, ayahNumber, mode
  SINGLE/ALL, targetRepeat 0..8, currentRepeatCount, isInfiniteLoop;
  var currentIndex) persis variabel global web index.html:682-685.
  playAyah = playVerse (single, index, count=0), playAllVerses =
  playAllVerses (all, index=0, count=0), toggleRepeat 0->1..8->0
  (count di-reset tiap ganti target), toggleInfinite, executePlay
  (prepareAsync streaming per qori, mini player langsung tampil
  "Menyiapkan...", highlight + auto-scroll ke ayat yang bunyi).
  onended persis web: single -> infinite ulang ayat / count<target
  count++ ulang ayat / else stop; all -> index++ dulu, lanjut ayat
  berikut tanpa nambah repeat, di ujung surah baru: infinite index=0
  / count<target count++ + index=0 / else stop. Nilai repeat/
  infinite/mode dibaca SAAT onended (bukan saat play), jadi tap
  repeat selagi bunyi langsung berlaku. TIDAK ada auto-next di luar
  mode all. playGeneration + stopAudio lama dipertahankan (ganti qori
  -> stop; tutup detail / pindah tab -> stop).
- MiniPlayer (.dynamic-pill, index.html:463-487): pill glass radius
  30 padding 10x16, mengambang 10dp di atas tab bar (bawah Box =
  atas tab bar karena modifier memuat innerPadding Scaffold; =
  web bottom 75px vs tab bar 65px), HANYA saat audio bunyi.
  Isi: ikon GraphicEq hijau + "Murottal" + subtext (persis
  updatePlayerSubtext: "Menyiapkan..." / "Ayat X" / "Otomatis:
  Ayat X" / " | Ulang: n/m" / " | ∞"), repeat (oranye + badge angka
  oranye kalau target > 0), infinite AllInclusive (oranye kalau
  aktif), stop StopCircle merah.
- DetailToolbar (index.html:503-510): selalu tampil di detail,
  pill glass radius 999 padding 7, A- / A+ (oranye 800, 46x42) +
  "Putar Semua" oranye solid (ikon play + teks). A-/A+ ubah font
  Arab langkah 0.2rem (3.2sp), min 1.2rem (19.2sp), max 3.5rem
  (56sp), awal 35sp, tersimpan di prefs "yasin_prayer" key
  "arab_font_size_sp" (line-height ikut skala 72/35). Saat mini
  player aktif toolbar naik ke 80dp (web .audio-active bottom
  96px); ayat terakhir diberi ruang bawah 68dp / 128dp supaya
  tidak tertutup overlay.
- Ayat yang bunyi: border oranye + latar biru samar (web
  .verse-card.active), tap ayat lain saat bunyi -> pindah ke ayat
  itu mode single (playVerse web).
- v11.2.18 (versionCode 28) — mini player selesai. Bagian 3
  BELUM dimulai.
- **Status CI:** Run 47653863469 HIJAU (2026-12-06, commit 1c07e8b
  "Release v11.2.18", percobaan pertama, tanpa perbaikan susulan).
  Release v11.2.18 terbit:
  https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.18 —
  APK arm64-v8a 13.628.137 byte (~13,00 MB) + armeabi-v7a
  13.627.228 byte (~13,00 MB). Verify lokal 0 hard error sebelum
  push (satu temuan validator: KDoc terduplikasi di QuranScreen.kt
  saat edit — dirapikan, verify hijau lagi sebelum push).

## Status Saat Ini
- **Fase Aktif:** Mini player 1:1 web (v11.2.18) — 2026-12-06
- **Versi:** 11.2.18 (versionCode 28) — mini player + Putar Semua + repeat/infinite 1:1 web
- **Status CI Terakhir:** Run 47640944015 HIJAU (2026-12-06, commit 6fbfef20 "Release v11.2.16"). Release v11.2.16 terbit: APK arm64-v8a 12.97 MB + armeabi-v7a 12.97 MB. Bagian 3 BELUM dimulai.
- **Aturan user 2026-12-06:** Setelah Bagian 1 lolos verify di lokal, JANGAN lanjut ke halaman lain. APK Bagian 1 dikirim ke chat dulu untuk dicek visual 1:1 sebelum Bagian 2 dimulai.

## Revisi TopBar — HAPUS Sepenuhnya (2026-12-06, feedback screenshot APK v11.2.9)
- User: hapus TopAppBar — tulisan "Al-Qur'an" DAN bar abu-abunya hilang, biar clean. Alasan: TopBar kelihatan kuno, hero hijau sudah jadi header modern.
- Deviasi sengaja dari web (.ios-navbar 54px); jangan kembalikan navbar.
- Implementasi: `topBar = { YasinTopBar() }` + import dihapus dari MainActivity.kt; fungsi `YasinTopBar()` dihapus dari HomeScreen.kt (tanpa dead code).
- Hero TIDAK boleh mepet ke atas: HomeContent sekarang pakai `statusBarsPadding()` + padding atas 16dp (total ~16dp dari bawah status bar ke hero), sejalan dengan page padding 16px + margin hero 4px di web.
- Yang lain tidak berubah: warna, hero, grid 9 tile, tab bar bawah, teks, font.

## Revisi jarak atas hero — 16dp -> 8dp (2026-12-06, feedback screenshot APK v11.2.10)
- User: hero terlalu ke bawah (jurang hitam di atas hero kegedean) dan saat di-scroll hero kepotong di atas, kicker hilang. Penyebab: `statusBarsPadding()` + 16dp numpuk, total ~45dp.
- Fix disetujui user ("nah betull"): hapus 16dp tambahan, sisakan `statusBarsPadding()` + 8dp di HomeContent (total ~30dp dari atas layar ke hero). Scaffold innerPadding atas tetap 0 (TopBar sudah dihapus). Tidak ada padding atas ganda lain.
- Yang lain tidak berubah.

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
- Run 47621241494 gagal (mergeReleaseResources, app_name apostrof). Perbaikan di-push commit 5974063 "Release v11.2.9".
- **Run 47621658841 HIJAU (2026-12-06). Release v11.2.9 terbit:** https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.9 — APK arm64-v8a 12.84 MB + armeabi-v7a 12.84 MB. Visual check user masih tertunda.
- Repo: https://github.com/arbdevai/yasin-compose (public, main, head 5974063). Keystore baru: ~/workspace/yasin-migration/keystore/yasin-release.keystore, creds di ~/.yasin-release-signing.env (0600), 4 secrets sudah di repo. JANGAN pakai keystore drxtool/slauncher untuk app ini.

## Revisi TopBar & jarak atas hero (user, 2026-12-06)
- v11.2.10 (commit e2645bb, CI 47622931403 hijau): TopAppBar dihapus seluruhnya atas permintaan user — tulisan "Al-Qur'an" + bar abu-abu hilang (kelihatan kuno; hero hijau jadi header modern). Deviasi sengaja dari web (.ios-navbar 54px), jangan kembalikan navbar. Hero diberi statusBarsPadding + 16dp.
- v11.2.11 (commit 53cfc1f, CI 47623474589 hijau): hero terlalu ke bawah (jurang hitam ~45dp) + kepotong saat scroll. Padding atas hero 16dp -> 8dp (total ~30dp).
- v11.2.12 (2026-12-06, eksperimen visual atas permintaan user): jarak atas hero DIHAPUS sepenuhnya — statusBarsPadding() dan padding top 8dp dihapus dari HomeContent, hero NEMPEL ke atas layar (y=0, edge-to-edge). Jangan kembalikan jarak atas tanpa persetujuan user.

## Revisi jarak atas hero — 0 -> 2dp (2026-12-06, v11.2.13)
- User setuju versi nempel atas v11.2.12, tapi minta turunin dikit: tambah padding atas 2dp saja. Yang 8dp kemarin kebanyakan, yang 0 terlalu nempel.
- Fix: HomeContent .padding(bottom = 12.dp) -> .padding(top = 2.dp, bottom = 12.dp). statusBarsPadding() TIDAK dikembalikan.
- v11.2.13 (versionCode 23) — hero top 2dp.

## Aturan jarak atas hero (2026-12-06 14:57 WIB)
Semua hero halaman berikutnya HARUS sama dengan Home v11.2.13: Scaffold status bar inset + 2dp, tanpa statusBarsPadding, tanpa padding atas tambahan. Jangan ulangi bug v11.2.10/11.

## Bagian 2a — In-App Update native (2026-12-06, v11.2.14)
- File baru: ui/update/UpdateInfo.kt (model + fetch update.json, cache no-store),
  UpdateViewModel.kt (AndroidViewModel: auto-check diam-diam, manual check,
  download ke cacheDir/update.apk, install via FileProvider),
  UpdateDialog.kt (panel "Log Pembaruan" 1:1 web + popup izin install),
  UpdateNotifications.kt (channel + notifikasi "PASANG SEKARANG").
- Auto-check tiap buka app: coroutine di ViewModel, tanpa loading/spinner/toast.
  Panel HANYA muncul kalau apk_version > BuildConfig.VERSION_CODE. Offline /
  fetch gagal -> diam, app jalan normal. Banding langsung ke
  BuildConfig.VERSION_CODE — JANGAN ulangi bug web (lastAppVersion tidak
  pernah ditulis -> popup muncul terus).
- Panel 1:1 web (update-modal.html + showUpdateModal): kartu dark #1C1C1E
  max-width 360 radius 24, judul "Log Pembaruan", badge "Versi Baru: X"
  oranye solid #FF9F0A / "Versi Saat Ini: X" hijau #34C759, tanggal,
  tombol "Update Sekarang" oranye solid, progres % saat download,
  "Pasang Sekarang" setelah selesai, daftar Fitur (hijau) / Petunjuk
  (kuning) / Perbaikan (merah), tombol "Tutup".
- Permission DI POPUP AWAL: ketuk "Update Sekarang" -> cek
  canRequestPackageInstalls() dulu. Belum diizinkan -> popup penjelasan
  -> "Buka Pengaturan" (ACTION_MANAGE_UNKNOWN_APP_SOURCES) -> kembali,
  izin dicek ulang, baru download. POST_NOTIFICATIONS (Android 13+)
  diminta sebelum download; ditolak pun download tetap jalan (progres
  tetap di panel). Manifest sudah berisi REQUEST_INSTALL_PACKAGES +
  POST_NOTIFICATIONS sejak Bagian 1; FileProvider + cache-path sudah ada.
- Download TANPA NUMPUK: satu file tetap cacheDir/update.apk, file lama
  dihapus sebelum download. Setelah install dipicu, flag
  "install_triggered" di SharedPreferences "yasin_update" -> file dihapus
  saat app dibuka lagi. Notifikasi "PASANG SEKARANG" dikirim saat download
  selesai (aksi + ketuk badan notifikasi = install langsung).
- Install: FileProvider + Intent ACTION_VIEW
  (application/vnd.android.package-archive). Package sama com.alquran.pro
  -> update seamless tanpa uninstall.
- PENTING — update.json masih menunjuk rilis lama: sumber
  https://sahalarbani.github.io/yasin/update.json masih berisi
  version "11.2.9" / apk_version 19 / apk_url rilis Sahalarbani/yasin,
  sementara native sudah v11.2.14 / versionCode 24. Jadi auto-update
  TIDAK akan muncul sekarang (19 < 24, benar). Supaya auto-update jalan
  di rilis native berikutnya, update.json di repo Sahalarbani/yasin harus
  dinaikkan ke versionCode + apk_url rilis arbdevai/yasin-compose yang
  baru. Repo Sahalarbani/yasin TIDAK diubah tanpa perintah user.
- Cara menguji panel (tanpa ubah desain Home yang sudah disetujui):
  1. Long-press hero hijau -> cek manual. Sekarang hasilnya panel
     "Versi Saat Ini: 11.2.9" + tombol disabled "Aplikasi Sudah Terkini"
     (karena 19 < 24). Nanti pindah ke tombol "Cek Pembaruan" di
     halaman Pengaturan (Bagian 4).
  2. Uji panel update beneran: tulis URL json dummy ke file
     cacheDir/update-url-override.txt (mis. via adb push; json harus
     berisi apk_version > 24 + apk_url APK yang valid), buka app ->
     panel "Versi Baru" muncul. Hapus file override untuk kembali
     ke URL produksi.
- v11.2.14 (versionCode 24) — In-App Update selesai, Bagian 2
  (Qur'an/Jadwal) BELUM dimulai.

## Bagian 2a ROMBAK — deteksi via GitHub Releases API (2026-12-06, v11.2.14)
- PENDEKATAN update.json DIBATALKAN sebelum sempat rilis: commit 134f44f
  ("Release v11.2.14", pendekatan update.json) di-push 08:07 UTC tapi CI
  run 47626241855 masih in_progress saat rombak di-push — concurrency
  group workflow membatalkan run lama, jadi v11.2.14 versi update.json
  TIDAK pernah terbit. Jangan pakai commit itu sebagai referensi.
- Sumber deteksi SEKARANG: GET https://api.github.com/repos/arbdevai/yasin-compose/releases/latest
  (skill android-compose-builder references/in_app_updater.md). Tidak perlu
  lagi menaikkan update.json di repo Sahalarbani/yasin — rilis terbaru CI
  otomatis jadi sumber update.
- UpdateInfo.kt: model GithubReleaseJson/GithubAssetJson + ReleaseInfo
  (tag, version, publishedAt "d MMMM yyyy" dari published_at, changelog
  dari body rilis, aset terpilih + ukuran). Komparasi SemVer NUMERIK
  per komponen (compareSemVer) vs BuildConfig.VERSION_NAME — jangan
  bandingkan string.
- Pemilihan aset: Build.SUPPORTED_ABIS berurutan, pilih aset yang namanya
  memuat ABI itu (arm64-v8a / armeabi-v7a). HP 32-bit TIDAK PERNAH
  mengunduh APK arm64. Kalau tidak ada aset cocok -> panel tidak muncul
  (manual: toast "Tidak ada pembaruan yang cocok untuk perangkat ini.").
- Download: OkHttp streaming (timeout 30/60/60, followRedirects +
  followSslRedirects — GitHub redirect ke CDN), buffer 64KB, tulis ke
  cacheDir/update.apk.part dulu, JANGAN langsung ke .apk. Koneksi putus
  -> hapus .part seketika. Sebelum download, cacheDir dipindai: hapus
  semua .apk + sisa .part lama.
- Verifikasi isApkValid() 4 lapis persis skill: ukuran >10MB dan selisih
  dari expectedBytes <=2KB, getPackageArchiveInfo GET_ACTIVITIES or
  GET_SIGNING_CERTIFICATES (null = rusak), package name persis
  com.alquran.pro, remoteVersionCode > BuildConfig.VERSION_CODE. Gagal
  -> file dihapus, user tidak pernah lihat error sistem "parsing package".
  Baru rename .part -> update.apk setelah lolos.
- Panel: badge "Versi Baru: X" / "Versi Saat Ini: X", tanggal dari
  published_at, daftar "Yang Baru" dari body rilis, tombol Update
  Sekarang oranye solid + progres %, "Pasang Sekarang" setelah selesai.
  Izin install + notifikasi tetap di popup awal sebelum download
  (lihat bagian 2a lama di atas). Install via FileProvider, flag
  install_triggered -> file dihapus saat app dibuka lagi.
- Cara menguji panel:
  1. Long-press hero hijau -> cek manual. Di v11.2.14 hasilnya panel
     "Versi Saat Ini: 11.2.14" (rilis terbaru = versi terpasang) —
     membuktikan fetch GitHub API + panel jalan.
  2. Uji alur update penuh: instal v11.2.14, tunggu rilis berikutnya
     (mis. v11.2.15) terbit -> buka app -> panel "Versi Baru" muncul
     otomatis, download + verifikasi + install. Tidak ada override
     URL lagi (cara test update.json dummy sudah dihapus bersama rombak).
- v11.2.14 (versionCode 24) — In-App Update (GitHub Releases) selesai.
  Bagian 2 (Qur'an/Jadwal) BELUM dimulai.

## Bagian 2 — Al-Qur'an + Jadwal Sholat (2026-12-06, v11.2.15)
- File baru: ui/quran/QuranApi.kt (Equran.id v2 + MyQuran v3, OkHttp +
  kotlinx.serialization, pola sama seperti UpdateInfo.kt),
  ui/quran/QuranViewModel.kt, ui/quran/QuranScreen.kt,
  ui/prayer/PrayerApi.kt (MyQuran v2), ui/prayer/PrayerViewModel.kt,
  ui/prayer/PrayerScreen.kt. YasinTheme: +FeatureGradient
  (#075E54 -> #087F67 58% -> #10A37F) + SurahNumberBackground
  rgba(10,132,255,0.11). MainActivity: navigasi tab/tile/quick action.
- Al-Qur'an 1:1 web (#quranPage + #detailPage + #searchPage):
  hero .quran-hero (radius 26, padding 20, judul 1.6rem/800), panel
  cari + tombol "Cari Ayat" oranye solid, head "DAFTAR SURAH" +
  jumlah, .surah-row (padding 13, gap 13, radius 18, nomor 36x36
  radius 12, nama 0.98rem/800, meta arti · jumlah ayat, Arab 1.75rem
  oranye), detail hero .detail-surah-hero (radius 24, padding 18,
  "Surah X", meta arti · jumlah ayat · tempatTurun), .verse-card
  (padding 17, radius 20, badge nomor, tombol bookmark / Tafsir /
  play, Arab 2.2rem rata kanan, latin 0.86rem oranye, indo 0.88rem).
- Detail: GET equran.id/api/v2/surat/{nomor}. Tafsir via MyQuran v3
  /quran/{surah}/{ayah} -> dialog "Tafsir Jalalayn"; respons live
  TIDAK selalu berisi jalalayn — dipakai jalalayn dulu, fallback
  kemenag.short/long. Audio murottal per ayat via MediaPlayer,
  URL audio.[qori] Equran (key "01".."06", qori default "05" Misyari
  Rasyid Al-Afasi, tersimpan di prefs "yasin_prayer"). Bookmark per
  ayat tersimpan di prefs "yasin_bookmarks" ("surah:ayah"), dipakai
  halaman Hafalan (Bagian 4). "Cari Ayat": POST MyQuran v3
  /quran/search (min. 3 karakter, seperti web), tap hasil -> buka
  detail + scroll ke ayat tujuan. Respons live TIDAK membawa
  surah.name_latin — nama Latin diambil dari daftar surah.
- Jadwal Sholat 1:1 web (#jadwalPage): .prayer-hero (radius 26,
  min-height 202, padding 20, kicker JADWAL SHOLAT, .time-hero
  3.55rem/800, tanggal id-ID, countdown-box pill), kartu lokasi +
  tombol Kalender, .prayer-schedule-card (8 baris Imsak..Isya,
  baris berikutnya di-highlight gray-fill + border kiri oranye 4dp),
  jam + countdown update tiap detik (Asia/Jakarta). API:
  api.myquran.com/v2/sholat/jadwal/{kotaId}/{yyyy/MM/dd}.
  Kota default web '1632' dipakai; nama lokasi diambil dari
  respons API (data.lokasi) — memperbaiki web yang label defaultnya
  "Jakarta" padahal id 1632 = KOTA KEDIRI. Pilih kota lewat dialog
  cari + daftar dari /kota/semua, tersimpan di prefs "yasin_prayer".
- Azan: toggle "Azan Otomatis" (switch hijau) + slider Volume Azan
  20-100% langkah 5 (default 20%) dari panel Pengaturan web —
  nilainya TERSIMPAN, tapi penjadwalan azan sungguhan (AlarmManager
  + izin exact alarm, dulu via AndroidBridge) BELUM dibangun;
  direncanakan Bagian 4 (Pengaturan). Tombol "Test Volume Azan"
  web tidak dibawa (butuh file mp3 azan + native audio azan).
- Yang BELUM di Bagian 2 (catat untuk Bagian 3/4): "Simpan Offline"
  surah (unduh JSON ke storage native, seperti NativeManager web),
  halaman Hafalan/Bookmark, tombol Kalender (ke halaman Kalender,
  Bagian 4), tab Tahlil/Tasbih (Bagian 3 — mengetuknya masih
  menampilkan Home seperti Bagian 1), qori picker (nanti di
  Pengaturan Bagian 4; default "05"), font Inter+Amiri (masih
  fallback), blur glass (masih warna glass tanpa blur).
- Jarak atas hero: SEMUA hero Bagian 2 pakai aturan Home v11.2.13
  (Scaffold innerPadding + 2dp, tanpa statusBarsPadding) — QuranHero,
  DetailSurahHero, PrayerHero semuanya padding top 2dp. TIDAK ada
  TopBar/navbar di halaman manapun.
- Navigasi: tile Al-Qur'an / Jadwal, tab Qur'an / Jadwal, quick
  action "Cari Surah" (membuka Qur'an + fokus ke kolom cari)
  semuanya jalan. Back sistem: panel update -> detail surah ->
  hasil "Cari Ayat" -> Home.
- v11.2.15 (versionCode 25) — Bagian 2 selesai. Bagian 3
  (Tahlil/Tasbih/Hadroh/Doa Tahlil) BELUM dimulai.

## Revisi Jadwal — Auto-Detect Lokasi GPS (2026-12-06, v11.2.16)
- File baru: ui/prayer/LocationDetector.kt (koordinat LocationManager
  + reverse geocode + fuzzy match). PrayerApi.kt: +fetchReverseGeocode
  (Nominatim, User-Agent wajib berisi BuildConfig.VERSION_NAME).
  Manifest: +ACCESS_FINE_LOCATION + ACCESS_COARSE_LOCATION.
- Alur (port autoDetectLocationFromGPS() web baris 1070-1160):
  last-known GPS/network segar (<10 mnt) -> requestSingleUpdate GPS
  (timeout 8 dtk) -> network (8 dtk) -> reverse geocode Geocoder
  Android dulu, fallback Nominatim (zoom=10, addressdetails=1) ->
  cocokkan ke /kota/semua dengan scoring web (exact 100, contains
  80/70, tanpa prefix KAB./KOTA 90/60, ambang 60).
- "Cari yang TERDEKAT" (perluasan dari web): web hanya memakai SATU
  nama (county || city || ... || state). Native mencoba RANTAI nama
  spesifik -> luas (kabupaten -> kota -> provinsi/state); kalau tidak
  ada yang lolos ambang 60, dipakai kecocokan terbaik selama skor
  >= 40, dan pesan menyebut "(kota terdekat yang cocok di daftar)".
  Daftar MyQuran tidak membawa koordinat, jadi "terdekat" = cocok
  nama terbaik, bukan jarak geografis.
- Izin: popup sistem ACCESS_FINE_LOCATION via ActivityResultLauncher
  (nonce StateFlow dari ViewModel). TIDAK dipop otomatis saat pertama
  buka — kalau izin belum ada, halaman menampilkan penjelasan di
  bawah kartu lokasi ("Ketuk kartu lokasi untuk mendeteksi...").
  Ketuk kartu lokasi = deteksi ulang (minta izin dulu bila perlu).
- Pemicu: pertama buka Jadwal kalau belum pernah terdeteksi DAN belum
  pernah pilih manual (flag hasAutoDetectedLocation +
  hasManualLocation di prefs "yasin_prayer"). Migrasi v11.2.15:
  kota_id != 1632 dianggap sudah dipilih manual (dulu tidak ada
  flag). Hasil tersimpan (kota_id + lokasi + hasAutoDetectedLocation),
  tidak deteksi ulang tiap buka.
- Gagal total TIDAK PERNAH mengosongkan jadwal: GPS mati / izin
  ditolak / nama tidak ada di daftar / offline -> jadwal kota
  sebelumnya / default (1632 KOTA KEDIRI) tetap tampil + pesan jelas
  di bawah kartu lokasi ("...jadwal tetap memakai X") + tombol
  "Pilih manual". Dialog pilih kota otomatis terbuka HANYA bila
  deteksi dipicu ketukan pengguna (bukan auto pertama buka).
  Dialog pilih kota juga mendapat baris "Deteksi lokasi GPS" di atas.
- Dihapus dari halaman Jadwal (bukan dari rencana migrasi): tombol/
  kartu "Kalender" di samping kartu lokasi (kartu lokasi kini
  selebar penuh, ikon MyLocation di ujung kanan + spinner saat
  mendeteksi); kartu "Azan Otomatis" (switch) + "Volume Azan"
  (slider) — PINDAH ke Pengaturan Bagian 4. Nilai azan_auto /
  azan_volume di prefs TIDAK dihapus / di-reset; setter + StateFlow
  tetap ada di PrayerViewModel untuk dipakai Bagian 4.
- Hero Jadwal tidak berubah (Scaffold inset + 2dp, tanpa TopBar).
  Home dan halaman Qur'an tidak disentuh.
- v11.2.16 (versionCode 26) — revisi Jadwal selesai. Bagian 3 BELUM dimulai.

## Revisi Fondasi Al-Qur'an (2026-12-06, v11.2.17)
- Perintah user 2026-12-06 19:32 WIB: perbaiki logika Qur'an pelan-pelan,
  jangan asal jadi — cacat di awal menyusahkan nanti. Hanya fondasi
  Qur'an; Tahlil/Hadroh/Tasbih/Kalender/Pengaturan TIDAK disentuh.
- File baru: ui/quran/Qori.kt (daftar 5 qori web + DEFAULT_QORI "05"),
  ui/quran/QuranCache.kt (cache file JSON). Diubah: QuranApi.kt
  (searchAyat -> nullable), QuranViewModel.kt (ditulis ulang sebagian
  besar), QuranScreen.kt (picker + badge offline + error detail).
  Home dan Jadwal tidak disentuh. Desain tidak berubah: warna, hero,
  surah row, jarak atas hero (status bar + 2dp, tanpa TopBar) tetap.
- 1. PILIH QORI — baris kartu "QORI / <nama> / Ganti" + dropdown 5 qori
  (isi 1:1 web #qoriSelect) di ATAS daftar surah (bawah hero) DAN di
  bawah hero detail surah. Pref SAMA yang lama: "yasin_prayer" key
  "qori", default "05". Jangan buat pref kedua — Pengaturan Bagian 4
  memakai daftar QORI_LIST + pref ini. Ganti qori -> stopAudio().
- 2. HYBRID OFFLINE (TEKS SAJA) — pilihan cache: FILE JSON di
  filesDir/quran_cache (BUKAN Room). Alasan: tanpa dependensi baru
  (Room butuh artefak + KSP = risiko CI + migrasi skema); data sudah
  JSON utuh dari API jadi simpan apa adanya; filesDir bertahan lewat
  update APK (bukan cacheDir yang bisa dibersihkan sistem); tulis
  atomik .tmp -> rename supaya crash tidak meninggalkan JSON rusak.
  Isi: surah_list.json (114 surah), surah_{nomor}.json (detail + ayat),
  tafsir_{surah}_{ayah}.txt (teks displayText; file ada + kosong =
  tafsir kosong yang sudah di-cache). Cache permanen tanpa TTL —
  teks Qur'an praktis tidak berubah. Alur cache-first: tampilkan
  cache langsung -> fetch background -> timpa cache + refresh UI.
  Offline: tampilkan cache + badge kecil "Offline — menampilkan
  data tersimpan" (ikon CloudOff). Belum pernah dimuat + offline:
  state gagal + tombol "Coba lagi". Tafsir di-cache per ayat dengan
  cara sama (buka dialog yang sama tidak fetch ulang). AUDIO TIDAK
  di-cache — tetap streaming.
- 3. AUDIO STREAMING — tetap MediaPlayer prepareAsync + URL per ayat
  sesuai qori (jangan download file audio). Perbaikan: playGeneration
  — tiap stop/ganti qori/tutup menaikkan generasi; callback prepare
  generasi lama diabaikan + player di-release (tutup race dua audio
  bersamaan / ikon nyangkut). stop + release saat: ganti qori, tutup
  detail, pindah ayat, pindah halaman (DisposableEffect onDispose di
  QuranScreen — keluar tab Qur'an), ViewModel cleared. Error network
  saat streaming tampilkan pesan merah di detail ("Gagal memutar
  audio. Periksa koneksi internet."), bukan diam; URL kosong ->
  "Audio tidak tersedia untuk qori ini." Per ayat SAJA, tanpa
  auto-next — perilaku web playVerse mode single (index.html:781-786,
  onended -> stop); tombol web "Putar Semua" (playAllVerses) belum
  di-port, sengaja, bukan kelupaan.
- 4. LOGIKA CACAT — listLoaded (mengunci retry setelah gagal) DIHAPUS,
  diganti guard listJob (satu fetch aktif dalam satu waktu, retry
  selalu bisa). openSurah gagal + tanpa cache: TETAP di detail dengan
  pesan + tombol "Coba lagi" (dulu: dibuang ke daftar tanpa pesan).
  detailGeneration/tafsirGeneration: fetch yang kembali setelah user
  pindah surah / tutup detail / tutup dialog diabaikan (dicek juga
  setelah baca cache, bukan hanya setelah fetch). searchAyat null =
  gagal network -> pesan koneksi, bedakan dari hasil kosong; nama
  Latin hasil cari tetap dari daftar surah (kini dari cache offline).
  Bookmark tetap prefs "yasin_bookmarks" key "surah:ayah", format
  tidak diubah, tanpa migrasi.
- v11.2.17 (versionCode 27) — revisi fondasi Qur'an selesai. Bagian 3
  BELUM dimulai.
- **Status CI:** Run 47650183299 HIJAU (2026-12-06, commit 160a6c9
  "Release v11.2.17"). Release v11.2.17 terbit:
  https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.17 —
  APK arm64-v8a 13.614.687 byte (~12,99 MB) + armeabi-v7a 13.613.782
  byte (~12,99 MB). Verify lokal 0 hard error sebelum push; CI hijau
  di percobaan pertama, tanpa perbaikan susulan.

## Menu Kalender — Hijriah + Jawa (2026-12-20, v11.2.19)
- Perintah user 2026-12-20 22:33 WIB: bikin menu kalender. Dua tile
  Home: "Kalender" (Hijriah, masehi, hari penting) + "Kalender Jawa"
  (Weton, pasaran, libur, cuti bersama), 1:1 web, fondasi benar.
  Tahlil/Hadroh/Tasbih/Pengaturan/Bookmark TIDAK dimulai.
- NAVIGASI DIPERBAIKI (cacat lama): dulu hanya selectedTab, tile
  Kalender jatuh ke else -> HomeContent. Sekarang destinasi halaman
  dipisah dari tab bawah: ui/home/AppDestination.kt (HOME, QURAN,
  JADWAL, KALENDER, KALENDER_JAWA) + HomeViewModel.destination /
  navigateTo() / backToHome(). Halaman tile BUKAN tab bawah:
  selectedTab = null (YasinTabBar menerima HomeTab?), tidak ada tab
  yang ditandai aktif. Tab Tahlil/Tasbih belum dibangun: perilaku
  lama dipertahankan (konten Home tampil, tab itu aktif). Back
  sistem: panel update -> detail surah -> hasil Cari Ayat -> Home
  (dari Kalender/Kalender Jawa langsung Home). Home/Qur'an/Jadwal
  tidak diubah selain wiring navigasi ini.
- File baru ui/calendar/: CalendarLogic.kt (logika murni),
  HolidayRepository.kt (libur guangrei + cache file),
  CalendarViewModel.kt, CalendarComponents.kt (header bulan +
  dialog pemilih bulan/tahun), HijriCalendarScreen.kt,
  JawaCalendarScreen.kt. YasinTheme: +HolidaySoft, JawaAccent(+Soft),
  JawaDanger(+Soft), JawaLeave(+Soft), JawaGradient.
- KALENDER HIJRIAH 1:1 kalender.html: hero min-height 176 radius 26
  padding 20 gradient FeatureGradient watermark ۞, kicker KALENDER
  HARIAN, tanggal Masehi id-ID 1.4rem/800, tanggal Hijriah
  0.92rem/700, pill Masehi & Hijriah. Controls radius 20: PILIH
  BULAN, prev/picker/next 40px, Koreksi NU/Hilal - / nilai (+n) / +
  dibatasi -3..+3, prefs "yasin_calendar" key "hijriAdj". Grid
  radius 20: Ahad merah, Jumat hijau, sel min-height 58 radius 11,
  angka Masehi + angka Hijriah Arab-Indic, hari ini border aksen,
  Ahad/libur merah + dot (prioritas merah menang atas Jumat),
  legenda Hari ini / Ahad-libur / Jumat. Panel Hari Penting &
  Libur (sembunyi kalau kosong), ikon/warna beda libur vs Islam.
- PERBAIKAN FONDASI Hijriah: konversi LOKAL java.time.chrono.HijrahDate
  (Umm al-Qura, API 26+), koreksi diterapkan konsisten ke hero +
  grid + acara Islam. TIDAK pakai API MyQuran seperti hero web, jadi
  jalan offline, tidak "Gagal memuat API". Nama bulan Hijriah
  Indonesia: Muharram, Safar, Rabiul Awal, Rabiul Akhir, Jumadil
  Awal, Jumadil Akhir, Rajab, Sya'ban, Ramadhan, Syawal,
  Dzulqa'dah, Dzulhijjah. Acara Islam offline persis web: 1-1 Tahun
  Baru Islam, 1-10 Asyura, 7-27 Isra' Mi'raj, 8-15 Nisfu Sya'ban,
  9-1 Awal Ramadhan, 9-17 Nuzulul Qur'an, 10-1 Idul Fitri, 12-9
  Arafah, 12-10 Idul Adha. Dedup acara Islam vs libur dengan
  normalisasi ejaan (Ramadhan/Ramadan, Idulfitri/Idul Fitri).
- DATA LIBUR guangrei diverifikasi curl 2026-12-20: calendar.json
  10.646 byte, map tanggal -> {description: [..], holiday: Boolean,
  summary: [..]} + kunci "info" bukan tanggal; isi 2026 (28 entri)
  + 2027 (27). summary adalah ARRAY (web memperlakukannya string).
  holiday=false = perayaan saja (1 Ramadan, Malam Tahun Baru):
  TIDAK ditandai merah/dot seperti libur (cacat web tidak di-port),
  tetap tampil di daftar acara. Cache file persisten
  filesDir/calendar_cache/hari_libur.json, tulis atomik, cache-first
  (offline tampil dari cache; belum ada cache + offline = kalender
  tetap jalan hanya acara Islam, tidak blank). Ganti bulan/koreksi
  tidak fetch ulang.
- KALENDER JAWA 1:1 kalender-jawa.html, murni lokal/offline: hero
  radius 24 padding 20 gradient teal #115E59 -> #0F766E 62% ->
  #14B8A6, kicker WETON HARI INI, tanggal, weton 1.85rem/850,
  detail "Neptu X - Siklus weton 35 hari". Navbar/back-btn web
  TIDAK di-port; aksi "Hari ini" jadi pill kecil di hero. Kartu
  radius 22 padding 14, header prev/picker/next 42px, Min merah,
  sel min-height 62 radius 11 (tanggal, pasaran aksen teal,
  "N {neptu}"), hari ini border aksen, Ahad merah, libur bg
  danger-soft + dot merah, cuti bg leave-soft ungu + dot ungu,
  legenda Libur nasional / Cuti bersama. Kartu Libur & Cuti
  Bersama (tanggal singkat, nama, badge), pesan kosong persis web
  (2026 vs tahun lain), catatan SKB 3 Menteri 2026 + offline.
- LOGIKA JAWA persis web: PASARAN [Legi,Pahing,Pon,Wage,Kliwon],
  epoch 1970-01-01 (epochDay tanggal lokal, anti timezone),
  pasaran = PASARAN[((hari+3)%5+5)%5], DAY_NEPTU [5,4,3,7,8,6,9],
  PASARAN_NEPTU Legi5 Pahing9 Pon7 Wage4 Kliwon8. EVENTS_2026
  disalin persis dari file web: 25 entri (bukan 24), 2026-01-01
  Tahun Baru s/d 2026-12-25 Kelahiran Yesus Kristus.
- VERIFIKASI WETON (dihitung ulang dari rumus, cocok semua):
  2026-12-06 Minggu Pahing neptu 14; 2026-12-20 Minggu Legi
  neptu 10; 1970-01-01 Kamis Wage neptu 12; 2026-01-01 Kamis
  Pon neptu 15.
- Month picker native: prev/next + ketuk nama bulan membuka dialog
  pemilih bulan/tahun (stepper tahun + grid 12 bulan), tahun
  dibatasi 1900..2100 (rentang aman HijrahDate). Bulan aktif tiap
  kalender terpisah. Jarak atas hero kedua kalender = Home v11.2.13
  (Scaffold inset + 2dp, tanpa statusBarsPadding/TopBar/back layar).
- v11.2.19 (versionCode 29) — menu Kalender selesai.
- **Status CI:** Run 50644823447 HIJAU (2026-12-20, commit a445d190
  "Release v11.2.19", percobaan pertama). Release v11.2.19 terbit:
  https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.19 —
  APK arm64-v8a 13.681.872 byte (~13,05 MB) + armeabi-v7a
  13.680.955 byte (~13,05 MB). Verify lokal 0 hard error sebelum push.

## Menu Tasbih Digital (2026-12-20, v11.2.20)
- Perintah user 2026-12-20 22:46 WIB: bikin menu tasbih (Kalender
  v11.2.19 disetujui "baguss"). 1:1 web tasbih/ (index.html +
  style.css + state.js/core.js/settings.js/ui.js).
  Tahlil/Hadroh/Doa Tahlil/Pengaturan/Bookmark TIDAK dimulai.
- NAVIGASI: AppDestination.TASBIH ditambah; tile Tasbih + tab bawah
  Tasbih membuka halaman yang sama, tab Tasbih ditandai aktif
  (tile sekaligus tab). Back sistem dari Tasbih kembali Home. Tab
  Tahlil tetap perilaku lama (konten Home, tab aktif).
- File baru ui/tasbih/: TasbihViewModel.kt (state + logika +
  feedback), TasbihScreen.kt, TasbihDialogs.kt (kustom, pengaturan,
  database JSON). res/raw/click.mp3 disalin persis dari web
  (11.702 byte). Manifest: +izin VIBRATE.
- STRUKTUR 1:1 web: toast pill atas tengah 3 detik; top-nav jam
  HH:mm:ss 24px + tombol bulat 42px kunci/gear (top-nav yang kena
  Scaffold inset + 2dp, urutan web top-nav dulu baru hero); hero
  min-height 132 radius 24 padding 17 gradient feature watermark
  ۞, kicker DZIKIR HARIAN, judul nama mode 25px/800, teks ritme,
  status "{count} dari {target} hitungan"; preset pills scroll
  horizontal Subhanallah (33) / Alhamdulillah (33) /
  Allahu Akbar (34) / Atur Custom... (aktif oranye solid); tombol
  raksasa ring progress 320 lingkaran oranye count/target % (sisa
  #2C2C2E) + tombol dalam 290 kartu, angka 85px/700, label
  "Target: {target}" oranye, tekan scale 0.95 (layar sempit ring
  menyusut proporsional 320:290, angka mengecil kalau >3 digit);
  Reset Manual lebar penuh radius 20 teks merah; Riwayat Terakhir
  + Bersihkan merah-soft, daftar "{amount}x ({mode})" + jam.
- MODAL 1:1 web: Atur Target Kustom (Nama Dzikir + Jumlah Target,
  Batal/Simpan oranye); Pengaturan (Sistem & Efek: Suara Klik +
  Getar switch hijau; Fokus Ibadah & Data: Zen Mode switch +
  Lihat Database History (JSON); Developer Info Instagram
  sahal_arbani413 / Facebook m.mahfudh.71 / TikTok sahal.arbani /
  YouTube sahalarbani membuka browser; Tutup); Database JSON
  Riwayat tinggi 80% layar, daftar bernomor, kosong =
  "Database riwayat kosong.", Hapus Semua / Tutup.
- ZEN MODE persis CSS web: top-nav, hero, preset, controls
  disembunyikan; kartu riwayat TIDAK disembunyikan web jadi tetap
  tampil; counter scale 1.1 geser ke bawah (margin-top 100),
  tombol Keluar Zen Mode pill di bawah (di atas tab bar).
- LOCK MODE: tombol raksasa nonaktif opacity 0.8, ikon kunci merah
  bg merah-soft, toast "Layar Dikunci. Pakai Tombol Volume." /
  "Layar Dibuka."
- LOGIKA PERSIS WEB: prefs "yasin_tasbih" key sama (count 0,
  target 33, modeName Subhanallah, recentHistory, fullHistory,
  isSoundOn/isVibrate default true hanya false kalau tersimpan
  false; zen/lock tidak persisten). increment: count++, kalau
  >= target feedback target + toast "Target {target} Tercapai!" +
  simpan riwayat + count=0. Reset manual: count>0 simpan
  mode+" (Manual)". setMode: count=0, pill aktif pindah, label
  pill standar. Kustom: nama kosong -> "Custom", hanya simpan
  jumlah > 0, pill kustom aktif "{nama} ({jumlah})" (label ini
  juga bertahan setelah restart, diturunkan dari mode+target —
  web kehilangan labelnya setelah reload). Jumlah tidak valid:
  web diam saja, native menampilkan pesan "Jumlah target harus
  lebih dari 0." dan modal tetap terbuka (perbaikan kecil).
- RIWAYAT 2 LAPIS persis web: entri {amount, mode, time HH:mm:ss}
  di depan recent; recent > 5 yang terlama pindah ke depan full;
  Bersihkan memindahkan semua recent ke full urut terlama dulu +
  toast "Dipindah ke Database JSON."; Hapus Semua hanya full +
  toast "Database JSON Bersih!". JSON rusak di prefs tidak crash
  (diperlakukan kosong).
- FEEDBACK: suara klik via SoundPool dibuat sekali, release di
  onCleared (bukan MediaPlayer tiap ketuk); getar Vibrator
  ketukan 35ms, target pola 200-100-200ms (durasi native lama
  AndroidBridge tidak diketahui, pilihan wajar).
- TOMBOL VOLUME: MainActivity.dispatchKeyEvent — di halaman
  Tasbih volume up/down = incrementCount TANPA mengubah volume
  sistem (pengganti setTasbihMode + INCREMENT_COUNT), satu
  tekanan satu hitungan (repeat tombol ditahan diabaikan), jalan
  saat lock mode; di luar Tasbih normal. HomeViewModel dipegang
  delegate Activity (instance sama dengan setContent) supaya
  destinasi aktif bisa dibaca di dispatchKeyEvent. Back handling /
  panel update / halaman lain tidak diubah.
- v11.2.20 (versionCode 30) — menu Tasbih selesai.
- **Status CI:** Run 50646130496 HIJAU (2026-12-20, commit b36959e
  "Release v11.2.20", percobaan pertama). Release v11.2.20 terbit:
  https://github.com/arbdevai/yasin-compose/releases/tag/v11.2.20 —
  APK arm64-v8a 13.750.583 byte (~13,11 MB) + armeabi-v7a
  13.749.671 byte (~13,11 MB), terverifikasi via API GitHub.
  Verify lokal 0 hard error sebelum push.
