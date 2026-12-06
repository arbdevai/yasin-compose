package com.alquran.pro.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alquran.pro.ui.theme.YasinArabFamily
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Bagian 2 — halaman Jadwal Sholat 1:1 dari index.html #jadwalPage.
 *
 * - Jarak atas hero SAMA dengan Home v11.2.13: Scaffold innerPadding
 *   (status bar) + 2dp, tanpa statusBarsPadding, tanpa padding atas
 *   tambahan (aturan user 2026-12-06 14:57 WIB).
 * - .prayer-hero: radius 26, min-height 202, padding 20, gradient
 *   #075E54 -> #087F67 58% -> #10A37F, watermark "۞" 8rem, kicker
 *   0.68rem/800, .time-hero 3.55rem/800, .date-hero 0.82rem,
 *   .countdown-box pill rgba(255,255,255,0.17) blur 16.
 * - .prayer-location: radius 18, padding 14, ikon 38x38 radius 12.
 * - .prayer-schedule-card: radius 20, head 0.88rem/800, .sholat-row
 *   padding 13 16, highlight = gray-fill + border kiri 4px oranye.
 * - Tidak ada TopBar/navbar (dihapus di v11.2.10) dan tidak ada tombol
 *   back di layar — back sistem kembali ke Home (di MainActivity).
 * - Tombol "Kalender" di web membuka kalenderPage — halaman Kalender
 *   baru dibangun di Bagian 4, jadi di sini belum berfungsi.
 */
@Composable
fun PrayerScreen(
    viewModel: PrayerViewModel,
    modifier: Modifier = Modifier
) {
    val clock by viewModel.clock.collectAsStateWithLifecycle()
    val dateText by viewModel.dateText.collectAsStateWithLifecycle()
    val jadwal by viewModel.jadwal.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val locationName by viewModel.locationName.collectAsStateWithLifecycle()
    val nextPrayer by viewModel.nextPrayer.collectAsStateWithLifecycle()
    val countdown by viewModel.countdown.collectAsStateWithLifecycle()
    val citySheetOpen by viewModel.citySheetOpen.collectAsStateWithLifecycle()
    val azanAuto by viewModel.azanAuto.collectAsStateWithLifecycle()
    val azanVolume by viewModel.azanVolume.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 12.dp)
    ) {
        PrayerHero(clock = clock, dateText = dateText, countdown = countdown)
        Spacer(modifier = Modifier.height(14.dp))
        PrayerActions(
            locationName = locationName,
            onLocationClick = { viewModel.openCitySheet() },
            onCalendarClick = { /* Kalender — Bagian 4 */ }
        )
        Spacer(modifier = Modifier.height(16.dp))
        PrayerScheduleCard(
            jadwal = jadwal,
            nextPrayer = nextPrayer,
            loading = loading,
            loadFailed = loadFailed,
            onRetry = { viewModel.retryLoad() }
        )
        Spacer(modifier = Modifier.height(16.dp))
        AzanSettingsCard(
            azanAuto = azanAuto,
            azanVolume = azanVolume,
            onAzanAutoChange = { viewModel.setAzanAuto(it) },
            onAzanVolumeChange = { viewModel.setAzanVolume(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (citySheetOpen) {
        CityPickerDialog(viewModel = viewModel)
    }
}

// .prayer-hero
@Composable
private fun PrayerHero(clock: String, dateText: String, countdown: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 202.dp)
            .shadow(12.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(YasinColors.FeatureGradient)
            .padding(20.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 128.sp,
            color = YasinColors.HeroWatermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 46.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.NightsStay,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = Color(0xC2FFFFFF)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "JADWAL SHOLAT",
                    fontFamily = YasinSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = Color(0xC2FFFFFF)
                )
            }
            Text(
                text = clock,
                fontFamily = YasinSansFamily,
                fontSize = 57.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-4).sp,
                lineHeight = 57.sp,
                color = Color.White,
                modifier = Modifier.padding(top = 9.dp)
            )
            Text(
                text = dateText,
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xD1FFFFFF),
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(YasinColors.HeroStatusFill)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = countdown,
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
    }
}

