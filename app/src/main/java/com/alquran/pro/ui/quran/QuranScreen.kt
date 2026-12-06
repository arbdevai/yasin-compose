package com.alquran.pro.ui.quran

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alquran.pro.ui.theme.YasinArabFamily
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Bagian 2 — halaman Al-Qur'an 1:1 dari index.html #quranPage +
 * #detailPage + #searchPage.
 *
 * - Jarak atas hero SAMA dengan Home v11.2.13: Scaffold innerPadding
 *   (status bar) + 2dp, tanpa statusBarsPadding, tanpa padding atas
 *   tambahan (aturan user 2026-12-06 14:57 WIB).
 * - .quran-hero: radius 26, padding 20, gradient #075E54 -> #087F67
 *   58% -> #10A37F, watermark "۞" 7rem, judul 1.6rem/800, sub 0.82rem.
 * - .surah-row: padding 13, gap 13, radius 18, border 0.5px, nomor
 *   36x36 radius 12, nama 0.98rem/800, meta 0.73rem, Arab 1.75rem.
 * - .verse-card: padding 17, radius 20, Arab 2.2rem rata kanan,
 *   latin 0.86rem oranye, indo 0.88rem.
 * - Tidak ada TopBar/navbar (dihapus di v11.2.10) dan tidak ada tombol
 *   back di layar — back sistem menutup detail / hasil cari dulu,
 *   lalu kembali ke Home (di MainActivity).
 * - v11.2.18: mini player (.dynamic-pill) + detail toolbar
 *   (A- / A+ / Putar Semua) 1:1 web. Pill mengambang di atas tab bar
 *   (modifier sudah memuat innerPadding Scaffold, jadi bawah Box ini
 *   = atas tab bar; pill berjarak 10dp di atasnya, persis web
 *   bottom calc(75px + safe-area) vs tab bar 65px). Toolbar selalu
 *   tampil di detail dan naik di atas pill saat audio bunyi
 *   (web .detail-toolbar.audio-active bottom 96px).
 */
