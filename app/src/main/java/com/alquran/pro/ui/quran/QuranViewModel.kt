package com.alquran.pro.ui.quran

import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Bagian 2 — Al-Qur'an.
 *
 * Alur web (index.html): loadSurahList() sekali saat buka app, filter
 * lokal dari searchInput, openSurahDetail() -> loadSurahDetail() per
 * surah, fetchTafsirV3() per ayat, executeDeepSearch() ("Cari Ayat"),
 * saveBookmark() per ayat, playVerse() audio per ayat dengan qori
 * terpilih. Semua itu di sini, kecuali "Simpan Offline" (unduh JSON
 * surah ke storage native) — belum, lihat docs/STATE.md Bagian 2.
 *
 * Qori default "05" (Misyari Rasyid Al-Afasi) supaya audio langsung
 * bisa diputar; di web qori wajib dipilih dulu lewat Pengaturan.
 * Pilihan qori nanti dipindah ke halaman Pengaturan (Bagian 4).
 */
data class QuranUiState(
    val surahs: List<SurahJson> = emptyList(),
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val query: String = "",
    /** Hasil "Cari Ayat" (deep search). null = tampilkan daftar surah. */
    val searchResults: List<SearchHitJson>? = null,
    val searchQuery: String = "",
    val searching: Boolean = false,
    val searchError: String = ""
)

data class SurahDetailState(
    val detail: SurahDetailJson,
    val loading: Boolean = false,
    /** Ayat tujuan dari hasil deep search — di-scroll + di-highlight. */
    val targetAyah: Int? = null
)

