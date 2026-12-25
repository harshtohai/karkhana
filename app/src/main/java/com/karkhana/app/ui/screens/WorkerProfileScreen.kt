package com.karkhana.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.*
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.AnimatedMoneyText
import com.karkhana.app.ui.theme.Motion
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil
import com.karkhana.app.util.ReportExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun WorkerProfileScreen(
    workerId: Long,
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit,
    onOpenSite: ((Long) -> Unit)? = null
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var deleting by remember { mutableStateOf(false) }

    val worker = state.workers.firstOrNull { it.id == workerId }
    if (worker == null) {
        Scaffold(containerColor = KarkhanaColors.SurfaceBg, topBar = { KarkhanaTopBar(title = s.workers, onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                if (!deleting && state.isLoaded) Text(s.notFound)
                else CircularProgressIndicator()
            }
        }
        return
    }

    var selectedMonth by rememberSaveable { mutableStateOf(DateUtil.currentYearMonth()) }
    var showEditWorker by rememberSaveable { mutableStateOf(false) }
    var showWageDialog by rememberSaveable { mutableStateOf(false) }
    var showAdvanceSheet by rememberSaveable { mutableStateOf(false) }
    var editPaymentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var duplicatePaymentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showAvatarLightbox by rememberSaveable { mutableStateOf(false) }
    var attendancePickDate by rememberSaveable { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    val monthAttendance = remember(state.attendance, workerId, selectedMonth) {
        state.attendance.filter { it.workerId == workerId && it.date.startsWith(selectedMonth) }
    }
    val monthByDate = remember(monthAttendance) { monthAttendance.associateBy { it.date } }
    val monthPayments = remember(state.payments, workerId, selectedMonth) {
        state.payments.filter { it.workerId == workerId && it.date.startsWith(selectedMonth) }
    }
    val monthLedger = remember(state.attendance, state.payments, workerId, selectedMonth) {
        vm.workerLedger(workerId, selectedMonth, state)
    }
    val allTimeLedger = remember(state.attendance, state.payments, workerId) {
        vm.workerLedger(workerId, null, state)
    }
    val wageHistory = remember(state.wageRates, workerId) {
        state.wageRates.filter { it.workerId == workerId }
            .sortedWith(compareByDescending<WageRateEntity> { it.effectiveFrom }.thenByDescending { it.id })
    }
    val currentWage = state.latestWagePaise(workerId)

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            KarkhanaTopBar(
                title = worker.name,
                subtitle = "${worker.roleTag} • ${state.siteName(worker.currentSiteId, s)}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showEditWorker = true }, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Edit, s.editWorker, tint = KarkhanaColors.Slate900)
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Delete, "${s.delete} ${worker.name}", tint = KarkhanaColors.Red700)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identity Card
            item {
                KarkhanaCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LocalPhotoImage(
                            photoPath = worker.photoPath,
                            fallbackIcon = AppIcons.Person,
                            modifier = Modifier
                                .size(84.dp)
                                .let { mod ->
                                    if (!worker.photoPath.isNullOrBlank()) {
                                        mod.clip(androidx.compose.foundation.shape.CircleShape).clickable { showAvatarLightbox = true }
                                    } else mod
                                },
                            sizePx = 320,
                            isCircular = true,
                            contentDescription = worker.name
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(worker.name, style = MaterialTheme.typography.titleLarge)
                            StatusPill(worker.roleTag, KarkhanaColors.Slate900, KarkhanaColors.Gray100)
                            val wSiteId = worker.currentSiteId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = if (wSiteId != null && onOpenSite != null) {
                                    Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenSite(wSiteId) }
                                        .padding(horizontal = 4.dp)
                                } else Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    AppIcons.Site, null,
                                    tint = if (wSiteId != null && onOpenSite != null) KarkhanaColors.Blue700 else KarkhanaColors.Slate600,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    state.siteName(wSiteId, s),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (wSiteId != null && onOpenSite != null) KarkhanaColors.Blue700 else KarkhanaColors.Slate600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (wSiteId != null && onOpenSite != null) {
                                    Icon(AppIcons.ChevronRight, s.viewSite, tint = KarkhanaColors.Blue700, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (worker.phone.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}"))
                                                context.startActivity(intent)
                                            }
                                        }
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Icon(AppIcons.Phone, null, tint = KarkhanaColors.Blue700, modifier = Modifier.size(16.dp))
                                    Text(worker.phone, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Blue700)
                                }
                            }
                            Text(
                                "${MoneyUtil.formatPaise(currentWage)} ${s.perDay}",
                                style = MaterialTheme.typography.titleMedium,
                                color = KarkhanaColors.Slate900
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showAdvanceSheet = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.Rupee, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.addPayment, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showWageDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(s.updateWage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // All-time Due vs Selected Month Summary
            item {
                KarkhanaCard(bgColor = KarkhanaColors.HeroBg, borderColor = KarkhanaColors.HeroBorder) {
                    Text(
                        "${s.balanceDue} (${s.allTime})",
                        style = MaterialTheme.typography.labelMedium,
                        color = KarkhanaColors.HeroSubText
                    )
                    Spacer(Modifier.height(2.dp))
                    AnimatedMoneyText(
                        MoneyUtil.formatPaise(allTimeLedger.balanceDuePaise),
                        color = Color(0xFFFEF3C7),
                        fontSizeSp = 26
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.wagesEarned, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(MoneyUtil.formatPaise(allTimeLedger.earnedPaise), color = KarkhanaColors.HeroText, fontSizeSp = 14)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.advances, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(MoneyUtil.formatPaise(allTimeLedger.advancesPaise), color = KarkhanaColors.HeroText, fontSizeSp = 14)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(s.settlements, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(MoneyUtil.formatPaise(allTimeLedger.settlementsPaise), color = KarkhanaColors.HeroText, fontSizeSp = 14)
                        }
                    }
                    if (allTimeLedger.bonusPaise > 0L || allTimeLedger.deductionPaise > 0L) {
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (allTimeLedger.bonusPaise > 0L) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.workerBonus, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TabularMoneyText("+${MoneyUtil.formatPaise(allTimeLedger.bonusPaise)}", color = Color(0xFF4ADE80), fontSizeSp = 14)
                                }
                            }
                            if (allTimeLedger.deductionPaise > 0L) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = if (allTimeLedger.bonusPaise > 0L) Alignment.End else Alignment.Start
                                ) {
                                    Text(s.workerDeduction, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TabularMoneyText("-${MoneyUtil.formatPaise(allTimeLedger.deductionPaise)}", color = Color(0xFFFCA5A5), fontSizeSp = 14)
                                }
                            }
                        }
                    }
                }
            }

            // Share Hisab Slip (WhatsApp-ready PDF / PNG)
            item {
                KarkhanaCard(contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            s.shareSlip,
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
                                        val file = ReportExporter.exportWorkerSlip(
                                            context, worker, state.siteName(worker.currentSiteId, s), selectedMonth,
                                            currentWage, monthAttendance, monthPayments, monthLedger, ReportExporter.Format.PDF
                                        )
                                        ReportExporter.shareFile(context, file, "application/pdf", s.shareSlip)
                                    }.onSuccess { shared ->
                                        if (!shared) snackbar.showSnackbar(s.shareError)
                                    }.onFailure { e ->
                                        if (e is CancellationException) throw e
                                        snackbar.showSnackbar(s.shareError)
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
                                        val file = ReportExporter.exportWorkerSlip(
                                            context, worker, state.siteName(worker.currentSiteId, s), selectedMonth,
                                            currentWage, monthAttendance, monthPayments, monthLedger, ReportExporter.Format.PNG
                                        )
                                        ReportExporter.shareFile(context, file, "image/png", s.shareSlip)
                                    }.onSuccess { shared ->
                                        if (!shared) snackbar.showSnackbar(s.shareError)
                                    }.onFailure { e ->
                                        if (e is CancellationException) throw e
                                        snackbar.showSnackbar(s.shareError)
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

            // Signature Matte Carbon "Daily Activity" Circular Calendar (DESIGN.md)
            item {
                val monthLabel = DateUtil.formatMonthLabel(selectedMonth)
                val summaryDesc = "${s.present}: ${monthLedger.presentDays}, ${s.halfDay}: ${monthLedger.halfDays}, ${s.absent}: ${monthLedger.absentDays}, ${MoneyUtil.formatPaise(monthLedger.earnedPaise)}"
                val isSunlightHero = KarkhanaColors.HeroBg == Color.Black
                KarkhanaCard(
                    bgColor = KarkhanaColors.HeroBg,
                    borderColor = KarkhanaColors.HeroBorder,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { selectedMonth = DateUtil.shiftYearMonth(selectedMonth, -1) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(AppIcons.ChevronLeft, s.prev, tint = KarkhanaColors.HeroText)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                monthLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = KarkhanaColors.HeroText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "${s.presentShort}: ${monthLedger.presentDays}  •  ${s.halfShort}: ${monthLedger.halfDays}  •  ${s.absentShort}: ${monthLedger.absentDays}  •  ${MoneyUtil.formatPaise(monthLedger.earnedPaise)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KarkhanaColors.HeroSubText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { contentDescription = summaryDesc }
                            )
                        }
                        val isCurOrFutureMonth = selectedMonth >= DateUtil.currentYearMonth()
                        IconButton(
                            onClick = {
                                val next = DateUtil.shiftYearMonth(selectedMonth, 1)
                                if (next <= DateUtil.currentYearMonth()) selectedMonth = next
                            },
                            enabled = !isCurOrFutureMonth,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                AppIcons.ChevronRight,
                                s.next,
                                tint = if (isCurOrFutureMonth) Color(0xFF7A7A7A) else KarkhanaColors.HeroText
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        s.weekdayHeaders.forEach { d ->
                            Text(
                                d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = KarkhanaColors.HeroSubText
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val limeColor = KarkhanaColors.Lime
                    val onLimeColor = KarkhanaColors.OnLime
                    val vermilionColor = KarkhanaColors.Vermilion
                    val cellBg = KarkhanaColors.HeroCellBg
                    val todayIso = DateUtil.todayIso()
                    val haptic = LocalHapticFeedback.current
                    AnimatedContent(
                        targetState = selectedMonth,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally(Motion.pageTween()) { w -> if (forward) w / 4 else -w / 4 } +
                                fadeIn(Motion.quickTween())) togetherWith
                                (slideOutHorizontally(Motion.pageTween()) { w -> if (forward) -w / 4 else w / 4 } +
                                    fadeOut(Motion.quickTween()))
                        },
                        label = "calendarMonthSlide"
                    ) { month ->
                        val cells = remember(month) { DateUtil.buildMonthCalendarCells(month) }
                        val calByDate = remember(state.attendance, workerId, month) {
                            state.attendance.filter { it.workerId == workerId && it.date.startsWith(month) }.associateBy { it.date }
                        }
                        val displayMonthLabel = DateUtil.formatMonthLabel(month)
                        Column {
                            cells.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    week.forEach { day ->
                                        if (day == null) {
                                            Spacer(Modifier.weight(1f).height(48.dp))
                                        } else {
                                            val iso = DateUtil.dayIso(month, day)
                                            val isFutureDay = iso > todayIso
                                            val isToday = iso == todayIso
                                            val entry = calByDate[iso]
                                            val statusText = when {
                                                isFutureDay -> s.futureDateWarn
                                                entry?.status == AttendanceStatus.PRESENT -> s.present
                                                entry?.status == AttendanceStatus.HALF_DAY -> s.halfDay
                                                entry?.status == AttendanceStatus.ABSENT -> s.absent
                                                else -> s.unmarked
                                            }
                                            val targetBg = when {
                                                isFutureDay -> Color.Transparent
                                                entry?.status == AttendanceStatus.PRESENT -> limeColor
                                                entry?.status == AttendanceStatus.HALF_DAY -> Color.Transparent
                                                entry?.status == AttendanceStatus.ABSENT -> vermilionColor
                                                else -> cellBg
                                            }
                                            val bg by animateColorAsState(targetBg, Motion.quickTween(), label = "calBg")
                                            val numColor by animateColorAsState(
                                                when {
                                                    isFutureDay -> if (isSunlightHero) Color(0xFFA3A3A3) else Color(0xFF9A9A9A)
                                                    entry?.status == AttendanceStatus.PRESENT -> onLimeColor
                                                    entry?.status == AttendanceStatus.HALF_DAY -> limeColor
                                                    entry?.status == AttendanceStatus.ABSENT -> if (isSunlightHero) Color.White else Color(0xFF141414)
                                                    else -> KarkhanaColors.HeroText
                                                },
                                                Motion.quickTween(),
                                                label = "calNum"
                                            )
                                            val borderColor by animateColorAsState(
                                                when {
                                                    entry?.status == AttendanceStatus.HALF_DAY -> limeColor
                                                    isToday -> Color.White
                                                    isFutureDay -> if (isSunlightHero) Color(0xFF525252) else Color(0xFF3A3A3A)
                                                    else -> Color.Transparent
                                                },
                                                Motion.quickTween(),
                                                label = "calBorder"
                                            )
                                            val borderWidth = when {
                                                entry?.status == AttendanceStatus.HALF_DAY || isToday -> 1.6.dp
                                                isFutureDay -> 1.dp
                                                else -> 0.dp
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .semantics(mergeDescendants = true) {
                                                        contentDescription = "$day $displayMonthLabel, $statusText"
                                                        if (isFutureDay) disabled()
                                                    }
                                                    .clickable {
                                                        if (isFutureDay) {
                                                            scope.launch {
                                                                snackbar.currentSnackbarData?.dismiss()
                                                                snackbar.showSnackbar(s.futureAttendanceBlocked)
                                                            }
                                                        } else {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            attendancePickDate = iso
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(bg)
                                                        .border(borderWidth, borderColor, RoundedCornerShape(999.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$day",
                                                        fontSize = 13.sp,
                                                        fontWeight = if (entry != null || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = numColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Advances & Payments in selected month
            item {
                Text(
                    "${s.hisab} (${DateUtil.formatMonthLabel(selectedMonth)})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (monthPayments.isEmpty()) {
                item {
                    Text(s.noPaymentsYet, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(monthPayments, key = { it.id }) { p ->
                    PaymentListCard(
                        p = p,
                        state = state,
                        showSiteBadge = true,
                        onOpenSite = onOpenSite,
                        onEdit = { editPaymentId = p.id },
                        onDuplicate = { duplicatePaymentId = p.id },
                        onDelete = {
                            vm.deletePayment(
                                p,
                                onDone = {
                                    scope.launch {
                                        snackbar.currentSnackbarData?.dismiss()
                                        val res = snackbar.showSnackbar(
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
                                                            snackbar.currentSnackbarData?.dismiss()
                                                            snackbar.showSnackbar(s.actionFailed)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                },
                                onError = {
                                    scope.launch {
                                        snackbar.currentSnackbarData?.dismiss()
                                        snackbar.showSnackbar(s.actionFailed)
                                    }
                                }
                            )
                        }
                    )
                }
            }

            // Wage Rate History
            item {
                Spacer(Modifier.height(4.dp))
                Text(s.wageHistory, style = MaterialTheme.typography.titleMedium)
            }
            items(wageHistory, key = { it.id }) { r ->
                KarkhanaCard(contentPadding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.effectiveFrom}: ${DateUtil.formatDisplay(r.effectiveFrom)}", style = MaterialTheme.typography.bodyMedium)
                        }
                        TabularMoneyText("${MoneyUtil.formatPaise(r.dailyRatePaise)}${s.perDay}", fontSizeSp = 15)
                    }
                }
            }
        }
    }

    // Calendar date 1-tap attendance picker
    attendancePickDate?.let { dateIso ->
        val existing = monthByDate[dateIso]
        KarkhanaSheet(title = "${s.markAttendance} • ${DateUtil.formatDisplay(dateIso)}", onDismiss = { attendancePickDate = null }) {
            val targetSiteId = existing?.siteId ?: worker.currentSiteId ?: state.activeRealSites.firstOrNull()?.id ?: state.realSites.firstOrNull()?.id ?: 0L
            if (targetSiteId > 0L) {
                Text(
                    "${s.assignSite}: ${state.siteName(targetSiteId, s)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = KarkhanaColors.Slate600
                )
            }
            if (UiValidators.isFutureIsoDate(dateIso)) {
                Text(s.futureAttendanceBlocked, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Red700)
            } else if (targetSiteId <= 0L) {
                Text(s.noSitesYet, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Red700)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AttendanceBigBtn("${s.presentShort}\n${s.present}", existing?.status == AttendanceStatus.PRESENT, KarkhanaColors.Green700, KarkhanaColors.Green100, Modifier.weight(1f)) {
                        vm.markAttendance(
                            workerId, targetSiteId, dateIso, AttendanceStatus.PRESENT,
                            onSavedWithUndo = { attendancePickDate = null },
                            onError = {
                                attendancePickDate = null
                                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                            }
                        )
                    }
                    AttendanceBigBtn("${s.halfShort}\n${s.halfDay}", existing?.status == AttendanceStatus.HALF_DAY, KarkhanaColors.Amber700, KarkhanaColors.Amber100, Modifier.weight(1f)) {
                        vm.markAttendance(
                            workerId, targetSiteId, dateIso, AttendanceStatus.HALF_DAY,
                            onSavedWithUndo = { attendancePickDate = null },
                            onError = {
                                attendancePickDate = null
                                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                            }
                        )
                    }
                    AttendanceBigBtn("${s.absentShort}\n${s.absent}", existing?.status == AttendanceStatus.ABSENT, KarkhanaColors.Red700, KarkhanaColors.Red100, Modifier.weight(1f)) {
                        vm.markAttendance(
                            workerId, targetSiteId, dateIso, AttendanceStatus.ABSENT,
                            onSavedWithUndo = { attendancePickDate = null },
                            onError = {
                                attendancePickDate = null
                                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                            }
                        )
                    }
                }
                if (existing != null) {
                    TextButton(
                        onClick = {
                            vm.undoAttendance(null, workerId, dateIso)
                            attendancePickDate = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(s.unmarked, color = KarkhanaColors.Slate600)
                    }
                }
            }
        }
    }

    if (showEditWorker) {
        WorkerFormSheet(
            existing = worker,
            state = state,
            defaultSiteId = worker.currentSiteId,
            onSave = { name, phone, role, photo, siteId, wagePaise, eff ->
                vm.saveWorker(
                    worker, name, phone, role, photo, siteId, wagePaise, eff,
                    onDone = { showEditWorker = false },
                    onError = {
                        showEditWorker = false
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                    }
                )
            },
            onDismiss = { showEditWorker = false }
        )
    }

    if (showWageDialog) {
        var rateInput by rememberSaveable { mutableStateOf(MoneyUtil.paiseToInput(currentWage)) }
        var effInput by rememberSaveable { mutableStateOf(DateUtil.todayIso()) }
        var showDatePicker by rememberSaveable { mutableStateOf(false) }
        var savingWage by remember { mutableStateOf(false) }
        val parsedRate = UiValidators.parsePositivePaiseStrict(rateInput)
        val rateInvalid = rateInput.isNotBlank() && parsedRate == null
        val effValid = UiValidators.isValidIsoDate(effInput)

        KarkhanaSheet(title = s.updateWage, onDismiss = { if (!savingWage) showWageDialog = false }) {
            OutlinedTextField(
                value = rateInput, onValueChange = { rateInput = it },
                label = { Text(s.dailyWage) },
                isError = rateInvalid,
                supportingText = if (rateInvalid) ({ Text(s.invalidAmount, color = KarkhanaColors.Red700) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = effInput, onValueChange = { effInput = it },
                    label = { Text(s.effectiveFrom) },
                    placeholder = { Text("YYYY-MM-DD") },
                    isError = !effValid,
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedIconButton(onClick = { showDatePicker = true }, modifier = Modifier.size(52.dp)) {
                    Icon(AppIcons.Calendar, s.selectDate, tint = KarkhanaColors.Slate900)
                }
            }
            if (!effValid) {
                Text(s.invalidDate, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Red700)
            }
            Button(
                onClick = {
                    val p = parsedRate ?: return@Button
                    if (savingWage) return@Button
                    savingWage = true
                    vm.addWageRate(
                        workerId, p, effInput.trim(),
                        onError = {
                            savingWage = false
                            scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                        },
                        onDone = {
                            showWageDialog = false
                        }
                    )
                },
                enabled = parsedRate != null && effValid && !savingWage,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text(if (savingWage) s.saving else s.save, fontWeight = FontWeight.Bold)
            }
        }
        if (showDatePicker) {
            KarkhanaDatePickerDialog(
                initialDateIso = if (effValid) effInput else DateUtil.todayIso(),
                onPicked = { effInput = it },
                onDismiss = { showDatePicker = false }
            )
        }
    }

    if (showAdvanceSheet) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = worker.currentSiteId ?: state.activeRealSites.firstOrNull()?.id,
            defaultWorkerId = worker.id,
            defaultCategory = PaymentCategory.WORKER_ADVANCE,
            onSave = { p ->
                vm.savePayment(
                    p,
                    onDone = { showAdvanceSheet = false },
                    onError = {
                        showAdvanceSheet = false
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                    }
                )
            },
            onDismiss = { showAdvanceSheet = false }
        )
    }

    val editPayment = editPaymentId?.let { pid -> state.payments.firstOrNull { it.id == pid } }
    LaunchedEffect(editPaymentId, editPayment) {
        if (editPaymentId != null && editPayment == null) editPaymentId = null
    }
    if (editPayment != null) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = editPayment.siteId,
            defaultWorkerId = editPayment.workerId,
            existing = editPayment,
            onSave = { updated ->
                vm.savePayment(
                    updated,
                    onDone = { editPaymentId = null },
                    onError = {
                        editPaymentId = null
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                    }
                )
            },
            onDismiss = { editPaymentId = null }
        )
    }

    val duplicatePayment = duplicatePaymentId?.let { pid -> state.payments.firstOrNull { it.id == pid } }
    LaunchedEffect(duplicatePaymentId, duplicatePayment) {
        if (duplicatePaymentId != null && duplicatePayment == null) duplicatePaymentId = null
    }
    if (duplicatePayment != null) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = duplicatePayment.siteId,
            defaultWorkerId = duplicatePayment.workerId,
            duplicateFrom = duplicatePayment,
            onSave = { copy ->
                vm.savePayment(
                    copy,
                    onDone = { duplicatePaymentId = null },
                    onError = {
                        duplicatePaymentId = null
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                    }
                )
            },
            onDismiss = { duplicatePaymentId = null }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = s.delete,
            message = "${worker.name}: ${s.confirmDeleteWorkerWarn}",
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            onConfirm = {
                showDeleteConfirm = false
                deleting = true
                vm.deleteWorker(
                    worker,
                    onError = {
                        deleting = false
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(s.actionFailed) }
                    },
                    onDone = { onBack() }
                )
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showAvatarLightbox && !worker.photoPath.isNullOrBlank()) {
        PhotoLightboxDialog(
            items = listOf(LightboxPhotoItem(id = worker.id, path = worker.photoPath, title = worker.name, subtitle = worker.roleTag)),
            initialIndex = 0,
            onDismiss = { showAvatarLightbox = false }
        )
    }
}

@Composable
private fun AttendanceBigBtn(
    label: String,
    selected: Boolean,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) fg else bg,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, fg)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Text(
                label,
                color = if (selected) {
                    if (KarkhanaColors.palette.isDark) Color(0xFF141414) else Color.White
                } else fg,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}