@Composable
fun QuranScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val tafsir by viewModel.tafsir.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    // Pindah halaman (tab lain / Home): hentikan audio. Detail <->
    // daftar tetap dalam satu komposisi yang sama, jadi tidak kena.
    DisposableEffect(Unit) {
        onDispose { viewModel.stopAudio() }
    }

    // Box penampung overlay: mini player + detail toolbar mengambang
    // di atas konten, tidak menggeser daftar/hero.
    Box(modifier = modifier.fillMaxSize()) {
        if (detail != null) {
            SurahDetailContent(
                viewModel = viewModel,
                detailState = detail!!
            )
        } else {
            SurahListContent(
                viewModel = viewModel,
                uiState = uiState
            )
        }

        if (detail != null) {
            DetailToolbar(
                audioActive = playerState.visible,
                onDecrease = { viewModel.changeFontSize(increase = false) },
                onIncrease = { viewModel.changeFontSize(increase = true) },
                onPlayAll = { viewModel.playAllVerses() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        if (playerState.visible) {
            MiniPlayer(
                state = playerState,
                onToggleRepeat = { viewModel.toggleRepeat() },
                onToggleInfinite = { viewModel.toggleInfinite() },
                onStop = { viewModel.stopAudio() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (tafsir != null) {
        TafsirDialog(
            state = tafsir!!,
            onDismiss = { viewModel.dismissTafsir() }
        )
    }
}

// Subtext mini player 1:1 web updatePlayerSubtext():
// "Menyiapkan..." selagi prepare; "Ayat X" / "Otomatis: Ayat X"
// + " | ∞" kalau infinite, atau " | Ulang: n/m" kalau target > 0.
private fun playerSubtext(state: PlayerState): String {
    if (state.preparing) return "Menyiapkan..."
    val modeText = if (state.mode == PlayMode.ALL) "Otomatis: " else ""
    val repeatText = when {
        state.isInfiniteLoop -> " | ∞"
        state.targetRepeat > 0 ->
            " | Ulang: ${state.currentRepeatCount}/${state.targetRepeat}"
        else -> ""
    }
    return modeText + "Ayat ${state.ayahNumber}" + repeatText
}

// .dynamic-pill 1:1 web (index.html:463-487 + CSS 150-160):
// pill glass radius 30, padding 10x16, kiri ikon soundwave hijau +
// "Murottal" + subtext, kanan repeat (badge angka 1-8 kalau
// targetRepeat > 0) + infinite (oranye kalau aktif) + stop merah.
// HANYA tampil saat audio bunyi (class .visible di web).
@Composable
private fun MiniPlayer(
    state: PlayerState,
    onToggleRepeat: () -> Unit,
    onToggleInfinite: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
            .shadow(12.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(YasinColors.DarkGlassBackground)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(30.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = YasinColors.Green,
            modifier = Modifier.size(26.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        ) {
            Text(
                text = "Murottal",
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkText
            )
            Text(
                text = playerSubtext(state),
                fontFamily = YasinSansFamily,
                fontSize = 12.sp,
                color = YasinColors.DarkMuted
            )
        }
        // Tombol repeat + badge angka (web #badgeRepeat, oranye solid).
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onToggleRepeat() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Repeat,
                contentDescription = "Ulang",
                tint = if (state.targetRepeat > 0) {
                    YasinColors.AccentOrange
                } else {
                    YasinColors.DarkMuted
                },
                modifier = Modifier.size(26.dp)
            )
            if (state.targetRepeat > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(YasinColors.AccentOrange)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.targetRepeat.toString(),
                        fontFamily = YasinSansFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onToggleInfinite() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AllInclusive,
                contentDescription = "Ulang tanpa henti",
                tint = if (state.isInfiniteLoop) {
                    YasinColors.AccentOrange
                } else {
                    YasinColors.DarkMuted
                },
                modifier = Modifier.size(24.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onStop() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.StopCircle,
                contentDescription = "Berhenti",
                tint = YasinColors.Red,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

// .detail-toolbar 1:1 web (index.html:503-510 + CSS 161-172):
// pill glass radius 999, padding 7, tombol A- / A+ (teks oranye
// 800, min 46x42) + "Putar Semua" oranye solid (ikon play + teks).
// Selalu tampil di halaman detail; saat mini player aktif naik ke
// atas pill (web .audio-active bottom 96px).
@Composable
private fun DetailToolbar(
    audioActive: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bottomPadding by animateDpAsState(
        targetValue = if (audioActive) 80.dp else 10.dp,
        label = "toolbarBottom"
    )
    Row(
        modifier = modifier
            .padding(bottom = bottomPadding)
            .shadow(12.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(YasinColors.DarkGlassBackground)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(999.dp))
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .height(42.dp)
                .width(46.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onDecrease() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "A-",
                fontFamily = YasinSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.AccentOrange
            )
        }
        Box(
            modifier = Modifier
                .height(42.dp)
                .width(46.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onIncrease() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "A+",
                fontFamily = YasinSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.AccentOrange
            )
        }
        Row(
            modifier = Modifier
                .height(42.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(YasinColors.AccentOrange)
                .clickable { onPlayAll() }
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Putar Semua",
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(start = 7.dp)
            )
        }
    }
}

// #quranPage: hero + panel cari + "Daftar Surah" + 114 baris surah.
// Kalau ada hasil "Cari Ayat", daftar surah diganti hasil pencarian.
@Composable
private fun SurahListContent(
    viewModel: QuranViewModel,
    uiState: QuranUiState,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusSearch by viewModel.focusSearch.collectAsStateWithLifecycle()

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            focusRequester.requestFocus()
            keyboardController?.show()
            viewModel.clearSearchFocus()
        }
    }

    val filtered = viewModel.filteredSurahs()
    val showingSearch = uiState.searchResults != null
    val selectedQori by viewModel.selectedQori.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 12.dp)
    ) {
        QuranHero()
        Spacer(modifier = Modifier.height(12.dp))
        QoriPickerRow(
            selectedQori = selectedQori,
            onSelect = { viewModel.setQori(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        SearchPanel(
            query = uiState.query,
            searching = uiState.searching,
            error = uiState.searchError,
            focusRequester = focusRequester,
            onQueryChange = { viewModel.onQueryChange(it) },
            onSearchAyat = { viewModel.searchAyat() }
        )
        Spacer(modifier = Modifier.height(18.dp))
        if (uiState.isOffline && uiState.surahs.isNotEmpty()) {
            OfflineBadge()
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (showingSearch) {
            SearchResultsHead(
                query = uiState.searchQuery,
                count = uiState.searchResults!!.size,
                onClose = { viewModel.clearSearchResults() }
            )
        } else {
            SectionHead(
                title = "DAFTAR SURAH",
                count = "${filtered.size} surah"
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (uiState.loading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = YasinColors.AccentOrange)
            }
        } else if (uiState.loadFailed && uiState.surahs.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Gagal memuat daftar surah. Periksa koneksi internet.",
                    fontFamily = YasinSansFamily,
                    fontSize = 14.sp,
                    color = YasinColors.DarkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Coba lagi",
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange,
                    modifier = Modifier.clickable { viewModel.retryLoad() }
                )
            }
        } else if (showingSearch) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.searchResults!!.isEmpty()) {
                    item {
                        Text(
                            text = "Tidak ada ayat yang cocok.",
                            fontFamily = YasinSansFamily,
                            fontSize = 14.sp,
                            color = YasinColors.DarkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    itemsIndexed(uiState.searchResults!!) { _, hit ->
                        SearchHitCard(
                            hit = hit,
                            surahName = viewModel.surahLatinName(hit.surah_number),
                            onClick = { viewModel.openSurah(hit.surah_number, hit.ayah_number) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                itemsIndexed(filtered, key = { _, s -> s.nomor }) { _, surah ->
                    SurahRow(
                        surah = surah,
                        onClick = { viewModel.openSurah(surah.nomor) }
                    )
                }
            }
        }
    }
}

// .quran-hero
@Composable
private fun QuranHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(YasinColors.FeatureGradient)
            .padding(20.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 112.sp,
            color = YasinColors.HeroWatermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 28.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Al-Qur'an",
                fontFamily = YasinSansFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                color = Color.White
            )
            Text(
                text = "Baca, dengarkan, dan lanjutkan hafalan dari 114 surah.",
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Color(0xC7FFFFFF),
                modifier = Modifier.padding(top = 7.dp)
            )
        }
    }
}

// Pemilih qori v11.2.17 — 1:1 isi web (#qoriSelect): 5 qori, nama
// lengkap. Jelas di halaman Al-Qur'an (daftar + detail), BUKAN
// disembunyikan di Pengaturan. Satu pref "qori" (yasin_prayer)
// dipakai ulang Pengaturan Bagian 4. Ganti qori saat audio bunyi
// -> audio lama berhenti (ViewModel.setQori).
@Composable
private fun QoriPickerRow(
    selectedQori: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(YasinColors.DarkCard)
                .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(18.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "QORI",
                    fontFamily = YasinSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = YasinColors.DarkMuted
                )
                Text(
                    text = qoriName(selectedQori),
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "Ganti",
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.AccentOrange
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = YasinColors.DarkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = YasinColors.DarkCard
        ) {
            QORI_LIST.forEach { qori ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = qori.name,
                            fontFamily = YasinSansFamily,
                            fontSize = 15.sp,
                            fontWeight = if (qori.code == selectedQori) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            },
                            color = YasinColors.DarkText
                        )
                    },
                    trailingIcon = if (qori.code == selectedQori) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = YasinColors.AccentOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(qori.code)
                    }
                )
            }
        }
    }
}

// Penanda kecil saat data yang tampil berasal dari cache (offline).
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

// .quran-search-panel: radius 17, padding 7, gap 7; tombol "Cari Ayat"
// oranye solid radius 12.
@Composable
private fun SearchPanel(
    query: String,
    searching: Boolean,
    error: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSearchAyat: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(17.dp))
                .background(YasinColors.DarkCard)
                .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(17.dp))
                .padding(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Cari nama atau nomor surah",
                        fontFamily = YasinSansFamily,
                        fontSize = 16.sp,
                        color = YasinColors.DarkMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = YasinColors.DarkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchAyat() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = YasinColors.DarkText,
                    unfocusedTextColor = YasinColors.DarkText,
                    cursorColor = YasinColors.AccentOrange
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )
            Text(
                text = if (searching) "Mencari..." else "Cari Ayat",
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(YasinColors.AccentOrange)
                    .clickable(enabled = !searching) { onSearchAyat() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
        if (error.isNotBlank()) {
            Text(
                text = error,
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                color = YasinColors.Red,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )
        }
    }
}

