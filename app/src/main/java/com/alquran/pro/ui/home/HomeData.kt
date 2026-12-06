package com.alquran.pro.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Data Home 1:1 dari Sahalarbani/yasin index.html.
 * Kutipan disalin verbatim dari `const homeQuotes` (baris 1641-1651).
 * CATATAN: source web berisi 8 kutipan, bukan 10 seperti laporan browser.
 * Jangan tambah kutipan karangan.
 */
data class HomeQuote(
    val arabic: String,
    val meaning: String,
    val reference: String
)

val HomeQuotes: List<HomeQuote> = listOf(
    HomeQuote(
        arabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
        meaning = "Maka sesungguhnya bersama kesulitan ada kemudahan.",
        reference = "QS. Al-Insyirah: 5"
    ),
    HomeQuote(
        arabic = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
        meaning = "Ingatlah, hanya dengan mengingat Allah hati menjadi tenteram.",
        reference = "QS. Ar-Ra'd: 28"
    ),
    HomeQuote(
        arabic = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
        meaning = "Allah tidak membebani seseorang melainkan sesuai dengan kesanggupannya.",
        reference = "QS. Al-Baqarah: 286"
    ),
    HomeQuote(
        arabic = "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
        meaning = "Barang siapa bertawakal kepada Allah, niscaya Allah akan mencukupkan keperluannya.",
        reference = "QS. At-Talaq: 3"
    ),
    HomeQuote(
        arabic = "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ",
        meaning = "Janganlah kamu berputus asa dari rahmat Allah.",
        reference = "QS. Az-Zumar: 53"
    ),
    HomeQuote(
        arabic = "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
        meaning = "Sesungguhnya Allah bersama orang-orang yang sabar.",
        reference = "QS. Al-Baqarah: 153"
    ),
    HomeQuote(
        arabic = "وَقُل رَّبِّ زِدْنِي عِلْمًا",
        meaning = "Dan katakanlah, “Ya Tuhanku, tambahkanlah ilmu kepadaku.”",
        reference = "QS. Taha: 114"
    ),
    HomeQuote(
        arabic = "فَاذْكُرُونِي أَذْكُرْكُمْ",
        meaning = "Maka ingatlah kepada-Ku, Aku pun akan ingat kepadamu.",
        reference = "QS. Al-Baqarah: 152"
    )
)

data class HomeTile(
    val name: String,
    val description: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color
)

/**
 * 9 tile .app-grid, urutan persis index.html (homePage).
 * Gradien ikon 145deg dari CSS (.app-icon.blue/green/orange/pink/indigo/gray).
 * Ikon Material adalah padanan terdekat ikon Bootstrap Icons di web
 * (bi-book-fill, bi-clock-fill, bi-heptagon-fill, bi-book-half, bi-stars,
 * bi-people-fill, bi-calendar3, bi-calendar2-week-fill, bi-gear-fill);
 * tidak ada ikon heptagon di Material, dipakai TouchApp untuk Tasbih.
 */
val HomeTiles: List<HomeTile> = listOf(
    HomeTile(
        name = "Al-Qur'an",
        description = "Baca, tafsir, audio, bookmark",
        icon = Icons.Filled.Book,
        gradientStart = Color(0xFF0A84FF),
        gradientEnd = Color(0xFF5AC8FA)
    ),
    HomeTile(
        name = "Jadwal",
        description = "Waktu sholat dan azan",
        icon = Icons.Filled.Schedule,
        gradientStart = Color(0xFF30D158),
        gradientEnd = Color(0xFF00C7BE)
    ),
    HomeTile(
        name = "Tasbih",
        description = "Dzikir digital dan target",
        icon = Icons.Filled.TouchApp,
        gradientStart = Color(0xFFFF9F0A),
        gradientEnd = Color(0xFFFF453A)
    ),
    HomeTile(
        name = "Yasin & Tahlil",
        description = "Bacaan Yasin dan tahlil lengkap",
        icon = Icons.Filled.MenuBook,
        gradientStart = Color(0xFFFF375F),
        gradientEnd = Color(0xFFBF5AF2)
    ),
    HomeTile(
        name = "Doa Tahlil",
        description = "Doa penutup, latin, dan terjemahan",
        icon = Icons.Filled.Star,
        gradientStart = Color(0xFF30D158),
        gradientEnd = Color(0xFF00C7BE)
    ),
    HomeTile(
        name = "Hadroh",
        description = "Rangkaian dan panduan",
        icon = Icons.Filled.People,
        gradientStart = Color(0xFF5E5CE6),
        gradientEnd = Color(0xFF64D2FF)
    ),
    HomeTile(
        name = "Kalender",
        description = "Hijriah, masehi, hari penting",
        icon = Icons.Filled.CalendarMonth,
        gradientStart = Color(0xFF636366),
        gradientEnd = Color(0xFF8E8E93)
    ),
    HomeTile(
        name = "Kalender Jawa",
        description = "Weton, pasaran, libur, cuti bersama",
        icon = Icons.Filled.DateRange,
        gradientStart = Color(0xFF5E5CE6),
        gradientEnd = Color(0xFF64D2FF)
    ),
    HomeTile(
        name = "Pengaturan",
        description = "Qori, tampilan, azan, pembaruan",
        icon = Icons.Filled.Settings,
        gradientStart = Color(0xFF636366),
        gradientEnd = Color(0xFF8E8E93)
    )
)

data class QuickAction(
    val label: String,
    val icon: ImageVector
)

/** .quick-strip: 2 tombol, urutan persis index.html. */
val HomeQuickActions: List<QuickAction> = listOf(
    QuickAction(label = "Cari Surah", icon = Icons.Filled.Search),
    QuickAction(label = "Hafalan", icon = Icons.Filled.Bookmark)
)

enum class HomeTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    QURAN("Qur'an", Icons.Filled.MenuBook),
    TAHLIL("Tahlil", Icons.Filled.Article),
    TASBIH("Tasbih", Icons.Filled.TouchApp),
    JADWAL("Jadwal", Icons.Filled.Schedule)
}
