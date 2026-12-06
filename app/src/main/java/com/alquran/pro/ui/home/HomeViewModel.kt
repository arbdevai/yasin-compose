package com.alquran.pro.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * State Home, mengikuti renderRandomHomeQuote() di index.html:
 * pilih kutipan acak, jangan ulangi kutipan sebelumnya dalam satu sesi.
 * Web memakai sessionStorage; di sini indeks terakhir disimpan di ViewModel
 * (hidup selama satu sesi proses, sama seperti sessionStorage per tab).
 */
class HomeViewModel : ViewModel() {

    private val _quote = MutableStateFlow(HomeQuotes[2])
    val quote: StateFlow<HomeQuote> = _quote.asStateFlow()

    private val _selectedTab = MutableStateFlow(HomeTab.HOME)
    val selectedTab: StateFlow<HomeTab> = _selectedTab.asStateFlow()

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

    fun selectTab(tab: HomeTab) {
        _selectedTab.value = tab
    }
}
