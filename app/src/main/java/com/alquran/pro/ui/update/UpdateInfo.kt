package com.alquran.pro.ui.update

import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * In-App Update — deteksi via GitHub Releases API (Bagian 2a ROMBAK,
 * 2026-12-06). Mengikuti skill android-compose-builder
 * references/in_app_updater.md — BUKAN update.json lagi.
 *
 * Alasan rombak: update.json di Sahalarbani/yasin masih menunjuk rilis
 * lama (v11.2.9 / apk_version 19) dan harus diubah manual tiap rilis.
 * GitHub Releases API arbdevai/yasin-compose selalu menunjuk rilis
 * terbaru yang diterbitkan CI, jadi tidak ada file yang perlu dinaikkan.
 *
 * Alur: GET /repos/arbdevai/yasin-compose/releases/latest -> tag_name
 * dibanding SemVer NUMERIK (bukan string) dengan BuildConfig.VERSION_NAME
 * -> pilih aset sesuai Build.SUPPORTED_ABIS (arm64-v8a / armeabi-v7a).
 */
const val GITHUB_LATEST_RELEASE_URL =
    "https://api.github.com/repos/arbdevai/yasin-compose/releases/latest"

/** Satu file tetap di cacheDir — ditimpa tiap download, tidak pernah menumpuk. */
const val UPDATE_APK_FILE_NAME = "update.apk"
const val UPDATE_APK_PART_FILE_NAME = "update.apk.part"

@Serializable
data class GithubAssetJson(
    val name: String = "",
    val size: Long = 0L,
    val browser_download_url: String = ""
)

@Serializable
data class GithubReleaseJson(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val published_at: String = "",
    val assets: List<GithubAssetJson> = emptyList()
)

data class ReleaseInfo(
    val tag: String, // "v11.2.14"
    val version: String, // "11.2.14"
    val publishedAt: String, // "6 Desember 2026" (dari published_at)
    val changelog: List<String>,
    val assetName: String,
    val assetUrl: String,
    val assetSize: Long
)

/** Komparasi SemVer NUMERIK per komponen (Major -> Minor -> Patch). */
fun compareSemVer(a: String, b: String): Int {
    val partsA = a.split(".").map { it.toIntOrNull() ?: 0 }
    val partsB = b.split(".").map { it.toIntOrNull() ?: 0 }
    val size = maxOf(partsA.size, partsB.size)
    for (i in 0 until size) {
        val x = partsA.getOrElse(i) { 0 }
        val y = partsB.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

object GithubReleaseChecker {
    private val json = Json { ignoreUnknownKeys = true }

    /** OkHttp sesuai skill: timeout 30/60/60, ikuti redirect (GitHub -> CDN). */
    fun newUpdateHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val apiClient = newUpdateHttpClient()

    /** GET releases/latest. Null kalau offline / gagal / bukan JSON valid. */
    fun fetchLatestRelease(): GithubReleaseJson? {
        val request = Request.Builder()
            .url(GITHUB_LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        return try {
            apiClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                json.decodeFromString<GithubReleaseJson>(body)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Ubah JSON rilis jadi ReleaseInfo. Null kalau tag tidak bisa diparse
     * atau tidak ada aset yang cocok dengan ABI perangkat — jangan pernah
     * biarkan HP 32-bit mengunduh APK arm64.
     */
    fun toReleaseInfo(release: GithubReleaseJson): ReleaseInfo? {
        val version = release.tag_name.removePrefix("v").trim()
        if (version.isEmpty()) return null
        val asset = selectAsset(release) ?: return null
        return ReleaseInfo(
            tag = release.tag_name,
            version = version,
            publishedAt = formatPublishedAt(release.published_at),
            changelog = parseChangelog(release.body),
            assetName = asset.name,
            assetUrl = asset.browser_download_url,
            assetSize = asset.size
        )
    }

    /** Pilih aset sesuai ABI utama perangkat (SUPPORTED_ABIS, berurutan). */
    private fun selectAsset(release: GithubReleaseJson): GithubAssetJson? {
        for (abi in Build.SUPPORTED_ABIS) {
            val match = release.assets.firstOrNull { it.name.contains(abi) }
            if (match != null) return match
        }
        return null
    }

    private fun formatPublishedAt(publishedAt: String): String {
        if (publishedAt.isBlank()) return ""
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(publishedAt) ?: return publishedAt
            SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).format(date)
        } catch (_: Exception) {
            publishedAt
        }
    }

    /** Body rilis -> daftar baris perubahan (buang header markdown kosong). */
    private fun parseChangelog(body: String): List<String> {
        return body.lines()
            .map { line ->
                line.trim()
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .trim()
            }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
    }
}
