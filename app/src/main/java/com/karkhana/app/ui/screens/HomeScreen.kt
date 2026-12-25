package com.karkhana.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.AttendanceStatus
import com.karkhana.app.data.db.SiteEntity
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

@Composable
fun HomeScreen(
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    isDark: Boolean = false,
    onOpenSite: (Long) -> Unit,
    onOpenSiteTab: (Long, Int) -> Unit = { id, _ -> onOpenSite(id) },
    onOpenWorker: (Long) -> Unit = {},
    onOpenMachine: (Long) -> Unit = {},
    onOpenWorkers: () -> Unit,
    onOpenMachines: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddSite: () -> Unit,
    onQuickAction: () -> Unit
) {
    val s = LocalStrings.current
    val today = DateUtil.todayIso()
    val realSites = state.realSites
    val visibleSites = state.orderedVisibleRealSites
    val archivedSites = state.archivedRealSites
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var hideMoney by rememberSaveable { mutableStateOf(false) }
    var homeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Home (Sites), 1 = Overall
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val isSearching = q.isNotEmpty()
    val isPhotoKeyword = q.equals("photo", true) || q.equals("photos", true) || q == "फोटो"

    val filteredSites = remember(state.sites, realSites, q, s) {
        if (q.isEmpty()) realSites
        else state.sites.filter {
            val label = if (it.isGodown) "${it.name} ${s.godown}" else it.name
            label.contains(q, true) ||
                it.workType.contains(q, true) ||
                it.location.contains(q, true) ||
                it.clientName.contains(q, true) ||
                it.notes.contains(q, true)
        }
    }
    val filteredWorkers = remember(state.workers, state.sites, q, s) {
        if (q.isEmpty()) emptyList()
        else state.workers.filter { w ->
            val sn = state.siteName(w.currentSiteId, s)
            w.name.contains(q, true) ||
                w.roleTag.contains(q, true) ||
                w.phone.contains(q, true) ||
                sn.contains(q, true)
        }
    }
    val filteredMachines = remember(state.machines, state.sites, q, s) {
        if (q.isEmpty()) emptyList()
        else state.machines.filter { m ->
            val sn = state.siteName(m.currentSiteId, s)
            m.name.contains(q, true) ||
                m.typeTag.contains(q, true) ||
                m.serialNo.contains(q, true) ||
                m.notes.contains(q, true) ||
                sn.contains(q, true)
        }
    }
    val filteredPhotos = remember(state.sitePhotos, state.sites, q, isPhotoKeyword, s) {
        if (q.isEmpty()) emptyList()
        else state.sitePhotos.filter { p ->
            val sn = state.siteName(p.siteId, s)
            isPhotoKeyword ||
                p.caption.contains(q, true) ||
                sn.contains(q, true) ||
                DateUtil.formatShortDateFromMs(p.takenAt).contains(q, true)
        }
    }

    val realSiteIds = remember(realSites) { realSites.map { it.id }.toSet() }
    val assignedActiveWorkers = remember(state.workers, realSiteIds) {
        state.workers.filter { it.isActive && it.currentSiteId != null && it.currentSiteId in realSiteIds }
    }
    val assignedIds = remember(assignedActiveWorkers) { assignedActiveWorkers.map { it.id }.toSet() }
    val presentToday = remember(state.attendance, today, assignedIds) {
        state.attendance.count {
            it.date == today &&
                it.workerId in assignedIds &&
                (it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.HALF_DAY)
        }
    }
    val allFin = remember(state.attendance, state.payments) { vm.siteFinancials(null, state) }
    val finBySite = remember(state.attendance, state.payments, realSites) {
        realSites.associate { it.id to vm.siteFinancials(it.id, state) }
    }

    val animSurfaceBg by animateColorAsState(KarkhanaColors.SurfaceBg, Motion.quickTween(), label = "homeSurfaceBg")
    val animCardBg by animateColorAsState(KarkhanaColors.CardWhite, Motion.quickTween(), label = "homeCardBg")
    val themeIconRot by animateFloatAsState(
        targetValue = if (isDark) 180f else 0f,
        animationSpec = Motion.SettleSpring,
        label = "themeIconRot"
    )

    Scaffold(
        containerColor = animSurfaceBg,
        topBar = {
            // Dual-weight inline header: "Karkhana, 25 Dec"
            Surface(color = animSurfaceBg) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // V2 Brush Devanagari "का" brand mark
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF111111)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.KarkhanaMark,
                            contentDescription = s.appName,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = KarkhanaColors.Slate900, fontWeight = FontWeight.SemiBold)) {
                                append(if (homeTab == 0) "${s.appName}, " else "${s.overallTab}, ")
                            }
                            withStyle(SpanStyle(color = KarkhanaColors.Slate600, fontWeight = FontWeight.Normal)) {
                                append(DateUtil.formatShort(today))
                            }
                        },
                        fontSize = 19.sp,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // 3 compact circular action buttons
                    HeaderIconCircle(
                        onClick = { vm.toggleThemeMode(isDark) },
                        contentDescription = s.toggleThemeDesc
                    ) {
                        Icon(
                            if (isDark) AppIcons.Sun else AppIcons.Moon,
                            contentDescription = s.toggleThemeDesc,
                            tint = KarkhanaColors.Slate900,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = themeIconRot }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = 44.dp)
                            .padding(horizontal = 2.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = s.toggleLangDesc
                            }
                            .bentoPress(0.92f) { vm.toggleLang() },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = animCardBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, KarkhanaColors.Slate200),
                            modifier = Modifier.height(38.dp).widthIn(min = 40.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = if (state.lang == AppLang.EN) "हिं" else "EN",
                                    color = KarkhanaColors.Slate900,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    HeaderIconCircle(
                        onClick = onOpenSettings,
                        contentDescription = s.settings
                    ) {
                        Icon(AppIcons.Settings, s.settings, tint = KarkhanaColors.Slate900, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        bottomBar = {
            // Sleek 3-tab bottom dock: Sites | Add | Overall
            Surface(
                color = animCardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(color = KarkhanaColors.Slate200, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(64.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomDockItem(
                            icon = AppIcons.Site,
                            label = s.sites,
                            selected = homeTab == 0,
                            onClick = { homeTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        BottomDockItem(
                            icon = AppIcons.Add,
                            label = s.quickAction,
                            selected = false,
                            onClick = onQuickAction,
                            modifier = Modifier.weight(1f)
                        )
                        BottomDockItem(
                            icon = AppIcons.PieChart,
                            label = s.overallTab,
                            selected = homeTab == 1,
                            onClick = { homeTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Crossfade(
            targetState = homeTab,
            animationSpec = Motion.quickTween(),
            label = "homeTabCrossfade"
        ) { activeTab ->
        if (activeTab == 1) {
            // ==================== OVERALL TAB (Combined Totals + Per-Site Breakdown) ====================
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val maskAmt: (String) -> String = { if (hideMoney) "₹•••••" else it }
                item {
                    KarkhanaCard(
                        modifier = Modifier.doubleTapAction { hideMoney = !hideMoney },
                        bgColor = KarkhanaColors.HeroBg,
                        borderColor = KarkhanaColors.HeroBorder,
                        contentPadding = 18.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.overallMoneyTitle, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText)
                            Text(
                                text = if (hideMoney) s.privacyHiddenHint else s.doubleTapToHide,
                                fontSize = 11.sp,
                                color = if (hideMoney) KarkhanaColors.Lime else KarkhanaColors.HeroSubText
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        AnimatedMoneyText(
                            text = maskAmt(MoneyUtil.formatPaise(allFin.profitLossPaise, true)),
                            color = if (hideMoney) KarkhanaColors.HeroSubText else if (allFin.profitLossPaise >= 0) KarkhanaColors.Lime else KarkhanaColors.Vermilion,
                            fontSizeSp = 32,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroSubMetric(s.paymentReceived, maskAmt(MoneyUtil.formatPaise(allFin.returnsInPaise)), Color(0xFF4ADE80), Modifier.weight(1f))
                            HeroSubMetric(s.totalSiteCost, maskAmt(MoneyUtil.formatPaise(allFin.totalCommittedSpentPaise)), Color(0xFFF5F5F5), Modifier.weight(1f))
                        }
                    }
                }
                item {
                    KarkhanaCard(contentPadding = 16.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("1. ${s.spentOnWorkers}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(maskAmt(MoneyUtil.formatPaise(allFin.wagesEarnedPaise)), fontSizeSp = 15, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            "${s.paidLabel}: ${maskAmt(MoneyUtil.formatPaise(allFin.workerPaidPaise))}  •  ${s.stillToGive}: ${maskAmt(MoneyUtil.formatPaise(allFin.workerPendingDuePaise))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allFin.workerPendingDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Slate600,
                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("2. ${s.spentOnMaterialMachines}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(maskAmt(MoneyUtil.formatPaise(allFin.otherExpensesPaise)), fontSizeSp = 15, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = KarkhanaColors.Slate200)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("= ${s.totalSiteCost}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            TabularMoneyText(maskAmt(MoneyUtil.formatPaise(allFin.totalCommittedSpentPaise)), color = KarkhanaColors.Red700, fontSizeSp = 15, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.paymentReceived, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            TabularMoneyText(maskAmt(MoneyUtil.formatPaise(allFin.returnsInPaise)), color = KarkhanaColors.Green700, fontSizeSp = 15, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    Text(s.bySiteBreakdown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                }
                if (realSites.isEmpty()) {
                    item { EmptyState(AppIcons.Site, s.noSitesYet, s.addSite, onAddSite) }
                } else {
                    items(realSites, key = { it.id }) { site ->
                        val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                        KarkhanaCard(onClick = { onOpenSiteTab(site.id, 2) }, contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(site.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${s.paymentReceived}: ${maskAmt(MoneyUtil.formatPaise(fin.returnsInPaise))} • ${s.totalSiteCost}: ${maskAmt(MoneyUtil.formatPaise(fin.totalCommittedSpentPaise))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KarkhanaColors.Slate600,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                TabularMoneyText(
                                    maskAmt(MoneyUtil.formatPaise(fin.profitLossPaise, true)),
                                    color = if (hideMoney) KarkhanaColors.Slate600 else if (fin.profitLossPaise >= 0) KarkhanaColors.Green700 else KarkhanaColors.Red700,
                                    fontSizeSp = 15,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ==================== HOME TAB (Search + Section + Site Cards) ====================
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Full-width rounded search bar (searches Sites, Workers, Machines & Photos)
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                s.searchAllHint,
                                color = KarkhanaColors.Slate600,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(AppIcons.Search, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(Motion.quickTween()) + scaleIn(Motion.SnapSpring),
                                exit = fadeOut(Motion.quickTween()) + scaleOut(Motion.quickTween())
                            ) {
                                IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                                    Icon(AppIcons.Close, s.clearSearch, tint = KarkhanaColors.Slate600, modifier = Modifier.size(19.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = KarkhanaColors.CardWhite,
                            unfocusedContainerColor = KarkhanaColors.CardWhite,
                            focusedBorderColor = KarkhanaColors.Slate300,
                            unfocusedBorderColor = KarkhanaColors.Slate200
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isSearching) {
                    // Compact quick access row: Workers • Machines • Godown
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickPillChip(
                                label = "${s.workers} (${state.workers.size})",
                                onClick = onOpenWorkers,
                                modifier = Modifier.weight(1f)
                            )
                            QuickPillChip(
                                label = "${s.machines} (${state.machines.size})",
                                onClick = onOpenMachines,
                                modifier = Modifier.weight(1f)
                            )
                            state.godownSite?.let { g ->
                                QuickPillChip(
                                    label = s.godown.substringBefore(" /"),
                                    onClick = { onOpenSite(g.id) },
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }

                    // Section Header Row: "Sites (N)" + Volt Lime "+ New Site" pill
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "${s.sites} (${visibleSites.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${s.presentToday}: $presentToday/${assignedActiveWorkers.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KarkhanaColors.Slate600
                                )
                            }
                            val ctaBg = if (isDark) KarkhanaColors.Lime else Color(0xFF141414)
                            val ctaFg = if (isDark) KarkhanaColors.OnLime else Color(0xFFF5F5F5)
                            val ctaDotBg = if (isDark) Color(0xFF141414) else KarkhanaColors.Lime
                            val ctaDotFg = if (isDark) KarkhanaColors.Lime else Color(0xFF141414)
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = s.addSite
                                    }
                                    .bentoPress(0.94f, onClick = onAddSite),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = ctaBg,
                                    shape = CircleShape,
                                    shadowElevation = if (isDark) 0.dp else 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .padding(start = 8.dp, end = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(ctaDotBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(AppIcons.Add, null, tint = ctaDotFg, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            s.addSite,
                                            color = ctaFg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.1).sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visibleSites.isEmpty() && archivedSites.isEmpty()) {
                        item { EmptyState(AppIcons.Site, s.noSitesYet, s.addSite, onAddSite) }
                    } else {
                        items(visibleSites, key = { it.id }) { site ->
                            val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                            val idx = visibleSites.indexOfFirst { it.id == site.id }
                            SiteActivityCard(
                                site = site,
                                workerCount = state.workers.count { it.currentSiteId == site.id },
                                machineCount = state.machines.count { it.currentSiteId == site.id },
                                photoCount = state.sitePhotos.count { it.siteId == site.id },
                                fin = fin,
                                isPinned = site.id in state.pinnedSiteIds,
                                onOpenAttendance = { onOpenSiteTab(site.id, 0) },
                                onOpenMachines = { onOpenSiteTab(site.id, 1) },
                                onOpenMoney = { onOpenSiteTab(site.id, 2) },
                                onOpenPhotos = { onOpenSiteTab(site.id, 3) },
                                onArchiveToggle = { vm.setSiteArchived(site, archived = true) },
                                onTogglePin = { vm.togglePinSite(site.id) },
                                onMoveUp = if (idx > 0) ({ vm.moveSiteInOrder(site.id, -1) }) else null,
                                onMoveDown = if (idx in 0 until visibleSites.lastIndex) ({ vm.moveSiteInOrder(site.id, 1) }) else null
                            )
                        }
                        if (archivedSites.isNotEmpty()) {
                            item {
                                val archRot by animateFloatAsState(
                                    targetValue = if (showArchived) 90f else 0f,
                                    animationSpec = Motion.SettleSpring,
                                    label = "archChevRot"
                                )
                                Surface(
                                    color = KarkhanaColors.SubtleBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, KarkhanaColors.Slate200),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showArchived = !showArchived }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(AppIcons.Box, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                                            Text(
                                                "${s.archivedSites} (${archivedSites.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = KarkhanaColors.Slate600
                                            )
                                        }
                                        Icon(
                                            AppIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = KarkhanaColors.Slate600,
                                            modifier = Modifier.size(18.dp).graphicsLayer {
                                                rotationZ = archRot
                                            }
                                        )
                                    }
                                }
                            }
                            if (showArchived) {
                                items(archivedSites, key = { "arch_${it.id}" }) { site ->
                                    val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                                    SiteActivityCard(
                                        site = site,
                                        workerCount = state.workers.count { it.currentSiteId == site.id },
                                        machineCount = state.machines.count { it.currentSiteId == site.id },
                                        photoCount = state.sitePhotos.count { it.siteId == site.id },
                                        fin = fin,
                                        onOpenAttendance = { onOpenSiteTab(site.id, 0) },
                                        onOpenMachines = { onOpenSiteTab(site.id, 1) },
                                        onOpenMoney = { onOpenSiteTab(site.id, 2) },
                                        onOpenPhotos = { onOpenSiteTab(site.id, 3) },
                                        onArchiveToggle = { vm.setSiteArchived(site, archived = false) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val allEmpty = filteredSites.isEmpty() && filteredWorkers.isEmpty() &&
                        filteredMachines.isEmpty() && filteredPhotos.isEmpty()
                    if (allEmpty) {
                        item {
                            EmptyState(AppIcons.Search, s.noMatchingResults, s.clearFilter) { query = "" }
                        }
                    } else {
                        if (filteredSites.isNotEmpty()) {
                            item {
                                Text(
                                    "${s.sites} (${filteredSites.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KarkhanaColors.Slate600,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(filteredSites, key = { "sr_site_${it.id}" }) { site ->
                                if (site.isGodown) {
                                    val mCnt = state.machines.count { it.currentSiteId == site.id }
                                    KarkhanaCard(onClick = { onOpenSite(site.id) }, contentPadding = 14.dp) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(40.dp).clip(CircleShape).background(KarkhanaColors.SubtleBg),
                                                contentAlignment = Alignment.Center
                                            ) { Icon(AppIcons.Warehouse, null, tint = KarkhanaColors.Slate900, modifier = Modifier.size(20.dp)) }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.godown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("$mCnt ${s.machines}", style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                            }
                                            Icon(AppIcons.ArrowUpRight, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else {
                                    val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                                    SiteActivityCard(
                                        site = site,
                                        workerCount = state.workers.count { it.currentSiteId == site.id },
                                        machineCount = state.machines.count { it.currentSiteId == site.id },
                                        photoCount = state.sitePhotos.count { it.siteId == site.id },
                                        fin = fin,
                                        onOpenAttendance = { onOpenSiteTab(site.id, 0) },
                                        onOpenMachines = { onOpenSiteTab(site.id, 1) },
                                        onOpenMoney = { onOpenSiteTab(site.id, 2) },
                                        onOpenPhotos = { onOpenSiteTab(site.id, 3) }
                                    )
                                }
                            }
                        }
                        if (filteredWorkers.isNotEmpty()) {
                            item {
                                Text(
                                    "${s.workers} (${filteredWorkers.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KarkhanaColors.Slate600,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(filteredWorkers, key = { "sr_worker_${it.id}" }) { w ->
                                KarkhanaCard(onClick = { onOpenWorker(w.id) }, contentPadding = 12.dp) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LocalPhotoImage(
                                            photoPath = w.photoPath,
                                            fallbackIcon = AppIcons.Person,
                                            modifier = Modifier.size(42.dp),
                                            isCircular = true
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(w.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${w.roleTag} • ${state.siteName(w.currentSiteId, s)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KarkhanaColors.Slate600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(AppIcons.ArrowUpRight, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (filteredMachines.isNotEmpty()) {
                            item {
                                Text(
                                    "${s.machines} (${filteredMachines.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KarkhanaColors.Slate600,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(filteredMachines, key = { "sr_machine_${it.id}" }) { m ->
                                val (mLabel, mFg, mBg) = machineStateStyle(m.state, s)
                                KarkhanaCard(onClick = { onOpenMachine(m.id) }, contentPadding = 12.dp) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LocalPhotoImage(
                                            photoPath = m.photoPath,
                                            fallbackIcon = AppIcons.Wrench,
                                            modifier = Modifier.size(42.dp),
                                            isCircular = false
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${m.typeTag} • ${state.siteName(m.currentSiteId, s)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KarkhanaColors.Slate600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusPill(mLabel, mFg, mBg)
                                    }
                                }
                            }
                        }
                        if (filteredPhotos.isNotEmpty()) {
                            item {
                                Text(
                                    "${s.photosLabel} (${filteredPhotos.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KarkhanaColors.Slate600,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(filteredPhotos, key = { "sr_photo_${it.id}" }) { p ->
                                val pSite = state.sites.firstOrNull { it.id == p.siteId }
                                val targetTab = if (pSite?.isGodown == true) 1 else 3
                                KarkhanaCard(onClick = { onOpenSiteTab(p.siteId, targetTab) }, contentPadding = 12.dp) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LocalPhotoImage(
                                            photoPath = p.photoPath,
                                            fallbackIcon = AppIcons.Gallery,
                                            modifier = Modifier.size(46.dp),
                                            isCircular = false
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                p.caption.ifBlank { s.workPhotos },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${state.siteName(p.siteId, s)} • ${DateUtil.formatShortDateFromMs(p.takenAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KarkhanaColors.Slate600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(AppIcons.ArrowUpRight, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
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
}

@Composable
private fun HeaderIconCircle(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(46.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(KarkhanaColors.CardWhite)
                .border(1.dp, KarkhanaColors.Slate200, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun BottomDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTint = if (KarkhanaColors.palette.isDark) KarkhanaColors.Lime else KarkhanaColors.Slate900
    val inactiveTint = KarkhanaColors.Slate600
    val tint = if (selected) activeTint else inactiveTint
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroSubMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(KarkhanaColors.HeroCellBg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 11.sp, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        TabularMoneyText(value, color = color, fontSizeSp = 15, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickPillChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = KarkhanaColors.CardWhite,
        border = BorderStroke(1.dp, KarkhanaColors.Slate200)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = KarkhanaColors.Slate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Signature Site Activity Card (Reference 2 format + DESIGN.md tokens):
 * Header (photo/icon badge + title + metadata) -> 3 rounded stat sub-tiles ->
 * [Primary Pill | Money Pill | Photo Square].
 */
@Composable
private fun SiteActivityCard(
    site: SiteEntity,
    workerCount: Int,
    machineCount: Int,
    photoCount: Int,
    fin: com.karkhana.app.data.repository.FinancialSummary,
    isPinned: Boolean = false,
    onOpenAttendance: () -> Unit,
    onOpenMachines: () -> Unit,
    onOpenMoney: () -> Unit,
    onOpenPhotos: () -> Unit,
    onArchiveToggle: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    val (stLabel, stFg, stBg) = siteStatusStyle(site.status, s)
    val days = DateUtil.daysElapsed(site.createdAt)
    val meta = listOfNotNull(
        site.workType.ifBlank { null },
        if (days == 0) s.dayOne else "${s.startedLabel} ${DateUtil.formatShortDateFromMs(site.createdAt)} (${days}d)"
    ).joinToString(" • ")
    var showQuickMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        KarkhanaCard(
            onClick = onOpenAttendance,
            onLongClick = { showQuickMenu = true },
            contentPadding = 16.dp
        ) {
        // Card Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LocalPhotoImage(
                photoPath = site.photoPath,
                fallbackIcon = AppIcons.Site,
                modifier = Modifier.size(40.dp),
                isCircular = true,
                bgColor = KarkhanaColors.SubtleBg
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        site.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        AppIcons.ArrowUpRight,
                        contentDescription = null,
                        tint = KarkhanaColors.Slate600,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = KarkhanaColors.Slate600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (isPinned) {
                    StatusPill(s.pinnedBadge, KarkhanaColors.OnLime, KarkhanaColors.Lime)
                }
                StatusPill(stLabel, stFg, stBg)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 3 Equal-Width Rounded Stat Sub-Tiles (each opens its matching tab)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatSubTile("$workerCount", s.workers, Modifier.weight(1f), onClick = onOpenAttendance)
            StatSubTile("$machineCount", s.machines, Modifier.weight(1f), onClick = onOpenMachines)
            StatSubTile(
                MoneyUtil.formatPaise(fin.profitLossPaise, true),
                s.profitLoss,
                Modifier.weight(1.2f),
                valueColor = if (fin.profitLossPaise >= 0) KarkhanaColors.Green700 else KarkhanaColors.Red700,
                onClick = onOpenMoney
            )
        }

        Spacer(Modifier.height(12.dp))

        // Card Action Footer: [Primary Lime Pill | Secondary Pill | Photo Square]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = KarkhanaColors.Lime,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenAttendance)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(AppIcons.Check, null, tint = KarkhanaColors.OnLime, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        s.workers,
                        color = KarkhanaColors.OnLime,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                color = KarkhanaColors.SubtleBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, KarkhanaColors.Slate200),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenMoney)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(AppIcons.Rupee, null, tint = KarkhanaColors.Slate900, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        s.hisab,
                        color = KarkhanaColors.Slate900,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                color = KarkhanaColors.SubtleBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, KarkhanaColors.Slate200),
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPhotos)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(AppIcons.Gallery, s.workPhotos, tint = KarkhanaColors.Slate900, modifier = Modifier.size(17.dp))
                    if (photoCount > 0) {
                        Spacer(Modifier.width(3.dp))
                        Text("$photoCount", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KarkhanaColors.Slate900)
                    }
                }
            }
        }
        }
        DropdownMenu(
            expanded = showQuickMenu,
            onDismissRequest = { showQuickMenu = false },
            containerColor = KarkhanaColors.CardWhite
        ) {
            DropdownMenuItem(
                text = { Text(s.workers) },
                leadingIcon = { Icon(AppIcons.Workers, null, modifier = Modifier.size(18.dp)) },
                onClick = { showQuickMenu = false; onOpenAttendance() }
            )
            DropdownMenuItem(
                text = { Text(s.machines) },
                leadingIcon = { Icon(AppIcons.Wrench, null, modifier = Modifier.size(18.dp)) },
                onClick = { showQuickMenu = false; onOpenMachines() }
            )
            DropdownMenuItem(
                text = { Text(s.hisab) },
                leadingIcon = { Icon(AppIcons.Rupee, null, modifier = Modifier.size(18.dp)) },
                onClick = { showQuickMenu = false; onOpenMoney() }
            )
            DropdownMenuItem(
                text = { Text(s.workPhotos) },
                leadingIcon = { Icon(AppIcons.Gallery, null, modifier = Modifier.size(18.dp)) },
                onClick = { showQuickMenu = false; onOpenPhotos() }
            )
            if (onTogglePin != null || onMoveUp != null || onMoveDown != null) {
                HorizontalDivider(color = KarkhanaColors.Slate200)
                if (onTogglePin != null) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) s.unpinSite else s.pinSite) },
                        leadingIcon = { Icon(AppIcons.Check, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showQuickMenu = false; onTogglePin() }
                    )
                }
                if (onMoveUp != null) {
                    DropdownMenuItem(
                        text = { Text(s.moveUp) },
                        leadingIcon = { Icon(AppIcons.ArrowUpRight, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showQuickMenu = false; onMoveUp() }
                    )
                }
                if (onMoveDown != null) {
                    DropdownMenuItem(
                        text = { Text(s.moveDown) },
                        leadingIcon = { Icon(AppIcons.ArrowDownLeft, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showQuickMenu = false; onMoveDown() }
                    )
                }
            }
            if (onArchiveToggle != null) {
                HorizontalDivider(color = KarkhanaColors.Slate200)
                val isArch = site.status == com.karkhana.app.data.db.SiteStatus.ARCHIVED
                DropdownMenuItem(
                    text = { Text(if (isArch) s.restoreSite else s.archiveSite) },
                    leadingIcon = { Icon(AppIcons.Box, null, modifier = Modifier.size(18.dp)) },
                    onClick = { showQuickMenu = false; onArchiveToggle() }
                )
            }
        }
    }
}
