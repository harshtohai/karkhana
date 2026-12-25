package com.karkhana.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import android.util.Log
import androidx.core.content.FileProvider
import com.karkhana.app.data.db.*
import com.karkhana.app.data.repository.FinancialSummary
import com.karkhana.app.data.repository.WorkerLedgerSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates crisp WhatsApp-ready Worker Hisab Slips and Site Summary Reports
 * using Android's native PdfDocument and Bitmap Canvas — zero external library bloat!
 */
object ReportExporter {
    private const val TAG = "ReportExporter"
    private const val PAGE_W = 595 // A4 points
    private const val PAGE_H = 842
    private const val FOOTER_LINE_Y = PAGE_H - 42f
    private const val MAX_CONTENT_Y = FOOTER_LINE_Y - 14f

    private val slate900 = 0xFF0F172A.toInt()
    private val slate600 = 0xFF475569.toInt()
    private val borderGray = 0xFFCBD5E1.toInt()
    private val softBg = 0xFFF8F9FA.toInt()
    private val amber = 0xFFD97706.toInt()
    private val amberLight = 0xFFFEF3C7.toInt()
    private val green = 0xFF15803D.toInt()
    private val greenLight = 0xFFDCFCE7.toInt()
    private val red = 0xFFB91C1C.toInt()
    private val redLight = 0xFFFEE2E2.toInt()

    enum class Format { PDF, PNG }

    /**
     * Generates a filesystem-safe, collision-resistant filename slug that stays unique
     * even for non-ASCII / Devanagari names of identical length.
     */
    private fun safeSlug(name: String, id: Long): String {
        val ascii = name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(16)
        val hash = (name.hashCode() and 0xFFFFFF).toString(16).padStart(6, '0')
        val prefix = if (ascii.isNotEmpty()) "${ascii}_" else ""
        return "${prefix}${id}_$hash"
    }

