package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

enum class FormationIconKind {
    READ_QURAN,
    LISTEN,
    BOOKMARKS,
    NOTES,
    DOWNLOADS,
    SEARCH,
    SETTINGS,
    INFO
}

/**
 * Process-scoped tracker ensuring Quick Access and action icons run their 3D formation
 * animation strictly once per app cold launch and stay crisp and still on every
 * subsequent scroll, tab switch, or back-navigation.
 */
internal object FormationAnimationSession {
    private val playedKeys = ConcurrentHashMap.newKeySet<String>()

    fun hasPlayed(key: String): Boolean = key in playedKeys

    fun markPlayed(key: String) {
        playedKeys.add(key)
    }

    internal fun resetForTests() {
        playedKeys.clear()
    }
}

/**
 * Pure-Kotlin 5.4s master timeline & damped spring physics helpers:
 *  0.00..0.28 : 3D entrance, extruded body formation, layered sheet fanning
 *  0.28..0.76 : Physical follow-through wave, active motion & settled showcase frame
 *  0.76..0.92 : Clean de-formation / retraction
 *  0.92..1.00 : Rest frame before next cycle
 */
internal object FormationMotionMath {
    const val MASTER_DURATION_MS = 5400
    const val OPEN_PLAY_DURATION_MS = 2700
    const val SETTLED_T = 0.75f

    private val EaseDraw = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    private val EaseSettle = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    private val EaseBeat = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    fun segment(
        t: Float,
        start: Float,
        end: Float,
        ease: (Float) -> Float = { EaseDraw.transform(it) }
    ): Float {
        if (end <= start) return if (t >= end) 1f else 0f
        val raw = ((t - start) / (end - start)).coerceIn(0f, 1f)
        return ease(raw)
    }

    fun settleFraction(t: Float, start: Float, end: Float): Float =
        segment(t, start, end) { EaseSettle.transform(it) }

    fun drawFraction(t: Float, start: Float, end: Float): Float =
        segment(t, start, end) { EaseDraw.transform(it) }

    fun beatFraction(t: Float, start: Float, end: Float): Float =
        segment(t, start, end) { EaseBeat.transform(it) }

    /** Underdamped spring settle curve (0 -> overshoots gently -> settles at 1). */
    fun springSettle(u: Float, damping: Float = 5.4f, freq: Float = 11.2f): Float {
        val x = u.coerceIn(0f, 1f)
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        return (1f - exp(-damping * x) * cos(freq * x)).coerceIn(-0.1f, 1.24f)
    }

    /** Delayed physical sheet flutter wave peaking during active arrival and settling cleanly at SETTLED_T. */
    fun paperFlutter(t: Float, layerIndex: Int): Float {
        val phaseShift = layerIndex * 0.045f
        val activeStart = 0.08f + phaseShift
        val activeEnd = 0.74f
        if (t <= activeStart) return 0f
        val u = ((t - activeStart) / (activeEnd - activeStart)).coerceIn(0f, 1f)
        val envelope = exp(-2.3f * u) * sin((u * 2.25f + 0.14f) * PI).toFloat()
        val staticFan = (1f - layerIndex * 0.24f).coerceAtLeast(0.15f)
        val arrival = springSettle(((t - activeStart) / 0.26f).coerceIn(0f, 1f), damping = 5.0f, freq = 10.5f)
        return (staticFan * 0.56f * arrival + envelope * 0.52f).coerceIn(0f, 1.15f)
    }

    /** Continuous 3D perspective wobble that arrives dynamically and lands on a crisp isometric angle at SETTLED_T. */
    fun tiltAngleY(t: Float, restAngle: Float = -11f): Float {
        val enter = springSettle((t / 0.34f).coerceIn(0f, 1f), damping = 4.6f, freq = 9.5f)
        val activeWave = if (t in 0.24f..0.72f) {
            val u = (t - 0.24f) / 0.48f
            sin(u * 2f * PI).toFloat() * exp(-2.8f * u) * 7.5f
        } else {
            0f
        }
        return (-28f + (28f + restAngle) * enter + activeWave).coerceIn(-34f, 22f)
    }

    fun tiltAngleX(t: Float, restAngle: Float = 9f): Float {
        val enter = springSettle((t / 0.30f).coerceIn(0f, 1f), damping = 5.2f, freq = 9.8f)
        val activeWave = if (t in 0.26f..0.72f) {
            val u = (t - 0.26f) / 0.46f
            cos(u * 2f * PI).toFloat() * exp(-3.2f * u) * 4.5f
        } else {
            0f
        }
        return (24f + (restAngle - 24f) * enter + activeWave).coerceIn(-16f, 28f)
    }

    fun strokeLifecycle(
        t: Float,
        formStart: Float,
        formEnd: Float,
        retractStart: Float,
        retractEnd: Float
    ): Float = when {
        t <= formStart -> 0f
        t < formEnd -> drawFraction(t, formStart, formEnd)
        t <= retractStart -> 1f
        t < retractEnd -> 1f - drawFraction(t, retractStart, retractEnd)
        else -> 0f
    }

    fun settleLifecycle(
        t: Float,
        formStart: Float,
        formEnd: Float,
        retractStart: Float,
        retractEnd: Float
    ): Float = when {
        t <= formStart -> 0f
        t < formEnd -> settleFraction(t, formStart, formEnd)
        t <= retractStart -> 1f
        t < retractEnd -> 1f - settleFraction(t, retractStart, retractEnd)
        else -> 0f
    }

    /**
     * Precision circular boundary ring matching:
     * 0..4% dashoffset=C, 24..78% dashoffset=0, 92..100% dashoffset=-C.
     */
    fun boundaryRingArc(t: Float): Pair<Float, Float> {
        return when {
            t <= 0.04f -> -90f to 0f
            t < 0.24f -> {
                val f = drawFraction(t, 0.04f, 0.24f)
                -90f to (360f * f)
            }
            t <= 0.78f -> -90f to 360f
            t < 0.92f -> {
                val u = drawFraction(t, 0.78f, 0.92f)
                (-90f + 360f * u) to (360f * (1f - u))
            }
            else -> 270f to 0f
        }
    }

