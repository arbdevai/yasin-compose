package com.alquran.pro.ui.quran

import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Revisi fondasi Qur'an v11.2.17.
 *
 * Alur web (index.html): loadSurahList() sekali saat buka app, filter
 * lokal dari searchInput, openSurahDetail() -> loadSurahDetail() per
 * surah, fetchTafsirV3() per ayat, executeDeepSearch() ("Cari Ayat"),
 * saveBookmark() per ayat, playVerse() audio per ayat dengan qori
 * terpilih. "Simpan Offline" web (unduh JSON via NativeManager)
 * diganti cache hybrid permanen di sini (lihat QuranCache.kt).
 *
 * Perilaku audio web (playVerse, index.html:781-786): per ayat SAJA
 * (playMode 'single', onended -> stop, kecuali repeat/infinite yang
 * tidak di-port). TIDAK ada putar-otomatis ke ayat berikutnya — dan
 * native mempertahankannya: onCompletion hanya mematikan ikon play.
 * Tombol web "Putar Semua" (playAllVerses) belum di-port, sengaja.
 *
 * Qori: dipilih di halaman Al-Qur'an (bukan cuma Pengaturan),
 * tersimpan di prefs "yasin_prayer" key "qori", default "05".
 * Daftar + pref yang sama dipakai ulang Pengaturan (Bagian 4).
 */
