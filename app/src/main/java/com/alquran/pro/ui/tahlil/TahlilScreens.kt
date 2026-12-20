package com.alquran.pro.ui.tahlil

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alquran.pro.ui.theme.YasinArabFamily
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Cluster menu Tahlil (v11.2.21) 1:1 web:
 * - Tab Tahlil = index.html #tahlilPage (.feature-hero + 47
 *   .verse-card, tombol "Buka Daftar Hadroh" di bacaan indeks 3).
 * - Hadroh = #hadrohPage (daftar nama tengah + "Lanjut Tahlil"
 *   oranye -> tab Tahlil scroll ke bacaan indeks 3 + highlight).
 * - Yasin & Tahlil = yasin-tahlil.html (.reading-hero/.reading-card
 *   + toolbar mengambang [Yasin][Tahlil][Doa][A-][A+]).
 * - Doa Tahlil = doa-tahlil.html (7 segmen + toolbar
 *   [Home][Yasin][A-][A+]).
 *
 * Aksen standalone web biru #0A84FF tapi di-sync appAccentColor
 * oranye, jadi native oranye solid #FF9F0A. Tanpa TopBar, tanpa
 * tombol back di layar, hero Scaffold inset + 2dp tanpa
 * statusBarsPadding (aturan v11.2.13). Toolbar mengambang di atas
 * tab bar bawah (modifier memuat innerPadding Scaffold, jadi bawah
 * Box = atas tab bar); ruang bawah daftar cukup supaya kartu
 * terakhir tidak tertutup toolbar.
 */

// .feature-hero / .reading-hero (CSS identik di tiga file web):
// min-height 138, radius 24, padding 18, radial putih 22% di 95% 0%
// + linear #075E54 -> #087F67 58% -> #10A37F, watermark ۞ 7rem
// kanan bawah, kicker 0.68rem/800 ls 0.1em, judul 1.55rem/800,
// teks 0.8rem lh 1.5, status 0.72rem/700.
@Composable
private fun FeatureHero(
    kickerIcon: ImageVector,
    kicker: String,
    title: String,
    text: String,
    status: String,
    textMaxWidth: Int = 270
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.FeatureGradient)
            .drawBehind {
                // radial-gradient(circle at 95% 0%, rgba(255,255,255,0.22),
                // transparent 32%) di atas linear gradient.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38FFFFFF), Color.Transparent),
                        center = Offset(size.width * 0.95f, 0f),
                        radius = size.width * 0.55f
                    )
                )
            }
            .padding(18.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 112.sp,
            color = Color(0x24FFFFFF),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 38.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 102.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = kickerIcon,
                        contentDescription = null,
                        tint = Color(0xBDFFFFFF),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = kicker.uppercase(),
                        fontFamily = YasinSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color(0xBDFFFFFF),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Text(
                    text = title,
                    fontFamily = YasinSansFamily,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    color = Color.White,
                    modifier = Modifier.padding(top = 9.dp)
                )
                Text(
                    text = text,
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Color(0xCCFFFFFF),
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .widthIn(max = textMaxWidth.dp)
                )
            }
            Text(
                text = status,
                fontFamily = YasinSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xB3FFFFFF),
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/**
 * Tab bawah Tahlil (#tahlilPage): 47 .verse-card dari aset lokal.
 * Arab currentFontSize web awal 2rem = 32sp lh 2.05 rata kanan
 * (halaman ini tidak punya toolbar A-/A+ di web). Judul oranye
 * bold kalau ada, latin oranye kalau ada, terjemahan muted.
 * Setelah bacaan indeks 3 ada tombol lebar "Buka Daftar Hadroh"
 * bg gray-fill di dalam kartu (loadTahlil index.html:1434).
 */
