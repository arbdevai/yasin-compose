package com.alquran.pro.ui.prayer

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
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
 * Bagian 2 — Jadwal Sholat. Revisi v11.2.16: auto-detect lokasi GPS.
 *
 * Alur web (initJadwalSholat + autoDetectLocationFromGPS() di
 * index.html): jam berjalan tiap detik (Asia/Jakarta), tanggal id-ID,
 * jadwal hari ini dari MyQuran v2 untuk kotaId tersimpan (default
 * '1632' = KOTA KEDIRI), countdown ke sholat berikutnya ("Menuju
 * SUBUH - 01:23:45", kalau semua sudah lewat -> Imsak besok), baris
 * sholat berikutnya di-highlight, pilih kota lewat dialog pencarian.
 *
 * Auto-detect (v11.2.16): jalan saat pertama kali buka Jadwal kalau
 * belum pernah terdeteksi DAN belum pernah pilih manual. Izin lokasi
 * (ACCESS_FINE_LOCATION) diminta lewat popup sistem — tapi TIDAK
 * dipop otomatis saat pertama buka: kalau izin belum ada, halaman
 * menampilkan penjelasan di kartu lokasi dan deteksi jalan saat
 * pengguna mengetuk kartu lokasi. Ketuk kartu lokasi kapan saja =
 * deteksi ulang. Hasil tersimpan di prefs "yasin_prayer" (kota_id +
 * lokasi + hasAutoDetectedLocation) supaya tidak deteksi ulang tiap
 * buka. Gagal deteksi (GPS mati / izin ditolak / nama tidak ada di
 * daftar / offline) TIDAK PERNAH mengosongkan jadwal: jadwal kota
 * sebelumnya / default tetap tampil + pesan jelas + dialog pilih
 * kota manual dibuka.
 *
 * Pengaturan azan (toggle + volume) TETAP tersimpan di prefs yang
 * sama dan dipakai Pengaturan Bagian 4 — kartunya hanya dipindah
 * dari halaman ini, nilainya tidak dihapus / di-reset.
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

    /** Pesan status deteksi lokasi (null = tidak ada pesan). */
    private val _detectNotice = MutableStateFlow<DetectNotice?>(null)
    val detectNotice: StateFlow<DetectNotice?> = _detectNotice.asStateFlow()

    /** True selama GPS + reverse geocode + pencocokan berjalan. */
    private val _detecting = MutableStateFlow(false)
    val detecting: StateFlow<Boolean> = _detecting.asStateFlow()

    /**
     * Pemicu popup izin lokasi. Screen mengamati angka ini: tiap
     * kenaikan -> ActivityResultLauncher meminta ACCESS_FINE_LOCATION.
     * ViewModel tidak bisa meminta izin sendiri.
     */
    private val _permissionRequestNonce = MutableStateFlow(0)
    val permissionRequestNonce: StateFlow<Int> = _permissionRequestNonce.asStateFlow()

    private var noticeJob: Job? = null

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
            // Auto-detect dulu; kalau tidak jalan (sudah terdeteksi /
            // sudah pilih manual / belum ada izin), muat jadwal kota
            // tersimpan seperti biasa — halaman tidak pernah blank.
            if (!tryAutoDetectFirstOpen()) loadJadwal()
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

    // ---- Auto-detect lokasi GPS (v11.2.16) -------------------------------

    private fun hasLocationPermission(): Boolean {
        val app = getApplication<Application>()
        return ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                app, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Auto-detect saat pertama buka Jadwal. True kalau deteksi jalan
     * dan kota diterapkan (jadwal sudah dimuat ulang di dalamnya).
     * False kalau tidak perlu / tidak bisa — pemanggil lalu memuat
     * jadwal kota tersimpan seperti biasa.
     */
    private suspend fun tryAutoDetectFirstOpen(): Boolean {
        val hasAuto = prefs.getBoolean("hasAutoDetectedLocation", false)
        var hasManual = prefs.getBoolean("hasManualLocation", false)
        if (!hasAuto && !hasManual) {
            // Migrasi v11.2.15: pilih kota manual belum menandai flag.
            // Kota yang sudah bukan default 1632 pasti dipilih manual.
            val kotaId = prefs.getString("kota_id", "1632") ?: "1632"
            if (kotaId != "1632") {
                hasManual = true
                prefs.edit().putBoolean("hasManualLocation", true).apply()
            }
        }
        if (hasAuto || hasManual) return false
        if (!hasLocationPermission()) {
            // Sengaja TIDAK memunculkan popup izin otomatis saat
            // pertama buka — jelaskan dulu di UI; pengguna mengetuk
            // kartu lokasi untuk mengizinkan + mendeteksi.
            _detectNotice.value = DetectNotice(
                "Ketuk kartu lokasi untuk mendeteksi lokasi GPS secara otomatis."
            )
            return false
        }
        return performDetect(userTriggered = false)
    }

    /** Ketuk kartu lokasi: minta izin dulu kalau belum ada, lalu deteksi. */
    fun requestDetect() {
        if (_detecting.value) return
        if (!hasLocationPermission()) {
            _detectNotice.value = DetectNotice(
                "Aplikasi butuh izin lokasi untuk mendeteksi kota terdekat."
            )
            _permissionRequestNonce.value += 1
            return
        }
        viewModelScope.launch { performDetect(userTriggered = true) }
    }

    /** Hasil popup izin sistem (dari ActivityResultLauncher di Screen). */
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            viewModelScope.launch { performDetect(userTriggered = true) }
        } else {
            showNoticeTimed(
                DetectNotice(
                    "Izin lokasi ditolak — jadwal tetap memakai " +
                        "${currentLocationLabel()}.",
                    showManualAction = true
                )
            )
        }
    }

    /** Deteksi ulang dari dalam dialog pilih kota. */
    fun retryDetectFromDialog() {
        closeCitySheet()
        requestDetect()
    }

    /**
     * Satu kali jalan deteksi. True kalau kota diterapkan (jadwal
     * dimuat ulang). False kalau gagal — jadwal yang sedang tampil
     * TIDAK disentuh, hanya pesan + (bila dipicu ketukan pengguna)
     * dialog pilih kota manual.
     */
    private suspend fun performDetect(userTriggered: Boolean): Boolean {
        _detecting.value = true
        _detectNotice.value = DetectNotice("Mendeteksi lokasi GPS…")
        val result = LocationDetector.detect(getApplication())
        _detecting.value = false
        when (result) {
            is DetectResult.Found -> {
                prefs.edit()
                    .putString("kota_id", result.city.id)
                    .putString("lokasi", result.city.lokasi)
                    .putBoolean("hasAutoDetectedLocation", true)
                    .apply()
                _locationName.value = result.city.lokasi
                // Skor < 60 = cocok longgar: kota itu yang terdekat di
                // daftar, bukan nama persis — katakan sejujurnya.
                val nearest = if (result.score < 60) {
                    " (kota terdekat yang cocok di daftar)"
                } else {
                    ""
                }
                showNoticeTimed(
                    DetectNotice("Lokasi terdeteksi: ${result.city.lokasi}$nearest")
                )
                loadJadwal()
                return true
            }
            is DetectResult.NotFound -> {
                val place = result.placeName?.let { " ($it)" } ?: ""
                showNoticeTimed(
                    DetectNotice(
                        "Lokasi tidak ditemukan di daftar$place — jadwal " +
                            "tetap memakai ${currentLocationLabel()}.",
                        showManualAction = true
                    )
                )
                if (userTriggered) openCitySheet()
                return false
            }
            DetectResult.GpsUnavailable -> {
                showNoticeTimed(
                    DetectNotice(
                        "GPS tidak aktif atau tidak ada sinyal — jadwal " +
                            "tetap memakai ${currentLocationLabel()}.",
                        showManualAction = true
                    )
                )
                if (userTriggered) openCitySheet()
                return false
            }
            DetectResult.NetworkError -> {
                showNoticeTimed(
                    DetectNotice(
                        "Tidak ada koneksi — tidak bisa mendeteksi lokasi. " +
                            "Jadwal tetap memakai ${currentLocationLabel()}."
                    )
                )
                return false
            }
        }
    }

    private fun currentLocationLabel(): String {
        val saved = prefs.getString("lokasi", "")?.takeIf { it.isNotBlank() }
        if (saved != null) return saved
        val shown = _locationName.value
        return if (shown.isNotBlank() && shown != "Memuat lokasi...") {
            shown
        } else {
            "KOTA KEDIRI"
        }
    }

    private fun showNoticeTimed(notice: DetectNotice, millis: Long = 10_000L) {
        _detectNotice.value = notice
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            delay(millis)
            if (_detectNotice.value == notice) _detectNotice.value = null
        }
    }

    // ---- Pilih kota manual -------------------------------------------------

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
            .putBoolean("hasManualLocation", true)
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

/** Pesan status deteksi di bawah kartu lokasi. */
data class DetectNotice(
    val message: String,
    val showManualAction: Boolean = false
)
