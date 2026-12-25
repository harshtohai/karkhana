package com.karkhana.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LightboxPhotoItem(
    val id: Long,
    val path: String,
    val title: String,
    val subtitle: String = "",
    val pinned: Boolean = false
)

/**
 * Full-screen Pinch-to-Zoom (1x–4x), Double-Tap Zoom (1x ↔ 2.5x) & Swipe Gallery Lightbox.
 * Works offline for Site Work Photos, Pinned Drawings, and Site Bills Proof Gallery.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoLightboxDialog(
    items: List<LightboxPhotoItem>,
    initialIndex: Int = 0,
    onTogglePin: ((LightboxPhotoItem) -> Unit)? = null,
    onDelete: ((LightboxPhotoItem) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    LaunchedEffect(items.isEmpty()) {
        if (items.isEmpty()) onDismiss()
    }
    if (items.isEmpty()) return

    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })
    val safePage = pagerState.currentPage.coerceIn(0, items.lastIndex)
    val currentItem = items.getOrNull(safePage) ?: items.first()
    var activeZoom by remember { mutableFloatStateOf(1f) }
    var pendingDelete by remember { mutableStateOf<LightboxPhotoItem?>(null) }

    LaunchedEffect(safePage) {
        activeZoom = 1f
    }

    LaunchedEffect(items) {
        val target = pendingDelete
        if (target != null && items.none { it.id == target.id }) {
            pendingDelete = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0A))
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeZoom <= 1.05f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = items.getOrNull(page) ?: return@HorizontalPager
                val ctx = LocalContext.current
                val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, item.path) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { PhotoStore.loadThumbnail(ctx, item.path, 1600) }.getOrNull()
                    }
                }
                var scale by remember(item.id) { mutableFloatStateOf(1f) }
                var offsetX by remember(item.id) { mutableFloatStateOf(0f) }
                var offsetY by remember(item.id) { mutableFloatStateOf(0f) }

                LaunchedEffect(scale, page, pagerState.currentPage) {
                    if (page == pagerState.currentPage) activeZoom = scale
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(item.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.5f
                                    }
                                    if (page == pagerState.currentPage) activeZoom = scale
                                }
                            )
                        }
                        .pointerInput(item.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    val isPinching = pressedCount > 1
                                    val isZoomed = scale > 1.01f
                                    if (isPinching || isZoomed) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (isPinching || zoomChange != 1f || panChange != Offset.Zero) {
                                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                                            scale = nextScale
                                            if (nextScale > 1.01f) {
                                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                                offsetX = (offsetX + panChange.x).coerceIn(-maxX, maxX)
                                                offsetY = (offsetY + panChange.y).coerceIn(-maxY, maxY)
                                            } else {
                                                offsetX = 0f
                                                offsetY = 0f
                                            }
                                            if (page == pagerState.currentPage) activeZoom = nextScale
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val b = bmp
                    if (b != null) {
                        Image(
                            bitmap = b.asImageBitmap(),
                            contentDescription = item.title.ifBlank { s.photosLabel },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )
                    } else {
                        Icon(AppIcons.Gallery, null, tint = Color(0xFF737373), modifier = Modifier.size(48.dp))
                    }
                }
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(color = Color(0xCC191919), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        "${(safePage + 1).coerceAtMost(items.size)} / ${items.size}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC191919))
                ) {
                    Icon(AppIcons.Close, s.close, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }

            // Bottom bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .align(Alignment.BottomCenter)
                    .background(Color(0xD9111111))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        currentItem.title.ifBlank { s.photosLabel },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (currentItem.subtitle.isNotBlank()) {
                        Text(
                            currentItem.subtitle,
                            color = Color(0xFFD0D0D0),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onTogglePin != null || onDelete != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onTogglePin != null) {
                            OutlinedButton(
                                onClick = { onTogglePin(currentItem) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (currentItem.pinned) Color(0xFFC6F432) else Color.White
                                )
                            ) {
                                Text(
                                    if (currentItem.pinned) s.unpinDrawing else s.pinAsDrawing,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (onDelete != null) {
                            OutlinedButton(
                                onClick = { pendingDelete = currentItem },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF6E50))
                            ) {
                                Icon(AppIcons.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.delete, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = s.delete,
            message = s.confirmDelete,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingDelete = null
                onDelete?.invoke(target)
            },
            onDismiss = { pendingDelete = null }
        )
    }
}
