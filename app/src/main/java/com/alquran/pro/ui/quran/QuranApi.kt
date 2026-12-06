package com.alquran.pro.ui.quran

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Bagian 2 — Al-Qur'an, data dari Equran.id v2 + MyQuran v3 (sesuai
 * README repo web: "Equran.id API for Quran data and MyQuran API for
 * prayer schedules, deep search, and calendar data").
 *
 * Bentuk JSON diverifikasi langsung dari API 2026-12-06:
 * - GET https://equran.id/api/v2/surat -> {code, data: [SurahJson]}
 * - GET https://equran.id/api/v2/surat/{nomor} -> {code, data: SurahDetail}
 *   ayat[].audio punya key "01".."06" sesuai pilihan Qori di web
 *   (01 Abdullah Al-Juhany, 02 Abdul Muhsin Al-Qasim, 03 Abdurrahman
 *   As-Sudais, 04 Ibrahim Al-Dossari, 05 Misyari Rasyid Al-Afasi).
 * - GET https://api.myquran.com/v3/quran/{surah}/{ayah} -> data.tafsir
 *   berisi kemenag (short/long); jalalayn tidak selalu ada di respons
 *   live, jadi dipakai jalalayn dulu lalu fallback kemenag.
 * - POST https://api.myquran.com/v3/quran/search {keyword, limit}
 *   -> data: [{surah_number, ayah_number, arab, translation}].
 *   Respons live TIDAK membawa surah.name_latin — nama Latin diambil
 *   dari daftar surah yang sudah dimuat (fallback "Surah {nomor}").
 */
private const val EQURAN_BASE = "https://equran.id/api/v2"
private const val MYQURAN_V3_BASE = "https://api.myquran.com/v3"

@Serializable
data class SurahJson(
    val nomor: Int = 0,
    val nama: String = "",
    val namaLatin: String = "",
    val jumlahAyat: Int = 0,
    val tempatTurun: String = "",
    val arti: String = "",
    val deskripsi: String = ""
)

@Serializable
data class SurahListResponse(
    val code: Int = 0,
    val data: List<SurahJson> = emptyList()
)

@Serializable
data class AyahAudioJson(
    val `01`: String = "",
    val `02`: String = "",
    val `03`: String = "",
    val `04`: String = "",
    val `05`: String = "",
    val `06`: String = ""
) {
    /** URL audio untuk kode qori web ("01".."05"); default 05. */
    fun urlForQori(qori: String): String = when (qori) {
        "01" -> `01`
        "02" -> `02`
        "03" -> `03`
        "04" -> `04`
        "06" -> `06`
        else -> `05`
    }
}

@Serializable
data class AyahJson(
    val nomorAyat: Int = 0,
    val teksArab: String = "",
    val teksLatin: String = "",
    val teksIndonesia: String = "",
    val audio: AyahAudioJson = AyahAudioJson()
)

@Serializable
data class SurahDetailJson(
    val nomor: Int = 0,
    val nama: String = "",
    val namaLatin: String = "",
    val jumlahAyat: Int = 0,
    val tempatTurun: String = "",
    val arti: String = "",
    val deskripsi: String = "",
    val ayat: List<AyahJson> = emptyList()
)

@Serializable
data class SurahDetailResponse(
    val code: Int = 0,
    val data: SurahDetailJson? = null
)

@Serializable
data class TafsirKemenagJson(
    val short: String = "",
    val long: String = ""
)

@Serializable
data class TafsirJson(
    val jalalayn: String = "",
    val kemenag: TafsirKemenagJson? = null
) {
    /** Tafsir yang bisa ditampilkan: jalalayn dulu, lalu kemenag. */
    fun displayText(): String = when {
        jalalayn.isNotBlank() -> jalalayn
        kemenag != null && kemenag.short.isNotBlank() -> kemenag.short
        kemenag != null && kemenag.long.isNotBlank() -> kemenag.long
        else -> ""
    }
}

@Serializable
data class TafsirDataJson(
    val tafsir: TafsirJson? = null
)

@Serializable
data class TafsirResponse(
    val data: TafsirDataJson? = null
)

@Serializable
data class SearchHitJson(
    val surah_number: Int = 0,
    val ayah_number: Int = 0,
    val arab: String = "",
    val translation: String = ""
)

@Serializable
data class SearchRequestJson(
    val keyword: String,
    val limit: Int = 30
)

@Serializable
data class SearchResponse(
    val data: List<SearchHitJson> = emptyList()
)

object QuranApi {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    /** GET /surat — 114 surah. Null kalau offline / gagal. */
    suspend fun fetchSurahList(): List<SurahJson>? {
        val body = get("$EQURAN_BASE/surat") ?: return null
        return try {
            json.decodeFromString<SurahListResponse>(body).data
        } catch (_: Exception) {
            null
        }
    }

    /** GET /surat/{nomor} — detail surah + seluruh ayat. */
    suspend fun fetchSurahDetail(nomor: Int): SurahDetailJson? {
        val body = get("$EQURAN_BASE/surat/$nomor") ?: return null
        return try {
            json.decodeFromString<SurahDetailResponse>(body).data
        } catch (_: Exception) {
            null
        }
    }

    /** GET MyQuran v3 tafsir satu ayat. String kosong kalau tidak ada. */
    suspend fun fetchTafsir(surah: Int, ayah: Int): String {
        val body = get("$MYQURAN_V3_BASE/quran/$surah/$ayah") ?: return ""
        return try {
            json.decodeFromString<TafsirResponse>(body).data?.tafsir?.displayText() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * POST MyQuran v3 deep search ayat. Null kalau gagal network
     * (offline / HTTP error / JSON rusak) — bedakan dari list kosong
     * yang berarti "tidak ada ayat yang cocok". Pemanggil menampilkan
     * pesan koneksi untuk null, bukan "tidak ada hasil".
     */
    suspend fun searchAyat(keyword: String): List<SearchHitJson>? {
        return withContext(Dispatchers.IO) {
            try {
                val requestBody = json.encodeToString(
                    SearchRequestJson(keyword = keyword, limit = 30)
                ).toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("$MYQURAN_V3_BASE/quran/search")
                    .post(requestBody)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    json.decodeFromString<SearchResponse>(body).data
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
