package com.alquran.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alquran.pro.ui.home.HomeContent
import com.alquran.pro.ui.home.HomeTab
import com.alquran.pro.ui.home.HomeViewModel
import com.alquran.pro.ui.home.YasinTabBar
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinTheme

/**
 * Bagian 1 — Home saja. Single-Activity, Scaffold + contentWindowInsets
 * + padding(innerPadding) sesuai skill. Tidak ada tombol back di layar:
 * tombol back sistem kembali ke tab Home dulu (BackHandler), sesuai
 * referensi ui_ux_system.md. Tab selain Home baru tampil; navigasi ke
 * halaman lain dikerjakan di Bagian 2.
 *
 * TopAppBar DIHAPUS seluruhnya atas permintaan user 2026-12-06 (feedback
 * screenshot APK v11.2.9): tulisan "Al-Qur'an" + bar abu-abunya hilang,
 * karena kelihatan kuno — hero hijau sudah jadi header modern. Deviasi
 * sengaja dari web (.ios-navbar 54px); jangan kembalikan navbar.
 * Jarak atas hero DIHAPUS sepenuhnya atas permintaan user 2026-12-06
 * (revisi v11.2.12, eksperimen visual): hero nempel ke atas layar (y=0).
 * Jangan kembalikan jarak atas tanpa persetujuan user.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YasinTheme(darkTheme = true) {
                val viewModel: HomeViewModel = viewModel()
                val quote by viewModel.quote.collectAsStateWithLifecycle()
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()

                BackHandler {
                    if (selectedTab != HomeTab.HOME) {
                        viewModel.selectTab(HomeTab.HOME)
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = YasinColors.DarkBackground,
                    bottomBar = {
                        YasinTabBar(
                            selectedTab = selectedTab,
                            onTabSelected = { viewModel.selectTab(it) }
                        )
                    }
                ) { innerPadding ->
                    HomeContent(
                        quote = quote,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
