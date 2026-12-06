package com.alquran.pro.ui.update

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-App Update — model + fetch update.json (Bagian 2a, 2026-12-06).
 *
 * Sumber 1:1 dari web Sahalarbani/yasin:
 * - update.json: version, apk_version, apk_url, tanggal_update,
 *   fitur_baru, petunjuk, bug. Fetch dengan cache no-store.
 * - checkAutoUpdate() (index.html:1453-1467): bandingkan apk_version
 *   dengan versi terpasang; tampilkan panel hanya kalau ada update baru
 *   (atau manual). Bug web JANGAN diulang: localStorage "lastAppVersion"
 *   tidak pernah ditulis sehingga popup muncul terus — di native
 *   bandingkan langsung dengan BuildConfig.VERSION_CODE.
 */
const val UPDATE_JSON_URL = "https://sahalarbani.github.io/yasin/update.json"

/** Satu file tetap di cacheDir — ditimpa tiap download, tidak pernah menumpuk. */
const val UPDATE_APK_FILE_NAME = "update.apk"

/**
 * Override URL update.json untuk test lokal (tanpa ubah kode / tanpa menu baru):
 * tulis URL json dummy ke file cacheDir/update-url-override.txt
 * (mis. via adb push), hapus file-nya untuk kembali ke URL produksi.
 */
const val UPDATE_URL_OVERRIDE_FILE_NAME = "update-url-override.txt"

@Serializable
data class UpdateInfo(
    val version: String = "",
    val apk_version: Int = 0,
    val apk_url: String = "",
    val tanggal_update: String = "",
    val fitur_baru: List<String> = emptyList(),
    val petunjuk: List<String> = emptyList(),
    val bug: List<String> = emptyList()
)

object UpdateChecker {
    private val json = Json { ignoreUnknownKeys = true }

    /** Fetch update.json (cache no-store, padanan fetch cache:"no-store" di web). */
    fun fetchUpdateInfo(urlString: String): UpdateInfo? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Cache-Control", "no-cache")
            useCaches = false
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            json.decodeFromString<UpdateInfo>(body)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
