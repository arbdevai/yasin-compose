package com.alquran.pro.ui.prayer

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Bagian 2 — Jadwal Sholat.
 *
 * Alur web (initJadwalSholat + calculateCountdown + updateClock di
 * index.html): jam berjalan tiap detik (Asia/Jakarta), tanggal id-ID,
 * jadwal hari ini dari MyQuran v2 untuk kotaId tersimpan (default
 * '1632'), countdown ke sholat berikutnya ("Menuju SUBUH - 01:23:45",
 * kalau semua sudah lewat -> Imsak besok), baris sholat berikutnya
 * di-highlight, pilih kota lewat sheet pencarian.
 *
 * Azan Otomatis + Volume Azan (dari panel Pengaturan web): nilainya
 * disimpan di sini dan dipakai nanti. Penjadwalan azan sungguhan
 * (AlarmManager + izin exact alarm, dulu via AndroidBridge) BELUM
 * dibangun di bagian ini — lihat docs/STATE.md Bagian 2.
 */
class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("yasin_prayer", Context.MODE_PRIVATE)

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val idLocale = Locale("id", "ID")

    private val _clock = MutableStateFlow("--:--:--")
    val clock: StateFlow<String> = _clock.asStateFlow()

    private val _dateText = MutableStateFlow("Memuat tanggal...")
    val dateText: StateFlow<String> = _dateText.asStateFlow()

    /** Map nama kunci ("subuh") -> "HH:mm". */
    private val _jadwal = MutableStateFlow<Map<String, String>>(emptyMap())
    val jadwal: StateFlow<Map<String, String>> = _jadwal.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    private val _locationName = MutableStateFlow("Memuat lokasi...")
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    /** Kunci sholat berikutnya ("subuh"), untuk highlight baris. */
    private val _nextPrayer = MutableStateFlow<String?>(null)
    val nextPrayer: StateFlow<String?> = _nextPrayer.asStateFlow()

    private val _countdown = MutableStateFlow("Memuat waktu sholat...")
    val countdown: StateFlow<String> = _countdown.asStateFlow()

    private val _citySheetOpen = MutableStateFlow(false)
    val citySheetOpen: StateFlow<Boolean> = _citySheetOpen.asStateFlow()

    private val _cities = MutableStateFlow<List<CityJson>>(emptyList())
    val cities: StateFlow<List<CityJson>> = _cities.asStateFlow()

    private val _citiesLoading = MutableStateFlow(false)
    val citiesLoading: StateFlow<Boolean> = _citiesLoading.asStateFlow()

    private val _cityQuery = MutableStateFlow("")
    val cityQuery: StateFlow<String> = _cityQuery.asStateFlow()

    private var citiesLoaded = false

    /** Pengaturan azan (panel Pengaturan web) — tersimpan, dipakai Bagian 4. */
    private val _azanAuto = MutableStateFlow(prefs.getBoolean("azan_auto", false))
    val azanAuto: StateFlow<Boolean> = _azanAuto.asStateFlow()

    private val _azanVolume = MutableStateFlow(prefs.getInt("azan_volume", 20))
    val azanVolume: StateFlow<Int> = _azanVolume.asStateFlow()

    /** Kode qori web ("01".."05"); dipakai audio murottal di QuranViewModel. */
    val qori: String
        get() = prefs.getString("qori", "05") ?: "05"

    init {
        _locationName.value = prefs.getString("lokasi", "")?.takeIf { it.isNotBlank() }
            ?: "Memuat lokasi..."
        viewModelScope.launch {
            loadJadwal()
            while (isActive) {
                tickClock()
                delay(1000)
            }
        }
    }

    private fun tickClock() {
        val now = LocalDate.now(jakarta).atTime(LocalTime.now(jakarta))
        _clock.value = now.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        _dateText.value = now.format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale)
        )
        updateCountdown()
    }

    fun loadJadwal() {
        viewModelScope.launch {
            _loading.value = true
            _loadFailed.value = false
            val kotaId = prefs.getString("kota_id", "1632") ?: "1632"
            val today = LocalDate.now(jakarta)
                .format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
            val data = PrayerApi.fetchJadwal(kotaId, today)
            if (data != null) {
                val times = mapOf(
                    "imsak" to data.jadwal.imsak,
                    "subuh" to data.jadwal.subuh,
                    "terbit" to data.jadwal.terbit,
                    "dhuha" to data.jadwal.dhuha,
                    "dzuhur" to data.jadwal.dzuhur,
                    "ashar" to data.jadwal.ashar,
                    "maghrib" to data.jadwal.maghrib,
                    "isya" to data.jadwal.isya
                ).filterValues { it.isNotBlank() }
                _jadwal.value = times
                // Nama lokasi dari API (memperbaiki label default web
                // yang tidak cocok dengan kotaId-nya, lihat PrayerApi.kt).
                val name = data.lokasi.ifBlank {
                    prefs.getString("lokasi", "") ?: ""
                }
                if (name.isNotBlank()) {
                    _locationName.value = name
                    prefs.edit().putString("lokasi", name).apply()
                }
                updateCountdown()
            } else {
                _loadFailed.value = true
                _countdown.value = "Gagal memuat API Jadwal."
            }
            _loading.value = false
        }
    }

    fun retryLoad() {
        loadJadwal()
    }

    /** Persis calculateCountdown() di web. */
    private fun updateCountdown() {
        val times = _jadwal.value
        if (times.isEmpty()) return
        val now = LocalTime.now(jakarta)
        var nextKey: String? = null
        var nextTime: LocalTime? = null
        var tomorrow = false
        for ((key, _) in PRAYER_ORDER) {
            val t = parseTime(times[key]) ?: continue
            if (now.isBefore(t)) {
                nextKey = key
                nextTime = t
                break
            }
        }
        if (nextKey == null) {
            nextKey = PRAYER_ORDER.first().first
            nextTime = parseTime(times[nextKey])
            tomorrow = true
        }
        val target = nextTime ?: return
        val seconds = if (tomorrow) {
            Duration.between(now, LocalTime.MAX).seconds + 1 + target.toSecondOfDay()
        } else {
            Duration.between(now, target).seconds
        }.coerceAtLeast(0)
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        val displayName = PRAYER_ORDER.firstOrNull { it.first == nextKey }?.second
            ?: nextKey.uppercase()
        _nextPrayer.value = nextKey
        _countdown.value = "Menuju ${displayName.uppercase()} - " +
            "%02d:%02d:%02d".format(hours, minutes, secs)
    }

    private fun parseTime(value: String?): LocalTime? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalTime.parse(value.trim(), DateTimeFormatter.ofPattern("HH:mm"))
        } catch (_: Exception) {
            null
        }
    }

    fun openCitySheet() {
        _citySheetOpen.value = true
        if (!citiesLoaded) loadCities()
    }

    fun closeCitySheet() {
        _citySheetOpen.value = false
        _cityQuery.value = ""
    }

    fun onCityQueryChange(value: String) {
        _cityQuery.value = value
    }

    fun filteredCities(): List<CityJson> {
        val q = _cityQuery.value.trim().lowercase()
        if (q.isEmpty()) return _cities.value
        return _cities.value.filter { it.lokasi.lowercase().contains(q) }
    }

    private fun loadCities() {
        viewModelScope.launch {
            _citiesLoading.value = true
            val list = PrayerApi.fetchCities()
            if (list.isNotEmpty()) {
                citiesLoaded = true
                _cities.value = list
            }
            _citiesLoading.value = false
        }
    }

    fun selectCity(city: CityJson) {
        prefs.edit()
            .putString("kota_id", city.id)
            .putString("lokasi", city.lokasi)
            .apply()
        _locationName.value = city.lokasi
        closeCitySheet()
        loadJadwal()
    }

    fun setAzanAuto(enabled: Boolean) {
        _azanAuto.value = enabled
        prefs.edit().putBoolean("azan_auto", enabled).apply()
    }

    /** Volume azan web: minimal 20, maksimal 100, langkah 5. */
    fun setAzanVolume(value: Int) {
        val clamped = value.coerceIn(20, 100)
        _azanVolume.value = clamped
        prefs.edit().putInt("azan_volume", clamped).apply()
    }
}
