package com.alquran.pro.ui.calendar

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.time.LocalDate
import java.time.YearMonth

/**
 * Menu Kalender (Hijriah & Masehi) 1:1 dari kalender.html.
 *
 * - Jarak atas hero SAMA dengan Home v11.2.13: Scaffold innerPadding
 *   (status bar) + 2dp, tanpa statusBarsPadding, tanpa TopBar, tanpa
 *   tombol back di layar (back sistem -> Home di MainActivity).
 * - .calendar-hero: min-height 176, radius 26, padding 20, gradient
 *   FeatureGradient, watermark ۞ 8rem kanan bawah, kicker
 *   "KALENDER HARIAN", today-masehi 1.4rem/800, today-hijri
 *   0.92rem/700, pill "Masehi & Hijriah".
 * - Hero + grid Hijriah dihitung LOKAL (HijrahDate + koreksi), bukan
 *   API MyQuran seperti web — jalan offline, tidak "Gagal memuat API".
 * - Aksen oranye solid #FF9F0A (aksen aplikasi; kalender.html memakai
 *   --accent biru yang di web disinkron dari warna aksen aplikasi).
 */
@Composable
fun HijriCalendarScreen(
    viewModel: CalendarViewModel,
    modifier: Modifier = Modifier
) {
    val yearMonth by viewModel.hijriMonth.collectAsStateWithLifecycle()
    val adj by viewModel.hijriAdj.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()
    var pickerOpen by remember { mutableStateOf(false) }
    val today = LocalDate.now()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 12.dp)
    ) {
        HijriHero(today = today, adj = adj)
        Spacer(modifier = Modifier.height(14.dp))
        HijriControls(
            yearMonth = yearMonth,
            adj = adj,
            onPrev = { viewModel.changeHijriMonth(-1) },
            onNext = { viewModel.changeHijriMonth(1) },
            onPickerClick = { pickerOpen = true },
            onAdjChange = { viewModel.changeAdj(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        HijriGrid(
            yearMonth = yearMonth,
            adj = adj,
            today = today,
            holidays = holidays
        )
        val events = remember(yearMonth, adj, holidays) {
            hijriMonthEvents(yearMonth, adj, holidays)
        }
        if (events.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HijriEventPanel(events = events)
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (pickerOpen) {
        MonthPickerDialog(
            initial = yearMonth,
            accent = YasinColors.AccentOrange,
            onDismiss = { pickerOpen = false },
            onPick = {
                viewModel.setHijriMonth(it)
                pickerOpen = false
            }
        )
    }
}

@Composable
private fun HijriHero(today: LocalDate, adj: Int) {
    val hijri = hijriFrom(today, adj)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .shadow(12.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(YasinColors.FeatureGradient)
            .padding(20.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 128.sp,
            color = Color(0x24FFFFFF),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 46.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = Color(0xC2FFFFFF)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "KALENDER HARIAN",
                    fontFamily = YasinSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = Color(0xC2FFFFFF)
                )
            }
            Text(
                text = formatIndonesianDate(today),
                fontFamily = YasinSansFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                lineHeight = 27.sp,
                color = Color.White,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = if (hijri != null) {
                    "${hijri.day} ${hijri.monthName} ${hijri.year} H"
                } else {
                    ""
                },
                fontFamily = YasinSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xD6FFFFFF),
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(YasinColors.HeroStatusFill)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.NightsStay,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = Color(0xE6FFFFFF)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Masehi & Hijriah",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xE6FFFFFF)
                )
            }
        }
    }
}

@Composable
private fun HijriControls(
    yearMonth: YearMonth,
    adj: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPickerClick: () -> Unit,
    onAdjChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(
            text = "PILIH BULAN",
            fontFamily = YasinSansFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(start = 2.dp, bottom = 11.dp)
        )
        MonthHeader(
            yearMonth = yearMonth,
            navButtonSize = 40,
            navButtonRadius = 12,
            navBackground = YasinColors.DarkGrayFill,
            navIconColor = YasinColors.AccentOrange,
            onPrev = onPrev,
            onNext = onNext,
            onPickerClick = onPickerClick
        )
        Spacer(modifier = Modifier.height(11.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(YasinColors.DarkBackground)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.NightsStay,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = YasinColors.DarkMuted
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Koreksi NU/Hilal",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkMuted
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.RemoveCircle,
                    contentDescription = "Kurangi koreksi hijriah",
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { onAdjChange(-1) },
                    tint = YasinColors.AccentOrange
                )
                Text(
                    text = if (adj > 0) "+$adj" else adj.toString(),
                    fontFamily = YasinSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = YasinColors.DarkText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(34.dp)
                )
                Icon(
                    imageVector = Icons.Filled.AddCircle,
                    contentDescription = "Tambah koreksi hijriah",
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { onAdjChange(1) },
                    tint = YasinColors.AccentOrange
                )
            }
        }
    }
}

