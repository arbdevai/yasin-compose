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
 * v11.2.18: mini player + Putar Semua + repeat/infinite di-port 1:1
 * (lihat PlayerState + playAyah/playAllVerses/executePlay di bawah).
 * Logika onended persis web: single -> ulang ayat yang sama sampai
 * targetRepeat / infinite; all -> maju ayat dulu, ulang surah dari
 * ayat 1 hanya di ujung surah.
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

/**
 * Mini player v11.2.18 — mesin murottal 1:1 web (index.html:682-850).
 *
 * playMode 'single' | 'all', targetRepeat 0..8 (siklus toggleRepeat),
 * isInfiniteLoop, currentRepeatCount — persis variabel global web.
 * Web TIDAK punya auto-next di luar mode all; native juga tidak.
 */
enum class PlayMode { SINGLE, ALL }

data class PlayerState(
    /** Pill terlihat = audio bunyi (atau sedang disiapkan). */
    val visible: Boolean = false,
    /** True selagi prepareAsync berjalan — subtext "Menyiapkan...". */
    val preparing: Boolean = false,
    /** Nomor ayat yang sedang bunyi (bukan indeks list). */
    val ayahNumber: Int = 0,
    val mode: PlayMode = PlayMode.SINGLE,
    val targetRepeat: Int = 0,
    val currentRepeatCount: Int = 0,
    val isInfiniteLoop: Boolean = false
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

    /** State mini player (v11.2.18) — 1:1 variabel mesin murottal web. */
    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    /** Indeks ayat yang sedang bunyi di daftar detail (web: currentIndex). */
    private var currentIndex = 0

    /**
     * Ukuran font Arab ayat (sp). Web: currentFontSize rem, awal 2rem,
     * langkah FONT_STEP 0.2rem, MIN 1.2rem, MAX 3.5rem (index.html:672-674,
     * 1398-1403). 1rem = 16sp: awal 35sp (= 2.2rem CSS .text-arab yang
     * dipakai native sejak v11.2.15), langkah 3.2sp, min 19.2sp, max 56sp.
     * Tersimpan di prefs "yasin_prayer" key "arab_font_size_sp".
     */
    private val _arabFontSizeSp = MutableStateFlow(
        prayerPrefs.getFloat("arab_font_size_sp", 35f)
    )
    val arabFontSizeSp: StateFlow<Float> = _arabFontSizeSp.asStateFlow()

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
     * Audio murottal, streaming URL sesuai qori terpilih (JANGAN
     * download file audio). Mesin 1:1 web (index.html:732-850).
     *
     * playVerse(index): mode single, currentIndex=index,
     * repeatCount=0, executePlay(). playAllVerses(): mode all,
     * currentIndex=0, repeatCount=0, executePlay().
     *
     * Generasi playGeneration menutup race lama: ketuk ayat lain /
     * ganti qori / tutup detail selagi prepareAsync berjalan ->
     * callback prepare generasi lama diabaikan dan player-nya
     * di-release, jadi tidak pernah ada dua audio bersamaan atau
     * ikon play yang nyangkut di ayat yang salah.
     */
    fun togglePlayAyah(index: Int, ayah: AyahJson) {
        if (_playerState.value.visible && currentIndex == index) {
            stopAudio()
            return
        }
        playAyah(index)
    }

    /** Web playVerse(index): putar satu ayat, mode single. */
    fun playAyah(index: Int) {
        val ayat = _detail.value?.detail?.ayat ?: return
        if (index !in ayat.indices) return
        currentIndex = index
        _playerState.value = _playerState.value.copy(
            mode = PlayMode.SINGLE, currentRepeatCount = 0
        )
        executePlay()
    }

    /** Web playAllVerses(): putar surah dari ayat 1, mode all. */
    fun playAllVerses() {
        val ayat = _detail.value?.detail?.ayat ?: return
        if (ayat.isEmpty()) return
        currentIndex = 0
        _playerState.value = _playerState.value.copy(
            mode = PlayMode.ALL, currentRepeatCount = 0
        )
        executePlay()
    }

    /**
     * Web toggleRepeat(): 0 -> 1 -> ... -> 8 -> 0. Badge mini player
     * menampilkan angka selama targetRepeat > 0. currentRepeatCount
     * di-reset ke 0 tiap ganti target (persis web).
     */
    fun toggleRepeat() {
        val state = _playerState.value
        val next = if (state.targetRepeat >= 8) 0 else state.targetRepeat + 1
        _playerState.value = state.copy(
            targetRepeat = next, currentRepeatCount = 0
        )
    }

    /** Web toggleInfinite(): balik isInfiniteLoop. */
    fun toggleInfinite() {
        val state = _playerState.value
        _playerState.value = state.copy(isInfiniteLoop = !state.isInfiniteLoop)
    }

    /**
     * Web changeFontSize(): A+ / A- ubah ukuran font Arab, langkah
     * 0.2rem (3.2sp), min 1.2rem (19.2sp), max 3.5rem (56sp).
     * Tersimpan di pref supaya bertahan lewat restart app.
     */
    fun changeFontSize(increase: Boolean) {
        val current = _arabFontSizeSp.value
        val next = if (increase) current + 3.2f else current - 3.2f
        val clamped = next.coerceIn(19.2f, 56f)
        if (clamped == current) return
        prayerPrefs.edit().putFloat("arab_font_size_sp", clamped).apply()
        _arabFontSizeSp.value = clamped
    }

    /**
     * Web executePlay(): ambil URL audio ayat currentIndex sesuai
     * qori, prepareAsync streaming, tampilkan mini player +
     * subtext + highlight ayat. onended persis web:
     * - single: infinite -> ulang ayat yang sama; else kalau
     *   currentRepeatCount < targetRepeat -> count++ lalu ulang
     *   ayat yang sama; else stopAudio().
     * - all: currentIndex++ dulu; kalau masih ada ayat -> lanjut
     *   ayat berikutnya (tanpa nambah repeat); kalau sudah ujung
     *   surah -> infinite: index=0 ulang dari ayat 1; else kalau
     *   count < target -> count++, index=0, ulang surah; else stop.
     * Nilai repeat/infinite/mode dibaca SAAT onended (bukan saat
     * play dimulai), supaya tap tombol repeat selagi bunyi langsung
     * berlaku — seperti web yang membaca variabel globalnya.
     */
    private fun executePlay() {
        val ayat = _detail.value?.detail?.ayat ?: return
        if (currentIndex !in ayat.indices) {
            stopAudio()
            return
        }
        val ayah = ayat[currentIndex]
        val url = ayah.audio.urlForQori(_selectedQori.value)
        if (url.isBlank()) {
            _audioError.value = "Audio tidak tersedia untuk qori ini."
            stopAudio()
            return
        }
        stopAudio()
        _audioError.value = null
        _playerState.value = _playerState.value.copy(
            visible = true, preparing = true, ayahNumber = ayah.nomorAyat
        )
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
                        _playerState.value = _playerState.value.copy(preparing = false)
                        _playingIndex.value = currentIndex
                        prepared.start()
                    } else {
                        try { prepared.release() } catch (_: Exception) { }
                    }
                }
                player.setOnCompletionListener {
                    if (generation != playGeneration) return@setOnCompletionListener
                    val state = _playerState.value
                    if (state.mode == PlayMode.SINGLE) {
                        when {
                            state.isInfiniteLoop -> executePlay()
                            state.currentRepeatCount < state.targetRepeat -> {
                                _playerState.value = state.copy(
                                    currentRepeatCount = state.currentRepeatCount + 1
                                )
                                executePlay()
                            }
                            else -> stopAudio()
                        }
                    } else {
                        currentIndex++
                        val verses = _detail.value?.detail?.ayat ?: emptyList()
                        if (currentIndex < verses.size) {
                            executePlay()
                        } else if (state.isInfiniteLoop) {
                            currentIndex = 0
                            executePlay()
                        } else if (state.currentRepeatCount < state.targetRepeat) {
                            _playerState.value = state.copy(
                                currentRepeatCount = state.currentRepeatCount + 1
                            )
                            currentIndex = 0
                            executePlay()
                        } else {
                            stopAudio()
                        }
                    }
                }
                player.setOnErrorListener { failed, _, _ ->
                    if (generation == playGeneration) {
                        _playingIndex.value = null
                        _playerState.value = _playerState.value.copy(
                            visible = false, preparing = false
                        )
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
                    _playerState.value = _playerState.value.copy(
                        visible = false, preparing = false
                    )
                    _audioError.value =
                        "Gagal memutar audio. Periksa koneksi internet."
                }
            }
        }
    }

    /**
     * Stop + release (web stopAudio: pause, sembunyikan mini player,
     * hapus highlight ayat). Dipanggil saat: ganti qori, tutup
     * detail, pindah ayat/halaman, tap tombol stop, ViewModel cleared.
     * targetRepeat / isInfiniteLoop / playMode TIDAK di-reset di sini
     * (web juga mempertahankannya; di-reset oleh playVerse/playAll
     * saat putar baru dimulai, dan count di-reset toggleRepeat).
     */
    fun stopAudio() {
        playGeneration++
        _playingIndex.value = null
        _playerState.value = _playerState.value.copy(
            visible = false, preparing = false
        )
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
