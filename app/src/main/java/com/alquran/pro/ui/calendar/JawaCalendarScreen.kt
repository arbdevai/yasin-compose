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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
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
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily
import java.time.LocalDate
import java.time.YearMonth

/**
 * Menu Kalender Jawa 1:1 dari kalender-jawa.html — murni lokal/offline.
 *
 * - Jarak atas hero SAMA dengan Home v11.2.13: Scaffold innerPadding
 *   (status bar) + 2dp, tanpa statusBarsPadding.
 * - Navbar + tombol back halaman standalone web TIDAK di-port (aturan
 *   no TopBar / no back di layar menang); aksi "Hari ini" web menjadi
 *   pill kecil di pojok hero.
 * - Hero radius 24 padding 20 gradient teal JawaGradient, kicker
 *   "WETON HARI INI", tanggal, weton besar 1.85rem/850, detail neptu.
 * - Kartu kalender radius 22 padding 14, header prev/picker/next 42px,
 *   sel min-height 62 radius 11 (tanggal, pasaran, "N {neptu}").
 * - Kartu "Libur & Cuti Bersama" + catatan sumber SKB 3 Menteri 2026.
 */
@Composable
fun JawaCalendarScreen(
    viewModel: CalendarViewModel,
    modifier: Modifier = Modifier
) {
    val yearMonth by viewModel.jawaMonth.collectAsStateWithLifecycle()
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
        JawaHero(today = today, onTodayClick = { viewModel.jawaGoToday() })
        Spacer(modifier = Modifier.height(16.dp))
        JawaGridCard(
            yearMonth = yearMonth,
            today = today,
            onPrev = { viewModel.changeJawaMonth(-1) },
            onNext = { viewModel.changeJawaMonth(1) },
            onPickerClick = { pickerOpen = true }
        )
        Spacer(modifier = Modifier.height(16.dp))
        JawaEventCard(yearMonth = yearMonth)
        Text(
            text = "Data libur dan cuti bersama 2026 mengacu pada " +
                "SKB 3 Menteri Tahun 2026. Kalender tetap dapat dipakai offline.",
            fontFamily = YasinSansFamily,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = YasinColors.DarkMuted,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 14.dp)
        )
    }

    if (pickerOpen) {
        MonthPickerDialog(
            initial = yearMonth,
            accent = YasinColors.JawaAccent,
            onDismiss = { pickerOpen = false },
            onPick = {
                viewModel.setJawaMonth(it)
                pickerOpen = false
            }
        )
    }
}

@Composable
private fun JawaHero(today: LocalDate, onTodayClick: () -> Unit) {
    val weton = wetonFor(today)
    val dayName = INDONESIAN_DAYS[webDayIndex(today)]
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.JawaGradient)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WETON HARI INI",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = Color(0xC2FFFFFF)
                )
                // Aksi "Hari ini" web (dulu di navbar) sebagai pill kecil.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(YasinColors.HeroStatusFill)
                        .clickable { onTodayClick() }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Hari ini",
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
            Text(
                text = formatIndonesianDate(today),
                fontFamily = YasinSansFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(top = 9.dp)
            )
            Text(
                text = "$dayName ${weton.pasaran}",
                fontFamily = YasinSansFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                lineHeight = 34.sp,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "Neptu ${weton.neptu} - Siklus weton 35 hari",
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                color = Color(0xDBFFFFFF),
                modifier = Modifier.padding(top = 7.dp)
            )
        }
    }
}

