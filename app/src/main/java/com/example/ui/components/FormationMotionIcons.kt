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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class FormationIconKind {
    READ_QURAN,
    LISTEN,
    BOOKMARKS,
    NOTES,
    SEARCH,
    SETTINGS,
    INFO
}

/**
 * Pure-Kotlin 5.4s master timeline helpers mirroring precision CSS keyframe curves:
 *  0.00..0.28 : Geometric formation (track + progress boundary + vector strokes + secondary details)
 *  0.28..0.76 : Active functional motion (rhythmic EQ, page turn, live pen ink, gear detents, etc.)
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
fun rememberFormationCycleProgress(phaseOffsetMs: Int = 0): Float {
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
    var hasPlayed by rememberSaveable(phaseOffsetMs) { mutableStateOf(false) }
    val anim = remember {
        Animatable(
            if (hasPlayed || isPreview || !animatorsEnabled) {
                FormationMotionMath.SETTLED_T
            } else {
                0f
            }
        )
    }
    LaunchedEffect(phaseOffsetMs, isPreview, animatorsEnabled) {
        if (!hasPlayed && !isPreview && animatorsEnabled) {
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
            hasPlayed = true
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
    progressOverride: Float? = null
) {
    val cycleT = progressOverride ?: rememberFormationCycleProgress(phaseOffsetMs)
    val trackColor = inkColor.copy(alpha = 0.11f)
    val paths = remember(kind) { IconVectorGeometry.createFor(kind) }

    Canvas(modifier = modifier.size(size)) {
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
                    radius = 54f,
                    center = Offset(64f, 64f),
                    style = Stroke(width = 3.6f)
                )
                val (startDeg, sweepDeg) = FormationMotionMath.boundaryRingArc(cycleT)
                if (sweepDeg > 0.4f) {
                    drawArc(
                        color = inkColor,
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = Offset(10f, 10f),
                        size = Size(108f, 108f),
                        style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                    )
                }
            }

            when (kind) {
                FormationIconKind.READ_QURAN -> drawReadQuran(cycleT, inkColor, accentColor, paths)
                FormationIconKind.LISTEN -> drawListen(cycleT, inkColor, accentColor, paths)
                FormationIconKind.BOOKMARKS -> drawBookmarks(cycleT, inkColor, accentColor, paths)
                FormationIconKind.NOTES -> drawNotes(cycleT, inkColor, accentColor, paths)
                FormationIconKind.SEARCH -> drawSearch(cycleT, inkColor, accentColor, paths)
                FormationIconKind.SETTINGS -> drawSettings(cycleT, inkColor, accentColor, paths)
                FormationIconKind.INFO -> drawInfo(cycleT, inkColor, accentColor, paths)
            }
        }
    }
}

private class SingleContourPath {
    val full = Path()
    val measure = PathMeasure()
    val segment = Path()
    var cachedLength = -1f

    fun prepare() {
        if (cachedLength < 0f) {
            measure.setPath(full, forceClosed = false)
            cachedLength = measure.length
        }
    }

    fun drawPartial(
        scope: DrawScope,
        fraction: Float,
        color: Color,
        strokeWidth: Float,
        startFraction: Float = 0f,
        cap: StrokeCap = StrokeCap.Round,
        join: StrokeJoin = StrokeJoin.Round
    ) {
        val clampedEnd = fraction.coerceIn(0f, 1f)
        val clampedStart = startFraction.coerceIn(0f, clampedEnd)
        if (clampedEnd - clampedStart <= 0.002f) return
        prepare()
        if (cachedLength <= 0f) return
        segment.reset()
        measure.getSegment(
            startDistance = cachedLength * clampedStart,
            stopDistance = cachedLength * clampedEnd,
            destination = segment,
            startWithMoveTo = true
        )
        scope.drawPath(
            path = segment,
            color = color,
            style = Stroke(width = strokeWidth, cap = cap, join = join)
        )
    }
}

private class IconVectorGeometry(val paths: List<SingleContourPath>) {
    companion object {
        fun createFor(kind: FormationIconKind): IconVectorGeometry = when (kind) {
            FormationIconKind.READ_QURAN -> buildReadQuran()
            FormationIconKind.LISTEN -> buildListen()
            FormationIconKind.BOOKMARKS -> buildBookmarks()
            FormationIconKind.NOTES -> buildNotes()
            FormationIconKind.SEARCH -> buildSearch()
            FormationIconKind.SETTINGS -> buildSettings()
            FormationIconKind.INFO -> buildInfo()
        }

        private fun buildReadQuran(): IconVectorGeometry {
            val spine = SingleContourPath().apply {
                full.moveTo(64f, 45f)
                full.lineTo(64f, 82f)
            }
            val leftPage = SingleContourPath().apply {
                full.moveTo(64f, 45f)
                full.cubicTo(56f, 40f, 43f, 40f, 35f, 44f)
                full.lineTo(35f, 80f)
                full.cubicTo(43f, 76f, 56f, 77f, 64f, 82f)
            }
            val rightPage = SingleContourPath().apply {
                full.moveTo(64f, 45f)
                full.cubicTo(72f, 40f, 85f, 40f, 93f, 44f)
                full.lineTo(93f, 80f)
                full.cubicTo(85f, 76f, 72f, 77f, 64f, 82f)
            }
            val leftLine1 = SingleContourPath().apply {
                full.moveTo(42f, 53f)
                full.quadraticTo(49f, 51f, 57f, 53f)
            }
            val leftLine2 = SingleContourPath().apply {
                full.moveTo(42f, 63f)
                full.quadraticTo(49f, 61f, 57f, 63f)
            }
            val rightLine1 = SingleContourPath().apply {
                full.moveTo(71f, 53f)
                full.quadraticTo(79f, 51f, 86f, 53f)
            }
            val rightLine2 = SingleContourPath().apply {
                full.moveTo(71f, 63f)
                full.quadraticTo(79f, 61f, 86f, 63f)
            }
            val ribbon = SingleContourPath().apply {
                full.moveTo(61f, 81f)
                full.lineTo(61f, 92f)
                full.lineTo(64f, 88.5f)
                full.lineTo(67f, 92f)
                full.lineTo(67f, 81f)
            }
            return IconVectorGeometry(
                listOf(spine, leftPage, rightPage, leftLine1, leftLine2, rightLine1, rightLine2, ribbon)
            )
        }

        private fun buildListen(): IconVectorGeometry {
            val arch = SingleContourPath().apply {
                full.arcTo(
                    rect = Rect(39f, 34f, 89f, 84f),
                    startAngleDegrees = 185f,
                    sweepAngleDegrees = 170f,
                    forceMoveTo = true
                )
            }
            val leftCup = SingleContourPath().apply {
                full.addRoundRect(
                    RoundRect(rect = Rect(34f, 57f, 46f, 81f), cornerRadius = CornerRadius(5f, 5f))
                )
            }
            val rightCup = SingleContourPath().apply {
                full.addRoundRect(
                    RoundRect(rect = Rect(82f, 57f, 94f, 81f), cornerRadius = CornerRadius(5f, 5f))
                )
            }
            return IconVectorGeometry(listOf(arch, leftCup, rightCup))
        }

        private fun buildBookmarks(): IconVectorGeometry {
            val ribbon = SingleContourPath().apply {
                full.moveTo(44f, 36f)
                full.lineTo(84f, 36f)
                full.lineTo(84f, 92f)
                full.lineTo(64f, 76f)
                full.lineTo(44f, 92f)
                full.close()
            }
            val topBand = SingleContourPath().apply {
                full.moveTo(44f, 47f)
                full.lineTo(84f, 47f)
            }
            val checkAccent = SingleContourPath().apply {
                full.moveTo(56f, 60f)
                full.lineTo(62f, 66f)
                full.lineTo(73f, 54f)
            }
            return IconVectorGeometry(listOf(ribbon, topBand, checkAccent))
        }

        private fun buildNotes(): IconVectorGeometry {
            val sheet = SingleContourPath().apply {
                full.moveTo(39f, 36f)
                full.lineTo(72f, 36f)
                full.lineTo(84f, 48f)
                full.lineTo(84f, 90f)
                full.lineTo(39f, 90f)
                full.close()
            }
            val fold = SingleContourPath().apply {
                full.moveTo(72f, 36f)
                full.lineTo(72f, 48f)
                full.lineTo(84f, 48f)
            }
            val line1 = SingleContourPath().apply {
                full.moveTo(48f, 51f)
                full.lineTo(65f, 51f)
            }
            val line2 = SingleContourPath().apply {
                full.moveTo(48f, 61f)
                full.lineTo(74f, 61f)
            }
            val activeLine = SingleContourPath().apply {
                full.moveTo(48f, 72f)
                full.lineTo(71f, 72f)
            }
            return IconVectorGeometry(listOf(sheet, fold, line1, line2, activeLine))
        }

        private fun buildSearch(): IconVectorGeometry {
            val lens = SingleContourPath().apply {
                full.addOval(Rect(38f, 38f, 76f, 76f))
            }
            val handle = SingleContourPath().apply {
                full.moveTo(71f, 71f)
                full.lineTo(90f, 90f)
            }
            val glint = SingleContourPath().apply {
                full.arcTo(
                    rect = Rect(45f, 45f, 69f, 69f),
                    startAngleDegrees = -150f,
                    sweepAngleDegrees = 70f,
                    forceMoveTo = true
                )
            }
            return IconVectorGeometry(listOf(lens, handle, glint))
        }

        private fun buildSettings(): IconVectorGeometry {
            val gear = SingleContourPath().apply {
                val teeth = 8
                val outerR = 27.5f
                val rootR = 21.5f
                val step = (2.0 * PI / teeth)
                for (i in 0 until teeth) {
                    val base = i * step - PI / 2.0
                    val p0 = base - step * 0.24
                    val p1 = base - step * 0.14
                    val p2 = base + step * 0.14
                    val p3 = base + step * 0.24
                    val x0 = 64f + (rootR * cos(p0)).toFloat()
                    val y0 = 64f + (rootR * sin(p0)).toFloat()
                    val x1 = 64f + (outerR * cos(p1)).toFloat()
                    val y1 = 64f + (outerR * sin(p1)).toFloat()
                    val x2 = 64f + (outerR * cos(p2)).toFloat()
                    val y2 = 64f + (outerR * sin(p2)).toFloat()
                    val x3 = 64f + (rootR * cos(p3)).toFloat()
                    val y3 = 64f + (rootR * sin(p3)).toFloat()
                    if (i == 0) full.moveTo(x0, y0) else full.lineTo(x0, y0)
                    full.lineTo(x1, y1)
                    full.lineTo(x2, y2)
                    full.lineTo(x3, y3)
                }
                full.close()
            }
            val hub = SingleContourPath().apply {
                full.addOval(Rect(54.5f, 54.5f, 73.5f, 73.5f))
            }
            return IconVectorGeometry(listOf(gear, hub))
        }

        private fun buildInfo(): IconVectorGeometry {
            val ring = SingleContourPath().apply {
                full.addOval(Rect(41f, 41f, 87f, 87f))
            }
            val stem = SingleContourPath().apply {
                full.moveTo(64f, 77f)
                full.lineTo(64f, 60f)
            }
            return IconVectorGeometry(listOf(ring, stem))
        }
    }
}

private fun DrawScope.drawReadQuran(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val spineF = FormationMotionMath.strokeLifecycle(t, 0.06f, 0.16f, 0.78f, 0.89f)
    val pagesF = FormationMotionMath.strokeLifecycle(t, 0.09f, 0.24f, 0.77f, 0.89f)
    val l1F = FormationMotionMath.strokeLifecycle(t, 0.16f, 0.25f, 0.76f, 0.86f)
    val l2F = FormationMotionMath.strokeLifecycle(t, 0.19f, 0.28f, 0.76f, 0.86f)
    val ribbonF = FormationMotionMath.strokeLifecycle(t, 0.20f, 0.29f, 0.76f, 0.86f)

    val settleY = -2.2f * FormationMotionMath.twoBeatLift(t)
    withTransform({ translate(top = settleY) }) {
        geo.paths[0].drawPartial(this, spineF, ink, strokeWidth = 5.0f)
        geo.paths[1].drawPartial(this, pagesF, ink, strokeWidth = 5.2f)
        geo.paths[2].drawPartial(this, pagesF, ink, strokeWidth = 5.2f)
        geo.paths[3].drawPartial(this, l1F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
        geo.paths[4].drawPartial(this, l2F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
        geo.paths[5].drawPartial(this, l1F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
        geo.paths[6].drawPartial(this, l2F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
        geo.paths[7].drawPartial(this, ribbonF, accent, strokeWidth = 3.8f)

        // Two crisp rhythmic page-turn leaf sweeps across the spine during active window (0.31..0.71)
        val turnProgress = when {
            t in 0.31f..0.48f -> FormationMotionMath.beatFraction(t, 0.31f, 0.48f)
            t in 0.52f..0.69f -> FormationMotionMath.beatFraction(t, 0.52f, 0.69f)
            else -> -1f
        }
        if (turnProgress in 0f..1f) {
            val edgeAlpha = sin(turnProgress * PI).toFloat().coerceIn(0f, 1f)
            val tipX = 87f - (87f - 41f) * turnProgress
            val archLift = 11f * sin(turnProgress * PI).toFloat()
            val leaf = Path().apply {
                moveTo(64f, 45f)
                quadraticTo((64f + tipX) * 0.5f, 39f - archLift, tipX, 44f - archLift * 0.3f)
                lineTo(tipX, 79f - archLift * 0.2f)
                quadraticTo((64f + tipX) * 0.5f, 75f - archLift * 0.5f, 64f, 82f)
            }
            drawPath(
                path = leaf,
                color = accent.copy(alpha = 0.85f * edgeAlpha),
                style = Stroke(width = 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawListen(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val archF = FormationMotionMath.strokeLifecycle(t, 0.08f, 0.22f, 0.77f, 0.89f)
    val cupF = FormationMotionMath.strokeLifecycle(t, 0.14f, 0.26f, 0.76f, 0.88f)
    val settleY = -2.2f * FormationMotionMath.twoBeatLift(t)

    withTransform({ translate(top = settleY) }) {
        geo.paths[0].drawPartial(this, archF, ink, strokeWidth = 5.4f)
        geo.paths[1].drawPartial(this, cupF, ink, strokeWidth = 4.8f)
        geo.paths[2].drawPartial(this, cupF, ink, strokeWidth = 4.8f)
    }

    // Minimal 4-bar acoustic equalizer matching the HTML's exact crisp bar geometry
    val barCenters = floatArrayOf(53.5f, 60.5f, 67.5f, 74.5f)
    val barMaxHeights = floatArrayOf(13f, 17f, 15f, 11.5f)
    val baseY = 82f
    val barW = 3.8f
    for (i in 0..3) {
        val level = FormationMotionMath.eqBarLevel(t, i)
        if (level > 0.02f) {
            val h = barMaxHeights[i] * level
            drawRoundRect(
                color = accent,
                topLeft = Offset(barCenters[i] - barW / 2f, baseY - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

private fun DrawScope.drawBookmarks(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val ribbonF = FormationMotionMath.strokeLifecycle(t, 0.08f, 0.24f, 0.77f, 0.89f)
    val bandF = FormationMotionMath.strokeLifecycle(t, 0.16f, 0.26f, 0.76f, 0.87f)
    val checkF = FormationMotionMath.strokeLifecycle(t, 0.34f, 0.48f, 0.76f, 0.86f)
    val tuckOffset = 3.0f * FormationMotionMath.twoBeatLift(t)

    withTransform({ translate(top = tuckOffset) }) {
        geo.paths[0].drawPartial(this, ribbonF, ink, strokeWidth = 5.2f)
        geo.paths[1].drawPartial(this, bandF, ink.copy(alpha = 0.72f), strokeWidth = 3.8f)
        geo.paths[2].drawPartial(this, checkF, accent, strokeWidth = 4.8f)
    }
}

private fun DrawScope.drawNotes(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val sheetF = FormationMotionMath.strokeLifecycle(t, 0.07f, 0.22f, 0.77f, 0.89f)
    val foldF = FormationMotionMath.strokeLifecycle(t, 0.14f, 0.24f, 0.76f, 0.87f)
    val l1F = FormationMotionMath.strokeLifecycle(t, 0.15f, 0.24f, 0.76f, 0.86f)
    val l2F = FormationMotionMath.strokeLifecycle(t, 0.18f, 0.27f, 0.76f, 0.86f)
    val penFormF = FormationMotionMath.settleLifecycle(t, 0.19f, 0.29f, 0.76f, 0.86f)

    // Live ink writing stroke controlled by pen nib across active window
    val writeF = when {
        t < 0.32f -> 0f
        t < 0.54f -> FormationMotionMath.drawFraction(t, 0.32f, 0.54f)
        t <= 0.76f -> 1f
        t < 0.85f -> 1f - FormationMotionMath.drawFraction(t, 0.76f, 0.85f)
        else -> 0f
    }

    geo.paths[0].drawPartial(this, sheetF, ink, strokeWidth = 5.0f)
    geo.paths[1].drawPartial(this, foldF, ink, strokeWidth = 4.0f)
    geo.paths[2].drawPartial(this, l1F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
    geo.paths[3].drawPartial(this, l2F, ink.copy(alpha = 0.65f), strokeWidth = 3.8f)
    geo.paths[4].drawPartial(this, writeF, accent, strokeWidth = 4.0f)

    if (penFormF > 0.02f) {
        val nibX = when {
            t < 0.32f -> 48f
            t < 0.54f -> 48f + (71f - 48f) * writeF
            else -> 71f
        }
        val liftY = if (t in 0.55f..0.65f) {
            -4.5f * sin(FormationMotionMath.beatFraction(t, 0.55f, 0.65f) * PI).toFloat()
        } else {
            0f
        }
        val nibY = 72f + liftY
        val barrelLen = 18f * penFormF
        drawLine(
            color = accent.copy(alpha = penFormF.coerceIn(0f, 1f)),
            start = Offset(nibX, nibY),
            end = Offset(nibX + barrelLen, nibY - barrelLen),
            strokeWidth = 5.0f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSearch(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val lensF = FormationMotionMath.strokeLifecycle(t, 0.08f, 0.22f, 0.77f, 0.89f)
    val handleF = FormationMotionMath.strokeLifecycle(t, 0.16f, 0.26f, 0.76f, 0.87f)
    val glintF = FormationMotionMath.strokeLifecycle(t, 0.20f, 0.29f, 0.76f, 0.86f)

    val sweepX = when {
        t in 0.32f..0.46f -> 3.0f * FormationMotionMath.beatFraction(t, 0.32f, 0.46f)
        t in 0.46f..0.60f -> 3.0f - 6.0f * FormationMotionMath.beatFraction(t, 0.46f, 0.60f)
        t in 0.60f..0.72f -> -3.0f * (1f - FormationMotionMath.beatFraction(t, 0.60f, 0.72f))
        else -> 0f
    }

    withTransform({ translate(left = sweepX) }) {
        geo.paths[0].drawPartial(this, lensF, ink, strokeWidth = 5.2f)
        geo.paths[1].drawPartial(this, handleF, ink, strokeWidth = 5.4f)
        geo.paths[2].drawPartial(this, glintF, accent, strokeWidth = 3.8f)

        // Minimal inner focus tick during active inspection window
        val focusAlpha = FormationMotionMath.strokeLifecycle(t, 0.34f, 0.44f, 0.64f, 0.74f)
        if (focusAlpha > 0.02f) {
            val r = 4.2f
            drawLine(
                color = accent.copy(alpha = 0.85f * focusAlpha),
                start = Offset(57f - r, 57f),
                end = Offset(57f + r, 57f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accent.copy(alpha = 0.85f * focusAlpha),
                start = Offset(57f, 57f - r),
                end = Offset(57f, 57f + r),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawSettings(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val gearF = FormationMotionMath.strokeLifecycle(t, 0.08f, 0.25f, 0.77f, 0.89f)
    val hubF = FormationMotionMath.strokeLifecycle(t, 0.16f, 0.26f, 0.76f, 0.87f)
    val pinF = FormationMotionMath.settleLifecycle(t, 0.20f, 0.29f, 0.76f, 0.86f)

    // Two crisp horological indexed detents (0° -> 22.5° -> 45°)
    val angle = when {
        t < 0.33f -> 0f
        t < 0.46f -> 22.5f * FormationMotionMath.settleFraction(t, 0.33f, 0.46f)
        t < 0.54f -> 22.5f
        t < 0.67f -> 22.5f + 22.5f * FormationMotionMath.settleFraction(t, 0.54f, 0.67f)
        t <= 0.76f -> 45f
        t < 0.86f -> 45f * (1f - FormationMotionMath.drawFraction(t, 0.76f, 0.86f))
        else -> 0f
    }

    withTransform({ rotate(degrees = angle, pivot = Offset(64f, 64f)) }) {
        geo.paths[0].drawPartial(this, gearF, ink, strokeWidth = 4.6f)
        geo.paths[1].drawPartial(this, hubF, ink, strokeWidth = 4.2f)
    }
    if (pinF > 0.02f) {
        drawCircle(
            color = accent,
            radius = 3.8f * pinF,
            center = Offset(64f, 64f)
        )
    }
}

private fun DrawScope.drawInfo(
    t: Float,
    ink: Color,
    accent: Color,
    geo: IconVectorGeometry
) {
    val ringF = FormationMotionMath.strokeLifecycle(t, 0.08f, 0.22f, 0.77f, 0.89f)
    val stemF = FormationMotionMath.strokeLifecycle(t, 0.15f, 0.25f, 0.76f, 0.87f)
    val dotF = FormationMotionMath.settleLifecycle(t, 0.19f, 0.28f, 0.76f, 0.86f)
    val liftY = -2.0f * FormationMotionMath.twoBeatLift(t)

    withTransform({ translate(top = liftY) }) {
        geo.paths[0].drawPartial(this, ringF, ink, strokeWidth = 5.0f)
        geo.paths[1].drawPartial(this, stemF, ink, strokeWidth = 5.2f)
        if (dotF > 0.02f) {
            drawCircle(
                color = accent,
                radius = 3.6f * dotF,
                center = Offset(64f, 50f)
            )
        }
        if (t in 0.36f..0.64f) {
            val u = FormationMotionMath.beatFraction(t, 0.36f, 0.64f)
            drawCircle(
                color = accent.copy(alpha = (1f - u) * 0.55f),
                radius = 4f + 11f * u,
                center = Offset(64f, 50f),
                style = Stroke(width = 2.4f)
            )
        }
    }
}