    /** Subtle container settle matching @keyframes frameEntrance in 0..1 normalized lift. */
    fun frameEntranceAmount(t: Float): Float = when {
        t <= 0f -> 0f
        t < 0.14f -> settleFraction(t, 0f, 0.14f)
        t <= 0.82f -> 1f
        else -> 1f - settleFraction(t, 0.82f, 1f)
    }

    /** Dual-beat settle offset (0..1 -> downward/upward accent). */
    fun twoBeatLift(t: Float): Float = when {
        t in 0.28f..0.38f -> beatFraction(t, 0.28f, 0.38f)
        t in 0.38f..0.46f -> 1f - beatFraction(t, 0.38f, 0.46f)
        t in 0.50f..0.58f -> beatFraction(t, 0.50f, 0.58f)
        t in 0.58f..0.66f -> 1f - beatFraction(t, 0.58f, 0.66f)
        else -> 0f
    }

    /** Measured 4-bar equalizer heights in 0..1 matching HTML eq1..eq4 curves. */
    fun eqBarLevel(t: Float, barIndex: Int): Float {
        val enterStart = 0.20f + barIndex * 0.02f
        val enterEnd = 0.28f + barIndex * 0.02f
        if (t <= enterStart || t >= 0.86f) return 0f
        if (t < enterEnd) {
            val base = when (barIndex) {
                0 -> 0.85f
                1 -> 0.45f
                2 -> 0.95f
                else -> 0.50f
            }
            return base * beatFraction(t, enterStart, enterEnd)
        }
        if (t > 0.76f) {
            val endVal = when (barIndex) {
                0 -> 0.85f
                1 -> 0.45f
                2 -> 0.95f
                else -> 0.50f
            }
            return endVal * (1f - beatFraction(t, 0.76f, 0.86f))
        }
        val activeU = ((t - enterEnd) / (0.76f - enterEnd)).coerceIn(0f, 1f)
        return when (barIndex) {
            0 -> lerpKeyframes(activeU, 0.85f, 0.35f, 0.85f, 0.35f, 0.85f)
            1 -> lerpKeyframes(activeU, 0.45f, 1.00f, 0.45f, 1.00f, 0.45f)
            2 -> lerpKeyframes(activeU, 0.95f, 0.40f, 0.95f, 0.40f, 0.95f)
            else -> lerpKeyframes(activeU, 0.50f, 0.80f, 0.50f, 0.80f, 0.50f)
        }
    }

    private fun lerpKeyframes(u: Float, vararg values: Float): Float {
        if (values.size < 2) return values.firstOrNull() ?: 0f
        val scaled = u * (values.size - 1)
        val idx = scaled.toInt().coerceIn(0, values.size - 2)
        val local = EaseBeat.transform((scaled - idx).coerceIn(0f, 1f))
        return values[idx] + (values[idx + 1] - values[idx]) * local
    }
}

@Composable
fun rememberFormationCycleProgress(
    phaseOffsetMs: Int = 0,
    sessionKey: String? = null
): Float {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val animatorsEnabled = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale > 0f
        }.getOrDefault(true)
    }
    val effectiveKey = remember(phaseOffsetMs, sessionKey) {
        sessionKey ?: "formation_slot_$phaseOffsetMs"
    }
    val alreadyPlayed = remember(effectiveKey) {
        FormationAnimationSession.hasPlayed(effectiveKey)
    }
    val anim = remember(effectiveKey) {
        Animatable(
            if (alreadyPlayed || isPreview || !animatorsEnabled) {
                FormationMotionMath.SETTLED_T
            } else {
                0f
            }
        )
    }
    LaunchedEffect(effectiveKey, isPreview, animatorsEnabled) {
        if (!FormationAnimationSession.hasPlayed(effectiveKey) && !isPreview && animatorsEnabled) {
            FormationAnimationSession.markPlayed(effectiveKey)
            if (phaseOffsetMs > 0) {
                delay(phaseOffsetMs.toLong())
            }
            anim.animateTo(
                targetValue = FormationMotionMath.SETTLED_T,
                animationSpec = tween(
                    durationMillis = FormationMotionMath.OPEN_PLAY_DURATION_MS,
                    easing = LinearEasing
                )
            )
        } else {
            anim.snapTo(FormationMotionMath.SETTLED_T)
        }
    }
    return anim.value
}

