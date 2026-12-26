package com.karkhana.app.ui.state

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.karkhana.app.KarkhanaApp
import com.karkhana.app.data.db.*
import com.karkhana.app.data.prefs.AppThemeMode
import com.karkhana.app.data.prefs.ConsumableRateItem
import com.karkhana.app.data.prefs.RecycleBinItem
import com.karkhana.app.data.repository.FinancialSummary
import com.karkhana.app.data.repository.KarkhanaRepository
import com.karkhana.app.data.repository.WorkerLedgerSummary
import com.karkhana.app.ui.strings.AppLang
import com.karkhana.app.ui.strings.Strings
import com.karkhana.app.ui.strings.stringsFor
import com.karkhana.app.util.BackupManager
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (ce: CancellationException) {
    throw ce
} catch (t: Throwable) {
    Result.failure(t)
}

data class KarkhanaUiState(
    val sites: List<SiteEntity> = emptyList(),
    val workers: List<WorkerEntity> = emptyList(),
    val wageRates: List<WageRateEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val machines: List<MachineEntity> = emptyList(),
    val machineTransfers: List<MachineTransferEntity> = emptyList(),
    val consumables: List<ConsumableEntity> = emptyList(),
    val consumableLogs: List<ConsumableLogEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val sitePhotos: List<SitePhotoEntity> = emptyList(),
    val lang: AppLang = AppLang.EN,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val roleTags: List<String> = emptyList(),
    val paidByTags: List<String> = emptyList(),
    val consumableRates: List<ConsumableRateItem> = emptyList(),
    val siteOrderIds: List<Long> = emptyList(),
    val pinnedSiteIds: Set<Long> = emptySet(),
    val pinnedPhotoIds: Set<Long> = emptySet(),
    val tempWorkerIds: Set<Long> = emptySet(),
    val recycleBinItems: List<RecycleBinItem> = emptyList(),
    val lastBackupMs: Long = 0L,
    val isLoaded: Boolean = false,
    val isExportingBackup: Boolean = false,
    val isRestoringBackup: Boolean = false
) {
    val godownSite: SiteEntity? get() = sites.firstOrNull { it.isGodown }
    val realSites: List<SiteEntity> get() = sites.filter { !it.isGodown }
    val visibleRealSites: List<SiteEntity> get() = sites.filter { !it.isGodown && it.status != SiteStatus.ARCHIVED }
    val orderedVisibleRealSites: List<SiteEntity>
        get() {
            val base = visibleRealSites
            val orderIndex = siteOrderIds.withIndex().associate { it.value to it.index }
            return base.sortedWith(
                compareByDescending<SiteEntity> { it.id in pinnedSiteIds }
                    .thenBy { orderIndex[it.id] ?: Int.MAX_VALUE }
                    .thenBy { it.id }
            )
        }
    val archivedRealSites: List<SiteEntity> get() = sites.filter { !it.isGodown && it.status == SiteStatus.ARCHIVED }
    val activeRealSites: List<SiteEntity> get() = sites.filter { !it.isGodown && it.status == SiteStatus.ACTIVE }

    fun isTempWorker(workerId: Long): Boolean = workerId in tempWorkerIds
    fun isPhotoPinned(photoId: Long): Boolean = photoId in pinnedPhotoIds

    fun findWorkersByName(rawName: String, excludeId: Long? = null): List<WorkerEntity> {
        val target = rawName.trim()
        if (target.isEmpty()) return emptyList()
        return workers.filter {
            it.id != excludeId && it.name.trim().equals(target, ignoreCase = true)
        }
    }

    fun suggestUniqueWorkerName(rawName: String): String {
        val base = rawName.trim()
        if (base.isEmpty()) return ""
        val existingLower = workers.map { it.name.trim().lowercase() }.toSet()
        var n = 2
        while ("$base #$n".lowercase() in existingLower) {
            n++
        }
        return "$base #$n"
    }

    /** Returns a compact cue (••last4 of phone, or #id) ONLY when 2+ workers share the exact same name. */
    fun workerDisambiguator(worker: WorkerEntity): String? {
        val normalized = worker.name.trim()
        if (normalized.isEmpty()) return null
        val hasDup = workers.count { it.name.trim().equals(normalized, ignoreCase = true) } > 1
        if (!hasDup) return null
        val digits = worker.phone.filter { it.isDigit() }
        return if (digits.length >= 4) "••${digits.takeLast(4)}" else "#${worker.id}"
    }

    fun workerChipLabel(worker: WorkerEntity): String {
        val cleanName = worker.name.trim()
        val cue = workerDisambiguator(worker)
        return if (cue != null) "$cleanName ($cue)" else cleanName
    }

    fun consumableRateFor(name: String): ConsumableRateItem? =
        consumableRates.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun siteName(id: Long?, s: Strings): String {
        if (id == null) return s.unassigned
        val site = sites.firstOrNull { it.id == id } ?: return "${s.siteFallback} #$id"
        return if (site.isGodown) s.godown else site.name
    }

    fun siteName(id: Long?): String =
        if (id == null) "Unassigned" else sites.firstOrNull { it.id == id }?.name ?: "Site #$id"

    fun latestWageRate(workerId: Long): WageRateEntity? =
        wageRates.filter { it.workerId == workerId }
            .maxWithOrNull(compareBy({ it.effectiveFrom }, { it.id }))

    fun latestWagePaise(workerId: Long): Long =
        latestWageRate(workerId)?.dailyRatePaise ?: 0L

    fun latestWageEffectiveDate(workerId: Long): String? =
        latestWageRate(workerId)?.effectiveFrom

    fun hasLinkedConsumableLog(paymentId: Long): Boolean =
        consumableLogs.any { it.linkedPaymentId == paymentId }

    fun siteHasHistory(siteId: Long): Boolean =
        attendance.any { it.siteId == siteId } ||
            payments.any { it.siteId == siteId } ||
            consumables.any { it.siteId == siteId }

    fun consumableBalance(consumableId: Long): Triple<Double, Double, Double> {
        var added = 0.0
        var used = 0.0
        for (log in consumableLogs) {
            if (log.consumableId == consumableId) {
                if (log.direction == ConsumableDirection.ADDED) added += log.qty
                else used += log.qty
            }
        }
        return Triple(added, used, added - used)
    }

    fun siteConsumableBalances(siteId: Long): List<Pair<ConsumableEntity, Double>> =
        consumables.filter { it.siteId == siteId }
            .map { it to consumableBalance(it.id).third }
}

