package com.karkhana.app.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/**
 * Karkhana V2 "Forged Snap" motion tokens.
 * 100% Compose-native (0 KB extra dependencies), GPU-accelerated,
 * and automatically respects Android's Animator Duration Scale / reduced motion.
 */
object Motion {
    const val QUICK_MS = 160
    const val PAGE_MS = 220
    const val COUNTER_MS = 260

    val SnapSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 520f
    )

    val SettleSpring = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = 360f
    )

    fun <T> snapDp() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 460f
    )

    fun <T> quickTween() = tween<T>(durationMillis = QUICK_MS, easing = FastOutSlowInEasing)

    fun <T> pageTween() = tween<T>(durationMillis = PAGE_MS, easing = FastOutSlowInEasing)

    fun <T> counterTween() = tween<T>(durationMillis = COUNTER_MS, easing = FastOutSlowInEasing)
}

/**
 * Adds a tactile micro press-scale bounce to interactive cards, pills, and tiles.
 * Preserves Material ripple when [onClick] is supplied.
 */
fun Modifier.bentoPress(
    pressedScale: Float = 0.97f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    if (onClick == null) return@composed this
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = Motion.SnapSpring,
        label = "bentoPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
}

/**
 * Fires [onStep] cleanly on tap (after verifying no drag/scroll cancel) and repeats
 * smoothly while held steady, with structured coroutine cancellation, visual press-scale
 * feedback, crisp haptics, and TalkBack button semantics.
 */
fun Modifier.holdRepeat(
    enabled: Boolean = true,
    initialDelayMs: Long = 280L,
    repeatIntervalMs: Long = 85L,
    contentDescription: String? = null,
    onStep: () -> Unit
): Modifier = composed {
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = Motion.SnapSpring,
        label = "holdRepeatScale"
    )
    val semanticsMod = Modifier.semantics(mergeDescendants = true) {
        role = Role.Button
        if (contentDescription != null) {
            this.contentDescription = contentDescription
        }
        if (!currentEnabled) {
            disabled()
        } else {
            onClick(label = contentDescription) {
                currentOnStep()
                true
            }
        }
    }
    if (!enabled) {
        return@composed this.then(semanticsMod)
    }
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(semanticsMod)
        .pointerInput(enabled) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.isConsumed) return@awaitEachGesture
                pressed = true
                var repeatFired = false
                var released = false
                try {
                    var nextDelayMs = initialDelayMs
                    while (true) {
                        val outcome: Boolean? = withTimeoutOrNull(nextDelayMs) {
                            var result: Boolean? = null
                            while (result == null) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val tracked = event.changes.firstOrNull { it.id == down.id }
                                result = when {
                                    tracked == null -> false
                                    !tracked.pressed -> !tracked.isConsumed
                                    tracked.isConsumed -> false
                                    (tracked.position - down.position).getDistance() > touchSlop -> false
                                    else -> null
                                }
                            }
                            result
                        }
                        if (outcome == null) {
                            if (!currentEnabled) break
                            if (!repeatFired) {
                                repeatFired = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            currentOnStep()
                            nextDelayMs = repeatIntervalMs
                        } else {
                            released = outcome
                            break
                        }
                    }
                    if (!repeatFired && released && currentEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnStep()
                    }
                } finally {
                    pressed = false
                }
            }
        }
}

/**
 * Detects double-tap with a crisp haptic confirmation and optional TalkBack custom action.
 */
fun Modifier.doubleTapAction(
    onClickLabel: String? = null,
    onDoubleTap: () -> Unit
): Modifier = composed {
    val currentCallback by rememberUpdatedState(onDoubleTap)
    val haptic = LocalHapticFeedback.current
    val a11yMod = if (!onClickLabel.isNullOrBlank()) {
        Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction(label = onClickLabel) {
                    currentCallback()
                    true
                }
            )
        }
    } else {
        Modifier
    }
    this
        .then(a11yMod)
        .pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentCallback()
                }
            )
        }
}

/**
 * Smooth rolling numeric transition for currency and profit/loss totals.
 * Uses tabular numerals so horizontal layout never jitters during updates.
 */
@Composable
fun AnimatedMoneyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KarkhanaColors.Slate900,
    fontSizeSp: Int = 18,
    fontWeight: FontWeight = FontWeight.Bold
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(animationSpec = Motion.counterTween()) { h -> h / 3 } +
                fadeIn(animationSpec = Motion.counterTween())) togetherWith
                (slideOutVertically(animationSpec = Motion.counterTween()) { h -> -h / 3 } +
                    fadeOut(animationSpec = Motion.quickTween()))
        },
        modifier = modifier,
        label = "animatedMoney"
    ) { value ->
        Text(
            text = value,
            color = color,
            fontSize = fontSizeSp.sp,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
