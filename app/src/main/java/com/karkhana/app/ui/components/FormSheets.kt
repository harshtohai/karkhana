package com.karkhana.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.*
import com.karkhana.app.data.prefs.AppPrefs
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.ui.theme.holdRepeat
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarkhanaSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val s = LocalStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KarkhanaColors.CardWhite,
        dragHandle = { BottomSheetDefaults.DragHandle(color = KarkhanaColors.Slate300) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(AppIcons.Close, s.close)
                }
            }
            HorizontalDivider(color = KarkhanaColors.Slate200)
            content()
        }
    }
}

@Composable
private fun DateFieldWithPicker(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    warnFuture: Boolean = false
) {
    val s = LocalStrings.current
    var showPicker by remember { mutableStateOf(false) }
    val isValid = value.isBlank() || UiValidators.isValidIsoDate(value)
    val isFuture = warnFuture && UiValidators.isFutureIsoDate(value)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                placeholder = { Text("YYYY-MM-DD") },
                isError = !isValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedIconButton(
                onClick = { showPicker = true },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(AppIcons.Calendar, s.selectDate, tint = KarkhanaColors.Slate900)
            }
        }
        if (!isValid) {
            Text(s.invalidDate, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Red700)
        } else if (isFuture) {
            Text(s.futureDateWarn, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Amber700)
        }
    }

    if (showPicker) {
        KarkhanaDatePickerDialog(
            initialDateIso = if (UiValidators.isValidIsoDate(value)) value else DateUtil.todayIso(),
            onPicked = { picked -> onValueChange(picked) },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun QuickActionSheet(
    onDismiss: () -> Unit,
    onAddSite: () -> Unit,
    onAddWorker: () -> Unit,
    onAddMachine: () -> Unit,
    onRecordPayment: () -> Unit,
    onMoveMachine: () -> Unit,
    hasSites: Boolean,
    hasMachines: Boolean
) {
    val s = LocalStrings.current
    KarkhanaSheet(title = s.quickAction, onDismiss = onDismiss) {
        QuickActionRow(AppIcons.Site, s.addSite, KarkhanaColors.Amber100, KarkhanaColors.Amber700) {
            onDismiss(); onAddSite()
        }
        if (hasSites) {
            QuickActionRow(AppIcons.Workers, s.addWorker, KarkhanaColors.Green100, KarkhanaColors.Green700) {
                onDismiss(); onAddWorker()
            }
            QuickActionRow(AppIcons.Rupee, s.addPayment, KarkhanaColors.Blue100, KarkhanaColors.Blue700) {
                onDismiss(); onRecordPayment()
            }
        }
        QuickActionRow(AppIcons.Wrench, s.addMachine, KarkhanaColors.Gray100, KarkhanaColors.Slate900) {
            onDismiss(); onAddMachine()
        }
        if (hasMachines) {
            QuickActionRow(AppIcons.Swap, s.moveMachine, KarkhanaColors.Amber100, KarkhanaColors.Amber700) {
                onDismiss(); onMoveMachine()
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KarkhanaColors.SurfaceBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(AppIcons.ChevronRight, null, tint = KarkhanaColors.Slate500)
    }
}

@Composable
fun SiteFormSheet(
    existing: SiteEntity?,
    onSave: (SiteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var location by remember { mutableStateOf(existing?.location ?: "") }
    var clientName by remember { mutableStateOf(existing?.clientName ?: "") }
    var clientPhone by remember { mutableStateOf(existing?.clientPhone ?: "") }
    var workType by remember { mutableStateOf(existing?.workType ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: SiteStatus.ACTIVE) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var photoPath by remember { mutableStateOf(existing?.photoPath) }
    var saving by remember { mutableStateOf(false) }

    KarkhanaSheet(
        title = if (existing == null) s.addSite else s.editSite,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        PhotoPickerRow(photoPath, "site", AppIcons.Site) { photoPath = it }
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text(s.siteName + " *") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = workType, onValueChange = { workType = it },
            label = { Text(s.workType) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = location, onValueChange = { location = it },
            label = { Text(s.location) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = clientName, onValueChange = { clientName = it },
            label = { Text(s.clientName) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = clientPhone, onValueChange = { clientPhone = it },
            label = { Text(s.clientPhone) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Text(s.changeStatus, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = SiteStatus.ALL,
            selected = status,
            labelMapper = { siteStatusLabel(it, s) },
            onSelect = { status = it }
        )
        OutlinedTextField(
            value = notes, onValueChange = { notes = it },
            label = { Text(s.notes) },
            maxLines = 3, modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (saving) return@Button
                saving = true
                onSave(
                    (existing ?: SiteEntity(name = name.trim())).copy(
                        name = name.trim(),
                        location = location.trim(),
                        clientName = clientName.trim(),
                        clientPhone = clientPhone.trim(),
                        workType = workType.trim(),
                        status = status,
                        notes = notes.trim(),
                        photoPath = photoPath
                    )
                )
            },
            enabled = name.isNotBlank() && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun WorkerFormSheet(
    existing: WorkerEntity?,
    state: KarkhanaUiState,
    defaultSiteId: Long?,
    onSave: (name: String, phone: String, roleTag: String, photoPath: String?, siteId: Long?, wagePaise: Long?, effectiveFrom: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var roleTag by remember { mutableStateOf(existing?.roleTag ?: state.roleTags.firstOrNull() ?: "Helper") }
    var customRole by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf(existing?.photoPath) }
    var siteId by remember {
        mutableStateOf<Long?>(
            if (existing != null) existing.currentSiteId
            else (defaultSiteId ?: state.activeRealSites.firstOrNull()?.id)
        )
    }
    val existingWage = existing?.let { state.latestWagePaise(it.id) } ?: 0L
    var wageText by remember { mutableStateOf(if (existing == null) "" else MoneyUtil.paiseToInput(existingWage)) }
    // Default to latest rate's effectiveFrom when editing so phone/name edits don't create duplicate wage rows
    var effectiveDate by remember {
        mutableStateOf(
            existing?.let { state.latestWageEffectiveDate(it.id) } ?: DateUtil.todayIso()
        )
    }
    var saving by remember { mutableStateOf(false) }

    val selectableSites = state.realSites
    val wageInvalid = wageText.isNotBlank() && UiValidators.parsePositivePaiseStrict(wageText) == null
    val dateValid = UiValidators.isValidIsoDate(effectiveDate)

    KarkhanaSheet(
        title = if (existing == null) s.addWorker else s.editWorker,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        PhotoPickerRow(photoPath, "worker", AppIcons.Person) { photoPath = it }
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text(s.name + " *") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone, onValueChange = { phone = it },
            label = { Text(s.phone) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Text(s.roleTag, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = state.roleTags,
            selected = if (customRole.isBlank()) roleTag else "",
            onSelect = { roleTag = it; customRole = "" }
        )
        OutlinedTextField(
            value = customRole, onValueChange = { customRole = it },
            label = { Text("${s.addTagHint} (${s.roleTag})") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = wageText, onValueChange = { wageText = it },
            label = { Text(s.dailyWage) },
            isError = wageInvalid,
            supportingText = if (wageInvalid) ({ Text(s.invalidAmount, color = KarkhanaColors.Red700) }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        DateFieldWithPicker(
            value = effectiveDate,
            label = s.effectiveFrom,
            onValueChange = { effectiveDate = it }
        )
        Text(s.assignSite, style = MaterialTheme.typography.titleSmall)
        val siteIds = listOf<Long?>(null) + selectableSites.map { it.id }
        ChipSelectRow(
            items = siteIds.map { it?.toString() ?: "none" },
            selected = siteId?.toString() ?: "none",
            labelMapper = { key -> if (key == "none") s.unassigned else state.siteName(key.toLongOrNull(), s) },
            onSelect = { key -> siteId = if (key == "none") null else key.toLongOrNull() }
        )
        Button(
            onClick = {
                if (saving) return@Button
                saving = true
                val finalRole = customRole.trim().ifEmpty { roleTag }
                val parsedWage = if (wageText.isBlank()) null else UiValidators.parsePositivePaiseStrict(wageText)
                onSave(
                    name.trim(),
                    phone.trim(),
                    finalRole,
                    photoPath,
                    siteId,
                    parsedWage,
                    effectiveDate.trim()
                )
            },
            enabled = name.isNotBlank() && !wageInvalid && dateValid && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MachineFormSheet(
    existing: MachineEntity?,
    state: KarkhanaUiState,
    defaultSiteId: Long?,
    onSave: (name: String, typeTag: String, serialNo: String, machineState: String, locationSiteId: Long, photoPath: String?, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var typeTag by remember { mutableStateOf(existing?.typeTag ?: AppPrefs.DEFAULT_MACHINE_TYPES.first()) }
    var serialNo by remember { mutableStateOf(existing?.serialNo ?: "") }
    var machineState by remember { mutableStateOf(existing?.state ?: MachineState.WORKING) }
    var locationSiteId by remember {
        mutableLongStateOf(
            existing?.currentSiteId
                ?: defaultSiteId
                ?: state.godownSite?.id
                ?: state.sites.firstOrNull()?.id
                ?: 0L
        )
    }
    var photoPath by remember { mutableStateOf(existing?.photoPath) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    KarkhanaSheet(
        title = if (existing == null) s.addMachine else s.editMachine,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        PhotoPickerRow(photoPath, "machine", AppIcons.Wrench) { photoPath = it }
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text(s.machineName + " *") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Text(s.machineType, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = AppPrefs.DEFAULT_MACHINE_TYPES,
            selected = typeTag,
            onSelect = { typeTag = it }
        )
        OutlinedTextField(
            value = typeTag, onValueChange = { typeTag = it },
            label = { Text(s.machineType) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = serialNo, onValueChange = { serialNo = it },
            label = { Text(s.serialTag) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Text(s.machineState, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = MachineState.ALL,
            selected = machineState,
            labelMapper = { machineStateLabel(it, s) },
            onSelect = { machineState = it }
        )
        if (state.sites.isNotEmpty()) {
            Text(s.currentLocation, style = MaterialTheme.typography.titleSmall)
            ChipSelectRow(
                items = state.sites.map { it.id.toString() },
                selected = locationSiteId.toString(),
                labelMapper = { idStr -> state.siteName(idStr.toLongOrNull(), s) },
                onSelect = { idStr -> idStr.toLongOrNull()?.let { locationSiteId = it } }
            )
        }
        OutlinedTextField(
            value = notes, onValueChange = { notes = it },
            label = { Text(s.notes) },
            maxLines = 2, modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (saving) return@Button
                saving = true
                onSave(name.trim(), typeTag.trim(), serialNo.trim(), machineState, locationSiteId, photoPath, notes.trim())
            },
            enabled = name.isNotBlank() && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MoveMachineSheet(
    machine: MachineEntity,
    state: KarkhanaUiState,
    onMove: (toSiteId: Long, newState: String, note: String, photoPath: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val destinations = remember(state.sites, machine.currentSiteId) {
        state.sites.filter { it.id != machine.currentSiteId }
    }
    var toSiteId by remember { mutableLongStateOf(destinations.firstOrNull()?.id ?: 0L) }
    var newState by remember { mutableStateOf(machine.state) }
    var note by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    KarkhanaSheet(
        title = "${s.moveMachine}: ${machine.name}",
        onDismiss = { if (!saving) onDismiss() }
    ) {
        Text(
            "${s.fromLocation}: ${state.siteName(machine.currentSiteId, s)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (destinations.isEmpty()) {
            Text(s.onlyOneLocation, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Amber700)
        } else {
            Text(s.toLocation, style = MaterialTheme.typography.titleSmall)
            ChipSelectRow(
                items = destinations.map { it.id.toString() },
                selected = toSiteId.toString(),
                labelMapper = { state.siteName(it.toLongOrNull(), s) },
                onSelect = { idStr -> idStr.toLongOrNull()?.let { toSiteId = it } }
            )
            Text(s.machineState, style = MaterialTheme.typography.titleSmall)
            ChipSelectRow(
                items = MachineState.ALL,
                selected = newState,
                labelMapper = { machineStateLabel(it, s) },
                onSelect = { newState = it }
            )
            PhotoPickerRow(photoPath, "transfer", AppIcons.Wrench) { photoPath = it }
            OutlinedTextField(
                value = note, onValueChange = { note = it },
                label = { Text(s.notes) },
                maxLines = 2, modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (saving) return@Button
                    saving = true
                    onMove(toSiteId, newState, note.trim(), photoPath)
                },
                enabled = toSiteId > 0L && toSiteId != machine.currentSiteId && !saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(AppIcons.Swap, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (saving) s.saving else s.moveMachine, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AddConsumableSheet(
    state: KarkhanaUiState,
    onSave: (name: String, unit: String, initialQty: Double, costPaise: Long?, mode: String, partyName: String, partyNumber: String, paidBy: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("pkt") }
    var qtyText by remember { mutableStateOf("1") }
    var costText by remember { mutableStateOf("") }
    var manualCost by remember { mutableStateOf(false) }
    var logExpense by remember { mutableStateOf(true) }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var partyName by remember { mutableStateOf("") }
    var partyNumber by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf(state.paidByTags.firstOrNull() ?: "Self") }
    var saving by remember { mutableStateOf(false) }

    val matchedRate = state.consumableRateFor(name)
    val parsedQty = UiValidators.parsePositiveQtyStrict(qtyText)
    val qtyInvalid = qtyText.isNotBlank() && parsedQty == null
    LaunchedEffect(matchedRate, parsedQty, manualCost) {
        if (!manualCost && matchedRate != null && parsedQty != null && parsedQty > 0.0 && matchedRate.defaultRatePaise > 0L) {
            val totalPaise = kotlin.math.round(matchedRate.defaultRatePaise * parsedQty).toLong()
            costText = MoneyUtil.paiseToInput(totalPaise)
        }
    }
    val parsedCost = UiValidators.parsePositivePaiseStrict(costText)
    val costInvalid = costText.isNotBlank() && parsedCost == null
    val costNeedsQty = parsedCost != null && parsedCost > 0L && logExpense && (parsedQty == null || parsedQty <= 0.0)
    val presetNames = remember(state.consumableRates) {
        state.consumableRates.map { it.name }.ifEmpty { AppPrefs.DEFAULT_CONSUMABLE_PRESETS.map { it.first } }
    }

    KarkhanaSheet(
        title = s.addConsumable,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        ChipSelectRow(
            items = presetNames,
            selected = name,
            onSelect = { picked ->
                name = picked
                val rc = state.consumableRateFor(picked)
                unit = rc?.unit ?: AppPrefs.DEFAULT_CONSUMABLE_PRESETS.firstOrNull { it.first == picked }?.second ?: "pcs"
                manualCost = false
            }
        )
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text(s.itemName + " *") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = unit, onValueChange = { unit = it },
            label = { Text(s.unit) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = qtyText, onValueChange = { qtyText = it },
            label = { Text(s.quantity) },
            isError = qtyInvalid || costNeedsQty,
            supportingText = when {
                qtyInvalid -> ({ Text(s.invalidQty, color = KarkhanaColors.Red700) })
                costNeedsQty -> ({ Text(s.costNeedsQty, color = KarkhanaColors.Red700) })
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = costText,
            onValueChange = {
                costText = it
                manualCost = it.isNotBlank()
            },
            label = { Text(s.optionalCost) },
            isError = costInvalid,
            supportingText = when {
                costInvalid -> ({ Text(s.invalidAmount, color = KarkhanaColors.Red700) })
                !manualCost && matchedRate != null && matchedRate.defaultRatePaise > 0L -> ({
                    Text("${s.autoRateApplied} (${MoneyUtil.formatPaise(matchedRate.defaultRatePaise)}/${matchedRate.unit})", color = KarkhanaColors.Green700)
                })
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        if (parsedCost != null && parsedCost > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = logExpense, onCheckedChange = { logExpense = it })
                Text(s.logPurchaseExpense, style = MaterialTheme.typography.bodyMedium)
            }
            if (logExpense) {
                ChipSelectRow(PaymentMode.ALL, mode, { paymentModeLabel(it, s) }) { mode = it }
                OutlinedTextField(
                    value = partyName, onValueChange = { partyName = it },
                    label = { Text(s.partyShopName) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partyNumber, onValueChange = { partyNumber = it },
                    label = { Text(s.phoneUpiNumber) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                ChipSelectRow(state.paidByTags, paidBy) { paidBy = it }
            }
        }
        Button(
            onClick = {
                if (saving) return@Button
                saving = true
                onSave(
                    name.trim(),
                    unit.trim().ifEmpty { "pcs" },
                    parsedQty ?: 0.0,
                    if (logExpense && (parsedQty ?: 0.0) > 0.0) parsedCost else null,
                    mode,
                    partyName.trim(),
                    partyNumber.trim(),
                    paidBy
                )
            },
            enabled = name.isNotBlank() && !qtyInvalid && !costInvalid && !costNeedsQty && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ConsumableLogSheet(
    consumable: ConsumableEntity,
    direction: String,
    state: KarkhanaUiState,
    currentStockLeft: Double = Double.MAX_VALUE,
    onSave: (qty: Double, note: String, costPaise: Long?, mode: String, partyName: String, partyNumber: String, paidBy: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val isAdd = direction == ConsumableDirection.ADDED
    val hasFiniteStock = currentStockLeft < Double.MAX_VALUE / 2
    val defaultQty = if (!isAdd && hasFiniteStock && currentStockLeft > 0.0 && currentStockLeft < 1.0) currentStockLeft else 1.0
    var qtyText by remember(consumable.id, direction) { mutableStateOf(MoneyUtil.formatQty(defaultQty)) }
    var note by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var manualCost by remember(consumable.id, direction) { mutableStateOf(false) }
    var logExpense by remember { mutableStateOf(true) }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var partyName by remember { mutableStateOf("") }
    var partyNumber by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf(state.paidByTags.firstOrNull() ?: "Self") }
    var saving by remember { mutableStateOf(false) }

    val matchedRate = remember(state.consumableRates, consumable.name) { state.consumableRateFor(consumable.name) }
    val parsedQty = UiValidators.parsePositiveQtyStrict(qtyText)
    val qtyInvalid = qtyText.isNotBlank() && parsedQty == null
    LaunchedEffect(isAdd, matchedRate, parsedQty, manualCost) {
        if (isAdd && !manualCost && matchedRate != null && parsedQty != null && parsedQty > 0.0 && matchedRate.defaultRatePaise > 0L) {
            val totalPaise = kotlin.math.round(matchedRate.defaultRatePaise * parsedQty).toLong()
            costText = MoneyUtil.paiseToInput(totalPaise)
        }
    }
    val parsedCost = UiValidators.parsePositivePaiseStrict(costText)
    val costInvalid = costText.isNotBlank() && parsedCost == null
    val exceedsStock = !isAdd && parsedQty != null && parsedQty > currentStockLeft
    val sliderMaxInt = if (isAdd) 50 else if (hasFiniteStock) kotlin.math.floor(currentStockLeft).toInt().coerceAtLeast(1) else 50
    val accentColor = if (isAdd) KarkhanaColors.Green700 else KarkhanaColors.Amber700
    val afterLeft = if (hasFiniteStock) {
        if (isAdd) currentStockLeft + (parsedQty ?: 0.0) else (currentStockLeft - (parsedQty ?: 0.0))
    } else null

    KarkhanaSheet(
        title = "${if (isAdd) "+ ${s.added}" else "− ${s.used}"}: ${consumable.name}",
        onDismiss = { if (!saving) onDismiss() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val canDec = (parsedQty ?: 1.0) > 1.0 && !saving
            Surface(
                color = if (canDec) KarkhanaColors.SubtleBg else KarkhanaColors.Gray100,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (canDec) KarkhanaColors.Slate300 else KarkhanaColors.Slate200),
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .holdRepeat(enabled = canDec) {
                        val cur = UiValidators.parsePositiveQtyStrict(qtyText) ?: 1.0
                        val next = (cur - 1.0).coerceAtLeast(1.0)
                        qtyText = MoneyUtil.formatQty(next)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "−",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canDec) KarkhanaColors.Slate900 else KarkhanaColors.Slate600
                    )
                }
            }
            OutlinedTextField(
                value = qtyText, onValueChange = { qtyText = it },
                label = { Text("${s.quantity} (${consumable.unit}) *") },
                isError = qtyInvalid,
                supportingText = when {
                    qtyInvalid -> ({ Text(s.invalidQty, color = KarkhanaColors.Red700) })
                    exceedsStock -> ({ Text("${s.insufficientStock} (${MoneyUtil.formatQty(currentStockLeft)} ${consumable.unit})", color = KarkhanaColors.Amber700) })
                    else -> ({ Text(s.holdToRepeatHint, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600) })
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true, modifier = Modifier.weight(1f)
            )
            Surface(
                color = if (!saving) KarkhanaColors.SubtleBg else KarkhanaColors.Gray100,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (!saving) KarkhanaColors.Slate300 else KarkhanaColors.Slate200),
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .holdRepeat(enabled = !saving) {
                        val cur = UiValidators.parsePositiveQtyStrict(qtyText) ?: 0.0
                        val next = kotlin.math.floor(cur) + 1.0
                        qtyText = MoneyUtil.formatQty(next)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "+",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!saving) KarkhanaColors.Slate900 else KarkhanaColors.Slate600
                    )
                }
            }
        }
        if (sliderMaxInt >= 2) {
            val sliderVal = (parsedQty ?: 1.0).toFloat().coerceIn(1f, sliderMaxInt.toFloat())
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = sliderVal,
                    onValueChange = { v ->
                        qtyText = kotlin.math.round(v).toInt().coerceIn(1, sliderMaxInt).toString()
                    },
                    valueRange = 1f..sliderMaxInt.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = KarkhanaColors.Gray100
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("1", style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                    if (afterLeft != null) {
                        Text(
                            "${s.left}: ${MoneyUtil.formatQty(afterLeft)} ${consumable.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (afterLeft < 0.0) KarkhanaColors.Red700 else KarkhanaColors.Slate600
                        )
                    }
                    Text(
                        "$sliderMaxInt ${consumable.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KarkhanaColors.Slate600
                    )
                }
            }
        } else if (afterLeft != null) {
            Text(
                "${s.left}: ${MoneyUtil.formatQty(afterLeft)} ${consumable.unit}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (afterLeft < 0.0) KarkhanaColors.Red700 else KarkhanaColors.Slate600
            )
        }
        if (isAdd) {
            OutlinedTextField(
                value = costText,
                onValueChange = {
                    costText = it
                    manualCost = it.isNotBlank()
                },
                label = { Text(s.optionalCost) },
                isError = costInvalid,
                supportingText = when {
                    costInvalid -> ({ Text(s.invalidAmount, color = KarkhanaColors.Red700) })
                    !manualCost && matchedRate != null && matchedRate.defaultRatePaise > 0L -> ({
                        Text("${s.autoRateApplied} (${MoneyUtil.formatPaise(matchedRate.defaultRatePaise)}/${matchedRate.unit})", color = KarkhanaColors.Green700)
                    })
                    else -> null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            if (parsedCost != null && parsedCost > 0L) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = logExpense, onCheckedChange = { logExpense = it })
                    Text(s.logPurchaseExpense, style = MaterialTheme.typography.bodyMedium)
                }
                if (logExpense) {
                    ChipSelectRow(PaymentMode.ALL, mode, { paymentModeLabel(it, s) }) { mode = it }
                    OutlinedTextField(
                        value = partyName, onValueChange = { partyName = it },
                        label = { Text(s.partyShopName) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = partyNumber, onValueChange = { partyNumber = it },
                        label = { Text(s.phoneUpiNumber) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    ChipSelectRow(state.paidByTags, paidBy) { paidBy = it }
                }
            }
        }
        OutlinedTextField(
            value = note, onValueChange = { note = it },
            label = { Text(s.notes) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val qty = parsedQty ?: return@Button
                if (saving) return@Button
                saving = true
                val costPaise = if (isAdd && logExpense) parsedCost else null
                onSave(qty, note.trim(), costPaise, mode, partyName.trim(), partyNumber.trim(), paidBy)
            },
            enabled = parsedQty != null && (!isAdd || !costInvalid) && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PaymentFormSheet(
    state: KarkhanaUiState,
    defaultSiteId: Long?,
    defaultWorkerId: Long? = null,
    defaultCategory: String? = null,
    existing: PaymentEntity? = null,
    duplicateFrom: PaymentEntity? = null,
    onSave: (PaymentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val src = existing ?: duplicateFrom
    val realSites = state.realSites.ifEmpty { state.sites }
    var siteId by remember {
        mutableLongStateOf(src?.siteId ?: defaultSiteId ?: realSites.firstOrNull()?.id ?: 0L)
    }
    var category by remember {
        mutableStateOf(
            src?.category
                ?: defaultCategory
                ?: if (defaultWorkerId != null) PaymentCategory.WORKER_ADVANCE else PaymentCategory.CLIENT_RETURN
        )
    }
    var workerId by remember { mutableStateOf<Long?>(src?.workerId ?: defaultWorkerId) }
    var amountText by remember { mutableStateOf(src?.let { MoneyUtil.paiseToInput(it.amountPaise) } ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: DateUtil.todayIso()) }
    var mode by remember { mutableStateOf(src?.mode ?: PaymentMode.CASH) }
    val prefillWorker = state.workers.firstOrNull { it.id == (src?.workerId ?: defaultWorkerId) }
    var partyName by remember { mutableStateOf(src?.partyName ?: prefillWorker?.name ?: "") }
    var partyNumber by remember { mutableStateOf(src?.partyNumber ?: prefillWorker?.phone ?: "") }
    var paidByTag by remember { mutableStateOf(src?.paidByTag ?: state.paidByTags.firstOrNull() ?: "Self") }
    var refNote by remember { mutableStateOf(src?.refNote ?: "") }
    var receiptPhoto by remember { mutableStateOf(existing?.receiptPhotoPath) }
    var saving by remember { mutableStateOf(false) }

    val needsWorker = PaymentCategory.isWorkerPayment(category)
    val amtPaise = UiValidators.parsePositivePaiseStrict(amountText)
    val amtInvalid = amountText.isNotBlank() && amtPaise == null
    val dateValid = UiValidators.isValidIsoDate(date)

    val isWorkerMode = defaultWorkerId != null && existing == null
    val categoryChoices = if (isWorkerMode || (existing != null && PaymentCategory.isWorkerPayment(existing.category))) {
        listOf(
            PaymentCategory.WORKER_ADVANCE,
            PaymentCategory.WAGE_SETTLEMENT,
            PaymentCategory.WORKER_BONUS,
            PaymentCategory.WORKER_DEDUCTION
        )
    } else {
        listOf(
            PaymentCategory.CLIENT_RETURN,
            PaymentCategory.MATERIAL,
            PaymentCategory.TRANSPORT,
            PaymentCategory.MACHINE_REPAIR,
            PaymentCategory.FOOD_MISC,
            PaymentCategory.WORKER_ADVANCE,
            PaymentCategory.WAGE_SETTLEMENT,
            PaymentCategory.WORKER_BONUS,
            PaymentCategory.WORKER_DEDUCTION
        )
    }

    val overAdvancePaise: Long? = remember(workerId, category, amtPaise, state.attendance, state.payments, existing) {
        val wid = workerId ?: return@remember null
        val entered = amtPaise ?: return@remember null
        if (entered <= 0L) return@remember null
        if (category != PaymentCategory.WORKER_ADVANCE && category != PaymentCategory.WAGE_SETTLEMENT && category != PaymentCategory.WORKER_DEDUCTION) {
            return@remember null
        }
        val otherPayments = if (existing != null) state.payments.filter { it.id != existing.id } else state.payments
        var attEarned = 0L
        val halfUnitsByRate = HashMap<Long, Long>()
        for (a in state.attendance) {
            if (a.workerId != wid) continue
            val u = when (a.status) {
                AttendanceStatus.PRESENT -> 2L
                AttendanceStatus.HALF_DAY -> 1L
                else -> 0L
            }
            if (u != 0L) halfUnitsByRate[a.rateSnapshotPaise] = (halfUnitsByRate[a.rateSnapshotPaise] ?: 0L) + u
        }
        for ((rate, hu) in halfUnitsByRate) {
            val n = rate * hu
            attEarned += if (n >= 0L) (n + 1L) / 2L else (n - 1L) / 2L
        }
        var paid = 0L
        var bonus = 0L
        var ded = 0L
        for (p in otherPayments) {
            if (p.workerId != wid) continue
            when (p.category) {
                PaymentCategory.WORKER_ADVANCE, PaymentCategory.WAGE_SETTLEMENT -> paid += p.amountPaise
                PaymentCategory.WORKER_BONUS -> bonus += p.amountPaise
                PaymentCategory.WORKER_DEDUCTION -> ded += p.amountPaise
            }
        }
        val dueBefore = (attEarned + bonus - ded) - paid
        val dueAfter = dueBefore - entered
        if (dueAfter < 0L) -dueAfter else null
    }

    val sheetTitle = when {
        existing != null -> s.editPayment
        duplicateFrom != null -> s.duplicateForToday
        prefillWorker != null && defaultWorkerId != null -> "${s.addPayment}: ${prefillWorker.name}"
        else -> s.addPayment
    }

    KarkhanaSheet(
        title = sheetTitle,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        Text(s.paymentType, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = categoryChoices,
            selected = category,
            labelMapper = { paymentCategoryLabel(it, s) },
            onSelect = { nextCat ->
                val wasWorker = PaymentCategory.isWorkerPayment(category)
                val nowWorker = PaymentCategory.isWorkerPayment(nextCat)
                category = nextCat
                if (wasWorker && !nowWorker && existing == null) {
                    val prevWorker = state.workers.firstOrNull { it.id == workerId }
                    if (prevWorker != null && partyName == prevWorker.name) partyName = ""
                    if (prevWorker != null && partyNumber == prevWorker.phone) partyNumber = ""
                    workerId = null
                }
            }
        )

        if (realSites.size > 1 && (!isWorkerMode || prefillWorker?.currentSiteId == null)) {
            Text(s.assignSite, style = MaterialTheme.typography.titleSmall)
            ChipSelectRow(
                items = realSites.map { it.id.toString() },
                selected = siteId.toString(),
                labelMapper = { state.siteName(it.toLongOrNull(), s) },
                onSelect = { idStr ->
                    idStr.toLongOrNull()?.let { nextSite ->
                        if (nextSite != siteId) {
                            siteId = nextSite
                            if (defaultWorkerId == null) {
                                val currentWorker = state.workers.firstOrNull { it.id == workerId }
                                if (currentWorker != null && currentWorker.currentSiteId != nextSite) {
                                    workerId = null
                                }
                            }
                        }
                    }
                }
            )
        }

        if (needsWorker && !isWorkerMode) {
            val workerChoices = state.workers.sortedBy { if (it.currentSiteId == siteId) 0 else 1 }
            if (workerChoices.isEmpty()) {
                Text(s.noWorkersHint, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Red700)
            } else {
                Text(s.workers, style = MaterialTheme.typography.titleSmall)
                ChipSelectRow(
                    items = workerChoices.map { it.id.toString() },
                    selected = workerId?.toString() ?: "",
                    labelMapper = { idStr -> workerChoices.firstOrNull { it.id == idStr.toLongOrNull() }?.name ?: "" },
                    onSelect = { idStr ->
                        val w = workerChoices.firstOrNull { it.id == idStr.toLongOrNull() }
                        workerId = w?.id
                        if (w != null) {
                            partyName = w.name
                            if (partyNumber.isBlank()) partyNumber = w.phone
                        }
                    }
                )
                if (workerId == null) {
                    Text(s.pickWorkerHint, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Amber700)
                }
            }
        }

        OutlinedTextField(
            value = amountText, onValueChange = { amountText = it },
            label = { Text(s.amount + " *") },
            isError = amtInvalid,
            supportingText = when {
                amtInvalid -> ({ Text(s.invalidAmount, color = KarkhanaColors.Red700) })
                overAdvancePaise != null -> ({
                    Text(
                        "⚠ ${s.overAdvanceWarn} ${MoneyUtil.formatPaise(overAdvancePaise)}",
                        color = KarkhanaColors.Amber700,
                        fontWeight = FontWeight.SemiBold
                    )
                })
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        DateFieldWithPicker(
            value = date,
            label = s.date,
            onValueChange = { date = it },
            warnFuture = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = { date = DateUtil.todayIso() },
                label = { Text(s.today) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            AssistChip(
                onClick = { date = DateUtil.yesterdayIso() },
                label = { Text(s.yesterday) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }

        Text(s.paymentMode, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = PaymentMode.ALL,
            selected = mode,
            labelMapper = { paymentModeLabel(it, s) },
            onSelect = { mode = it }
        )

        OutlinedTextField(
            value = partyName, onValueChange = { partyName = it },
            label = { Text(s.paidToFrom) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = partyNumber, onValueChange = { partyNumber = it },
            label = { Text(s.phoneUpiNumber) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        Text(s.paidByTag, style = MaterialTheme.typography.titleSmall)
        ChipSelectRow(
            items = state.paidByTags,
            selected = paidByTag,
            onSelect = { paidByTag = it }
        )

        OutlinedTextField(
            value = refNote, onValueChange = { refNote = it },
            label = { Text(s.refOrNote) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        Text(s.receiptPhoto, style = MaterialTheme.typography.titleSmall)
        PhotoPickerRow(receiptPhoto, "receipt", AppIcons.Rupee) { receiptPhoto = it }

        val canSave = amtPaise != null && amtPaise > 0L && siteId > 0L && dateValid && (!needsWorker || workerId != null) && !saving
        Button(
            onClick = {
                val safeAmt = amtPaise ?: return@Button
                if (saving) return@Button
                saving = true
                onSave(
                    (existing ?: PaymentEntity(
                        siteId = siteId,
                        direction = PaymentCategory.directionFor(category),
                        category = category,
                        amountPaise = safeAmt,
                        date = date.trim()
                    )).copy(
                        siteId = siteId,
                        workerId = if (needsWorker) workerId else null,
                        direction = PaymentCategory.directionFor(category),
                        category = category,
                        amountPaise = safeAmt,
                        mode = mode,
                        partyName = partyName.trim(),
                        partyNumber = partyNumber.trim(),
                        paidByTag = paidByTag.trim().ifEmpty { "Self" },
                        refNote = refNote.trim(),
                        receiptPhotoPath = receiptPhoto,
                        date = date.trim()
                    )
                )
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AddWorkerToSiteSheet(
    siteId: Long,
    state: KarkhanaUiState,
    onCreateNew: () -> Unit,
    onQuickTemp: (() -> Unit)? = null,
    onPickExisting: (WorkerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val candidates = remember(state.workers, siteId, query) {
        state.workers
            .filter { it.currentSiteId != siteId }
            .filter {
                query.isBlank() ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.roleTag.contains(query, ignoreCase = true) ||
                    it.phone.contains(query, ignoreCase = true)
            }
            .sortedBy { if (it.currentSiteId == null) 0 else 1 } // Unassigned workers first!
    }

    KarkhanaSheet(title = s.addWorker, onDismiss = onDismiss) {
        Button(
            onClick = { onDismiss(); onCreateNew() },
            colors = ButtonDefaults.buttonColors(
                containerColor = KarkhanaColors.Amber600,
                contentColor = KarkhanaColors.OnAmber
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.createNewWorker, fontWeight = FontWeight.Bold)
        }
        if (onQuickTemp != null) {
            OutlinedButton(
                onClick = { onDismiss(); onQuickTemp() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(AppIcons.Person, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.quickTempWorker, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalDivider(color = KarkhanaColors.Slate200)
        Text(s.pickExistingWorker, style = MaterialTheme.typography.titleSmall)

        val anyOther = state.workers.any { it.currentSiteId != siteId }
        if (!anyOther) {
            Text(s.noOtherWorkers, style = MaterialTheme.typography.bodyMedium)
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(AppIcons.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (candidates.isEmpty()) {
                Text(s.noMatchingResults, style = MaterialTheme.typography.bodyMedium)
            } else {
                candidates.forEach { w ->
                    val wage = state.latestWagePaise(w.id)
                    KarkhanaCard(contentPadding = 10.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LocalPhotoImage(
                                photoPath = w.photoPath,
                                fallbackIcon = AppIcons.Person,
                                modifier = Modifier.size(44.dp),
                                isCircular = true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${w.roleTag} • ${MoneyUtil.formatPaise(wage)}${s.perDay}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KarkhanaColors.Slate600
                                )
                                Text(
                                    state.siteName(w.currentSiteId, s),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (w.currentSiteId == null) KarkhanaColors.Green700 else KarkhanaColors.Amber700,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onPickExisting(w) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text(
                                    if (w.currentSiteId == null) s.addToSite else s.moveHere,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickTempWorkerSheet(
    onSave: (name: String, dailyWagePaise: Long, paidCashToday: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var wageText by remember { mutableStateOf("500") }
    var paidNow by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    val wagePaise = UiValidators.parsePositivePaiseStrict(wageText)
    val wageInvalid = wageText.isNotBlank() && wagePaise == null

    KarkhanaSheet(
        title = s.quickTempWorker,
        onDismiss = { if (!saving) onDismiss() }
    ) {
        Text(
            s.tempWorker,
            style = MaterialTheme.typography.labelMedium,
            color = KarkhanaColors.Slate600
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("${s.name} *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = wageText,
            onValueChange = { wageText = it },
            label = { Text("${s.dailyWage} *") },
            isError = wageInvalid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth().clickable { paidNow = !paidNow }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(s.paidCashToday, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Switch(checked = paidNow, onCheckedChange = { paidNow = it })
        }
        Button(
            onClick = {
                val safeWage = wagePaise ?: return@Button
                if (saving) return@Button
                saving = true
                onSave(name.trim(), safeWage, paidNow)
            },
            enabled = name.isNotBlank() && wagePaise != null && wagePaise > 0L && !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (saving) s.saving else s.save, fontWeight = FontWeight.Bold)
        }
    }
}
