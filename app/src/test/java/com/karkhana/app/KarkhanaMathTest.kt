package com.karkhana.app

import com.karkhana.app.data.db.*
import com.karkhana.app.data.repository.FinancialSummary
import com.karkhana.app.data.repository.earnedPaiseFor
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KarkhanaMathTest {

    @Test
    fun formatsIndianRupeesProperly() {
        assertEquals("₹0", MoneyUtil.formatPaise(0L))
        assertEquals("₹750", MoneyUtil.formatPaise(75_000L))
        assertEquals("₹1,25,000", MoneyUtil.formatPaise(12_500_000L))
        assertEquals("₹1,250.50", MoneyUtil.formatPaise(125_050L))
        assertEquals("-₹500", MoneyUtil.formatPaise(-50_000L))
        assertEquals("+₹2,000", MoneyUtil.formatPaise(200_000L, showSign = true))
    }

    @Test
    fun parsesRupeeInputsToPaise() {
        assertEquals(75_000L, MoneyUtil.parseRupeesToPaise("750"))
        assertEquals(75_050L, MoneyUtil.parseRupeesToPaise("750.50"))
        assertEquals(125_000_00L, MoneyUtil.parseRupeesToPaise("₹1,25,000"))
        assertEquals(null, MoneyUtil.parseRupeesToPaise(""))
        assertEquals(null, MoneyUtil.parseRupeesToPaise("-10"))
    }

    @Test
    fun halfDayAndFullDayWagesWorkWithoutOvertime() {
        assertEquals(80_000L, earnedPaiseFor(AttendanceStatus.PRESENT, 80_000L))
        assertEquals(40_000L, earnedPaiseFor(AttendanceStatus.HALF_DAY, 80_000L))
        assertEquals(0L, earnedPaiseFor(AttendanceStatus.ABSENT, 80_000L))
    }

    @Test
    fun siteFinancialsDoNotDoubleCountAdvances() {
        val fin = FinancialSummary(
            returnsInPaise = 50_000_00L,      // ₹50,000 received from client
            wagesEarnedPaise = 20_000_00L,    // ₹20,000 earned from attendance
            workerAdvancesPaise = 6_000_00L,  // ₹6,000 advance paid
            workerSettlementsPaise = 4_000_00L, // ₹4,000 settled
            otherExpensesPaise = 10_000_00L   // ₹10,000 rods/disks/transport
        )
        assertEquals(10_000_00L, fin.workerPaidPaise)         // ₹10,000 paid to workers
        assertEquals(10_000_00L, fin.workerPendingDuePaise)   // ₹10,000 still due
        assertEquals(30_000_00L, fin.totalCommittedSpentPaise)// ₹20k wages + ₹10k exp (NOT ₹40k!)
        assertEquals(20_000_00L, fin.actualCashOutPaise)      // ₹10k paid + ₹10k exp
        assertEquals(20_000_00L, fin.profitLossPaise)         // ₹50k - ₹30k = ₹20k profit
        assertEquals(30_000_00L, fin.cashInHandPaise)         // ₹50k - ₹20k = ₹30k cash on hand
    }

    @Test
    fun monthCalendarGridIsMultipleOfSeven() {
        val cells = DateUtil.buildMonthCalendarCells("2026-12")
        assertTrue(cells.size % 7 == 0)
        assertEquals(31, cells.count { it != null })
    }
}
