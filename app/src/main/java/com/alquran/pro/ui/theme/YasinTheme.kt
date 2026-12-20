package com.alquran.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * Design tokens 1:1 dari Sahalarbani/yasin index.html (:root + body.dark-mode).
 * Sumber: ~/workspace/yasin-migration/DESIGN-TOKENS.md
 *
 * Aturan proyek ini (user 2026-12-06):
 * - Aksen SELALU solid, jangan pernah tint transparan di kartu/tile/hero/tombol.
 * - Glass/blur HANYA di navbar + tab bar (+ pill/toast/toolbar di halaman lain),
 *   persis seperti aslinya. Larangan navy #0F172A tetap berlaku.
 * - Default web adalah DARK mode (body class="dark-mode"), jadi Compose
 *   memakai dark palette secara default.
 */
object YasinColors {
    // Aksen utama: --ios-blue = #FF9F0A (oranye, walau namanya "blue"). Solid.
    val AccentOrange = Color(0xFFFF9F0A)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF3B30)
    val Warning = Color(0xFFFF9500)

    // Dark (default web)
    val DarkBackground = Color(0xFF000000)
    val DarkCard = Color(0xFF1C1C1E)
    val DarkText = Color(0xFFFFFFFF)
    val DarkMuted = Color(0x99EBEBF5) // rgba(235,235,245,0.6)
    val DarkGlassBackground = Color(0xA61C1C1E) // rgba(28,28,30,0.65) — navbar/tab bar saja
    val DarkGlassBorder = Color(0x26FFFFFF) // rgba(255,255,255,0.15)
    val DarkGrayFill = Color(0x3D767680) // rgba(118,118,128,0.24)

    // Light (tersedia di CSS, tidak aktif secara default)
    val LightBackground = Color(0xFFF2F2F7)
    val LightCard = Color(0xFFFFFFFF)
    val LightText = Color(0xFF000000)
    val LightMuted = Color(0xFF8E8E93)
    val LightGlassBackground = Color(0xBFFFFFFF) // rgba(255,255,255,0.75)
    val LightGlassBorder = Color(0x1A000000) // rgba(0,0,0,0.1)
    val LightGrayFill = Color(0x1F767680) // rgba(118,118,128,0.12)

    // Hero home: linear-gradient(135deg, #085F63, #087F67 56%, #099268).
    // Compose Brush.linearGradient tidak punya sudut derajat; arah diagonal
    // kiri-atas -> kanan-bawah dipakai sebagai perkiraan 135deg.
    val HeroGradient = Brush.linearGradient(
        listOf(Color(0xFF085F63), Color(0xFF087F67), Color(0xFF099268))
    )
    val HeroWatermark = Color(0x1FFFFFFF) // rgba(255,255,255,0.12) — ornamen "۞"
    val HeroCircleBorder = Color(0x24FFFFFF) // rgba(255,255,255,0.14)
    val HeroMeaning = Color(0xE0FFFFFF) // rgba(255,255,255,0.88)
    val HeroRefresh = Color(0xBDFFFFFF) // rgba(255,255,255,0.74)
    // home-status pill: rgba(255,255,255,0.17) — penempatan asli, bukan aksen.
    val HeroStatusFill = Color(0x2BFFFFFF)

    // Gradien ikon tile 145deg: #A -> #B. Arah diagonal dipakai sebagai perkiraan.
    fun tileGradient(first: Color, second: Color): Brush =
        Brush.linearGradient(listOf(first, second))

    // Hero halaman fitur (.quran-hero / .prayer-hero / .feature-hero /
    // .detail-surah-hero): linear-gradient(135deg, #075E54, #087F67 58%,
    // #10A37F). Arah diagonal sebagai perkiraan 135deg, seperti HeroGradient.
    val FeatureGradient = Brush.linearGradient(
        listOf(Color(0xFF075E54), Color(0xFF087F67), Color(0xFF10A37F))
    )
    // Kotak nomor surah (.surah-number): rgba(10,132,255,0.11).
    val SurahNumberBackground = Color(0x1C0A84FF)
    // Ikon lokasi / kalender (.prayer-location-icon): rgba(10,132,255,0.11).
    val LocationIconBackground = Color(0x1C0A84FF)

    // Kalender Hijriah (kalender.html): sel libur rgba(255,59,48,0.1).
    val HolidaySoft = Color(0x1AFF3B30)
    // Kalender Jawa (kalender-jawa.html, dark-mode): aksen teal
    // #0F766E, danger #DC2626, danger-soft rgba(248,113,113,0.17),
    // leave #7C3AED, leave-soft rgba(167,139,250,0.17),
    // accent-soft rgba(45,212,191,0.16).
    val JawaAccent = Color(0xFF0F766E)
    val JawaAccentSoft = Color(0x292DD4BF)
    val JawaDanger = Color(0xFFDC2626)
    val JawaDangerSoft = Color(0x2BF87171)
    val JawaLeave = Color(0xFF7C3AED)
    val JawaLeaveSoft = Color(0x2BA78BFA)
    // Hero Kalender Jawa: linear-gradient(135deg, #115E59, #0F766E
    // 62%, #14B8A6). Arah diagonal sebagai perkiraan 135deg.
    val JawaGradient = Brush.linearGradient(
        listOf(Color(0xFF115E59), Color(0xFF0F766E), Color(0xFF14B8A6))
    )
}

private val DarkScheme = darkColorScheme(
    primary = YasinColors.AccentOrange,
    background = YasinColors.DarkBackground,
    surface = YasinColors.DarkCard,
    onBackground = YasinColors.DarkText,
    onSurface = YasinColors.DarkText,
    surfaceVariant = YasinColors.DarkCard,
    outline = YasinColors.DarkGlassBorder
)

private val LightScheme = lightColorScheme(
    primary = YasinColors.AccentOrange,
    background = YasinColors.LightBackground,
    surface = YasinColors.LightCard,
    onBackground = YasinColors.LightText,
    onSurface = YasinColors.LightText,
    surfaceVariant = YasinColors.LightCard,
    outline = YasinColors.LightGlassBorder
)

/**
 * Font: Inter (sans) + Amiri (Arab) di web.
 * Font TTF belum dibundle di res/font pada Bagian 1, jadi dipakai fallback:
 * FontFamily.Default untuk latin, FontFamily.Serif untuk Arab (Amiri adalah
 * serif Arab). Lihat docs/STATE.md — font asli wajib dibundle sebelum rilis.
 */
val YasinSansFamily: FontFamily = FontFamily.Default
val YasinArabFamily: FontFamily = FontFamily.Serif

@Composable
fun YasinTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Default dark, mengikuti body.dark-mode di web. Sistem dark/light
    // sengaja tidak dipakai: web selalu dark kecuali user mengganti manual.
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
