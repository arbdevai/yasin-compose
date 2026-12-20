package com.alquran.pro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alquran.pro.ui.calendar.CalendarViewModel
import com.alquran.pro.ui.calendar.HijriCalendarScreen
import com.alquran.pro.ui.calendar.JawaCalendarScreen
import com.alquran.pro.ui.home.AppDestination
import com.alquran.pro.ui.home.HomeContent
import com.alquran.pro.ui.home.HomeTab
import com.alquran.pro.ui.home.HomeViewModel
import com.alquran.pro.ui.home.YasinTabBar
import com.alquran.pro.ui.prayer.PrayerScreen
import com.alquran.pro.ui.prayer.PrayerViewModel
import com.alquran.pro.ui.quran.QuranScreen
import com.alquran.pro.ui.quran.QuranViewModel
import com.alquran.pro.ui.tahlil.DoaTahlilScreen
import com.alquran.pro.ui.tahlil.HadrohScreen
import com.alquran.pro.ui.tahlil.TahlilScreen
import com.alquran.pro.ui.tahlil.TahlilViewModel
import com.alquran.pro.ui.tahlil.YasinTahlilScreen
import com.alquran.pro.ui.tasbih.TasbihScreen
import com.alquran.pro.ui.tasbih.TasbihViewModel
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinTheme
import com.alquran.pro.ui.update.UpdateDialog
import com.alquran.pro.ui.update.UpdatePermissionDialog
import com.alquran.pro.ui.update.UpdateViewModel

/**
 * Bagian 1 — Home + Bagian 2a In-App Update + Bagian 2 (Qur'an/Jadwal).
 * Single-Activity, Scaffold + contentWindowInsets + padding(innerPadding)
 * sesuai skill. Tidak ada tombol back di layar: tombol back sistem
 * kembali ke tab Home dulu (BackHandler), sesuai referensi ui_ux_system.md.
 * Cluster Tahlil (v11.2.21): tab Tahlil + tile Yasin & Tahlil /
 * Doa Tahlil / Hadroh jalan; halaman tile bukan tab bawah.
 * Destinasi halaman dipisah
 * dari tab bawah (AppDestination, v11.2.19): halaman tile Kalender /
 * Kalender Jawa bukan tab bawah, jadi tidak ada tab yang aktif.
 * Tasbih (v11.2.20): tile + tab membuka halaman yang sama; di halaman
 * Tasbih tombol volume = increment hitungan (pengganti
 * setTasbihMode + INCREMENT_COUNT native lama), di luar itu normal.
 *
 * TopAppBar DIHAPUS seluruhnya atas permintaan user 2026-12-06 (feedback
 * screenshot APK v11.2.9): tulisan "Al-Qur'an" + bar abu-abunya hilang,
 * karena kelihatan kuno — hero hijau sudah jadi header modern. Deviasi
 * sengaja dari web (.ios-navbar 54px); jangan kembalikan navbar.
 * Jarak atas hero v11.2.13 (disetujui user 2026-12-06): Scaffold status
 * bar inset + 2dp, tanpa statusBarsPadding. Aturan ini berlaku untuk
 * SEMUA hero halaman berikutnya (user 2026-12-06 14:57 WIB).
 *
 * In-App Update (Bagian 2a, 2026-12-06): auto-check diam-diam tiap buka
 * app (lihat UpdateViewModel); panel hanya muncul kalau ada update baru.
 */
class MainActivity : ComponentActivity() {

    private val updateViewModel: UpdateViewModel by viewModels()
    private val quranViewModel: QuranViewModel by viewModels()
    private val prayerViewModel: PrayerViewModel by viewModels()
    private val calendarViewModel: CalendarViewModel by viewModels()
    private val tasbihViewModel: TasbihViewModel by viewModels()
    private val tahlilViewModel: TahlilViewModel by viewModels()

    // Instance yang sama dengan viewModel() di setContent (store milik
    // Activity), dipegang di sini supaya dispatchKeyEvent bisa membaca
    // destinasi aktif untuk tombol volume Tasbih.
    private val homeViewModel: HomeViewModel by viewModels()

