package com.alquran.pro.ui.quran

/**
 * Revisi fondasi Qur'an v11.2.17 — daftar qori.
 *
 * 1:1 dari web (index.html baris 522-528, select #qoriSelect):
 * 5 qori, kode "01".."05". Kode ini JUGA dipakai sebagai key audio
 * di Equran.id (ayat.audio."01".."05") dan sebagai nilai pref
 * "qori" di SharedPreferences "yasin_prayer" (default "05").
 *
 * Satu sumber kebenaran: picker di halaman Al-Qur'an DAN halaman
 * Pengaturan (Bagian 4) nanti memakai daftar + pref yang sama —
 * jangan buat daftar/pref qori kedua.
 */
data class Qori(val code: String, val name: String)

val QORI_LIST = listOf(
    Qori("01", "Abdullah Al-Juhany"),
    Qori("02", "Abdul Muhsin Al-Qasim"),
    Qori("03", "Abdurrahman As-Sudais"),
    Qori("04", "Ibrahim Al-Dossari"),
    Qori("05", "Misyari Rasyid Al-Afasi")
)

const val DEFAULT_QORI = "05"

/** Nama qori untuk kode; kode tak dikenal -> default "05". */
fun qoriName(code: String): String =
    QORI_LIST.firstOrNull { it.code == code }?.name
        ?: QORI_LIST.first { it.code == DEFAULT_QORI }.name
