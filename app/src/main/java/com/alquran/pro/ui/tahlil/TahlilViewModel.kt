package com.alquran.pro.ui.tahlil

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alquran.pro.ui.quran.AyahJson
import com.alquran.pro.ui.quran.QuranApi
import com.alquran.pro.ui.quran.QuranCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Cluster menu Tahlil (v11.2.21) — tab Tahlil, Hadroh,
 * Yasin & Tahlil, Doa Tahlil. 1:1 web:
 * - index.html #tahlilPage (loadTahlil 1404-1441) + #hadrohPage
 *   (loadHadroh 1443-1448).
 * - yasin-tahlil.html (seksi Yasin/Tahlil + toolbar A-/A+).
 * - doa-tahlil.html (7 segmen + toolbar Home/Yasin/A-/A+).
 *
 * Data tahlil/hadroh/doa: aset lokal di APK (lihat TahlilData.kt),
 * selalu offline, tidak pernah fetch. Surah Yasin: cache Qur'an
 * existing (surah_36.json) cache-first pola v11.2.17 — cache ada
 * langsung tampil lalu refresh background; offline tanpa cache =
 * pesan error + coba lagi. Audio/mini player TIDAK ada di
 * Yasin & Tahlil web, jadi tidak ditambah di sini.
 *
 * Font Arab halaman bacaan: web localStorage yasinTahlilFontSize /
 * doaTahlilFontSize (rem, default 2, langkah 0.2, min 1.4, max 3.4).
 * Native: prefs "yasin_tahlil" dengan key yang sama, nilai rem;
 * konversi 1rem = 16sp saat render.
 */
enum class YasinTahlilSection { YASIN, TAHLIL }

data class YasinState(
    val ayat: List<AyahJson> = emptyList(),
    val loading: Boolean = false,
    /** Gagal muat dan TIDAK ada cache: pesan + tombol coba lagi. */
    val error: String = "",
    /** True = yang tampil dari cache karena refresh network gagal. */
    val offline: Boolean = false
)

class TahlilViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs =
        application.getSharedPreferences("yasin_tahlil", Context.MODE_PRIVATE)
    private val cache = QuranCache(application.applicationContext)

    // Aset lokal dimuat sekali (sinkron, file kecil) — halaman tidak
    // pernah menunggu network untuk data ini.
    val tahlilItems: List<TahlilItem> =
        TahlilAssets.loadTahlil(application.applicationContext) ?: emptyList()
    val hadrohItems: List<HadrohItem> =
        TahlilAssets.loadHadroh(application.applicationContext) ?: emptyList()
    val doaItems: List<DoaTahlilItem> =
        TahlilAssets.loadDoaTahlil(application.applicationContext) ?: emptyList()

    private val _section = MutableStateFlow(YasinTahlilSection.YASIN)
    val section: StateFlow<YasinTahlilSection> = _section.asStateFlow()

    private val _yasin = MutableStateFlow(YasinState())
    val yasin: StateFlow<YasinState> = _yasin.asStateFlow()

    /**
     * Fokus bacaan tab Tahlil dari tombol "Lanjut Tahlil" di Hadroh
     * (web navigateTo('tahlilPage', 3)): indeks bacaan yang di-scroll
     * + di-highlight. Nonce naik tiap permintaan supaya scroll jalan
     * lagi walau indeksnya sama. -1 = tidak ada fokus.
     */
    private val _tahlilFocusIndex = MutableStateFlow(-1)
    val tahlilFocusIndex: StateFlow<Int> = _tahlilFocusIndex.asStateFlow()
    private val _tahlilFocusNonce = MutableStateFlow(0)
    val tahlilFocusNonce: StateFlow<Int> = _tahlilFocusNonce.asStateFlow()

    private val _yasinTahlilFontRem = MutableStateFlow(
        clampFontRem(prefs.getFloat("yasinTahlilFontSize", 2f))
    )
    val yasinTahlilFontRem: StateFlow<Float> = _yasinTahlilFontRem.asStateFlow()

    private val _doaTahlilFontRem = MutableStateFlow(
        clampFontRem(prefs.getFloat("doaTahlilFontSize", 2f))
    )
    val doaTahlilFontRem: StateFlow<Float> = _doaTahlilFontRem.asStateFlow()

    private var yasinGeneration = 0

    /** Masuk halaman Yasin & Tahlil: web selalu mulai seksi Yasin. */
    fun openYasinTahlil() {
        _section.value = YasinTahlilSection.YASIN
        loadYasin()
    }

    fun showSection(section: YasinTahlilSection) {
        _section.value = section
        if (section == YasinTahlilSection.YASIN) loadYasin()
    }

    /** "Lanjut Tahlil" dari Hadroh: fokus bacaan indeks 3 (ke-4). */
    fun focusTahlilBacaan(index: Int) {
        _tahlilFocusIndex.value = index
        _tahlilFocusNonce.value += 1
    }

    /** Tab Tahlil dibuka biasa (bukan dari Hadroh): tanpa highlight. */
    fun clearTahlilFocus() {
        _tahlilFocusIndex.value = -1
    }

    /**
     * Surah Yasin (36) cache-first persis pola openSurah v11.2.17:
     * cache tampil langsung, fetch background menimpa cache + UI;
     * fetch gagal + ada cache = tetap tampil (offline); gagal +
     * tanpa cache = error + coba lagi. Sudah termuat = tidak
     * fetch ulang tiap ganti seksi (web yasinData di memori).
     */
    fun loadYasin(forceRefresh: Boolean = false) {
        val current = _yasin.value
        if (!forceRefresh && current.ayat.isNotEmpty() && !current.loading) return
        val generation = ++yasinGeneration
        viewModelScope.launch {
            val cached = if (forceRefresh) null
            else withContext(Dispatchers.IO) { cache.readSurahDetail(36) }
            if (generation != yasinGeneration) return@launch
            if (cached != null) {
                _yasin.value = YasinState(ayat = cached.ayat)
            } else if (current.ayat.isEmpty()) {
                _yasin.value = YasinState(loading = true)
            }
            val fresh = QuranApi.fetchSurahDetail(36)
            if (generation != yasinGeneration) return@launch
            when {
                fresh != null && fresh.ayat.isNotEmpty() -> {
                    withContext(Dispatchers.IO) { cache.writeSurahDetail(fresh) }
                    _yasin.value = YasinState(ayat = fresh.ayat)
                }
                cached != null -> {
                    _yasin.value = _yasin.value.copy(loading = false, offline = true)
                }
                current.ayat.isNotEmpty() -> {
                    _yasin.value = current.copy(loading = false, offline = true)
                }
                else -> {
                    _yasin.value = YasinState(
                        error = "Surah Yasin belum dapat dimuat. " +
                            "Periksa koneksi internet lalu coba lagi."
                    )
                }
            }
        }
    }

    fun retryYasin() = loadYasin(forceRefresh = true)

    /** A-/A+ yasin-tahlil.html changeReadingSize(): langkah 0.2rem. */
    fun changeYasinTahlilFont(increase: Boolean) {
        val next = stepFontRem(_yasinTahlilFontRem.value, increase)
        _yasinTahlilFontRem.value = next
        prefs.edit().putFloat("yasinTahlilFontSize", next).apply()
    }

    /** A-/A+ doa-tahlil.html changeReadingSize(): pref terpisah. */
    fun changeDoaTahlilFont(increase: Boolean) {
        val next = stepFontRem(_doaTahlilFontRem.value, increase)
        _doaTahlilFontRem.value = next
        prefs.edit().putFloat("doaTahlilFontSize", next).apply()
    }

    private fun stepFontRem(current: Float, increase: Boolean): Float {
        // Web: naik hanya kalau < 3.4, turun hanya kalau > 1.4,
        // lalu toFixed(1) supaya tidak ada sisa float.
        val stepped = when {
            increase && current < 3.4f -> current + 0.2f
            !increase && current > 1.4f -> current - 0.2f
            else -> current
        }
        return clampFontRem((stepped * 10).roundToInt() / 10f)
    }

    private fun clampFontRem(value: Float): Float =
        value.coerceIn(1.4f, 3.4f)
}