    // Izin notifikasi (Android 13+) diminta SEBELUM download, supaya
    // notifikasi "PASANG SEKARANG" bisa tampil. Ditolak pun download
    // tetap jalan — progres tetap terlihat di panel.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updateViewModel.startDownload()
        }

    // Kembali dari Settings "install dari sumber tidak dikenal": cek
    // ulang izin, kalau sudah ada baru lanjut download.
    private val unknownSourcesLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            updateViewModel.hidePermissionDialog()
            if (packageManager.canRequestPackageInstalls()) {
                requestNotificationThenDownload()
            }
        }

    private fun requestNotificationThenDownload() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            updateViewModel.startDownload()
        }
    }

    /**
     * Tombol volume di halaman Tasbih = incrementCount (web:
     * AndroidBridge.setTasbihMode + triggerTasbihIncrement ->
     * INCREMENT_COUNT), TANPA mengubah volume sistem — wajib jalan
     * terutama saat lock mode. Satu tekanan = satu hitungan
     * (repeat dari tombol ditahan diabaikan). Di luar halaman Tasbih
     * tombol volume berperilaku normal.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isVolumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (isVolumeKey &&
            homeViewModel.destination.value == AppDestination.TASBIH
        ) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                tasbihViewModel.incrementCount()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YasinTheme(darkTheme = true) {
                val viewModel: HomeViewModel = homeViewModel
                val quote by viewModel.quote.collectAsStateWithLifecycle()
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                val destination by viewModel.destination.collectAsStateWithLifecycle()
                val updateState by updateViewModel.state.collectAsStateWithLifecycle()

                // Auto-check update diam-diam sekali saat app dibuka.
                LaunchedEffect(Unit) {
                    updateViewModel.checkForUpdate(manual = false)
                    updateViewModel.toast.collect { message ->
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                    }
                }

                // Back sistem: panel update -> detail surah -> hasil
                // "Cari Ayat" -> tab Home. Tidak ada tombol back di layar.
                val quranDetail by quranViewModel.detail.collectAsStateWithLifecycle()
                val quranUi by quranViewModel.uiState.collectAsStateWithLifecycle()
                BackHandler {
                    if (updateState.panelVisible) {
                        updateViewModel.dismissPanel()
                    } else if (quranDetail != null) {
                        quranViewModel.closeDetail()
                    } else if (quranUi.searchResults != null) {
                        quranViewModel.clearSearchResults()
                    } else if (destination != AppDestination.HOME ||
                        selectedTab != HomeTab.HOME
                    ) {
                        // Halaman tile (Kalender dll.) dan tab lain
                        // kembali ke Home.
                        viewModel.backToHome()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = YasinColors.DarkBackground,
                    bottomBar = {
                        YasinTabBar(
                            selectedTab = selectedTab,
                            onTabSelected = { tab ->
                                // Tab Tahlil dibuka biasa: tanpa
                                // highlight fokus dari Hadroh.
                                if (tab == HomeTab.TAHLIL) {
                                    tahlilViewModel.clearTahlilFocus()
                                }
                                viewModel.selectTab(tab)
                            }
                        )
                    }
                ) { innerPadding ->
                    when (destination) {
                        AppDestination.QURAN -> QuranScreen(
                            viewModel = quranViewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.JADWAL -> PrayerScreen(
                            viewModel = prayerViewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.KALENDER -> HijriCalendarScreen(
                            viewModel = calendarViewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.KALENDER_JAWA -> JawaCalendarScreen(
                            viewModel = calendarViewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.TASBIH -> TasbihScreen(
                            viewModel = tasbihViewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.TAHLIL -> TahlilScreen(
                            viewModel = tahlilViewModel,
                            onOpenHadroh = {
                                viewModel.navigateTo(AppDestination.HADROH)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.HADROH -> HadrohScreen(
                            viewModel = tahlilViewModel,
                            onLanjutTahlil = {
                                // Web navigateTo('tahlilPage', 3):
                                // scroll + highlight bacaan indeks 3.
                                tahlilViewModel.focusTahlilBacaan(3)
                                viewModel.navigateTo(AppDestination.TAHLIL)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.YASIN_TAHLIL -> YasinTahlilScreen(
                            viewModel = tahlilViewModel,
                            onOpenDoa = {
                                viewModel.navigateTo(AppDestination.DOA_TAHLIL)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        AppDestination.DOA_TAHLIL -> DoaTahlilScreen(
                            viewModel = tahlilViewModel,
                            onHome = { viewModel.backToHome() },
                            onOpenYasin = {
                                tahlilViewModel.openYasinTahlil()
                                viewModel.navigateTo(
                                    AppDestination.YASIN_TAHLIL
                                )
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        else -> HomeContent(
                            quote = quote,
                            modifier = Modifier.padding(innerPadding),
                            onTileClick = { tile ->
                                when (tile.name) {
                                    "Al-Qur'an" -> {
                                        quranViewModel.closeDetail()
                                        viewModel.selectTab(HomeTab.QURAN)
                                    }
                                    "Jadwal" -> viewModel.selectTab(HomeTab.JADWAL)
                                    "Kalender" -> viewModel.navigateTo(
                                        AppDestination.KALENDER
                                    )
                                    "Kalender Jawa" -> viewModel.navigateTo(
                                        AppDestination.KALENDER_JAWA
                                    )
                                    "Tasbih" -> viewModel.navigateTo(
                                        AppDestination.TASBIH
                                    )
                                    "Yasin & Tahlil" -> {
                                        tahlilViewModel.openYasinTahlil()
                                        viewModel.navigateTo(
                                            AppDestination.YASIN_TAHLIL
                                        )
                                    }
                                    "Doa Tahlil" -> viewModel.navigateTo(
                                        AppDestination.DOA_TAHLIL
                                    )
                                    "Hadroh" -> viewModel.navigateTo(
                                        AppDestination.HADROH
                                    )
                                    // Tile Pengaturan — Bagian 4.
                                }
                            },
                            onQuickActionClick = { action ->
                                when (action.label) {
                                    "Cari Surah" -> {
                                        quranViewModel.closeDetail()
                                        quranViewModel.clearSearchResults()
                                        quranViewModel.requestSearchFocus()
                                        viewModel.selectTab(HomeTab.QURAN)
                                    }
                                    // "Hafalan" membuka halaman Bookmark —
                                    // Bagian 4.
                                }
                            },
                            onHeroLongClick = { updateViewModel.checkForUpdate(manual = true) }
                        )
                    }
                }

                // Panel "Log Pembaruan" — hanya muncul kalau ada update
                // baru (auto) atau hasil cek manual (baru / sudah terkini).
                val updateInfo = updateState.info
                if (updateState.panelVisible && updateInfo != null) {
                    UpdateDialog(
                        info = updateInfo,
                        upToDate = updateState.upToDate,
                        downloading = updateState.downloading,
                        progress = updateState.progress,
                        downloaded = updateState.downloaded,
                        downloadFailed = updateState.downloadFailed,
                        onUpdateClick = {
                            // Izin install DULU, download BELUM dimulai.
                            if (!packageManager.canRequestPackageInstalls()) {
                                updateViewModel.showPermissionDialog()
                            } else {
                                requestNotificationThenDownload()
                            }
                        },
                        onInstallClick = {
                            updateViewModel.installUpdate()?.let { startActivity(it) }
                        },
                        onDismiss = { updateViewModel.dismissPanel() }
                    )
                }

                if (updateState.showPermissionDialog) {
                    UpdatePermissionDialog(
                        onOpenSettings = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName")
                            )
                            unknownSourcesLauncher.launch(intent)
                        },
                        onDismiss = { updateViewModel.hidePermissionDialog() }
                    )
                }
            }
        }
    }
}