    suspend fun exportWorkerSlip(
        context: Context,
        worker: WorkerEntity,
        siteName: String,
        yearMonth: String,
        currentRatePaise: Long,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>,
        summary: WorkerLedgerSummary,
        format: Format
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val slug = safeSlug(worker.name, worker.id)
        val drawBlock: (Canvas) -> Unit = { canvas ->
            drawWorkerSlipCanvas(context, canvas, worker, siteName, yearMonth, currentRatePaise, attendance, payments, summary)
        }
        if (format == Format.PDF) {
            val file = File(dir, "hisab_${slug}_$yearMonth.pdf")
            val doc = PdfDocument()
            try {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
                drawBlock(page.canvas)
                doc.finishPage(page)
                FileOutputStream(file).use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
            file
        } else {
            val file = File(dir, "hisab_${slug}_$yearMonth.png")
            renderPngSafely(file, drawBlock)
            file
        }
    }

    suspend fun exportSiteReport(
        context: Context,
        site: SiteEntity,
        fin: FinancialSummary,
        machines: List<MachineEntity>,
        consumables: List<Pair<ConsumableEntity, Double>>,
        recentPayments: List<PaymentEntity>,
        format: Format
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val slug = safeSlug(site.name, site.id)
        val drawBlock: (Canvas) -> Unit = { canvas ->
            drawSiteReportCanvas(canvas, site, fin, machines, consumables, recentPayments)
        }
        if (format == Format.PDF) {
            val file = File(dir, "site_${slug}_${DateUtil.todayIso()}.pdf")
            val doc = PdfDocument()
            try {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
                drawBlock(page.canvas)
                doc.finishPage(page)
                FileOutputStream(file).use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
            file
        } else {
            val file = File(dir, "site_${slug}_${DateUtil.todayIso()}.png")
            renderPngSafely(file, drawBlock)
            file
        }
    }

    private fun renderPngSafely(file: File, drawBlock: (Canvas) -> Unit) {
        val attempts = listOf(
            Triple(2f, Bitmap.Config.ARGB_8888, false),
            Triple(1.5f, Bitmap.Config.RGB_565, true),
            Triple(1f, Bitmap.Config.RGB_565, true)
        )
        var lastError: OutOfMemoryError? = null
        for ((scaleFactor, config, clearCacheFirst) in attempts) {
            if (clearCacheFirst) PhotoStore.clearCache()
            var bmp: Bitmap? = null
            try {
                bmp = Bitmap.createBitmap(
                    (PAGE_W * scaleFactor).toInt(),
                    (PAGE_H * scaleFactor).toInt(),
                    config
                )
                val canvas = Canvas(bmp).apply { scale(scaleFactor, scaleFactor) }
                drawBlock(canvas)
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                return
            } catch (oom: OutOfMemoryError) {
                lastError = oom
                file.delete()
            } finally {
                bmp?.recycle()
            }
        }
        throw lastError ?: OutOfMemoryError("Unable to allocate report bitmap")
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title)
            if (context !is android.app.Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No app available to share report", e)
            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to share report", e)
            false
        }
    }

    private fun paint(color: Int, size: Float = 12f, bold: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int, width: Float = 1f): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun fitText(text: String, p: TextPaint, maxWidth: Float): String {
        if (maxWidth <= 0f || text.isEmpty()) return ""
        return TextUtils.ellipsize(text, p, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private fun drawHeader(canvas: Canvas, title: String, subtitle: String) {
        canvas.drawColor(Color.WHITE)
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 76f, fillPaint(slate900))
        canvas.drawRect(0f, 72f, PAGE_W.toFloat(), 76f, fillPaint(amber))
        canvas.drawText("KARKHANA", 32f, 34f, paint(amber, 14f, true))
        canvas.drawText(title, 32f, 58f, paint(Color.WHITE, 20f, true))
        val subPaint = paint(0xFFCBD5E1.toInt(), 11f, false).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(fitText(subtitle, subPaint, 220f), PAGE_W - 32f, 56f, subPaint)
    }

    private fun drawWorkerSlipCanvas(
        context: Context,
        canvas: Canvas,
        worker: WorkerEntity,
        siteName: String,
        yearMonth: String,
        currentRatePaise: Long,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>,
        summary: WorkerLedgerSummary
    ) {
        drawHeader(canvas, "Worker Hisab Slip", DateUtil.formatMonthLabel(yearMonth))

        var y = 100f
        // Worker identity card
        canvas.drawRoundRect(RectF(32f, y, PAGE_W - 32f, y + 74f), 8f, 8f, fillPaint(softBg))
        canvas.drawRoundRect(RectF(32f, y, PAGE_W - 32f, y + 74f), 8f, 8f, strokePaint(borderGray))

        val avatarBmp = PhotoStore.loadBitmapSync(context, worker.photoPath, 128)
        var textX = 48f
        if (avatarBmp != null) {
            try {
                val dest = RectF(46f, y + 11f, 98f, y + 63f)
                canvas.drawBitmap(avatarBmp, null, dest, null)
            } finally {
                avatarBmp.recycle()
            }
            textX = 112f
        }
        val maxIdentityW = (PAGE_W - 46f) - textX
        val namePaint = paint(slate900, 17f, true)
        val metaPaint = paint(slate600, 11f)
        canvas.drawText(fitText(worker.name, namePaint, maxIdentityW), textX, y + 29f, namePaint)
        canvas.drawText(fitText("${worker.roleTag}  •  Site: $siteName", metaPaint, maxIdentityW), textX, y + 48f, metaPaint)
        val phoneInfo = if (worker.phone.isNotBlank()) "Ph: ${worker.phone}  •  " else ""
        canvas.drawText(
            fitText("${phoneInfo}Current Rate: ${MoneyUtil.formatPaise(currentRatePaise)}/day", metaPaint, maxIdentityW),
            textX, y + 64f, metaPaint
        )

        y += 94f
        // KPI boxes row
        val boxW = (PAGE_W - 64f - 24f) / 4f
        val kpis = listOf(
            Triple("Present / ½ / A", "${summary.presentDays} / ${summary.halfDays} / ${summary.absentDays}", slate900 to softBg),
            Triple("Wages Earned", MoneyUtil.formatPaise(summary.earnedPaise), slate900 to softBg),
            Triple("Advance + Paid", MoneyUtil.formatPaise(summary.totalPaidPaise), red to redLight),
            Triple("Balance Due", MoneyUtil.formatPaise(summary.balanceDuePaise), green to greenLight)
        )
        kpis.forEachIndexed { idx, (label, value, colors) ->
            val left = 32f + idx * (boxW + 8f)
            canvas.drawRoundRect(RectF(left, y, left + boxW, y + 54f), 6f, 6f, fillPaint(colors.second))
            canvas.drawRoundRect(RectF(left, y, left + boxW, y + 54f), 6f, 6f, strokePaint(borderGray, 0.8f))
            val lblPaint = paint(slate600, 9.5f, true)
            val valPaint = paint(colors.first, 13f, true)
            canvas.drawText(fitText(label, lblPaint, boxW - 14f), left + 8f, y + 18f, lblPaint)
            canvas.drawText(fitText(value, valPaint, boxW - 14f), left + 8f, y + 40f, valPaint)
        }

        y += 74f
        // Month Calendar Grid
        canvas.drawText("Attendance Calendar (${DateUtil.formatMonthLabel(yearMonth)})", 32f, y, paint(slate900, 12.5f, true))
        y += 12f
        val byDate = attendance.associateBy { it.date }
        val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val cellW = (PAGE_W - 64f) / 7f
        val cellH = 26f
        dayHeaders.forEachIndexed { i, d ->
            canvas.drawText(d, 32f + i * cellW + cellW / 2f, y + 12f, paint(slate600, 9.5f, true).apply { textAlign = Paint.Align.CENTER })
        }
        y += 18f
        val cells = DateUtil.buildMonthCalendarCells(yearMonth)
        cells.chunked(7).forEach { week ->
            week.forEachIndexed { col, day ->
                val left = 32f + col * cellW
                if (day != null) {
                    val iso = DateUtil.dayIso(yearMonth, day)
                    val entry = byDate[iso]
                    val (bg, fg, mark) = when (entry?.status) {
                        AttendanceStatus.PRESENT -> Triple(greenLight, green, "P")
                        AttendanceStatus.HALF_DAY -> Triple(amberLight, amber, "½")
                        AttendanceStatus.ABSENT -> Triple(redLight, red, "A")
                        else -> Triple(Color.WHITE, slate600, "-")
                    }
                    canvas.drawRect(RectF(left + 1f, y + 1f, left + cellW - 1f, y + cellH - 1f), fillPaint(bg))
                    canvas.drawRect(RectF(left + 1f, y + 1f, left + cellW - 1f, y + cellH - 1f), strokePaint(borderGray, 0.7f))
                    canvas.drawText("$day", left + 6f, y + 11f, paint(slate600, 8.5f))
                    canvas.drawText(mark, left + cellW - 10f, y + 20f, paint(fg, 10.5f, true).apply { textAlign = Paint.Align.RIGHT })
                }
            }
            y += cellH
        }

        y += 20f
        canvas.drawText("Advances & Payments (${payments.size})", 32f, y, paint(slate900, 12.5f, true))
        y += 12f
        canvas.drawRect(32f, y, PAGE_W - 32f, y + 22f, fillPaint(softBg))
        canvas.drawText("Date", 38f, y + 14f, paint(slate600, 9.5f, true))
        canvas.drawText("Type / Note", 104f, y + 14f, paint(slate600, 9.5f, true))
        canvas.drawText("Mode / Number", 296f, y + 14f, paint(slate600, 9.5f, true))
        canvas.drawText("Amount", PAGE_W - 38f, y + 14f, paint(slate600, 9.5f, true).apply { textAlign = Paint.Align.RIGHT })
        y += 22f

        val rowH = 21f
        val availableRows = ((MAX_CONTENT_Y - y) / rowH).toInt().coerceAtLeast(1)
        val hasOverflow = payments.size > availableRows
        val maxRows = if (hasOverflow) (availableRows - 1).coerceAtLeast(1) else payments.size
        val rowTextPaint = paint(slate900, 9.2f)
        val rowMutedPaint = paint(slate600, 8.8f)

        payments.take(maxRows).forEach { p ->
            canvas.drawLine(32f, y + rowH, PAGE_W - 32f, y + rowH, strokePaint(borderGray, 0.6f))
            canvas.drawText(DateUtil.formatShort(p.date), 38f, y + 14f, rowTextPaint)
            val (typeLabel, amtText, amtColor) = when (p.category) {
                PaymentCategory.WORKER_BONUS -> Triple("Bonus", "+${MoneyUtil.formatPaise(p.amountPaise)}", green)
                PaymentCategory.WORKER_DEDUCTION -> Triple("Deduction", "-${MoneyUtil.formatPaise(p.amountPaise)}", amber)
                PaymentCategory.WORKER_ADVANCE -> Triple("Advance", MoneyUtil.formatPaise(p.amountPaise), red)
                PaymentCategory.WAGE_SETTLEMENT -> Triple("Settlement", MoneyUtil.formatPaise(p.amountPaise), red)
                else -> Triple(p.category.replace('_', ' '), MoneyUtil.formatPaise(p.amountPaise), slate900)
            }
            val rawLabel = typeLabel + (if (p.refNote.isNotBlank()) " · ${p.refNote}" else "")
            canvas.drawText(fitText(rawLabel, rowTextPaint, 184f), 104f, y + 14f, rowTextPaint)
            val rawMode = "${p.mode}${if (p.partyNumber.isNotBlank()) " (${p.partyNumber})" else ""} · ${p.paidByTag}"
            canvas.drawText(fitText(rawMode, rowMutedPaint, 174f), 296f, y + 14f, rowMutedPaint)
            canvas.drawText(amtText, PAGE_W - 38f, y + 14f, paint(amtColor, 9.2f, true).apply {
                textAlign = Paint.Align.RIGHT
            })
            y += rowH
        }
        if (hasOverflow) {
            val remaining = payments.size - maxRows
            canvas.drawText("...and $remaining more payment(s) included in totals above.", 38f, y + 14f, paint(slate600, 9f, true))
        } else if (payments.isEmpty()) {
            canvas.drawText("No advances or payments recorded in this period.", 38f, y + 16f, paint(slate600, 10f))
        }

        // Footer uses summary.earnedPaise so it always matches the KPI box
        canvas.drawLine(32f, FOOTER_LINE_Y, PAGE_W - 32f, FOOTER_LINE_Y, strokePaint(borderGray))
        canvas.drawText(
            "Generated by Karkhana • ${DateUtil.formatDisplay(DateUtil.todayIso())} • Verified Earned: ${MoneyUtil.formatPaise(summary.earnedPaise)}",
            32f, PAGE_H - 24f, paint(slate600, 9.5f)
        )
    }

    private fun drawSiteReportCanvas(
        canvas: Canvas,
        site: SiteEntity,
        fin: FinancialSummary,
        machines: List<MachineEntity>,
        consumables: List<Pair<ConsumableEntity, Double>>,
        recentPayments: List<PaymentEntity>
    ) {
        drawHeader(canvas, "Site Hisab Report", DateUtil.formatDisplay(DateUtil.todayIso()))
        var y = 96f
        canvas.drawRoundRect(RectF(32f, y, PAGE_W - 32f, y + 56f), 8f, 8f, fillPaint(softBg))
        canvas.drawRoundRect(RectF(32f, y, PAGE_W - 32f, y + 56f), 8f, 8f, strokePaint(borderGray))
        val maxCardW = PAGE_W - 96f
        val titlePaint = paint(slate900, 16.5f, true)
        val subPaint = paint(slate600, 10.5f)
        canvas.drawText(fitText(site.name, titlePaint, maxCardW), 48f, y + 24f, titlePaint)
        val sub = listOf(site.workType, site.location, site.clientName).filter { it.isNotBlank() }.joinToString("  •  ")
        canvas.drawText(fitText(sub.ifBlank { "Status: ${site.status}" }, subPaint, maxCardW), 48f, y + 43f, subPaint)

        y += 72f
        val rows = mutableListOf(
            "1. Spent on Workers (Karigar)" to (MoneyUtil.formatPaise(fin.wagesEarnedPaise) to slate900),
            "    Paid to Workers / Still to Give" to ("${MoneyUtil.formatPaise(fin.workerPaidPaise)} / ${MoneyUtil.formatPaise(fin.workerPendingDuePaise)}" to slate600)
        )
        if (fin.workerBonusPaise > 0L || fin.workerDeductionPaise > 0L) {
            rows += "    Bonus / Deduction" to ("+${MoneyUtil.formatPaise(fin.workerBonusPaise)} / -${MoneyUtil.formatPaise(fin.workerDeductionPaise)}" to slate600)
        }
        val totalIdx = rows.size + 1
        rows += "2. Material, Machines & Other" to (MoneyUtil.formatPaise(fin.otherExpensesPaise) to slate900)
        rows += "= Total Site Cost (1 + 2)" to (MoneyUtil.formatPaise(fin.totalCommittedSpentPaise) to red)
        rows += "Payment Received (from Client)" to (MoneyUtil.formatPaise(fin.returnsInPaise) to green)
        rows += "Net Profit / Loss (Received - Cost)" to (MoneyUtil.formatPaise(fin.profitLossPaise, true) to if (fin.profitLossPaise >= 0) green else red)
        rows.forEachIndexed { idx, (label, valCol) ->
            if (idx % 2 == 0) canvas.drawRect(32f, y, PAGE_W - 32f, y + 24f, fillPaint(softBg))
            canvas.drawText(label, 44f, y + 16f, paint(slate900, 10.5f, idx == rows.lastIndex || idx == totalIdx))
            canvas.drawText(valCol.first, PAGE_W - 44f, y + 16f, paint(valCol.second, 11.5f, true).apply { textAlign = Paint.Align.RIGHT })
            y += 24f
        }

        val itemPaint = paint(slate900, 9.8f)
        val morePaint = paint(slate600, 9f, true)
        val listLineH = 15.5f

        y += 18f
        canvas.drawText("Machines on Site (${machines.size})", 32f, y, paint(slate900, 12f, true))
        y += 12f
        if (machines.isEmpty()) {
            canvas.drawText("No machines currently at this site.", 40f, y + 11f, paint(slate600, 9.8f))
            y += 18f
        } else {
            val maxMachines = if (machines.size > 6) 5 else machines.size
            machines.take(maxMachines).forEach { m ->
                val line = "• ${m.name} (${m.typeTag}) — ${m.state.replace('_', ' ')}"
                canvas.drawText(fitText(line, itemPaint, PAGE_W - 80f), 40f, y + 11f, itemPaint)
                y += listLineH
            }
            if (machines.size > maxMachines) {
                canvas.drawText("...and ${machines.size - maxMachines} more machine(s)", 48f, y + 10f, morePaint)
                y += 14f
            }
        }

        y += 14f
        canvas.drawText("Consumables Left (${consumables.size})", 32f, y, paint(slate900, 12f, true))
        y += 12f
        if (consumables.isEmpty()) {
            canvas.drawText("No consumables tracked.", 40f, y + 11f, paint(slate600, 9.8f))
            y += 18f
        } else {
            val maxCons = if (consumables.size > 6) 5 else consumables.size
            consumables.take(maxCons).forEach { (c, left) ->
                val line = "• ${c.name}: ${MoneyUtil.formatQty(left)} ${c.unit} left"
                canvas.drawText(fitText(line, itemPaint, PAGE_W - 80f), 40f, y + 11f, itemPaint)
                y += listLineH
            }
            if (consumables.size > maxCons) {
                canvas.drawText("...and ${consumables.size - maxCons} more item(s)", 48f, y + 10f, morePaint)
                y += 14f
            }
        }

        y += 14f
        canvas.drawText("Recent Payments & Expenses (${recentPayments.size})", 32f, y, paint(slate900, 12f, true))
        y += 12f
        if (recentPayments.isEmpty()) {
            canvas.drawText("No payments recorded yet.", 40f, y + 11f, paint(slate600, 9.8f))
        } else {
            val availRows = ((MAX_CONTENT_Y - y) / listLineH).toInt().coerceAtLeast(1)
            val hasMore = recentPayments.size > availRows
            val maxPay = if (hasMore) (availRows - 1).coerceAtLeast(1) else recentPayments.size
            val payPaint = paint(slate900, 9.2f)
            recentPayments.take(maxPay).forEach { p ->
                val signColor = if (p.direction == PaymentDirection.IN) green else red
                val desc = "${DateUtil.formatShort(p.date)}  •  ${p.category.replace('_', ' ')}  •  ${p.mode}" +
                    (if (p.partyNumber.isNotBlank()) " (${p.partyNumber})" else "")
                canvas.drawText(fitText(desc, payPaint, 390f), 40f, y + 11f, payPaint)
                canvas.drawText(
                    (if (p.direction == PaymentDirection.IN) "+" else "-") + MoneyUtil.formatPaise(p.amountPaise),
                    PAGE_W - 40f, y + 11f, paint(signColor, 9.2f, true).apply { textAlign = Paint.Align.RIGHT }
                )
                y += listLineH
            }
            if (hasMore) {
                canvas.drawText("...and ${recentPayments.size - maxPay} more transaction(s)", 48f, y + 10f, morePaint)
            }
        }

        canvas.drawLine(32f, FOOTER_LINE_Y, PAGE_W - 32f, FOOTER_LINE_Y, strokePaint(borderGray))
        canvas.drawText("Generated by Karkhana • Offline Contractor Ledger", 32f, PAGE_H - 24f, paint(slate600, 9.5f))
    }
}
