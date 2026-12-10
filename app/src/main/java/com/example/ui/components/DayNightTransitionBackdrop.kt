package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal object DayNightCycleMath {
    const val CYCLE_DURATION_MS = 48_000L
    const val INITIAL_PHASE_OFFSET_MS = 7_200L // Start in luminous morning transitioning toward noon -> sunset -> night
    const val MAX_AMBIENCE_VOLUME = 0.33f

    fun phaseForElapsedMs(elapsedMs: Long): Float {
        val shifted = elapsedMs + INITIAL_PHASE_OFFSET_MS
        val safeMod = ((shifted % CYCLE_DURATION_MS) + CYCLE_DURATION_MS) % CYCLE_DURATION_MS
        return safeMod.toFloat() / CYCLE_DURATION_MS.toFloat()
    }

    /**
     * Smooth continuous daylight intensity in [0f, 1f]:
     * - 0.00f phase (Sunrise / Dawn) -> 0.50f
     * - 0.25f phase (High Noon)      -> 1.00f
     * - 0.50f phase (Sunset / Dusk)  -> 0.50f
     * - 0.75f phase (Midnight)       -> 0.00f
     */
    fun daylightMix(phase: Float): Float {
        val angle = phase * 2f * PI.toFloat()
        return ((sin(angle) + 1f) * 0.5f).coerceIn(0f, 1f)
    }

    fun birdsVolume(phase: Float, maxVolume: Float = MAX_AMBIENCE_VOLUME): Float =
        (maxVolume * daylightMix(phase)).coerceIn(0f, maxVolume)

    fun cricketsVolume(phase: Float, maxVolume: Float = MAX_AMBIENCE_VOLUME): Float =
        (maxVolume * (1f - daylightMix(phase))).coerceIn(0f, maxVolume)
}

/**
 * Shared monotonic clock state so DayNightTransitionBackdrop, QuranAppTheme, and
 * DayNightAmbienceEffect stay 100% synchronized across screen transitions.
 */
internal object DayNightCycleClock {
    private var anchorUptimeMs: Long? = null

    fun currentPhase(): Float {
        val now = runCatching { SystemClock.uptimeMillis() }.getOrElse { System.currentTimeMillis() }
        val anchor = anchorUptimeMs ?: now.also { anchorUptimeMs = it }
        return DayNightCycleMath.phaseForElapsedMs((now - anchor).coerceAtLeast(0L))
    }

    fun currentDaylightMix(): Float = DayNightCycleMath.daylightMix(currentPhase())
}

@Composable
fun rememberDayNightPhase(enabled: Boolean): Float {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
    var phase by remember { mutableFloatStateOf(DayNightCycleClock.currentPhase()) }

    LaunchedEffect(enabled, isPreview, isRobolectric) {
        if (!enabled || isPreview || isRobolectric) return@LaunchedEffect
        while (isActive) {
            withFrameNanos {
                phase = DayNightCycleClock.currentPhase()
            }
        }
    }
    return phase
}

private data class StarPoint(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val phaseOffset: Float,
    val tint: Color
)

private val STAR_FIELD: List<StarPoint> = List(78) { idx ->
    // Deterministic Halton-like distribution above horizon
    val h1 = ((idx * 73 + 19) % 101) / 101f
    val h2 = ((idx * 47 + 13) % 89) / 89f
    val y = 0.03f + h2 * 0.60f
    val r = when {
        idx % 9 == 0 -> 1.85f
        idx % 3 == 0 -> 1.3f
        else -> 0.85f
    }
    val tint = when {
        idx % 7 == 0 -> Color(0xFFFFE6B8)
        idx % 5 == 0 -> Color(0xFFCDE5FF)
        else -> Color.White
    }
    StarPoint(
        xFrac = h1,
        yFrac = y,
        radiusDp = r,
        speed = 1.6f + (idx % 5) * 0.55f,
        phaseOffset = idx * 0.9f,
        tint = tint
    )
}

