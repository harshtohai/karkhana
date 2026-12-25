package com.karkhana.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karkhana.app.data.db.KarkhanaDatabase
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.AppLang
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.BackupManager
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: KarkhanaUiState,
    vm: KarkhanaViewModel,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val isHi = state.lang == AppLang.HI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var newRoleTag by rememberSaveable { mutableStateOf("") }
    var newPaidByTag by rememberSaveable { mutableStateOf("") }
    var pendingRestoreUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteRoleTag by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeletePaidByTag by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteRateName by rememberSaveable { mutableStateOf<String?>(null) }
    var showEmptyBinConfirm by rememberSaveable { mutableStateOf(false) }

    val busy = state.isExportingBackup || state.isRestoringBackup
    BackHandler(enabled = state.isRestoringBackup) { /* block leaving mid-restore */ }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUriStr = uri.toString()
        }
    }

    var dbSizeKb by remember { mutableLongStateOf(1L) }
    var photoSizeMb by remember { mutableStateOf("0.00 MB") }
    LaunchedEffect(
        state.sites.size,
        state.workers.size,
        state.machines.size,
        state.payments.size,
        state.attendance.size,
        state.sitePhotos.size,
        state.recycleBinItems.size,
        state.isRestoringBackup
    ) {
        val (kb, mb) = withContext(Dispatchers.IO) {
            val d = (context.getDatabasePath(KarkhanaDatabase.DB_NAME).length() / 1024L).coerceAtLeast(1L)
            val p = String.format(Locale.US, "%.2f MB", PhotoStore.totalPhotoBytes(context) / (1024.0 * 1024.0))
            d to p
        }
        dbSizeKb = kb
        photoSizeMb = mb
    }

    Scaffold(
        containerColor = KarkhanaColors.SurfaceBg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            KarkhanaTopBar(
                title = s.settings,
                onBack = { if (!state.isRestoringBackup) onBack() }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Language Toggle
            item {
                KarkhanaCard {
                    Text(s.language, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = state.lang == AppLang.EN,
                            onClick = { vm.setLang(AppLang.EN) },
                            leadingIcon = if (state.lang == AppLang.EN) {
                                { Icon(AppIcons.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text("English", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KarkhanaColors.SelectedChipBg,
                                selectedLabelColor = KarkhanaColors.SelectedChipText,
                                selectedLeadingIconColor = KarkhanaColors.SelectedChipText
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = state.lang == AppLang.HI,
                            onClick = { vm.setLang(AppLang.HI) },
                            leadingIcon = if (state.lang == AppLang.HI) {
                                { Icon(AppIcons.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text("हिन्दी (Hindi)", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KarkhanaColors.SelectedChipBg,
                                selectedLabelColor = KarkhanaColors.SelectedChipText,
                                selectedLeadingIconColor = KarkhanaColors.SelectedChipText
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Theme / Dark / Sunlight Mode Toggle
            item {
                KarkhanaCard {
                    Text(s.themeTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    val rows = listOf(
                        listOf(
                            com.karkhana.app.data.prefs.AppThemeMode.LIGHT to s.themeLight,
                            com.karkhana.app.data.prefs.AppThemeMode.DARK to s.themeDark
                        ),
                        listOf(
                            com.karkhana.app.data.prefs.AppThemeMode.SUNLIGHT to s.sunlightMode,
                            com.karkhana.app.data.prefs.AppThemeMode.SYSTEM to s.themeSystem
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowModes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowModes.forEach { (mode, label) ->
                                    val selected = state.themeMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { vm.setThemeMode(mode) },
                                        leadingIcon = if (selected) {
                                            { Icon(AppIcons.Check, null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        label = {
                                            Text(
                                                label,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = KarkhanaColors.SelectedChipBg,
                                            selectedLabelColor = KarkhanaColors.SelectedChipText,
                                            selectedLeadingIconColor = KarkhanaColors.SelectedChipText
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Offline Backup & Restore (.zip)
            item {
                KarkhanaCard {
                    Text(s.backupRestoreTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(s.backupDesc, style = MaterialTheme.typography.bodyMedium)
                    if (state.lastBackupMs > 0L) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${s.lastBackup}: ${DateUtil.formatDateTime(state.lastBackupMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KarkhanaColors.Green700
                        )
                    }
                    if (busy) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                            Text(s.loading, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            vm.exportBackup { ok, file ->
                                if (ok && file != null) {
                                    val shared = BackupManager.shareZip(context, file)
                                    scope.launch {
                                        snackbar.showSnackbar(if (shared) s.backupCreatedShare else s.shareError)
                                    }
                                } else {
                                    scope.launch { snackbar.showSnackbar(s.backupFailed) }
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(AppIcons.Backup, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.backupZip, maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            }.onFailure {
                                scope.launch { snackbar.showSnackbar(s.restoreFailed) }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(AppIcons.Restore, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.restoreZip)
                    }
                }
            }

            // Custom Role Tags
            item {
                KarkhanaCard {
                    Text(s.roleTagsLabel, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.roleTags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = { pendingDeleteRoleTag = tag },
                                label = { Text(tag) },
                                trailingIcon = { Icon(AppIcons.Close, s.remove, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newRoleTag,
                            onValueChange = { newRoleTag = it },
                            label = { Text(s.addTagHint) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newRoleTag.isNotBlank()) {
                                        vm.addRoleTag(newRoleTag)
                                        newRoleTag = ""
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newRoleTag.isNotBlank()) {
                                    vm.addRoleTag(newRoleTag)
                                    newRoleTag = ""
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .semantics {
                                    contentDescription = if (isHi) "रोल टैग जोड़ें" else "Add role tag"
                                }
                        ) { Text("+", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            // Custom Paid By Tags
            item {
                KarkhanaCard {
                    Text(s.paidByTagsLabel, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.paidByTags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = { pendingDeletePaidByTag = tag },
                                label = { Text(tag) },
                                trailingIcon = { Icon(AppIcons.Close, s.remove, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPaidByTag,
                            onValueChange = { newPaidByTag = it },
                            label = { Text(s.addTagHint) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newPaidByTag.isNotBlank()) {
                                        vm.addPaidByTag(newPaidByTag)
                                        newPaidByTag = ""
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newPaidByTag.isNotBlank()) {
                                    vm.addPaidByTag(newPaidByTag)
                                    newPaidByTag = ""
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .semantics {
                                    contentDescription = if (isHi) "भुगतानकर्ता टैग जोड़ें" else "Add paid-by tag"
                                }
                        ) { Text("+", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            // Default Consumable Rate Card
            item {
                var rateName by rememberSaveable { mutableStateOf("") }
                var rateUnit by rememberSaveable { mutableStateOf("pcs") }
                var rateAmount by rememberSaveable { mutableStateOf("") }
                val parsedRate = UiValidators.parsePositivePaiseStrict(rateAmount)
                val rateInvalid = rateAmount.isNotBlank() && parsedRate == null
                KarkhanaCard {
                    Text(s.rateCardTitle, style = MaterialTheme.typography.titleMedium)
                    Text(s.rateCardHint, style = MaterialTheme.typography.bodySmall, color = KarkhanaColors.Slate600)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.consumableRates.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${com.karkhana.app.util.MoneyUtil.formatPaise(item.defaultRatePaise)} / ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KarkhanaColors.Green700
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        rateName = item.name
                                        rateUnit = item.unit
                                        rateAmount = com.karkhana.app.util.MoneyUtil.paiseToInput(item.defaultRatePaise)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(s.edit, fontSize = MaterialTheme.typography.labelMedium.fontSize)
                                }
                                IconButton(
                                    onClick = { pendingDeleteRateName = item.name },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(AppIcons.Close, "${s.remove} ${item.name}", tint = KarkhanaColors.Slate600, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = KarkhanaColors.Slate200)
                    OutlinedTextField(
                        value = rateName,
                        onValueChange = { rateName = it },
                        label = { Text(s.itemName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        OutlinedTextField(
                            value = rateUnit,
                            onValueChange = { rateUnit = it },
                            label = { Text(s.unit) },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = rateAmount,
                            onValueChange = { rateAmount = it },
                            label = { Text(s.defaultRateLabel) },
                            isError = rateInvalid,
                            supportingText = if (rateInvalid) {
                                { Text(s.invalidAmount, color = KarkhanaColors.Red700) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val paise = parsedRate ?: return@KeyboardActions
                                    if (rateName.isNotBlank()) {
                                        val savedName = rateName.trim()
                                        vm.upsertConsumableRate(
                                            com.karkhana.app.data.prefs.ConsumableRateItem(
                                                name = savedName,
                                                unit = rateUnit.trim().ifEmpty { "pcs" },
                                                defaultRatePaise = paise
                                            )
                                        )
                                        rateName = ""
                                        rateUnit = "pcs"
                                        rateAmount = ""
                                        scope.launch {
                                            snackbar.currentSnackbarData?.dismiss()
                                            snackbar.showSnackbar(
                                                if (isHi) "$savedName का रेट सेव हुआ।" else "Saved rate for $savedName."
                                            )
                                        }
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val paise = parsedRate ?: return@Button
                            val savedName = rateName.trim()
                            vm.upsertConsumableRate(
                                com.karkhana.app.data.prefs.ConsumableRateItem(
                                    name = savedName,
                                    unit = rateUnit.trim().ifEmpty { "pcs" },
                                    defaultRatePaise = paise
                                )
                            )
                            rateName = ""
                            rateUnit = "pcs"
                            rateAmount = ""
                            scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                snackbar.showSnackbar(
                                    if (isHi) "$savedName का रेट सेव हुआ।" else "Saved rate for $savedName."
                                )
                            }
                        },
                        enabled = rateName.isNotBlank() && parsedRate != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(s.addRateItem, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 30-Day Recycle Bin (Deleted Payments & Photos)
            item {
                val binTitle = s.recycleBin.substringBefore(" (")
                KarkhanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$binTitle (${state.recycleBinItems.size})", style = MaterialTheme.typography.titleMedium)
                            Text(s.recycleBinHint, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                        }
                        if (state.recycleBinItems.isNotEmpty()) {
                            TextButton(
                                onClick = { showEmptyBinConfirm = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(s.emptyBin, color = KarkhanaColors.Red700)
                            }
                        }
                    }
                    if (state.recycleBinItems.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(s.recycleBinEmpty, style = MaterialTheme.typography.bodyMedium, color = KarkhanaColors.Slate600)
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.recycleBinItems.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KarkhanaColors.SubtleBg)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            vm.restoreRecycleItem(
                                                item = item,
                                                onDone = {
                                                    scope.launch {
                                                        snackbar.currentSnackbarData?.dismiss()
                                                        snackbar.showSnackbar("${s.restoreItem} ✓")
                                                    }
                                                },
                                                onError = {
                                                    scope.launch {
                                                        snackbar.currentSnackbarData?.dismiss()
                                                        snackbar.showSnackbar(s.actionFailed)
                                                    }
                                                },
                                                onErrorMessage = { msg ->
                                                    scope.launch {
                                                        snackbar.currentSnackbarData?.dismiss()
                                                        snackbar.showSnackbar(msg)
                                                    }
                                                }
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Text(s.restoreItem, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Storage & About
            item {
                KarkhanaCard(contentPadding = 12.dp) {
                    Text(s.storageUsed, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text("${s.databaseLabel}: $dbSizeKb KB  •  ${s.photosLabel}: $photoSizeMb", style = MaterialTheme.typography.bodyMedium)
                    Text("${s.appName} v${com.karkhana.app.BuildConfig.VERSION_NAME} • ${s.offlineBadge}", style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Slate600)
                }
            }
        }
    }

    pendingRestoreUriStr?.let { uriStr ->
        ConfirmDeleteDialog(
            title = s.restoreZip,
            message = s.confirmRestore,
            confirmLabel = s.restore,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingRestoreUriStr = null
                val uri = runCatching { android.net.Uri.parse(uriStr) }.getOrNull()
                if (uri != null) {
                    vm.restoreBackup(uri) { ok ->
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(if (ok) s.restoreSuccess else s.restoreFailed)
                        }
                    }
                } else {
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        snackbar.showSnackbar(s.restoreFailed)
                    }
                }
            },
            onDismiss = { pendingRestoreUriStr = null }
        )
    }

    pendingDeleteRoleTag?.let { tag ->
        ConfirmDeleteDialog(
            title = s.delete,
            message = "${s.deleteTagConfirm} ($tag)",
            confirmLabel = s.remove,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingDeleteRoleTag = null
                vm.removeRoleTag(tag)
            },
            onDismiss = { pendingDeleteRoleTag = null }
        )
    }

    pendingDeletePaidByTag?.let { tag ->
        ConfirmDeleteDialog(
            title = s.delete,
            message = "${s.deleteTagConfirm} ($tag)",
            confirmLabel = s.remove,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingDeletePaidByTag = null
                vm.removePaidByTag(tag)
            },
            onDismiss = { pendingDeletePaidByTag = null }
        )
    }

    pendingDeleteRateName?.let { name ->
        ConfirmDeleteDialog(
            title = s.delete,
            message = if (isHi) "क्या \"$name\" का डिफ़ॉल्ट रेट हटाएँ?" else "Remove default rate for \"$name\"?",
            confirmLabel = s.remove,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingDeleteRateName = null
                vm.removeConsumableRate(name)
            },
            onDismiss = { pendingDeleteRateName = null }
        )
    }

    if (showEmptyBinConfirm) {
        ConfirmDeleteDialog(
            title = s.emptyBin,
            message = if (isHi) {
                "रीसाइकल बिन के सभी ${state.recycleBinItems.size} आइटम और उनके अनलिंक्ड फ़ोटो हमेशा के लिए हट जाएँगे।"
            } else {
                "Permanently delete all ${state.recycleBinItems.size} item(s) and unlinked photos in the Recycle Bin?"
            },
            confirmLabel = s.emptyBin,
            cancelLabel = s.cancel,
            onConfirm = {
                showEmptyBinConfirm = false
                vm.clearRecycleBin()
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(s.recycleBinEmpty)
                }
            },
            onDismiss = { showEmptyBinConfirm = false }
        )
    }
}