@Composable
fun TahlilScreen(
    viewModel: TahlilViewModel,
    onOpenHadroh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusIndex by viewModel.tahlilFocusIndex.collectAsStateWithLifecycle()
    val focusNonce by viewModel.tahlilFocusNonce.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // "Lanjut Tahlil" dari Hadroh (web navigateTo('tahlilPage', 3)):
    // scroll ke bacaan tujuan; highlight border oranye di kartu itu.
    // Item 0 = hero, jadi posisi bacaan = indeks + 1.
    LaunchedEffect(focusNonce) {
        if (focusIndex >= 0 && viewModel.tahlilItems.isNotEmpty()) {
            listState.animateScrollToItem(focusIndex + 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(modifier = Modifier.padding(bottom = 4.dp)) {
                FeatureHero(
                    kickerIcon = Icons.Filled.Article,
                    kicker = "Ruang Bacaan",
                    title = "Bacaan Tahlil",
                    text = "Rangkaian bacaan tahlil lengkap untuk dibaca secara berurutan.",
                    status = "47 bacaan · Tahlil lengkap"
                )
            }
        }
        itemsIndexed(viewModel.tahlilItems, key = { _, item -> item.no }) { index, item ->
            TahlilVerseCard(
                item = item,
                active = index == focusIndex,
                showHadrohButton = index == 3,
                onOpenHadroh = onOpenHadroh
            )
        }
    }
}

// .verse-card tab Tahlil: padding 17, radius 20, margin-bottom 12
// (spacedBy daftar), border 0.5 glass; aktif = border oranye +
// latar biru samar (web .verse-card.active, sama seperti ayat
// yang bunyi di detail surah).
@Composable
private fun TahlilVerseCard(
    item: TahlilItem,
    active: Boolean,
    showHadrohButton: Boolean,
    onOpenHadroh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (active) YasinColors.SurahNumberBackground
                else YasinColors.DarkCard
            )
            .border(
                if (active) 1.dp else 0.5.dp,
                if (active) YasinColors.AccentOrange
                else YasinColors.DarkGlassBorder,
                RoundedCornerShape(20.dp)
            )
            .padding(17.dp)
    ) {
        if (item.judul.isNotBlank()) {
            Text(
                text = item.judul,
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.AccentOrange,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
        Text(
            text = item.arab,
            fontFamily = YasinArabFamily,
            fontSize = 32.sp,
            lineHeight = 66.sp,
            textAlign = TextAlign.End,
            color = YasinColors.DarkText,
            modifier = Modifier.fillMaxWidth()
        )
        if (item.latin.isNotBlank()) {
            // Arab margin-bottom 17 + latin mt-3 (16) di web.
            Text(
                text = item.latin,
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                color = YasinColors.AccentOrange,
                modifier = Modifier.padding(top = 33.dp)
            )
        }
        if (item.id.isNotBlank()) {
            Text(
                text = item.id,
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                lineHeight = 23.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(
                    top = if (item.latin.isNotBlank()) 8.dp else 17.dp
                )
            )
        }
        if (showHadrohButton) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(YasinColors.DarkGrayFill)
                    .clickable { onOpenHadroh() }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.QueueMusic,
                    contentDescription = null,
                    tint = YasinColors.AccentOrange,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Buka Daftar Hadroh",
                    fontFamily = YasinSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

/**
 * Tile Hadroh (#hadrohPage): daftar .ios-card teks tengah dari
 * hadroh.json (aset lokal), tombol bawah "Lanjut Tahlil" oranye
 * solid -> tab Tahlil fokus bacaan indeks 3.
 */
@Composable
fun HadrohScreen(
    viewModel: TahlilViewModel,
    onLanjutTahlil: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(modifier = Modifier.padding(bottom = 6.dp)) {
                FeatureHero(
                    kickerIcon = Icons.Filled.QueueMusic,
                    kicker = "Panduan Bacaan",
                    title = "Daftar Hadroh",
                    text = "Urutan bacaan hadroh sebagai pengantar sebelum melanjutkan tahlil.",
                    status = "Panduan ringkas · Siap dibaca"
                )
            }
        }
        itemsIndexed(viewModel.hadrohItems) { _, item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(YasinColors.DarkCard)
                    .border(
                        0.5.dp,
                        YasinColors.DarkGlassBorder,
                        RoundedCornerShape(20.dp)
                    )
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = item.nama,
                    fontFamily = YasinSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText,
                    textAlign = TextAlign.Center
                )
                if (item.ayah.isNotBlank()) {
                    Text(
                        text = item.ayah,
                        fontFamily = YasinSansFamily,
                        fontSize = 13.sp,
                        color = YasinColors.DarkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(YasinColors.AccentOrange)
                    .clickable { onLanjutTahlil() }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Lanjut Tahlil",
                    fontFamily = YasinSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Tile Yasin & Tahlil (yasin-tahlil.html): dua seksi, hero berganti
 * judul/teks/status per seksi, .reading-card, toolbar mengambang
 * [Yasin][Tahlil][Doa][A-][A+]. Doa -> halaman Doa Tahlil.
 * Yasin dari cache Qur'an existing cache-first; Tahlil dari aset.
 */
@Composable
fun YasinTahlilScreen(
    viewModel: TahlilViewModel,
    onOpenDoa: () -> Unit,
    modifier: Modifier = Modifier
) {
    val section by viewModel.section.collectAsStateWithLifecycle()
    val yasin by viewModel.yasin.collectAsStateWithLifecycle()
    val fontRem by viewModel.yasinTahlilFontRem.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isYasin = section == YasinTahlilSection.YASIN

    // Web showSection(): scroll ke atas tiap ganti seksi.
    LaunchedEffect(section) {
        listState.animateScrollToItem(0)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(YasinColors.DarkBackground)
                .padding(horizontal = 16.dp)
                .padding(top = 2.dp),
            // Ruang bawah untuk toolbar mengambang di atas tab bar.
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.padding(bottom = 2.dp)) {
                    FeatureHero(
                        kickerIcon = Icons.Filled.NightsStay,
                        kicker = "Ruang Bacaan",
                        title = if (isYasin) "Surah Yasin" else "Bacaan Tahlil",
                        text = if (isYasin) {
                            "Baca Surah Yasin dengan teks Arab, latin, dan terjemahan Indonesia."
                        } else {
                            "Rangkaian bacaan tahlil lengkap untuk dibaca secara berurutan."
                        },
                        status = if (isYasin) {
                            "83 ayat · Makkiyah"
                        } else {
                            "47 bacaan · Tahlil lengkap"
                        },
                        textMaxWidth = 260
                    )
                }
            }
            if (isYasin) {
                if (yasin.offline && yasin.ayat.isNotEmpty()) {
                    item { OfflineBadge() }
                }
                when {
                    yasin.loading && yasin.ayat.isEmpty() -> item {
                        ReadingState(
                            message = "Memuat bacaan...",
                            loading = true
                        )
                    }
                    yasin.error.isNotBlank() && yasin.ayat.isEmpty() -> item {
                        ReadingState(
                            message = yasin.error,
                            onRetry = { viewModel.retryYasin() }
                        )
                    }
                    else -> itemsIndexed(
                        yasin.ayat,
                        key = { _, ayat -> ayat.nomorAyat }
                    ) { _, ayat ->
                        ReadingCard(
                            badge = "Ayat ${ayat.nomorAyat}",
                            title = "",
                            arabic = ayat.teksArab,
                            latin = ayat.teksLatin,
                            meaning = ayat.teksIndonesia,
                            arabFontSizeSp = fontRem * 16f
                        )
                    }
                }
            } else {
                itemsIndexed(viewModel.tahlilItems, key = { _, item -> item.no }) { _, item ->
                    ReadingCard(
                        badge = "Bacaan ${item.no}",
                        title = item.judul,
                        arabic = item.arab,
                        latin = item.latin,
                        meaning = item.id,
                        arabFontSizeSp = fontRem * 16f
                    )
                }
            }
        }

        ReadingToolbar(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ToolbarButton(
                icon = Icons.Filled.MenuBook,
                label = "Yasin",
                active = isYasin,
                onClick = { viewModel.showSection(YasinTahlilSection.YASIN) }
            )
            ToolbarButton(
                icon = Icons.Filled.Article,
                label = "Tahlil",
                active = !isYasin,
                onClick = { viewModel.showSection(YasinTahlilSection.TAHLIL) }
            )
            ToolbarButton(
                icon = Icons.Filled.Star,
                label = "Doa",
                active = false,
                onClick = onOpenDoa
            )
            ToolbarZoomButton(label = "A-") {
                viewModel.changeYasinTahlilFont(increase = false)
            }
            ToolbarZoomButton(label = "A+") {
                viewModel.changeYasinTahlilFont(increase = true)
            }
        }
    }
}

/**
 * Tile Doa Tahlil (doa-tahlil.html): 7 .reading-card segmen dari
 * aset lokal, toolbar [Home][Yasin][A-][A+] — Yasin membuka
 * Yasin & Tahlil seksi Yasin, Home kembali Home. Font pref
 * terpisah (doaTahlilFontSize).
 */
@Composable
fun DoaTahlilScreen(
    viewModel: TahlilViewModel,
    onHome: () -> Unit,
    onOpenYasin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontRem by viewModel.doaTahlilFontRem.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(YasinColors.DarkBackground)
                .padding(horizontal = 16.dp)
                .padding(top = 2.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.padding(bottom = 2.dp)) {
                    FeatureHero(
                        kickerIcon = Icons.Filled.Star,
                        kicker = "Ruang Doa",
                        title = "Doa Tahlil",
                        text = "Doa penutup tahlil dengan teks Arab, latin, dan terjemahan Indonesia.",
                        status = "${viewModel.doaItems.size} bagian · Doa tahlil",
                        textMaxWidth = 260
                    )
                }
            }
            itemsIndexed(viewModel.doaItems, key = { _, item -> item.segment_id }) { index, item ->
                ReadingCard(
                    badge = "Bagian ${index + 1}",
                    title = item.title,
                    arabic = item.arabic,
                    latin = item.latin,
                    meaning = item.translation,
                    arabFontSizeSp = fontRem * 16f
                )
            }
        }

        ReadingToolbar(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ToolbarButton(
                icon = Icons.Filled.Home,
                label = "Home",
                active = false,
                onClick = onHome
            )
            ToolbarButton(
                icon = Icons.Filled.MenuBook,
                label = "Yasin",
                active = false,
                onClick = onOpenYasin
            )
            ToolbarZoomButton(label = "A-") {
                viewModel.changeDoaTahlilFont(increase = false)
            }
            ToolbarZoomButton(label = "A+") {
                viewModel.changeDoaTahlilFont(increase = true)
            }
        }
    }
}