private data class CoreSnapshot(
    val sites: List<SiteEntity>,
    val workers: List<WorkerEntity>,
    val wageRates: List<WageRateEntity>,
    val attendance: List<AttendanceEntity>
)

private data class OpsSnapshot(
    val machines: List<MachineEntity>,
    val machineTransfers: List<MachineTransferEntity>,
    val consumables: List<ConsumableEntity>,
    val consumableLogs: List<ConsumableLogEntity>,
    val payments: List<PaymentEntity>
)

class KarkhanaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KarkhanaApp
    private var repo: KarkhanaRepository = app.repository
    private val prefs = app.prefs
    private val backupMutex = Mutex()
    private val tagLock = Any()

    private val _uiState = MutableStateFlow(
        KarkhanaUiState(
            lang = prefs.getLang(),
            themeMode = prefs.getThemeMode(),
            roleTags = prefs.getRoleTags(),
            paidByTags = prefs.getPaidByTags(),
            consumableRates = prefs.getConsumableRates(),
            siteOrderIds = prefs.getSiteOrderIds(),
            pinnedSiteIds = prefs.getPinnedSiteIds(),
            pinnedPhotoIds = prefs.getPinnedPhotoIds(),
            tempWorkerIds = prefs.getTempWorkerIds(),
            recycleBinItems = prefs.getRecycleBin(),
            lastBackupMs = prefs.getLastBackupMs()
        )
    )
    val uiState: StateFlow<KarkhanaUiState> = _uiState.asStateFlow()

    private var collectJob: Job? = null

    init {
        attachFlows()
    }

    private fun attachFlows() {
        collectJob?.cancel()
        repo = app.repository

        val coreFlow = combine(
            repo.sitesFlow,
            repo.workersFlow,
            repo.wageRatesFlow,
            repo.attendanceFlow
        ) { sites, workers, wageRates, attendance ->
            CoreSnapshot(sites, workers, wageRates, attendance)
        }

        val opsFlow = combine(
            repo.machinesFlow,
            repo.machineTransfersFlow,
            repo.consumablesFlow,
            repo.consumableLogsFlow,
            repo.paymentsFlow
        ) { machines, transfers, consumables, logs, payments ->
            OpsSnapshot(machines, transfers, consumables, logs, payments)
        }

        collectJob = viewModelScope.launch {
            combine(coreFlow, opsFlow, repo.sitePhotosFlow) { core, ops, sitePhotos -> Triple(core, ops, sitePhotos) }
                .catch { e ->
                    Log.w("KarkhanaViewModel", "Database observation error", e)
                }
                .collect { (core, ops, sitePhotos) ->
                    _uiState.update {
                        it.copy(
                            sites = core.sites,
                            workers = core.workers,
                            wageRates = core.wageRates,
                            attendance = core.attendance,
                            machines = ops.machines,
                            machineTransfers = ops.machineTransfers,
                            consumables = ops.consumables,
                            consumableLogs = ops.consumableLogs,
                            payments = ops.payments,
                            sitePhotos = sitePhotos,
                            isLoaded = true
                        )
                    }
                }
        }
    }

    private fun refreshPrefsIntoState() {
        synchronized(tagLock) {
            _uiState.update {
                it.copy(
                    lang = prefs.getLang(),
                    themeMode = prefs.getThemeMode(),
                    roleTags = prefs.getRoleTags(),
                    paidByTags = prefs.getPaidByTags(),
                    consumableRates = prefs.getConsumableRates(),
                    siteOrderIds = prefs.getSiteOrderIds(),
                    pinnedSiteIds = prefs.getPinnedSiteIds(),
                    pinnedPhotoIds = prefs.getPinnedPhotoIds(),
                    tempWorkerIds = prefs.getTempWorkerIds(),
                    recycleBinItems = prefs.getRecycleBin(),
                    lastBackupMs = prefs.getLastBackupMs()
                )
            }
        }
    }

    private fun pruneSitePrefsLocked(siteId: Long) {
        if (siteId in prefs.getPinnedSiteIds()) {
            val updatedPins = prefs.togglePinnedSite(siteId)
            _uiState.update { it.copy(pinnedSiteIds = updatedPins) }
        }
        val order = prefs.getSiteOrderIds()
        if (siteId in order) {
            val updatedOrder = order.filterNot { it == siteId }
            prefs.setSiteOrderIds(updatedOrder)
            _uiState.update { it.copy(siteOrderIds = updatedOrder) }
        }
    }

    private fun pruneTempWorkerPrefLocked(workerId: Long) {
        if (workerId in prefs.getTempWorkerIds()) {
            val updated = prefs.setTempWorker(workerId, false)
            _uiState.update { it.copy(tempWorkerIds = updated) }
        }
    }

    private fun prunePinnedPhotoPrefLocked(photoId: Long) {
        if (photoId in prefs.getPinnedPhotoIds()) {
            val updated = prefs.togglePinnedPhoto(photoId)
            _uiState.update { it.copy(pinnedPhotoIds = updated) }
        }
    }

    private fun photoPathFromBinItem(item: RecycleBinItem): String? = runCatching {
        val obj = org.json.JSONObject(item.payloadJson)
        when (item.kind) {
            "PAYMENT" -> obj.optString("receiptPhotoPath").takeIf { it.isNotBlank() }
            "SITE_PHOTO" -> obj.optString("photoPath").takeIf { it.isNotBlank() }
            else -> null
        }
    }.getOrNull()

    private fun isPhotoReferencedInStateOrBin(path: String, remainingBin: List<RecycleBinItem>): Boolean {
        val snap = _uiState.value
        val inDb = snap.sites.any { it.photoPath == path } ||
            snap.workers.any { it.photoPath == path } ||
            snap.machines.any { it.photoPath == path } ||
            snap.machineTransfers.any { it.photoPath == path } ||
            snap.payments.any { it.receiptPhotoPath == path } ||
            snap.sitePhotos.any { it.photoPath == path }
        if (inDb) return true
        return remainingBin.any { photoPathFromBinItem(it) == path }
    }

    private fun deleteUnreferencedBinPhotos(removedItems: List<RecycleBinItem>, remainingBin: List<RecycleBinItem>) {
        removedItems.mapNotNull { photoPathFromBinItem(it) }
            .distinct()
            .forEach { path ->
                if (!isPhotoReferencedInStateOrBin(path, remainingBin)) {
                    PhotoStore.deletePhoto(app, path)
                }
            }
    }

    // --- Preferences ---
    fun toggleLang() {
        val next = if (_uiState.value.lang == AppLang.EN) AppLang.HI else AppLang.EN
        prefs.setLang(next)
        _uiState.update { it.copy(lang = next) }
    }

    fun setLang(lang: AppLang) {
        prefs.setLang(lang)
        _uiState.update { it.copy(lang = lang) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun toggleThemeMode(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }

    fun assignWorkerToSite(worker: WorkerEntity, siteId: Long, onDone: () -> Unit = {}, onError: () -> Unit = {}) {
        viewModelScope.launch {
            runSuspendCatching { repo.assignWorkerToSite(worker, siteId) }
                .onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    fun addRoleTag(tag: String) {
        synchronized(tagLock) {
            val updated = prefs.addRoleTag(tag)
            _uiState.update { it.copy(roleTags = updated) }
        }
    }

    fun removeRoleTag(tag: String) {
        synchronized(tagLock) {
            val updated = prefs.removeRoleTag(tag)
            _uiState.update { it.copy(roleTags = updated) }
        }
    }

    fun addPaidByTag(tag: String) {
        synchronized(tagLock) {
            val updated = prefs.addPaidByTag(tag)
            _uiState.update { it.copy(paidByTags = updated) }
        }
    }

    fun removePaidByTag(tag: String) {
        synchronized(tagLock) {
            val updated = prefs.removePaidByTag(tag)
            _uiState.update { it.copy(paidByTags = updated) }
        }
    }

    fun upsertConsumableRate(item: ConsumableRateItem) {
        synchronized(tagLock) {
            val updated = prefs.upsertConsumableRate(item)
            _uiState.update { it.copy(consumableRates = updated) }
        }
    }

    fun removeConsumableRate(name: String) {
        synchronized(tagLock) {
            val updated = prefs.removeConsumableRate(name)
            _uiState.update { it.copy(consumableRates = updated) }
        }
    }

    fun setSiteArchived(
        site: SiteEntity,
        archived: Boolean,
        onDone: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        if (site.isGodown) return
        val nextStatus = if (archived) SiteStatus.ARCHIVED else SiteStatus.ACTIVE
        saveSite(
            site.copy(status = nextStatus),
            onDone = {
                if (archived) {
                    synchronized(tagLock) { pruneSitePrefsLocked(site.id) }
                }
                onDone()
            },
            onError = onError
        )
    }

    fun togglePinSite(siteId: Long) {
        synchronized(tagLock) {
            val updated = prefs.togglePinnedSite(siteId)
            _uiState.update { it.copy(pinnedSiteIds = updated) }
        }
    }

    fun saveSiteOrder(ids: List<Long>) {
        synchronized(tagLock) {
            val clean = ids.distinct()
            prefs.setSiteOrderIds(clean)
            _uiState.update { it.copy(siteOrderIds = clean) }
        }
    }

    fun moveSiteInOrder(siteId: Long, delta: Int) {
        val snap = _uiState.value
        val ordered = snap.orderedVisibleRealSites
        val isPinned = siteId in snap.pinnedSiteIds
        val pinnedGroup = ordered.filter { it.id in snap.pinnedSiteIds }.map { it.id }.toMutableList()
        val unpinnedGroup = ordered.filterNot { it.id in snap.pinnedSiteIds }.map { it.id }.toMutableList()
        val group = if (isPinned) pinnedGroup else unpinnedGroup
        val idx = group.indexOf(siteId)
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, group.lastIndex)
        if (target == idx) return
        val moved = group.removeAt(idx)
        group.add(target, moved)
        saveSiteOrder(pinnedGroup + unpinnedGroup)
    }

    fun togglePinPhoto(photoId: Long) {
        synchronized(tagLock) {
            val updated = prefs.togglePinnedPhoto(photoId)
            _uiState.update { it.copy(pinnedPhotoIds = updated) }
        }
    }

    fun addQuickTempWorker(
        siteId: Long,
        name: String,
        dailyWagePaise: Long,
        paidCashToday: Boolean,
        onDone: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        if (name.isBlank() || dailyWagePaise <= 0L || siteId <= 0L) {
            onError()
            return
        }
        viewModelScope.launch {
            val lang = _uiState.value.lang
            val note = if (lang == AppLang.HI) "अस्थायी / बदली दैनिक भुगतान" else "Temp / Badli daily payout"
            runSuspendCatching {
                val today = DateUtil.todayIso()
                val paidBy = _uiState.value.paidByTags.firstOrNull() ?: "Self"
                val workerId = repo.db.withTransaction {
                    val wid = repo.saveWorker(
                        existing = null,
                        name = name.trim(),
                        phone = "",
                        roleTag = "Helper",
                        photoPath = null,
                        currentSiteId = siteId,
                        dailyWagePaise = dailyWagePaise,
                        wageEffectiveFrom = today
                    )
                    repo.setAttendance(wid, siteId, today, AttendanceStatus.PRESENT)
                    if (paidCashToday) {
                        repo.savePayment(
                            PaymentEntity(
                                siteId = siteId,
                                workerId = wid,
                                direction = PaymentDirection.OUT,
                                category = PaymentCategory.WAGE_SETTLEMENT,
                                amountPaise = dailyWagePaise,
                                mode = PaymentMode.CASH,
                                partyName = name.trim(),
                                paidByTag = paidBy,
                                refNote = note,
                                date = today
                            )
                        )
                    }
                    wid
                }
                synchronized(tagLock) {
                    val updatedTemps = prefs.setTempWorker(workerId, true)
                    _uiState.update { it.copy(tempWorkerIds = updatedTemps) }
                }
            }.onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    fun updateMachineStateQuick(
        machine: MachineEntity,
        newState: String,
        onDone: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching {
                repo.saveMachine(
                    existing = machine,
                    name = machine.name,
                    typeTag = machine.typeTag,
                    serialNo = machine.serialNo,
                    state = newState,
                    locationSiteId = machine.currentSiteId,
                    photoPath = machine.photoPath,
                    notes = machine.notes
                )
            }.onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    // --- Financial & Ledger ---
    fun siteFinancials(siteId: Long?, snapshot: KarkhanaUiState = _uiState.value): FinancialSummary =
        repo.computeSiteFinancials(siteId, snapshot.attendance, snapshot.payments)

    fun workerLedger(
        workerId: Long,
        yearMonth: String? = null,
        snapshot: KarkhanaUiState = _uiState.value
    ): WorkerLedgerSummary =
        repo.computeWorkerLedger(workerId, snapshot.attendance, snapshot.payments, yearMonth)

    // --- Sites ---
    fun saveSite(
        site: SiteEntity,
        onError: () -> Unit = {},
        onDone: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.saveSite(site) }
                .onSuccess { id -> onDone(id) }
                .onFailure { onError() }
        }
    }

    fun deleteSite(
        site: SiteEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.deleteSite(site) }
                .onSuccess { deleted ->
                    if (deleted) {
                        synchronized(tagLock) { pruneSitePrefsLocked(site.id) }
                        onDone()
                    } else {
                        onError()
                    }
                }
                .onFailure { onError() }
        }
    }

    // --- Workers ---
    fun saveWorker(
        existing: WorkerEntity?,
        name: String,
        phone: String,
        roleTag: String,
        photoPath: String?,
        siteId: Long?,
        dailyWagePaise: Long?,
        effectiveFrom: String = DateUtil.todayIso(),
        onError: () -> Unit = {},
        onDone: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching {
                repo.saveWorker(existing, name, phone, roleTag, photoPath, siteId, dailyWagePaise, effectiveFrom)
            }.onSuccess { id ->
                if (roleTag.isNotBlank()) addRoleTag(roleTag)
                onDone(id)
            }.onFailure { onError() }
        }
    }

    fun addWageRate(
        workerId: Long,
        ratePaise: Long,
        effectiveFrom: String,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.addWageRate(workerId, ratePaise, effectiveFrom) }
                .onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    fun deleteWorker(
        worker: WorkerEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.deleteWorker(worker) }
                .onSuccess {
                    synchronized(tagLock) { pruneTempWorkerPrefLocked(worker.id) }
                    onDone()
                }
                .onFailure { onError() }
        }
    }

    // --- Attendance ---
    fun markAttendance(
        workerId: Long,
        siteId: Long,
        date: String,
        status: String,
        onError: () -> Unit = {},
        onSavedWithUndo: (previous: AttendanceEntity?) -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.setAttendance(workerId, siteId, date, status) }
                .onSuccess { prev -> onSavedWithUndo(prev) }
                .onFailure { onError() }
        }
    }

    fun undoAttendance(previous: AttendanceEntity?, workerId: Long, date: String) {
        viewModelScope.launch {
            runSuspendCatching { repo.restoreAttendance(previous, workerId, date) }
                .onFailure { Log.w("KarkhanaViewModel", "Undo attendance failed", it) }
        }
    }

    fun markAllPresent(
        workers: List<WorkerEntity>,
        siteId: Long,
        date: String,
        onError: () -> Unit = {},
        onDoneWithPrevious: (List<Pair<Long, AttendanceEntity?>>) -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.markAllPresentOnSite(workers, siteId, date) }
                .onSuccess { onDoneWithPrevious(it) }
                .onFailure { onError() }
        }
    }

    fun undoMarkAllPresentSnapshots(previousByWorker: List<Pair<Long, AttendanceEntity?>>, date: String) {
        viewModelScope.launch {
            previousByWorker.forEach { (wid, prev) ->
                runSuspendCatching { repo.restoreAttendance(prev, wid, date) }
                    .onFailure { Log.w("KarkhanaViewModel", "Undo mark-all failed for worker $wid", it) }
            }
        }
    }

    // --- Machines ---
    fun saveMachine(
        existing: MachineEntity?,
        name: String,
        typeTag: String,
        serialNo: String,
        state: String,
        locationSiteId: Long,
        photoPath: String?,
        notes: String,
        onError: () -> Unit = {},
        onDone: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching {
                repo.saveMachine(existing, name, typeTag, serialNo, state, locationSiteId, photoPath, notes)
            }.onSuccess { id -> onDone(id) }
                .onFailure { onError() }
        }
    }

    fun moveMachine(
        machine: MachineEntity,
        toSiteId: Long,
        newState: String,
        note: String,
        photoPath: String?,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.moveMachine(machine, toSiteId, newState, note, photoPath) }
                .onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    fun updateMachineState(machine: MachineEntity, state: String) {
        viewModelScope.launch {
            runSuspendCatching { repo.updateMachineState(machine, state) }
                .onFailure { Log.w("KarkhanaViewModel", "Update machine state failed", it) }
        }
    }

    fun deleteMachine(
        machine: MachineEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.deleteMachine(machine) }
                .onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    // --- Consumables ---
    fun addConsumable(
        siteId: Long,
        name: String,
        unit: String,
        initialQty: Double,
        optionalCostPaise: Long?,
        mode: String,
        partyName: String,
        partyNumber: String,
        paidBy: String,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        val cleanName = name.trim()
        val cleanUnit = unit.trim().ifEmpty { "pcs" }
        val safeQty = if (initialQty.isFinite() && initialQty >= 0.0) initialQty else 0.0
        viewModelScope.launch {
            runSuspendCatching {
                repo.createConsumableWithInitialLog(
                    siteId = siteId,
                    name = cleanName,
                    unit = cleanUnit,
                    initialQty = safeQty,
                    autoLogExpenseCostPaise = optionalCostPaise,
                    expenseMode = mode,
                    expensePartyName = partyName.trim(),
                    expensePartyNumber = partyNumber.trim(),
                    expensePaidBy = paidBy.trim()
                )
            }.onSuccess {
                if (paidBy.isNotBlank()) addPaidByTag(paidBy)
                onDone()
            }.onFailure { onError() }
        }
    }

    fun logConsumable(
        consumable: ConsumableEntity,
        direction: String,
        qty: Double,
        note: String,
        optionalCostPaise: Long?,
        mode: String,
        partyName: String,
        partyNumber: String,
        paidBy: String,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        if (!qty.isFinite() || qty <= 0.0) {
            onError()
            return
        }
        viewModelScope.launch {
            runSuspendCatching {
                repo.logConsumableMovement(
                    consumable = consumable,
                    direction = direction,
                    qty = qty,
                    note = note.trim(),
                    autoLogExpenseCostPaise = optionalCostPaise,
                    expenseMode = mode,
                    expensePartyName = partyName.trim(),
                    expensePartyNumber = partyNumber.trim(),
                    expensePaidBy = paidBy.trim()
                )
            }.onSuccess {
                if (paidBy.isNotBlank()) addPaidByTag(paidBy)
                onDone()
            }.onFailure { onError() }
        }
    }

    fun deleteConsumable(
        item: ConsumableEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.deleteConsumable(item) }
                .onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    // --- Payments ---
    fun savePayment(
        payment: PaymentEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.savePayment(payment) }
                .onSuccess {
                    if (payment.paidByTag.isNotBlank()) addPaidByTag(payment.paidByTag)
                    onDone()
                }
                .onFailure { onError() }
        }
    }

    fun deletePayment(
        payment: PaymentEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching {
                val snap = _uiState.value
                val s = stringsFor(snap.lang)
                val obj = org.json.JSONObject().apply {
                    put("siteId", payment.siteId)
                    if (payment.workerId != null) put("workerId", payment.workerId)
                    put("direction", payment.direction)
                    put("category", payment.category)
                    put("amountPaise", payment.amountPaise)
                    put("mode", payment.mode)
                    put("partyName", payment.partyName)
                    put("partyNumber", payment.partyNumber)
                    put("paidByTag", payment.paidByTag)
                    put("refNote", payment.refNote)
                    if (!payment.receiptPhotoPath.isNullOrBlank()) put("receiptPhotoPath", payment.receiptPhotoPath)
                    put("date", payment.date)
                }
                repo.deletePayment(payment, deletePhotoFile = false)
                val siteLbl = snap.siteName(payment.siteId, s)
                val catLbl = com.karkhana.app.ui.components.paymentCategoryLabel(payment.category, s)
                val item = RecycleBinItem(
                    id = "pay_${payment.id}_${System.currentTimeMillis()}",
                    kind = "PAYMENT",
                    title = "${MoneyUtil.formatPaise(payment.amountPaise)} • $catLbl",
                    subtitle = "$siteLbl • ${payment.date}${if (payment.partyName.isNotBlank()) " • ${payment.partyName}" else ""}",
                    payloadJson = obj.toString()
                )
                val (evicted, updated) = synchronized(tagLock) {
                    val before = prefs.getRecycleBin()
                    val after = prefs.addRecycleBinItem(item)
                    _uiState.update { it.copy(recycleBinItems = after) }
                    val afterIds = after.map { it.id }.toSet()
                    before.filterNot { it.id in afterIds } to after
                }
                if (evicted.isNotEmpty()) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        deleteUnreferencedBinPhotos(evicted, updated)
                    }
                }
            }.onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    // --- Site Work Photo Gallery ---
    fun addSitePhoto(
        siteId: Long,
        photoPath: String,
        caption: String,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching { repo.addSitePhoto(siteId, photoPath, caption) }
                .onSuccess { id -> if (id > 0L) onDone() else onError() }
                .onFailure { onError() }
        }
    }

    fun deleteSitePhoto(
        photo: SitePhotoEntity,
        onError: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runSuspendCatching {
                val snap = _uiState.value
                val s = stringsFor(snap.lang)
                val obj = org.json.JSONObject().apply {
                    put("siteId", photo.siteId)
                    put("photoPath", photo.photoPath)
                    put("caption", photo.caption)
                    put("takenAt", photo.takenAt)
                }
                repo.deleteSitePhoto(photo, deletePhotoFile = false)
                val siteLbl = snap.siteName(photo.siteId, s)
                val item = RecycleBinItem(
                    id = "photo_${photo.id}_${System.currentTimeMillis()}",
                    kind = "SITE_PHOTO",
                    title = photo.caption.ifBlank { s.workPhotos },
                    subtitle = "$siteLbl • ${DateUtil.formatShortDateFromMs(photo.takenAt)}",
                    payloadJson = obj.toString()
                )
                val (evicted, updated) = synchronized(tagLock) {
                    prunePinnedPhotoPrefLocked(photo.id)
                    val before = prefs.getRecycleBin()
                    val after = prefs.addRecycleBinItem(item)
                    _uiState.update { it.copy(recycleBinItems = after) }
                    val afterIds = after.map { it.id }.toSet()
                    before.filterNot { it.id in afterIds } to after
                }
                if (evicted.isNotEmpty()) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        deleteUnreferencedBinPhotos(evicted, updated)
                    }
                }
            }.onSuccess { onDone() }
                .onFailure { onError() }
        }
    }

    fun restoreRecycleItem(
        item: RecycleBinItem,
        onDone: () -> Unit = {},
        onError: () -> Unit = {},
        onErrorMessage: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val lang = _uiState.value.lang
            val isHi = lang == AppLang.HI
            val res = runSuspendCatching {
                val obj = org.json.JSONObject(item.payloadJson)
                when (item.kind) {
                    "PAYMENT" -> {
                        val siteId = obj.getLong("siteId")
                        if (repo.db.siteDao().getById(siteId) == null) {
                            throw IllegalStateException(
                                if (isHi) "साइट डिलीट हो चुकी है — यह पेमेंट वापस नहीं लाया जा सकता।"
                                else "Site was deleted — cannot restore this payment."
                            )
                        }
                        val workerId = if (!obj.isNull("workerId")) obj.optLong("workerId").takeIf { it > 0L } else null
                        if (workerId != null && repo.db.workerDao().getById(workerId) == null) {
                            throw IllegalStateException(
                                if (isHi) "वर्कर डिलीट हो चुका है — यह पेमेंट वापस नहीं लाया जा सकता।"
                                else "Worker was deleted — cannot restore this payment."
                            )
                        }
                        val rawReceipt = obj.optString("receiptPhotoPath").takeIf { it.isNotBlank() }
                        val receipt = rawReceipt?.takeIf { PhotoStore.resolveFile(app, it) != null }
                        val savedId = repo.savePayment(
                            PaymentEntity(
                                siteId = siteId,
                                workerId = workerId,
                                direction = obj.optString("direction", PaymentDirection.OUT),
                                category = obj.optString("category", PaymentCategory.FOOD_MISC),
                                amountPaise = obj.getLong("amountPaise"),
                                mode = obj.optString("mode", PaymentMode.CASH),
                                partyName = obj.optString("partyName"),
                                partyNumber = obj.optString("partyNumber"),
                                paidByTag = obj.optString("paidByTag", "Self"),
                                refNote = obj.optString("refNote"),
                                receiptPhotoPath = receipt,
                                date = obj.optString("date", DateUtil.todayIso())
                            )
                        )
                        if (savedId <= 0L) {
                            throw IllegalStateException(stringsFor(lang).actionFailed)
                        }
                    }
                    "SITE_PHOTO" -> {
                        val siteId = obj.getLong("siteId")
                        if (repo.db.siteDao().getById(siteId) == null) {
                            throw IllegalStateException(
                                if (isHi) "साइट डिलीट हो चुकी है — यह फ़ोटो वापस नहीं लाई जा सकती।"
                                else "Site was deleted — cannot restore this photo."
                            )
                        }
                        val photoPath = obj.getString("photoPath")
                        if (PhotoStore.resolveFile(app, photoPath) == null) {
                            throw IllegalStateException(
                                if (isHi) "फ़ोटो फ़ाइल फ़ोन से हट चुकी है — वापस नहीं लाई जा सकती।"
                                else "Photo file is missing — cannot restore."
                            )
                        }
                        val takenAt = obj.optLong("takenAt", System.currentTimeMillis()).takeIf { it > 0L }
                            ?: System.currentTimeMillis()
                        val insertedId = repo.db.sitePhotoDao().insert(
                            SitePhotoEntity(
                                siteId = siteId,
                                photoPath = photoPath,
                                caption = obj.optString("caption").trim(),
                                takenAt = takenAt
                            )
                        )
                        if (insertedId <= 0L) {
                            throw IllegalStateException(stringsFor(lang).actionFailed)
                        }
                    }
                    else -> {
                        throw IllegalStateException(stringsFor(lang).actionFailed)
                    }
                }
                synchronized(tagLock) {
                    val updated = prefs.removeRecycleBinItem(item.id)
                    _uiState.update { it.copy(recycleBinItems = updated) }
                }
            }
            res.onSuccess { onDone() }
                .onFailure { err ->
                    Log.w("KarkhanaViewModel", "Recycle bin restore failed", err)
                    val msg = (err as? IllegalStateException)?.message?.takeIf { it.isNotBlank() }
                    if (msg != null && onErrorMessage != null) onErrorMessage(msg) else onError()
                }
        }
    }

    fun clearRecycleBin() {
        val removed = synchronized(tagLock) {
            val before = prefs.getRecycleBin()
            val updated = prefs.clearRecycleBin()
            _uiState.update { it.copy(recycleBinItems = updated) }
            before
        }
        if (removed.isNotEmpty()) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                deleteUnreferencedBinPhotos(removed, emptyList())
            }
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(onResult: (Boolean, java.io.File?) -> Unit) {
        viewModelScope.launch {
            if (!backupMutex.tryLock()) {
                onResult(false, null)
                return@launch
            }
            _uiState.update { it.copy(isExportingBackup = true) }
            try {
                val res = runSuspendCatching { BackupManager.exportBackupZip(app, app.database) }
                if (res.isSuccess) {
                    val now = System.currentTimeMillis()
                    prefs.setLastBackupMs(now)
                    _uiState.update { it.copy(lastBackupMs = now) }
                    onResult(true, res.getOrNull())
                } else {
                    Log.w("KarkhanaViewModel", "Backup export failed", res.exceptionOrNull())
                    onResult(false, null)
                }
            } finally {
                _uiState.update { it.copy(isExportingBackup = false) }
                backupMutex.unlock()
            }
        }
    }

    fun restoreBackup(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (!backupMutex.tryLock()) {
                onResult(false)
                return@launch
            }
            _uiState.update { it.copy(isRestoringBackup = true) }
            var ok = false
            try {
                collectJob?.cancel()
                collectJob = null
                ok = runSuspendCatching { BackupManager.restoreFromZipUri(app, uri) }
                    .onFailure { Log.w("KarkhanaViewModel", "Backup restore failed", it) }
                    .getOrDefault(false)
            } finally {
                refreshPrefsIntoState()
                attachFlows()
                _uiState.update { it.copy(isRestoringBackup = false) }
                backupMutex.unlock()
            }
            onResult(ok)
        }
    }
}