@Composable
fun DayNightTransitionBackdrop(
    phase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val daylight = DayNightCycleMath.daylightMix(phase)
        val nightWeight = (1f - daylight).coerceIn(0f, 1f)
        // Twilight bell peaks near sunrise (0.0) & sunset (0.5)
        val twilightGlow = sin(phase * 4f * PI.toFloat()).let { s ->
            val zeroCross = cos(phase * 2f * PI.toFloat())
            (zeroCross * zeroCross).coerceIn(0f, 1f)
        }

        val (zenith, midSky, lowerSky, horizon) = skyStopsForPhase(phase)

        // 1. Continuous atmospheric gradient sky
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to zenith,
                0.38f to midSky,
                0.70f to lowerSky,
                1.00f to horizon
            ),
            size = size
        )

        // 2. Soft diagonal Milky Way nebula veil during night
        val nightStarsAlpha = ((0.56f - daylight) / 0.36f).coerceIn(0f, 1f)
        if (nightStarsAlpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF476EA8).copy(alpha = 0.22f * nightStarsAlpha),
                        Color(0xFF284273).copy(alpha = 0.09f * nightStarsAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.62f, h * 0.24f),
                    radius = max(w, h) * 0.55f
                ),
                center = Offset(w * 0.62f, h * 0.24f),
                radius = max(w, h) * 0.55f
            )

            // Twinkling multi-magnitude starfield
            val timeSec = phase * (DayNightCycleMath.CYCLE_DURATION_MS / 1000f)
            STAR_FIELD.forEach { star ->
                val heightFade = (1f - (star.yFrac / 0.66f)).coerceIn(0.15f, 1f)
                val twinkle = 0.55f + 0.45f * sin(timeSec * star.speed + star.phaseOffset)
                val alpha = nightStarsAlpha * heightFade * twinkle
                if (alpha > 0.03f) {
                    val cx = star.xFrac * w
                    val cy = star.yFrac * h
                    val rad = star.radiusDp.dp.toPx()
                    if (rad > 1.4.dp.toPx()) {
                        drawCircle(
                            color = star.tint.copy(alpha = alpha * 0.25f),
                            radius = rad * 2.5f,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = star.tint.copy(alpha = alpha),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        val horizonY = h * 0.77f

        // 3. Celestial Arc — Sun (phase in 0.0..0.5, plus horizon bleed)
        val sunElevation = sin(phase * 2f * PI.toFloat()) // +1 at 0.25 (noon), 0 at 0 & 0.5
        val sunHorizFrac = 0.14f + ((phase.coerceIn(0f, 0.5f)) / 0.5f) * 0.72f
        val sunX = w * sunHorizFrac
        val sunY = horizonY - sunElevation * (h * 0.54f)
        val sunVisibility = ((sunElevation + 0.18f) / 0.30f).coerceIn(0f, 1f)
        if (sunVisibility > 0.01f && phase <= 0.62f || phase >= 0.88f) {
            val effX = if (phase >= 0.88f) w * 0.14f else sunX
            val effY = if (phase >= 0.88f) horizonY + (1f - phase) * h * 0.4f else sunY
            val discColor = lerp(Color(0xFFFF8E42), Color(0xFFFFFAD1), sunElevation.coerceIn(0f, 1f))
            val haloColor = lerp(Color(0xFFFF6D3B), Color(0xFFFFDF7A), sunElevation.coerceIn(0f, 1f))
            val sunRadius = minOf(w, h) * 0.068f

            // Wide atmospheric corona
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        haloColor.copy(alpha = 0.48f * sunVisibility),
                        haloColor.copy(alpha = 0.16f * sunVisibility),
                        Color.Transparent
                    ),
                    center = Offset(effX, effY),
                    radius = sunRadius * 5.8f
                ),
                center = Offset(effX, effY),
                radius = sunRadius * 5.8f
            )
            // Inner crisp disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFEF4).copy(alpha = sunVisibility),
                        discColor.copy(alpha = sunVisibility)
                    ),
                    center = Offset(effX, effY),
                    radius = sunRadius
                ),
                center = Offset(effX, effY),
                radius = sunRadius
            )
        }

        // 4. Celestial Arc — Crescent Moon (phase in 0.5..1.0)
        val moonElevation = -sunElevation // +1 at 0.75 (midnight)
        val moonNorm = if (phase >= 0.5f) (phase - 0.5f) / 0.5f else 0f
        val moonX = w * (0.16f + moonNorm * 0.68f)
        val moonY = horizonY - moonElevation * (h * 0.54f)
        val moonVisibility = ((moonElevation + 0.14f) / 0.28f).coerceIn(0f, 1f)
        if (moonVisibility > 0.01f && phase >= 0.42f) {
            val moonRadius = minOf(w, h) * 0.056f
            // Cool lunar atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF9AC8FF).copy(alpha = 0.28f * moonVisibility),
                        Color(0xFF5D92DF).copy(alpha = 0.09f * moonVisibility),
                        Color.Transparent
                    ),
                    center = Offset(moonX, moonY),
                    radius = moonRadius * 4.4f
                ),
                center = Offset(moonX, moonY),
                radius = moonRadius * 4.4f
            )
            drawCrescentMoon(
                center = Offset(moonX, moonY),
                radius = moonRadius,
                skyShadowColor = lerp(midSky, zenith, 0.45f),
                alpha = moonVisibility
            )
        }

        // 5. Dawn / Dusk Rayleigh horizon scatter glow
        if (twilightGlow > 0.02f) {
            val scatterCenterX = if (phase < 0.25f || phase > 0.75f) w * 0.18f else w * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFB25E).copy(alpha = 0.42f * twilightGlow),
                        Color(0xFFE86A75).copy(alpha = 0.18f * twilightGlow),
                        Color.Transparent
                    ),
                    center = Offset(scatterCenterX, horizonY),
                    radius = w * 0.75f
                ),
                center = Offset(scatterCenterX, horizonY),
                radius = w * 0.75f
            )
        }

        // 6. Soft drifting volumetric clouds
        val cloudBaseTint = when {
            twilightGlow > 0.35f -> lerp(Color(0xFFFFD5BA), Color(0xFFFFB199), twilightGlow)
            daylight > 0.45f -> Color(0xFFFFFFFF)
            else -> Color(0xFF283A5E)
        }
        val cloudAlpha = (0.16f + daylight * 0.48f).coerceIn(0.14f, 0.64f)
        drawDriftingClouds(phase, cloudBaseTint.copy(alpha = cloudAlpha))

        // 7. Distant soaring bird silhouettes in daylight & golden twilight
        val birdsAlpha = ((daylight - 0.18f) / 0.35f).coerceIn(0f, 0.72f)
        if (birdsAlpha > 0.03f) {
            drawSoaringBirds(
                phase = phase,
                color = lerp(Color(0xFF2E3B4E), Color(0xFF1A283A), daylight).copy(alpha = birdsAlpha)
            )
        }

        // 8. Layered atmospheric ridges + subtle distant masjid dome silhouette at bottom horizon
        val farHillColor = lerp(Color(0xFF0E1A30), Color(0xFF4578A6), daylight)
        val midHillColor = lerp(Color(0xFF091224), Color(0xFF2C567D), daylight)
        val nearHillColor = lerp(Color(0xFF050A14), Color(0xFF1D3B59), daylight)

        drawMountainLayer(
            baseY = h * 0.74f,
            amp = h * 0.045f,
            freq = 1.9f,
            shift = 0.4f,
            color = farHillColor.copy(alpha = 0.65f)
        )
        drawMountainLayer(
            baseY = h * 0.81f,
            amp = h * 0.038f,
            freq = 2.6f,
            shift = 1.7f,
            color = midHillColor.copy(alpha = 0.82f)
        )
        drawMasjidSilhouette(
            horizonY = h * 0.835f,
            color = nearHillColor.copy(alpha = 0.92f)
        )
        drawMountainLayer(
            baseY = h * 0.86f,
            amp = h * 0.025f,
            freq = 3.2f,
            shift = 2.8f,
            color = nearHillColor
        )

        // Gentle atmospheric mist along the lower horizon
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.70f to horizon.copy(alpha = 0.10f),
                1.0f to nearHillColor.copy(alpha = 0.45f * (0.4f + nightWeight * 0.6f))
            ),
            topLeft = Offset(0f, h * 0.68f),
            size = Size(w, h * 0.32f)
        )
    }
}

