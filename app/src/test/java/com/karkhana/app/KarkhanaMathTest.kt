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

    @Test
    fun duplicateWorkerHelpersMatchSuggestAndDisambiguate() {
        val w1 = WorkerEntity(id = 1L, name = "Raju", phone = "+91 98765-43210", roleTag = "Helper")
        val w2 = WorkerEntity(id = 2L, name = " raju ", phone = "", roleTag = "Welder")
        val w3 = WorkerEntity(id = 3L, name = "Raju #3", phone = "123", roleTag = "Karigar")
        val w4 = WorkerEntity(id = 4L, name = "Sunil", phone = "9998887776", roleTag = "Helper")
        val w5 = WorkerEntity(id = 5L, name = "Raju #3", phone = "12", roleTag = "Helper")
        val ui = com.karkhana.app.ui.state.KarkhanaUiState(workers = listOf(w1, w2, w3, w4, w5))

        // Case-insensitive + whitespace-trimmed matching
        assertEquals(listOf(1L, 2L), ui.findWorkersByName("RAJU").map { it.id })
        assertEquals(listOf(2L), ui.findWorkersByName("Raju", excludeId = 1L).map { it.id })
        assertTrue(ui.findWorkersByName("   ").isEmpty())
        assertTrue(ui.findWorkersByName("Mohan").isEmpty())

        // Gap filling & unique suggestion
        assertEquals("Raju #2", ui.suggestUniqueWorkerName("Raju"))
        assertEquals("Mohan #2", ui.suggestUniqueWorkerName("Mohan"))
        assertEquals("", ui.suggestUniqueWorkerName(" "))

        // Disambiguator uses last 4 digits (ignoring formatting), falls back to #id if <4 digits, null if unique
        assertEquals("••3210", ui.workerDisambiguator(w1))
        assertEquals("#2", ui.workerDisambiguator(w2))
        assertEquals("#3", ui.workerDisambiguator(w3))
        assertEquals("#5", ui.workerDisambiguator(w5))
        assertEquals(null, ui.workerDisambiguator(w4))

        // Chip label trims name cleanly before appending disambiguator
        assertEquals("Raju (••3210)", ui.workerChipLabel(w1))
        assertEquals("raju (#2)", ui.workerChipLabel(w2))
        assertEquals("Sunil", ui.workerChipLabel(w4))
    }

    @Test
    fun tempWorkerIdsPartitionRegularAndTempWorkers() {
        val w1 = WorkerEntity(id = 1L, name = "Asha", phone = "", roleTag = "Karigar")
        val w2 = WorkerEntity(id = 2L, name = "Ravi", phone = "", roleTag = "Helper")
        val ui = com.karkhana.app.ui.state.KarkhanaUiState(
            workers = listOf(w1, w2),
            tempWorkerIds = setOf(2L)
        )
        assertTrue(!ui.isTempWorker(1L))
        assertTrue(ui.isTempWorker(2L))
        assertEquals(listOf(1L), ui.workers.filterNot { ui.isTempWorker(it.id) }.map { it.id })
        assertEquals(listOf(2L), ui.workers.filter { ui.isTempWorker(it.id) }.map { it.id })
    }
}
