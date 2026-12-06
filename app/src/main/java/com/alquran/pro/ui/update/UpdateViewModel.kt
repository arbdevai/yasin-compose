package com.alquran.pro.ui.update

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alquran.pro.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * State panel update. Auto-check diam-diam: panel hanya muncul kalau ADA
 * update baru. Manual check (long-press hero, nanti pindah ke Pengaturan):
 * panel muncul juga kalau sudah terkini (badge "Versi Saat Ini" + tombol
 * disabled, persis showUpdateModal() di web).
 */
data class UpdateState(
    val panelVisible: Boolean = false,
    val info: UpdateInfo? = null,
    val upToDate: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float? = null,
    val downloaded: Boolean = false,
    val showPermissionDialog: Boolean = false,
    val downloadFailed: Boolean = false
)

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context
        get() = getApplication()

    private val prefs = context.getSharedPreferences("yasin_update", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private var downloadJob: Job? = null

    val updateApkFile: File
        get() = File(context.cacheDir, UPDATE_APK_FILE_NAME)

    init {
        // APK update lama sudah dipicu install-nya di sesi sebelumnya:
        // hapus supaya tidak ada file sisa. Satu file tetap di cacheDir,
        // jadi file APK update tidak pernah menumpuk (fitur v11.2.9 web).
        if (prefs.getBoolean("install_triggered", false)) {
            updateApkFile.delete()
            prefs.edit().putBoolean("install_triggered", false).apply()
        }
    }

    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE

    /**
     * Cek update di background. Auto (saat app dibuka): diam total —
     * tanpa loading/spinner, tanpa toast/error kalau offline atau fetch
     * gagal, app jalan normal. Manual: gagal fetch -> toast seperti
     * alert() di web ("Gagal mengecek pembaruan server.").
     */
    fun checkForUpdate(manual: Boolean) {
        if (_state.value.downloading) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { fetchInfo() }
            if (info == null) {
                if (manual) _toast.emit("Gagal mengecek pembaruan server.")
                return@launch
            }
            if (info.apk_version <= BuildConfig.VERSION_CODE) {
                // Sudah terkini: auto -> diam, manual -> tampilkan panel
                // "Versi Saat Ini" seperti showUpdateModal() di web.
                if (manual) {
                    _state.update { it.copy(panelVisible = true, info = info, upToDate = true) }
                }
            } else {
                _state.update { it.copy(panelVisible = true, info = info, upToDate = false) }
            }
        }
    }

    /** URL update.json: pakai override test lokal kalau file-nya ada. */
    private fun fetchInfo(): UpdateInfo? {
        val overrideFile = File(context.cacheDir, UPDATE_URL_OVERRIDE_FILE_NAME)
        val overrideUrl = try {
            overrideFile.readText().trim()
        } catch (_: Exception) {
            ""
        }
        return UpdateChecker.fetchUpdateInfo(overrideUrl.ifEmpty { UPDATE_JSON_URL })
    }

    /**
     * Download APK ke SATU file tetap (cacheDir/update.apk). File lama
     * dihapus dulu sebelum download, jadi tidak ada APK menumpuk.
     * Dipanggil MainActivity SETELAH izin install + notifikasi beres.
     */
    fun startDownload() {
        val info = _state.value.info ?: return
        if (info.apk_url.isBlank()) return
        if (_state.value.downloading || _state.value.downloaded) return
        _state.update { it.copy(downloading = true, progress = null, downloadFailed = false) }
        downloadJob = viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { downloadApk(info.apk_url) }
            if (ok) {
                _state.update { it.copy(downloading = false, downloaded = true, progress = 1f) }
                UpdateNotifications.showInstallReady(context, updateApkFile)
            } else {
                _state.update { it.copy(downloading = false, downloadFailed = true) }
                _toast.emit("Unduhan gagal. Periksa koneksi lalu coba lagi.")
            }
        }
    }

    private fun downloadApk(urlString: String): Boolean {
        val target = updateApkFile
        target.delete()
        return try {
            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                useCaches = false
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return false
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(8192)
                    var downloadedBytes = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (total > 0) {
                            val progress = (downloadedBytes.toFloat() / total.toFloat())
                                .coerceIn(0f, 1f)
                            _state.update { it.copy(progress = progress) }
                        }
                    }
                }
            }
            connection.disconnect()
            total <= 0 || target.length() == total
        } catch (_: Exception) {
            target.delete()
            false
        }
    }

    /**
     * Intent install via FileProvider (sudah terdaftar di Manifest,
     * cache-path di res/xml/file_paths.xml). Package name sama
     * com.alquran.pro -> update seamless tanpa uninstall.
     */
    fun installUpdate(): Intent? {
        val file = updateApkFile
        if (!file.exists()) return null
        prefs.edit().putBoolean("install_triggered", true).apply()
        UpdateNotifications.cancelInstallReady(context)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun dismissPanel() {
        _state.update { it.copy(panelVisible = false, showPermissionDialog = false) }
    }

    fun showPermissionDialog() {
        _state.update { it.copy(showPermissionDialog = true) }
    }

    fun hidePermissionDialog() {
        _state.update { it.copy(showPermissionDialog = false) }
    }
}