private data class SkyStops(
    val zenith: Color,
    val mid: Color,
    val lower: Color,
    val horizon: Color
)

private fun skyStopsForPhase(phase: Float): SkyStops {
    val sunrise = SkyStops(
        zenith = Color(0xFF1E3769),
        mid = Color(0xFF7D5C8A),
        lower = Color(0xFFE68C6B),
        horizon = Color(0xFFFFD18A)
    )
    val noon = SkyStops(
        zenith = Color(0xFF1C6CC2),
        mid = Color(0xFF4BA2E8),
        lower = Color(0xFF8CCDF6),
        horizon = Color(0xFFCDEBFB)
    )
    val sunset = SkyStops(
        zenith = Color(0xFF1A2250),
        mid = Color(0xFF6B3D70),
        lower = Color(0xFFD86655),
        horizon = Color(0xFFFFAE5A)
    )
    val midnight = SkyStops(
        zenith = Color(0xFF040814),
        mid = Color(0xFF0B162F),
        lower = Color(0xFF122347),
        horizon = Color(0xFF19305C)
    )

    fun blend(a: SkyStops, b: SkyStops, t: Float): SkyStops = SkyStops(
        zenith = lerp(a.zenith, b.zenith, t),
        mid = lerp(a.mid, b.mid, t),
        lower = lerp(a.lower, b.lower, t),
        horizon = lerp(a.horizon, b.horizon, t)
    )

    val p = ((phase % 1f) + 1f) % 1f
    return when {
        p < 0.25f -> blend(sunrise, noon, p / 0.25f)
        p < 0.50f -> blend(noon, sunset, (p - 0.25f) / 0.25f)
        p < 0.75f -> blend(sunset, midnight, (p - 0.50f) / 0.25f)
        else -> blend(midnight, sunrise, (p - 0.75f) / 0.25f)
    }
}