@Composable
fun FormationMotionIcon(
    kind: FormationIconKind,
    inkColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    phaseOffsetMs: Int = 0,
    showBoundaryRing: Boolean = true,
    progressOverride: Float? = null,
    sessionKey: String? = null
) {
    val cycleT = progressOverride ?: rememberFormationCycleProgress(
        phaseOffsetMs = phaseOffsetMs,
        sessionKey = sessionKey ?: "icon_${kind.name}_$phaseOffsetMs"
    )
    val trackColor = inkColor.copy(alpha = 0.08f)

    // True 3D perspective camera tilt driven by damped spring physics — arrives dramatically once on launch
    // and rests on a crisp sculpted isometric angle with subtle sheen.
    val rotY = FormationMotionMath.tiltAngleY(
        cycleT,
        restAngle = when (kind) {
            FormationIconKind.NOTES -> -10f
            FormationIconKind.DOWNLOADS -> 7f
            FormationIconKind.READ_QURAN -> -6f
            FormationIconKind.BOOKMARKS -> -9f
            FormationIconKind.LISTEN -> 8f
            FormationIconKind.SEARCH -> -8f
            FormationIconKind.SETTINGS -> 6f
            FormationIconKind.INFO -> -5f
        }
    )
    val rotX = FormationMotionMath.tiltAngleX(
        cycleT,
        restAngle = when (kind) {
            FormationIconKind.NOTES -> 7f
            FormationIconKind.DOWNLOADS -> 8f
            FormationIconKind.READ_QURAN -> 10f
            else -> 6f
        }
    )
    val entranceScale = 0.72f + 0.28f * FormationMotionMath.springSettle(
        (cycleT / 0.28f).coerceIn(0f, 1f),
        damping = 5.6f,
        freq = 10.6f
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                cameraDistance = 11f * density
                rotationY = rotY
                rotationX = rotX
                scaleX = entranceScale.coerceIn(0.65f, 1.08f)
                scaleY = entranceScale.coerceIn(0.65f, 1.08f)
            }
    ) {
        val s = this.size.minDimension / 128f
        val ox = (this.size.width - 128f * s) / 2f
        val oy = (this.size.height - 128f * s) / 2f

        withTransform({
            translate(left = ox, top = oy)
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
        }) {
            if (showBoundaryRing) {
                drawCircle(
                    color = trackColor,
                    radius = 57f,
                    center = Offset(64f, 64f),
                    style = Stroke(width = 2.6f)
                )
                val (startDeg, sweepDeg) = FormationMotionMath.boundaryRingArc(cycleT)
                if (sweepDeg > 0.4f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.35f),
                                accentColor.copy(alpha = 0.85f),
                                inkColor.copy(alpha = 0.42f),
                                accentColor.copy(alpha = 0.35f)
                            ),
                            center = Offset(64f, 64f)
                        ),
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = Offset(7f, 7f),
                        size = Size(114f, 114f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                    )
                }
            }

            when (kind) {
                FormationIconKind.READ_QURAN -> drawReadQuran3D(cycleT, inkColor, accentColor)
                FormationIconKind.LISTEN -> drawListen3D(cycleT, inkColor, accentColor)
                FormationIconKind.BOOKMARKS -> drawBookmarks3D(cycleT, inkColor, accentColor)
                FormationIconKind.NOTES -> drawNotes3D(cycleT, inkColor, accentColor)
                FormationIconKind.DOWNLOADS -> drawDownloads3D(cycleT, inkColor, accentColor)
                FormationIconKind.SEARCH -> drawSearch3D(cycleT, inkColor, accentColor)
                FormationIconKind.SETTINGS -> drawSettings3D(cycleT, inkColor, accentColor)
                FormationIconKind.INFO -> drawInfo3D(cycleT, inkColor, accentColor)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3D Physical Sculpting & Studio Lighting Helpers
// ---------------------------------------------------------------------------

private fun shadeColor(color: Color, darkness: Float): Color =
    lerp(color, Color(0xFF0A0D14), darkness.coerceIn(0f, 1f))

private fun tintColor(color: Color, lightness: Float): Color =
    lerp(color, Color.White, lightness.coerceIn(0f, 1f))

private fun DrawScope.drawGroundContactShadow(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    alpha: Float
) {
    if (alpha <= 0.01f || rx <= 1f || ry <= 1f) return
    withTransform({
        translate(left = cx, top = cy)
        scale(scaleX = 1f, scaleY = ry / rx, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF06090F).copy(alpha = alpha),
                    Color(0xFF06090F).copy(alpha = alpha * 0.42f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = rx
            ),
            radius = rx,
            center = Offset.Zero
        )
    }
}

private fun DrawScope.drawBeveledSlab(
    rect: Rect,
    cornerRadius: Float,
    depthX: Float,
    depthY: Float,
    baseColor: Color,
    alpha: Float = 1f
) {
    val sideDark = shadeColor(baseColor, 0.36f).copy(alpha = alpha)
    val sideMid = shadeColor(baseColor, 0.22f).copy(alpha = alpha)
    val faceLight = tintColor(baseColor, 0.28f).copy(alpha = alpha)
    val faceMid = baseColor.copy(alpha = alpha)
    val faceDeep = shadeColor(baseColor, 0.14f).copy(alpha = alpha)

    // Extruded back/side wall layers for genuine solid thickness
    val steps = 4
    for (i in steps downTo 1) {
        val f = i.toFloat() / steps
        drawRoundRect(
            color = lerp(sideMid, sideDark, f),
            topLeft = Offset(rect.left + depthX * f, rect.top + depthY * f),
            size = rect.size,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius)
        )
    }

    // Lit front sculpted face (studio key light from top-left)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(faceLight, faceMid, faceDeep),
            start = Offset(rect.left, rect.top),
            end = Offset(rect.right, rect.bottom)
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
    )

    // Crisp top-left specular bevel rim highlight
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.68f * alpha),
                Color.White.copy(alpha = 0.18f * alpha),
                Color.Transparent
            ),
            start = Offset(rect.left, rect.top),
            end = Offset(rect.right, rect.bottom)
        ),
        topLeft = Offset(rect.left + 0.9f, rect.top + 0.9f),
        size = Size(rect.width - 1.8f, rect.height - 1.8f),
        cornerRadius = CornerRadius(cornerRadius - 0.8f, cornerRadius - 0.8f),
        style = Stroke(width = 1.6f)
    )
}

/**
 * Draws a fluttering 3D sheet pinned along its top edge, fanning out forward & left/right
 * with subtle curved paper highlights and a cast shadow onto the sheet underneath.
 */