// .prayer-actions: lokasi (1fr) + tombol Kalender 88px.
@Composable
private fun PrayerActions(
    locationName: String,
    onLocationClick: () -> Unit,
    onCalendarClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(YasinColors.DarkCard)
                .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(18.dp))
                .clickable { onLocationClick() }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(YasinColors.LocationIconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = YasinColors.AccentOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = "Lokasi Saat Ini",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkMuted
                )
                Text(
                    text = locationName,
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = YasinColors.DarkText,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .width(88.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(YasinColors.DarkCard)
                .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(18.dp))
                .clickable { onCalendarClick() }
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(YasinColors.LocationIconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = YasinColors.AccentOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Kalender",
                fontFamily = YasinSansFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// .prayer-schedule-card + .sholat-row
@Composable
private fun PrayerScheduleCard(
    jadwal: Map<String, String>,
    nextPrayer: String?,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Waktu Sholat",
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
            Text(
                text = "HARI INI",
                fontFamily = YasinSansFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = YasinColors.DarkMuted
            )
        }
        if (loading && jadwal.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = YasinColors.AccentOrange)
            }
        } else if (loadFailed && jadwal.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Gagal memuat jadwal sholat.",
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
                    modifier = Modifier.clickable { onRetry() }
                )
            }
        } else {
            for ((key, label) in PRAYER_ORDER) {
                val time = jadwal[key] ?: "--:--"
                val highlighted = key == nextPrayer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (highlighted) 4.dp else 0.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (highlighted) YasinColors.DarkGrayFill else Color.Transparent
                        )
                        .border(
                            width = if (highlighted) 0.dp else 0.5.dp,
                            color = if (highlighted) Color.Transparent else YasinColors.DarkGlassBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontFamily = YasinSansFamily,
                        fontSize = 15.sp,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                        color = if (highlighted) YasinColors.AccentOrange else YasinColors.DarkText
                    )
                    Text(
                        text = time,
                        fontFamily = YasinSansFamily,
                        fontSize = 15.sp,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (highlighted) YasinColors.AccentOrange else YasinColors.DarkText
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

// Pengaturan azan dari panel Pengaturan web: "Azan Otomatis" (switch
// hijau saat aktif) + "Volume Azan" 20-100% langkah 5. Nilai tersimpan;
// penjadwalan azan sungguhan (AlarmManager) belum dibangun — Bagian 4.
@Composable
private fun AzanSettingsCard(
    azanAuto: Boolean,
    azanVolume: Int,
    onAzanAutoChange: (Boolean) -> Unit,
    onAzanVolumeChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Azan Otomatis",
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText
                )
                Text(
                    text = "Notifikasi & Audio Latar Belakang",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    color = YasinColors.DarkMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Switch(
                checked = azanAuto,
                onCheckedChange = onAzanAutoChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = YasinColors.Green,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFF39393D),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Volume Azan",
                    fontFamily = YasinSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText
                )
                Text(
                    text = "Minimal 20% - Maksimal 100%",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    color = YasinColors.DarkMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "$azanVolume%",
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = YasinColors.AccentOrange
            )
        }
        Slider(
            value = azanVolume.toFloat(),
            onValueChange = { onAzanVolumeChange(it.toInt()) },
            valueRange = 20f..100f,
            steps = 15,
            colors = SliderDefaults.colors(
                thumbColor = YasinColors.AccentOrange,
                activeTrackColor = YasinColors.AccentOrange,
                inactiveTrackColor = YasinColors.DarkGrayFill
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
        Text(
            text = "Penjadwalan azan otomatis belum aktif di bagian ini — pengaturan di atas tersimpan dan dipakai mulai Bagian 4 (Pengaturan).",
            fontFamily = YasinSansFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

// Sheet pilih kota web (#locationSheet) -> dialog native: cari + daftar.
@Composable
private fun CityPickerDialog(viewModel: PrayerViewModel) {
    val query by viewModel.cityQuery.collectAsStateWithLifecycle()
    val citiesLoading by viewModel.citiesLoading.collectAsStateWithLifecycle()
    val cities = viewModel.filteredCities()

    AlertDialog(
        onDismissRequest = { viewModel.closeCitySheet() },
        containerColor = YasinColors.DarkCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Pilih Kota",
                fontFamily = YasinSansFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkText
            )
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp)) {
                TextField(
                    value = query,
                    onValueChange = { viewModel.onCityQueryChange(it) },
                    placeholder = {
                        Text(
                            text = "Cari nama kota atau kabupaten...",
                            fontFamily = YasinSansFamily,
                            fontSize = 15.sp,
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
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = YasinColors.DarkGrayFill,
                        unfocusedContainerColor = YasinColors.DarkGrayFill,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = YasinColors.DarkText,
                        unfocusedTextColor = YasinColors.DarkText,
                        cursorColor = YasinColors.AccentOrange
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (citiesLoading && cities.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = YasinColors.AccentOrange)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(cities, key = { it.id }) { city ->
                            Text(
                                text = city.lokasi,
                                fontFamily = YasinSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = YasinColors.DarkText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectCity(city) }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.closeCitySheet() }) {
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
