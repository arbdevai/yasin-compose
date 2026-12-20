package com.alquran.pro.ui.tasbih

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alquran.pro.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalTime
import java.util.Locale

/**
 * Menu Tasbih Digital 1:1 dari web Sahalarbani/yasin/tasbih/
 * (state.js + core.js + settings.js + ui.js).
 *
 * State persisten di prefs "yasin_tasbih" dengan key yang sama seperti
 * localStorage web: count, target, modeName, recentHistory,
 * fullHistory, isSoundOn, isVibrate. Zen/lock TIDAK persisten (web:
 * variabel biasa, reset tiap halaman dibuka).
 *
 * Feedback: suara klik click.mp3 (disalin ke res/raw) via SoundPool
 * yang dibuat sekali dan di-release di onCleared — bukan MediaPlayer
 * baru tiap ketuk. Getar via Vibrator (izin VIBRATE): ketukan biasa
 * 35ms, target tercapai pola 200-100-200ms. Durasi native lama
 * (AndroidBridge.vibrateDevice/vibrateTargetReached) tidak diketahui,
 * nilai ini pilihan wajar yang dicatat di docs/STATE.md.
 */

@Serializable
data class TasbihHistoryEntry(
    val amount: Int = 0,
    val mode: String = "",
    val time: String = ""
)

data class TasbihPreset(val name: String, val target: Int)

val TasbihPresets: List<TasbihPreset> = listOf(
    TasbihPreset("Subhanallah", 33),
    TasbihPreset("Alhamdulillah", 33),
    TasbihPreset("Allahu Akbar", 34)
)

data class TasbihUiState(
    val count: Int = 0,
    val target: Int = 33,
    val modeName: String = "Subhanallah",
    val recentHistory: List<TasbihHistoryEntry> = emptyList(),
    val fullHistory: List<TasbihHistoryEntry> = emptyList(),
    val isSoundOn: Boolean = true,
    val isVibrate: Boolean = true,
    val isZenMode: Boolean = false,
    val isLocked: Boolean = false,
    /** Pesan toast pill; null = sembunyi. */
    val toast: String? = null,
    /** Naik tiap toast baru supaya pesan yang sama bisa tampil ulang. */
    val toastNonce: Int = 0
) {
    /** Preset yang aktif; null berarti mode kustom yang aktif. */
    val activePreset: TasbihPreset?
        get() = TasbihPresets.firstOrNull { it.name == modeName && it.target == target }

    /** Label pill kustom: "Atur Custom..." atau "{nama} ({target})". */
    val customPillLabel: String
        get() = if (activePreset == null) "$modeName ($target)" else "Atur Custom..."

    /** Persen ring progress, maks 100 (updateDisplay web). */
    val progressPercent: Float
        get() = if (target > 0) {
            (count.toFloat() / target.toFloat() * 100f).coerceAtMost(100f)
        } else {
            0f
        }
}

class TasbihViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("yasin_tasbih", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<TasbihUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null

    // Suara klik: SoundPool dibuat sekali, dimuat di awal, di-release
    // di onCleared. play() sebelum selesai dimuat diabaikan SoundPool.
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val clickSoundId: Int = soundPool.load(application, R.raw.click, 1)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
            as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private fun loadInitialState(): TasbihUiState {
        // state.js: count/target parseInt || default; modeName || "Subhanallah";
        // isSoundOn/isVibrate hanya false kalau tersimpan false.
        val count = prefs.getInt("count", 0).coerceAtLeast(0)
        val target = prefs.getInt("target", 33).let { if (it > 0) it else 33 }
        val modeName = prefs.getString("modeName", null)?.takeIf { it.isNotBlank() }
            ?: "Subhanallah"
        return TasbihUiState(
            count = count,
            target = target,
            modeName = modeName,
            recentHistory = loadHistory("recentHistory"),
            fullHistory = loadHistory("fullHistory"),
            isSoundOn = prefs.getBoolean("isSoundOn", true),
            isVibrate = prefs.getBoolean("isVibrate", true)
        )
    }

    private fun loadHistory(key: String): List<TasbihHistoryEntry> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<TasbihHistoryEntry>>(raw)
        } catch (_: Exception) {
            // JSON rusak tidak boleh membuat halaman crash.
            emptyList()
        }
    }

    private fun saveHistory(key: String, history: List<TasbihHistoryEntry>) {
        prefs.edit().putString(key, json.encodeToString(history)).apply()
    }

    /** incrementCount() web — ketukan tombol raksasa / tombol volume. */
    fun incrementCount() {
        val state = _uiState.value
        var count = state.count + 1
        var recent = state.recentHistory
        var full = state.fullHistory
        if (count >= state.target) {
            triggerFeedback(isTargetReached = true)
            showToast("Target ${state.target} Tercapai!")
            val moved = saveToHistory(count, state.modeName, recent, full)
            recent = moved.first
            full = moved.second
            count = 0
        } else {
            triggerFeedback(isTargetReached = false)
        }
        prefs.edit().putInt("count", count).apply()
        _uiState.value = state.copy(
            count = count,
            recentHistory = recent,
            fullHistory = full
        )
    }

    /** manualReset() web. */
    fun manualReset() {
        val state = _uiState.value
        var recent = state.recentHistory
        var full = state.fullHistory
        if (state.count > 0) {
            val moved = saveToHistory(
                state.count,
                state.modeName + " (Manual)",
                recent,
                full
            )
            recent = moved.first
            full = moved.second
        }
        prefs.edit().putInt("count", 0).apply()
        _uiState.value = state.copy(
            count = 0,
            recentHistory = recent,
            fullHistory = full
        )
    }

    /** setMode(name, target) web — preset pill. */
    fun setMode(name: String, target: Int) {
        prefs.edit()
            .putInt("target", target)
            .putInt("count", 0)
            .putString("modeName", name)
            .apply()
        _uiState.value = _uiState.value.copy(
            count = 0,
            target = target,
            modeName = name
        )
    }

    /**
     * saveCustomTarget() web. Nama kosong -> "Custom". Hanya simpan
     * kalau jumlah > 0; return false kalau tidak valid supaya UI bisa
     * memberi umpan balik (web diam saja — perbaikan kecil, dicatat).
     */
    fun saveCustomTarget(name: String, amountText: String): Boolean {
        val amount = amountText.trim().toIntOrNull() ?: return false
        if (amount <= 0) return false
        val customName = name.trim().ifEmpty { "Custom" }
        prefs.edit()
            .putInt("target", amount)
            .putInt("count", 0)
            .putString("modeName", customName)
            .apply()
        _uiState.value = _uiState.value.copy(
            count = 0,
            target = amount,
            modeName = customName
        )
        return true
    }

    /**
     * saveToHistory() web — riwayat 2 lapis. Entri baru di depan
     * recent; kalau recent > 5, yang paling lama pindah ke depan full.
     * Return pasangan (recent, full) baru dan menyimpannya.
     */
    private fun saveToHistory(
        amount: Int,
        mode: String,
        recent: List<TasbihHistoryEntry>,
        full: List<TasbihHistoryEntry>
    ): Pair<List<TasbihHistoryEntry>, List<TasbihHistoryEntry>> {
        val now = LocalTime.now()
        val timeStr = String.format(
            Locale.US,
            "%02d:%02d:%02d",
            now.hour,
            now.minute,
            now.second
        )
        var newRecent = listOf(
            TasbihHistoryEntry(amount = amount, mode = mode, time = timeStr)
        ) + recent
        var newFull = full
        if (newRecent.size > 5) {
            val movedItem = newRecent.last()
            newRecent = newRecent.dropLast(1)
            newFull = listOf(movedItem) + newFull
            saveHistory("fullHistory", newFull)
        }
        saveHistory("recentHistory", newRecent)
        return newRecent to newFull
    }

    /** clearRecentHistory() web — tombol "Bersihkan". */
    fun clearRecentHistory() {
        val state = _uiState.value
        if (state.recentHistory.isEmpty()) return
        // Pindahkan urut dari yang terlama biar database JSON-nya rapi.
        var full = state.fullHistory
        for (i in state.recentHistory.indices.reversed()) {
            full = listOf(state.recentHistory[i]) + full
        }
        saveHistory("recentHistory", emptyList())
        saveHistory("fullHistory", full)
        _uiState.value = state.copy(recentHistory = emptyList(), fullHistory = full)
        showToast("Dipindah ke Database JSON.")
    }

    /** clearAllHistory() web — tombol "Hapus Semua" di modal database. */
    fun clearAllHistory() {
        prefs.edit().remove("fullHistory").apply()
        _uiState.value = _uiState.value.copy(fullHistory = emptyList())
        showToast("Database JSON Bersih!")
    }

    fun toggleSound() {
        val newValue = !_uiState.value.isSoundOn
        prefs.edit().putBoolean("isSoundOn", newValue).apply()
        _uiState.value = _uiState.value.copy(isSoundOn = newValue)
    }

    fun toggleVibrate() {
        val newValue = !_uiState.value.isVibrate
        prefs.edit().putBoolean("isVibrate", newValue).apply()
        _uiState.value = _uiState.value.copy(isVibrate = newValue)
    }

    fun toggleZen() {
        _uiState.value = _uiState.value.copy(isZenMode = !_uiState.value.isZenMode)
    }

    /** toggleScreenLock() web + toast-nya. */
    fun toggleLock() {
        val locked = !_uiState.value.isLocked
        _uiState.value = _uiState.value.copy(isLocked = locked)
        showToast(
            if (locked) {
                "Layar Dikunci. Pakai Tombol Volume."
            } else {
                "Layar Dibuka."
            }
        )
    }

    /** showToast() web — pill di atas tengah, hilang setelah 3 detik. */
    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.value = _uiState.value.copy(
            toast = message,
            toastNonce = _uiState.value.toastNonce + 1
        )
        toastJob = viewModelScope.launch {
            delay(3000)
            _uiState.value = _uiState.value.copy(toast = null)
        }
    }

    /** triggerFeedback() web — suara klik + getar sesuai pengaturan. */
    private fun triggerFeedback(isTargetReached: Boolean) {
        val state = _uiState.value
        if (state.isSoundOn && clickSoundId != 0) {
            try {
                soundPool.play(clickSoundId, 1f, 1f, 1, 0, 1f)
            } catch (_: Exception) {
                // Suara gagal tidak boleh mengganggu hitungan.
            }
        }
        if (state.isVibrate) {
            try {
                val vib = vibrator ?: return
                if (!vib.hasVibrator()) return
                if (isTargetReached) {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0, 200, 100, 200),
                            -1
                        )
                    )
                } else {
                    vib.vibrate(
                        VibrationEffect.createOneShot(
                            35,
                            VibrationEffect.DEFAULT_AMPLITUDE
                        )
                    )
                }
            } catch (_: Exception) {
                // Getar gagal tidak boleh mengganggu hitungan.
            }
        }
    }

    override fun onCleared() {
        toastJob?.cancel()
        try {
            soundPool.release()
        } catch (_: Exception) {
            // Abaikan — proses sedang dibersihkan.
        }
        super.onCleared()
    }
}