private fun DrawScope.drawFlutteringSheet(
    topLeft: Offset,
    width: Float,
    height: Float,
    flutter: Float,
    shadowStrength: Float,
    inkLines: Boolean = false
) {
    val curlX = -flutter * 14.5f
    val curlY = -flutter * 6.5f
    val bellyY = flutter * 3.8f

    val sheetPath = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(topLeft.x + width, topLeft.y)
        cubicTo(
            topLeft.x + width + curlX * 0.25f,
            topLeft.y + height * 0.55f,
            topLeft.x + width + curlX * 0.65f,
            topLeft.y + height * 0.88f + curlY * 0.45f,
            topLeft.x + width + curlX * 0.85f,
            topLeft.y + height + curlY * 0.55f
        )
        quadraticTo(
            topLeft.x + width * 0.46f + curlX,
            topLeft.y + height + bellyY + curlY,
            topLeft.x + curlX * 1.15f,
            topLeft.y + height + curlY * 0.78f
        )
        cubicTo(
            topLeft.x + curlX * 0.75f,
            topLeft.y + height * 0.72f + curlY * 0.2f,
            topLeft.x + curlX * 0.2f,
            topLeft.y + height * 0.32f,
            topLeft.x,
            topLeft.y
        )
        close()
    }

    // Cast shadow onto layer underneath
    if (shadowStrength > 0.01f) {
        withTransform({ translate(left = 2.6f + flutter * 1.8f, top = 3.8f + flutter * 2.5f) }) {
            drawPath(
                path = sheetPath,
                color = Color(0xFF141824).copy(alpha = 0.19f * shadowStrength)
            )
        }
    }

    // Crisp multi-stop paper curvature lighting
    drawPath(
        path = sheetPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF6F7FA),
                Color(0xFFE4E8F0)
            ),
            start = Offset(topLeft.x + width * 0.18f, topLeft.y),
            end = Offset(topLeft.x + width + curlX, topLeft.y + height + curlY)
        )
    )

    // Subtle paper edge thickness stroke
    drawPath(
        path = sheetPath,
        color = Color(0xFFCFD6E3).copy(alpha = 0.72f),
        style = Stroke(width = 1.1f, join = StrokeJoin.Round)
    )

    // Subtle crisp ruled lines anchored to the fluttering surface
    if (inkLines) {
        val lineColor = Color(0xFF8C97AB).copy(alpha = 0.42f)
        for (row in 0..1) {
            val yf = 0.32f + row * 0.20f
            val xOff = curlX * yf * 0.72f
            val yOff = curlY * yf * 0.35f
            drawLine(
                color = lineColor,
                start = Offset(topLeft.x + 9f + xOff, topLeft.y + height * yf + yOff),
                end = Offset(topLeft.x + width - (if (row == 0) 11f else 18f) + xOff * 0.8f, topLeft.y + height * yf + yOff),
                strokeWidth = 2.1f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws a thick sculpted glossy 3D path (matching the floating glossy dark checkmark
 * in the attached reference GIF) with cast shadow, deep cylindrical body, and crisp top-left glint.
 */
private fun DrawScope.drawGlossyEmblemStroke(
    path: Path,
    bodyColor: Color,
    strokeWidth: Float,
    shadowOffset: Offset,
    shadowAlpha: Float
) {
    // Dynamic soft contact/drop shadow projected onto the surface below
    if (shadowAlpha > 0.01f) {
        withTransform({ translate(left = shadowOffset.x, top = shadowOffset.y) }) {
            drawPath(
                path = path,
                color = Color(0xFF0A0D14).copy(alpha = shadowAlpha),
                style = Stroke(width = strokeWidth * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    // Thick extruded underside bevel
    withTransform({ translate(left = 1.3f, top = 1.9f) }) {
        drawPath(
            path = path,
            color = shadeColor(bodyColor, 0.55f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Core sculpted glossy cylinder
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                tintColor(bodyColor, 0.24f),
                bodyColor,
                shadeColor(bodyColor, 0.28f)
            ),
            start = Offset(30f, 30f),
            end = Offset(98f, 98f)
        ),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Crisp studio rim specular highlight riding the upper-left ridge
    withTransform({ translate(left = -1.1f, top = -1.5f) }) {
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.56f),
            style = Stroke(width = strokeWidth * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

// ---------------------------------------------------------------------------
// 7 Bespoke Hyper-Realistic 3D Physical Icons
// ---------------------------------------------------------------------------

/**
 * NOTES: Sculpted 3D clipboard + top clasp + 4 fanned fluttering paper sheets +
 * floating glossy 3D checkmark bobbing with dynamic shadow (directly inspired by attached GIF).
 */
private fun DrawScope.drawNotes3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val bodyLift = -5.5f * FormationMotionMath.twoBeatLift(t)
    val shadowScale = 1f - 0.12f * (-bodyLift / 5.5f)

    // Grounded elliptical cast shadow underneath clipboard
    drawGroundContactShadow(
        cx = 64f,
        cy = 104f,
        rx = 34f * shadowScale,
        ry = 8.5f * shadowScale,
        alpha = 0.34f * shadowScale
    )

    withTransform({ translate(top = bodyLift) }) {
        // Thick 3D beveled clipboard chassis
        drawBeveledSlab(
            rect = Rect(left = 34f, top = 30f, right = 94f, bottom = 97f),
            cornerRadius = 11f,
            depthX = 4.8f,
            depthY = 4.6f,
            baseColor = accent
        )

        // Recessed inner bed shadow around the paper stack
        drawRoundRect(
            color = shadeColor(accent, 0.42f).copy(alpha = 0.38f),
            topLeft = Offset(39f, 39f),
            size = Size(50f, 52f),
            cornerRadius = CornerRadius(5f, 5f)
        )

        // 4 fanned fluttering paper sheets with staggered harmonic spring phases
        for (layer in 3 downTo 0) {
            val flutter = FormationMotionMath.paperFlutter(t, layer)
            val baseOffset = layer * 1.15f
            drawFlutteringSheet(
                topLeft = Offset(40f + baseOffset * 0.4f, 40f + baseOffset * 0.5f),
                width = 47f,
                height = 48f - baseOffset * 0.6f,
                flutter = flutter * (1f - layer * 0.22f) + (3 - layer) * 0.18f,
                shadowStrength = if (layer == 3) 0.55f else 0.85f,
                inkLines = (layer == 0)
            )
        }

        // Sculpted 3D metallic/glossy clipboard clasp + recessed eyelet hole
        drawBeveledSlab(
            rect = Rect(left = 48f, top = 21f, right = 80f, bottom = 36f),
            cornerRadius = 6f,
            depthX = 3.2f,
            depthY = 2.8f,
            baseColor = tintColor(accent, 0.14f)
        )
        drawCircle(
            color = shadeColor(accent, 0.55f),
            radius = 3.2f,
            center = Offset(64f, 27.5f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = 1.1f,
            center = Offset(62.9f, 26.4f)
        )

        // Floating glossy dark 3D checkmark hovering above the top fluttering sheet
        val checkArrive = FormationMotionMath.springSettle(
            ((t - 0.16f) / 0.28f).coerceIn(0f, 1f),
            damping = 4.9f,
            freq = 10.8f
        ).coerceIn(0f, 1.16f)
        if (checkArrive > 0.02f) {
            val floatZ = 4.5f + 2.8f * FormationMotionMath.twoBeatLift(t)
            val flutterTop = FormationMotionMath.paperFlutter(t, 0)
            val checkPath = Path().apply {
                moveTo(49f - flutterTop * 5f, 65f - floatZ)
                lineTo(59f - flutterTop * 3.5f, 75f - floatZ)
                lineTo(79f - flutterTop * 1.5f, 51f - floatZ)
            }
            withTransform({
                scale(
                    scaleX = checkArrive,
                    scaleY = checkArrive,
                    pivot = Offset(62f, 64f)
                )
            }) {
                drawGlossyEmblemStroke(
                    path = checkPath,
                    bodyColor = shadeColor(ink, 0.45f),
                    strokeWidth = 7.4f,
                    shadowOffset = Offset(3.8f + floatZ * 0.45f, 5.2f + floatZ * 0.65f),
                    shadowAlpha = 0.30f * checkArrive.coerceIn(0f, 1f)
                )
            }
        }
    }
}

/**
 * READ_QURAN: Sculpted 3D hardcover open Mushaf resting in studio light with fanned
 * arching parchment leaves, spine valley shadow, and a glossy waving silk ribbon.
 */
private fun DrawScope.drawReadQuran3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val liftY = -4.2f * FormationMotionMath.twoBeatLift(t)
    val fan = FormationMotionMath.paperFlutter(t, 0)

    drawGroundContactShadow(cx = 64f, cy = 99f, rx = 41f, ry = 8.8f, alpha = 0.34f)

    withTransform({ translate(top = liftY) }) {
        // Hardcover extruded leather base cover
        drawBeveledSlab(
            rect = Rect(left = 22f, top = 41f, right = 106f, bottom = 87f),
            cornerRadius = 8f,
            depthX = 3.8f,
            depthY = 5.4f,
            baseColor = shadeColor(accent, 0.08f)
        )

        // Recessed spine leather groove
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFF0A0D14).copy(alpha = 0.36f), Color.Transparent),
                startX = 56f,
                endX = 72f
            ),
            topLeft = Offset(56f, 41f),
            size = Size(16f, 46f)
        )

        // Layered stacked left/right parchment pages curving out of the binding
        for (i in 2 downTo 0) {
            val arch = (i * 2.2f) + fan * (if (i == 0) 6.5f else 2.5f)
            val yShift = i * 2.0f
            val paperColorTop = lerp(Color(0xFFFFFFFF), Color(0xFFEAE4D6), i * 0.35f)
            val paperColorBot = lerp(Color(0xFFF3EFE6), Color(0xFFD9D1C0), i * 0.35f)

            val leftLeaf = Path().apply {
                moveTo(64f, 44f + yShift)
                cubicTo(52f, 34f - arch * 0.45f, 36f, 34f - arch * 0.2f, 26f, 40f + yShift)
                lineTo(26f, 79f + yShift)
                cubicTo(36f, 74f, 52f, 74f + yShift * 0.3f, 64f, 84f + yShift)
                close()
            }
            val rightLeaf = Path().apply {
                moveTo(64f, 44f + yShift)
                cubicTo(76f, 34f - arch * 0.45f, 92f, 34f - arch * 0.2f, 102f, 40f + yShift)
                lineTo(102f, 79f + yShift)
                cubicTo(92f, 74f, 76f, 74f + yShift * 0.3f, 64f, 84f + yShift)
                close()
            }

            drawPath(
                leftLeaf,
                brush = Brush.horizontalGradient(
                    colors = listOf(paperColorBot, paperColorTop, Color(0xFFDAD2C1)),
                    startX = 26f,
                    endX = 64f
                )
            )
            drawPath(
                rightLeaf,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFDAD2C1), paperColorTop, paperColorBot),
                    startX = 64f,
                    endX = 102f
                )
            )
            drawPath(leftLeaf, Color(0xFFC5BCA8).copy(alpha = 0.6f), style = Stroke(width = 1.0f))
            drawPath(rightLeaf, Color(0xFFC5BCA8).copy(alpha = 0.6f), style = Stroke(width = 1.0f))
        }

        // Delicate Arabic script ink strokes resting on the top curved leaves
        val lineTint = shadeColor(ink, 0.2f).copy(alpha = 0.42f)
        for (row in 0..2) {
            val y = 51f + row * 8.5f
            drawLine(lineTint, Offset(33f, y), Offset(56f, y + 1.5f), strokeWidth = 2.1f, cap = StrokeCap.Round)
            drawLine(lineTint, Offset(72f, y + 1.5f), Offset(95f, y), strokeWidth = 2.1f, cap = StrokeCap.Round)
        }

        // Active turning translucent silk leaf sweep across the center binding
        val turnProgress = when {
            t in 0.26f..0.48f -> FormationMotionMath.beatFraction(t, 0.26f, 0.48f)
            t in 0.50f..0.72f -> FormationMotionMath.beatFraction(t, 0.50f, 0.72f)
            else -> -1f
        }
        if (turnProgress in 0f..1f) {
            val arcLift = sin(turnProgress * PI).toFloat()
            val tipX = 96f - (96f - 32f) * turnProgress
            val turnLeaf = Path().apply {
                moveTo(64f, 44f)
                quadraticTo((64f + tipX) * 0.5f, 26f - 14f * arcLift, tipX, 40f - 8f * arcLift)
                lineTo(tipX, 78f - 6f * arcLift)
                quadraticTo((64f + tipX) * 0.5f, 67f - 10f * arcLift, 64f, 84f)
                close()
            }
            drawPath(
                turnLeaf,
                color = Color.White.copy(alpha = 0.90f * arcLift)
            )
            drawPath(
                turnLeaf,
                color = Color(0xFFB5A992).copy(alpha = 0.65f * arcLift),
                style = Stroke(width = 1.2f)
            )
        }

        // Sculpted floating burgundy-gold silk bookmark ribbon hanging over the spine
        val sway = sin(t * 3.5f * PI).toFloat() * 3.2f * (1f - (t / 0.8f).coerceIn(0f, 0.7f))
        val ribbon = Path().apply {
            moveTo(60f, 43f)
            lineTo(68f, 43f)
            lineTo(68f + sway, 98f)
            lineTo(64f + sway * 0.9f, 92.5f)
            lineTo(60f + sway, 98f)
            close()
        }
        drawPath(ribbon, color = Color(0xFF0A0D14).copy(alpha = 0.22f))
        drawPath(
            ribbon,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD94A5A), Color(0xFF9F2232))
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(62.2f, 45f),
            end = Offset(62.2f + sway * 0.7f, 92f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * LISTEN: Sculpted 3D studio headphones with beveled earcups, glossy headband,
 * cushioned pads, and 4 bouncing 3D cylindrical equalizer bars.
 */
private fun DrawScope.drawListen3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val liftY = -4.0f * FormationMotionMath.twoBeatLift(t)
    drawGroundContactShadow(cx = 64f, cy = 100f, rx = 34f, ry = 8.0f, alpha = 0.30f)

    withTransform({ translate(top = liftY) }) {
        // Curved glossy 3D headband with extruded depth shadow
        val archPath = Path().apply {
            arcTo(
                rect = Rect(35f, 27f, 93f, 85f),
                startAngleDegrees = 186f,
                sweepAngleDegrees = 168f,
                forceMoveTo = true
            )
        }
        drawGlossyEmblemStroke(
            path = archPath,
            bodyColor = accent,
            strokeWidth = 11.2f,
            shadowOffset = Offset(3.5f, 4.8f),
            shadowAlpha = 0.24f
        )

        // Left & Right 3D sculpted beveled earcups
        val leftCup = Rect(26f, 54f, 46f, 88f)
        val rightCup = Rect(82f, 54f, 102f, 88f)
        drawBeveledSlab(leftCup, cornerRadius = 9f, depthX = 4.2f, depthY = 3.8f, baseColor = shadeColor(ink, 0.20f))
        drawBeveledSlab(rightCup, cornerRadius = 9f, depthX = 4.2f, depthY = 3.8f, baseColor = shadeColor(ink, 0.20f))

        // Glossy metallic accent earcup rings
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(tintColor(accent, 0.35f), accent)),
            topLeft = Offset(31f, 60f),
            size = Size(9f, 22f),
            cornerRadius = CornerRadius(4.5f, 4.5f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(tintColor(accent, 0.35f), accent)),
            topLeft = Offset(87f, 60f),
            size = Size(9f, 22f),
            cornerRadius = CornerRadius(4.5f, 4.5f)
        )
    }

    // 4 sculpted 3D cylindrical acoustic equalizer bars with contact shadows underneath
    val barCenters = floatArrayOf(52.5f, 60.2f, 67.8f, 75.5f)
    val barMaxHeights = floatArrayOf(22f, 30f, 26f, 19f)
    val baseY = 89f
    val barW = 5.4f
    for (i in 0..3) {
        val rawLevel = FormationMotionMath.eqBarLevel(t, i)
        val level = rawLevel.coerceAtLeast(if (t >= 0.24f && t <= 0.78f) 0.26f else 0f)
        if (level > 0.02f) {
            val h = barMaxHeights[i] * level
            val rect = Rect(
                left = barCenters[i] - barW / 2f,
                top = baseY - h,
                right = barCenters[i] + barW / 2f,
                bottom = baseY
            )
            drawGroundContactShadow(barCenters[i], baseY + 2f, 4.5f, 1.8f, 0.22f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(tintColor(accent, 0.36f), accent, shadeColor(accent, 0.24f)),
                    startY = rect.top,
                    endY = rect.bottom
                ),
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.58f),
                start = Offset(rect.left + 1.4f, rect.top + 2.5f),
                end = Offset(rect.left + 1.4f, (rect.bottom - 2.5f).coerceAtLeast(rect.top + 2.5f)),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * BOOKMARKS: Sculpted 3D fluttering parchment backing card + glossy extruded ribbon
 * pennant + floating 3D checkmark stamping into place with spring overshoot.
 */
private fun DrawScope.drawBookmarks3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val liftY = -3.8f * FormationMotionMath.twoBeatLift(t)
    val fan = FormationMotionMath.paperFlutter(t, 0)

    drawGroundContactShadow(cx = 64f, cy = 102f, rx = 31f, ry = 8.2f, alpha = 0.32f)

    withTransform({ translate(top = liftY) }) {
        // Fanning translucent backing sheets peeking behind bookmark
        drawFlutteringSheet(
            topLeft = Offset(34f, 34f),
            width = 56f,
            height = 54f,
            flutter = 0.55f + fan * 0.45f,
            shadowStrength = 0.55f
        )

        // Sculpted thick 3D ribbon pennant
        val pennant = Path().apply {
            moveTo(41f, 25f)
            lineTo(87f, 25f)
            lineTo(87f, 94f)
            lineTo(64f, 76f)
            lineTo(41f, 94f)
            close()
        }

        // Extruded dark thickness wall
        withTransform({ translate(left = 4.6f, top = 4.8f) }) {
            drawPath(pennant, shadeColor(accent, 0.42f))
        }
        // Studio-lit sculpted ribbon body
        drawPath(
            pennant,
            brush = Brush.linearGradient(
                colors = listOf(tintColor(accent, 0.28f), accent, shadeColor(accent, 0.18f)),
                start = Offset(41f, 25f),
                end = Offset(87f, 94f)
            )
        )
        // Specular top-left bevel glint
        drawPath(
            pennant,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.62f), Color.Transparent),
                start = Offset(41f, 25f),
                end = Offset(84f, 80f)
            ),
            style = Stroke(width = 1.8f, join = StrokeJoin.Round)
        )

        // Stitched horizontal header band
        drawLine(
            color = Color.White.copy(alpha = 0.40f),
            start = Offset(47f, 37f),
            end = Offset(81f, 37f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )

        // Floating glossy 3D checkmark / crest stamping with spring overshoot
        val checkScale = FormationMotionMath.springSettle(
            ((t - 0.18f) / 0.28f).coerceIn(0f, 1f),
            damping = 4.8f,
            freq = 10.6f
        ).coerceIn(0f, 1.15f)
        if (checkScale > 0.02f) {
            val checkPath = Path().apply {
                moveTo(52f, 56f)
                lineTo(61f, 65f)
                lineTo(76f, 48f)
            }
            withTransform({
                scale(checkScale, checkScale, pivot = Offset(64f, 57f))
            }) {
                drawGlossyEmblemStroke(
                    path = checkPath,
                    bodyColor = Color.White,
                    strokeWidth = 6.2f,
                    shadowOffset = Offset(2.8f, 4.2f),
                    shadowAlpha = 0.28f * checkScale.coerceIn(0f, 1f)
                )
            }
        }
    }
}

