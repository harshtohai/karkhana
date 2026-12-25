package com.karkhana.app.ui.components

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karkhana.app.ui.strings.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val ForgeBg = Color(0xFF0E0E0E)
private val ForgeTile = Color(0xFF141414)
private val ForgeBorder = Color(0xFF282828)
private val OffWhiteStroke = Color(0xFFF4F4F0)
private val VoltLime = Color(0xFFC6F432)
private val Vermilion = Color(0xFFFF4520)
private val SparkWarm = Color(0xFFFFD166)
private val MutedForgeText = Color(0xFF949494)

private data class SparkSeed(
    val birth: Float,   // timeline progress when emitted (0..1)
    val life: Float,    // duration in timeline units
    val strokeIdx: Int, // which stroke tip emitted this spark
    val angleRad: Float,
    val speed: Float,   // units in 100x100 logo space
    val radius: Float,
    val warm: Boolean
)

/**
 * Deterministic ballistic welding sparks (zero runtime Random allocation).
 */
private val WELD_SPARKS: List<SparkSeed> = listOf(
    // Shirorekha bar (stroke 0)
    SparkSeed(0.14f, 0.19f, 0, -2.35f, 22f, 1.8f, true),
    SparkSeed(0.18f, 0.17f, 0, -0.75f, 18f, 1.4f, false),
    SparkSeed(0.22f, 0.21f, 0, -2.05f, 26f, 2.0f, true),
    SparkSeed(0.26f, 0.18f, 0, -0.45f, 19f, 1.3f, false),
    // Vertical stem (stroke 1)
    SparkSeed(0.31f, 0.20f, 1, -2.60f, 20f, 1.6f, true),
    SparkSeed(0.36f, 0.22f, 1, -0.50f, 25f, 1.9f, false),
    SparkSeed(0.41f, 0.19f, 1, -2.20f, 17f, 1.5f, false),
    SparkSeed(0.46f, 0.21f, 1, -0.90f, 24f, 1.7f, true),
    // Left loop (stroke 2)
    SparkSeed(0.51f, 0.20f, 2, -2.75f, 23f, 1.7f, true),
    SparkSeed(0.56f, 0.18f, 2, -1.85f, 21f, 1.4f, false),
    SparkSeed(0.62f, 0.22f, 2, -2.40f, 27f, 1.9f, true),
    SparkSeed(0.66f, 0.17f, 2, -0.60f, 16f, 1.3f, false),
    // Right hooked leg (stroke 3)
    SparkSeed(0.70f, 0.20f, 3, -0.55f, 23f, 1.7f, false),
    SparkSeed(0.75f, 0.21f, 3, -1.25f, 25f, 1.9f, true),
    SparkSeed(0.80f, 0.18f, 3, -0.30f, 18f, 1.4f, false),
    // Aa matra (stroke 4)
    SparkSeed(0.86f, 0.18f, 4, -0.80f, 22f, 1.6f, true),
    SparkSeed(0.91f, 0.19f, 4, -2.15f, 20f, 1.4f, false),
    // Seal stamp burst (stroke 5 = fixed seal center)
    SparkSeed(0.90f, 0.24f, 5, -2.70f, 26f, 2.0f, true),
    SparkSeed(0.90f, 0.22f, 5, -1.55f, 28f, 1.7f, false),
    SparkSeed(0.90f, 0.25f, 5, -0.35f, 24f, 1.9f, true),
    SparkSeed(0.90f, 0.20f, 5, 0.60f, 20f, 1.4f, false),
    SparkSeed(0.90f, 0.22f, 5, 2.50f, 21f, 1.5f, true)
)

/**
 * Out-of-the-box "Welder's Ignition" splash screen:
 *  - Draws the exact Brush Devanagari "का" logo stroke-by-stroke using PathMeasure
 *  - Projects a live white-hot welding arc tip + gravity-driven sparks along each stroke
 *  - Drops the Signal Vermilion seal dot with a shockwave ripple + crisp haptic tick
 *  - Sweeps a metallic sheen across the obsidian tile and expands a subtle forge ring on exit
 *  - Plays once per cold launch (skipped if Animator Duration Scale == 0) and is tap-to-skip
 */
