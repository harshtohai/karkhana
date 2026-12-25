package com.karkhana.app.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.data.db.MachineState
import com.karkhana.app.data.db.PaymentCategory
import com.karkhana.app.data.db.PaymentMode
import com.karkhana.app.data.db.SiteStatus
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.strings.Strings
import com.karkhana.app.ui.theme.KarkhanaColors
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Strict UI-side validation & picker helpers (independent of DateUtil/MoneyUtil internals). */
object UiValidators {
    private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun isValidIsoDate(raw: String): Boolean {
        val t = raw.trim()
        if (!isoRegex.matches(t)) return false
        val y = t.substring(0, 4).toIntOrNull() ?: return false
        val m = t.substring(5, 7).toIntOrNull() ?: return false
        val d = t.substring(8, 10).toIntOrNull() ?: return false
        if (y !in 1970..2100 || m !in 1..12 || d < 1) return false
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
        }
        return runCatching {
            cal.get(Calendar.YEAR) == y &&
                cal.get(Calendar.MONTH) == m - 1 &&
                cal.get(Calendar.DAY_OF_MONTH) == d
        }.getOrDefault(false)
    }

    fun isFutureIsoDate(raw: String): Boolean {
        val t = raw.trim()
        return isValidIsoDate(t) && t > DateUtil.todayIso()
    }

    fun isoToUtcEpochMs(dateIso: String): Long? {
        if (!isValidIsoDate(dateIso)) return null
        val t = dateIso.trim()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                t.substring(0, 4).toInt(),
                t.substring(5, 7).toInt() - 1,
                t.substring(8, 10).toInt()
            )
        }
        return cal.timeInMillis
    }

    fun utcEpochMsToIso(epochMs: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMs
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Strict finite positive amount parser returning paise, or null if invalid/overflowing. */
    fun parsePositivePaiseStrict(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("\u00A0", "")
            .replace(",", "")
            .replace("₹", "")
            .trim()
        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(\.\d{1,2})?$""").matches(cleaned)) return null
        val bd = runCatching { BigDecimal(cleaned) }.getOrNull() ?: return null
        if (bd <= BigDecimal.ZERO) return null
        val paiseBd = bd.movePointRight(2)
        // Cap at ₹999 crore (99,900,000,000 paise) to prevent Long overflow in sums
        if (paiseBd > BigDecimal.valueOf(99_900_000_000L)) return null
        return runCatching { paiseBd.longValueExact() }.getOrNull()
    }

    /** Strict finite non-negative qty parser; rejects NaN, Infinity, scientific notation, and negative values. */
    fun parsePositiveQtyStrict(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(\.\d{1,3})?$""").matches(cleaned)) return null
        val d = cleaned.toDoubleOrNull() ?: return null
        if (!d.isFinite() || d <= 0.0 || d > 1_000_000.0) return null
        return d
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarkhanaDatePickerDialog(
    initialDateIso: String,
    disallowFuture: Boolean = false,
    onPicked: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val todayMs = remember { UiValidators.isoToUtcEpochMs(DateUtil.todayIso()) ?: System.currentTimeMillis() }
    val initialMs = remember(initialDateIso, disallowFuture, todayMs) {
        val raw = UiValidators.isoToUtcEpochMs(initialDateIso) ?: todayMs
        if (disallowFuture && raw > todayMs) todayMs else raw
    }
    val selectableDates = remember(disallowFuture, todayMs) {
        if (!disallowFuture) {
            object : SelectableDates {}
        } else {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    UiValidators.utcEpochMsToIso(utcTimeMillis) <= DateUtil.todayIso()

                override fun isSelectableYear(year: Int): Boolean {
                    val curYear = DateUtil.todayIso().substring(0, 4).toIntOrNull() ?: year
                    return year <= curYear
                }
            }
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMs,
        selectableDates = selectableDates
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val ms = pickerState.selectedDateMillis
                    if (ms != null) {
                        val picked = UiValidators.utcEpochMsToIso(ms)
                        if (!disallowFuture || picked <= DateUtil.todayIso()) {
                            onPicked(picked)
                        }
                    }
                    onDismiss()
                }
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
fun LocalPhotoImage(
    photoPath: String?,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    isCircular: Boolean = false,
    tint: Color = KarkhanaColors.Slate500,
    bgColor: Color = KarkhanaColors.Gray100,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    var bitmap by remember(photoPath, sizePx) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(photoPath, sizePx) { mutableStateOf(!photoPath.isNullOrBlank()) }

    LaunchedEffect(photoPath, sizePx) {
        if (photoPath.isNullOrBlank()) {
            bitmap = null
            loading = false
        } else {
            loading = true
            bitmap = PhotoStore.loadThumbnail(context, photoPath, sizePx)
            loading = false
        }
    }

    val shape = if (isCircular) CircleShape else RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, KarkhanaColors.Slate200, shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = KarkhanaColors.Slate500
                )
            }
            else -> {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoPickerRow(
    photoPath: String?,
    prefix: String,
    fallbackIcon: ImageVector,
    onPhotoChanged: (String?) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var photoSuccess by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val filePath = pendingCameraPath
        val uri = pendingCameraUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        pendingCameraUriStr = null
        pendingCameraPath = null
        val file = filePath?.let { java.io.File(it) }
        // Some OEM camera apps write the JPEG even when result code differs; check file length first
        val hasFile = file != null && file.exists() && file.length() > 0L
        if (hasFile || (ok && uri != null)) {
            busy = true
            photoError = null
            photoSuccess = false
            scope.launch {
                val saved = runCatching {
                    when {
                        hasFile -> PhotoStore.importAndCompressFromFile(context, file!!, prefix)
                        uri != null -> PhotoStore.importAndCompress(context, uri, prefix)
                        else -> null
                    }
                }.getOrNull()
                file?.delete()
                if (saved != null) {
                    onPhotoChanged(saved)
                    photoSuccess = true
                } else {
                    photoError = s.actionFailed
                }
                busy = false
            }
        } else {
            file?.delete()
        }
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            busy = true
            photoError = null
            photoSuccess = false
            scope.launch {
                val saved = runCatching { PhotoStore.importAndCompress(context, uri, prefix) }.getOrNull()
                if (saved != null) {
                    onPhotoChanged(saved)
                    photoSuccess = true
                } else {
                    photoError = s.actionFailed
                }
                busy = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            busy = true
            photoError = null
            photoSuccess = false
            scope.launch {
                val saved = runCatching { PhotoStore.importAndCompress(context, uri, prefix) }.getOrNull()
                if (saved != null) {
                    onPhotoChanged(saved)
                    photoSuccess = true
                } else {
                    photoError = s.actionFailed
                }
                busy = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                LocalPhotoImage(
                    photoPath = photoPath,
                    fallbackIcon = fallbackIcon,
                    modifier = Modifier.size(64.dp),
                    isCircular = prefix == "worker",
                    contentDescription = s.photo
                )
                if (busy) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(if (prefix == "worker") CircleShape else RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = Color.White
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                OutlinedButton(
                    onClick = {
                        photoError = null
                        photoSuccess = false
                        runCatching {
                            val (uri, file) = PhotoStore.createCameraCaptureUri(context)
                            pendingCameraUriStr = uri.toString()
                            pendingCameraPath = file.absolutePath
                            cameraLauncher.launch(uri)
                        }.onFailure {
                            pendingCameraUriStr = null
                            pendingCameraPath = null
                            photoError = s.actionFailed
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(AppIcons.Camera, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.camera, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        photoError = null
                        photoSuccess = false
                        runCatching {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            runCatching { legacyGalleryLauncher.launch("image/*") }
                                .onFailure { photoError = s.actionFailed }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(AppIcons.Gallery, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.gallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (photoPath != null) {
                    IconButton(
                        onClick = { photoSuccess = false; onPhotoChanged(null) },
                        enabled = !busy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(AppIcons.Close, s.removePhoto, tint = KarkhanaColors.Red700)
                    }
                }
            }
        }
        if (photoSuccess && photoError == null) {
            Text(s.photoSaved, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Green700)
        }
        photoError?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = KarkhanaColors.Red700)
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    textColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, tint = textColor, modifier = Modifier.size(13.dp))
        }
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun siteStatusLabel(status: String, s: Strings): String = when (status) {
    SiteStatus.ACTIVE -> s.statusActive
    SiteStatus.ON_HOLD -> s.statusOnHold
    else -> s.statusCompleted
}

fun machineStateLabel(state: String, s: Strings): String = when (state) {
    MachineState.WORKING -> s.machineWorking
    MachineState.NEEDS_MAINTENANCE -> s.machineNeedsMaint
    MachineState.UNDER_REPAIR -> s.machineUnderRepair
    else -> s.machineOutOfOrder
}

@Composable
fun siteStatusStyle(status: String, s: Strings): Triple<String, Color, Color> = when (status) {
    SiteStatus.ACTIVE -> Triple(siteStatusLabel(status, s), KarkhanaColors.Green700, KarkhanaColors.Green100)
    SiteStatus.ON_HOLD -> Triple(siteStatusLabel(status, s), KarkhanaColors.Amber700, KarkhanaColors.Amber100)
    else -> Triple(siteStatusLabel(status, s), KarkhanaColors.Gray700, KarkhanaColors.Gray100)
}

@Composable
fun machineStateStyle(state: String, s: Strings): Triple<String, Color, Color> = when (state) {
    MachineState.WORKING -> Triple(machineStateLabel(state, s), KarkhanaColors.Green700, KarkhanaColors.Green100)
    MachineState.NEEDS_MAINTENANCE -> Triple(machineStateLabel(state, s), KarkhanaColors.Amber700, KarkhanaColors.Amber100)
    MachineState.UNDER_REPAIR -> Triple(machineStateLabel(state, s), KarkhanaColors.Blue700, KarkhanaColors.Blue100)
    else -> Triple(machineStateLabel(state, s), KarkhanaColors.Red700, KarkhanaColors.Red100)
}

fun paymentCategoryLabel(cat: String, s: Strings): String = when (cat) {
    PaymentCategory.CLIENT_RETURN -> s.clientReturn
    PaymentCategory.WORKER_ADVANCE -> s.workerAdvance
    PaymentCategory.WAGE_SETTLEMENT -> s.wageSettlement
    PaymentCategory.MATERIAL -> s.materialConsumable
    PaymentCategory.TRANSPORT -> s.transport
    PaymentCategory.FOOD_MISC -> s.foodMisc
    PaymentCategory.MACHINE_REPAIR -> s.machineRepair
    else -> cat
}

fun paymentModeLabel(mode: String, s: Strings): String = when (mode) {
    PaymentMode.CASH -> s.modeCash
    PaymentMode.UPI -> s.modeUpi
    PaymentMode.BANK -> s.modeBank
    PaymentMode.CHEQUE -> s.modeCheque
    else -> mode
}

@Composable
fun KarkhanaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 14.dp,
    bgColor: Color = KarkhanaColors.CardWhite,
    borderColor: Color = KarkhanaColors.Slate200,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = cardMod.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(KarkhanaColors.Amber100),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = KarkhanaColors.Amber700, modifier = Modifier.size(30.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ChipSelectRow(
    items: List<String>,
    selected: String,
    labelMapper: (String) -> String = { it },
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSel = item == selected
            FilterChip(
                selected = isSel,
                onClick = { onSelect(item) },
                label = {
                    Text(
                        labelMapper(item),
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = KarkhanaColors.SelectedChipBg,
                    selectedLabelColor = KarkhanaColors.SelectedChipText,
                    containerColor = KarkhanaColors.CardWhite,
                    labelColor = KarkhanaColors.Slate900
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSel,
                    borderColor = KarkhanaColors.Slate300,
                    selectedBorderColor = KarkhanaColors.SelectedChipBg
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@Composable
fun TabularMoneyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KarkhanaColors.Slate900,
    fontSizeSp: Int = 18,
    fontWeight: FontWeight = FontWeight.Bold,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = fontSizeSp.sp,
            fontWeight = fontWeight,
            fontFeatureSettings = "tnum"
        ),
        maxLines = 1,
        overflow = overflow,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarkhanaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val s = LocalStrings.current
    Surface(color = KarkhanaColors.TopBarBg) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Back, s.back, tint = Color.White)
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = KarkhanaColors.Slate300,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(KarkhanaColors.Amber600)
            )
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirming by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!confirming) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = {
                    if (!confirming) {
                        confirming = true
                        onConfirm()
                    }
                },
                enabled = !confirming,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KarkhanaColors.Red700,
                    contentColor = Color.White
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !confirming) { Text(cancelLabel) }
        }
    )
}