@Composable
private fun JawaGridCard(
    yearMonth: YearMonth,
    today: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPickerClick: () -> Unit
) {
    val dayNames = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
    val eventsByDate = remember(yearMonth) {
        jawaMonthEvents(yearMonth).groupBy { it.date }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        MonthHeader(
            yearMonth = yearMonth,
            navButtonSize = 42,
            navButtonRadius = 13,
            navBackground = YasinColors.JawaAccentSoft,
            navIconColor = YasinColors.JawaAccent,
            onPrev = onPrev,
            onNext = onNext,
            onPickerClick = onPickerClick
        )
        Spacer(modifier = Modifier.height(15.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            dayNames.forEachIndexed { index, name ->
                Text(
                    text = name,
                    fontFamily = YasinSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (index == 0) YasinColors.JawaDanger
                    else YasinColors.DarkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 7.dp)
                )
            }
        }
        val offset = firstDayOffset(yearMonth)
        val daysInMonth = yearMonth.lengthOfMonth()
        val rows = (offset + daysInMonth + 6) / 7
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
                        JawaCell(
                            date = date,
                            isToday = date == today,
                            events = eventsByDate[date].orEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (row < rows - 1) Spacer(modifier = Modifier.height(5.dp))
        }
        Spacer(modifier = Modifier.height(13.dp))
        Row(
            modifier = Modifier.padding(horizontal = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            LegendItem(YasinColors.JawaDanger, "Libur nasional")
            LegendItem(YasinColors.JawaLeave, "Cuti bersama")
        }
    }
}

@Composable
private fun JawaCell(
    date: LocalDate,
    isToday: Boolean,
    events: List<JawaEvent>,
    modifier: Modifier = Modifier
) {
    val weton = wetonFor(date)
    val hasHoliday = events.any { it.type == JawaEventType.HOLIDAY }
    val hasLeave = events.any { it.type == JawaEventType.LEAVE }
    val isSunday = webDayIndex(date) == 0
    Box(
        modifier = modifier
            .heightIn(min = 62.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                when {
                    hasHoliday -> YasinColors.JawaDangerSoft
                    hasLeave -> YasinColors.JawaLeaveSoft
                    else -> YasinColors.DarkBackground
                }
            )
            .border(
                width = if (isToday) 2.dp else 1.dp,
                color = if (isToday) YasinColors.JawaAccent
                else Color.Transparent,
                shape = RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 2.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasHoliday || hasLeave) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasHoliday) YasinColors.JawaDanger
                        else YasinColors.JawaLeave
                    )
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 16.sp,
                color = if (isSunday) YasinColors.JawaDanger
                else YasinColors.DarkText
            )
            Text(
                text = weton.pasaran,
                fontFamily = YasinSansFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 13.sp,
                color = YasinColors.JawaAccent,
                modifier = Modifier.padding(top = 5.dp)
            )
            Text(
                text = "N ${weton.neptu}",
                fontFamily = YasinSansFamily,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun JawaEventCard(yearMonth: YearMonth) {
    val events = remember(yearMonth) { jawaMonthEvents(yearMonth) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(YasinColors.DarkCard)
            .border(0.5.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = YasinColors.JawaAccent
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Libur & Cuti Bersama",
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        if (events.isEmpty()) {
            Text(
                text = if (yearMonth.year == 2026) {
                    "Tidak ada libur nasional atau cuti bersama pada bulan ini."
                } else {
                    "Data resmi libur nasional dan cuti bersama yang " +
                        "tersimpan offline tersedia untuk tahun 2026."
                },
                fontFamily = YasinSansFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = YasinColors.DarkMuted,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            events.forEachIndexed { index, event ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = formatIndonesianDateShort(event.date),
                        fontFamily = YasinSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = YasinColors.JawaAccent,
                        modifier = Modifier.width(54.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.name,
                            fontFamily = YasinSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 18.sp,
                            color = YasinColors.DarkText
                        )
                        val isHoliday = event.type == JawaEventType.HOLIDAY
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isHoliday) YasinColors.JawaDangerSoft
                                    else YasinColors.JawaLeaveSoft
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isHoliday) "Libur nasional"
                                else "Cuti bersama",
                                fontFamily = YasinSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isHoliday) YasinColors.JawaDanger
                                else YasinColors.JawaLeave
                            )
                        }
                    }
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
}
