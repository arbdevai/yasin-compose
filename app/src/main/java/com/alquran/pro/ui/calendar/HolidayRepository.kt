package com.alquran.pro.ui.calendar

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Data libur Kalender Hijriah: API guangrei calendar.json, pola cache
 * sama seperti QuranCache (file JSON di filesDir, tulis atomik).
 *
 * Bentuk JSON diverifikasi langsung 2026-12-20 (curl): map
 * "yyyy-MM-dd" -> {description: [..], holiday: Boolean,
 * summary: [..]}, plus satu kunci "info" yang bukan tanggal.
 * summary/description adalah ARRAY (web memperlakukannya sebagai
 * string — di JS kebetulan ter-coerce); di sini digabung dengan benar.
 * Entri holiday=false adalah perayaan saja (mis. "1 Ramadan",
 * "Malam Tahun Baru"), BUKAN libur — web menandainya merah seperti
 * libur, cacat itu tidak di-port: grid merah/dot hanya untuk
 * holiday=true, perayaan tetap tampil di daftar acara.
 *
 * Cache-first: baca cache file dulu (offline langsung tampil), lalu
 * fetch background dan timpa cache. Belum pernah dapat cache +
 * offline = map kosong; kalender tetap jalan dengan acara Islam
 * offline, tidak blank/error.
 */
class HolidayRepository(context: Context) {

    private val dir: File = File(context.filesDir, "calendar_cache").apply { mkdirs() }
    private val cacheFile: File = File(dir, "hari_libur.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun readCache(): Map<LocalDate, HolidayEntry> {
        val raw = try {
            if (cacheFile.exists()) cacheFile.readText() else null
        } catch (_: Exception) {
            null
        } ?: return emptyMap()
        return parse(raw)
    }

    /** Fetch + simpan cache. Null bila gagal (offline / HTTP error). */
    suspend fun fetchAndCache(): Map<LocalDate, HolidayEntry>? =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(HOLIDAY_URL).build()
                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body?.string()
                } ?: return@withContext null
                val parsed = parse(body)
                if (parsed.isEmpty()) return@withContext null
                atomicWrite(body)
                parsed
            } catch (_: Exception) {
                null
            }
        }

    private fun parse(raw: String): Map<LocalDate, HolidayEntry> {
        return try {
            val root = json.parseToJsonElement(raw).jsonObject
            val result = mutableMapOf<LocalDate, HolidayEntry>()
            for ((key, value) in root) {
                val date = try {
                    LocalDate.parse(key)
                } catch (_: Exception) {
                    continue // kunci "info" dan sejenisnya bukan tanggal
                }
                val obj = value as? JsonObject ?: continue
                val name = textValue(obj["summary"])
                    .ifBlank { "Hari Libur / Perayaan" }
                val isHoliday =
                    (obj["holiday"] as? JsonPrimitive)?.booleanOrNull ?: false
                result[date] = HolidayEntry(
                    date = date,
                    name = name,
                    isHoliday = isHoliday
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /** Nilai teks yang bisa string atau array string (summary guangrei). */
    private fun textValue(element: kotlinx.serialization.json.JsonElement?): String =
        when (element) {
            is JsonArray -> element
                .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                .joinToString(", ")
            is JsonPrimitive -> element.contentOrNull ?: ""
            else -> ""
        }

    private fun atomicWrite(content: String) {
        try {
            val tmp = File(dir, "${cacheFile.name}.tmp")
            tmp.writeText(content)
            if (!tmp.renameTo(cacheFile)) {
                tmp.copyTo(cacheFile, overwrite = true)
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val HOLIDAY_URL =
            "https://raw.githubusercontent.com/guangrei/APIHariLibur_V2/main/calendar.json"
    }
}