// .reading-card: radius 20, padding 18x16, margin-bottom 14
// (spacedBy daftar), badge pill oranye, judul kanan oranye,
// Arab lh 2.05 rata kanan, latin oranye 0.86rem, arti muted
// 0.88rem. Badge bg --accent-soft web rgba(10,132,255,0.12).
@Composable
private fun ReadingCard(
    badge: String,
    title: String,
    arabic: String,
    latin: String,
    meaning: String,
    arabFontSizeSp: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(YasinColors.SurahNumberBackground)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = badge,
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange
                )
            }
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
            }
        }
        Text(
            text = arabic,
            fontFamily = YasinArabFamily,
            fontSize = arabFontSizeSp.sp,
            lineHeight = (arabFontSizeSp * 2.05f).sp,
            textAlign = TextAlign.End,
            color = YasinColors.DarkText,
            modifier = Modifier.fillMaxWidth()
        )
        if (latin.isNotBlank()) {
            Text(
                text = latin,
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                color = YasinColors.AccentOrange,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        if (meaning.isNotBlank()) {
            Text(
                text = meaning,
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(
                    top = if (latin.isNotBlank()) 8.dp else 16.dp
                )
            )
        }
    }
}

// .reading-toolbar: pill kaca radius 999, padding 7, gap 5,
// mengambang 10dp di atas tab bar bawah (web bottom 18px di
// halaman standalone tanpa tab bar; native di atas tab bar).
@Composable
private fun ReadingToolbar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .padding(bottom = 10.dp)
            .shadow(12.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(YasinColors.DarkGlassBackground)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(999.dp))
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        content()
    }
}