// .quran-section-head: strong 0.82rem uppercase + span 0.76rem muted.
@Composable
private fun SectionHead(title: String, count: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = YasinSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = YasinColors.DarkText
        )
        Text(
            text = count,
            fontFamily = YasinSansFamily,
            fontSize = 12.sp,
            color = YasinColors.DarkMuted
        )
    }
}

@Composable
private fun SearchResultsHead(query: String, count: Int, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Hasil pencarian ayat untuk: \"$query\" ($count)",
            fontFamily = YasinSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = YasinColors.DarkMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Tutup",
            fontFamily = YasinSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = YasinColors.AccentOrange,
            modifier = Modifier.clickable { onClose() }
        )
    }
}

// .surah-row
@Composable
private fun SurahRow(surah: SurahJson, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(YasinColors.SurahNumberBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = surah.nomor.toString().padStart(2, '0'),
                fontFamily = YasinSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.AccentOrange
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 13.dp)
        ) {
            Text(
                text = surah.namaLatin,
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
            Text(
                text = "${surah.arti} · ${surah.jumlahAyat} ayat",
                fontFamily = YasinSansFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        Text(
            text = surah.nama,
            fontFamily = YasinArabFamily,
            fontSize = 28.sp,
            color = YasinColors.AccentOrange
        )
    }
}

// .search-hit-card
@Composable
private fun SearchHitCard(hit: SearchHitJson, surahName: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Text(
            text = "$surahName : Ayat ${hit.ayah_number}",
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = YasinColors.AccentOrange
        )
        Text(
            text = hit.arab,
            fontFamily = YasinArabFamily,
            fontSize = 24.sp,
            lineHeight = 44.sp,
            textAlign = TextAlign.End,
            color = YasinColors.DarkText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
        Text(
            text = hit.translation,
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

// #detailPage: hero surah + kartu-kartu ayat.
@Composable
private fun SurahDetailContent(
    viewModel: QuranViewModel,
    detailState: SurahDetailState
) {
    val detail = detailState.detail
    val listState = rememberLazyListState()
    val playingIndex by viewModel.playingIndex.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val selectedQori by viewModel.selectedQori.collectAsStateWithLifecycle()
    val audioError by viewModel.audioError.collectAsStateWithLifecycle()
    val arabFontSizeSp by viewModel.arabFontSizeSp.collectAsStateWithLifecycle()

    // Dari hasil "Cari Ayat": scroll ke ayat tujuan + highlight.
    LaunchedEffect(detailState.targetAyah, detail.ayat.size) {
        val target = detailState.targetAyah
        if (target != null && detail.ayat.isNotEmpty()) {
            val index = detail.ayat.indexOfFirst { it.nomorAyat == target }
            if (index >= 0) {
                listState.scrollToItem(index + 1)
                viewModel.clearTargetAyah()
            }
        }
    }

    // Web highlightVerse(): ayat yang sedang bunyi di-scroll ke
    // atas layar. Posisi item ayat = hero + qori + (badge offline?)
    // + (pesan error audio?) + indeks ayat.
    LaunchedEffect(playingIndex) {
        val index = playingIndex
        if (index != null && detail.ayat.isNotEmpty()) {
            var position = 2 + index
            if (detailState.offline && detail.ayat.isNotEmpty()) position += 1
            if (audioError != null) position += 1
            listState.animateScrollToItem(position)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 12.dp),
        // Ruang bawah supaya ayat terakhir tidak tertutup toolbar
        // mengambang (56dp + jarak) dan mini player bila aktif.
        contentPadding = PaddingValues(
            bottom = if (playerState.visible) 128.dp else 68.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DetailSurahHero(detail = detail)
        }
        item {
            QoriPickerRow(
                selectedQori = selectedQori,
                onSelect = { viewModel.setQori(it) }
            )
        }
        if (detailState.offline && detail.ayat.isNotEmpty()) {
            item { OfflineBadge() }
        }
        if (audioError != null) {
            item {
                Text(
                    text = audioError!!,
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    color = YasinColors.Red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp)
                )
            }
        }
        if (detailState.loading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = YasinColors.AccentOrange)
                }
            }
        } else if (detailState.error.isNotBlank() && detail.ayat.isEmpty()) {
            // Gagal + tanpa cache: tetap di detail, jangan buang ke daftar.
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = detailState.error,
                        fontFamily = YasinSansFamily,
                        fontSize = 14.sp,
                        color = YasinColors.DarkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Coba lagi",
                        fontFamily = YasinSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = YasinColors.AccentOrange,
                        modifier = Modifier.clickable { viewModel.retryDetail() }
                    )
                }
            }
        } else {
            itemsIndexed(detail.ayat, key = { _, v -> v.nomorAyat }) { index, ayah ->
                VerseCard(
                    ayah = ayah,
                    isPlaying = playingIndex == index,
                    arabFontSizeSp = arabFontSizeSp,
                    isBookmarked = bookmarks.contains("${detail.nomor}:${ayah.nomorAyat}"),
                    onBookmark = { viewModel.toggleBookmark(detail.nomor, ayah.nomorAyat) },
                    onTafsir = {
                        viewModel.showTafsir(detail.nomor, ayah.nomorAyat, detail.namaLatin)
                    },
                    onPlay = { viewModel.togglePlayAyah(index, ayah) }
                )
            }
        }
    }
}

