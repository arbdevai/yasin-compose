package com.alquran.pro.ui.calendar

import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Logika kalender MURNI (tanpa UI, tanpa Android) — Kalender Hijriah
 * (kalender.html) + Kalender Jawa (kalender-jawa.html), dipisah dari
 * UI supaya bisa diverifikasi nilainya.
 *
 * Perbaikan fondasi dari web: konversi Hijriah dihitung LOKAL dengan
 * [HijrahDate] (kalender Umm al-Qura, tersedia sejak API 26 = minSdk),
 * BUKAN dari API MyQuran seperti hero web — jadi hero + grid + acara
 * Islam jalan offline dan tidak pernah menampilkan "Gagal memuat API".
 * Koreksi NU/Hilal (-3..+3 hari) diterapkan konsisten ke ketiganya:
 * tanggal Masehi digeser [adj] hari dulu, baru dikonversi.
 */

val INDONESIAN_MONTHS: List<String> = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

/** Nama hari Indonesia, indeks 0 = Minggu (seperti Date.getDay() web). */
val INDONESIAN_DAYS: List<String> = listOf(
    "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
)

/** Nama bulan Hijriah bahasa Indonesia, indeks 0 = Muharram. */
val HIJRI_MONTHS: List<String> = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
    "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
    "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
)

data class HijriParts(val day: Int, val month: Int, val year: Int) {
    val monthName: String get() = HIJRI_MONTHS.getOrElse(month - 1) { "" }
}

/**
 * Konversi tanggal Masehi ke Hijriah secara lokal.
 * [adj] = koreksi NU/Hilal dalam hari (-3..+3), diterapkan ke tanggal
 * Masehi sebelum konversi — persis getArabicHijriDay web.
 * Null hanya bila tanggal di luar rentang HijrahDate (di luar
 * kira-kira 1882..2174); navigasi bulan dibatasi 1900..2100.
 */
fun hijriFrom(date: LocalDate, adj: Int): HijriParts? {
    return try {
        val hijri = HijrahDate.from(date.plusDays(adj.toLong()))
        HijriParts(
            day = hijri.get(ChronoField.DAY_OF_MONTH),
            month = hijri.get(ChronoField.MONTH_OF_YEAR),
            year = hijri.get(ChronoField.YEAR)
        )
    } catch (_: Exception) {
        null
    }
}

private const val ARABIC_INDIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"

/** Angka Latin -> digit Arab-Indic (١٢٣), untuk angka Hijriah di grid. */
fun arabicIndic(value: Int): String =
    value.toString().map { c ->
        if (c in '0'..'9') ARABIC_INDIC_DIGITS[c - '0'] else c
    }.joinToString("")

/**
 * Acara Islam offline, persis map islamicEvents kalender.html.
 * Kunci "bulanHijriah-tanggalHijriah".
 */
val ISLAMIC_EVENTS: Map<Pair<Int, Int>, String> = mapOf(
    (1 to 1) to "Tahun Baru Islam (1 Muharram)",
    (1 to 10) to "Puasa Asyura (10 Muharram)",
    (7 to 27) to "Isra' Mi'raj (27 Rajab)",
    (8 to 15) to "Nisfu Sya'ban (15 Sya'ban)",
    (9 to 1) to "Awal Ramadhan (1 Ramadhan)",
    (9 to 17) to "Nuzulul Qur'an (17 Ramadhan)",
    (10 to 1) to "Hari Raya Idul Fitri (1 Syawal)",
    (12 to 9) to "Puasa Arafah (9 Dzulhijjah)",
    (12 to 10) to "Hari Raya Idul Adha (10 Dzulhijjah)"
)

fun islamicEventFor(date: LocalDate, adj: Int): String? {
    val hijri = hijriFrom(date, adj) ?: return null
    return ISLAMIC_EVENTS[hijri.month to hijri.day]
}

/** Satu entri libur/perayaan dari API guangrei (calendar.json). */
data class HolidayEntry(
    val date: LocalDate,
    val name: String,
    /** true = libur nasional/cuti bersama; false = perayaan saja. */
    val isHoliday: Boolean
)

/** Acara satu hari di panel "Hari Penting & Libur". */
data class CalendarEvent(
    val date: LocalDate,
    val name: String,
    val isHoliday: Boolean,
    val isIslamic: Boolean
)

/**
 * Gabung libur guangrei + acara Islam satu bulan, urut tanggal.
 * Acara Islam yang sudah terwakili entri libur di tanggal yang sama
 * (mis. Idul Fitri, 1 Ramadan) tidak diduplikat — padanan cek
 * `exists` web, tapi dengan normalisasi ejaan (Ramadhan/Ramadan,
 * Idul Fitri/Idulfitri) supaya dedup-nya benar-benar bekerja.
 */
fun hijriMonthEvents(
    yearMonth: YearMonth,
    adj: Int,
    holidays: Map<LocalDate, HolidayEntry>
): List<CalendarEvent> {
    val events = mutableListOf<CalendarEvent>()
    var date = yearMonth.atDay(1)
    val end = yearMonth.atEndOfMonth()
    while (!date.isAfter(end)) {
        holidays[date]?.let { entry ->
            events.add(
                CalendarEvent(
                    date = date,
                    name = entry.name,
                    isHoliday = entry.isHoliday,
                    isIslamic = false
                )
            )
        }
        islamicEventFor(date, adj)?.let { islamicName ->
            val duplicate = events.any { existing ->
                existing.date == date &&
                    significantTokens(existing.name)
                        .intersect(significantTokens(islamicName))
                        .isNotEmpty()
            }
            if (!duplicate) {
                events.add(
                    CalendarEvent(
                        date = date,
                        name = islamicName,
                        isHoliday = false,
                        isIslamic = true
                    )
                )
            }
        }
        date = date.plusDays(1)
    }
    return events.sortedWith(compareBy({ it.date }, { !it.isHoliday }))
}

