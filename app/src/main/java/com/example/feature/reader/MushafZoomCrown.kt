package com.example.feature.reader

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

internal object WatchCrownMath {
    const val MIN_ZOOM = 1.0f
    const val MAX_ZOOM = DOUBLE_TAP_MAX_ZOOM // 4.0f (400%)
    const val ZOOM_STEP = DOUBLE_TAP_ZOOM_STEP // 0.20f (20% per detent)
    const val STEP_DEG = 18f
    const val RIDGE_COUNT = 20
    const val ROTATION_DEG_PER_JUMP = STEP_DEG * 1.5f

    /**
     * Steps zoom cleanly by dir * 20%, clamped between 100% and 400%.
     * Returns (nextZoom, didChange).
     */
    fun stepZoom(
        currentScale: Float,
        dir: Int,
        minScale: Float = MIN_ZOOM,
        maxScale: Float = MAX_ZOOM,
        step: Float = ZOOM_STEP
    ): Pair<Float, Boolean> {
        val currentPct = (currentScale * 100f).roundToInt()
        val snappedStepPct = if (dir > 0) {
            ((currentPct / 20) + 1) * 20
        } else {
            (((currentPct - 1) / 20).coerceAtLeast(0)) * 20
        }
        val minPct = (minScale * 100f).roundToInt()
        val maxPct = (maxScale * 100f).roundToInt()
        val nextPct = snappedStepPct.coerceIn(minPct, maxPct)
        val nextScale = nextPct / 100f
        val changed = abs(nextScale - currentScale) >= 0.01f
        return nextScale to changed
    }
}

private val CrownRedAccent = Color(0xFFFF3B30)
private val CrownReadoutBg = Color(0xFF080809)

/**
 * Tactile jet-black Watch Winding Crown zoom dial pinned to the right edge of the Mushaf reader
 * at the exact vertical level of the bottom-center page number trigger.
 *
 * - Drag UP to zoom in (+20% per detent, up to 400%).
 * - Drag DOWN to zoom out (-20% per detent, down to 100%).
 * - Fires real hardware haptic ticks on every 20% detent (stronger bump at 100% / 400% edges).
 * - Smoothly rotates 20 knurled 3D ridges with metallic cylindrical shading and a red indicator ring.
 */
