package com.karkhana.app.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.karkhana.app.ui.theme.Motion
import com.karkhana.app.ui.theme.bentoPress
import com.karkhana.app.util.DateUtil
import com.karkhana.app.util.MoneyUtil
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.launch

/** Strict UI-side validation & picker helpers delegating to DateUtil and MoneyUtil. */
object UiValidators {
    fun isValidIsoDate(raw: String): Boolean = DateUtil.isValidIsoDate(raw)

    fun isFutureIsoDate(raw: String): Boolean {
        val t = raw.trim()
        return DateUtil.isValidIsoDate(t) && t > DateUtil.todayIso()
    }

    fun isoToUtcEpochMs(dateIso: String): Long? =
        if (DateUtil.isValidIsoDate(dateIso)) DateUtil.toEpochMs(dateIso) else null

    fun utcEpochMsToIso(epochMs: Long): String = DateUtil.fromEpochMs(epochMs)

    /** Strict finite positive amount parser returning paise, or null if invalid/overflowing. */
    fun parsePositivePaiseStrict(raw: String): Long? =
        MoneyUtil.parseRupeesToPaise(raw)?.takeIf { it > 0L }

    /** Strict finite positive qty parser; rejects NaN, Infinity, scientific notation, and negative values. */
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

    val shape = if (isCircular) CircleShape else RoundedCornerShape(16.dp)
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
                            .clip(if (prefix == "worker") CircleShape else RoundedCornerShape(16.dp))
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
    SiteStatus.ARCHIVED -> s.statusArchived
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
    SiteStatus.ARCHIVED -> Triple(siteStatusLabel(status, s), KarkhanaColors.Slate600, KarkhanaColors.Gray100)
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
    PaymentCategory.WORKER_BONUS -> s.workerBonus
    PaymentCategory.WORKER_DEDUCTION -> s.workerDeduction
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun KarkhanaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    bgColor: Color = KarkhanaColors.CardWhite,
    borderColor: Color = KarkhanaColors.Slate200,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val animBg by animateColorAsState(bgColor, Motion.quickTween(), label = "cardBg")
    val animBorder by animateColorAsState(borderColor, Motion.quickTween(), label = "cardBorder")
    if (onClick != null && onLongClick != null) {
        val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.98f else 1f,
            animationSpec = Motion.SnapSpring,
            label = "cardScaleLong"
        )
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    onClickLabel = onClickLabel,
                    onClick = onClick,
                    onLongClickLabel = onLongClickLabel,
                    onLongClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                ),
            shape = RoundedCornerShape(24.dp),
            color = animBg,
            border = BorderStroke(1.dp, animBorder),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else if (onClick != null) {
        val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.98f else 1f,
            animationSpec = Motion.SnapSpring,
            label = "cardScale"
        )
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    onClickLabel = onClickLabel,
                    onClick = onClick
                ),
            shape = RoundedCornerShape(24.dp),
            color = animBg,
            border = BorderStroke(1.dp, animBorder),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = animBg,
            border = BorderStroke(1.dp, animBorder),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/** Signature full-pill segmented switcher with smooth sliding active capsule (V2 Motion) */
@Composable
fun BentoSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val count = tabs.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val trackBg by animateColorAsState(KarkhanaColors.SubtleBg, Motion.quickTween(), label = "segTrack")
    val trackBorder by animateColorAsState(KarkhanaColors.Slate200, Motion.quickTween(), label = "segBorder")
    val pillBg by animateColorAsState(KarkhanaColors.CardWhite, Motion.quickTween(), label = "segPill")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = trackBg,
        border = BorderStroke(1.dp, trackBorder)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val segWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = segWidth * safeIndex,
                animationSpec = Motion.snapDp(),
                label = "segIndicatorOffset"
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                // Sliding active pill matched to Row height without IntrinsicSize on SubcomposeLayout
                Box(modifier = Modifier.matchParentSize()) {
                    Surface(
                        modifier = Modifier
                            .offset { androidx.compose.ui.unit.IntOffset(indicatorOffset.roundToPx(), 0) }
                            .width(segWidth)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg,
                        border = BorderStroke(1.dp, trackBorder)
                    ) {}
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectableGroup()
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val isSelected = idx == safeIndex
                        val textColor by animateColorAsState(
                            if (isSelected) KarkhanaColors.Slate900 else KarkhanaColors.Slate600,
                            Motion.quickTween(),
                            label = "segText$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .clickable { onSelect(idx) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Signature micro circular corner arrow indicator from DESIGN.md */
@Composable
fun BentoArrowCircle(
    modifier: Modifier = Modifier,
    bgColor: Color = KarkhanaColors.Gray100,
    iconTint: Color = KarkhanaColors.Slate900
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.ArrowUpRight,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(15.dp)
        )
    }
}

