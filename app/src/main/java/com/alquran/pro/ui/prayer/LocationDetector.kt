package com.alquran.pro.ui.prayer

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Revisi Jadwal v11.2.16 — auto-detect lokasi GPS, port 1:1 dari web
 * (autoDetectLocationFromGPS() di index.html baris 1070-1160).
 *
 * Alur: koordinat GPS -> reverse geocode (Geocoder Android dulu,
 * fallback Nominatim seperti web) -> cocokkan nama ke daftar MyQuran
 * /kota/semua dengan scoring web (exact 100, contains 80/70, tanpa
 * prefix KAB./KOTA 90/60).
 *
 * Perluasan dari web ("cari yang TERDEKAT"): web hanya memakai SATU
 * nama (county || city || town || regency || state_district || state).
 * Di sini dicoba RANTAI nama dari spesifik ke luas (kabupaten -> kota
 * -> provinsi/state), dan ambang skor diturunkan bertahap (60 -> 40)
 * bila tidak ada yang lolos di ambang web. Daftar MyQuran tidak
 * membawa koordinat, jadi "terdekat" di sini = kecocokan nama terbaik
 * dari rantai tersebut, bukan jarak geografis.
 *
 * TIDAK PERNAH mengosongkan jadwal: semua kegagalan dikembalikan
 * sebagai DetectResult agar ViewModel tetap menampilkan jadwal kota
 * sebelumnya / default beserta pesan yang jelas.
 */
sealed interface DetectResult {
    /** Kota cocok ditemukan (score < 60 = cocok longgar, "terdekat"). */
    data class Found(val city: CityJson, val score: Int) : DetectResult

    /** Geocode berhasil tapi tidak ada kota yang cocok di daftar. */
    data class NotFound(val placeName: String?) : DetectResult

    /** GPS mati / tidak ada provider / tidak ada sinyal. */
    object GpsUnavailable : DetectResult

    /** Offline / API geocode atau daftar kota tidak bisa dimuat. */
    object NetworkError : DetectResult
}

private sealed interface GeoResult {
    /** Nama-nama kandidat dari spesifik ke luas + nama tampilan. */
    data class Names(val names: List<String>, val displayName: String?) : GeoResult
    object NetworkError : GeoResult
    object Empty : GeoResult
}

object LocationDetector {

    private const val LAST_KNOWN_MAX_AGE_MS = 10 * 60 * 1000L
    private const val SINGLE_FIX_TIMEOUT_MS = 8_000L

    suspend fun detect(context: Context): DetectResult {
        val coords = getCoords(context) ?: return DetectResult.GpsUnavailable
        val (lat, lon) = coords

        val geo = reverseGeocodeCandidates(context, lat, lon)
        if (geo is GeoResult.NetworkError) return DetectResult.NetworkError
        if (geo !is GeoResult.Names || geo.names.isEmpty()) {
            return DetectResult.NotFound((geo as? GeoResult.Names)?.displayName)
        }

        val cities = PrayerApi.fetchCities()
        if (cities.isEmpty()) return DetectResult.NetworkError

        val matched = matchCity(geo.names, cities)
        if (matched != null) return DetectResult.Found(matched.first, matched.second)
        return DetectResult.NotFound(geo.displayName)
    }

    // ---- Koordinat -------------------------------------------------------