@Composable
fun MushafZoomCrown(
    currentScale: Float,
    onStepToScale: (Float) -> Unit,
    compactHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val latestScale by rememberUpdatedState(currentScale.coerceIn(WatchCrownMath.MIN_ZOOM, WatchCrownMath.MAX_ZOOM))
    val latestOnStepToScale by rememberUpdatedState(onStepToScale)

    var isDragging by remember { mutableStateOf(false) }
    var showReadout by remember { mutableStateOf(false) }
    var readoutToken by remember { mutableStateOf(0) }
    var targetAngle by remember { mutableFloatStateOf(0f) }
    var lastObservedScale by remember { mutableFloatStateOf(latestScale) }
    var ignoreSyncUntilMs by remember { mutableStateOf(0L) }
    val angleAnim = remember { Animatable(0f) }

    val pxPerJump = with(density) { 28.dp.toPx() }
    val zoomPct = (latestScale * 100f).roundToInt().coerceIn(100, 400)

    // Sync crown wheel rotation when user zooms via double-tap or pinch
    LaunchedEffect(latestScale) {
        if (SystemClock.uptimeMillis() < ignoreSyncUntilMs || isDragging) {
            lastObservedScale = latestScale
            return@LaunchedEffect
        }
        val deltaScale = latestScale - lastObservedScale
        if (abs(deltaScale) >= 0.01f) {
            val steps = deltaScale / WatchCrownMath.ZOOM_STEP
            targetAngle += steps * WatchCrownMath.ROTATION_DEG_PER_JUMP
            launch {
                angleAnim.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(durationMillis = 200, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                )
            }
            lastObservedScale = latestScale
        }
    }

    // Auto-hide zoom readout 900ms after releasing drag
    LaunchedEffect(readoutToken, isDragging) {
        if (isDragging) {
            showReadout = true
        } else if (readoutToken > 0) {
            showReadout = true
            delay(900L)
            showReadout = false
        }
    }

    fun emitDetentHaptic(strong: Boolean) {
        val constant = when {
            strong && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.REJECT
            strong -> HapticFeedbackConstants.LONG_PRESS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching { view.performHapticFeedback(constant) }
    }

    fun triggerZoomStep(dir: Int) {
        val (nextScale, changed) = WatchCrownMath.stepZoom(latestScale, dir)
        if (!changed) {
            emitDetentHaptic(strong = true)
            readoutToken++
            return
        }
        ignoreSyncUntilMs = SystemClock.uptimeMillis() + 320L
        lastObservedScale = nextScale
        targetAngle += dir * WatchCrownMath.ROTATION_DEG_PER_JUMP
        val hitEdge = nextScale <= WatchCrownMath.MIN_ZOOM + 0.005f || nextScale >= WatchCrownMath.MAX_ZOOM - 0.005f
        emitDetentHaptic(strong = hitEdge)
        latestOnStepToScale(nextScale)
        readoutToken++
        scope.launch {
            angleAnim.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(durationMillis = 150, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
    }

    val activeScaleY by animateFloatAsState(
        targetValue = if (isDragging) 1.045f else 1f,
        animationSpec = tween(durationMillis = 120, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "crown_active_scale_y"
    )
    val activeShiftX by animateDpAsState(
        targetValue = if (isDragging) (-1.5).dp else 0.dp,
        animationSpec = tween(durationMillis = 120, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "crown_active_shift_x"
    )

    val zoneHeight = if (compactHeight) 52.dp else 96.dp
    val crownShape = RoundedCornerShape(topStart = 4.5.dp, bottomStart = 4.5.dp, topEnd = 2.dp, bottomEnd = 2.dp)

    Box(
        modifier = modifier
            .height(zoneHeight)
            .semantics {
                contentDescription = "Zoom winding crown"
                stateDescription = "$zoomPct%"
            },
        contentAlignment = AbsoluteAlignment.CenterRight
    ) {
        // Floating zoom percentage readout pill to the left of the crown while rolling
        AnimatedVisibility(
            visible = showReadout,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.88f, animationSpec = tween(160)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.88f, animationSpec = tween(160)),
            modifier = Modifier
                .align(AbsoluteAlignment.CenterRight)
                .absolutePadding(right = 34.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = CrownReadoutBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 6.dp,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = if (zoomPct >= 400) "$zoomPct% max" else "$zoomPct%",
                    style = QuranTypographyTokens.Caption.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = CrownRedAccent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // 48dp-wide drag touch zone hugging the right screen edge
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(zoneHeight)
                .pointerInput(pxPerJump) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDragging = true
                        readoutToken++
                        var dragAccum = 0f
                        var lastY = down.position.y

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dy = change.positionChange().y
                            val absDelta = change.position.y - lastY
                            lastY = change.position.y
                            if (abs(dy) > 0f || abs(absDelta) > 0f) {
                                change.consume()
                                // Drag UP = zoom in (+20%), drag DOWN = zoom out (-20%)
                                dragAccum += -absDelta
                                while (dragAccum >= pxPerJump) {
                                    dragAccum -= pxPerJump
                                    triggerZoomStep(1)
                                }
                                while (dragAccum <= -pxPerJump) {
                                    dragAccum += pxPerJump
                                    triggerZoomStep(-1)
                                }
                            }
                        }

                        isDragging = false
                        readoutToken++
                    }
                }
                .testTag("mushaf_zoom_crown"),
            contentAlignment = AbsoluteAlignment.CenterRight
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(60.dp),
                contentAlignment = AbsoluteAlignment.CenterRight
            ) {
                // Crown stem recessed into right bezel
                Box(
                    modifier = Modifier
                        .align(AbsoluteAlignment.CenterRight)
                        .width(7.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.5f to Color(0xFF1C1C1E),
                                1.0f to Color.Black
                            )
                        )
                )

                // Sculpted jet-black cylindrical winding crown with rotating 3D knurled ridges
                Box(
                    modifier = Modifier
                        .align(AbsoluteAlignment.CenterRight)
                        .absoluteOffset(x = (-3).dp + activeShiftX)
                        .width(17.dp)
                        .height(46.dp)
                        .graphicsLayer {
                            scaleY = activeScaleY
                        }
                        .shadow(elevation = 6.dp, shape = crownShape, clip = false)
                        .clip(crownShape)
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color(0xFF000000),
                                0.14f to Color(0xFF0B0B0C),
                                0.38f to Color(0xFF1B1B1E),
                                0.49f to Color(0xFF2B2B2F),
                                0.55f to Color(0xFF121214),
                                0.84f to Color(0xFF060607),
                                1.00f to Color(0xFF000000)
                            )
                        )
                ) {
                    val renderedAngle = angleAnim.value
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val cy = h / 2f
                        val radius = 21.5.dp.toPx()
                        val ridgeH = 2.5.dp.toPx()
                        val insetX = 1.5.dp.toPx()
                        val ridgeW = (w - insetX * 2f).coerceAtLeast(1f)
                        val ridgeCorner = CornerRadius(1.dp.toPx(), 1.dp.toPx())

                        // Draw 20 cylindrical rotating knurled ridges
                        for (i in 0 until WatchCrownMath.RIDGE_COUNT) {
                            var deg = (i * WatchCrownMath.STEP_DEG + renderedAngle) % 360f
                            if (deg > 180f) deg -= 360f
                            if (deg < -180f) deg += 360f
                            if (abs(deg) > 88f) continue

                            val rad = deg * (PI.toFloat() / 180f)
                            val cosA = cos(rad)
                            val yCenter = cy - sin(rad) * radius
                            val foreshortenedH = (ridgeH * cosA.coerceAtLeast(0.18f)).coerceAtLeast(0.8f)
                            val topY = yCenter - foreshortenedH / 2f
                            val alpha = cosA.coerceAtLeast(0f).pow(0.9f).coerceIn(0.08f, 1f)

                            // Dark trough shadow beneath ridge
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.90f * alpha),
                                topLeft = Offset(insetX, topY + 1.dp.toPx() * cosA),
                                size = Size(ridgeW, foreshortenedH),
                                cornerRadius = ridgeCorner
                            )
                            // Metallic ridge bevel gradient
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = 0.34f * alpha),
                                    0.40f to Color(0xFF505055).copy(alpha = 0.86f * alpha),
                                    1.0f to Color.Black.copy(alpha = 0.95f * alpha),
                                    startY = topY,
                                    endY = topY + foreshortenedH
                                ),
                                topLeft = Offset(insetX, topY),
                                size = Size(ridgeW, foreshortenedH),
                                cornerRadius = ridgeCorner
                            )
                        }

                        // Curved top/bottom ambient vignette + center specular band (crown::after)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.88f),
                                0.18f to Color.Black.copy(alpha = 0.22f),
                                0.48f to Color.White.copy(alpha = 0.12f),
                                0.62f to Color.Black.copy(alpha = 0.15f),
                                1.00f to Color.Black.copy(alpha = 0.92f)
                            ),
                            size = size
                        )

                        // Left specular rim highlight & right recessed edge shadow
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(0.5.dp.toPx(), 1.dp.toPx()),
                            end = Offset(0.5.dp.toPx(), h - 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.90f),
                            start = Offset(w - 0.5.dp.toPx(), 0f),
                            end = Offset(w - 0.5.dp.toPx(), h),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Iconic red crown indicator ring with subtle glow
                    Box(
                        modifier = Modifier
                            .align(AbsoluteAlignment.CenterLeft)
                            .width(2.5.dp)
                            .height(11.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp),
                                ambientColor = CrownRedAccent,
                                spotColor = CrownRedAccent
                            )
                            .background(
                                color = CrownRedAccent,
                                shape = RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)
                            )
                    )
                }
            }
        }
    }
}