/** Signature rounded vertical capsule meter with animated color & height-scale transitions */
@Composable
fun SegmentedBlockMeter(
    ratio: Float,
    modifier: Modifier = Modifier,
    segments: Int = 5
) {
    val s = LocalStrings.current
    val clamped = ratio.coerceIn(0f, 1f)
    val percent = kotlin.math.round(clamped * 100f).toInt()
    val filledCount = if (clamped <= 0f) 0 else kotlin.math.ceil(clamped * segments).toInt().coerceIn(1, segments)
    val targetActiveColor = when {
        clamped < 0.25f -> KarkhanaColors.Red700
        clamped < 0.55f -> KarkhanaColors.Amber700
        else -> KarkhanaColors.Green700
    }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$percent% ${s.left}"
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until segments) {
            val active = i < filledCount
            val blockColor by animateColorAsState(
                targetValue = if (active) targetActiveColor else KarkhanaColors.Gray100,
                animationSpec = Motion.quickTween(),
                label = "meterColor$i"
            )
            val scaleY by animateFloatAsState(
                targetValue = if (active) 1f else 0.78f,
                animationSpec = Motion.SettleSpring,
                label = "meterScale$i"
            )
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(22.dp)
                    .graphicsLayer { this.scaleY = scaleY }
                    .clip(RoundedCornerShape(4.dp))
                    .background(blockColor)
            )
        }
    }
}

/** Compact rounded stat sub-tile with tactile press-scale spring */
@Composable
fun StatSubTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = KarkhanaColors.Slate900,
    onClick: (() -> Unit)? = null
) {
    val bg by animateColorAsState(KarkhanaColors.SubtleBg, Motion.quickTween(), label = "tileBg")
    val tileMod = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(bg)
        .let { if (onClick != null) it.heightIn(min = 48.dp).bentoPress(0.95f, onClick) else it }
        .padding(horizontal = 6.dp, vertical = 8.dp)
    Column(
        modifier = tileMod,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TabularMoneyText(
            text = value,
            color = valueColor,
            fontSizeSp = 15,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KarkhanaColors.Slate600,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Shared rounded Bento search field (16dp radius, canvas-matched surface, 48dp clear hit target). */
@Composable
fun KarkhanaSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                placeholder,
                color = KarkhanaColors.Slate600,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                AppIcons.Search,
                contentDescription = null,
                tint = KarkhanaColors.Slate600,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(Motion.quickTween()) + scaleIn(Motion.SnapSpring),
                exit = fadeOut(Motion.quickTween()) + scaleOut(Motion.quickTween())
            ) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                    Icon(AppIcons.Close, s.clearSearch, tint = KarkhanaColors.Slate600, modifier = Modifier.size(19.dp))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KarkhanaColors.CardWhite,
            unfocusedContainerColor = KarkhanaColors.CardWhite,
            focusedBorderColor = KarkhanaColors.Slate300,
            unfocusedBorderColor = KarkhanaColors.Slate200,
            cursorColor = KarkhanaColors.Slate900
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    )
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
                .size(56.dp)
                .clip(CircleShape)
                .background(KarkhanaColors.CardWhite)
                .border(1.dp, KarkhanaColors.Slate200, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = KarkhanaColors.Slate900, modifier = Modifier.size(26.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = KarkhanaColors.Slate600,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KarkhanaColors.Lime,
                    contentColor = KarkhanaColors.OnLime
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(AppIcons.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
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
                shape = RoundedCornerShape(999.dp),
                label = {
                    Text(
                        labelMapper(item),
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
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
                    borderColor = KarkhanaColors.Slate200,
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
    fontWeight: FontWeight = FontWeight.Medium,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = fontSizeSp.sp,
            fontWeight = fontWeight,
            letterSpacing = (-0.02 * fontSizeSp).sp,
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
    Surface(color = KarkhanaColors.SurfaceBg) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(KarkhanaColors.CardWhite)
                            .border(1.dp, KarkhanaColors.Slate200, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(AppIcons.Back, s.back, tint = KarkhanaColors.Slate900, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(4.dp))
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = KarkhanaColors.Slate900,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = KarkhanaColors.Slate600,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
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
    val isDark = KarkhanaColors.palette.isDark
    val confirmBg = if (isDark) KarkhanaColors.Vermilion else KarkhanaColors.Red700
    val confirmFg = if (isDark) Color(0xFF141414) else Color.White
    AlertDialog(
        onDismissRequest = { if (!confirming) onDismiss() },
        containerColor = KarkhanaColors.CardWhite,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.SemiBold, color = KarkhanaColors.Slate900) },
        text = { Text(message, color = KarkhanaColors.Slate700) },
        confirmButton = {
            Button(
                onClick = {
                    if (!confirming) {
                        confirming = true
                        onConfirm()
                    }
                },
                enabled = !confirming,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmBg,
                    contentColor = confirmFg
                )
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !confirming) { Text(cancelLabel) }
        }
    )
}
