package com.karkhana.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.*
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.AppLang
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.AnimatedMoneyText
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.ui.theme.Motion
import com.karkhana.app.ui.theme.bentoPress
import com.karkhana.app.ui.theme.doubleTapAction
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil
import com.karkhana.app.util.ReportExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteDetailScreen(
    siteId: Long,
    initialTab: Int = 0,
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit,
    onOpenWorker: (Long) -> Unit,
    onOpenMachine: (Long) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var deleting by remember { mutableStateOf(false) }

    val site = state.sites.firstOrNull { it.id == siteId }
    if (site == null) {
        Scaffold(containerColor = KarkhanaColors.SurfaceBg, topBar = { KarkhanaTopBar(title = s.sites, onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                if (!deleting && state.isLoaded) Text(s.notFound)
                else CircularProgressIndicator()
            }
        }
        return
    }

    // Bug fix: open Godown on tab 0 (Machines), honor deep-linked initialTab for real sites!
    var selectedTab by rememberSaveable(siteId, initialTab) { mutableIntStateOf(if (site.isGodown) 0 else initialTab) }
    var attDate by rememberSaveable(siteId) { mutableStateOf(DateUtil.todayIso()) }
    var showAttDatePicker by rememberSaveable { mutableStateOf(false) }

    var showAddWorker by rememberSaveable { mutableStateOf(false) }
    var showCreateNewWorker by rememberSaveable { mutableStateOf(false) }
    var showQuickTempWorker by rememberSaveable { mutableStateOf(false) }
    var showTempWorkers by rememberSaveable { mutableStateOf(false) }
    var showAddMachine by rememberSaveable { mutableStateOf(false) }
    var moveTargetMachineId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddConsumable by rememberSaveable { mutableStateOf(false) }
    var logConsumableId by rememberSaveable { mutableStateOf<Long?>(null) }
    var logConsumableDir by rememberSaveable { mutableStateOf(ConsumableDirection.ADDED) }
    var deleteConsumableId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddPayment by rememberSaveable { mutableStateOf(false) }
    var editPaymentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var duplicatePaymentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var hideHisabMoney by rememberSaveable { mutableStateOf(false) }
    var billsOnly by rememberSaveable { mutableStateOf(false) }
    var viewingBillPaymentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showEditSite by rememberSaveable { mutableStateOf(false) }
    var showDeleteSite by rememberSaveable { mutableStateOf(false) }
    var showAddSitePhoto by rememberSaveable { mutableStateOf(false) }
    var viewingSitePhotoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var exporting by remember { mutableStateOf(false) }

    val workersListState = rememberLazyListState()
    val machinesListState = rememberLazyListState()
    val hisabListState = rememberLazyListState()
    val infoListState = rememberLazyListState()

    val siteWorkers = remember(state.workers, siteId) { state.workers.filter { it.currentSiteId == siteId } }
    val siteMachines = remember(state.machines, siteId) { state.machines.filter { it.currentSiteId == siteId } }
    val sitePhotos = remember(state.sitePhotos, siteId) { state.sitePhotos.filter { it.siteId == siteId } }
    val siteConsumables = remember(state.consumables, state.consumableLogs, siteId) {
        state.consumables.filter { it.siteId == siteId }.map { it to state.consumableBalance(it.id) }
    }
    val sitePayments = remember(state.payments, siteId) { state.payments.filter { it.siteId == siteId } }
    val siteBillPayments = remember(sitePayments) { sitePayments.filter { !it.receiptPhotoPath.isNullOrBlank() } }
    val fin = remember(state.attendance, state.payments, siteId) { vm.siteFinancials(siteId, state) }
    val ledgerByWorker = remember(state.attendance, state.payments, siteWorkers) {
        siteWorkers.associate { it.id to vm.workerLedger(it.id, null, state) }
    }

    val tabs = if (site.isGodown) {
        listOf(s.machines, s.info)
    } else {
        listOf(s.workers, s.machines, s.hisab, s.info)
    }
    val effectiveTab = selectedTab.coerceIn(0, tabs.lastIndex)
    val infoTabIndex = tabs.lastIndex
    val activeListState = when {
        site.isGodown -> if (effectiveTab == 0) machinesListState else infoListState
        effectiveTab == 0 -> workersListState
        effectiveTab == 1 -> machinesListState
        effectiveTab == 2 -> hisabListState
        else -> infoListState
    }
    val fabExpanded by remember(activeListState) {
        derivedStateOf {
            activeListState.firstVisibleItemIndex == 0 && activeListState.firstVisibleItemScrollOffset < 80
        }
    }

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                KarkhanaTopBar(
                    title = if (site.isGodown) s.godown else site.name,
                    subtitle = if (site.isGodown) "${siteMachines.size} ${s.machines}" else site.workType.ifBlank { site.location },
                    onBack = onBack,
                    actions = {
                        if (!site.isGodown) {
                            IconButton(onClick = { showEditSite = true }, modifier = Modifier.size(48.dp)) {
                                Icon(AppIcons.Edit, s.editSite, tint = KarkhanaColors.Slate900)
                            }
                        }
                    }
                )
                if (!site.isGodown) {
                    val (hdrLabel, hdrFg, hdrBg) = siteStatusStyle(site.status, s)
                    val elapsedDays = DateUtil.daysElapsed(site.createdAt)
                    val elapsedText = if (elapsedDays == 0) s.dayOne
                        else "${DateUtil.formatShortDateFromMs(site.createdAt)} • $elapsedDays ${s.daysRunningSuffix}"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(KarkhanaColors.SurfaceBg)
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(hdrLabel, hdrFg, hdrBg)
                        Text(
                            elapsedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = KarkhanaColors.Slate600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedTab = infoTabIndex },
                            contentAlignment = Alignment.Center
                        ) {
                            StatusPill(
                                label = "${sitePhotos.size} ${s.photosLabel}",
                                textColor = KarkhanaColors.Blue700,
                                bgColor = KarkhanaColors.Blue100,
                                icon = AppIcons.Gallery
                            )
                        }
                    }
                }
                BentoSegmentedTabs(
                    tabs = tabs,
                    selectedIndex = effectiveTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier
                        .background(KarkhanaColors.SurfaceBg)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        },
        floatingActionButton = {
            val fabConfig: Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>? = when {
                site.isGodown && effectiveTab == 0 -> Triple(s.addMachine, AppIcons.Add) { showAddMachine = true }
                !site.isGodown && effectiveTab == 0 -> Triple(s.addWorker, AppIcons.Add) { showAddWorker = true }
                !site.isGodown && effectiveTab == 1 -> Triple(s.addMachine, AppIcons.Add) { showAddMachine = true }
                !site.isGodown && effectiveTab == 2 -> Triple(s.addPayment, AppIcons.Add) { showAddPayment = true }
                !site.isGodown && effectiveTab == 3 -> Triple(s.addWorkPhoto, AppIcons.Camera) { showAddSitePhoto = true }
                else -> null
            }
            fabConfig?.let { (label, icon, act) ->
                ExtendedFloatingActionButton(
                    onClick = act,
                    expanded = fabExpanded,
                    shape = RoundedCornerShape(999.dp),
                    containerColor = KarkhanaColors.Lime,
                    contentColor = KarkhanaColors.OnLime,
                    icon = { Icon(icon, label) },
                    text = { Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    ) { padding ->
        val contentTabKey = if (site.isGodown) (if (effectiveTab == 0) "machines" else "info")
        else when (effectiveTab) {
            0 -> "workers"
            1 -> "machines"
            2 -> "hisab"
            else -> "info"
        }

        AnimatedContent(
            targetState = contentTabKey,
            transitionSpec = {
                fadeIn(Motion.quickTween()) togetherWith fadeOut(Motion.quickTween())
            },
            label = "siteTabContent"
        ) { tabKey ->
        when (tabKey) {
            // ==================== TAB 1: WORKERS & 1-TAP ATTENDANCE ====================
            "workers" -> {
                val attByWorker = remember(state.attendance, attDate) {
                    state.attendance.filter { it.date == attDate }.associateBy { it.workerId }
                }
                val tempWorkers = remember(siteWorkers, state.tempWorkerIds) { siteWorkers.filter { state.isTempWorker(it.id) } }
                val regularWorkers = remember(siteWorkers, state.tempWorkerIds) { siteWorkers.filterNot { state.isTempWorker(it.id) } }
                val displayedWorkers = if (showTempWorkers || regularWorkers.isEmpty()) siteWorkers else regularWorkers
                LazyColumn(
                    state = workersListState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val isHi = state.lang == AppLang.HI
                        val todayIso = DateUtil.todayIso()
                        val view = LocalView.current
                        val dateHaptic = LocalHapticFeedback.current
                        val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
                        var swipeAccumX by remember { mutableFloatStateOf(0f) }
                        var swipeAccumY by remember { mutableFloatStateOf(0f) }
                        var swipeFired by remember { mutableStateOf(false) }
                        var scrubberEndDate by rememberSaveable(siteId) { mutableStateOf(todayIso) }
                        LaunchedEffect(attDate, todayIso) {
                            if (scrubberEndDate > todayIso) {
                                scrubberEndDate = todayIso
                            }
                            val windowStart = DateUtil.shiftDateIso(scrubberEndDate, -6)
                            if (attDate > scrubberEndDate) {
                                scrubberEndDate = if (attDate <= todayIso) attDate else todayIso
                            } else if (attDate < windowStart) {
                                val shifted = DateUtil.shiftDateIso(attDate, 6)
                                scrubberEndDate = if (shifted <= todayIso) shifted else todayIso
                            }
                        }
                        val windowDays = remember(scrubberEndDate) {
                            (6 downTo 0).map { offset -> DateUtil.shiftDateIso(scrubberEndDate, -offset) }
                        }
                        val displayedWorkerIds = remember(displayedWorkers) {
                            displayedWorkers.map { it.id }.toSet()
                        }
                        val attStatusByDay = remember(state.attendance, displayedWorkerIds, windowDays) {
                            val daySet = windowDays.toSet()
                            val grouped = state.attendance
                                .filter { it.date in daySet && it.workerId in displayedWorkerIds }
                                .groupBy { it.date }
                            windowDays.associateWith { day ->
                                val recs = grouped[day].orEmpty()
                                when {
                                    recs.any { it.status == AttendanceStatus.PRESENT } -> AttendanceStatus.PRESENT
                                    recs.any { it.status == AttendanceStatus.HALF_DAY } -> AttendanceStatus.HALF_DAY
                                    recs.isNotEmpty() -> AttendanceStatus.ABSENT
                                    else -> null
                                }
                            }
                        }
                        val currentAttDate by rememberUpdatedState(attDate)
                        val currentTodayIso by rememberUpdatedState(todayIso)
                        var scrubberWidthPx by remember { mutableIntStateOf(0) }
                        val pCount = displayedWorkers.count { attByWorker[it.id]?.status == AttendanceStatus.PRESENT }
                        val hCount = displayedWorkers.count { attByWorker[it.id]?.status == AttendanceStatus.HALF_DAY }
                        val attSummaryDesc = "${s.present}: $pCount, ${s.halfDay}: $hCount, ${displayedWorkers.size}"
                        fun tickCrisp() {
                            val ok = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (!ok) dateHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        KarkhanaCard(contentPadding = 10.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(attDate, swipeThresholdPx) {
                                        detectHorizontalDragGestures(
                                            onDragStart = {
                                                swipeAccumX = 0f
                                                swipeAccumY = 0f
                                                swipeFired = false
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                if (swipeFired) return@detectHorizontalDragGestures
                                                val dy = change.position.y - change.previousPosition.y
                                                swipeAccumX += dragAmount
                                                swipeAccumY += abs(dy)
                                                if (abs(swipeAccumX) > swipeThresholdPx && abs(swipeAccumX) > swipeAccumY * 1.2f) {
                                                    swipeFired = true
                                                    if (swipeAccumX > 0f) {
                                                        tickCrisp()
                                                        attDate = DateUtil.shiftDateIso(attDate, -1)
                                                    } else {
                                                        val next = DateUtil.shiftDateIso(attDate, 1)
                                                        if (next <= currentTodayIso) {
                                                            tickCrisp()
                                                            attDate = next
                                                        } else {
                                                            dateHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            scope.launch {
                                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                                snackbarHostState.showSnackbar(s.futureAttendanceBlocked)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        tickCrisp()
                                        attDate = DateUtil.shiftDateIso(attDate, -1)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(AppIcons.ChevronLeft, s.prev)
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showAttDatePicker = true }
                                        .padding(vertical = 4.dp, horizontal = 6.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AnimatedContent(
                                        targetState = attDate,
                                        transitionSpec = {
                                            val dir = if (targetState > initialState) 1 else -1
                                            (slideInHorizontally(Motion.quickTween()) { it / 3 * dir } + fadeIn(Motion.quickTween())) togetherWith
                                                (slideOutHorizontally(Motion.quickTween()) { -it / 3 * dir } + fadeOut(Motion.quickTween()))
                                        },
                                        label = "attDateSlide"
                                    ) { d ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(AppIcons.Calendar, s.selectDate, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                                            Text(
                                                when (d) {
                                                    todayIso -> "${s.today} • ${DateUtil.formatShort(d)}"
                                                    DateUtil.yesterdayIso() -> "${s.yesterday} • ${DateUtil.formatShort(d)}"
                                                    else -> DateUtil.formatDisplay(d)
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        "${s.presentShort}: $pCount  •  ${s.halfShort}: $hCount  /  ${displayedWorkers.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KarkhanaColors.Slate600,
                                        modifier = Modifier.semantics { contentDescription = attSummaryDesc }
                                    )
                                    if (UiValidators.isFutureIsoDate(attDate)) {
                                        Text(
                                            s.futureDateWarn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KarkhanaColors.Amber700
                                        )
                                    }
                                }
                                val isTodayOrFuture = attDate >= todayIso
                                IconButton(
                                    onClick = {
                                        val next = DateUtil.shiftDateIso(attDate, 1)
                                        if (next <= todayIso) {
                                            tickCrisp()
                                            attDate = next
                                        }
                                    },
                                    enabled = !isTodayOrFuture,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        AppIcons.ChevronRight,
                                        s.next,
                                        tint = if (isTodayOrFuture) KarkhanaColors.Slate300 else KarkhanaColors.Slate900
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            // Continuous 7-day horizontal scrubber: tap or slide thumb smoothly across days
                            Surface(
                                color = KarkhanaColors.SubtleBg,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, KarkhanaColors.Slate200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                        .selectableGroup()
                                        .onSizeChanged { scrubberWidthPx = it.width }
                                        .pointerInput(windowDays, scrubberWidthPx) {
                                            if (scrubberWidthPx <= 0) return@pointerInput
                                            fun pickAt(x: Float) {
                                                val idx = ((x / scrubberWidthPx.toFloat()) * windowDays.size)
                                                    .toInt()
                                                    .coerceIn(0, windowDays.lastIndex)
                                                val candidate = windowDays[idx]
                                                if (candidate != currentAttDate && candidate <= currentTodayIso) {
                                                    tickCrisp()
                                                    attDate = candidate
                                                }
                                            }
                                            detectHorizontalDragGestures(
                                                onDragStart = { offset -> pickAt(offset.x) },
                                                onHorizontalDrag = { change, _ ->
                                                    change.consume()
                                                    pickAt(change.position.x)
                                                }
                                            )
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    windowDays.forEach { day ->
                                        val isSel = day == attDate
                                        val dayNum = DateUtil.dayNumber(day)?.toString() ?: day.takeLast(2)
                                        val wkLabel = DateUtil.shortWeekday(day, isHi)
                                        val dayStatus = attStatusByDay[day]
                                        val pillBg by animateColorAsState(
                                            targetValue = if (isSel) KarkhanaColors.Lime else Color.Transparent,
                                            animationSpec = Motion.quickTween(),
                                            label = "scrubBg"
                                        )
                                        val dayFg = if (isSel) KarkhanaColors.OnLime else KarkhanaColors.Slate900
                                        val wkFg = if (isSel) KarkhanaColors.OnLime else KarkhanaColors.Slate600
                                        val dotColor = when (dayStatus) {
                                            AttendanceStatus.PRESENT -> if (isSel) KarkhanaColors.OnLime else KarkhanaColors.Green700
                                            AttendanceStatus.HALF_DAY -> if (isSel) KarkhanaColors.OnLime else KarkhanaColors.Amber700
                                            AttendanceStatus.ABSENT -> if (isSel) KarkhanaColors.OnLime else KarkhanaColors.Red700
                                            else -> Color.Transparent
                                        }
                                        val dayDesc = when (day) {
                                            todayIso -> "${s.today}, ${DateUtil.formatDisplay(day)}"
                                            DateUtil.yesterdayIso() -> "${s.yesterday}, ${DateUtil.formatDisplay(day)}"
                                            else -> DateUtil.formatDisplay(day)
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(pillBg)
                                                .semantics {
                                                    role = Role.Tab
                                                    selected = isSel
                                                    contentDescription = dayDesc
                                                }
                                                .clickable {
                                                    if (day != attDate) {
                                                        tickCrisp()
                                                        attDate = day
                                                    }
                                                }
                                                .padding(vertical = 5.dp, horizontal = 2.dp)
                                        ) {
                                            Text(
                                                text = wkLabel,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                color = wkFg,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(1.dp))
                                            Text(
                                                text = dayNum,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                color = dayFg,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                    }
                                }
                            }
                            if (displayedWorkers.isNotEmpty()) {
                                val isFuture = UiValidators.isFutureIsoDate(attDate)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (attDate != DateUtil.todayIso()) {
                                        OutlinedButton(
                                            onClick = { attDate = DateUtil.todayIso() },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text(s.today, maxLines = 1) }
                                    }
                                    Button(
                                        onClick = {
                                            val capturedDate = attDate
                                            if (UiValidators.isFutureIsoDate(capturedDate)) {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.futureAttendanceBlocked)
                                                }
                                                return@Button
                                            }
                                            vm.markAllPresent(
                                                displayedWorkers, siteId, capturedDate,
                                                onError = {
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar(s.actionFailed)
                                                    }
                                                },
                                                onDoneWithPrevious = { changed ->
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = s.attendanceSaved,
                                                            actionLabel = if (changed.isNotEmpty()) s.undo else null,
                                                            duration = SnackbarDuration.Short
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            vm.undoMarkAllPresentSnapshots(changed, capturedDate)
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                        enabled = !isFuture && displayedWorkers.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KarkhanaColors.SelectedChipBg,
                                            contentColor = KarkhanaColors.SelectedChipText
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(AppIcons.Check, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.markAllPresent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    if (siteWorkers.isEmpty()) {
                        item {
                            EmptyState(AppIcons.Workers, s.noWorkersYet, s.addWorker) { showAddWorker = true }
                        }
                    } else {
                        if (tempWorkers.isNotEmpty()) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = showTempWorkers,
                                        onClick = { showTempWorkers = !showTempWorkers },
                                        label = { Text("${s.showTempWorkers} (${tempWorkers.size})") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        items(displayedWorkers, key = { it.id }) { worker ->
                            val att = attByWorker[worker.id]
                            val wage = state.latestWagePaise(worker.id)
                            val ledger = ledgerByWorker[worker.id] ?: com.karkhana.app.data.repository.WorkerLedgerSummary()
                            val isTemp = state.isTempWorker(worker.id)
                            KarkhanaCard(onClick = { onOpenWorker(worker.id) }, contentPadding = 12.dp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    LocalPhotoImage(
                                        photoPath = worker.photoPath,
                                        fallbackIcon = AppIcons.Person,
                                        modifier = Modifier.size(50.dp),
                                        isCircular = true
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(worker.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(if (isTemp) s.tempWorker else worker.roleTag, KarkhanaColors.Slate900, if (isTemp) KarkhanaColors.Amber100 else KarkhanaColors.Gray100)
                                            Text("${MoneyUtil.formatPaise(wage)}${s.perDay}", style = MaterialTheme.typography.labelMedium, color = KarkhanaColors.Slate600)
                                        }
                                        if (att != null && att.siteId != siteId) {
                                            Text(
                                                "${s.markedAt} ${state.siteName(att.siteId, s)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KarkhanaColors.Amber700,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(s.pendingLabel, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                        TabularMoneyText(
                                            MoneyUtil.formatPaise(ledger.balanceDuePaise),
                                            color = if (ledger.balanceDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Green700,
                                            fontSizeSp = 14
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                // 1-tap attendance pills (48dp+ thumb target, clear plain labels, no future dates)
                                val isSunlight = KarkhanaColors.HeroBg == Color.Black
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AttPill(
                                        label = s.presentPill,
                                        selected = att?.status == AttendanceStatus.PRESENT,
                                        activeBg = KarkhanaColors.Lime,
                                        activeFg = KarkhanaColors.OnLime,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val capturedDate = attDate
                                        if (UiValidators.isFutureIsoDate(capturedDate)) {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(s.futureAttendanceBlocked)
                                            }
                                            return@AttPill
                                        }
                                        vm.markAttendance(
                                            worker.id, siteId, capturedDate, AttendanceStatus.PRESENT,
                                            onError = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                }
                                            },
                                            onSavedWithUndo = { prev ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showSnackbar("${worker.name}: ${s.present}", actionLabel = s.undo, duration = SnackbarDuration.Short)
                                                    if (res == SnackbarResult.ActionPerformed) vm.undoAttendance(prev, worker.id, capturedDate)
                                                }
                                            }
                                        )
                                    }
                                    AttPill(
                                        label = "½ ${s.halfPill}",
                                        selected = att?.status == AttendanceStatus.HALF_DAY,
                                        activeBg = if (isSunlight) KarkhanaColors.Amber700 else Color(0xFFF59E0B),
                                        activeFg = if (isSunlight) Color.White else Color(0xFF141414),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val capturedDate = attDate
                                        if (UiValidators.isFutureIsoDate(capturedDate)) {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(s.futureAttendanceBlocked)
                                            }
                                            return@AttPill
                                        }
                                        vm.markAttendance(
                                            worker.id, siteId, capturedDate, AttendanceStatus.HALF_DAY,
                                            onError = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                }
                                            },
                                            onSavedWithUndo = { prev ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showSnackbar("${worker.name}: ${s.halfDay}", actionLabel = s.undo, duration = SnackbarDuration.Short)
                                                    if (res == SnackbarResult.ActionPerformed) vm.undoAttendance(prev, worker.id, capturedDate)
                                                }
                                            }
                                        )
                                    }
                                    AttPill(
                                        label = s.absentPill,
                                        selected = att?.status == AttendanceStatus.ABSENT,
                                        activeBg = KarkhanaColors.Vermilion,
                                        activeFg = if (isSunlight) Color.White else Color(0xFF141414),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val capturedDate = attDate
                                        if (UiValidators.isFutureIsoDate(capturedDate)) {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(s.futureAttendanceBlocked)
                                            }
                                            return@AttPill
                                        }
                                        vm.markAttendance(
                                            worker.id, siteId, capturedDate, AttendanceStatus.ABSENT,
                                            onError = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                }
                                            },
                                            onSavedWithUndo = { prev ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showSnackbar("${worker.name}: ${s.absent}", actionLabel = s.undo, duration = SnackbarDuration.Short)
                                                    if (res == SnackbarResult.ActionPerformed) vm.undoAttendance(prev, worker.id, capturedDate)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== TAB 2: MACHINES & CONSUMABLES ====================
            "machines" -> {
                LazyColumn(
                    state = machinesListState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("${s.machines} (${siteMachines.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (siteMachines.isEmpty()) {
                        item {
                            EmptyState(AppIcons.Wrench, s.noMachinesYet, s.addMachine) { showAddMachine = true }
                        }
                    } else {
                        items(siteMachines, key = { "m_${it.id}" }) { m ->
                            val (label, fg, bg) = machineStateStyle(m.state, s)
                            var showMachineMenu by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                KarkhanaCard(
                                    onClick = { onOpenMachine(m.id) },
                                    onLongClick = { showMachineMenu = true }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        LocalPhotoImage(
                                            photoPath = m.photoPath,
                                            fallbackIcon = AppIcons.Wrench,
                                            modifier = Modifier.size(60.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(m.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                listOf(m.typeTag, m.serialNo).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            StatusPill(label, fg, bg)
                                        }
                                        OutlinedButton(
                                            onClick = { moveTargetMachineId = m.id },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(AppIcons.Swap, s.moveMachine, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.moveShort, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMachineMenu,
                                    onDismissRequest = { showMachineMenu = false },
                                    containerColor = KarkhanaColors.CardWhite
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(s.moveMachine) },
                                        leadingIcon = { Icon(AppIcons.Swap, null, modifier = Modifier.size(18.dp)) },
                                        onClick = { showMachineMenu = false; moveTargetMachineId = m.id }
                                    )
                                    HorizontalDivider(color = KarkhanaColors.Slate200)
                                    MachineState.ALL.forEach { st ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (st == MachineState.OUT_OF_ORDER) s.flagBroken else machineStateLabel(st, s),
                                                    color = if (st == MachineState.OUT_OF_ORDER) KarkhanaColors.Red700 else KarkhanaColors.Slate900
                                                )
                                            },
                                            onClick = {
                                                showMachineMenu = false
                                                val stLbl = machineStateLabel(st, s)
                                                vm.updateMachineStateQuick(
                                                    m,
                                                    st,
                                                    onDone = {
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar("${m.name}: $stLbl")
                                                        }
                                                    },
                                                    onError = {
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(s.actionFailed)
                                                        }
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!site.isGodown) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    s.consumables,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { showAddConsumable = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.addConsumable, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        if (siteConsumables.isEmpty()) {
                            item {
                                Text(s.noConsumablesYet, style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            items(siteConsumables, key = { "c_${it.first.id}" }) { (item, triple) ->
                                val (added, used, left) = triple
                                val ratio = if (added > 0.0) (left / added).toFloat().coerceIn(0f, 1f) else 0f
                                KarkhanaCard(contentPadding = 16.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(6.dp))
                                            SegmentedBlockMeter(ratio = ratio, segments = 5)
                                        }
                                        IconButton(
                                            onClick = { deleteConsumableId = item.id },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(AppIcons.Delete, "${s.delete} ${item.name}", tint = KarkhanaColors.Slate500, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = KarkhanaColors.Slate200, thickness = 1.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.added, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                            TabularMoneyText("${MoneyUtil.formatQty(added)} ${item.unit}", fontSizeSp = 14)
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(s.used, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                            TabularMoneyText("${MoneyUtil.formatQty(used)} ${item.unit}", fontSizeSp = 14)
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                            Text(s.left, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                            TabularMoneyText(
                                                "${MoneyUtil.formatQty(left)} ${item.unit}",
                                                color = if (left <= 0.0) KarkhanaColors.Red700 else KarkhanaColors.Green700,
                                                fontSizeSp = 14,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                logConsumableId = item.id
                                                logConsumableDir = ConsumableDirection.ADDED
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("+ ${s.added}", color = KarkhanaColors.Green700, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                                        OutlinedButton(
                                            onClick = {
                                                logConsumableId = item.id
                                                logConsumableDir = ConsumableDirection.USED
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("− ${s.used}", color = KarkhanaColors.Red700, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== TAB 3: HISAB (MONEY & PAYMENT LABELS) ====================
            "hisab" -> {
                val displayedPayments = if (billsOnly) siteBillPayments else sitePayments
                val maskAmt: (String) -> String = { if (hideHisabMoney) "₹•••••" else it }
                LazyColumn(
                    state = hisabListState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        KarkhanaCard(
                            modifier = Modifier.doubleTapAction { hideHisabMoney = !hideHisabMoney },
                            bgColor = KarkhanaColors.HeroBg,
                            borderColor = KarkhanaColors.HeroBorder
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.profitLoss, style = MaterialTheme.typography.labelMedium, color = KarkhanaColors.HeroSubText)
                                    Text(
                                        if (hideHisabMoney) s.privacyHiddenHint else s.doubleTapToHide,
                                        fontSize = 12.sp,
                                        color = if (hideHisabMoney) KarkhanaColors.Lime else KarkhanaColors.HeroSubText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { hideHisabMoney = !hideHisabMoney },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    val eyeColor = if (hideHisabMoney) KarkhanaColors.Lime else KarkhanaColors.HeroSubText
                                    Canvas(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .semantics {
                                                contentDescription = if (hideHisabMoney) s.privacyHiddenHint else s.doubleTapToHide
                                            }
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                        val path = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(w * 0.08f, h * 0.5f)
                                            quadraticTo(w * 0.5f, h * 0.1f, w * 0.92f, h * 0.5f)
                                            quadraticTo(w * 0.5f, h * 0.9f, w * 0.08f, h * 0.5f)
                                            close()
                                        }
                                        drawPath(path, color = eyeColor, style = stroke)
                                        drawCircle(color = eyeColor, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
                                        if (hideHisabMoney) {
                                            drawLine(
                                                color = eyeColor,
                                                start = Offset(w * 0.18f, h * 0.82f),
                                                end = Offset(w * 0.82f, h * 0.18f),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }
                                }
                            }
                            AnimatedMoneyText(
                                maskAmt(MoneyUtil.formatPaise(fin.profitLossPaise, true)),
                                color = if (hideHisabMoney) KarkhanaColors.HeroSubText else if (fin.profitLossPaise >= 0) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                fontSizeSp = 28
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.paymentReceived, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TabularMoneyText(maskAmt(MoneyUtil.formatPaise(fin.returnsInPaise)), color = Color(0xFFDCFCE7), fontSizeSp = 16)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(s.totalSiteCost, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TabularMoneyText(maskAmt(MoneyUtil.formatPaise(fin.totalCommittedSpentPaise)), color = Color(0xFFFEF3C7), fontSizeSp = 16)
                                }
                            }
                        }
                    }

                    item {
                        KarkhanaCard(contentPadding = 14.dp) {
                            FinRow("1. ${s.spentOnWorkers}", maskAmt(MoneyUtil.formatPaise(fin.wagesEarnedPaise)), KarkhanaColors.Slate900, bold = true)
                            Text(
                                "${s.paidLabel}: ${maskAmt(MoneyUtil.formatPaise(fin.workerPaidPaise))}  •  ${s.stillToGive}: ${maskAmt(MoneyUtil.formatPaise(fin.workerPendingDuePaise))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fin.workerPendingDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Slate600,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            FinRow("2. ${s.spentOnMaterialMachines}", maskAmt(MoneyUtil.formatPaise(fin.otherExpensesPaise)), KarkhanaColors.Slate900, bold = true)
                            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = KarkhanaColors.Slate200)
                            FinRow("= ${s.totalSiteCost}", maskAmt(MoneyUtil.formatPaise(fin.totalCommittedSpentPaise)), KarkhanaColors.Red700, bold = true)
                            FinRow(s.paymentReceived, maskAmt(MoneyUtil.formatPaise(fin.returnsInPaise)), KarkhanaColors.Green700, bold = true)
                        }
                    }

                    if (siteBillPayments.isNotEmpty()) {
                        item {
                            KarkhanaCard(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${s.siteBills} (${siteBillPayments.size})", style = MaterialTheme.typography.titleSmall)
                                    FilterChip(
                                        selected = billsOnly,
                                        onClick = { billsOnly = !billsOnly },
                                        label = { Text(s.billsOnly) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(siteBillPayments, key = { it.id }) { bp ->
                                        Column(
                                            modifier = Modifier
                                                .width(74.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewingBillPaymentId = bp.id },
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            LocalPhotoImage(
                                                photoPath = bp.receiptPhotoPath,
                                                fallbackIcon = AppIcons.Gallery,
                                                modifier = Modifier.size(72.dp),
                                                sizePx = 220,
                                                contentDescription = bp.partyName.ifBlank { s.siteBills }
                                            )
                                            Text(
                                                maskAmt(MoneyUtil.formatPaise(bp.amountPaise)),
                                                fontSize = 12.sp,
                                                color = KarkhanaColors.Slate600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        KarkhanaCard(contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    s.shareSiteReport,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (exporting) return@OutlinedButton
                                        exporting = true
                                        scope.launch {
                                            runCatching {
                                                val file = ReportExporter.exportSiteReport(
                                                    context, site, fin, siteMachines,
                                                    state.siteConsumableBalances(siteId), sitePayments, ReportExporter.Format.PDF
                                                )
                                                ReportExporter.shareFile(context, file, "application/pdf", s.shareSiteReport)
                                            }.onSuccess { shared ->
                                                if (!shared) snackbarHostState.showSnackbar(s.shareError)
                                            }.onFailure { e ->
                                                if (e is CancellationException) throw e
                                                snackbarHostState.showSnackbar(s.shareError)
                                            }
                                            exporting = false
                                        }
                                    },
                                    enabled = !exporting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(AppIcons.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.sharePdf, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (exporting) return@OutlinedButton
                                        exporting = true
                                        scope.launch {
                                            runCatching {
                                                val file = ReportExporter.exportSiteReport(
                                                    context, site, fin, siteMachines,
                                                    state.siteConsumableBalances(siteId), sitePayments, ReportExporter.Format.PNG
                                                )
                                                ReportExporter.shareFile(context, file, "image/png", s.shareSiteReport)
                                            }.onSuccess { shared ->
                                                if (!shared) snackbarHostState.showSnackbar(s.shareError)
                                            }.onFailure { e ->
                                                if (e is CancellationException) throw e
                                                snackbarHostState.showSnackbar(s.shareError)
                                            }
                                            exporting = false
                                        }
                                    },
                                    enabled = !exporting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(AppIcons.Gallery, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.shareImage, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (displayedPayments.isEmpty()) {
                        item {
                            EmptyState(AppIcons.Rupee, s.noPaymentsYet, s.addPayment) { showAddPayment = true }
                        }
                    } else {
                        items(displayedPayments, key = { it.id }) { p ->
                            PaymentListCard(
                                p = p,
                                state = state,
                                onOpenWorker = onOpenWorker,
                                onEdit = { editPaymentId = p.id },
                                onDuplicate = { duplicatePaymentId = p.id },
                                onDelete = {
                                    vm.deletePayment(
                                        p,
                                        onDone = {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val res = snackbarHostState.showSnackbar(
                                                    message = s.movedToBin,
                                                    actionLabel = s.undo,
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    val binItem = vm.uiState.value.recycleBinItems
                                                        .firstOrNull { it.id.startsWith("pay_${p.id}_") }
                                                    if (binItem != null) {
                                                        vm.restoreRecycleItem(
                                                            binItem,
                                                            onError = {
                                                                scope.launch {
                                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onError = {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(s.actionFailed)
                                            }
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // ==================== TAB 4: INFO & WORK STATUS ====================
            else -> {
                val pinnedPhotos = remember(sitePhotos, state.pinnedPhotoIds) { sitePhotos.filter { state.isPhotoPinned(it.id) } }
                LazyColumn(
                    state = infoListState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, if (site.isGodown) 40.dp else 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        KarkhanaCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                LocalPhotoImage(
                                    photoPath = site.photoPath,
                                    fallbackIcon = if (site.isGodown) AppIcons.Warehouse else AppIcons.Site,
                                    modifier = Modifier.size(72.dp),
                                    sizePx = 320,
                                    contentDescription = if (site.isGodown) s.godown else site.name
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(if (site.isGodown) s.godown else site.name, style = MaterialTheme.typography.titleLarge)
                                    val (lbl, fg, bg) = siteStatusStyle(site.status, s)
                                    StatusPill(lbl, fg, bg)
                                    if (!site.isGodown) {
                                        val dCount = DateUtil.daysElapsed(site.createdAt)
                                        Text(
                                            if (dCount == 0) s.dayOne
                                            else "${s.startedLabel} ${DateUtil.formatDateTime(site.createdAt)} • $dCount ${s.daysRunningSuffix}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KarkhanaColors.Slate600
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            if (site.workType.isNotBlank()) InfoRow(s.workType, site.workType)
                            if (site.location.isNotBlank()) InfoRow(s.location, site.location)
                            if (site.clientName.isNotBlank()) InfoRow(s.clientName, site.clientName)
                            if (site.clientPhone.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${site.clientPhone}"))
                                                context.startActivity(intent)
                                            }
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(s.clientPhone, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(AppIcons.Phone, null, tint = KarkhanaColors.Blue700, modifier = Modifier.size(16.dp))
                                        Text(site.clientPhone, style = MaterialTheme.typography.bodyLarge, color = KarkhanaColors.Blue700)
                                    }
                                }
                            }
                            if (site.notes.isNotBlank()) InfoRow(s.notes, site.notes)
                        }
                    }
                    if (!site.isGodown && pinnedPhotos.isNotEmpty()) {
                        item {
                            KarkhanaCard(contentPadding = 12.dp, borderColor = KarkhanaColors.Slate200) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.pinnedDrawings} (${pinnedPhotos.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(s.pinnedBadge, KarkhanaColors.OnLime, KarkhanaColors.Lime)
                                }
                                Spacer(Modifier.height(8.dp))
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(pinnedPhotos, key = { "pin_${it.id}" }) { sp ->
                                        Column(
                                            modifier = Modifier
                                                .width(86.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewingSitePhotoId = sp.id }
                                        ) {
                                            LocalPhotoImage(
                                                photoPath = sp.photoPath,
                                                fallbackIcon = AppIcons.Gallery,
                                                modifier = Modifier.size(86.dp),
                                                sizePx = 280,
                                                contentDescription = sp.caption.ifBlank { s.pinnedDrawings }
                                            )
                                            if (sp.caption.isNotBlank()) {
                                                Text(
                                                    sp.caption,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = KarkhanaColors.Slate600,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!site.isGodown) {
                        item {
                            KarkhanaCard(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${s.workPhotos} (${sitePhotos.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { showAddSitePhoto = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(AppIcons.Camera, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.addWorkPhoto, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (sitePhotos.isEmpty()) {
                                    Text(
                                        s.noPhotosYet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KarkhanaColors.Slate600,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                } else {
                                    Spacer(Modifier.height(6.dp))
                                    sitePhotos.chunked(3).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEach { sp ->
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { viewingSitePhotoId = sp.id }
                                                ) {
                                                    LocalPhotoImage(
                                                        photoPath = sp.photoPath,
                                                        fallbackIcon = AppIcons.Gallery,
                                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                                        sizePx = 320,
                                                        contentDescription = sp.caption.ifBlank { s.workPhotos }
                                                    )
                                                    if (sp.caption.isNotBlank()) {
                                                        Text(
                                                            sp.caption,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = KarkhanaColors.Slate600,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(3 - rowItems.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            KarkhanaCard(contentPadding = 12.dp) {
                                Text(s.changeStatus, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(8.dp))
                                ChipSelectRow(
                                    items = SiteStatus.ALL,
                                    selected = site.status,
                                    labelMapper = { siteStatusLabel(it, s) },
                                    onSelect = { newSt ->
                                        val lbl = siteStatusLabel(newSt, s)
                                        vm.saveSite(
                                            site.copy(status = newSt),
                                            onDone = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar("${site.name}: $lbl")
                                                }
                                            },
                                            onError = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                }
                                            }
                                        )
                                    }
                                )
                            }
                        }
                        item {
                            val isArchived = site.status == SiteStatus.ARCHIVED
                            OutlinedButton(
                                onClick = {
                                    vm.setSiteArchived(
                                        site = site,
                                        archived = !isArchived,
                                        onDone = {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(if (isArchived) s.siteRestoredMsg else s.siteArchivedMsg)
                                            }
                                        },
                                        onError = {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(s.actionFailed)
                                            }
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(if (isArchived) AppIcons.Restore else AppIcons.Box, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isArchived) s.restoreSite else s.archiveSite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { showDeleteSite = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KarkhanaColors.Red700)
                            ) {
                                Icon(AppIcons.Delete, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${site.name} — ${s.delete}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showAttDatePicker) {
        KarkhanaDatePickerDialog(
            initialDateIso = attDate,
            disallowFuture = true,
            onPicked = { attDate = it },
            onDismiss = { showAttDatePicker = false }
        )
    }

    // Bottom sheets
    if (showAddWorker) {
        AddWorkerToSiteSheet(
            siteId = siteId,
            state = state,
            onCreateNew = { showCreateNewWorker = true },
            onQuickTemp = { showQuickTempWorker = true },
            onPickExisting = { worker ->
                vm.assignWorkerToSite(
                    worker,
                    siteId,
                    onDone = {
                        showAddWorker = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("${worker.name} → ${site.name}")
                        }
                    },
                    onError = {
                        showAddWorker = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showAddWorker = false }
        )
    }
    if (showQuickTempWorker) {
        QuickTempWorkerSheet(
            onSave = { name, wagePaise, paidNow ->
                vm.addQuickTempWorker(
                    siteId = siteId,
                    name = name,
                    dailyWagePaise = wagePaise,
                    paidCashToday = paidNow,
                    onDone = {
                        showQuickTempWorker = false
                        showTempWorkers = true
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("$name (${s.tempWorker}) → ${site.name}")
                        }
                    },
                    onError = {
                        showQuickTempWorker = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showQuickTempWorker = false }
        )
    }
    if (showCreateNewWorker) {
        WorkerFormSheet(
            existing = null, state = state, defaultSiteId = siteId,
            onSave = { name, phone, role, photo, sid, wage, eff ->
                vm.saveWorker(
                    null, name, phone, role, photo, sid, wage, eff,
                    onDone = { showCreateNewWorker = false },
                    onError = {
                        showCreateNewWorker = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showCreateNewWorker = false }
        )
    }
    if (showAddMachine) {
        MachineFormSheet(
            existing = null, state = state, defaultSiteId = siteId,
            onSave = { name, type, serial, st, loc, photo, notes ->
                vm.saveMachine(
                    null, name, type, serial, st, loc, photo, notes,
                    onDone = { showAddMachine = false },
                    onError = {
                        showAddMachine = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showAddMachine = false }
        )
    }
    val moveMachineTarget = moveTargetMachineId?.let { id -> state.machines.firstOrNull { it.id == id } }
    LaunchedEffect(moveTargetMachineId, moveMachineTarget) {
        if (moveTargetMachineId != null && moveMachineTarget == null) moveTargetMachineId = null
    }
    if (moveMachineTarget != null) {
        MoveMachineSheet(
            machine = moveMachineTarget, state = state,
            onMove = { to, st, note, photo ->
                vm.moveMachine(
                    moveMachineTarget, to, st, note, photo,
                    onDone = { moveTargetMachineId = null },
                    onError = {
                        moveTargetMachineId = null
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { moveTargetMachineId = null }
        )
    }
    if (showAddConsumable) {
        AddConsumableSheet(
            state = state,
            onSave = { name, unit, qty, cost, mode, party, num, paidBy ->
                vm.addConsumable(
                    siteId, name, unit, qty, cost, mode, party, num, paidBy,
                    onDone = { showAddConsumable = false },
                    onError = {
                        showAddConsumable = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showAddConsumable = false }
        )
    }
    val logConsumableTarget = logConsumableId?.let { cid -> state.consumables.firstOrNull { it.id == cid } }
    LaunchedEffect(logConsumableId, logConsumableTarget) {
        if (logConsumableId != null && logConsumableTarget == null) logConsumableId = null
    }
    if (logConsumableTarget != null) {
        val stockLeft = state.consumableBalance(logConsumableTarget.id).third
        ConsumableLogSheet(
            consumable = logConsumableTarget,
            direction = logConsumableDir,
            state = state,
            currentStockLeft = stockLeft,
            onSave = { qty, note, cost, mode, party, num, paidBy ->
                vm.logConsumable(
                    logConsumableTarget, logConsumableDir, qty, note, cost, mode, party, num, paidBy,
                    onDone = { logConsumableId = null },
                    onError = {
                        logConsumableId = null
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { logConsumableId = null }
        )
    }
    val deleteConsumableTarget = deleteConsumableId?.let { cid -> state.consumables.firstOrNull { it.id == cid } }
    LaunchedEffect(deleteConsumableId, deleteConsumableTarget) {
        if (deleteConsumableId != null && deleteConsumableTarget == null) deleteConsumableId = null
    }
    if (deleteConsumableTarget != null) {
        ConfirmDeleteDialog(
            title = s.delete,
            message = "${s.confirmDelete} (${deleteConsumableTarget.name})",
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            onConfirm = {
                deleteConsumableId = null
                vm.deleteConsumable(
                    deleteConsumableTarget,
                    onDone = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("${deleteConsumableTarget.name} — ${s.delete}")
                        }
                    },
                    onError = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { deleteConsumableId = null }
        )
    }
    if (showAddPayment) {
        PaymentFormSheet(
            state = state, defaultSiteId = siteId,
            onSave = { p ->
                vm.savePayment(
                    p,
                    onDone = { showAddPayment = false },
                    onError = {
                        showAddPayment = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showAddPayment = false }
        )
    }
    val editPaymentTarget = editPaymentId?.let { pid -> state.payments.firstOrNull { it.id == pid } }
    LaunchedEffect(editPaymentId, editPaymentTarget) {
        if (editPaymentId != null && editPaymentTarget == null) editPaymentId = null
    }
    if (editPaymentTarget != null) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = editPaymentTarget.siteId,
            defaultWorkerId = editPaymentTarget.workerId,
            existing = editPaymentTarget,
            onSave = { updated ->
                vm.savePayment(
                    updated,
                    onDone = { editPaymentId = null },
                    onError = {
                        editPaymentId = null
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { editPaymentId = null }
        )
    }
    val duplicatePaymentTarget = duplicatePaymentId?.let { pid -> state.payments.firstOrNull { it.id == pid } }
    LaunchedEffect(duplicatePaymentId, duplicatePaymentTarget) {
        if (duplicatePaymentId != null && duplicatePaymentTarget == null) duplicatePaymentId = null
    }
    if (duplicatePaymentTarget != null) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = duplicatePaymentTarget.siteId,
            defaultWorkerId = duplicatePaymentTarget.workerId,
            duplicateFrom = duplicatePaymentTarget,
            onSave = { copy ->
                vm.savePayment(
                    copy,
                    onDone = { duplicatePaymentId = null },
                    onError = {
                        duplicatePaymentId = null
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { duplicatePaymentId = null }
        )
    }
    if (showEditSite) {
        SiteFormSheet(
            existing = site,
            onSave = { updated ->
                vm.saveSite(
                    updated,
                    onDone = { showEditSite = false },
                    onError = {
                        showEditSite = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showEditSite = false }
        )
    }
    if (showDeleteSite) {
        val hasHistory = state.siteHasHistory(site.id)
        if (hasHistory) {
            AlertDialog(
                onDismissRequest = { showDeleteSite = false },
                containerColor = KarkhanaColors.CardWhite,
                shape = RoundedCornerShape(24.dp),
                title = { Text(site.name, fontWeight = FontWeight.SemiBold, color = KarkhanaColors.Slate900) },
                text = { Text(s.cantDeleteSiteHasHistory, color = KarkhanaColors.Slate700) },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteSite = false
                            vm.setSiteArchived(
                                site = site,
                                archived = true,
                                onDone = {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(s.siteArchivedMsg)
                                    }
                                },
                                onError = {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(s.actionFailed)
                                    }
                                }
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KarkhanaColors.Lime,
                            contentColor = KarkhanaColors.OnLime
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(s.archiveSite, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteSite = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(s.close) }
                }
            )
        } else {
            ConfirmDeleteDialog(
                title = s.delete,
                message = s.confirmDeleteSiteWarn,
                confirmLabel = s.delete,
                cancelLabel = s.cancel,
                onConfirm = {
                    showDeleteSite = false
                    deleting = true
                    vm.deleteSite(
                        site,
                        onError = {
                            deleting = false
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(s.cantDeleteSiteHasHistory)
                            }
                        },
                        onDone = { onBack() }
                    )
                },
                onDismiss = { showDeleteSite = false }
            )
        }
    }
    if (showAddSitePhoto) {
        var newPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
        var caption by rememberSaveable { mutableStateOf("") }
        var savingPhoto by remember { mutableStateOf(false) }
        KarkhanaSheet(
            title = s.addWorkPhoto,
            onDismiss = { if (!savingPhoto) showAddSitePhoto = false }
        ) {
            PhotoPickerRow(newPhotoPath, "work", AppIcons.Gallery) { newPhotoPath = it }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text(s.captionOptional) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val path = newPhotoPath ?: return@Button
                    if (savingPhoto) return@Button
                    savingPhoto = true
                    vm.addSitePhoto(
                        siteId = siteId,
                        photoPath = path,
                        caption = caption,
                        onError = {
                            savingPhoto = false
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(s.actionFailed)
                            }
                        },
                        onDone = { showAddSitePhoto = false }
                    )
                },
                enabled = !newPhotoPath.isNullOrBlank() && !savingPhoto,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text(if (savingPhoto) s.saving else s.save, fontWeight = FontWeight.Bold)
            }
        }
    }
    val viewingPhotoIdx = viewingSitePhotoId?.let { pid -> sitePhotos.indexOfFirst { it.id == pid } } ?: -1
    LaunchedEffect(viewingSitePhotoId, viewingPhotoIdx) {
        if (viewingSitePhotoId != null && viewingPhotoIdx < 0) viewingSitePhotoId = null
    }
    if (viewingSitePhotoId != null && viewingPhotoIdx >= 0) {
        val lightboxItems = remember(sitePhotos, state.pinnedPhotoIds, s) {
            sitePhotos.map {
                LightboxPhotoItem(
                    id = it.id,
                    path = it.photoPath,
                    title = it.caption.ifBlank { s.workPhotos },
                    subtitle = DateUtil.formatDateTime(it.takenAt),
                    pinned = state.isPhotoPinned(it.id)
                )
            }
        }
        PhotoLightboxDialog(
            items = lightboxItems,
            initialIndex = viewingPhotoIdx,
            onTogglePin = { item -> vm.togglePinPhoto(item.id) },
            onDelete = { item ->
                val target = sitePhotos.firstOrNull { it.id == item.id }
                if (target != null) {
                    viewingSitePhotoId = null
                    vm.deleteSitePhoto(
                        target,
                        onDone = {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = s.movedToBin,
                                    actionLabel = s.undo,
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    val binItem = vm.uiState.value.recycleBinItems
                                        .firstOrNull { it.id.startsWith("photo_${target.id}_") }
                                    if (binItem != null) {
                                        vm.restoreRecycleItem(
                                            binItem,
                                            onError = {
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(s.actionFailed)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        onError = {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(s.actionFailed)
                            }
                        }
                    )
                }
            },
            onDismiss = { viewingSitePhotoId = null }
        )
    }
    val viewingBillIdx = viewingBillPaymentId?.let { bid -> siteBillPayments.indexOfFirst { it.id == bid } } ?: -1
    LaunchedEffect(viewingBillPaymentId, viewingBillIdx, siteBillPayments) {
        if (viewingBillPaymentId != null && (siteBillPayments.isEmpty() || viewingBillIdx < 0)) {
            viewingBillPaymentId = null
        }
    }
    if (viewingBillPaymentId != null && viewingBillIdx >= 0) {
        val lightboxBills = remember(siteBillPayments, s) {
            siteBillPayments.map { p ->
                LightboxPhotoItem(
                    id = p.id,
                    path = p.receiptPhotoPath.orEmpty(),
                    title = "${paymentCategoryLabel(p.category, s)} • ${MoneyUtil.formatPaise(p.amountPaise)}",
                    subtitle = listOf(p.partyName, p.date, p.refNote).filter { it.isNotBlank() }.joinToString(" • ")
                )
            }
        }
        PhotoLightboxDialog(
            items = lightboxBills,
            initialIndex = viewingBillIdx.coerceIn(0, lightboxBills.lastIndex),
            onDismiss = { viewingBillPaymentId = null }
        )
    }
}

@Composable
private fun AttPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val animBg by animateColorAsState(
        targetValue = if (selected) activeBg else KarkhanaColors.SubtleBg,
        animationSpec = Motion.quickTween(),
        label = "attPillBg"
    )
    val animBorder by animateColorAsState(
        targetValue = if (selected) activeBg else KarkhanaColors.Slate200,
        animationSpec = Motion.quickTween(),
        label = "attPillBorder"
    )
    val animScale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = Motion.SnapSpring,
        label = "attPillScale"
    )
    val animTextColor by animateColorAsState(
        targetValue = if (selected) activeFg else KarkhanaColors.Slate700,
        animationSpec = Motion.quickTween(),
        label = "attPillText"
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = animScale
                scaleY = animScale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(animBg)
            .border(1.dp, animBorder, RoundedCornerShape(999.dp))
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .bentoPress(0.94f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = animTextColor,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinRow(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        TabularMoneyText(
            value,
            color = valueColor,
            fontSizeSp = if (bold) 16 else 14,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentListCard(
    p: PaymentEntity,
    state: KarkhanaUiState,
    showSiteBadge: Boolean = false,
    onOpenSite: ((Long) -> Unit)? = null,
    onOpenWorker: ((Long) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    val isIn = p.direction == PaymentDirection.IN
    val amountColor = if (isIn) KarkhanaColors.Green700 else KarkhanaColors.Red700
    var confirmDelete by remember { mutableStateOf(false) }
    var showPayMenu by remember { mutableStateOf(false) }
    var viewReceipt by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        KarkhanaCard(
            onClick = onEdit ?: {},
            onLongClick = { showPayMenu = true },
            contentPadding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isIn) KarkhanaColors.Green100 else KarkhanaColors.Red100),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isIn) AppIcons.ArrowDownLeft else AppIcons.ArrowUpRight,
                        contentDescription = if (isIn) s.paymentReceived else s.paidLabel,
                        tint = amountColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(paymentCategoryLabel(p.category, s), style = MaterialTheme.typography.titleSmall)
                            val who = listOf(p.partyName, p.partyNumber).filter { it.isNotBlank() }.joinToString(" • ")
                            if (who.isNotBlank()) {
                                Text(who, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            TabularMoneyText(
                                (if (isIn) "+" else "-") + MoneyUtil.formatPaise(p.amountPaise),
                                color = amountColor,
                                fontSizeSp = 15
                            )
                            IconButton(
                                onClick = { showPayMenu = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                val dotColor = KarkhanaColors.Slate600
                                Canvas(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .semantics { contentDescription = "${s.editPayment} / ${s.delete}" }
                                ) {
                                    val cx = size.width / 2f
                                    val r = 1.9.dp.toPx()
                                    drawCircle(dotColor, radius = r, center = Offset(cx, size.height * 0.22f))
                                    drawCircle(dotColor, radius = r, center = Offset(cx, size.height * 0.50f))
                                    drawCircle(dotColor, radius = r, center = Offset(cx, size.height * 0.78f))
                                }
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(paymentModeLabel(p.mode, s), KarkhanaColors.Slate900, KarkhanaColors.Gray100)
                        StatusPill(p.paidByTag, KarkhanaColors.Slate900, KarkhanaColors.Gray100)
                        if (showSiteBadge) {
                            val badge = state.siteName(p.siteId, s)
                            if (onOpenSite != null) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onOpenSite(p.siteId) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    StatusPill(
                                        label = badge,
                                        textColor = KarkhanaColors.Blue700,
                                        bgColor = KarkhanaColors.Blue100,
                                        icon = AppIcons.Site
                                    )
                                }
                            } else {
                                StatusPill(
                                    label = badge,
                                    textColor = KarkhanaColors.Blue700,
                                    bgColor = KarkhanaColors.Blue100,
                                    icon = AppIcons.Site
                                )
                            }
                        }
                        val linkedWorker = p.workerId?.let { wid -> state.workers.firstOrNull { it.id == wid } }
                        if (linkedWorker != null && onOpenWorker != null) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onOpenWorker(linkedWorker.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                StatusPill(
                                    label = linkedWorker.name,
                                    textColor = KarkhanaColors.Blue700,
                                    bgColor = KarkhanaColors.Blue100,
                                    icon = AppIcons.Person
                                )
                            }
                        }
                        Text(
                            DateUtil.formatShort(p.date),
                            style = MaterialTheme.typography.labelSmall,
                            color = KarkhanaColors.Slate600,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    if (p.refNote.isNotBlank()) {
                        Text(p.refNote, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = KarkhanaColors.Slate600)
                    }
                    if (p.receiptPhotoPath != null) {
                        Spacer(Modifier.height(4.dp))
                        LocalPhotoImage(
                            photoPath = p.receiptPhotoPath,
                            fallbackIcon = AppIcons.Gallery,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewReceipt = true },
                            contentDescription = s.receiptPhoto
                        )
                    }
                }
            }
        }
        DropdownMenu(
            expanded = showPayMenu,
            onDismissRequest = { showPayMenu = false },
            containerColor = KarkhanaColors.CardWhite
        ) {
            if (onDuplicate != null) {
                DropdownMenuItem(
                    text = { Text(s.duplicateForToday) },
                    leadingIcon = { Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp)) },
                    onClick = { showPayMenu = false; onDuplicate() }
                )
            }
            if (onEdit != null) {
                DropdownMenuItem(
                    text = { Text(s.editPayment) },
                    leadingIcon = { Icon(AppIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                    onClick = { showPayMenu = false; onEdit() }
                )
            }
            DropdownMenuItem(
                text = { Text("${s.delete} (${MoneyUtil.formatPaise(p.amountPaise)})", color = KarkhanaColors.Red700) },
                leadingIcon = { Icon(AppIcons.Delete, null, tint = KarkhanaColors.Red700, modifier = Modifier.size(18.dp)) },
                onClick = { showPayMenu = false; confirmDelete = true }
            )
        }
    }

    if (viewReceipt && !p.receiptPhotoPath.isNullOrBlank()) {
        PhotoLightboxDialog(
            items = listOf(
                LightboxPhotoItem(
                    id = p.id,
                    path = p.receiptPhotoPath,
                    title = "${paymentCategoryLabel(p.category, s)} • ${MoneyUtil.formatPaise(p.amountPaise)}",
                    subtitle = listOf(p.partyName, p.date, p.refNote).filter { it.isNotBlank() }.joinToString(" • ")
                )
            ),
            initialIndex = 0,
            onDismiss = { viewReceipt = false }
        )
    }

    if (confirmDelete) {
        val isLinked = state.hasLinkedConsumableLog(p.id)
        ConfirmDeleteDialog(
            title = s.delete,
            message = if (isLinked) "${s.confirmDelete}\n\n${s.deletePaymentLinkedWarn}" else s.confirmDelete,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
