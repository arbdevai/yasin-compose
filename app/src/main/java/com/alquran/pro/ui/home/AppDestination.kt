package com.alquran.pro.ui.home

/**
 * Destinasi halaman aplikasi — DIPISAH dari tab bar bawah.
 *
 * Cacat lama (sebelum v11.2.19): navigasi hanya berupa selectedTab,
 * sehingga halaman tile (Kalender, Kalender Jawa, dst.) tidak punya
 * representasi dan jatuh ke else -> HomeContent; tile ditekan tapi
 * yang tampil Home. Sekarang halaman tile adalah destinasi sendiri.
 *
 * Tab bawah hanya 5 (HomeTab). Halaman tile BUKAN tab bawah, jadi saat
 * destinasi = KALENDER / KALENDER_JAWA tidak ada tab yang ditandai
 * aktif (selectedTab = null) — jangan pura-pura menandai Home aktif.
 * Tasbih (v11.2.20) adalah tile SEKALIGUS tab bawah: destinasi
 * TASBIH menandai tab Tasbih aktif.
 *
 * Cluster Tahlil (v11.2.21): TAHLIL adalah tab bawah (tab Tahlil
 * aktif); YASIN_TAHLIL / DOA_TAHLIL / HADROH halaman tile, bukan
 * tab bawah, jadi tidak ada tab yang aktif. Back sistem dari
 * keempatnya kembali Home (termasuk Hadroh yang dibuka dari tab
 * Tahlil — pilihan bersih, tanpa back-stack antarhalaman).
 */
enum class AppDestination {
    HOME,
    QURAN,
    JADWAL,
    KALENDER,
    KALENDER_JAWA,
    TASBIH,
    TAHLIL,
    YASIN_TAHLIL,
    DOA_TAHLIL,
    HADROH
}
