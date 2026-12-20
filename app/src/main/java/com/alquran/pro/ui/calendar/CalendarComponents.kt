package com.alquran.pro.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily
import java.time.YearMonth

/**
 * Komponen bersama kedua kalender: header bulan (prev / picker / next),
 * dialog pemilih bulan-tahun, titik legenda.
 *
 * Web memakai <input type="month">; native memakai dialog bersih:
 * stepper tahun + grid 12 nama bulan, ketuk bulan = pilih + tutup.
 * Tahun dibatasi 1900..2100 (rentang aman konversi HijrahDate).
 */

@Composable
fun MonthHeader(
    yearMonth: YearMonth,
    navButtonSize: Int,
    navButtonRadius: Int,
    navBackground: Color,
    navIconColor: Color,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPickerClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MonthNavButton(
            size = navButtonSize,
            radius = navButtonRadius,
            background = navBackground,
            iconColor = navIconColor,
            contentDescription = "Bulan sebelumnya",
            onClick = onPrev
        ) {
            Icon(
                imageVector = Icons.Filled.ChevronLeft,
                contentDescription = "Bulan sebelumnya",
                modifier = Modifier.size(20.dp),
                tint = navIconColor
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(YasinColors.DarkBackground)
                .border(1.dp, YasinColors.DarkGlassBorder, RoundedCornerShape(12.dp))
                .clickable { onPickerClick() }
                .padding(horizontal = 6.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatMonthYear(yearMonth),
                fontFamily = YasinSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkText,
                textAlign = TextAlign.Center
            )
        }
        MonthNavButton(
            size = navButtonSize,
            radius = navButtonRadius,
            background = navBackground,
            iconColor = navIconColor,
            contentDescription = "Bulan berikutnya",
            onClick = onNext
        ) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Bulan berikutnya",
                modifier = Modifier.size(20.dp),
                tint = navIconColor
            )
        }
    }
}

@Composable
private fun MonthNavButton(
    size: Int,
    radius: Int,
    background: Color,
    iconColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(radius.dp))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun MonthPickerDialog(
    initial: YearMonth,
    accent: Color,
    onDismiss: () -> Unit,
    onPick: (YearMonth) -> Unit
) {
    var year by remember { mutableIntStateOf(initial.year) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = YasinColors.DarkCard,
        title = {
            Text(
                text = "Pilih Bulan",
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = YasinColors.DarkText
            )
        },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonthNavButton(
                        size = 40,
                        radius = 12,
                        background = YasinColors.DarkGrayFill,
                        iconColor = accent,
                        contentDescription = "Tahun sebelumnya",
                        onClick = { if (year > 1900) year-- }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = "Tahun sebelumnya",
                            modifier = Modifier.size(20.dp),
                            tint = accent
                        )
                    }
                    Text(
                        text = year.toString(),
                        fontFamily = YasinSansFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = YasinColors.DarkText
                    )
                    MonthNavButton(
                        size = 40,
                        radius = 12,
                        background = YasinColors.DarkGrayFill,
                        iconColor = accent,
                        contentDescription = "Tahun berikutnya",
                        onClick = { if (year < 2100) year++ }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Tahun berikutnya",
                            modifier = Modifier.size(20.dp),
                            tint = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                // Grid 3 kolom x 4 baris nama bulan.
                for (rowStart in 0 until 12 step 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val month = rowStart + col + 1
                            val selected =
                                year == initial.year && month == initial.monthValue
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) accent
                                        else YasinColors.DarkBackground
                                    )
                                    .clickable {
                                        onPick(YearMonth.of(year, month))
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = INDONESIAN_MONTHS[month - 1],
                                    fontFamily = YasinSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White
                                    else YasinColors.DarkText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    if (rowStart < 9) Spacer(modifier = Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Batal",
                    fontFamily = YasinSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    )
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = YasinSansFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = YasinColors.DarkMuted
        )
    }
}
