package com.alquran.pro.ui.prayer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Bagian 2 — Jadwal Sholat, data dari MyQuran v2 (sesuai README repo
 * web + initJadwalSholat() di index.html).
 *
 * - GET https://api.myquran.com/v2/sholat/jadwal/{kotaId}/{yyyy/MM/dd}
 *   -> {status, data: {id, lokasi, daerah, jadwal: {imsak, subuh,
 *   terbit, dhuha, dzuhur, ashar, maghrib, isya, tanggal, date}}}
 * - GET https://api.myquran.com/v2/sholat/kota/semua
 *   -> {status, data: [{id, lokasi}]}
 *
 * Kota default web: kotaId '1632' (localStorage fallback). CATATAN:
 * API mengembalikan lokasi "KOTA KEDIRI" untuk id 1632, sementara
 * label default web adalah "Jakarta" — nama di web tidak cocok dengan
 * id-nya. Di native, nama lokasi diambil dari respons API (data.lokasi),
 * bukan dari label default web.
 */
private const val SHOLAT_BASE = "https://api.myquran.com/v2/sholat"

@Serializable
data class JadwalTimesJson(
    val tanggal: String = "",
    val imsak: String = "",
    val subuh: String = "",
    val terbit: String = "",
    val dhuha: String = "",
    val dzuhur: String = "",
    val ashar: String = "",
    val maghrib: String = "",
    val isya: String = "",
    val date: String = ""
)

@Serializable
data class JadwalDataJson(
    val id: Int = 0,
    val lokasi: String = "",
    val daerah: String = "",
    val jadwal: JadwalTimesJson = JadwalTimesJson()
)

@Serializable
data class JadwalResponse(
    val status: Boolean = false,
    val data: JadwalDataJson? = null
)

@Serializable
data class CityJson(
    val id: String = "",
    val lokasi: String = ""
)

@Serializable
data class CitiesResponse(
    val data: List<CityJson> = emptyList()
)

/**
 * Nominatim reverse geocode (fallback web bila Geocoder Android kosong).
 * Field address persis yang dipakai web: county / city / town /
 * regency / state_district / state.
 */
@Serializable
data class NominatimAddressJson(
    val county: String = "",
    val city: String = "",
    val town: String = "",
    val regency: String = "",
    val state_district: String = "",
    val state: String = ""
)

@Serializable
data class NominatimResponseJson(
    val name: String = "",
    val address: NominatimAddressJson? = null
)

/** Urutan sholat persis web (urutanSholat di index.html). */
val PRAYER_ORDER = listOf(
    "imsak" to "Imsak",
    "subuh" to "Subuh",
    "terbit" to "Terbit",
    "dhuha" to "Dhuha",
    "dzuhur" to "Dzuhur",
    "ashar" to "Ashar",
    "maghrib" to "Maghrib",
    "isya" to "Isya"
)

object PrayerApi {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private suspend fun get(url: String, userAgent: String? = null): String? =
        withContext(Dispatchers.IO) {
            try {
                val builder = Request.Builder().url(url)
                if (userAgent != null) builder.header("User-Agent", userAgent)
                client.newCall(builder.build()).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body?.string()
                }
            } catch (_: Exception) {
                null
            }
        }

    /** Jadwal hari ini untuk kotaId. Null kalau offline / gagal. */
    suspend fun fetchJadwal(kotaId: String, datePath: String): JadwalDataJson? {
        val body = get("$SHOLAT_BASE/jadwal/$kotaId/$datePath") ?: return null
        return try {
            json.decodeFromString<JadwalResponse>(body).data
        } catch (_: Exception) {
            null
        }
    }

    /** Seluruh kota/kabupaten. List kosong kalau gagal. */
    suspend fun fetchCities(): List<CityJson> {
        val body = get("$SHOLAT_BASE/kota/semua") ?: return emptyList()
        return try {
            json.decodeFromString<CitiesResponse>(body).data
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Reverse geocode Nominatim (fallback bila Geocoder Android kosong).
     * URL persis web: zoom=10, addressdetails=1. User-Agent wajib diisi
     * (kebijakan Nominatim) — tanpa itu request ditolak. Null kalau
     * offline / gagal.
     */
    suspend fun fetchReverseGeocode(lat: Double, lon: Double): NominatimResponseJson? {
        val url = "https://nominatim.openstreetmap.org/reverse" +
            "?format=json&lat=$lat&lon=$lon&zoom=10&addressdetails=1"
        val body = get(
            url,
            userAgent = "Al-Quran-Pro/${com.alquran.pro.BuildConfig.VERSION_NAME} " +
                "(https://github.com/arbdevai/yasin-compose)"
        ) ?: return null
        return try {
            json.decodeFromString<NominatimResponseJson>(body)
        } catch (_: Exception) {
            null
        }
    }
}
