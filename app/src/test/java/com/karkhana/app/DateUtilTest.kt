package com.karkhana.app

import com.karkhana.app.util.DateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilTest {

    @Test
    fun leapYearFebruary2024VsNonLeap2026() {
        val feb2024 = DateUtil.buildMonthCalendarCells("2024-02")
        assertTrue(feb2024.size % 7 == 0)
        assertEquals(29, feb2024.count { it != null })
        assertEquals(29, feb2024.filterNotNull().maxOrNull())

        val feb2026 = DateUtil.buildMonthCalendarCells("2026-02")
        assertTrue(feb2026.size % 7 == 0)
        assertEquals(28, feb2026.count { it != null })
        assertEquals(28, feb2026.filterNotNull().maxOrNull())

        assertEquals("2024-02-29", DateUtil.shiftDateIso("2024-02-28", 1))
        assertEquals("2026-03-01", DateUtil.shiftDateIso("2026-02-28", 1))
    }

    @Test
    fun shiftYearMonthCrossesYearBoundaries() {
        assertEquals("2027-01", DateUtil.shiftYearMonth("2026-12", 1))
        assertEquals("2025-12", DateUtil.shiftYearMonth("2026-01", -1))
        assertEquals("2026-02", DateUtil.shiftYearMonth("2026-01", 1))
    }

    @Test
    fun formatDisplayValidDatesAndMalformedShortDate() {
        assertEquals("05 Jan 2026", DateUtil.formatDisplay("2026-01-05"))
        assertEquals("05 Jan", DateUtil.formatShort("2026-01-05"))
        assertEquals("2026-1", DateUtil.formatDisplay("2026-1"))
        assertEquals("bad", DateUtil.formatDisplay("bad"))
        assertEquals("December 2026", DateUtil.formatMonthLabel("2026-12"))
        assertEquals("2026-02-05", DateUtil.dayIso("2026-02", 5))
    }

    @Test
    fun formatDisplayRejectsImpossibleCalendarDatesInsteadOfLenientRollover() {
        // Lenient SimpleDateFormat silently rolls "2026-13-45" -> "14 Feb 2027"
        assertEquals("Impossible date must not roll over to a fake valid date", "2026-13-45", DateUtil.formatDisplay("2026-13-45"))
    }

    @Test
    fun formatDisplayRejectsFeb30InsteadOfRollingToMarch() {
        assertEquals("Impossible date 2026-02-30 must not roll over to 02 Mar 2026", "2026-02-30", DateUtil.formatDisplay("2026-02-30"))
    }

    @Test
    fun shiftYearMonthDoesNotCrashOnMalformedInput() {
        // Currently throws NumberFormatException / IndexOutOfBoundsException
        val outBad = DateUtil.shiftYearMonth("bad", 1)
        assertTrue("Expected safe fallback for 'bad', got $outBad", outBad.matches(Regex("\\d{4}-\\d{2}")))

        val outShort = DateUtil.shiftYearMonth("2026-1", 1)
        assertTrue("Expected safe fallback for '2026-1', got $outShort", outShort.matches(Regex("\\d{4}-\\d{2}")))
    }

    @Test
    fun shiftYearMonthDoesNotCrashOnMissingMonth() {
        val out = DateUtil.shiftYearMonth("2026", 1)
        assertTrue("Expected safe fallback for '2026', got $out", out.matches(Regex("\\d{4}-\\d{2}")))
    }

    @Test
    fun formatMonthLabelDoesNotCrashOnMalformedInput() {
        assertEquals("bad-01", DateUtil.formatMonthLabel("bad-01"))
        assertEquals("2026-bad", DateUtil.formatMonthLabel("2026-bad"))
    }

    @Test
    fun buildMonthCalendarCellsDoesNotCrashOnMalformedInput() {
        val bad = DateUtil.buildMonthCalendarCells("bad")
        assertTrue("Expected empty or valid 7-col grid for 'bad', got size=${bad.size}", bad.size % 7 == 0)

        val missing = DateUtil.buildMonthCalendarCells("2026")
        assertTrue("Expected empty or valid 7-col grid for '2026', got size=${missing.size}", missing.size % 7 == 0)
    }

    @Test
    fun buildMonthCalendarCellsRejectsOutOfRangeMonth13() {
        val res = DateUtil.buildMonthCalendarCells("2026-13")
        assertTrue("Month 13 should not silently build Jan 2027 calendar", res.isEmpty())
    }

    @Test
    fun shiftDateIsoDoesNotSilentlyRollInvalidDate() {
        val shifted = DateUtil.shiftDateIso("2026-13-45", 1)
        assertEquals("Invalid date should not silently roll over to Feb 2027", "2026-13-45", shifted)
    }

    @Test
    fun daysElapsedHandlesSameDayPastAndFuture() {
        val now = 1_766_534_400_000L // fixed UTC epoch
        assertEquals(0, DateUtil.daysElapsed(now, now))
        assertEquals(0, DateUtil.daysElapsed(now + 86_400_000L, now))
        assertEquals(5, DateUtil.daysElapsed(now - 5L * 86_400_000L, now))
    }

    @Test
    fun dayNumberAndShortWeekdayHandleValidAndMalformedDates() {
        assertEquals(25, DateUtil.dayNumber("2026-12-25"))
        assertEquals("Fri", DateUtil.shortWeekday("2026-12-25", isHi = false))
        assertEquals("शुक्र", DateUtil.shortWeekday("2026-12-25", isHi = true))
        assertEquals(null, DateUtil.dayNumber("2026-02-30"))
        assertEquals("", DateUtil.shortWeekday("bad", isHi = false))
    }
}
