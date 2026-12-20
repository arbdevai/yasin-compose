package com.alquran.pro.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * State Home + navigasi aplikasi.
 *
 * Kutipan mengikuti renderRandomHomeQuote() di index.html: pilih acak,
 * jangan ulangi kutipan sebelumnya dalam satu sesi.
 *
 * Navigasi (v11.2.19): destinasi halaman ([AppDestination]) dipisah
 * dari tab bar bawah ([HomeTab]). Halaman tile (Kalender, Kalender
 * Jawa) adalah destinasi sendiri dengan selectedTab = null — tidak
 * ada tab bawah yang ditandai aktif untuk halaman yang bukan tab.
 * Tasbih (v11.2.20) tile sekaligus tab: destinasi TASBIH menandai
 * tab Tasbih aktif. Cluster Tahlil (v11.2.21): TAHLIL tab bawah
 * (tab Tahlil aktif); YASIN_TAHLIL / DOA_TAHLIL / HADROH halaman
 * tile dengan selectedTab = null.
 */
class HomeViewModel : ViewModel() {

    private val _quote = MutableStateFlow(HomeQuotes[2])
    val quote: StateFlow<HomeQuote> = _quote.asStateFlow()

    private val _destination = MutableStateFlow(AppDestination.HOME)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    /** Tab bawah yang aktif; null = halaman tile (bukan tab bawah). */
    private val _selectedTab = MutableStateFlow<HomeTab?>(HomeTab.HOME)
    val selectedTab: StateFlow<HomeTab?> = _selectedTab.asStateFlow()

    private var lastQuoteIndex = -1

    init {
        pickRandomQuote()
    }

    fun pickRandomQuote() {
        val available = HomeQuotes.indices.filter { it != lastQuoteIndex }
        val index = available[Random.nextInt(available.size)]
        lastQuoteIndex = index
        _quote.value = HomeQuotes[index]
    }

    /** Pindah ke destinasi halaman (tile Home / back sistem). */
    fun navigateTo(destination: AppDestination) {
        _destination.value = destination
        _selectedTab.value = when (destination) {
            AppDestination.HOME -> HomeTab.HOME
            AppDestination.QURAN -> HomeTab.QURAN
            AppDestination.JADWAL -> HomeTab.JADWAL
            AppDestination.KALENDER, AppDestination.KALENDER_JAWA -> null
            AppDestination.TASBIH -> HomeTab.TASBIH
            AppDestination.TAHLIL -> HomeTab.TAHLIL
            // Halaman tile cluster Tahlil bukan tab bawah.
            AppDestination.YASIN_TAHLIL,
            AppDestination.DOA_TAHLIL,
            AppDestination.HADROH -> null
        }
    }

    /** Ketukan tab bar bawah. */
    fun selectTab(tab: HomeTab) {
        when (tab) {
            HomeTab.HOME -> navigateTo(AppDestination.HOME)
            HomeTab.QURAN -> navigateTo(AppDestination.QURAN)
            HomeTab.JADWAL -> navigateTo(AppDestination.JADWAL)
            HomeTab.TASBIH -> navigateTo(AppDestination.TASBIH)
            HomeTab.TAHLIL -> navigateTo(AppDestination.TAHLIL)
        }
    }

    /** Back sistem dari halaman mana pun kembali ke Home. */
    fun backToHome() {
        navigateTo(AppDestination.HOME)
    }
}
