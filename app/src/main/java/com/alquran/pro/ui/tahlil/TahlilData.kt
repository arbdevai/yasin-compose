package com.alquran.pro.ui.tahlil

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Cluster menu Tahlil (v11.2.21) — data lokal 1:1 web.
 *
 * Fondasi offline: tahlil.json, doa-tahlil.json, hadroh.json disalin
 * APA ADANYA dari repo web (Sahalarbani/yasin) ke assets APK dan
 * dibaca lokal. TIDAK PERNAH fetch GitHub/web untuk ketiganya, jadi
 * tab Tahlil, Hadroh, seksi Tahlil di Yasin & Tahlil, dan Doa Tahlil
 * selalu jalan offline. Tombol web "Simpan Tahlil Offline" tidak
 * di-port: datanya sudah di dalam APK, tombolnya akan jadi tombol
 * mati.
 *
 * Bentuk JSON diverifikasi dari file web 2026-12-20:
 * - tahlil.json {status, creator, source, based_on, result[47]},
 *   item {no, judul (43 terisi, 4 pertama kosong), arab,
 *   latin (hanya 4 pertama), id}.
 * - doa-tahlil.json {_meta, data[7]}, item {segment_id, title,
 *   arabic, latin, translation}.
 * - hadroh.json {status, crear, source, result[16]}, item {nama}
 *   (field "ayah" di loadHadroh() web tidak ada di data; tetap
 *   didukung parser supaya render sama dengan web bila suatu saat
 *   datanya ditambah).
 *
 * Surah Yasin TIDAK di sini: memakai cache Qur'an existing
 * (filesDir/quran_cache/surah_36.json, pola cache-first v11.2.17)
 * lewat QuranCache + QuranApi — jangan buat cache kedua.
 */
@Serializable
data class TahlilItem(
    val no: Int = 0,
    val judul: String = "",
    val arab: String = "",
    val latin: String = "",
    val id: String = ""
)

@Serializable
private data class TahlilFile(
    val result: List<TahlilItem> = emptyList()
)

@Serializable
data class DoaTahlilItem(
    // segment_id di data berupa string ("tahlil_sec_01" dst.).
    val segment_id: String = "",
    val title: String = "",
    val arabic: String = "",
    val latin: String = "",
    val translation: String = ""
)

@Serializable
private data class DoaTahlilFile(
    val data: List<DoaTahlilItem> = emptyList()
)

@Serializable
data class HadrohItem(
    val nama: String = "",
    val ayah: String = ""
)

@Serializable
private data class HadrohFile(
    val result: List<HadrohItem> = emptyList()
)

/** Baca aset JSON lokal. Null = aset rusak/hilang (seharusnya tidak terjadi). */
object TahlilAssets {

    private val json = Json { ignoreUnknownKeys = true }

    private fun readAsset(context: Context, name: String): String? = try {
        context.assets.open(name).bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        null
    }

    fun loadTahlil(context: Context): List<TahlilItem>? {
        val raw = readAsset(context, "tahlil.json") ?: return null
        return try {
            json.decodeFromString<TahlilFile>(raw).result
                .takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun loadDoaTahlil(context: Context): List<DoaTahlilItem>? {
        val raw = readAsset(context, "doa-tahlil.json") ?: return null
        return try {
            json.decodeFromString<DoaTahlilFile>(raw).data
                .takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun loadHadroh(context: Context): List<HadrohItem>? {
        val raw = readAsset(context, "hadroh.json") ?: return null
        return try {
            json.decodeFromString<HadrohFile>(raw).result
                .takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }
}