@Composable
private fun HijriGrid(
    yearMonth: YearMonth,
    adj: Int,
    today: LocalDate,
    holidays: Map<LocalDate, HolidayEntry>
) {
    val dayNames = listOf("Ahad", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 11.dp, vertical = 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            dayNames.forEachIndexed { index, name ->
                Text(
                    text = name,
                    fontFamily = YasinSansFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = when (index) {
                        0 -> YasinColors.Red
                        5 -> YasinColors.Green
                        else -> YasinColors.DarkMuted
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 6.dp)
                )
            }
        }
        val offset = firstDayOffset(yearMonth)
        val daysInMonth = yearMonth.lengthOfMonth()
        val totalCells = offset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - offset + 1
                    if (day < 1 || day > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val date = yearMonth.atDay(day)
                        HijriCell(
                            date = date,
                            adj = adj,
                            isToday = date == today,
                            isHoliday = holidays[date]?.isHoliday == true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (row < rows - 1) Spacer(modifier = Modifier.height(5.dp))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.padding(horizontal = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            LegendItem(YasinColors.AccentOrange, "Hari ini")
            LegendItem(YasinColors.Red, "Ahad / libur")
            LegendItem(YasinColors.Green, "Jumat")
        }
    }
}

@Composable
private fun HijriCell(
    date: LocalDate,
    adj: Int,
    isToday: Boolean,
    isHoliday: Boolean,
    modifier: Modifier = Modifier
) {
    val dayIndex = webDayIndex(date)
    val isSunday = dayIndex == 0
    val isFriday = dayIndex == 5
    // Prioritas warna web: merah (Ahad/libur) menang atas hijau Jumat.
    val isRed = isHoliday || isSunday
    val gregorianColor = when {
        isToday -> YasinColors.AccentOrange
        isRed -> YasinColors.Red
        isFriday -> YasinColors.Green
        else -> YasinColors.DarkText
    }
    val hijriDay = hijriFrom(date, adj)?.day
    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (isRed) YasinColors.HolidaySoft
                else YasinColors.DarkBackground
            )
            .border(
                width = if (isToday) 2.dp else 1.dp,
                color = if (isToday) YasinColors.AccentOrange
                else Color.Transparent,
                shape = RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isHoliday && !isToday) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(YasinColors.Red)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 16.sp,
                color = gregorianColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hijriDay?.let { arabicIndic(it) } ?: "",
                fontFamily = YasinArabFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
                color = YasinColors.AccentOrange
            )
        }
    }
}

@Composable
private fun HijriEventPanel(events: List<CalendarEvent>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = YasinColors.AccentOrange
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "Hari Penting & Libur",
                fontFamily = YasinSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        events.forEachIndexed { index, event ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when {
                            event.isHoliday -> Icons.Filled.CheckCircle
                            event.isIslamic -> Icons.Filled.NightsStay
                            else -> Icons.Filled.CalendarMonth
                        },
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = when {
                            event.isHoliday -> YasinColors.Red
                            event.isIslamic -> YasinColors.AccentOrange
                            else -> YasinColors.DarkMuted
                        }
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = "${event.date.dayOfMonth} " +
                            "${INDONESIAN_MONTHS[event.date.monthValue - 1]} " +
                            "${event.date.year}",
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (event.isHoliday) YasinColors.Red
                        else YasinColors.DarkText
                    )
                }
                Text(
                    text = event.name,
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = YasinColors.DarkMuted,
                    modifier = Modifier.padding(start = 24.dp, top = 3.dp)
                )
            }
            if (index < events.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(YasinColors.DarkGlassBorder)
                )
            }
        }
    }
}
