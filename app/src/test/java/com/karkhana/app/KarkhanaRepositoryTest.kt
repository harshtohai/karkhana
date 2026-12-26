package com.karkhana.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.data.db.*
import com.karkhana.app.data.repository.KarkhanaRepository
import com.karkhana.app.data.repository.earnedPaiseFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KarkhanaRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: KarkhanaDatabase
    private lateinit var repo: KarkhanaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        KarkhanaDatabase.closeAndReset()
        context.deleteDatabase(KarkhanaDatabase.DB_NAME)
        db = KarkhanaDatabase.get(context)
        repo = KarkhanaRepository(context, db)
    }

    @After
    fun tearDown() {
        KarkhanaDatabase.closeAndReset()
        context.deleteDatabase(KarkhanaDatabase.DB_NAME)
    }

    @Test
    fun godownIsSeededAndCannotBeDeleted() = runBlocking {
        val sites = repo.sitesFlow.first()
        assertEquals(1, sites.size)
        val godown = sites.single()
        assertTrue(godown.isGodown)
        assertEquals("Godown / Store", godown.name)

        // Attempting to delete Godown is a no-op
        repo.deleteSite(godown)
        assertEquals(1, repo.sitesFlow.first().size)
    }

    @Test
    fun saveSiteAndDeleteSiteMovesMachinesToGodown() = runBlocking {
        val godown = repo.ensureGodown()
        val siteId = repo.saveSite(SiteEntity(name = "Metro Pillar 42", location = "Noida"))
        val site = db.siteDao().getById(siteId)!!
        assertEquals("Metro Pillar 42", site.name)

        // Update site
        repo.saveSite(site.copy(location = "Greater Noida"))
        assertEquals("Greater Noida", db.siteDao().getById(siteId)!!.location)

        val machineId = repo.saveMachine(
            existing = null,
            name = "Welder A",
            typeTag = "Welding Machine",
            serialNo = "W-001",
            state = MachineState.WORKING,
            locationSiteId = siteId,
            photoPath = null,
            notes = ""
        )

        repo.deleteSite(db.siteDao().getById(siteId)!!)

        assertNull(db.siteDao().getById(siteId))
        val movedMachine = db.machineDao().getById(machineId)!!
        assertEquals(godown.id, movedMachine.currentSiteId)
    }

    @Test
    fun deletingSiteShouldNotSilentlyWipeHistoricalAttendanceAndPayments() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Old Factory Shed", location = "Okhla"))
        val workerId = repo.saveWorker(
            existing = null,
            name = "Ramesh",
            phone = "9876543210",
            roleTag = "Welder",
            photoPath = null,
            currentSiteId = siteId,
            dailyWagePaise = 80_000L,
            wageEffectiveFrom = "2026-11-01"
        )
        repo.setAttendance(workerId, siteId, "2026-11-05", AttendanceStatus.PRESENT)
        repo.savePayment(
            PaymentEntity(
                siteId = siteId,
                workerId = workerId,
                direction = PaymentDirection.OUT,
                category = PaymentCategory.WORKER_ADVANCE,
                amountPaise = 20_000L,
                date = "2026-11-05"
            )
        )
        repo.savePayment(
            PaymentEntity(
                siteId = siteId,
                workerId = null,
                direction = PaymentDirection.IN,
                category = PaymentCategory.CLIENT_RETURN,
                amountPaise = 500_000L,
                date = "2026-11-06"
            )
        )
        val site = db.siteDao().getById(siteId)!!
        val deleted = repo.deleteSite(site)
        assertFalse("deleteSite must return false when attendance/payments exist", deleted)
        assertNotNull("Site with historical records must not be deleted", db.siteDao().getById(siteId))

        val remainingAtt = repo.attendanceFlow.first()
        val remainingPay = repo.paymentsFlow.first()
        assertEquals(
            "P0 DATA LOSS: Deleting a site silently CASCADE-deleted attendance records!",
            1,
            remainingAtt.size
        )
        assertEquals(
            "P0 DATA LOSS: Deleting a site silently CASCADE-deleted payment records!",
            2,
            remainingPay.size
        )
    }

    @Test
    fun workerWageRateEffectiveDateHistoryAcrossPastAndFuture() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Site A"))
        val workerId = repo.saveWorker(
            existing = null,
            name = "Suresh",
            phone = "",
            roleTag = "Fitter",
            photoPath = null,
            currentSiteId = siteId,
            dailyWagePaise = 60_000L,
            wageEffectiveFrom = "2026-10-01"
        )

        repo.setAttendance(workerId, siteId, "2026-10-10", AttendanceStatus.PRESENT)
        repo.setAttendance(workerId, siteId, "2026-11-10", AttendanceStatus.PRESENT)

        assertEquals(60_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-10-10")!!.rateSnapshotPaise)
        assertEquals(60_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-11-10")!!.rateSnapshotPaise)

        // Raise effective 2026-11-01 -> Oct stays 600, Nov updates to 800
        repo.addWageRate(workerId, 80_000L, "2026-11-01")
        assertEquals(60_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-10-10")!!.rateSnapshotPaise)
        assertEquals(80_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-11-10")!!.rateSnapshotPaise)

        // Future rate effective 2026-12-01 -> Nov stays 800, Dec gets 900
        repo.addWageRate(workerId, 90_000L, "2026-12-01")
        assertEquals(80_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-11-10")!!.rateSnapshotPaise)
        repo.setAttendance(workerId, siteId, "2026-12-05", AttendanceStatus.PRESENT)
        assertEquals(90_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-12-05")!!.rateSnapshotPaise)

        // Backdated rate effective 2026-10-05 -> Oct 10 becomes 700, Nov 10 stays 800
        repo.addWageRate(workerId, 70_000L, "2026-10-05")
        assertEquals(70_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-10-10")!!.rateSnapshotPaise)
        assertEquals(80_000L, db.attendanceDao().getForWorkerDate(workerId, "2026-11-10")!!.rateSnapshotPaise)
    }

    @Test
    fun attendanceBeforeFirstWageRateUsesFutureLatestRateBug() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Site A"))
        val workerId = repo.saveWorker(
            existing = null,
            name = "Mahesh",
            phone = "",
            roleTag = "Helper",
            photoPath = null,
            currentSiteId = siteId,
            dailyWagePaise = 60_000L,
            wageEffectiveFrom = "2026-10-01"
        )
        repo.addWageRate(workerId, 95_000L, "2026-12-01")

        // Marking attendance BEFORE any wage rate was effective (2026-09-15)
        repo.setAttendance(workerId, siteId, "2026-09-15", AttendanceStatus.PRESENT)
        val snap = db.attendanceDao().getForWorkerDate(workerId, "2026-09-15")!!.rateSnapshotPaise
        assertEquals(
            "Attendance before earliest wage rate fell back to the latest FUTURE rate (₹950) instead of ₹600 or ₹0!",
            60_000L,
            snap
        )
    }

    @Test
    fun oddPaiseHalfDayRoundsHalfUpAndPairsExactlyInTotals() {
        // Single-day HALF_DAY rounds half-up (75001 -> 37501)
        assertEquals(37_501L, earnedPaiseFor(AttendanceStatus.HALF_DAY, 75_001L))
        assertEquals(40_000L, earnedPaiseFor(AttendanceStatus.HALF_DAY, 80_000L))

        // Two HALF_DAYs at the same odd rate accumulate exactly to 1 full day (75001) in ledger & P&L
        val twoHalves = listOf(
            AttendanceEntity(id = 1, workerId = 1, siteId = 1, date = "2026-12-01", status = AttendanceStatus.HALF_DAY, rateSnapshotPaise = 75_001L),
            AttendanceEntity(id = 2, workerId = 1, siteId = 1, date = "2026-12-02", status = AttendanceStatus.HALF_DAY, rateSnapshotPaise = 75_001L)
        )
        val ledger = repo.computeWorkerLedger(workerId = 1, attendance = twoHalves, payments = emptyList())
        val fin = repo.computeSiteFinancials(siteId = 1, attendance = twoHalves, payments = emptyList())
        assertEquals(75_001L, ledger.earnedPaise)
        assertEquals(75_001L, fin.wagesEarnedPaise)
    }

    @Test
    fun markAllPresentIsIdempotentAndSkipsAlreadyMarkedAbsentAndHalfDay() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Site P"))
        val w1 = repo.saveWorker(null, "W1", "", "Helper", null, siteId, 50_000L, "2026-12-01")
        val w2 = repo.saveWorker(null, "W2", "", "Helper", null, siteId, 60_000L, "2026-12-01")
        val w3 = repo.saveWorker(null, "W3", "", "Helper", null, siteId, 70_000L, "2026-12-01")

        repo.setAttendance(w2, siteId, "2026-12-10", AttendanceStatus.ABSENT)
        repo.setAttendance(w3, siteId, "2026-12-10", AttendanceStatus.HALF_DAY)

        val workers = repo.workersFlow.first()
        repo.markAllPresent(workers, siteId, "2026-12-10")
        assertEquals(AttendanceStatus.PRESENT, db.attendanceDao().getForWorkerDate(w1, "2026-12-10")!!.status)
        assertEquals(50_000L, db.attendanceDao().getForWorkerDate(w1, "2026-12-10")!!.rateSnapshotPaise)
        assertEquals(AttendanceStatus.ABSENT, db.attendanceDao().getForWorkerDate(w2, "2026-12-10")!!.status)
        assertEquals(AttendanceStatus.HALF_DAY, db.attendanceDao().getForWorkerDate(w3, "2026-12-10")!!.status)

        // Calling again does not overwrite anything or duplicate rows
        val firstUpdatedAt = db.attendanceDao().getForWorkerDate(w1, "2026-12-10")!!.updatedAt
        repo.markAllPresent(workers, siteId, "2026-12-10")
        assertEquals(3, repo.attendanceFlow.first().size)
        assertEquals(firstUpdatedAt, db.attendanceDao().getForWorkerDate(w1, "2026-12-10")!!.updatedAt)
        assertEquals(AttendanceStatus.ABSENT, db.attendanceDao().getForWorkerDate(w2, "2026-12-10")!!.status)
    }

    @Test
    fun markAllPresentOnSiteUpgradesSameSiteAndSkipsOtherSite() = runBlocking {
        val siteA = repo.saveSite(SiteEntity(name = "Site A"))
        val siteB = repo.saveSite(SiteEntity(name = "Site B"))
        val wUnmarked = repo.saveWorker(null, "W1", "", "Helper", null, siteA, 50_000L, "2026-12-01")
        val wAbsent = repo.saveWorker(null, "W2", "", "Helper", null, siteA, 60_000L, "2026-12-01")
        val wHalf = repo.saveWorker(null, "W3", "", "Helper", null, siteA, 70_000L, "2026-12-01")
        val wOtherSite = repo.saveWorker(null, "W4", "", "Helper", null, siteA, 80_000L, "2026-12-01")

        repo.setAttendance(wAbsent, siteA, "2026-12-10", AttendanceStatus.ABSENT)
        repo.setAttendance(wHalf, siteA, "2026-12-10", AttendanceStatus.HALF_DAY)
        repo.setAttendance(wOtherSite, siteB, "2026-12-10", AttendanceStatus.PRESENT)

        val workers = repo.workersFlow.first()
        val changed = repo.markAllPresentOnSite(workers, siteA, "2026-12-10")
        assertEquals(3, changed.size)
        assertEquals(AttendanceStatus.PRESENT, db.attendanceDao().getForWorkerDate(wUnmarked, "2026-12-10")!!.status)
        assertEquals(AttendanceStatus.PRESENT, db.attendanceDao().getForWorkerDate(wAbsent, "2026-12-10")!!.status)
        assertEquals(AttendanceStatus.PRESENT, db.attendanceDao().getForWorkerDate(wHalf, "2026-12-10")!!.status)
        assertEquals(siteB, db.attendanceDao().getForWorkerDate(wOtherSite, "2026-12-10")!!.siteId)

        // Exact undo restores each worker's previous row (null, ABSENT, HALF_DAY)
        changed.forEach { (wid, prev) -> repo.restoreAttendance(prev, wid, "2026-12-10") }
        assertNull(db.attendanceDao().getForWorkerDate(wUnmarked, "2026-12-10"))
        assertEquals(AttendanceStatus.ABSENT, db.attendanceDao().getForWorkerDate(wAbsent, "2026-12-10")!!.status)
        assertEquals(AttendanceStatus.HALF_DAY, db.attendanceDao().getForWorkerDate(wHalf, "2026-12-10")!!.status)
    }

    @Test
    fun restoreAttendanceRevertsNewAndPreviousEntries() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Site R"))
        val w = repo.saveWorker(null, "W", "", "Helper", null, siteId, 50_000L, "2026-12-01")

        val prevNull = repo.setAttendance(w, siteId, "2026-12-02", AttendanceStatus.PRESENT)
        assertNull(prevNull)
        assertNotNull(db.attendanceDao().getForWorkerDate(w, "2026-12-02"))
        repo.restoreAttendance(prevNull, w, "2026-12-02")
        assertNull(db.attendanceDao().getForWorkerDate(w, "2026-12-02"))

        repo.setAttendance(w, siteId, "2026-12-02", AttendanceStatus.HALF_DAY)
        val prevHalf = repo.setAttendance(w, siteId, "2026-12-02", AttendanceStatus.ABSENT)
        repo.restoreAttendance(prevHalf, w, "2026-12-02")
        assertEquals(AttendanceStatus.HALF_DAY, db.attendanceDao().getForWorkerDate(w, "2026-12-02")!!.status)
    }

    @Test
    fun machineMoveUpdatesLocationAndKeepsImmutableTransferHistory() = runBlocking {
        val godown = repo.ensureGodown()
        val siteA = repo.saveSite(SiteEntity(name = "Site A"))
        val siteB = repo.saveSite(SiteEntity(name = "Site B"))

        val mId = repo.saveMachine(null, "Grinder 1", "Angle Grinder", "G-99", MachineState.WORKING, godown.id, null, "New")
        var m = db.machineDao().getById(mId)!!
        repo.moveMachine(m, siteA, MachineState.WORKING, "Sent to A", null)
        m = db.machineDao().getById(mId)!!
        repo.moveMachine(m, siteB, MachineState.NEEDS_MAINTENANCE, "Sparking brush", null)

        val finalMachine = db.machineDao().getById(mId)!!
        assertEquals(siteB, finalMachine.currentSiteId)
        assertEquals(MachineState.NEEDS_MAINTENANCE, finalMachine.state)

        val history = repo.machineTransfersFlow.first().sortedBy { it.id }
        assertEquals(3, history.size)
        assertNull(history[0].fromSiteId)
        assertEquals(godown.id, history[0].toSiteId)
        assertEquals(godown.id, history[1].fromSiteId)
        assertEquals(siteA, history[1].toSiteId)
        assertEquals(siteA, history[2].fromSiteId)
        assertEquals(siteB, history[2].toSiteId)
        assertEquals("Sparking brush", history[2].note)
    }

    @Test
    fun moveMachineToSameSiteShouldNotInsertBogusTransfer() = runBlocking {
        val siteA = repo.saveSite(SiteEntity(name = "Site A"))
        val mId = repo.saveMachine(null, "Drill", "Drill Machine", "", MachineState.WORKING, siteA, null, "")
        val m = db.machineDao().getById(mId)!!
        repo.moveMachine(m, siteA, MachineState.WORKING, "No-op move", null)
        val history = repo.machineTransfersFlow.first()
        assertEquals("Moving a machine to the same site should not record a fake transfer", 1, history.size)
    }

    @Test
    fun consumableAddedCreatesLinkedPaymentAndUsedDoesNotAndDeletePaymentNullsLink() = runBlocking {
        val siteId = repo.saveSite(SiteEntity(name = "Site C"))
        val consId = repo.saveConsumable(siteId, "Welding Rods", "pkt")
        val cons = repo.consumablesFlow.first().single { it.id == consId }

        repo.logConsumableMovement(
            consumable = cons,
            direction = ConsumableDirection.ADDED,
            qty = 10.0,
            note = "Bought from Sharma Traders",
            autoLogExpenseCostPaise = 450_000L,
            expenseMode = PaymentMode.UPI,
            expensePartyName = "Sharma Traders",
            expensePartyNumber = "sharma@upi",
            expensePaidBy = "Self",
            expenseDate = "2026-12-10"
        )
        repo.logConsumableMovement(
            consumable = cons,
            direction = ConsumableDirection.USED,
            qty = 3.5,
            note = "Gate welding",
            autoLogExpenseCostPaise = 999_999L // Must NOT create payment for USED
        )

        val payments = repo.paymentsFlow.first()
        assertEquals(1, payments.size)
        val linkedPay = payments.single()
        assertEquals(PaymentDirection.OUT, linkedPay.direction)
        assertEquals(PaymentCategory.MATERIAL, linkedPay.category)
        assertEquals(450_000L, linkedPay.amountPaise)
        assertEquals("UPI", linkedPay.mode)

        val logs = repo.consumableLogsFlow.first()
        assertEquals(2, logs.size)
        val addedLog = logs.single { it.direction == ConsumableDirection.ADDED }
        val usedLog = logs.single { it.direction == ConsumableDirection.USED }
        assertEquals(linkedPay.id, addedLog.linkedPaymentId)
        assertNull(usedLog.linkedPaymentId)

        val remainingQty = logs.sumOf { if (it.direction == ConsumableDirection.ADDED) it.qty else -it.qty }
        assertEquals(6.5, remainingQty, 0.001)

        // Delete linked payment -> FK ON DELETE SET NULL clears linkedPaymentId while keeping stock log
        repo.deletePayment(linkedPay)
        assertTrue(repo.paymentsFlow.first().isEmpty())
        val afterDeleteLog = repo.consumableLogsFlow.first().single { it.id == addedLog.id }
        assertNull(afterDeleteLog.linkedPaymentId)
    }

    @Test
    fun sitePandLWithWorkerMovedMidMonthBetweenSiteAAndSiteB() = runBlocking {
        val siteA = repo.saveSite(SiteEntity(name = "Site A"))
        val siteB = repo.saveSite(SiteEntity(name = "Site B"))
        val w = repo.saveWorker(null, "Kiran", "", "Karigar", null, siteA, 80_000L, "2026-12-01")

        // Days 1..5 at Site A (5 * ₹800 = ₹4,000)
        for (d in 1..5) {
            repo.setAttendance(w, siteA, "2026-12-%02d".format(d), AttendanceStatus.PRESENT)
        }
        // Move worker to Site B mid-month
        repo.saveWorker(db.workerDao().getById(w), "Kiran", "", "Karigar", null, siteB, 80_000L, "2026-12-01")
        // Days 6..10 at Site B: 4 full + 1 half = 4.5 * ₹800 = ₹3,600
        for (d in 6..9) {
            repo.setAttendance(w, siteB, "2026-12-%02d".format(d), AttendanceStatus.PRESENT)
        }
        repo.setAttendance(w, siteB, "2026-12-10", AttendanceStatus.HALF_DAY)

        repo.savePayment(PaymentEntity(siteId = siteA, direction = PaymentDirection.IN, category = PaymentCategory.CLIENT_RETURN, amountPaise = 1_000_000L, date = "2026-12-01"))
        repo.savePayment(PaymentEntity(siteId = siteA, workerId = w, direction = PaymentDirection.OUT, category = PaymentCategory.WORKER_ADVANCE, amountPaise = 150_000L, date = "2026-12-03"))
        repo.savePayment(PaymentEntity(siteId = siteA, direction = PaymentDirection.OUT, category = PaymentCategory.TRANSPORT, amountPaise = 100_000L, date = "2026-12-04"))

        repo.savePayment(PaymentEntity(siteId = siteB, direction = PaymentDirection.IN, category = PaymentCategory.CLIENT_RETURN, amountPaise = 800_000L, date = "2026-12-06"))
        repo.savePayment(PaymentEntity(siteId = siteB, workerId = w, direction = PaymentDirection.OUT, category = PaymentCategory.WAGE_SETTLEMENT, amountPaise = 250_000L, date = "2026-12-10"))

        val att = repo.attendanceFlow.first()
        val pay = repo.paymentsFlow.first()

        val finA = repo.computeSiteFinancials(siteA, att, pay)
        assertEquals(400_000L, finA.wagesEarnedPaise)
        assertEquals(150_000L, finA.workerAdvancesPaise)
        assertEquals(100_000L, finA.otherExpensesPaise)
        assertEquals(500_000L, finA.totalCommittedSpentPaise) // ₹4k + ₹1k (no double count!)
        assertEquals(500_000L, finA.profitLossPaise)           // ₹10k - ₹5k
        assertEquals(750_000L, finA.cashInHandPaise)           // ₹10k - (₹1.5k + ₹1k)

        val finB = repo.computeSiteFinancials(siteB, att, pay)
        assertEquals(360_000L, finB.wagesEarnedPaise)
        assertEquals(250_000L, finB.workerSettlementsPaise)
        assertEquals(440_000L, finB.profitLossPaise)           // ₹8k - ₹3.6k

        val finAll = repo.computeSiteFinancials(null, att, pay)
        assertEquals(finA.profitLossPaise + finB.profitLossPaise, finAll.profitLossPaise)
        assertEquals(finA.wagesEarnedPaise + finB.wagesEarnedPaise, finAll.wagesEarnedPaise)

        val ledger = repo.computeWorkerLedger(w, att, pay, "2026-12")
        assertEquals(9, ledger.presentDays)
        assertEquals(1, ledger.halfDays)
        assertEquals(760_000L, ledger.earnedPaise)
        assertEquals(400_000L, ledger.totalPaidPaise)
        assertEquals(360_000L, ledger.balanceDuePaise)
        assertFalse(ledger.balanceDuePaise < 0L)
    }

    @Test
    fun rejectsFutureAttendanceDatesInSetAndBulk() = runBlocking {
        val site = repo.saveSite(SiteEntity(name = "Site Future"))
        val w = repo.saveWorker(null, "Kiran", "", "Helper", null, site, 60_000L, "2026-12-01")
        val workerEntity = db.workerDao().getById(w)!!
        val tomorrow = com.karkhana.app.util.DateUtil.shiftDateIso(com.karkhana.app.util.DateUtil.todayIso(), 1)

        var threwSingle = false
        try {
            repo.setAttendance(w, site, tomorrow, AttendanceStatus.PRESENT)
        } catch (_: IllegalArgumentException) {
            threwSingle = true
        }
        assertTrue("setAttendance must reject future date $tomorrow", threwSingle)

        var threwBulk = false
        try {
            repo.markAllPresent(listOf(workerEntity), site, tomorrow)
        } catch (_: IllegalArgumentException) {
            threwBulk = true
        }
        assertTrue("markAllPresent must reject future date $tomorrow", threwBulk)
        assertTrue(repo.attendanceFlow.first().isEmpty())
    }

    @Test
    fun assignWorkerToSiteUpdatesCurrentSiteAndKeepsOldAttendance() = runBlocking {
        val siteA = repo.saveSite(SiteEntity(name = "Site Alpha"))
        val siteB = repo.saveSite(SiteEntity(name = "Site Beta"))
        val wId = repo.saveWorker(null, "Mahesh", "9000011111", "Welder", null, siteA, 80_000L, "2026-12-01")
        repo.setAttendance(wId, siteA, "2026-12-10", AttendanceStatus.PRESENT)

        val worker = db.workerDao().getById(wId)!!
        repo.assignWorkerToSite(worker, siteB)

        val updated = db.workerDao().getById(wId)!!
        assertEquals(siteB, updated.currentSiteId)
        val att = repo.attendanceFlow.first()
        assertEquals(1, att.size)
        assertEquals(siteA, att.first().siteId)
    }

    @Test
    fun siteWorkPhotosCrudAndCascadeOnSiteDelete() = runBlocking {
        val site = repo.saveSite(SiteEntity(name = "Gallery Site"))
        val p1 = repo.addSitePhoto(site, "work_1.jpg", "Truss welding")
        val p2 = repo.addSitePhoto(site, "work_2.jpg", "Roof sheet done")
        assertTrue(p1 > 0L && p2 > 0L)

        val photos = repo.sitePhotosFlow.first()
        assertEquals(2, photos.size)
        assertEquals(listOf("Roof sheet done", "Truss welding"), photos.map { it.caption }.sorted())

        val first = photos.first { it.id == p1 }
        repo.deleteSitePhoto(first)
        assertEquals(1, repo.sitePhotosFlow.first().size)

        // Deleting an empty site cascades its remaining gallery photos cleanly
        val siteEntity = db.siteDao().getById(site)!!
        assertTrue(repo.deleteSite(siteEntity))
        assertTrue(repo.sitePhotosFlow.first().isEmpty())
    }

    @Test
    fun editingUnassignedWorkerKeepsNullSite() = runBlocking {
        val site = repo.saveSite(SiteEntity(name = "Active Site"))
        val wId = repo.saveWorker(null, "Bench Worker", "9000022222", "Helper", null, null, 50_000L, "2026-12-01")
        val w = db.workerDao().getById(wId)!!
        assertNull(w.currentSiteId)

        // Edit phone while passing currentSiteId = null
        repo.saveWorker(w, "Bench Worker", "9999988888", "Helper", null, null, 50_000L, "2026-12-01")
        val after = db.workerDao().getById(wId)!!
        assertNull(after.currentSiteId)
        assertEquals("9999988888", after.phone)
        assertEquals(0, repo.workersFlow.first().count { it.currentSiteId == site })
    }

    @Test
    fun sameNameWorkersPersistIndependentlyAcrossAttendanceWagesAndPayments() = runBlocking {
        val site = repo.saveSite(SiteEntity(name = "Bridge Site"))
        val raju1Id = repo.saveWorker(null, "Raju", "9876543210", "Welder", null, site, 80_000L, "2026-12-01")
        val raju2Id = repo.saveWorker(null, "Raju", "", "Helper", null, site, 50_000L, "2026-12-01")

        assertTrue(raju1Id > 0L && raju2Id > 0L && raju1Id != raju2Id)

        // Attendance and wage snapshot must stay completely isolated per workerId
        repo.setAttendance(raju1Id, site, "2026-12-20", AttendanceStatus.PRESENT)
        repo.setAttendance(raju2Id, site, "2026-12-20", AttendanceStatus.HALF_DAY)

        // Advance given to Raju #1 must NOT affect Raju #2's ledger
        repo.savePayment(
            PaymentEntity(
                siteId = site,
                workerId = raju1Id,
                direction = PaymentDirection.OUT,
                category = PaymentCategory.WORKER_ADVANCE,
                amountPaise = 30_000L,
                date = "2026-12-20",
                mode = PaymentMode.CASH,
                partyName = "Raju",
                partyNumber = "9876543210"
            )
        )

        val att = repo.attendanceFlow.first()
        val payments = repo.paymentsFlow.first()
        val ledger1 = repo.computeWorkerLedger(raju1Id, att, payments, null)
        val ledger2 = repo.computeWorkerLedger(raju2Id, att, payments, null)

        assertEquals(80_000L, ledger1.earnedPaise)
        assertEquals(30_000L, ledger1.totalPaidPaise)
        assertEquals(50_000L, ledger1.balanceDuePaise)

        assertEquals(25_000L, ledger2.earnedPaise)
        assertEquals(0L, ledger2.totalPaidPaise)
        assertEquals(25_000L, ledger2.balanceDuePaise)
    }

    @Test
    fun sameNameTempWorkerMarksTodayPresentAndCoexistsWithRegularWorker() = runBlocking {
        val site = repo.saveSite(SiteEntity(name = "Shed Site"))
        val regularId = repo.saveWorker(null, "Sunil", "9000012345", "Karigar", null, site, 75_000L, "2026-12-01")
        val tempId = repo.addQuickTempWorkerRecord(
            siteId = site,
            name = "Sunil",
            dailyWagePaise = 50_000L,
            paidCashToday = true,
            paidByTag = "Self",
            payoutNote = "Badli cash"
        )

        assertTrue(tempId > 0L && tempId != regularId)
        val workersOnSite = repo.workersFlow.first().filter { it.currentSiteId == site }
        assertEquals(2, workersOnSite.size)

        val att = repo.attendanceFlow.first()
        assertTrue(att.any { it.workerId == tempId && it.siteId == site && it.status == AttendanceStatus.PRESENT })
        assertTrue(att.none { it.workerId == regularId })

        val payments = repo.paymentsFlow.first()
        assertEquals(1, payments.size)
        assertEquals(tempId, payments.first().workerId)
        assertEquals(50_000L, payments.first().amountPaise)
        assertEquals(PaymentCategory.WAGE_SETTLEMENT, payments.first().category)
    }
}
