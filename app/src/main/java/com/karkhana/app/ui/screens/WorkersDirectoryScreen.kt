package com.karkhana.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                containerColor = KarkhanaColors.Lime,
                contentColor = KarkhanaColors.OnLime,
                icon = { Icon(AppIcons.Add, null) },
                text = { Text(s.addWorker, fontWeight = FontWeight.SemiBold) }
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
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(AppIcons.Search, null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(AppIcons.Close, s.clearSearch)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ChipSelectRow(
                items = listOf("__ALL__") + allRoleChoices,
                selected = selectedRole,
                labelMapper = { if (it == "__ALL__") s.allFilter else it },
                onSelect = { selectedRole = it }
            )
            LazyColumn(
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
                                    Text(
                                        worker.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(worker.roleTag, KarkhanaColors.Slate900, KarkhanaColors.Gray100)
                                        val wSiteId = worker.currentSiteId
                                        val clickableSite = wSiteId != null && onOpenSite != null
                                        Text(
                                            state.siteName(wSiteId, s),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            color = if (clickableSite) KarkhanaColors.Blue700 else KarkhanaColors.Slate600,
                                            fontWeight = if (clickableSite) FontWeight.Medium else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .let { if (clickableSite) it.clickable { onOpenSite?.invoke(wSiteId!!) } else it }
                                        )
                                    }
                                    Text(
                                        "${MoneyUtil.formatPaise(wage)}${s.perDay}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KarkhanaColors.Slate600
                                    )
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