// Tombol toolbar: min-height 42, padding 0 13, radius 999,
// 0.78rem/800 muted; aktif bg oranye solid teks putih.
@Composable
private fun ToolbarButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (active) YasinColors.AccentOrange else Color.Transparent
            )
            .clickable { onClick() }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.White else YasinColors.DarkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontFamily = YasinSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (active) Color.White else YasinColors.DarkMuted,
            modifier = Modifier.padding(start = 5.dp)
        )
    }
}

// .zoom-btn: min-width 42, padding 0 8, oranye, 0.88rem/800.
@Composable
private fun ToolbarZoomButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .widthIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = YasinColors.AccentOrange
        )
    }
}

// .state web: padding 52x18, tengah, muted 0.9rem lh 1.5;
// spinner 30px border oranye / ikon wifi-off 2rem.
@Composable
private fun ReadingState(
    message: String,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = YasinColors.AccentOrange,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = YasinColors.DarkMuted,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        Text(
            text = message,
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = YasinColors.DarkMuted,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Coba lagi",
                fontFamily = YasinSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.AccentOrange,
                modifier = Modifier.clickable { onRetry() }
            )
        }
    }
}

@Composable
private fun OfflineBadge() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.CloudOff,
            contentDescription = null,
            tint = YasinColors.DarkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Offline — menampilkan data tersimpan",
            fontFamily = YasinSansFamily,
            fontSize = 12.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}
