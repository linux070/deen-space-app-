package com.example.data.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int,
    val monthName: String,
    val year: Int,
    val suffix: String = "AH"
)

data class WeekDayItem(
    val label: String,
    val dateNumber: Int,
    val isToday: Boolean
)

data class CalendarDayCell(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val hijri: HijriDateInfo,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val observance: String? = null
)

object IslamicDateHelper {
    private val hijriMonths = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Thani",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    fun getObservance(hijri: HijriDateInfo): String? = when (hijri.monthNumber to hijri.day) {
        1 to 1 -> "Islamic New Year"
        1 to 10 -> "Day of Ashura"
        3 to 12 -> "Mawlid al-Nabi"
        7 to 27 -> "Isra' and Mi'raj"
        8 to 15 -> "Mid-Sha'ban"
        9 to 1 -> "Start of Ramadan"
        9 to 27 -> "Laylat al-Qadr (observed)"
        10 to 1 -> "Eid al-Fitr"
        12 to 9 -> "Day of Arafah"
        12 to 10 -> "Eid al-Adha"
        else -> null
    }

    /**
     * Converts a Gregorian date to the civil/tabular Islamic (Hijri) date
     * using pure integer Julian Day arithmetic — 100% offline and deterministic
     * across every Android API level.
     */
    fun getTodayHijri(
        calendar: Calendar = Calendar.getInstance(),
        dayOffset: Int = 0
    ): HijriDateInfo {
        var y = calendar.get(Calendar.YEAR)
        var m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)

        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        val jd = (365.25 * (y + 4716)).toInt() + (30.6001 * (m + 1)).toInt() + d + b - 1524 + dayOffset

        var z = jd - 1948440 + 10632
        val n = (z - 1) / 10631
        z = z - 10631 * n + 354
        val j = ((10985 - z) / 5316) * ((50 * z) / 17719) + (z / 5670) * ((43 * z) / 15238)
        z = z - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = ((24 * z) / 709).coerceIn(1, 12)
        val day = z - (709 * month) / 24
        val year = 30 * n + j - 30

        val monthName = hijriMonths[month - 1]
        return HijriDateInfo(
            day = day,
            monthNumber = month,
            monthName = monthName,
            year = year,
            suffix = "AH"
        )
    }

    fun getFormattedGregorian(locale: Locale): String {
        return SimpleDateFormat("EEEE, MMMM d, yyyy", locale).format(Date())
    }

    fun formatGregorianDate(year: Int, month: Int, day: Int, locale: Locale): String {
        val cal = Calendar.getInstance().apply { set(year, month, day) }
        return SimpleDateFormat("EEEE, MMMM d, yyyy", locale).format(cal.time)
    }

    fun formatGregorianMonth(year: Int, month: Int, locale: Locale): String {
        val cal = Calendar.getInstance().apply { set(year, month, 1) }
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    /** Returns Sunday through Saturday for the current week. */
    fun getCurrentWeek(): List<WeekDayItem> {
        val today = Calendar.getInstance()
        val todayYear = today.get(Calendar.YEAR)
        val todayDayOfYear = today.get(Calendar.DAY_OF_YEAR)

        val cursor = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.SUNDAY
            val diffFromSunday = get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            add(Calendar.DAY_OF_MONTH, -diffFromSunday)
        }

        val labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        return (0..6).map { idx ->
            val isToday = cursor.get(Calendar.YEAR) == todayYear &&
                cursor.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
            val item = WeekDayItem(
                label = labels[idx],
                dateNumber = cursor.get(Calendar.DAY_OF_MONTH),
                isToday = isToday
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            item
        }
    }

    /** Builds a full 5- or 6-row Sun–Sat month grid with exact Hijri conversions. */
    fun getMonthGrid(year: Int, month: Int, dayOffset: Int = 0): List<CalendarDayCell> {
        val today = Calendar.getInstance()
        val todayY = today.get(Calendar.YEAR)
        val todayM = today.get(Calendar.MONTH)
        val todayD = today.get(Calendar.DAY_OF_MONTH)

        val firstDay = Calendar.getInstance().apply {
            set(year, month, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val leadingDays = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val cursor = (firstDay.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingDays)
        }

        val totalCells = if (leadingDays + firstDay.getActualMaximum(Calendar.DAY_OF_MONTH) > 35) 42 else 35

        return (0 until totalCells).map {
            val cy = cursor.get(Calendar.YEAR)
            val cm = cursor.get(Calendar.MONTH)
            val cd = cursor.get(Calendar.DAY_OF_MONTH)
            val hijri = getTodayHijri(cursor, dayOffset = dayOffset)
            val cell = CalendarDayCell(
                year = cy,
                month = cm,
                dayOfMonth = cd,
                hijri = hijri,
                isCurrentMonth = cy == year && cm == month,
                isToday = cy == todayY && cm == todayM && cd == todayD,
                observance = getObservance(hijri)
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            cell
        }
    }

    fun getHijriMonthSpanLabel(year: Int, month: Int, dayOffset: Int = 0): String {
        val startCal = Calendar.getInstance().apply { set(year, month, 1, 12, 0, 0) }
        val endCal = Calendar.getInstance().apply {
            set(year, month, startCal.getActualMaximum(Calendar.DAY_OF_MONTH), 12, 0, 0)
        }
        val hStart = getTodayHijri(startCal, dayOffset = dayOffset)
        val hEnd = getTodayHijri(endCal, dayOffset = dayOffset)
        return when {
            hStart.monthName == hEnd.monthName && hStart.year == hEnd.year ->
                "${hStart.monthName} ${hStart.year} AH"
            hStart.year == hEnd.year ->
                "${hStart.monthName} – ${hEnd.monthName} ${hStart.year} AH"
            else ->
                "${hStart.monthName} ${hStart.year} – ${hEnd.monthName} ${hEnd.year} AH"
        }
    }
}