    // Izin sudah dicek ViewModel sebelum detect() dipanggil; semua
    // pemakaian LocationManager tetap dibungkus try/catch SecurityException.
    @SuppressLint("MissingPermission")
    private suspend fun getCoords(context: Context): Pair<Double, Double>? {
        val lm = try {
            context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        } catch (_: Exception) {
            return null
        }
        // 1. Last-known yang masih segar (< 10 menit) — tanpa menunggu GPS.
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            try {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null &&
                    System.currentTimeMillis() - loc.time < LAST_KNOWN_MAX_AGE_MS
                ) {
                    return loc.latitude to loc.longitude
                }
            } catch (_: SecurityException) {
                return null
            } catch (_: Exception) {
                // Provider tidak ada / dimatikan — lanjut ke provider berikut.
            }
        }
        // 2. Minta satu fix baru, GPS dulu lalu network, masing-masing
        // dibatasi timeout supaya tidak pernah hang.
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            val fix = requestSingleFix(lm, provider)
            if (fix != null) return fix
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        lm: LocationManager,
        provider: String
    ): Pair<Double, Double>? {
        val enabled = try {
            lm.isProviderEnabled(provider)
        } catch (_: Exception) {
            false
        }
        if (!enabled) return null
        return try {
            withTimeoutOrNull(SINGLE_FIX_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: android.location.Location) {
                            if (cont.isActive) {
                                cont.resume(location.latitude to location.longitude)
                            }
                        }
                    }
                    try {
                        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                        return@suspendCancellableCoroutine
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                        return@suspendCancellableCoroutine
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                }
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    // ---- Reverse geocode -------------------------------------------------

    private suspend fun reverseGeocodeCandidates(
        context: Context,
        lat: Double,
        lon: Double
    ): GeoResult = withContext(Dispatchers.IO) {
        // 1. Geocoder Android (gratis, tanpa jaringan tambahan).
        if (Geocoder.isPresent()) {
            try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale("id", "ID"))
                    .getFromLocation(lat, lon, 1)
                val names = addresses?.firstOrNull()?.let { addressCandidates(it) }
                    ?.filter { it.isNotBlank() }?.distinct().orEmpty()
                if (names.isNotEmpty()) {
                    return@withContext GeoResult.Names(names, names.first())
                }
            } catch (_: Exception) {
                // Backend Geocoder tidak ada / gagal — lanjut ke Nominatim.
            }
        }
        // 2. Fallback Nominatim, persis URL web (zoom=10, addressdetails=1).
        val geo = PrayerApi.fetchReverseGeocode(lat, lon)
            ?: return@withContext GeoResult.NetworkError
        val address = geo.address
        val names = listOfNotNull(
            address?.county,
            address?.city,
            address?.town,
            address?.regency,
            address?.state_district,
            address?.state,
            geo.name
        ).filter { it.isNotBlank() }.distinct()
        if (names.isEmpty()) return@withContext GeoResult.Empty
        GeoResult.Names(names, names.first())
    }

    /** Android Address -> rantai nama, urutan sama dengan web. */
    private fun addressCandidates(address: Address): List<String> = listOfNotNull(
        address.subAdminArea, // kabupaten
        address.locality, // kota
        address.subLocality, // kecamatan/kota kecil
        address.adminArea // provinsi/state
    )

    // ---- Fuzzy match (port scoring web) ----------------------------------

    /**
     * Rantai nama dicoba dari yang paling spesifik; ambang web (60)
     * dipakai dulu. Kalau tidak ada yang lolos, dipakai kecocokan
     * terbaik keseluruhan selama skornya >= 40.
     */
    fun matchCity(
        candidates: List<String>,
        cities: List<CityJson>
    ): Pair<CityJson, Int>? {
        var fallback: Pair<CityJson, Int>? = null
        for (raw in candidates) {
            val normalized = normalizeCityName(raw)
            if (normalized.isBlank()) continue
            var best: CityJson? = null
            var bestScore = 0
            for (kota in cities) {
                val score = scoreCity(kota.lokasi, normalized)
                if (score > bestScore) {
                    bestScore = score
                    best = kota
                }
            }
            if (best != null && bestScore >= 60) return best to bestScore
            if (best != null && (fallback == null || bestScore > fallback.second)) {
                fallback = best to bestScore
            }
        }
        if (fallback != null && fallback.second >= 40) return fallback
        return null
    }

    /** Persis normalisasi web: KABUPATEN -> KAB., KOTA dihapus. */
    private fun normalizeCityName(name: String): String =
        name.uppercase()
            .replace("KABUPATEN", "KAB.")
            .replace("KOTA", "")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** Scoring persis web: exact 100, contains 80/70, tanpa prefix 90/60. */
    private fun scoreCity(kotaLokasi: String, normalizedCity: String): Int {
        if (normalizedCity.isBlank()) return 0
        val kotaName = kotaLokasi.uppercase()
        if (kotaName == normalizedCity) return 100
        if (kotaName.contains(normalizedCity)) return 80
        if (normalizedCity.contains(kotaName)) return 70
        val cleanKota = kotaName.replace("KAB.", "").replace("KOTA", "")
            .replace(Regex("\\s+"), " ").trim()
        val cleanCity = normalizedCity.replace("KAB.", "").replace("KOTA", "")
            .replace(Regex("\\s+"), " ").trim()
        if (cleanCity.isBlank() || cleanKota.isBlank()) return 0
        if (cleanKota == cleanCity) return 90
        if (cleanKota.contains(cleanCity) || cleanCity.contains(cleanKota)) return 60
        return 0
    }
}
