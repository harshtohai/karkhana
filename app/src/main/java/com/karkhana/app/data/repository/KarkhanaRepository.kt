package com.karkhana.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.karkhana.app.data.db.*
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.PhotoStore

data class FinancialSummary(
    val returnsInPaise: Long = 0L,
    val wagesEarnedPaise: Long = 0L,
    val workerAdvancesPaise: Long = 0L,
    val workerSettlementsPaise: Long = 0L,
    val otherExpensesPaise: Long = 0L,
    val workerBonusPaise: Long = 0L,
    val workerDeductionPaise: Long = 0L
) {
    val workerPaidPaise: Long get() = workerAdvancesPaise + workerSettlementsPaise
    val workerPendingDuePaise: Long get() = wagesEarnedPaise - workerPaidPaise
    val totalCommittedSpentPaise: Long get() = wagesEarnedPaise + otherExpensesPaise
    val actualCashOutPaise: Long get() = workerPaidPaise + otherExpensesPaise
    val profitLossPaise: Long get() = returnsInPaise - totalCommittedSpentPaise
    val cashInHandPaise: Long get() = returnsInPaise - actualCashOutPaise
}

data class WorkerLedgerSummary(
    val presentDays: Int = 0,
    val halfDays: Int = 0,
    val absentDays: Int = 0,
    val earnedPaise: Long = 0L,
    val advancesPaise: Long = 0L,
    val settlementsPaise: Long = 0L,
    val bonusPaise: Long = 0L,
    val deductionPaise: Long = 0L
) {
    val totalPaidPaise: Long get() = advancesPaise + settlementsPaise
    val balanceDuePaise: Long get() = earnedPaise - totalPaidPaise
    val effectiveDays: Double get() = presentDays + (halfDays * 0.5)
}

fun earnedPaiseFor(status: String, ratePaise: Long): Long = when (status) {
    AttendanceStatus.PRESENT -> ratePaise
    AttendanceStatus.HALF_DAY -> if (ratePaise >= 0L) (ratePaise + 1L) / 2L else (ratePaise - 1L) / 2L
    else -> 0L
}

private fun sumAttendanceWagesPaise(entries: List<AttendanceEntity>): Long {
    // Accumulate half-day units per rateSnapshotPaise so 2 HALF_DAYs at an odd rate equal 1 exact PRESENT day.
    val halfUnitsByRate = HashMap<Long, Long>()
    for (e in entries) {
        val units = when (e.status) {
            AttendanceStatus.PRESENT -> 2L
            AttendanceStatus.HALF_DAY -> 1L
            else -> 0L
        }
        if (units != 0L) {
            halfUnitsByRate[e.rateSnapshotPaise] = (halfUnitsByRate[e.rateSnapshotPaise] ?: 0L) + units
        }
    }
    var total = 0L
    for ((rate, halfUnits) in halfUnitsByRate) {
        val numerator = rate * halfUnits
        total += if (numerator >= 0L) (numerator + 1L) / 2L else (numerator - 1L) / 2L
    }
    return total
}