private fun significantTokens(name: String): Set<String> {
    val stopwords = setOf(
        "hari", "raya", "tahun", "baru", "puasa", "awal", "the"
    )
    return name.lowercase()
        .replace("ramadhan", "ramadan")
        .replace("idulfitri", "idul fitri")
        .replace("iduladha", "idul adha")
        .replace("muharam", "muharram")
        .split(Regex("[^a-z]+"))
        .filter { it.length > 3 && it !in stopwords }
        .toSet()
}

/** Offset kolom hari pertama bulan (0 = Minggu), untuk grid 7 kolom. */
fun firstDayOffset(yearMonth: YearMonth): Int =
    yearMonth.atDay(1).dayOfWeek.value % 7

/** Indeks hari web (0 = Minggu .. 6 = Sabtu) dari tanggal lokal. */
fun webDayIndex(date: LocalDate): Int = date.dayOfWeek.value % 7

fun formatIndonesianDate(date: LocalDate): String =
    "${INDONESIAN_DAYS[webDayIndex(date)]}, ${date.dayOfMonth} " +
        "${INDONESIAN_MONTHS[date.monthValue - 1]} ${date.year}"

fun formatIndonesianDateShort(date: LocalDate): String =
    "${date.dayOfMonth} ${INDONESIAN_MONTHS[date.monthValue - 1].take(3)}"

fun formatMonthYear(yearMonth: YearMonth): String =
    "${INDONESIAN_MONTHS[yearMonth.monthValue - 1]} ${yearMonth.year}"

/* ---------------- Kalender Jawa (kalender-jawa.html) ---------------- */

val PASARAN: List<String> = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

/** Neptu hari, indeks 0 = Minggu: persis DAY_NEPTU web. */
val DAY_NEPTU: List<Int> = listOf(5, 4, 3, 7, 8, 6, 9)

val PASARAN_NEPTU: Map<String, Int> = mapOf(
    "Legi" to 5, "Pahing" to 9, "Pon" to 7, "Wage" to 4, "Kliwon" to 8
)

data class Weton(val pasaran: String, val neptu: Int)

/**
 * Weton persis getPasaran/getWeton web: hari dihitung dari tanggal
 * lokal (epochDay = hari sejak 1970-01-01, padanan
 * Date.UTC(y,m,d) - EPOCH_UTC), jadi tidak kena geser timezone.
 * Verifikasi: 2026-12-06 Minggu Pahing 14; 2026-12-20 Minggu Legi 10;
 * 1970-01-01 Kamis Wage 12; 2026-01-01 Kamis Pon 15.
 */
fun wetonFor(date: LocalDate): Weton {
    val days = date.toEpochDay()
    val pasaran = PASARAN[(((days + 3) % 5 + 5) % 5).toInt()]
    val neptu = DAY_NEPTU[webDayIndex(date)] + (PASARAN_NEPTU[pasaran] ?: 0)
    return Weton(pasaran = pasaran, neptu = neptu)
}

enum class JawaEventType { HOLIDAY, LEAVE }

data class JawaEvent(
    val date: LocalDate,
    val name: String,
    val type: JawaEventType
)

/**
 * EVENTS_2026 kalender-jawa.html, disalin persis (25 entri di file
 * web). Jangan tambah/kurang tanpa sumber SKB resmi.
 */
val JAWA_EVENTS_2026: List<JawaEvent> = listOf(
    JawaEvent(LocalDate.of(2026, 1, 1), "Tahun Baru 2026 Masehi", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 1, 16), "Isra Mikraj Nabi Muhammad saw.", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 2, 16), "Cuti bersama Tahun Baru Imlek 2577 Kongzili", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 2, 17), "Tahun Baru Imlek 2577 Kongzili", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 3, 18), "Cuti bersama Hari Suci Nyepi", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 3, 19), "Hari Suci Nyepi (Tahun Baru Saka 1948)", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 3, 20), "Cuti bersama Idulfitri 1447 H", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 3, 21), "Hari Raya Idulfitri 1447 H", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 3, 22), "Hari Raya Idulfitri 1447 H", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 3, 23), "Cuti bersama Idulfitri 1447 H", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 3, 24), "Cuti bersama Idulfitri 1447 H", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 4, 3), "Wafat Yesus Kristus", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 4, 5), "Kebangkitan Yesus Kristus (Paskah)", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 5, 1), "Hari Buruh Internasional", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 5, 14), "Kenaikan Yesus Kristus", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 5, 15), "Cuti bersama Kenaikan Yesus Kristus", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 5, 27), "Hari Raya Iduladha 1447 H", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 5, 28), "Cuti bersama Iduladha 1447 H", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 5, 31), "Hari Raya Waisak 2570 BE", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 6, 1), "Hari Lahir Pancasila", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 6, 16), "1 Muharam Tahun Baru Islam 1448 H", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 8, 17), "Proklamasi Kemerdekaan", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 8, 25), "Maulid Nabi Muhammad saw.", JawaEventType.HOLIDAY),
    JawaEvent(LocalDate.of(2026, 12, 24), "Cuti bersama Kelahiran Yesus Kristus", JawaEventType.LEAVE),
    JawaEvent(LocalDate.of(2026, 12, 25), "Kelahiran Yesus Kristus", JawaEventType.HOLIDAY)
)

fun jawaMonthEvents(yearMonth: YearMonth): List<JawaEvent> =
    JAWA_EVENTS_2026.filter { YearMonth.from(it.date) == yearMonth }
