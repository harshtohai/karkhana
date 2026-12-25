package com.karkhana.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.AttendanceStatus
import com.karkhana.app.data.db.SiteEntity
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.AppLang
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil

@Composable
fun HomeScreen(
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    isDark: Boolean = false,
    onOpenSite: (Long) -> Unit,
    onOpenWorkers: () -> Unit,
    onOpenMachines: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddSite: () -> Unit,
    onQuickAction: () -> Unit
) {
    val s = LocalStrings.current
    val today = DateUtil.todayIso()
    val realSites = state.realSites
    val activeSitesCount = state.activeRealSites.size
    // Only count active workers assigned to a real site so unassigned bench workers don't skew attendance denominator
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
    var homeTab by rememberSaveable { mutableIntStateOf(0) }
    val allFin = remember(state.attendance, state.payments) { vm.siteFinancials(null, state) }
    val finBySite = remember(state.attendance, state.payments, realSites) {
        realSites.associate { it.id to vm.siteFinancials(it.id, state) }
    }

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        topBar = {
            Column {
                KarkhanaTopBar(
                    title = s.appName,
                    actions = {
                        IconButton(
                            onClick = { vm.toggleThemeMode(isDark) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                if (isDark) AppIcons.Sun else AppIcons.Moon,
                                contentDescription = s.toggleThemeDesc,
                                tint = Color(0xFFFEF3C7)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .semantics {
                                    role = Role.Button
                                    contentDescription = s.toggleLangDesc
                                }
                                .clickable { vm.toggleLang() }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = KarkhanaColors.Slate800,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (state.lang == AppLang.EN) "हिं" else "EN",
                                    color = Color(0xFFFEF3C7),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                            Icon(AppIcons.Settings, s.settings, tint = Color.White)
                        }
                    }
                )
                TabRow(
                    selectedTabIndex = homeTab,
                    containerColor = KarkhanaColors.CardWhite,
                    contentColor = KarkhanaColors.Slate900
                ) {
                    Tab(
                        selected = homeTab == 0,
                        onClick = { homeTab = 0 },
                        text = {
                            Text(
                                s.sites,
                                fontWeight = if (homeTab == 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = homeTab == 1,
                        onClick = { homeTab = 1 },
                        text = {
                            Text(
                                s.overallTab,
                                fontWeight = if (homeTab == 1) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onQuickAction,
                containerColor = KarkhanaColors.Amber600,
                contentColor = KarkhanaColors.OnAmber,
                icon = { Icon(AppIcons.Add, null) },
                text = { Text(s.quickAction, fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(min = 56.dp)
            )
        }
    ) { padding ->
        if (homeTab == 1) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    KarkhanaCard(bgColor = KarkhanaColors.HeroBg, borderColor = KarkhanaColors.HeroBorder) {
                        Text(s.overallMoneyTitle, style = MaterialTheme.typography.labelMedium, color = KarkhanaColors.HeroSubText)
                        Spacer(Modifier.height(2.dp))
                        TabularMoneyText(
                            text = MoneyUtil.formatPaise(allFin.profitLossPaise, true),
                            color = if (allFin.profitLossPaise >= 0) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                            fontSizeSp = 28
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.paymentReceived, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TabularMoneyText(MoneyUtil.formatPaise(allFin.returnsInPaise), color = Color(0xFFDCFCE7), fontSizeSp = 16)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(s.totalSiteCost, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.HeroSubText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TabularMoneyText(MoneyUtil.formatPaise(allFin.totalCommittedSpentPaise), color = Color(0xFFFEF3C7), fontSizeSp = 16)
                            }
                        }
                    }
                }
                item {
                    KarkhanaCard(contentPadding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("1. ${s.spentOnWorkers}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(MoneyUtil.formatPaise(allFin.wagesEarnedPaise), fontSizeSp = 15)
                        }
                        Text(
                            "${s.paidLabel}: ${MoneyUtil.formatPaise(allFin.workerPaidPaise)}  •  ${s.stillToGive}: ${MoneyUtil.formatPaise(allFin.workerPendingDuePaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allFin.workerPendingDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Slate600,
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("2. ${s.spentOnMaterialMachines}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TabularMoneyText(MoneyUtil.formatPaise(allFin.otherExpensesPaise), fontSizeSp = 15)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = KarkhanaColors.Slate200)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("= ${s.totalSiteCost}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TabularMoneyText(MoneyUtil.formatPaise(allFin.totalCommittedSpentPaise), color = KarkhanaColors.Red700, fontSizeSp = 16)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.paymentReceived, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TabularMoneyText(MoneyUtil.formatPaise(allFin.returnsInPaise), color = KarkhanaColors.Green700, fontSizeSp = 16)
                        }
                    }
                }
                item {
                    Text(s.bySiteBreakdown, style = MaterialTheme.typography.titleMedium)
                }
                if (realSites.isEmpty()) {
                    item {
                        EmptyState(AppIcons.Site, s.noSitesYet, s.addSite, onAddSite)
                    }
                } else {
                    items(realSites, key = { it.id }) { site ->
                        val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                        KarkhanaCard(onClick = { onOpenSite(site.id) }, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(site.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${s.paymentReceived}: ${MoneyUtil.formatPaise(fin.returnsInPaise)} • ${s.totalSiteCost}: ${MoneyUtil.formatPaise(fin.totalCommittedSpentPaise)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KarkhanaColors.Slate600,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                TabularMoneyText(
                                    MoneyUtil.formatPaise(fin.profitLossPaise, true),
                                    color = if (fin.profitLossPaise >= 0) KarkhanaColors.Green700 else KarkhanaColors.Red700,
                                    fontSizeSp = 16
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Focused top strip: Active Sites & Present Today (Profit/Loss stays site-based unless Overall tab is selected)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMetricTile(
                            label = s.activeSites,
                            value = "$activeSitesCount",
                            valueColor = KarkhanaColors.Slate900,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricTile(
                            label = s.presentToday,
                            value = "$presentToday/${assignedActiveWorkers.size}",
                            valueColor = KarkhanaColors.Green700,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Quick Access Directory Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickDirButton(
                            icon = AppIcons.Workers,
                            label = s.allWorkers,
                            count = state.workers.size,
                            onClick = onOpenWorkers,
                            modifier = Modifier.weight(1f)
                        )
                        QuickDirButton(
                            icon = AppIcons.Wrench,
                            label = s.allMachines,
                            count = state.machines.size,
                            onClick = onOpenMachines,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Godown Quick Card
                state.godownSite?.let { godown ->
                    item {
                        val mCount = state.machines.count { it.currentSiteId == godown.id }
                        KarkhanaCard(
                            onClick = { onOpenSite(godown.id) },
                            bgColor = KarkhanaColors.Amber50,
                            borderColor = KarkhanaColors.Amber100,
                            contentPadding = 12.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(KarkhanaColors.Amber100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(AppIcons.Warehouse, null, tint = KarkhanaColors.Amber700, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.godown, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$mCount ${s.machines}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
                                }
                                Icon(AppIcons.ChevronRight, null, tint = KarkhanaColors.Amber700)
                            }
                        }
                    }
                }

                // Sites section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.sites, style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onAddSite, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.addSite, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (realSites.isEmpty()) {
                    item {
                        EmptyState(
                            icon = AppIcons.Site,
                            message = s.noSitesYet,
                            actionLabel = s.addSite,
                            onAction = onAddSite
                        )
                    }
                } else {
                    items(realSites, key = { it.id }) { site ->
                        val fin = finBySite[site.id] ?: com.karkhana.app.data.repository.FinancialSummary()
                        SiteCardItem(
                            site = site,
                            workerCount = state.workers.count { it.currentSiteId == site.id },
                            machineCount = state.machines.count { it.currentSiteId == site.id },
                            fin = fin,
                            onClick = { onOpenSite(site.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    KarkhanaCard(modifier = modifier, contentPadding = 12.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KarkhanaColors.Slate700,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        TabularMoneyText(
            text = value,
            color = valueColor,
            fontSizeSp = 20
        )
    }
}

@Composable
private fun QuickDirButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = KarkhanaColors.CardWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, KarkhanaColors.Slate200)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = KarkhanaColors.Slate900, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = KarkhanaColors.Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = KarkhanaColors.Slate600,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiteCardItem(
    site: SiteEntity,
    workerCount: Int,
    machineCount: Int,
    fin: com.karkhana.app.data.repository.FinancialSummary,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    val (stLabel, stFg, stBg) = siteStatusStyle(site.status, s)
    KarkhanaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LocalPhotoImage(
                photoPath = site.photoPath,
                fallbackIcon = AppIcons.Site,
                modifier = Modifier.size(54.dp),
                bgColor = KarkhanaColors.Gray100
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        site.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusPill(stLabel, stFg, stBg)
                }
                val subtitle = listOf(site.workType, site.location).filter { it.isNotBlank() }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val days = DateUtil.daysElapsed(site.createdAt)
                val timeText = if (days == 0) s.dayOne else "${s.startedLabel} ${DateUtil.formatShortDateFromMs(site.createdAt)} • $days ${s.daysRunningSuffix}"
                Text(
                    timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = KarkhanaColors.Slate600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = KarkhanaColors.Slate200)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(AppIcons.Workers, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                    Text("$workerCount", style = MaterialTheme.typography.labelLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(AppIcons.Wrench, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(16.dp))
                    Text("$machineCount", style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.pendingLabel, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600, maxLines = 1)
                    TabularMoneyText(
                        MoneyUtil.formatPaise(fin.workerPendingDuePaise),
                        color = if (fin.workerPendingDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Slate600,
                        fontSizeSp = 14
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.profitLoss, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600, maxLines = 1)
                    TabularMoneyText(
                        MoneyUtil.formatPaise(fin.profitLossPaise, true),
                        color = if (fin.profitLossPaise >= 0) KarkhanaColors.Green700 else KarkhanaColors.Red700,
                        fontSizeSp = 14
                    )
                }
            }
        }
    }
}
