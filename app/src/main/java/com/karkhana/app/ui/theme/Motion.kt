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
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
 * Fires [onStep] immediately on tap and repeats smoothly while held down,
 * emitting a light haptic tick on every step.
 */
fun Modifier.holdRepeat(
    enabled: Boolean = true,
    initialDelayMs: Long = 280L,
    repeatIntervalMs: Long = 85L,
    onStep: () -> Unit
): Modifier = composed {
    if (!enabled) return@composed this
    val currentOnStep by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    this.pointerInput(enabled) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnStep()
            val repeatJob = scope.launch {
                delay(initialDelayMs)
                while (true) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnStep()
                    delay(repeatIntervalMs)
                }
            }
            waitForUpOrCancellation()
            repeatJob.cancel()
        }
    }
}

/**
 * Detects double-tap with a crisp haptic confirmation.
 */
fun Modifier.doubleTapAction(onDoubleTap: () -> Unit): Modifier = composed {
    val currentCallback by rememberUpdatedState(onDoubleTap)
    val haptic = LocalHapticFeedback.current
    this.pointerInput(Unit) {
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
