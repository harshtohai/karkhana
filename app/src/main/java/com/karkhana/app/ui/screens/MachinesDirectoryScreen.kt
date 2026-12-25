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
import com.karkhana.app.data.db.MachineState
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors

@Composable
fun MachinesDirectoryScreen(
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit,
    onOpenMachine: (Long) -> Unit,
    onAddMachine: () -> Unit,
    onOpenSite: ((Long) -> Unit)? = null
) {
    val s = LocalStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedState by rememberSaveable { mutableStateOf("__ALL__") }
    var moveTargetId by rememberSaveable { mutableStateOf<Long?>(null) }

    val filtered = remember(state.machines, query, selectedState) {
        state.machines.filter { m ->
            val matchState = selectedState == "__ALL__" || m.state == selectedState
            val matchQ = query.isBlank() || m.name.contains(query, true) || m.typeTag.contains(query, true) || m.serialNo.contains(query, true)
            matchState && matchQ
        }
    }
    val isFiltering = query.isNotBlank() || selectedState != "__ALL__"

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        topBar = {
            KarkhanaTopBar(title = "${s.allMachines} (${state.machines.size})", onBack = onBack)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddMachine,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                containerColor = KarkhanaColors.Lime,
                contentColor = KarkhanaColors.OnLime,
                icon = { Icon(AppIcons.Add, null) },
                text = { Text(s.addMachine, fontWeight = FontWeight.SemiBold) }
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
                items = listOf("__ALL__") + MachineState.ALL,
                selected = selectedState,
                labelMapper = { if (it == "__ALL__") s.allFilter else machineStateLabel(it, s) },
                onSelect = { selectedState = it }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 92.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        if (isFiltering && state.machines.isNotEmpty()) {
                            EmptyState(AppIcons.Search, s.noMatchingResults, s.clearFilter) {
                                query = ""
                                selectedState = "__ALL__"
                            }
                        } else {
                            EmptyState(AppIcons.Wrench, s.noMachinesYet, s.addMachine, onAddMachine)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { m ->
                        val (label, fg, bg) = machineStateStyle(m.state, s)
                        var showMachineMenu by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            KarkhanaCard(
                                onClick = { onOpenMachine(m.id) },
                                onLongClick = { showMachineMenu = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    LocalPhotoImage(
                                        photoPath = m.photoPath,
                                        fallbackIcon = AppIcons.Wrench,
                                        modifier = Modifier.size(62.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            m.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            listOf(m.typeTag, m.serialNo).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(label, fg, bg)
                                            val clickableSite = onOpenSite != null
                                            Text(
                                                state.siteName(m.currentSiteId, s),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (clickableSite) KarkhanaColors.Blue700 else KarkhanaColors.Slate600,
                                                fontWeight = if (clickableSite) FontWeight.Medium else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .let { if (clickableSite) it.clickable { onOpenSite?.invoke(m.currentSiteId) } else it }
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { moveTargetId = m.id },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(AppIcons.Swap, s.moveMachine, modifier = Modifier.size(18.dp))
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
                                    onClick = { showMachineMenu = false; moveTargetId = m.id }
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
                                            vm.updateMachineStateQuick(m, st)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    moveTargetId?.let { id ->
        val m = state.machines.firstOrNull { it.id == id }
        if (m == null) {
            moveTargetId = null
        } else {
            MoveMachineSheet(
                machine = m,
                state = state,
                onMove = { to, st, note, photo ->
                    vm.moveMachine(m, to, st, note, photo)
                    moveTargetId = null
                },
                onDismiss = { moveTargetId = null }
            )
        }
    }
}
