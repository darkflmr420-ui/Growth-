package com.example.domain

import java.util.Calendar
import java.util.Locale

/**
 * Pure API-24-safe date utility using ISO YYYY-MM-DD strings.
 * Avoids java.time desugaring requirements while staying deterministic and timezone-safe.
 */
object DateUtil {
    val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    val DAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val DAY_FULL = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )

    fun format(year: Int, month1To12: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1To12, day)

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Returns a friendly active default date inside the selected tracking year. */
    fun defaultDateForYear(year: Int): String {
        val today = todayIso()
        return if (yearOf(today) == year) today else format(year, 1, 1)
    }

    fun parseParts(iso: String): Triple<Int, Int, Int> {
        val parts = iso.split("-")
        if (parts.size != 3) return Triple(2027, 1, 1)
        return Triple(
            parts[0].toIntOrNull() ?: 2027,
            (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12),
            (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31)
        )
    }

    fun yearOf(iso: String): Int = parseParts(iso).first
    fun monthOf(iso: String): Int = parseParts(iso).second
    fun dayOf(iso: String): Int = parseParts(iso).third

    private fun toCalendar(iso: String): Calendar {
        val (y, m, d) = parseParts(iso)
        return Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
        }
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    fun daysInMonth(year: Int, month1To12: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month1To12 - 1, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfYear(iso: String): Int = toCalendar(iso).get(Calendar.DAY_OF_YEAR)

    /** Returns 0 = Monday .. 6 = Sunday */
    fun weekdayIndexMon0(iso: String): Int {
        val calDay = toCalendar(iso).get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
        return (calDay + 5) % 7
    }

    fun weekdayBit(iso: String): Int = 1 shl weekdayIndexMon0(iso)

    fun dayName(iso: String): String = DAY_FULL[weekdayIndexMon0(iso)]
    fun dayShortName(iso: String): String = DAY_SHORT[weekdayIndexMon0(iso)]
    fun monthName(month1To12: Int): String = MONTH_NAMES[(month1To12 - 1).coerceIn(0, 11)]
    fun monthShortName(month1To12: Int): String = MONTH_SHORT[(month1To12 - 1).coerceIn(0, 11)]

    fun prettyDate(iso: String): String {
        val (y, m, d) = parseParts(iso)
        return "${monthShortName(m)} $d, $y"
    }

    fun prettyShortDate(iso: String): String {
        val (_, m, d) = parseParts(iso)
        return "${monthShortName(m)} $d"
    }

    fun addDays(iso: String, delta: Int): String {
        val cal = toCalendar(iso)
        cal.add(Calendar.DAY_OF_YEAR, delta)
        return format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun datesInMonth(year: Int, month1To12: Int): List<String> {
        val count = daysInMonth(year, month1To12)
        return (1..count).map { day -> format(year, month1To12, day) }
    }

    fun datesInYear(year: Int): List<String> {
        val list = ArrayList<String>(daysInYear(year))
        for (m in 1..12) {
            val count = daysInMonth(year, m)
            for (d in 1..count) list.add(format(year, m, d))
        }
        return list
    }

    /** Returns the 7 ISO dates (Mon..Sun) containing [iso]. */
    fun weekDatesContaining(iso: String): List<String> {
        val offset = weekdayIndexMon0(iso)
        val monday = addDays(iso, -offset)
        return (0..6).map { addDays(monday, it) }
    }

    fun isDateScheduled(weekdaysMask: Int, iso: String): Boolean {
        return (weekdaysMask and weekdayBit(iso)) != 0
    }

    fun isFutureRelativeToToday(iso: String, today: String = todayIso()): Boolean = iso > today

    fun formatWeekdaysMask(mask: Int): String {
        if (mask == 127) return "Every day"
        if (mask == 31) return "Weekdays"
        if (mask == 96) return "Weekends"
        val names = (0..6).filter { (mask and (1 shl it)) != 0 }.map { DAY_SHORT[it] }
        return if (names.isEmpty()) "No days" else names.joinToString(", ")
    }

    fun yearProgressInfo(year: Int, today: String = todayIso()): YearProgressInfo {
        val total = daysInYear(year)
        val currentY = yearOf(today)
        return when {
            currentY < year -> YearProgressInfo(
                year = year,
                dayOfYear = 0,
                daysCompleted = 0,
                daysRemaining = total,
                totalDays = total,
                fraction = 0f,
                statusLabel = "Starts Jan 1, $year"
            )
            currentY > year -> YearProgressInfo(
                year = year,
                dayOfYear = total,
                daysCompleted = total,
                daysRemaining = 0,
                totalDays = total,
                fraction = 1f,
                statusLabel = "Year Complete"
            )
            else -> {
                val doy = dayOfYear(today)
                val completed = (doy - 1).coerceAtLeast(0)
                val remaining = (total - doy).coerceAtLeast(0)
                YearProgressInfo(
                    year = year,
                    dayOfYear = doy,
                    daysCompleted = completed,
                    daysRemaining = remaining,
                    totalDays = total,
                    fraction = doy.toFloat() / total.toFloat(),
                    statusLabel = "Day $doy of $total"
                )
            }
        }
    }
}

data class YearProgressInfo(
    val year: Int,
    val dayOfYear: Int,
    val daysCompleted: Int,
    val daysRemaining: Int,
    val totalDays: Int,
    val fraction: Float,
    val statusLabel: String
)
