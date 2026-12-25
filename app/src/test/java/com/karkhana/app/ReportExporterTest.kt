package com.karkhana.app

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.data.db.*
import com.karkhana.app.data.repository.FinancialSummary
import com.karkhana.app.data.repository.WorkerLedgerSummary
import com.karkhana.app.util.ReportExporter
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportExporterTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.cacheDir, "exports").deleteRecursively()
    }

    @After
    fun tearDown() {
        File(context.cacheDir, "exports").deleteRecursively()
    }

    @Test
    fun exportsValidWorkerSlipPngWithOver15PaymentsAndLongNames() = runBlocking {
        val longName = "Rameshwar_Kumar_Sharma_Senior_Welder_Supervisor_".repeat(4)
        val worker = WorkerEntity(id = 1L, name = longName, phone = "9876543210", roleTag = "Senior Karigar & Welder Specialist")
        val attendance = (1..20).map { day ->
            AttendanceEntity(
                id = day.toLong(),
                workerId = 1L,
                siteId = 1L,
                date = "2026-12-%02d".format(day),
                status = when {
                    day % 5 == 0 -> AttendanceStatus.ABSENT
                    day % 3 == 0 -> AttendanceStatus.HALF_DAY
                    else -> AttendanceStatus.PRESENT
                },
                rateSnapshotPaise = 80_000L
            )
        }
        val payments = (1..20).map { i ->
            val cat = when (i % 4) {
                0 -> PaymentCategory.WORKER_BONUS
                1 -> PaymentCategory.WORKER_DEDUCTION
                2 -> PaymentCategory.WORKER_ADVANCE
                else -> PaymentCategory.WAGE_SETTLEMENT
            }
            PaymentEntity(
                id = i.toLong(),
                siteId = 1L,
                workerId = 1L,
                direction = PaymentCategory.directionFor(cat),
                category = cat,
                amountPaise = 50_000L * i,
                mode = PaymentMode.UPI,
                partyNumber = "9876543210@okaxis_very_long_upi",
                refNote = "Installment note number $i for testing overflow",
                date = "2026-12-%02d".format((i % 28) + 1)
            )
        }
        val summary = WorkerLedgerSummary(
            presentDays = 11, halfDays = 5, absentDays = 4,
            earnedPaise = 1_130_000L, advancesPaise = 500_000L, settlementsPaise = 200_000L,
            bonusPaise = 100_000L, deductionPaise = 50_000L
        )

        val png = ReportExporter.exportWorkerSlip(
            context, worker, "Very Long Site Name ".repeat(5), "2026-12", 80_000L,
            attendance, payments, summary, ReportExporter.Format.PNG
        )
        assertValidPng(png)
    }

    @Test
    fun exportsValidSiteReportPngWithOver15PaymentsAndEmptyLists() = runBlocking {
        val site = SiteEntity(id = 1L, name = "Industrial Shed Fabrication Site 2026", location = "Faridabad", clientName = "ABC Infra Pvt Ltd", workType = "Steel Truss")
        val fin = FinancialSummary(returnsInPaise = 5_000_000L, wagesEarnedPaise = 1_800_000L, workerAdvancesPaise = 600_000L, workerSettlementsPaise = 400_000L, otherExpensesPaise = 900_000L)

        val emptyPng = ReportExporter.exportSiteReport(context, site, fin, emptyList(), emptyList(), emptyList(), ReportExporter.Format.PNG)
        assertValidPng(emptyPng)

        val machines = (1..12).map { MachineEntity(id = it.toLong(), name = "Machine $it", typeTag = "Welding Machine", state = MachineState.WORKING, currentSiteId = 1L) }
        val consumables = (1..12).map { ConsumableEntity(id = it.toLong(), siteId = 1L, name = "Consumable Item $it", unit = "pkt") to (it * 2.5) }
        val payments = (1..18).map { i ->
            PaymentEntity(
                id = i.toLong(),
                siteId = 1L,
                direction = if (i % 4 == 0) PaymentDirection.IN else PaymentDirection.OUT,
                category = if (i % 4 == 0) PaymentCategory.CLIENT_RETURN else PaymentCategory.MATERIAL,
                amountPaise = 100_000L * i,
                mode = PaymentMode.CASH,
                partyNumber = "98100${"%05d".format(i)}",
                date = "2026-12-%02d".format((i % 28) + 1)
            )
        }

        val fullPng = ReportExporter.exportSiteReport(context, site, fin, machines, consumables, payments, ReportExporter.Format.PNG)
        assertValidPng(fullPng)
    }

    @Test
    fun exportsValidWorkerSlipAndSiteReportPdf() = runBlocking {
        val worker = WorkerEntity(id = 1L, name = "Ramesh Kumar", phone = "9876543210", roleTag = "Welder")
        val site = SiteEntity(id = 1L, name = "Metro Pillar 42", location = "Noida")
        val fin = FinancialSummary(returnsInPaise = 1_000_000L, wagesEarnedPaise = 400_000L)
        val summary = WorkerLedgerSummary(presentDays = 5, earnedPaise = 400_000L)

        // Note: Robolectric 4.14.1 does not implement native PdfDocument Skia backend unless supported;
        // verify failure mode clearly if unsupported, or %PDF- header if supported.
        val workerPdf = ReportExporter.exportWorkerSlip(
            context, worker, site.name, "2026-12", 80_000L,
            emptyList(), emptyList(), summary, ReportExporter.Format.PDF
        )
        assertValidPdf(workerPdf)

        val sitePdf = ReportExporter.exportSiteReport(
            context, site, fin, emptyList(), emptyList(), emptyList(), ReportExporter.Format.PDF
        )
        assertValidPdf(sitePdf)
    }

    @Test
    fun hindiWorkerNamesOfSameLengthShouldNotCollideOnExportFilename() = runBlocking {
        val w1 = WorkerEntity(id = 1L, name = "रामेश", roleTag = "कारीगर")
        val w2 = WorkerEntity(id = 2L, name = "सुरेश", roleTag = "वेल्डर")
        val summary = WorkerLedgerSummary(presentDays = 1, earnedPaise = 70_000L)

        val f1 = ReportExporter.exportWorkerSlip(context, w1, "गोदाम", "2026-12", 70_000L, emptyList(), emptyList(), summary, ReportExporter.Format.PNG)
        val f2 = ReportExporter.exportWorkerSlip(context, w2, "गोदाम", "2026-12", 70_000L, emptyList(), emptyList(), summary, ReportExporter.Format.PNG)

        assertValidPng(f1)
        assertValidPng(f2)
        assertNotEquals(
            "Hindi worker names sanitized to all underscores collide and overwrite each other (${f1.name} vs ${f2.name})!",
            f1.absolutePath,
            f2.absolutePath
        )
    }

    @Test
    fun hindiSiteNamesOfSameLengthShouldNotCollideOnExportFilename() = runBlocking {
        val s1 = SiteEntity(id = 1L, name = "गोदाम", location = "दिल्ली")
        val s2 = SiteEntity(id = 2L, name = "दुकान", location = "नोएडा")
        val fin = FinancialSummary()

        val f1 = ReportExporter.exportSiteReport(context, s1, fin, emptyList(), emptyList(), emptyList(), ReportExporter.Format.PNG)
        val f2 = ReportExporter.exportSiteReport(context, s2, fin, emptyList(), emptyList(), emptyList(), ReportExporter.Format.PNG)

        assertValidPng(f1)
        assertValidPng(f2)
        assertNotEquals(
            "Hindi site names sanitized to all underscores collide and overwrite each other (${f1.name} vs ${f2.name})!",
            f1.absolutePath,
            f2.absolutePath
        )
    }

    private fun assertValidPdf(file: File) {
        assertTrue("PDF should exist: $file", file.exists())
        assertTrue("PDF should be non-empty", file.length() > 100L)
        val header = file.inputStream().use { ins ->
            val buf = ByteArray(5)
            val read = ins.read(buf)
            if (read > 0) String(buf, 0, read, Charsets.US_ASCII) else ""
        }
        assertTrue("Expected %PDF- header, got '$header'", header.startsWith("%PDF-"))
    }

    private fun assertValidPng(file: File) {
        assertTrue("PNG should exist: $file", file.exists())
        assertTrue("PNG should be non-empty", file.length() > 100L)
        val header = file.inputStream().use { ins ->
            val buf = ByteArray(8)
            ins.read(buf)
            buf
        }
        val expected = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertTrue("Expected valid PNG signature", header.contentEquals(expected))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        assertEquals("Expected A4*2 width", 1190, bounds.outWidth)
        assertEquals("Expected A4*2 height", 1684, bounds.outHeight)
    }
}