/**
 * SEARCH: Sculpted 3D optical magnifying lens with extruded metallic ring,
 * curved glass dome highlight, cylindrical handle, and bobbing inner focus reticle.
 */
private fun DrawScope.drawSearch3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val sweepX = when {
        t in 0.26f..0.44f -> 3.6f * FormationMotionMath.beatFraction(t, 0.26f, 0.44f)
        t in 0.44f..0.62f -> 3.6f - 7.2f * FormationMotionMath.beatFraction(t, 0.44f, 0.62f)
        t in 0.62f..0.74f -> -3.6f * (1f - FormationMotionMath.beatFraction(t, 0.62f, 0.74f))
        else -> 0f
    }
    drawGroundContactShadow(cx = 64f + sweepX * 0.5f, cy = 100f, rx = 31f, ry = 7.8f, alpha = 0.30f)

    withTransform({ translate(left = sweepX) }) {
        // Sculpted cylindrical handle with extruded shadow
        val handlePath = Path().apply {
            moveTo(73f, 73f)
            lineTo(94f, 94f)
        }
        drawGlossyEmblemStroke(
            path = handlePath,
            bodyColor = shadeColor(ink, 0.25f),
            strokeWidth = 12.2f,
            shadowOffset = Offset(3.5f, 4.8f),
            shadowAlpha = 0.26f
        )

        // Optical glass dome fill with translucent radial reflection
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.90f),
                    tintColor(accent, 0.72f).copy(alpha = 0.62f),
                    tintColor(accent, 0.35f).copy(alpha = 0.34f)
                ),
                center = Offset(49f, 47f),
                radius = 28f
            ),
            radius = 22f,
            center = Offset(57f, 57f)
        )

        // Extruded thick metallic bezel ring
        drawCircle(
            color = shadeColor(accent, 0.45f),
            radius = 23f,
            center = Offset(60.6f, 61.2f),
            style = Stroke(width = 8.4f)
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(tintColor(accent, 0.34f), accent, shadeColor(accent, 0.20f)),
                start = Offset(32f, 32f),
                end = Offset(82f, 82f)
            ),
            radius = 23f,
            center = Offset(57f, 57f),
            style = Stroke(width = 8.2f)
        )

        // Curved glass dome specular glint
        drawArc(
            color = Color.White.copy(alpha = 0.85f),
            startAngle = -148f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(41f, 41f),
            size = Size(32f, 32f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )

        // Inner precision reticle
        val focus = FormationMotionMath.springSettle(((t - 0.16f) / 0.26f).coerceIn(0f, 1f)).coerceIn(0f, 1.1f)
        if (focus > 0.05f) {
            val r = 5.5f * focus
            drawLine(accent, Offset(57f - r, 57f), Offset(57f + r, 57f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            drawLine(accent, Offset(57f, 57f - r), Offset(57f, 57f + r), strokeWidth = 2.5f, cap = StrokeCap.Round)
        }
    }
}

/**
 * SETTINGS: Sculpted 3D machined horological gear with true extruded 8-tooth depth wall,
 * recessed dark bearing hub, glossy center jewel pin, and crisp indexed detents.
 */
private fun DrawScope.drawSettings3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    drawGroundContactShadow(cx = 64f, cy = 100f, rx = 31f, ry = 7.8f, alpha = 0.30f)

    val angle = when {
        t < 0.26f -> 0f
        t < 0.44f -> 22.5f * FormationMotionMath.springSettle((t - 0.26f) / 0.18f, damping = 5.2f, freq = 10f)
        t < 0.52f -> 22.5f
        t < 0.70f -> 22.5f + 22.5f * FormationMotionMath.springSettle((t - 0.52f) / 0.18f, damping = 5.2f, freq = 10f)
        else -> 45f
    }

    withTransform({
        rotate(degrees = angle, pivot = Offset(64f, 64f))
    }) {
        // Multi-step extruded 3D gear wall
        for (i in 4 downTo 1) {
            val f = i / 4f
            withTransform({ translate(left = 3.6f * f, top = 4.6f * f) }) {
                drawPath(
                    path = GearPath3D,
                    color = lerp(shadeColor(ink, 0.18f), shadeColor(ink, 0.48f), f)
                )
            }
        }
        // Studio-lit front brushed surface
        drawPath(
            path = GearPath3D,
            brush = Brush.linearGradient(
                colors = listOf(tintColor(ink, 0.38f), ink, shadeColor(ink, 0.14f)),
                start = Offset(30f, 30f),
                end = Offset(98f, 98f)
            )
        )
        drawPath(
            path = GearPath3D,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                start = Offset(32f, 32f),
                end = Offset(92f, 92f)
            ),
            style = Stroke(width = 1.6f, join = StrokeJoin.Round)
        )
    }

    // Recessed center bearing well
    drawCircle(
        color = shadeColor(ink, 0.58f),
        radius = 12.5f,
        center = Offset(64f, 64f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tintColor(accent, 0.40f), accent, shadeColor(accent, 0.34f)),
            center = Offset(61.5f, 61.5f),
            radius = 9f
        ),
        radius = 7.4f,
        center = Offset(64f, 64f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = 2.0f,
        center = Offset(61.6f, 61.4f)
    )
}

