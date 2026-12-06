package com.alquran.pro.ui.quran

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Revisi fondasi Qur'an v11.2.17 — cache hybrid offline untuk TEKS.
 *
 * Pilihan: file JSON di filesDir (BUKAN Room). Alasan, dicatat di
 * docs/STATE.md:
 * - Tanpa dependensi baru: kotlinx.serialization + OkHttp sudah ada;
 *   Room butuh artefak + plugin KSP baru = risiko CI + skema migrasi.
 * - Data sudah berbentuk JSON utuh dari API (daftar surah, detail
 *   surah, tafsir per ayat) — simpan apa adanya, tanpa mapping
 *   entity/DAO; baca-tulis satu file per unit cache.
 * - filesDir bertahan melewati update APK (bukan cacheDir yang bisa
 *   dibersihkan sistem); hapus data aplikasi = cache hilang, dan itu
 *   perilaku yang benar (fetch ulang saat online).
 * - Tulis atomik (file .tmp -> rename) supaya crash di tengah tulis
 *   tidak pernah meninggalkan JSON setengah jadi.
 *
 * Isi cache (hanya TEKS, jangan pernah audio — audio tetap streaming):
 * - surah_list.json: daftar 114 surah.
 * - surah_{nomor}.json: detail surah + seluruh ayat (Arab, latin,
 *   terjemahan, URL audio).
 * - tafsir_{surah}_{ayah}.txt: teks tafsir hasil displayText()
 *   (jalalayn dulu, fallback kemenag). File teks mentah, bukan JSON,
 *   karena isinya satu string; file ada + kosong = tafsir kosong
 *   yang sudah di-cache (jangan fetch ulang).
 *
 * Kebijakan: cache permanen, tanpa TTL/expiry. Daftar surah &
 * teks ayat Al-Qur'an praktis tidak berubah; refresh terjadi tiap
 * kali halaman dibuka saat online (cache-first: tampilkan cache
 * dulu, fetch di background, timpa cache + refresh UI kalau ada
 * perubahan). Tafsir di-refresh dengan cara sama tiap dialog dibuka.
 */
class QuranCache(context: Context) {

    private val dir: File = File(context.filesDir, "quran_cache").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    private fun atomicWrite(file: File, content: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(file)) {
            // rename gagal (mis. lintas filesystem): fallback timpa langsung.
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    private fun readTextOrNull(file: File): String? {
        return try {
            if (file.exists()) file.readText() else null
        } catch (_: Exception) {
            null
        }
    }

    fun readSurahList(): List<SurahJson>? {
        val raw = readTextOrNull(File(dir, "surah_list.json")) ?: return null
        return try {
            json.decodeFromString<SurahListResponse>(raw).data
                .takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun writeSurahList(list: List<SurahJson>) {
        try {
            val raw = json.encodeToString(
                SurahListResponse(code = 200, data = list)
            )
            atomicWrite(File(dir, "surah_list.json"), raw)
        } catch (_: Exception) {
        }
    }

    fun readSurahDetail(nomor: Int): SurahDetailJson? {
        val raw = readTextOrNull(File(dir, "surah_$nomor.json")) ?: return null
        return try {
            json.decodeFromString<SurahDetailResponse>(raw).data
                ?.takeIf { it.ayat.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun writeSurahDetail(detail: SurahDetailJson) {
        try {
            val raw = json.encodeToString(
                SurahDetailResponse(code = 200, data = detail)
            )
            atomicWrite(File(dir, "surah_${detail.nomor}.json"), raw)
        } catch (_: Exception) {
        }
    }

    /** Null = belum pernah di-cache; string (bisa kosong) = sudah di-cache. */
    fun readTafsir(surah: Int, ayah: Int): String? {
        return readTextOrNull(File(dir, "tafsir_${surah}_$ayah.txt"))
    }

    fun writeTafsir(surah: Int, ayah: Int, text: String) {
        try {
            atomicWrite(File(dir, "tafsir_${surah}_$ayah.txt"), text)
        } catch (_: Exception) {
        }
    }
}