private fun DrawScope.drawCrescentMoon(
    center: Offset,
    radius: Float,
    skyShadowColor: Color,
    alpha: Float
) {
    // Soft moon body + smooth sky-colored inner crescent cutout
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF8DF).copy(alpha = alpha),
                Color(0xFFE4ECF9).copy(alpha = alpha * 0.96f)
            ),
            center = Offset(center.x - radius * 0.18f, center.y),
            radius = radius
        ),
        center = center,
        radius = radius
    )
    drawCircle(
        color = skyShadowColor.copy(alpha = alpha),
        center = Offset(center.x + radius * 0.36f, center.y - radius * 0.14f),
        radius = radius * 0.86f
    )
}

private fun DrawScope.drawDriftingClouds(phase: Float, tint: Color) {
    val w = size.width
    val h = size.height

    data class CloudSpec(val baseX: Float, val yFrac: Float, val scale: Float, val speed: Float)

    val specs = listOf(
        CloudSpec(0.10f, 0.23f, 1.05f, 0.28f),
        CloudSpec(0.55f, 0.17f, 0.85f, 0.22f),
        CloudSpec(0.82f, 0.33f, 1.20f, 0.34f),
        CloudSpec(0.32f, 0.42f, 0.92f, 0.19f)
    )

    specs.forEach { c ->
        val rawX = (c.baseX + phase * c.speed) % 1.30f - 0.15f
        val cx = rawX * w
        val cy = c.yFrac * h
        val baseR = minOf(w, h) * 0.055f * c.scale

        drawCircle(color = tint.copy(alpha = tint.alpha * 0.92f), radius = baseR * 0.72f, center = Offset(cx - baseR * 0.95f, cy + baseR * 0.14f))
        drawCircle(color = tint, radius = baseR, center = Offset(cx, cy))
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.95f), radius = baseR * 0.82f, center = Offset(cx + baseR * 0.88f, cy + baseR * 0.10f))
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.86f), radius = baseR * 0.58f, center = Offset(cx + baseR * 1.55f, cy + baseR * 0.24f))
    }
}