private val GearPath3D: Path by lazy {
    Path().apply {
        val teeth = 8
        val outerR = 32f
        val rootR = 23.5f
        val step = (2.0 * PI / teeth)
        for (i in 0 until teeth) {
            val base = i * step - PI / 2.0
            val p0 = base - step * 0.25
            val p1 = base - step * 0.14
            val p2 = base + step * 0.14
            val p3 = base + step * 0.25
            val x0 = 64f + (rootR * cos(p0)).toFloat()
            val y0 = 64f + (rootR * sin(p0)).toFloat()
            val x1 = 64f + (outerR * cos(p1)).toFloat()
            val y1 = 64f + (outerR * sin(p1)).toFloat()
            val x2 = 64f + (outerR * cos(p2)).toFloat()
            val y2 = 64f + (outerR * sin(p2)).toFloat()
            val x3 = 64f + (rootR * cos(p3)).toFloat()
            val y3 = 64f + (rootR * sin(p3)).toFloat()
            if (i == 0) moveTo(x0, y0) else lineTo(x0, y0)
            lineTo(x1, y1)
            lineTo(x2, y2)
            lineTo(x3, y3)
        }
        close()
    }
}

/**
 * INFO: Sculpted 3D ceramic disc medallion with extruded side thickness,
 * top-left directional specular gloss, floating 3D stem & bouncing spherical dot.
 */
