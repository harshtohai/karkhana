package com.karkhana.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.MoneyUtil

@Composable
fun WorkersDirectoryScreen(
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit,
    onOpenWorker: (Long) -> Unit,
    onAddWorker: () -> Unit,
    onOpenSite: ((Long) -> Unit)? = null
) {
    val s = LocalStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf("__ALL__") }
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80
        }
    }

    // Keep any role tags still used by existing workers filterable even if removed from Settings quick list
    val allRoleChoices = remember(state.roleTags, state.workers) {
        val extras = state.workers.map { it.roleTag }.filter { t ->
            t.isNotBlank() && state.roleTags.none { it.equals(t, ignoreCase = true) }
        }.distinct()
        state.roleTags + extras
    }

    val filtered = remember(state.workers, query, selectedRole) {
        state.workers.filter { w ->
            val matchRole = selectedRole == "__ALL__" || w.roleTag.equals(selectedRole, ignoreCase = true)
            val matchQ = query.isBlank() || w.name.contains(query, true) || w.phone.contains(query, true) || w.roleTag.contains(query, true)
            matchRole && matchQ
        }
    }
    val ledgerByWorker = remember(state.attendance, state.payments, filtered) {
        filtered.associate { it.id to vm.workerLedger(it.id, null, state) }
    }
    val isFiltering = query.isNotBlank() || selectedRole != "__ALL__"

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        topBar = {
            KarkhanaTopBar(title = "${s.allWorkers} (${state.workers.size})", onBack = onBack)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddWorker,
                expanded = fabExpanded,
                shape = RoundedCornerShape(999.dp),
                containerColor = KarkhanaColors.Lime,
                contentColor = KarkhanaColors.OnLime,
                icon = { Icon(AppIcons.Add, s.addWorker) },
                text = { Text(s.addWorker, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        s.searchHint,
                        color = KarkhanaColors.Slate600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(AppIcons.Search, null, tint = KarkhanaColors.Slate600, modifier = Modifier.size(20.dp)) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(AppIcons.Close, s.clearSearch, tint = KarkhanaColors.Slate600)
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KarkhanaColors.CardWhite,
                    unfocusedContainerColor = KarkhanaColors.CardWhite,
                    focusedBorderColor = KarkhanaColors.Slate300,
                    unfocusedBorderColor = KarkhanaColors.Slate200
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            )
            ChipSelectRow(
                items = listOf("__ALL__") + allRoleChoices,
                selected = selectedRole,
                labelMapper = { if (it == "__ALL__") s.allFilter else it },
                onSelect = { selectedRole = it }
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 92.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        if (isFiltering && state.workers.isNotEmpty()) {
                            EmptyState(AppIcons.Search, s.noMatchingResults, s.clearFilter) {
                                query = ""
                                selectedRole = "__ALL__"
                            }
                        } else {
                            EmptyState(AppIcons.Workers, s.noWorkersYet, s.addWorker, onAddWorker)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { worker ->
                        val ledger = ledgerByWorker[worker.id] ?: com.karkhana.app.data.repository.WorkerLedgerSummary()
                        val wage = state.latestWagePaise(worker.id)
                        val wSiteId = worker.currentSiteId
                        val clickableSite = wSiteId != null && onOpenSite != null
                        KarkhanaCard(onClick = { onOpenWorker(worker.id) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LocalPhotoImage(
                                    photoPath = worker.photoPath,
                                    fallbackIcon = AppIcons.Person,
                                    modifier = Modifier.size(52.dp),
                                    isCircular = true
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val dupCue = state.workerDisambiguator(worker)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            worker.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (dupCue != null) {
                                            Text(
                                                dupCue,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KarkhanaColors.Slate600,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(worker.roleTag, KarkhanaColors.Slate900, KarkhanaColors.Gray100)
                                        Text(
                                            "${MoneyUtil.formatPaise(wage)}${s.perDay}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = KarkhanaColors.Slate600,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (clickableSite) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onOpenSite?.invoke(wSiteId!!) }
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            Icon(AppIcons.Site, null, tint = KarkhanaColors.Blue700, modifier = Modifier.size(14.dp))
                                            Text(
                                                state.siteName(wSiteId, s),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = KarkhanaColors.Blue700,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            state.siteName(wSiteId, s),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            color = KarkhanaColors.Slate600,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(s.balanceDue, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                                    TabularMoneyText(
                                        MoneyUtil.formatPaise(ledger.balanceDuePaise),
                                        color = if (ledger.balanceDuePaise > 0) KarkhanaColors.Amber700 else KarkhanaColors.Green700,
                                        fontSizeSp = 15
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