private fun DrawScope.drawSoaringBirds(phase: Float, color: Color) {
    val w = size.width
    val h = size.height
    val wingStroke = 1.6.dp.toPx()

    val flock = listOf(
        Triple(0.18f, 0.29f, 1.00f),
        Triple(0.24f, 0.26f, 0.78f),
        Triple(0.29f, 0.31f, 0.68f),
        Triple(0.62f, 0.22f, 0.82f)
    )

    flock.forEachIndexed { idx, (bx, by, sc) ->
        val xFrac = (bx + phase * (0.45f + idx * 0.04f)) % 1.16f - 0.08f
        val bxPx = xFrac * w
        val byPx = (by + sin(phase * 10f + idx) * 0.012f) * h
        val span = 12.dp.toPx() * sc
        val flap = sin(phase * 38f + idx * 1.4f) * (4.5.dp.toPx() * sc)

        val p = Path().apply {
            moveTo(bxPx - span, byPx - flap)
            quadraticTo(bxPx - span * 0.45f, byPx - absFlapOffset(flap, span), bxPx, byPx)
            quadraticTo(bxPx + span * 0.45f, byPx - absFlapOffset(flap, span), bxPx + span, byPx - flap)
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = wingStroke, cap = StrokeCap.Round)
        )
    }
}

private fun absFlapOffset(flap: Float, span: Float): Float =
    (span * 0.28f) + (flap * 0.35f)

private fun DrawScope.drawMountainLayer(
    baseY: Float,
    amp: Float,
    freq: Float,
    shift: Float,
    color: Color
) {
    val w = size.width
    val h = size.height
    val steps = 28
    val path = Path().apply {
        moveTo(0f, h)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val ridge = sin(t * freq * PI.toFloat() + shift) * amp +
                cos(t * freq * 1.7f * PI.toFloat() - shift) * (amp * 0.42f)
            lineTo(x, baseY + ridge)
        }
        lineTo(w, h)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawMasjidSilhouette(horizonY: Float, color: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.74f
    val domeRadius = minOf(w, h) * 0.036f
    val baseTop = horizonY - domeRadius * 0.6f

    // Distant compact mosque dome & slender minaret silhouette on right ridge
    val path = Path().apply {
        // Base structure
        moveTo(cx - domeRadius * 1.6f, h)
        lineTo(cx - domeRadius * 1.6f, baseTop)
        lineTo(cx - domeRadius, baseTop)
        // Central onion-curve dome
        cubicTo(
            cx - domeRadius, baseTop - domeRadius * 1.25f,
            cx + domeRadius, baseTop - domeRadius * 1.25f,
            cx + domeRadius, baseTop
        )
        lineTo(cx + domeRadius * 1.6f, baseTop)
        lineTo(cx + domeRadius * 1.6f, h)
        close()
    }
    drawPath(path = path, color = color)

    // Slender minaret beside the dome
    val mx = cx + domeRadius * 2.15f
    val mw = domeRadius * 0.32f
    val mTop = baseTop - domeRadius * 1.9f
    val minaret = Path().apply {
        moveTo(mx - mw, h)
        lineTo(mx - mw * 0.85f, mTop)
        lineTo(mx, mTop - domeRadius * 0.45f)
        lineTo(mx + mw * 0.85f, mTop)
        lineTo(mx + mw, h)
        close()
    }
    drawPath(path = minaret, color = color)
}