private fun DrawScope.drawInfo3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val liftY = -3.8f * FormationMotionMath.twoBeatLift(t)
    drawGroundContactShadow(cx = 64f, cy = 101f, rx = 31f, ry = 8.0f, alpha = 0.32f)

    withTransform({ translate(top = liftY) }) {
        // Extruded medallion wall thickness
        for (i in 4 downTo 1) {
            val f = i / 4f
            drawCircle(
                color = lerp(shadeColor(accent, 0.20f), shadeColor(accent, 0.46f), f),
                radius = 30.5f,
                center = Offset(64f + 3.8f * f, 64f + 4.4f * f)
            )
        }
        // Sculpted curved medallion face
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tintColor(accent, 0.34f), accent, shadeColor(accent, 0.16f)),
                center = Offset(52f, 49f),
                radius = 44f
            ),
            radius = 30.5f,
            center = Offset(64f, 64f)
        )
        // Specular bevel rim highlight
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                start = Offset(34f, 34f),
                end = Offset(94f, 94f)
            ),
            radius = 29.4f,
            center = Offset(64f, 64f),
            style = Stroke(width = 1.8f)
        )

        // Floating 3D glossy stem
        val stemPath = Path().apply {
            moveTo(64f, 79f)
            lineTo(64f, 60f)
        }
        drawGlossyEmblemStroke(
            path = stemPath,
            bodyColor = Color.White,
            strokeWidth = 7.4f,
            shadowOffset = Offset(2.6f, 3.8f),
            shadowAlpha = 0.24f
        )

        // Floating glossy spherical orb dot with damped arrival bounce
        val orbScale = FormationMotionMath.springSettle(
            ((t - 0.14f) / 0.28f).coerceIn(0f, 1f),
            damping = 4.6f,
            freq = 10.6f
        ).coerceIn(0f, 1.18f)
        val orbBounce = -4.2f * FormationMotionMath.twoBeatLift(t)
        if (orbScale > 0.02f) {
            drawCircle(
                color = Color(0xFF0A0D14).copy(alpha = 0.24f * orbScale.coerceIn(0f, 1f)),
                radius = 5.2f * orbScale,
                center = Offset(66.5f, 52.0f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFE7EDF6)),
                    center = Offset(62.2f, 45.2f + orbBounce),
                    radius = 7f
                ),
                radius = 5.0f * orbScale,
                center = Offset(64f, 47.5f + orbBounce)
            )
        }
    }
}