data class TafsirState(
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val loading: Boolean = false
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("yasin_bookmarks", Context.MODE_PRIVATE)
    private val prayerPrefs = application.getSharedPreferences("yasin_prayer", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(QuranUiState())
    val uiState: StateFlow<QuranUiState> = _uiState.asStateFlow()

    private val _detail = MutableStateFlow<SurahDetailState?>(null)
    val detail: StateFlow<SurahDetailState?> = _detail.asStateFlow()

    private val _tafsir = MutableStateFlow<TafsirState?>(null)
    val tafsir: StateFlow<TafsirState?> = _tafsir.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<Set<String>> = _bookmarks.asStateFlow()

    /** Indeks ayat yang sedang diputar; null = tidak ada yang bunyi. */
    private val _playingIndex = MutableStateFlow<Int?>(null)
    val playingIndex: StateFlow<Int?> = _playingIndex.asStateFlow()

    /** True sesaat setelah "Cari Surah" ditekan — search field difokuskan. */
    private val _focusSearch = MutableStateFlow(false)
    val focusSearch: StateFlow<Boolean> = _focusSearch.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var listLoaded = false

    init {
        loadSurahList()
    }

    fun loadSurahList() {
        if (listLoaded) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, loadFailed = false)
            val list = QuranApi.fetchSurahList()
            if (list.isNullOrEmpty()) {
                _uiState.value = _uiState.value.copy(loading = false, loadFailed = true)
            } else {
                listLoaded = true
                _uiState.value = _uiState.value.copy(
                    surahs = list, loading = false, loadFailed = false
                )
            }
        }
    }

    fun retryLoad() {
        listLoaded = false
        loadSurahList()
    }

    /** Filter lokal persis web: nama Arab / nama Latin / nomor. */
    fun onQueryChange(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
    }

    fun filteredSurahs(): List<SurahJson> {
        val q = _uiState.value.query.trim().lowercase()
        if (q.isEmpty()) return _uiState.value.surahs
        return _uiState.value.surahs.filter {
            it.nama.lowercase().contains(q) ||
                it.namaLatin.lowercase().contains(q) ||
                it.nomor.toString().contains(q)
        }
    }

    fun surahLatinName(nomor: Int): String {
        return _uiState.value.surahs.firstOrNull { it.nomor == nomor }?.namaLatin
            ?: "Surah $nomor"
    }

    /** Buka detail surah (tap surah row / hasil deep search). */
    fun openSurah(nomor: Int, targetAyah: Int? = null) {
        stopAudio()
        val cached = _detail.value
        if (cached != null && cached.detail.nomor == nomor && !cached.loading) {
            _detail.value = cached.copy(targetAyah = targetAyah)
            return
        }
        viewModelScope.launch {
            _detail.value = SurahDetailState(
                detail = SurahDetailJson(nomor = nomor),
                loading = true,
                targetAyah = targetAyah
            )
            val data = QuranApi.fetchSurahDetail(nomor)
            if (data != null) {
                _detail.value = SurahDetailState(
                    detail = data, loading = false, targetAyah = targetAyah
                )
            } else {
                // Gagal muat: kembali ke daftar, tandai lewat loadFailed.
                _detail.value = null
                _uiState.value = _uiState.value.copy(loadFailed = true)
            }
        }
    }

    fun closeDetail() {
        stopAudio()
        _detail.value = null
        _tafsir.value = null
    }

    fun clearTargetAyah() {
        _detail.value = _detail.value?.copy(targetAyah = null)
    }

    /** "Cari Ayat" — deep search MyQuran, minimal 3 karakter (seperti web). */
    fun searchAyat() {
        val keyword = _uiState.value.query.trim()
        if (keyword.length < 3) {
            _uiState.value = _uiState.value.copy(
                searchError = "Masukkan minimal 3 karakter."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                searching = true, searchError = "", searchQuery = keyword
            )
            val results = QuranApi.searchAyat(keyword)
            _uiState.value = _uiState.value.copy(
                searching = false, searchResults = results
            )
        }
    }

    fun clearSearchResults() {
        _uiState.value = _uiState.value.copy(searchResults = null, searchQuery = "")
    }

    /** Tafsir satu ayat (sheet web -> dialog native). */
    fun showTafsir(surah: Int, ayah: Int, surahName: String) {
        viewModelScope.launch {
            _tafsir.value = TafsirState(
                surahName = surahName, ayahNumber = ayah, text = "", loading = true
            )
            val text = QuranApi.fetchTafsir(surah, ayah)
            _tafsir.value = TafsirState(
                surahName = surahName,
                ayahNumber = ayah,
                text = text.ifBlank { "Tafsir tidak tersedia." },
                loading = false
            )
        }
    }

    fun dismissTafsir() {
        _tafsir.value = null
    }

    /** Bookmark per ayat, disimpan lokal (dipakai halaman Hafalan, Bagian 4). */
    fun toggleBookmark(surah: Int, ayah: Int) {
        val key = "$surah:$ayah"
        val current = _bookmarks.value.toMutableSet()
        if (current.contains(key)) current.remove(key) else current.add(key)
        _bookmarks.value = current
        prefs.edit().putStringSet("bookmarks", current).apply()
    }

    fun isBookmarked(surah: Int, ayah: Int): Boolean {
        return _bookmarks.value.contains("$surah:$ayah")
    }

    private fun loadBookmarks(): Set<String> {
        return prefs.getStringSet("bookmarks", emptySet()) ?: emptySet()
    }

    /** Audio murottal per ayat, qori dari preferensi (default "05"). */
    fun togglePlayAyah(index: Int, ayah: AyahJson) {
        if (_playingIndex.value == index) {
            stopAudio()
            return
        }
        val qori = prayerPrefs.getString("qori", "05") ?: "05"
        val url = ayah.audio.urlForQori(qori)
        if (url.isBlank()) return
        stopAudio()
        viewModelScope.launch {
            try {
                val player = MediaPlayer()
                mediaPlayer = player
                player.setDataSource(url)
                player.setOnPreparedListener {
                    _playingIndex.value = index
                    it.start()
                }
                player.setOnCompletionListener {
                    _playingIndex.value = null
                }
                player.setOnErrorListener { _, _, _ ->
                    _playingIndex.value = null
                    true
                }
                player.prepareAsync()
            } catch (_: Exception) {
                _playingIndex.value = null
            }
        }
    }

    fun stopAudio() {
        _playingIndex.value = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun requestSearchFocus() {
        _focusSearch.value = true
    }

    fun clearSearchFocus() {
        _focusSearch.value = false
    }

    override fun onCleared() {
        stopAudio()
        super.onCleared()
    }
}