// .detail-surah-hero: radius 24, padding 18, judul 1.45rem/800,
// meta 0.78rem rgba(255,255,255,0.76).
@Composable
private fun DetailSurahHero(detail: SurahDetailJson) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.FeatureGradient)
            .padding(18.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 112.sp,
            color = YasinColors.HeroWatermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 36.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Surah ${detail.namaLatin}",
                fontFamily = YasinSansFamily,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                color = Color.White
            )
            Text(
                text = "${detail.arti} · ${detail.jumlahAyat} ayat · ${detail.tempatTurun}",
                fontFamily = YasinSansFamily,
                fontSize = 12.sp,
                color = Color(0xC2FFFFFF),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// .verse-card: padding 17, radius 20, border 0.5px, badge nomor,
// tombol bookmark / Tafsir / play, Arab 2.2rem rata kanan lh 2.05,
// latin 0.86rem oranye, indo 0.88rem.
// Ayat yang sedang bunyi: border oranye + latar biru samar
// (web .verse-card.active). Ukuran Arab dari toolbar A- / A+
// (v11.2.18), line-height ikut skala 72/35 seperti aslinya.
@Composable
private fun VerseCard(
    ayah: AyahJson,
    isPlaying: Boolean,
    arabFontSizeSp: Float,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onTafsir: () -> Unit,
    onPlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isPlaying) YasinColors.SurahNumberBackground
                else YasinColors.DarkCard
            )
            .border(
                0.5.dp,
                if (isPlaying) YasinColors.AccentOrange
                else YasinColors.DarkGlassBorder,
                RoundedCornerShape(20.dp)
            )
            .padding(17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(YasinColors.DarkGrayFill)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ayah.nomorAyat.toString(),
                    fontFamily = YasinSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .width(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(YasinColors.DarkGrayFill)
                        .clickable { onBookmark() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) YasinColors.AccentOrange else YasinColors.DarkText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(YasinColors.DarkGrayFill)
                        .clickable { onTafsir() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tafsir",
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = YasinColors.DarkText
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(YasinColors.AccentOrange)
                        .clickable { onPlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Berhenti" else "Putar",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(
            text = ayah.teksArab,
            fontFamily = YasinArabFamily,
            fontSize = arabFontSizeSp.sp,
            lineHeight = (arabFontSizeSp * 72f / 35f).sp,
            textAlign = TextAlign.End,
            color = YasinColors.DarkText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 17.dp)
        )
        Text(
            text = ayah.teksLatin,
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = YasinColors.AccentOrange,
            modifier = Modifier.padding(top = 17.dp)
        )
        Text(
            text = ayah.teksIndonesia,
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            lineHeight = 23.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

// Sheet tafsir web (#tafsirSheet) -> dialog native: judul "Tafsir
// Jalalayn", subjudul "Surah X - Ayat N", isi tafsir.
@Composable
private fun TafsirDialog(state: TafsirState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = YasinColors.DarkCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Tafsir Jalalayn",
                fontFamily = YasinSansFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkText
            )
        },
        text = {
            Column {
                Text(
                    text = "Surah ${state.surahName} - Ayat ${state.ayahNumber}",
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    color = YasinColors.DarkMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (state.loading) {
                    CircularProgressIndicator(color = YasinColors.AccentOrange)
                } else {
                    Text(
                        text = state.text,
                        fontFamily = YasinSansFamily,
                        fontSize = 17.sp,
                        lineHeight = 29.sp,
                        color = YasinColors.DarkText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Tutup",
                    fontFamily = YasinSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange
                )
            }
        }
    )
}