@Composable
fun KarkhanaSplashOverlay(
    onFinished: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val timeline = remember { Animatable(0f) }   // 0..1 main weld sequence
    val tileScale = remember { Animatable(0.84f) }
    val sealScale = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(-0.5f) }
    val textAlpha = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) } // 0..1 smooth ring-expand fade exit

    val fullPaths = remember {
        val shirorekha = Path().apply {
            moveTo(16f, 26f); lineTo(68f, 26f)
        }
        val stem = Path().apply {
            moveTo(44f, 26f); lineTo(44f, 78f)
        }
        val leftLoop = Path().apply {
            moveTo(44f, 46f)
            cubicTo(30f, 34f, 15f, 44f, 18f, 58f)
            cubicTo(21f, 71f, 37f, 68f, 44f, 56f)
        }
        val rightLeg = Path().apply {
            moveTo(44f, 48f)
            cubicTo(58f, 38f, 68f, 48f, 64f, 63f)
            cubicTo(62f, 69f, 57f, 72f, 53f, 70f)
        }
        val aaMatra = Path().apply {
            moveTo(77f, 38f); lineTo(77f, 78f)
        }
        listOf(shirorekha, stem, leftLoop, rightLeg, aaMatra)
    }

    val measures = remember(fullPaths) {
        fullPaths.map { p -> PathMeasure().apply { setPath(p, false) } }
    }
    val lengths = remember(measures) { measures.map { it.length } }
    val scratchPath = remember { Path() }

    LaunchedEffect(Unit) {
        val animScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        if (animScale == 0f) {
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Forge tile snaps in
        launch {
            tileScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 420f))
        }
        // Phase 2: Continuous welding-brush calligraphy drawing (0..1)
        launch {
            delay(80L)
            timeline.animateTo(1f, tween(durationMillis = 980, easing = FastOutSlowInEasing))
        }
        // Phase 3: Wordmark + weld underline reveal
        launch {
            delay(560L)
            textAlpha.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        // Phase 4: Signal Vermilion seal dot stamp + shockwave ring + sheen + haptic
        delay(860L)
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        launch {
            sealScale.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 500f))
        }
        launch {
            rippleProgress.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
        }
        launch {
            delay(40L)
            sheenProgress.animateTo(1.5f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }

        // Brief hero hold so the completed logo reads cleanly
        delay(420L)
        // Phase 5: Expanding forge-ring exit reveal into already-mounted app
        exitProgress.animateTo(1f, tween(durationMillis = 320, easing = LinearEasing))
        onFinished()
    }

    val skipNow: () -> Unit = {
        scope.launch {
            if (exitProgress.value < 0.05f) {
                exitProgress.animateTo(1f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                onFinished()
            }
        }
    }

    val exitT = exitProgress.value
    val overlayAlpha = (1f - exitT).coerceIn(0f, 1f)
    val contentScale = 1f + exitT * 0.14f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(ForgeBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = skipNow
            )
            .semantics { contentDescription = s.appName },
        contentAlignment = Alignment.Center
    ) {
        // Subtle blueprint radial glow & hairline crosshairs behind the mark
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 28.dp.toPx()
            val glowRadius = size.minDimension * (0.42f + timeline.value * 0.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VoltLime.copy(alpha = 0.08f + timeline.value * 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = glowRadius
                ),
                center = Offset(cx, cy),
                radius = glowRadius
            )

            // Workshop blueprint hairline crosshairs fading softly
            val gridAlpha = (0.06f * (1f - exitT * 0.8f)).coerceAtLeast(0f)
            val tickDash = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f)
            drawLine(
                color = OffWhiteStroke.copy(alpha = gridAlpha),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = tickDash
            )
            drawLine(
                color = OffWhiteStroke.copy(alpha = gridAlpha),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = tickDash
            )

            // Subtle rotating blueprint dial arc around the tile
            val dialRadius = 86.dp.toPx()
            val dialSweep = 300f * timeline.value
            if (dialSweep > 1f) {
                rotate(degrees = -90f + timeline.value * 25f, pivot = Offset(cx, cy)) {
                    drawArc(
                        color = VoltLime.copy(alpha = 0.20f * (1f - exitT)),
                        startAngle = 0f,
                        sweepAngle = dialSweep,
                        useCenter = false,
                        topLeft = Offset(cx - dialRadius, cy - dialRadius),
                        size = Size(dialRadius * 2f, dialRadius * 2f),
                        style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Concentric shockwave ring triggered by the Vermilion seal stamp
            val rip = rippleProgress.value
            if (rip in 0.01f..0.99f) {
                val r = 56.dp.toPx() + rip * 98.dp.toPx()
                drawCircle(
                    color = Vermilion.copy(alpha = (1f - rip) * 0.45f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (3.dp.toPx() * (1f - rip * 0.6f)))
                )
            }

            // Expanding Volt-Lime forge iris edge ring during exit reveal
            if (exitT > 0.01f) {
                val exitR = 64.dp.toPx() + exitT * size.maxDimension * 0.72f
                drawCircle(
                    color = VoltLime.copy(alpha = (1f - exitT) * 0.6f),
                    radius = exitR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    scaleX = contentScale
                    scaleY = contentScale
                }
        ) {
            // Hero Animated Brush Devanagari "का" Logo Tile
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .graphicsLayer {
                        val sVal = tileScale.value
                        scaleX = sVal
                        scaleY = sVal
                    }
                    .clip(RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = CornerRadius(32.dp.toPx(), 32.dp.toPx())
                    // Obsidian tile fill + hairline frame
                    drawRoundRect(
                        color = ForgeTile,
                        size = size,
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = ForgeBorder,
                        size = size,
                        cornerRadius = corner,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Metallic diagonal sheen sweep after seal stamp
                    val sheen = sheenProgress.value
                    if (sheen in -0.45f..1.45f) {
                        val x = size.width * sheen
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    VoltLime.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                start = Offset(x - size.width * 0.35f, 0f),
                                end = Offset(x + size.width * 0.35f, size.height)
                            ),
                            size = size
                        )
                    }

                    // Stroke schedule inside normalized 0..1 timeline
                    val t = timeline.value
                    val ranges = listOf(
                        0.08f to 0.28f, // 0: shirorekha top bar
                        0.24f to 0.48f, // 1: vertical stem
                        0.44f to 0.68f, // 2: left loop
                        0.64f to 0.84f, // 3: right hooked leg
                        0.79f to 0.96f  // 4: aa matra
                    )
                    val colors = listOf(OffWhiteStroke, VoltLime, VoltLime, VoltLime, OffWhiteStroke)
                    val widths = listOf(8.5f, 9f, 8.5f, 8.5f, 8.5f)

                    // Transform 100x100 logo space neatly inside 124dp tile
                    val pad = size.minDimension * 0.10f
                    val logoScale = (size.minDimension - pad * 2f) / 100f
                    val strokeTips = arrayOfNulls<Offset>(6)
                    strokeTips[5] = Offset(80f, 17.5f)

                    translate(left = pad, top = pad) {
                        scale(scaleX = logoScale, scaleY = logoScale, pivot = Offset.Zero) {
                            // Draw each brush stroke progressively with live welding arc tip
                            ranges.forEachIndexed { idx, (start, end) ->
                                val p = ((t - start) / (end - start)).coerceIn(0f, 1f)
                                if (p <= 0f) return@forEachIndexed
                                val segLen = lengths[idx] * p
                                scratchPath.reset()
                                measures[idx].getSegment(0f, segLen, scratchPath, true)

                                // Soft outer glow behind Volt Lime strokes while fresh
                                if (colors[idx] == VoltLime && p < 1f) {
                                    drawPath(
                                        path = scratchPath,
                                        color = VoltLime.copy(alpha = 0.28f),
                                        style = Stroke(
                                            width = widths[idx] + 5.5f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                drawPath(
                                    path = scratchPath,
                                    color = colors[idx],
                                    style = Stroke(
                                        width = widths[idx],
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )

                                // Compute arc tip position for sparks & live glow
                                val tip = measures[idx].getPosition(segLen)
                                strokeTips[idx] = tip
                                if (p in 0.02f..0.98f) {
                                    val arcColor = if (colors[idx] == VoltLime) VoltLime else SparkWarm
                                    drawCircle(
                                        color = arcColor.copy(alpha = 0.40f),
                                        radius = 10.5f,
                                        center = tip
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 4.2f,
                                        center = tip
                                    )
                                }
                            }

                            // Ballistic welding sparks flying off active stroke tips (0..4) and seal stamp (5)
                            val ripT = rippleProgress.value
                            WELD_SPARKS.forEach { sp ->
                                val age = if (sp.strokeIdx == 5) {
                                    ripT
                                } else {
                                    (t - sp.birth) / sp.life
                                }
                                if (age !in 0f..1f) return@forEach
                                val origin = strokeTips[sp.strokeIdx] ?: return@forEach
                                val dx = cos(sp.angleRad) * sp.speed * age
                                val dy = sin(sp.angleRad) * sp.speed * age + 28f * age * age // gravity
                                val alpha = (1f - age).coerceIn(0f, 1f)
                                val sparkCol = if (sp.warm) SparkWarm else VoltLime
                                val pos = Offset(origin.x + dx, origin.y + dy)
                                val prevAge = (age - 0.14f).coerceAtLeast(0f)
                                val prevPos = Offset(
                                    origin.x + cos(sp.angleRad) * sp.speed * prevAge,
                                    origin.y + sin(sp.angleRad) * sp.speed * prevAge + 28f * prevAge * prevAge
                                )
                                drawLine(
                                    color = sparkCol.copy(alpha = alpha * 0.85f),
                                    start = prevPos,
                                    end = pos,
                                    strokeWidth = sp.radius * 0.9f,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = alpha),
                                    radius = sp.radius * 0.65f,
                                    center = pos
                                )
                            }

                            // Signal Vermilion seal dot stamp with overshoot bounce
                            val sealS = sealScale.value
                            if (sealS > 0.01f) {
                                val dotCenter = Offset(80f, 17.5f)
                                drawCircle(
                                    color = Vermilion.copy(alpha = 0.25f * (1f - (sealS - 1f).coerceAtLeast(0f))),
                                    radius = 9.5f * sealS,
                                    center = dotCenter
                                )
                                drawCircle(
                                    color = Vermilion,
                                    radius = 6.5f * sealS,
                                    center = dotCenter
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Wordmark + expanding Volt Lime weld rule + tagline
            val tAlpha = textAlpha.value
            val wordmarkOffsetY = (1f - tAlpha) * 14f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = tAlpha
                    translationY = wordmarkOffsetY
                }
            ) {
                Text(
                    text = s.appName,
                    color = OffWhiteStroke,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width((84f * tAlpha).dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(VoltLime, SparkWarm, Vermilion)
                            )
                        )
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = s.splashTagline,
                    color = MutedForgeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.8.sp
                )
            }
        }
    }
}
