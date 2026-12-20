package com.alquran.pro.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alquran.pro.ui.theme.YasinArabFamily
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Home 1:1 dari index.html #homePage.
 * Ukuran CSS (rem, basis 16px) dikonversi 1:1 ke sp/dp.
 * Tidak ada tombol back di layar: navigasi pakai BackHandler sistem
 * (di MainActivity), tab bar bawah mengganti halaman seperti web.
 *
 * Batasan Bagian 1: tile, quick action, dan tab selain Home hanya tampil;
 * navigasi ke halaman lain dikerjakan di Bagian 2 (lihat docs/STATE.md).
 */

// TopAppBar DIHAPUS 2026-12-06 atas permintaan user (feedback screenshot
// APK v11.2.9): tulisan "Al-Qur'an" + bar abu-abunya hilang semua, karena
// kelihatan kuno — hero hijau sudah jadi header modern. Deviasi sengaja
// dari web (.ios-navbar 54px); fungsi YasinTopBar() dihapus, jangan
// kembalikan navbar. Jarak atas hero diatur di HomeContent di bawah.

// .ios-tab-bar: fixed bottom, height 65px + safe-area, glass blur 30px,
// border-top 0.5px, tab-item width 60px, ikon 1.5rem, label 0.65rem.
@Composable
fun YasinTabBar(
    // Null = halaman tile (Kalender dll.), bukan tab bawah: tidak ada
    // tab yang ditandai aktif. Lihat AppDestination.
    selectedTab: HomeTab?,
    onTabSelected: (HomeTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(YasinColors.DarkGlassBackground)
            .navigationBarsPadding()
    ) {
        // Web: border-top 0.5px saja (bukan border keliling).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(YasinColors.DarkGlassBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            for (tab in HomeTab.entries) {
                val active = tab == selectedTab
                Column(
                    modifier = Modifier
                        .width(60.dp)
                        .clickable { onTabSelected(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        modifier = Modifier.size(24.dp),
                        tint = if (active) YasinColors.AccentOrange else YasinColors.DarkMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontFamily = YasinSansFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (active) YasinColors.AccentOrange else YasinColors.DarkMuted
                    )
                }
            }
        }
    }
}

@Composable
fun HomeContent(
    quote: HomeQuote,
    modifier: Modifier = Modifier,
    onTileClick: (HomeTile) -> Unit = {},
    onQuickActionClick: (QuickAction) -> Unit = {},
    // Long-press hero = cek pembaruan manual (cara test panel update,
    // lihat docs/STATE.md Bagian 2a). Tidak ada perubahan visual:
    // hero tetap sama, gesture ini tidak terlihat. Nanti pindah ke
    // tombol "Cek Pembaruan" di halaman Pengaturan (Bagian 4).
    onHeroLongClick: () -> Unit = {}
) {
    // Jarak atas hero: v11.2.12 nempel atas (0dp) sudah hampir pas menurut
    // user 2026-12-06 14:47 WIB, cuma perlu turun dikit — tambah 2dp saja.
    // Yang 8dp kemarin kebanyakan, yang 0 terlalu nempel. Jangan
    // kembalikan statusBarsPadding() — jarak atas tetap hanya dari
    // Scaffold innerPadding (status bar) + 2dp ini. Scaffold
    // innerPadding atas = 0.
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 12.dp)
    ) {
        HomeHero(quote = quote, onLongClick = onHeroLongClick)
        Spacer(modifier = Modifier.height(20.dp))
        QuickStrip(onQuickActionClick = onQuickActionClick)
        SectionLabel(text = "MENU UTAMA")
        AppGrid(onTileClick = onTileClick)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

// .home-hero: min-height 250px, radius 32px, padding 22px, margin 4px 0 20px,
// gradient #085F63 -> #087F67 56% -> #099268, watermark "۞" 7.5rem,
// lingkaran border 32px, kicker 0.72rem/800, quote Arab 1.75rem lh 1.85,
// arti 0.88rem lh 1.55, status pill, refresh note 0.7rem/700.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeHero(quote: HomeQuote, onLongClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 250.dp)
            .shadow(12.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp))
            .background(YasinColors.HeroGradient)
            .combinedClickable(onClick = {}, onLongClick = onLongClick)
            .padding(22.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 120.sp,
            color = YasinColors.HeroWatermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 18.dp, y = (-10).dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 38.dp, y = 54.dp)
                .size(190.dp)
                .border(32.dp, YasinColors.HeroCircleBorder, CircleShape)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = Color.White.copy(alpha = 0.86f)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "INSPIRASI AL-QUR'AN",
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
                Text(
                    text = quote.arabic,
                    fontFamily = YasinArabFamily,
                    fontSize = 28.sp,
                    lineHeight = 52.sp,
                    textAlign = TextAlign.End,
                    color = Color.White,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color(0x1F000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 17.dp)
                )
                Text(
                    text = quote.meaning,
                    fontFamily = YasinSansFamily,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = YasinColors.HeroMeaning,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(YasinColors.HeroStatusFill)
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Book,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = quote.reference,
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = YasinColors.HeroRefresh
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Berganti tiap dibuka",
                        fontFamily = YasinSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = YasinColors.HeroRefresh
                    )
                }
            }
        }
    }
}

// .quick-strip: grid 2 kolom, gap 10px, button radius 18px,
// padding 13px 14px, font 0.92rem/800, ikon 1.12rem aksen.
@Composable
fun QuickStrip(onQuickActionClick: (QuickAction) -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (action in HomeQuickActions) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(YasinColors.DarkCard)
                    .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(18.dp))
                    .clickable { onQuickActionClick(action) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = YasinColors.AccentOrange
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = action.label,
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = YasinColors.DarkText
                )
            }
        }
    }
}

// .section-label: 0.78rem/800 uppercase, margin 18px 4px 10px.
@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = YasinSansFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        color = YasinColors.DarkMuted,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 10.dp)
    )
}

// .app-grid: 2 kolom, gap 12px. Tile: radius 24px, min-height 132px,
// padding 16px, bg #1C1C1E solid, border 0.5px, ikon 46x46 radius 14px,
// nama 1.02rem/800, deskripsi 0.78rem lh 1.35.
@Composable
fun AppGrid(onTileClick: (HomeTile) -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in HomeTiles.chunked(2)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (tile in row) {
                    AppTile(
                        tile = tile,
                        onClick = { onTileClick(tile) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun AppTile(
    tile: HomeTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 132.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(YasinColors.tileGradient(tile.gradientStart, tile.gradientEnd)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = Color.White
            )
        }
        Column {
            Text(
                text = tile.name,
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
            Text(
                text = tile.description,
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
