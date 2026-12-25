package com.karkhana.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtil {
    private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val ymRegex = Regex("""^\d{4}-\d{2}$""")

    private val isoFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val isoUtcFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    private val displayFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMM yyyy", Locale.US)
    }
    private val shortFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMM", Locale.US)
    }
    private val monthFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("MMMM yyyy", Locale.US)
    }
    private val dateTimeFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    }
    private val backupStampFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US)
    }

    private fun parseIsoStrict(dateIso: String): Date? {
        val trimmed = dateIso.trim()
        if (!isoRegex.matches(trimmed)) return null
        return runCatching { isoFmt.get()?.parse(trimmed) }.getOrNull()
    }

    private fun parseYearMonthStrict(ym: String): Pair<Int, Int>? {
        val trimmed = ym.trim()
        if (!ymRegex.matches(trimmed)) return null
        val year = trimmed.substring(0, 4).toIntOrNull() ?: return null
        val month = trimmed.substring(5, 7).toIntOrNull() ?: return null
        return if (year in 1..9999 && month in 1..12) year to month else null
    }

    fun isValidIsoDate(dateIso: String): Boolean = parseIsoStrict(dateIso) != null

    fun todayIso(): String = isoFmt.get()!!.format(Date())

    fun backupTimestamp(): String = backupStampFmt.get()!!.format(Date())

    fun yesterdayIso(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -1)
        return isoFmt.get()!!.format(cal.time)
    }

    fun currentYearMonth(): String = todayIso().substring(0, 7)

    fun toEpochMs(dateIso: String): Long? {
        val trimmed = dateIso.trim()
        if (!isoRegex.matches(trimmed)) return null
        return runCatching { isoUtcFmt.get()?.parse(trimmed)?.time }.getOrNull()
    }

    fun fromEpochMs(ms: Long): String = isoUtcFmt.get()!!.format(Date(ms))

    fun shiftYearMonth(ym: String, deltaMonths: Int): String {
        val (year, month) = parseYearMonthStrict(ym) ?: return currentYearMonth()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1) // Set day 1 before YEAR/MONTH to prevent day-31 rollover
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun shiftDateIso(dateIso: String, deltaDays: Int): String {
        val d = parseIsoStrict(dateIso) ?: return dateIso
        val cal = Calendar.getInstance().apply {
            time = d
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return isoFmt.get()!!.format(cal.time)
    }

    fun formatDisplay(dateIso: String): String {
        val d = parseIsoStrict(dateIso) ?: return dateIso
        return displayFmt.get()!!.format(d)
    }

    fun formatShort(dateIso: String): String {
        val d = parseIsoStrict(dateIso) ?: return dateIso
        return shortFmt.get()!!.format(d)
    }

    fun formatDateTime(epochMs: Long): String = dateTimeFmt.get()!!.format(Date(epochMs))

    fun formatShortDateFromMs(epochMs: Long): String = shortFmt.get()!!.format(Date(epochMs))

    /** Calendar days elapsed since startEpochMs (0 on start day, never negative). */
    fun daysElapsed(startEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (nowMs <= startEpochMs) return 0
        val startCal = Calendar.getInstance().apply {
            timeInMillis = startEpochMs
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val nowCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((nowCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt()
        return diffDays.coerceAtLeast(0)
    }

    fun formatMonthLabel(ym: String): String {
        val (year, month) = parseYearMonthStrict(ym) ?: return ym
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
        }
        return monthFmt.get()!!.format(cal.time)
    }

    /** Returns list of nullable day-of-month ints padded so index 0 is Monday (Mon..Sun). */
    fun buildMonthCalendarCells(ym: String): List<Int?> {
        val (year, month) = parseYearMonthStrict(ym) ?: return emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val leadingBlanks = (firstDayOfWeek + 5) % 7 // Mon=0..Sun=6
        val cells = mutableListOf<Int?>()
        repeat(leadingBlanks) { cells.add(null) }
        for (d in 1..daysInMonth) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    fun dayIso(ym: String, day: Int): String = "$ym-${String.format(Locale.US, "%02d", day)}"

    /** Returns day-of-month (1..31) for a strict ISO date, or null if malformed. */
    fun dayNumber(dateIso: String): Int? {
        val d = parseIsoStrict(dateIso) ?: return null
        val cal = Calendar.getInstance().apply { time = d }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    /** Returns short localized weekday label (e.g. "Mon" / "सोम") for a strict ISO date. */
    fun shortWeekday(dateIso: String, isHi: Boolean): String {
        val d = parseIsoStrict(dateIso) ?: return ""
        val cal = Calendar.getInstance().apply { time = d }
        val idx = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val en = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val hi = arrayOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
        return if (isHi) hi[idx] else en[idx]
    }
}