data class QuranUiState(
    val surahs: List<SurahJson> = emptyList(),
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    /** True = daftar yang tampil berasal dari cache karena network gagal. */
    val isOffline: Boolean = false,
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
    val targetAyah: Int? = null,
    /** Gagal muat dan TIDAK ada cache: tampilkan di detail, jangan buang ke daftar. */
    val error: String = "",
    /** True = detail yang tampil berasal dari cache karena network gagal. */
    val offline: Boolean = false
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
    private val cache = QuranCache(application.applicationContext)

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

    /** Kode qori terpilih ("01".."05"), dari prefs yasin_prayer. */
    private val _selectedQori = MutableStateFlow(
        prayerPrefs.getString("qori", DEFAULT_QORI) ?: DEFAULT_QORI
    )
    val selectedQori: StateFlow<String> = _selectedQori.asStateFlow()

    /** Pesan error audio streaming; null = tidak ada. Ditampilkan di detail. */
    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    /** True sesaat setelah "Cari Surah" ditekan — search field difokuskan. */
    private val _focusSearch = MutableStateFlow(false)
    val focusSearch: StateFlow<Boolean> = _focusSearch.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    /** Generasi audio: tiap stop/ganti qori/tutup menaikkan; callback
     * prepare dari generasi lama diabaikan + player-nya di-release. */
    private var playGeneration = 0
    /** Generasi detail/tafsir: fetch yang kembali setelah user pindah
     * surah / menutup detail / menutup dialog diabaikan. */
    private var detailGeneration = 0
    private var tafsirGeneration = 0
    private var listJob: Job? = null

    init {
        loadSurahList()
    }

    /**
     * Cache-first: tampilkan cache langsung kalau ada, lalu fetch
     * network di background dan timpa cache + refresh UI. Offline:
     * cache tetap tampil + isOffline (badge "Offline"). Belum pernah
     * dimuat dan offline: loadFailed + tombol coba lagi.
     * Dijaga listJob supaya retry tidak menumpuk dua fetch bersamaan;
     * tidak ada lagi flag listLoaded yang mengunci retry (cacat lama).
     */
    fun loadSurahList() {
        if (listJob?.isActive == true) return
        listJob = viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { cache.readSurahList() }
            if (!cached.isNullOrEmpty()) {
                _uiState.value = _uiState.value.copy(
                    surahs = cached, loading = false, loadFailed = false, isOffline = false
                )
            } else {
                _uiState.value = _uiState.value.copy(loading = true, loadFailed = false)
            }
            val fresh = QuranApi.fetchSurahList()
            if (!fresh.isNullOrEmpty()) {
                withContext(Dispatchers.IO) { cache.writeSurahList(fresh) }
                _uiState.value = _uiState.value.copy(
                    surahs = fresh, loading = false, loadFailed = false, isOffline = false
                )
            } else if (!cached.isNullOrEmpty()) {
                _uiState.value = _uiState.value.copy(loading = false, isOffline = true)
            } else {
                _uiState.value = _uiState.value.copy(loading = false, loadFailed = true)
            }
        }
    }

    fun retryLoad() {
        loadSurahList()
    }

    /** Ganti qori: simpan ke pref yang sama, hentikan audio lama. */
    fun setQori(code: String) {
        if (code !in QORI_LIST.map { it.code }) return
        if (code == _selectedQori.value) return
        prayerPrefs.edit().putString("qori", code).apply()
        _selectedQori.value = code
        stopAudio()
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

    /**
     * Buka detail surah (tap surah row / hasil deep search).
     * Cache-first seperti daftar. Gagal + ada cache: tampilkan cache
     * + badge offline. Gagal + tanpa cache: TETAP di detail dengan
     * pesan error + tombol coba lagi (cacat lama: dibuang ke daftar
     * tanpa pesan). forceRefresh = coba lagi dari tombol di detail.
     */
    fun openSurah(nomor: Int, targetAyah: Int? = null, forceRefresh: Boolean = false) {
        stopAudio()
        val current = _detail.value
        if (!forceRefresh && current != null && current.detail.nomor == nomor &&
            current.detail.ayat.isNotEmpty() && !current.loading
        ) {
            _detail.value = current.copy(targetAyah = targetAyah, error = "")
            return
        }
        val generation = ++detailGeneration
        viewModelScope.launch {
            val cached = if (forceRefresh) null
            else withContext(Dispatchers.IO) { cache.readSurahDetail(nomor) }
            // User sudah pindah surah / menutup detail selagi baca cache.
            if (generation != detailGeneration) return@launch
            if (cached != null) {
                _detail.value = SurahDetailState(
                    detail = cached, loading = false,
                    targetAyah = targetAyah, offline = false
                )
            } else if (!(forceRefresh && current?.detail?.nomor == nomor)) {
                _detail.value = SurahDetailState(
                    detail = SurahDetailJson(nomor = nomor),
                    loading = true, targetAyah = targetAyah
                )
            }
            val fresh = QuranApi.fetchSurahDetail(nomor)
            if (generation != detailGeneration) return@launch
            if (fresh != null) {
                withContext(Dispatchers.IO) { cache.writeSurahDetail(fresh) }
                _detail.value = SurahDetailState(
                    detail = fresh, loading = false, targetAyah = targetAyah
                )
            } else if (cached != null) {
                _detail.value = _detail.value?.copy(loading = false, offline = true)
            } else if (forceRefresh && current?.detail?.nomor == nomor &&
                current.detail.ayat.isNotEmpty()
            ) {
                _detail.value = current.copy(
                    loading = false, offline = true, targetAyah = targetAyah
                )
            } else {
                _detail.value = SurahDetailState(
                    detail = SurahDetailJson(nomor = nomor),
                    loading = false, targetAyah = targetAyah,
                    error = "Gagal memuat surah. Periksa koneksi internet lalu coba lagi."
                )
            }
        }
    }

    fun retryDetail() {
        val nomor = _detail.value?.detail?.nomor ?: return
        openSurah(nomor, forceRefresh = true)
    }

    fun closeDetail() {
        detailGeneration++
        stopAudio()
        _detail.value = null
        _tafsir.value = null
        _audioError.value = null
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
            if (results == null) {
                // Gagal network: jangan tampilkan "tidak ada hasil".
                _uiState.value = _uiState.value.copy(
                    searching = false,
                    searchError = "Tidak ada koneksi. Periksa internet lalu coba lagi."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    searching = false, searchResults = results
                )
            }
        }
    }

    fun clearSearchResults() {
        _uiState.value = _uiState.value.copy(searchResults = null, searchQuery = "")
    }

    /**
     * Tafsir satu ayat (sheet web -> dialog native). Cache-first per
     * ayat (key surah:ayat): dialog yang sama tidak fetch ulang.
     */
    fun showTafsir(surah: Int, ayah: Int, surahName: String) {
        val generation = ++tafsirGeneration
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { cache.readTafsir(surah, ayah) }
            if (generation != tafsirGeneration) return@launch
            if (cached != null) {
                _tafsir.value = TafsirState(
                    surahName = surahName, ayahNumber = ayah,
                    text = cached.ifBlank { "Tafsir tidak tersedia." },
                    loading = false
                )
            } else {
                _tafsir.value = TafsirState(
                    surahName = surahName, ayahNumber = ayah, text = "", loading = true
                )
            }
            val text = QuranApi.fetchTafsir(surah, ayah)
            if (generation != tafsirGeneration) return@launch
            if (text.isNotBlank()) {
                withContext(Dispatchers.IO) { cache.writeTafsir(surah, ayah, text) }
                _tafsir.value = TafsirState(
                    surahName = surahName, ayahNumber = ayah,
                    text = text, loading = false
                )
            } else if (cached == null) {
                _tafsir.value = TafsirState(
                    surahName = surahName, ayahNumber = ayah,
                    text = "Tafsir tidak tersedia.", loading = false
                )
            }
            // Fetch gagal tapi cache ada: biarkan tampilan cache apa adanya.
        }
    }

    fun dismissTafsir() {
        tafsirGeneration++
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

    /**
     * Audio murottal per ayat, streaming URL sesuai qori terpilih
     * (JANGAN download file audio). Per ayat saja, tanpa auto-next
     * (perilaku web playVerse mode single).
     *
     * Generasi playGeneration menutup race lama: ketuk ayat lain /
     * ganti qori / tutup detail selagi prepareAsync berjalan ->
     * callback prepare generasi lama diabaikan dan player-nya
     * di-release, jadi tidak pernah ada dua audio bersamaan atau
     * ikon play yang nyangkut di ayat yang salah.
     */
    fun togglePlayAyah(index: Int, ayah: AyahJson) {
        if (_playingIndex.value == index) {
            stopAudio()
            return
        }
        val url = ayah.audio.urlForQori(_selectedQori.value)
        if (url.isBlank()) {
            _audioError.value = "Audio tidak tersedia untuk qori ini."
            return
        }
        stopAudio()
        _audioError.value = null
        val generation = ++playGeneration
        viewModelScope.launch {
            try {
                val player = MediaPlayer()
                if (generation != playGeneration) {
                    try { player.release() } catch (_: Exception) { }
                    return@launch
                }
                mediaPlayer = player
                player.setDataSource(url)
                player.setOnPreparedListener { prepared ->
                    if (generation == playGeneration && mediaPlayer == prepared) {
                        _playingIndex.value = index
                        prepared.start()
                    } else {
                        try { prepared.release() } catch (_: Exception) { }
                    }
                }
                player.setOnCompletionListener {
                    // Per ayat saja: selesai -> berhenti, tanpa auto-next.
                    if (generation == playGeneration) _playingIndex.value = null
                }
                player.setOnErrorListener { failed, _, _ ->
                    if (generation == playGeneration) {
                        _playingIndex.value = null
                        _audioError.value =
                            "Gagal memutar audio. Periksa koneksi internet."
                        if (mediaPlayer == failed) mediaPlayer = null
                        try { failed.release() } catch (_: Exception) { }
                    }
                    true
                }
                player.prepareAsync()
            } catch (_: Exception) {
                if (generation == playGeneration) {
                    _playingIndex.value = null
                    _audioError.value =
                        "Gagal memutar audio. Periksa koneksi internet."
                }
            }
        }
    }

    /** Stop + release. Dipanggil saat: ganti qori, tutup detail,
     * pindah ayat/halaman, ViewModel cleared. */
    fun stopAudio() {
        playGeneration++
        _playingIndex.value = null
        val player = mediaPlayer
        mediaPlayer = null
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
    }

    fun clearAudioError() {
        _audioError.value = null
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
