package com.alquran.pro.ui.calendar

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * State kedua kalender. Bulan aktif tiap kalender disimpan terpisah
 * (menggeser bulan Hijriah tidak menggeser bulan Jawa, seperti dua
 * halaman web yang terpisah). Koreksi NU/Hilal disimpan di prefs
 * "yasin_calendar" key "hijriAdj" (padanan localStorage web),
 * dibatasi -3..+3 persis changeAdj web.
 *
 * Data libur: cache file dulu, fetch background sekali per proses.
 * Ganti bulan / koreksi tidak fetch ulang.
 */
class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs =
        application.getSharedPreferences("yasin_calendar", Context.MODE_PRIVATE)
    private val holidayRepository = HolidayRepository(application)

    private val _hijriMonth = MutableStateFlow(YearMonth.now())
    val hijriMonth: StateFlow<YearMonth> = _hijriMonth.asStateFlow()

    private val _jawaMonth = MutableStateFlow(YearMonth.now())
    val jawaMonth: StateFlow<YearMonth> = _jawaMonth.asStateFlow()

    private val _hijriAdj = MutableStateFlow(
        prefs.getInt(KEY_HIJRI_ADJ, 0).coerceIn(-3, 3)
    )
    val hijriAdj: StateFlow<Int> = _hijriAdj.asStateFlow()

    private val _holidays =
        MutableStateFlow<Map<LocalDate, HolidayEntry>>(emptyMap())
    val holidays: StateFlow<Map<LocalDate, HolidayEntry>> =
        _holidays.asStateFlow()

    init {
        // Cache-first: tampilkan cache persisten langsung, lalu refresh.
        _holidays.value = holidayRepository.readCache()
        viewModelScope.launch {
            holidayRepository.fetchAndCache()?.let { fresh ->
                _holidays.value = fresh
            }
        }
    }

    fun changeHijriMonth(delta: Long) {
        _hijriMonth.value = clampMonth(_hijriMonth.value.plusMonths(delta))
    }

    fun setHijriMonth(yearMonth: YearMonth) {
        _hijriMonth.value = clampMonth(yearMonth)
    }

    fun changeJawaMonth(delta: Long) {
        _jawaMonth.value = clampMonth(_jawaMonth.value.plusMonths(delta))
    }

    fun setJawaMonth(yearMonth: YearMonth) {
        _jawaMonth.value = clampMonth(yearMonth)
    }

    /** Aksi "Hari ini" kalender Jawa (goToday web). */
    fun jawaGoToday() {
        _jawaMonth.value = YearMonth.now()
    }

    /** Koreksi NU/Hilal -3..+3, persis changeAdj web. */
    fun changeAdj(delta: Int) {
        val next = (_hijriAdj.value + delta).coerceIn(-3, 3)
        if (next == _hijriAdj.value) return
        _hijriAdj.value = next
        prefs.edit().putInt(KEY_HIJRI_ADJ, next).apply()
    }

    /**
     * Batas navigasi 1900..2100: HijrahDate (Umm al-Qura) tidak
     * mencakup tahun sangat jauh; di dalam rentang ini konversi
     * lokal selalu berhasil, grid tidak pernah kosong.
     */
    private fun clampMonth(yearMonth: YearMonth): YearMonth = when {
        yearMonth.year < MIN_YEAR -> YearMonth.of(MIN_YEAR, 1)
        yearMonth.year > MAX_YEAR -> YearMonth.of(MAX_YEAR, 12)
        else -> yearMonth
    }

    private companion object {
        const val KEY_HIJRI_ADJ = "hijriAdj"
        const val MIN_YEAR = 1900
        const val MAX_YEAR = 2100
    }
}
