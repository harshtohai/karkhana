package com.karkhana.app.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.MachineState
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.DateUtil
import kotlinx.coroutines.launch

@Composable
fun MachineProfileScreen(
    machineId: Long,
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit,
    onOpenSite: ((Long) -> Unit)? = null
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var deleting by remember { mutableStateOf(false) }
    val machine = state.machines.firstOrNull { it.id == machineId }
    if (machine == null) {
        Scaffold(containerColor = KarkhanaColors.SurfaceBg, topBar = { KarkhanaTopBar(title = s.machines, onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                if (!deleting && state.isLoaded) Text(s.notFound)
                else CircularProgressIndicator()
            }
        }
        return
    }

    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showMove by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var viewingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val history = remember(state.machineTransfers, machineId) {
        state.machineTransfers.filter { it.machineId == machineId }.sortedByDescending { it.movedAt }
    }
    val (stLabel, stFg, stBg) = machineStateStyle(machine.state, s)

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            KarkhanaTopBar(
                title = machine.name,
                subtitle = machine.typeTag,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showEdit = true }, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Edit, s.editMachine, tint = KarkhanaColors.Slate900)
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { showDelete = true }, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Delete, "${s.delete} ${machine.name}", tint = KarkhanaColors.Red700)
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
            item {
                KarkhanaCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        LocalPhotoImage(
                            photoPath = machine.photoPath,
                            fallbackIcon = AppIcons.Wrench,
                            modifier = Modifier
                                .size(92.dp)
                                .let { mod ->
                                    if (!machine.photoPath.isNullOrBlank()) {
                                        mod.clip(RoundedCornerShape(12.dp)).clickable { viewingPhotoPath = machine.photoPath }
                                    } else mod
                                },
                            sizePx = 400,
                            contentDescription = machine.name
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(machine.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                listOf(machine.typeTag, machine.serialNo).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            StatusPill(stLabel, stFg, stBg)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = if (onOpenSite != null) {
                                    Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenSite(machine.currentSiteId) }
                                        .padding(horizontal = 4.dp)
                                } else Modifier
                            ) {
                                Icon(
                                    AppIcons.Site, null,
                                    tint = if (onOpenSite != null) KarkhanaColors.Blue700 else KarkhanaColors.Slate600,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "${s.currentLocation}: ${state.siteName(machine.currentSiteId, s)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (onOpenSite != null) KarkhanaColors.Blue700 else KarkhanaColors.Slate900
                                )
                                if (onOpenSite != null) {
                                    Icon(AppIcons.ChevronRight, s.viewSite, tint = KarkhanaColors.Blue700, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    if (machine.notes.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(machine.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showMove = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(AppIcons.Swap, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.moveMachine, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 1-tap Machine State Switcher (exact 4 states)
            item {
                KarkhanaCard(contentPadding = 12.dp) {
                    Text(s.machineState, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    ChipSelectRow(
                        items = MachineState.ALL,
                        selected = machine.state,
                        labelMapper = { machineStateLabel(it, s) },
                        onSelect = { newState ->
                            val lbl = machineStateLabel(newState, s)
                            vm.updateMachineStateQuick(
                                machine,
                                newState,
                                onDone = {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("${machine.name}: $lbl")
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
                Text("${s.transferHistory} (${history.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (history.isEmpty()) {
                item {
                    Text(s.noTransfersYet, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(history, key = { it.id }) { t ->
                    val (tLbl, tFg, tBg) = machineStateStyle(t.stateAtMove, s)
                    KarkhanaCard(contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "${if (t.fromSiteId == null) s.start else state.siteName(t.fromSiteId, s)}  →  ${state.siteName(t.toSiteId, s)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    DateUtil.formatDateTime(t.movedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KarkhanaColors.Slate600
                                )
                                StatusPill(tLbl, tFg, tBg)
                                if (t.note.isNotBlank()) {
                                    Text(t.note, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
                                }
                            }
                            if (t.photoPath != null) {
                                LocalPhotoImage(
                                    photoPath = t.photoPath,
                                    fallbackIcon = AppIcons.Gallery,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewingPhotoPath = t.photoPath },
                                    contentDescription = s.photo
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        MachineFormSheet(
            existing = machine, state = state, defaultSiteId = machine.currentSiteId,
            onSave = { name, type, serial, st, loc, photo, notes ->
                vm.saveMachine(
                    machine, name, type, serial, st, loc, photo, notes,
                    onDone = { showEdit = false },
                    onError = {
                        showEdit = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showEdit = false }
        )
    }
    if (showMove) {
        MoveMachineSheet(
            machine = machine, state = state,
            onMove = { to, st, note, photo ->
                vm.moveMachine(
                    machine, to, st, note, photo,
                    onDone = { showMove = false },
                    onError = {
                        showMove = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    }
                )
            },
            onDismiss = { showMove = false }
        )
    }
    if (showDelete) {
        ConfirmDeleteDialog(
            title = s.delete,
            message = "${s.confirmDelete} (${machine.name})",
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            onConfirm = {
                showDelete = false
                deleting = true
                vm.deleteMachine(
                    machine,
                    onError = {
                        deleting = false
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(s.actionFailed)
                        }
                    },
                    onDone = { onBack() }
                )
            },
            onDismiss = { showDelete = false }
        )
    }
    viewingPhotoPath?.let { path ->
        PhotoLightboxDialog(
            items = listOf(LightboxPhotoItem(id = machine.id, path = path, title = machine.name, subtitle = machine.typeTag)),
            initialIndex = 0,
            onDismiss = { viewingPhotoPath = null }
        )
    }
}