class KarkhanaRepository(
    private val context: Context,
    val db: KarkhanaDatabase
) {
    val sitesFlow = db.siteDao().observeAll()
    val workersFlow = db.workerDao().observeAll()
    val wageRatesFlow = db.wageRateDao().observeAll()
    val attendanceFlow = db.attendanceDao().observeAll()
    val machinesFlow = db.machineDao().observeAll()
    val machineTransfersFlow = db.machineTransferDao().observeAll()
    val consumablesFlow = db.consumableDao().observeAll()
    val consumableLogsFlow = db.consumableLogDao().observeAll()
    val paymentsFlow = db.paymentDao().observeAll()
    val sitePhotosFlow = db.sitePhotoDao().observeAll()

    // --- Sites ---
    suspend fun saveSite(site: SiteEntity): Long {
        val clean = site.copy(
            name = site.name.trim(),
            location = site.location.trim(),
            clientName = site.clientName.trim(),
            clientPhone = site.clientPhone.trim(),
            workType = site.workType.trim(),
            notes = site.notes.trim()
        )
        return if (clean.id == 0L) db.siteDao().insert(clean)
        else {
            db.siteDao().update(clean)
            clean.id
        }
    }

    /**
     * Deletes a site only if it has no historical attendance, payments, or consumables.
     * Moves any machines on the site to Godown and records immutable transfer entries.
     * Returns true if deleted, false if blocked (Godown or has history).
     */
    suspend fun deleteSite(site: SiteEntity): Boolean {
        if (site.isGodown) return false
        val godown = ensureGodown()
        var removedGalleryPaths: List<String> = emptyList()
        val deleted = db.withTransaction {
            val attCount = db.attendanceDao().countForSite(site.id)
            val payCount = db.paymentDao().countForSite(site.id)
            val consCount = db.consumableDao().countForSite(site.id)
            if (attCount > 0 || payCount > 0 || consCount > 0) {
                return@withTransaction false
            }
            removedGalleryPaths = db.sitePhotoDao().getForSite(site.id).map { it.photoPath }
            val machinesAtSite = db.machineDao().getForSite(site.id)
            val now = System.currentTimeMillis()
            for (m in machinesAtSite) {
                db.machineTransferDao().insert(
                    MachineTransferEntity(
                        machineId = m.id,
                        fromSiteId = site.id,
                        toSiteId = godown.id,
                        stateAtMove = m.state,
                        note = "Moved to Godown (site deleted)",
                        movedAt = now
                    )
                )
            }
            db.machineDao().moveAllFromSite(site.id, godown.id)
            db.siteDao().delete(site)
            true
        }
        if (deleted) {
            PhotoStore.deletePhoto(context, site.photoPath)
            removedGalleryPaths.forEach { PhotoStore.deletePhoto(context, it) }
        }
        return deleted
    }

    suspend fun ensureGodown(): SiteEntity {
        db.siteDao().getGodown()?.let { return it }
        val id = db.siteDao().insert(
            SiteEntity(
                name = "Godown / Store",
                location = "Main Workshop",
                workType = "Equipment Store",
                status = SiteStatus.ACTIVE,
                isGodown = true
            )
        )
        return db.siteDao().getById(id) ?: throw IllegalStateException("Godown creation failed")
    }

    // --- Workers & Effective-Dated Wage History ---
    suspend fun saveWorker(
        existing: WorkerEntity?,
        name: String,
        phone: String,
        roleTag: String,
        photoPath: String?,
        currentSiteId: Long?,
        dailyWagePaise: Long?,
        wageEffectiveFrom: String = DateUtil.todayIso()
    ): Long = db.withTransaction {
        val workerId = if (existing == null) {
            db.workerDao().insert(
                WorkerEntity(
                    name = name.trim(),
                    phone = phone.trim(),
                    roleTag = roleTag.trim().ifEmpty { "Helper" },
                    photoPath = photoPath,
                    currentSiteId = currentSiteId
                )
            )
        } else {
            db.workerDao().update(
                existing.copy(
                    name = name.trim(),
                    phone = phone.trim(),
                    roleTag = roleTag.trim().ifEmpty { "Helper" },
                    photoPath = photoPath,
                    currentSiteId = currentSiteId
                )
            )
            existing.id
        }

        if (dailyWagePaise != null && dailyWagePaise > 0L) {
            val latest = db.wageRateDao().getLatestRate(workerId)
            val safeDate = wageEffectiveFrom.trim().takeIf { DateUtil.isValidIsoDate(it) } ?: DateUtil.todayIso()
            // Only insert a new rate row when the worker is new or the daily rate value actually changed
            if (existing == null || latest == null || latest.dailyRatePaise != dailyWagePaise) {
                db.wageRateDao().insert(
                    WageRateEntity(
                        workerId = workerId,
                        dailyRatePaise = dailyWagePaise,
                        effectiveFrom = safeDate
                    )
                )
            }
        }
        workerId
    }

    suspend fun addWageRate(workerId: Long, dailyRatePaise: Long, effectiveFrom: String) {
        if (dailyRatePaise <= 0L) return
        val safeDate = effectiveFrom.trim().takeIf { DateUtil.isValidIsoDate(it) } ?: DateUtil.todayIso()
        db.withTransaction {
            db.wageRateDao().insert(
                WageRateEntity(
                    workerId = workerId,
                    dailyRatePaise = dailyRatePaise,
                    effectiveFrom = safeDate
                )
            )
            // Update snapshot for attendance entries on/after effectiveFrom
            val entries = db.attendanceDao().getForWorkerFromDate(workerId, safeDate)
            entries.forEach { entry ->
                val effRate = db.wageRateDao().getEffectiveRateOn(workerId, entry.date)?.dailyRatePaise ?: dailyRatePaise
                if (entry.rateSnapshotPaise != effRate) {
                    db.attendanceDao().update(entry.copy(rateSnapshotPaise = effRate))
                }
            }
        }
    }

    suspend fun assignWorkerToSite(worker: WorkerEntity, siteId: Long) {
        require(db.siteDao().getById(siteId) != null) { "Target site not found" }
        db.workerDao().update(worker.copy(currentSiteId = siteId))
    }

    suspend fun deleteWorker(worker: WorkerEntity) {
        db.workerDao().delete(worker)
        PhotoStore.deletePhoto(context, worker.photoPath)
    }

    // --- Attendance (NO overtime: PRESENT / HALF_DAY / ABSENT; future dates strictly blocked) ---
    private suspend fun resolveRateForDate(workerId: Long, date: String): Long =
        db.wageRateDao().getEffectiveRateOn(workerId, date)?.dailyRatePaise
            ?: db.wageRateDao().getEarliestRate(workerId)?.dailyRatePaise
            ?: 0L

    private fun requireNotFutureDate(date: String) {
        require(DateUtil.isValidIsoDate(date)) { "Invalid date" }
        require(date <= DateUtil.todayIso()) { "Future attendance is not allowed" }
    }

    suspend fun setAttendance(
        workerId: Long,
        siteId: Long,
        date: String,
        status: String
    ): AttendanceEntity? = db.withTransaction {
        requireNotFutureDate(date)
        val previous = db.attendanceDao().getForWorkerDate(workerId, date)
        val rate = resolveRateForDate(workerId, date)
        db.attendanceDao().upsert(
            AttendanceEntity(
                id = previous?.id ?: 0L,
                workerId = workerId,
                siteId = siteId,
                date = date,
                status = status,
                rateSnapshotPaise = rate,
                updatedAt = System.currentTimeMillis()
            )
        )
        previous
    }

    suspend fun restoreAttendance(previous: AttendanceEntity?, workerId: Long, date: String) {
        if (previous == null) {
            db.attendanceDao().deleteForWorkerDate(workerId, date)
        } else {
            db.attendanceDao().upsert(previous)
        }
    }

    suspend fun markAllPresent(workers: List<WorkerEntity>, siteId: Long, date: String) {
        requireNotFutureDate(date)
        db.withTransaction {
            for (w in workers) {
                val existing = db.attendanceDao().getForWorkerDate(w.id, date)
                if (existing == null) {
                    val rate = resolveRateForDate(w.id, date)
                    db.attendanceDao().upsert(
                        AttendanceEntity(
                            workerId = w.id,
                            siteId = siteId,
                            date = date,
                            status = AttendanceStatus.PRESENT,
                            rateSnapshotPaise = rate
                        )
                    )
                }
            }
        }
    }

    /**
     * Marks every worker on [siteId] as PRESENT for [date], upgrading same-site HALF_DAY/ABSENT
     * entries as well while preserving records already marked at a different site.
     * Returns (workerId to previousEntry) for every worker changed so Undo restores exact state.
     */
    suspend fun markAllPresentOnSite(
        workers: List<WorkerEntity>,
        siteId: Long,
        date: String
    ): List<Pair<Long, AttendanceEntity?>> {
        requireNotFutureDate(date)
        return db.withTransaction {
            val changed = mutableListOf<Pair<Long, AttendanceEntity?>>()
            for (w in workers) {
                val existing = db.attendanceDao().getForWorkerDate(w.id, date)
                if (existing != null && existing.siteId != siteId) continue
                if (existing != null && existing.status == AttendanceStatus.PRESENT) continue
                val rate = existing?.rateSnapshotPaise ?: resolveRateForDate(w.id, date)
                changed += w.id to existing
                db.attendanceDao().upsert(
                    AttendanceEntity(
                        id = existing?.id ?: 0L,
                        workerId = w.id,
                        siteId = siteId,
                        date = date,
                        status = AttendanceStatus.PRESENT,
                        rateSnapshotPaise = rate,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            changed
        }
    }

    // --- Machines & Transfers ---
    suspend fun saveMachine(
        existing: MachineEntity?,
        name: String,
        typeTag: String,
        serialNo: String,
        state: String,
        locationSiteId: Long,
        photoPath: String?,
        notes: String
    ): Long = db.withTransaction {
        val safeLocation = if (locationSiteId > 0L && db.siteDao().getById(locationSiteId) != null) {
            locationSiteId
        } else {
            ensureGodown().id
        }
        if (existing == null) {
            val id = db.machineDao().insert(
                MachineEntity(
                    name = name.trim(),
                    typeTag = typeTag.trim().ifEmpty { "Machine" },
                    serialNo = serialNo.trim(),
                    state = state,
                    currentSiteId = safeLocation,
                    photoPath = photoPath,
                    notes = notes.trim()
                )
            )
            // Record initial placement entry
            db.machineTransferDao().insert(
                MachineTransferEntity(
                    machineId = id,
                    fromSiteId = null,
                    toSiteId = safeLocation,
                    stateAtMove = state,
                    note = "Initial placement"
                )
            )
            id
        } else {
            val moved = existing.currentSiteId != safeLocation
            db.machineDao().update(
                existing.copy(
                    name = name.trim(),
                    typeTag = typeTag.trim().ifEmpty { "Machine" },
                    serialNo = serialNo.trim(),
                    state = state,
                    currentSiteId = safeLocation,
                    photoPath = photoPath,
                    notes = notes.trim()
                )
            )
            if (moved) {
                db.machineTransferDao().insert(
                    MachineTransferEntity(
                        machineId = existing.id,
                        fromSiteId = existing.currentSiteId,
                        toSiteId = safeLocation,
                        stateAtMove = state,
                        note = "Location updated"
                    )
                )
            }
            existing.id
        }
    }

    suspend fun moveMachine(
        machine: MachineEntity,
        toSiteId: Long,
        newState: String,
        note: String,
        photoPath: String?
    ) = db.withTransaction {
        if (toSiteId <= 0L || db.siteDao().getById(toSiteId) == null) return@withTransaction
        val fromId = machine.currentSiteId
        if (fromId == toSiteId) {
            // Same-site call: never record a fake transfer; only persist a state change if any.
            if (machine.state != newState) {
                db.machineDao().update(machine.copy(state = newState))
            }
            return@withTransaction
        }
        db.machineDao().update(
            machine.copy(
                currentSiteId = toSiteId,
                state = newState
            )
        )
        db.machineTransferDao().insert(
            MachineTransferEntity(
                machineId = machine.id,
                fromSiteId = fromId,
                toSiteId = toSiteId,
                stateAtMove = newState,
                note = note.trim(),
                photoPath = photoPath,
                movedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateMachineState(machine: MachineEntity, newState: String) {
        db.machineDao().update(machine.copy(state = newState))
    }

    suspend fun deleteMachine(machine: MachineEntity) {
        db.machineDao().delete(machine)
        PhotoStore.deletePhoto(context, machine.photoPath)
    }

    // --- Consumables (Rods, Disks, Gas) with optional auto-linked Expense ---
    suspend fun saveConsumable(siteId: Long, name: String, unit: String): Long =
        db.consumableDao().insert(
            ConsumableEntity(
                siteId = siteId,
                name = name.trim(),
                unit = unit.trim().ifEmpty { "pcs" }
            )
        )

    suspend fun createConsumableWithInitialLog(
        siteId: Long,
        name: String,
        unit: String,
        initialQty: Double,
        autoLogExpenseCostPaise: Long?,
        expenseMode: String = PaymentMode.CASH,
        expensePartyName: String = "",
        expensePartyNumber: String = "",
        expensePaidBy: String = "Self",
        expenseDate: String = DateUtil.todayIso()
    ): Long = db.withTransaction {
        val cleanName = name.trim()
        val cleanUnit = unit.trim().ifEmpty { "pcs" }
        val cid = db.consumableDao().insert(
            ConsumableEntity(
                siteId = siteId,
                name = cleanName,
                unit = cleanUnit
            )
        )
        if (initialQty.isFinite() && initialQty > 0.0) {
            logConsumableMovementInternal(
                consumable = ConsumableEntity(id = cid, siteId = siteId, name = cleanName, unit = cleanUnit),
                direction = ConsumableDirection.ADDED,
                qty = initialQty,
                note = "Opening stock",
                autoLogExpenseCostPaise = autoLogExpenseCostPaise,
                expenseMode = expenseMode,
                expensePartyName = expensePartyName,
                expensePartyNumber = expensePartyNumber,
                expensePaidBy = expensePaidBy,
                expenseDate = expenseDate
            )
        }
        cid
    }

    suspend fun deleteConsumable(item: ConsumableEntity) {
        db.consumableDao().delete(item)
    }

    suspend fun deleteConsumableLog(log: ConsumableLogEntity) {
        db.consumableLogDao().delete(log)
    }

    suspend fun updateConsumableLog(log: ConsumableLogEntity) {
        if (!log.qty.isFinite() || log.qty <= 0.0) return
        db.consumableLogDao().update(log.copy(note = log.note.trim()))
    }

    suspend fun logConsumableMovement(
        consumable: ConsumableEntity,
        direction: String,
        qty: Double,
        note: String,
        autoLogExpenseCostPaise: Long?,
        expenseMode: String = PaymentMode.CASH,
        expensePartyName: String = "",
        expensePartyNumber: String = "",
        expensePaidBy: String = "Self",
        expenseDate: String = DateUtil.todayIso()
    ) = db.withTransaction {
        logConsumableMovementInternal(
            consumable = consumable,
            direction = direction,
            qty = qty,
            note = note,
            autoLogExpenseCostPaise = autoLogExpenseCostPaise,
            expenseMode = expenseMode,
            expensePartyName = expensePartyName,
            expensePartyNumber = expensePartyNumber,
            expensePaidBy = expensePaidBy,
            expenseDate = expenseDate
        )
    }

    private suspend fun logConsumableMovementInternal(
        consumable: ConsumableEntity,
        direction: String,
        qty: Double,
        note: String,
        autoLogExpenseCostPaise: Long?,
        expenseMode: String,
        expensePartyName: String,
        expensePartyNumber: String,
        expensePaidBy: String,
        expenseDate: String
    ) {
        if (!qty.isFinite() || qty <= 0.0) return
        val cleanName = consumable.name.trim()
        val cleanUnit = consumable.unit.trim().ifEmpty { "pcs" }
        val safeDate = expenseDate.trim().takeIf { DateUtil.isValidIsoDate(it) } ?: DateUtil.todayIso()
        val linkedPaymentId = if (direction == ConsumableDirection.ADDED && autoLogExpenseCostPaise != null && autoLogExpenseCostPaise > 0L) {
            db.paymentDao().insert(
                PaymentEntity(
                    siteId = consumable.siteId,
                    workerId = null,
                    direction = PaymentDirection.OUT,
                    category = PaymentCategory.MATERIAL,
                    amountPaise = autoLogExpenseCostPaise,
                    mode = expenseMode,
                    partyName = expensePartyName.trim(),
                    partyNumber = expensePartyNumber.trim(),
                    paidByTag = expensePaidBy.trim().ifEmpty { "Self" },
                    refNote = "$cleanName (+$qty $cleanUnit) ${note.trim()}".trim(),
                    date = safeDate
                )
            )
        } else null

        db.consumableLogDao().insert(
            ConsumableLogEntity(
                consumableId = consumable.id,
                direction = direction,
                qty = qty,
                linkedPaymentId = linkedPaymentId,
                note = note.trim()
            )
        )
    }

    // --- Payments & Expenses ---
    suspend fun savePayment(payment: PaymentEntity): Long {
        if (payment.amountPaise <= 0L) return 0L
        val normalized = payment.copy(
            direction = PaymentCategory.directionFor(payment.category),
            partyName = payment.partyName.trim(),
            partyNumber = payment.partyNumber.trim(),
            paidByTag = payment.paidByTag.trim().ifEmpty { "Self" },
            refNote = payment.refNote.trim(),
            date = payment.date.trim().takeIf { DateUtil.isValidIsoDate(it) } ?: DateUtil.todayIso()
        )
        return if (normalized.id == 0L) db.paymentDao().insert(normalized)
        else {
            db.paymentDao().update(normalized)
            normalized.id
        }
    }

    suspend fun deletePayment(payment: PaymentEntity, deletePhotoFile: Boolean = true) {
        db.paymentDao().delete(payment)
        if (deletePhotoFile) PhotoStore.deletePhoto(context, payment.receiptPhotoPath)
    }

    suspend fun hasSite(siteId: Long): Boolean = db.siteDao().getById(siteId) != null

    suspend fun hasWorker(workerId: Long): Boolean = db.workerDao().getById(workerId) != null

    suspend fun isPhotoPathReferenced(photoPath: String): Boolean {
        if (photoPath.isBlank()) return false
        val sqlDb = db.openHelper.readableDatabase
        val checks = listOf(
            "SELECT 1 FROM sites WHERE photoPath = ? LIMIT 1",
            "SELECT 1 FROM workers WHERE photoPath = ? LIMIT 1",
            "SELECT 1 FROM machines WHERE photoPath = ? LIMIT 1",
            "SELECT 1 FROM machine_transfers WHERE photoPath = ? LIMIT 1",
            "SELECT 1 FROM payments WHERE receiptPhotoPath = ? LIMIT 1",
            "SELECT 1 FROM site_photos WHERE photoPath = ? LIMIT 1"
        )
        for (sql in checks) {
            sqlDb.query(sql, arrayOf<Any>(photoPath)).use { c ->
                if (c.moveToFirst()) return true
            }
        }
        return false
    }

    /** Atomically creates a temp/badli worker, marks PRESENT today, and optionally logs cash payout. */
    suspend fun addQuickTempWorkerRecord(
        siteId: Long,
        name: String,
        dailyWagePaise: Long,
        paidCashToday: Boolean,
        paidByTag: String,
        payoutNote: String,
        date: String = DateUtil.todayIso()
    ): Long = db.withTransaction {
        require(name.isNotBlank() && dailyWagePaise > 0L) { "Invalid temp worker input" }
        require(db.siteDao().getById(siteId) != null) { "Target site not found" }
        requireNotFutureDate(date)
        val workerId = db.workerDao().insert(
            WorkerEntity(
                name = name.trim(),
                phone = "",
                roleTag = "Helper",
                photoPath = null,
                currentSiteId = siteId
            )
        )
        db.wageRateDao().insert(
            WageRateEntity(
                workerId = workerId,
                dailyRatePaise = dailyWagePaise,
                effectiveFrom = date
            )
        )
        db.attendanceDao().upsert(
            AttendanceEntity(
                workerId = workerId,
                siteId = siteId,
                date = date,
                status = AttendanceStatus.PRESENT,
                rateSnapshotPaise = dailyWagePaise,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (paidCashToday) {
            db.paymentDao().insert(
                PaymentEntity(
                    siteId = siteId,
                    workerId = workerId,
                    direction = PaymentDirection.OUT,
                    category = PaymentCategory.WAGE_SETTLEMENT,
                    amountPaise = dailyWagePaise,
                    mode = PaymentMode.CASH,
                    partyName = name.trim(),
                    paidByTag = paidByTag.trim().ifEmpty { "Self" },
                    refNote = payoutNote.trim(),
                    date = date
                )
            )
        }
        workerId
    }

    // --- Site Work Photo Gallery ---
    suspend fun addSitePhoto(siteId: Long, photoPath: String, caption: String): Long =
        restoreSitePhoto(siteId, photoPath, caption, System.currentTimeMillis())

    suspend fun restoreSitePhoto(siteId: Long, photoPath: String, caption: String, takenAt: Long): Long {
        if (photoPath.isBlank()) return 0L
        return db.sitePhotoDao().insert(
            SitePhotoEntity(
                siteId = siteId,
                photoPath = photoPath,
                caption = caption.trim(),
                takenAt = if (takenAt > 0L) takenAt else System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSitePhoto(photo: SitePhotoEntity, deletePhotoFile: Boolean = true) {
        db.sitePhotoDao().delete(photo)
        if (deletePhotoFile) PhotoStore.deletePhoto(context, photo.photoPath)
    }

    // --- Pure calculation helpers ---
    fun computeSiteFinancials(
        siteId: Long?,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>
    ): FinancialSummary {
        val siteAtt = if (siteId == null) attendance else attendance.filter { it.siteId == siteId }
        val sitePay = if (siteId == null) payments else payments.filter { it.siteId == siteId }

        val attWages = sumAttendanceWagesPaise(siteAtt)
        var returnsIn = 0L
        var advances = 0L
        var settlements = 0L
        var bonus = 0L
        var deduction = 0L
        var otherExpenses = 0L

        for (p in sitePay) {
            when (p.category) {
                PaymentCategory.CLIENT_RETURN -> returnsIn += p.amountPaise
                PaymentCategory.WORKER_ADVANCE -> advances += p.amountPaise
                PaymentCategory.WAGE_SETTLEMENT -> settlements += p.amountPaise
                PaymentCategory.WORKER_BONUS -> bonus += p.amountPaise
                PaymentCategory.WORKER_DEDUCTION -> deduction += p.amountPaise
                else -> otherExpenses += p.amountPaise
            }
        }
        val wagesEarned = attWages + bonus - deduction
        return FinancialSummary(
            returnsInPaise = returnsIn,
            wagesEarnedPaise = wagesEarned,
            workerAdvancesPaise = advances,
            workerSettlementsPaise = settlements,
            otherExpensesPaise = otherExpenses,
            workerBonusPaise = bonus,
            workerDeductionPaise = deduction
        )
    }

    fun computeWorkerLedger(
        workerId: Long,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>,
        yearMonthPrefix: String? = null
    ): WorkerLedgerSummary {
        val att = attendance.filter {
            it.workerId == workerId && (yearMonthPrefix == null || it.date.startsWith(yearMonthPrefix))
        }
        val pay = payments.filter {
            it.workerId == workerId && (yearMonthPrefix == null || it.date.startsWith(yearMonthPrefix))
        }
        var pCount = 0
        var hCount = 0
        var aCount = 0
        for (e in att) {
            when (e.status) {
                AttendanceStatus.PRESENT -> pCount++
                AttendanceStatus.HALF_DAY -> hCount++
                AttendanceStatus.ABSENT -> aCount++
            }
        }
        val attWages = sumAttendanceWagesPaise(att)
        var adv = 0L
        var set = 0L
        var bonus = 0L
        var deduction = 0L
        for (p in pay) {
            when (p.category) {
                PaymentCategory.WORKER_ADVANCE -> adv += p.amountPaise
                PaymentCategory.WAGE_SETTLEMENT -> set += p.amountPaise
                PaymentCategory.WORKER_BONUS -> bonus += p.amountPaise
                PaymentCategory.WORKER_DEDUCTION -> deduction += p.amountPaise
            }
        }
        return WorkerLedgerSummary(
            presentDays = pCount,
            halfDays = hCount,
            absentDays = aCount,
            earnedPaise = attWages + bonus - deduction,
            advancesPaise = adv,
            settlementsPaise = set,
            bonusPaise = bonus,
            deductionPaise = deduction
        )
    }
}
