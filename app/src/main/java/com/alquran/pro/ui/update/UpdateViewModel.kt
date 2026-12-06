package com.alquran.pro.ui.update

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * State panel update. Auto-check diam-diam: panel hanya muncul kalau ADA
 * update baru. Manual check (long-press hero, nanti pindah ke Pengaturan):
 * panel muncul juga kalau sudah terkini (badge "Versi Saat Ini" + tombol
 * disabled, persis showUpdateModal() di web).
 */
data class UpdateState(
    val panelVisible: Boolean = false,
    val info: ReleaseInfo? = null,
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

    private val updatePartFile: File
        get() = File(context.cacheDir, UPDATE_APK_PART_FILE_NAME)

    init {
        // APK update lama sudah dipicu install-nya di sesi sebelumnya:
        // hapus supaya tidak ada file sisa. Satu file tetap di cacheDir,
        // jadi file APK update tidak pernah menumpuk.
        if (prefs.getBoolean("install_triggered", false)) {
            updateApkFile.delete()
            prefs.edit().putBoolean("install_triggered", false).apply()
        }
    }

    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE

    /**
     * Cek update diam-diam via GitHub Releases API. Auto (saat app dibuka):
     * tanpa loading/spinner, tanpa toast/error kalau offline atau fetch
     * gagal, app jalan normal. Manual: gagal fetch -> toast seperti
     * alert() di web ("Gagal mengecek pembaruan server.").
     * Banding SemVer NUMERIK — jangan bandingkan string ("1.10.0" < "1.9.0"
     * kalau string).
     */
    fun checkForUpdate(manual: Boolean) {
        if (_state.value.downloading) return
        viewModelScope.launch {
            val release = withContext(Dispatchers.IO) {
                GithubReleaseChecker.fetchLatestRelease()
            }
            if (release == null) {
                if (manual) _toast.emit("Gagal mengecek pembaruan server.")
                return@launch
            }
            val info = GithubReleaseChecker.toReleaseInfo(release)
            if (info == null) {
                if (manual) _toast.emit("Tidak ada pembaruan yang cocok untuk perangkat ini.")
                return@launch
            }
            if (compareSemVer(info.version, BuildConfig.VERSION_NAME) <= 0) {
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

    /**
     * Download APK via OkHttp streaming (skill in_app_updater.md — DILARANG
     * DownloadManager: rentan terhenti, gagal ikuti redirect GitHub -> CDN,
     * dibunuh pembatasan baterai OEM). Tulis ke file .part dulu, JANGAN
     * langsung ke .apk. Sebelum download, pindai cacheDir dan hapus semua
     * .apk + sisa .part lama agar tidak menumpuk.
     * Dipanggil MainActivity SETELAH izin install + notifikasi beres.
     */
    fun startDownload() {
        val info = _state.value.info ?: return
        if (info.assetUrl.isBlank()) return
        if (_state.value.downloading || _state.value.downloaded) return
        _state.update { it.copy(downloading = true, progress = null, downloadFailed = false) }
        downloadJob = viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { downloadAndVerify(info) }
            if (ok) {
                _state.update { it.copy(downloading = false, downloaded = true, progress = 1f) }
                UpdateNotifications.showInstallReady(context, updateApkFile)
            } else {
                _state.update { it.copy(downloading = false, downloadFailed = true) }
                _toast.emit("Unduhan gagal atau rusak. Periksa koneksi lalu coba lagi.")
            }
        }
    }

    private fun downloadAndVerify(info: ReleaseInfo): Boolean {
        cleanDownloadDir()
        val partFile = updatePartFile
        val client = GithubReleaseChecker.newUpdateHttpClient()
        val request = Request.Builder().url(info.assetUrl).build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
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
            }
        } catch (_: Exception) {
            // Koneksi putus di tengah jalan: hapus .part seketika, jangan
            // biarkan file setengah jadi tertinggal.
            partFile.delete()
            return false
        }
        // Verifikasi 4 lapis (skill) SEBELUM file ditawarkan install.
        if (!isApkValid(context, partFile, info.assetSize)) {
            partFile.delete()
            return false
        }
        // Baru rename .part -> .apk setelah lolos verifikasi.
        val target = updateApkFile
        if (!partFile.renameTo(target)) {
            try {
                partFile.copyTo(target, overwrite = true)
                partFile.delete()
            } catch (_: Exception) {
                partFile.delete()
                return false
            }
        }
        return target.exists()
    }

    /** Hapus seluruh .apk + sisa .part lama di direktori unduhan (cacheDir). */
    private fun cleanDownloadDir() {
        val files = context.cacheDir.listFiles() ?: return
        for (file in files) {
            if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
                file.delete()
            }
        }
    }

    /**
     * Verifikasi integritas APK 4 lapis, persis skill in_app_updater.md:
     * 1) ukuran > 10MB dan selisih dari expectedBytes <= 2KB bila diketahui,
     * 2) getPackageArchiveInfo GET_ACTIVITIES or GET_SIGNING_CERTIFICATES
     *    (memaksa baca DEX + sertifikat; null = rusak),
     * 3) package name harus persis com.alquran.pro,
     * 4) remoteVersionCode > BuildConfig.VERSION_CODE.
     * Gagal satu lapis = file dihapus, user TIDAK pernah melihat error
     * sistem "parsing package".
     */
    private fun isApkValid(context: Context, apkFile: File, expectedBytes: Long = 0L): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() < 10_000_000) return false
        if (expectedBytes > 0L && Math.abs(apkFile.length() - expectedBytes) > 2048L) return false
        return try {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_ACTIVITIES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES or PackageManager.GET_ACTIVITIES
            }
            val pkg = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return false
            if (pkg.packageName != context.packageName) return false
            val remoteVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }
            remoteVersionCode > BuildConfig.VERSION_CODE
        } catch (_: Exception) {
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