/**
 * DOWNLOADS: Sculpted 3D rounded tray/dock base with a glossy floating download arrow
 * arriving with damped spring bounce and subtle studio shadow.
 */
private fun DrawScope.drawDownloads3D(
    t: Float,
    ink: Color,
    accent: Color
) {
    val liftY = -4.0f * FormationMotionMath.twoBeatLift(t)
    val arrowDrop = FormationMotionMath.springSettle(
        ((t - 0.10f) / 0.34f).coerceIn(0f, 1f),
        damping = 4.9f,
        freq = 10.2f
    )
    val arrowOffsetY = (-14f * (1f - arrowDrop)) + (2.4f * FormationMotionMath.twoBeatLift(t))

    drawGroundContactShadow(cx = 64f, cy = 99f, rx = 38f, ry = 8.4f, alpha = 0.32f)

    withTransform({ translate(top = liftY) }) {
        // Sculpted 3D tray base slab
        drawBeveledSlab(
            rect = Rect(left = 26f, top = 74f, right = 102f, bottom = 94f),
            cornerRadius = 9f,
            depthX = 3.6f,
            depthY = 4.8f,
            baseColor = accent
        )
        // Recessed tray slot groove across the top lip
        drawRoundRect(
            color = shadeColor(accent, 0.48f).copy(alpha = 0.44f),
            topLeft = Offset(38f, 77f),
            size = Size(52f, 5.5f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Left & right raised tray side posts for crisp inbox silhouette
        drawBeveledSlab(
            rect = Rect(left = 26f, top = 62f, right = 38f, bottom = 84f),
            cornerRadius = 5f,
            depthX = 2.6f,
            depthY = 2.8f,
            baseColor = tintColor(accent, 0.08f)
        )
        drawBeveledSlab(
            rect = Rect(left = 90f, top = 62f, right = 102f, bottom = 84f),
            cornerRadius = 5f,
            depthX = 2.6f,
            depthY = 2.8f,
            baseColor = tintColor(accent, 0.08f)
        )

        // Subtle glowing downward drop shaft + chevron arrowhead
        withTransform({ translate(top = arrowOffsetY) }) {
            val shaftPath = Path().apply {
                moveTo(64f, 24f)
                lineTo(64f, 64f)
            }
            val headPath = Path().apply {
                moveTo(46f, 49f)
                lineTo(64f, 67f)
                lineTo(82f, 49f)
            }
            drawGlossyEmblemStroke(
                path = shaftPath,
                bodyColor = shadeColor(ink, 0.30f),
                strokeWidth = 9.2f,
                shadowOffset = Offset(3.4f, 4.6f),
                shadowAlpha = 0.28f
            )
            drawGlossyEmblemStroke(
                path = headPath,
                bodyColor = shadeColor(ink, 0.30f),
                strokeWidth = 9.2f,
                shadowOffset = Offset(3.4f, 4.6f),
                shadowAlpha = 0.28f
            )
        }
    }
}

