package com.example.ui.components

import android.content.Context
import android.graphics.RuntimeShader
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

internal object DayNightCycleMath {
    const val CYCLE_DURATION_MS = 96_000L
    const val INITIAL_PHASE_OFFSET_MS = 14_400L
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

    /**
     * Smoothstep-eased daylight intensity for silky UI/theme transitions across dawn and dusk.
     */
    fun smoothDaylightMix(phase: Float): Float {
        val d = daylightMix(phase)
        return (d * d * (3f - 2f * d)).coerceIn(0f, 1f)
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
        val elapsed = elapsedMs()
        return DayNightCycleMath.phaseForElapsedMs(elapsed)
    }

    fun elapsedSeconds(): Float = elapsedMs() * 0.001f

    private fun elapsedMs(): Long {
        val now = runCatching { SystemClock.uptimeMillis() }.getOrElse { System.currentTimeMillis() }
        val anchor = anchorUptimeMs ?: now.also { anchorUptimeMs = it }
        return (now - anchor).coerceAtLeast(0L)
    }

    fun currentDaylightMix(): Float = DayNightCycleMath.daylightMix(currentPhase())
}

/**
 * Pure atmospheric optical scattering physics helpers (Rayleigh airmass extinction &
 * Henyey-Greenstein Mie forward scattering phase), mirrored by the AGSL/GLSL shaders.
 */
internal object DayNightAtmosphericPhysics {
    // Rayleigh optical depth at sea level zenith for RGB (~650nm, 550nm, 450nm)
    private const val BETA_R = 0.145f
    private const val BETA_G = 0.340f
    private const val BETA_B = 0.780f

    fun sunElevation(phase: Float): Float = sin(phase * 2f * PI.toFloat())

    /**
     * Rozenberg atmospheric optical airmass for zenith cosine mu in [0..1]
     * (1.0 at zenith, ~15.5 at 3 deg elevation, ~38 at geometric horizon).
     */
    fun opticalAirmass(cosZenith: Float): Float {
        val mu = cosZenith.coerceIn(0.0f, 1f)
        return (1f / (mu + 0.025f * exp(-11f * mu))).coerceIn(1f, 38f)
    }

    /**
     * Solar spectral transmittance (R, G, B) through atmospheric airmass at solar elevation [sunElev].
     */
    fun solarTransmittanceRgb(sunElev: Float): Triple<Float, Float, Float> {
        val m = opticalAirmass(sunElev.coerceAtLeast(0.02f))
        return Triple(
            exp(-BETA_R * m).coerceIn(0f, 1f),
            exp(-BETA_G * m).coerceIn(0f, 1f),
            exp(-BETA_B * m).coerceIn(0f, 1f)
        )
    }

    /**
     * Henyey-Greenstein Mie forward-scattering phase function for aerosol/haze aureole.
     */
    fun henyeyGreenstein(cosTheta: Float, g: Float): Float {
        val g2 = g * g
        val denom = (1f + g2 - 2f * g * cosTheta.coerceIn(-1f, 1f)).coerceAtLeast(1e-4f)
        return ((1f - g2) / (4f * PI.toFloat() * denom.pow(1.5f))).coerceAtLeast(0f)
    }
}

@Composable
fun rememberDayNightPhase(enabled: Boolean): Float {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var phase by remember { mutableFloatStateOf(DayNightCycleClock.currentPhase()) }

    LaunchedEffect(enabled, isPreview, isRobolectric, lifecycleOwner) {
        if (!enabled || isPreview || isRobolectric) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                withFrameNanos {
                    phase = DayNightCycleClock.currentPhase()
                }
            }
        }
    }
    return phase
}

/**
 * Physically based atmospheric Day & Night sky backdrop:
 * - API 33+: native Skia AGSL [RuntimeShader] computing real-time Rayleigh & Mie scattering,
 *   domain-warped fBm volumetric lit clouds, limb-darkened photosphere sun, 3D crescent moon with
 *   earthshine, twinkling stars with horizon airmass extinction, and aerial-perspective ridges + masjid.
 * - API 26–32: hardware-accelerated OpenGL ES 3.0 (#version 300 es) fragment shader running the exact
 *   same physical atmosphere model.
 * - Preview / Robolectric: crisp static Canvas atmospheric gradient fallback.
 */
@Composable
fun DayNightTransitionBackdrop(
    phase: Float,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    if (isPreview || isRobolectric) {
        DayNightStaticFallback(phase = phase, modifier = modifier)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AgslDayNightTransitionBackdrop(phase = phase, modifier = modifier)
    } else {
        GlesDayNightTransitionBackdrop(modifier = modifier)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslDayNightTransitionBackdrop(
    phase: Float,
    modifier: Modifier = Modifier
) {
    val shaderState = remember { AgslAtmosphereShaderState() }
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val timeSec = DayNightCycleClock.elapsedSeconds()
        drawRect(
            brush = shaderState.brushFor(w, h, phase, timeSec),
            size = size
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslAtmosphereShaderState {
    private val runtimeShader = RuntimeShader(AGSL_ATMOSPHERE_SHADER)
    private val brush = ShaderBrush(runtimeShader)

    fun brushFor(width: Float, height: Float, phase: Float, timeSec: Float): Brush {
        runtimeShader.setFloatUniform("u_res", width, height)
        runtimeShader.setFloatUniform("u_phase", phase)
        runtimeShader.setFloatUniform("u_time", timeSec)
        return brush
    }

    companion object {
        private const val AGSL_ATMOSPHERE_SHADER = """
uniform float2 u_res;
uniform float u_phase;
uniform float u_time;

float hash21(float2 p) {
    float3 p3 = fract(float3(p.x, p.y, p.x) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm4(float2 p) {
    float v = 0.0;
    float amp = 0.5;
    float2 q = p;
    for (int i = 0; i < 4; i++) {
        v += amp * valueNoise(q);
        q = float2(q.x * 1.68 - q.y * 1.12, q.x * 1.12 + q.y * 1.68) + float2(13.7, 29.3);
        amp *= 0.5;
    }
    return v;
}

float hgPhase(float mu, float g) {
    float g2 = g * g;
    float d = max(0.0005, 1.0 + g2 - 2.0 * g * mu);
    return (1.0 - g2) / (12.56637 * d * sqrt(d));
}

float opticalAirmass(float mu) {
    float c = clamp(mu, 0.0, 1.0);
    return clamp(1.0 / (c + 0.025 * exp(-11.0 * c)), 1.0, 38.0);
}

float3 acesToneMap(float3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

float ridgeHeight(float x, float freq, float shift, float amp) {
    float s1 = sin(x * freq + shift) * 0.58;
    float s2 = sin(x * freq * 2.13 - shift * 1.4) * 0.28;
    float s3 = (valueNoise(float2(x * freq * 3.1 + shift, shift * 2.0)) - 0.5) * 0.36;
    return (s1 + s2 + s3) * amp;
}

float cloudDensity(float2 p, float t) {
    float2 warp = float2(
        fbm4(p * 0.45 + float2(t * 0.009, -t * 0.004)),
        fbm4(p * 0.45 + float2(5.2 - t * 0.006, t * 0.006))
    );
    float base = fbm4(p + warp * 1.35 + float2(t * 0.014, 0.0));
    float detail = fbm4(p * 2.4 - float2(t * 0.022, 3.1));
    float d = smoothstep(0.46, 0.84, base) * (0.72 + 0.38 * detail);
    return clamp(d - 0.10 * (1.0 - detail), 0.0, 1.0);
}

float starField(float3 dir, float timeSec, float cosZenith) {
    float2 sphereUv = float2(atan(dir.x, dir.z) * 3.1 + timeSec * 0.006, asin(clamp(dir.y, -0.99, 0.99)) * 4.4);
    float brightness = 0.0;
    for (int layer = 0; layer < 2; layer++) {
        float scale = (layer == 0) ? 26.0 : 48.0;
        float2 st = sphereUv * scale;
        float2 cell = floor(st);
        float2 f = fract(st) - 0.5;
        float h = hash21(cell + float2(float(layer) * 71.0, 19.0));
        if (h > 0.968) {
            float2 jitter = float2(hash21(cell * 1.7 + 3.1), hash21(cell * 2.3 + 9.7)) - 0.5;
            float dist = length(f - jitter * 0.65);
            float mag = pow((h - 0.968) / 0.032, 1.6);
            float tw = 0.65 + 0.35 * sin(timeSec * (1.6 + h * 4.0) + h * 62.0);
            float airExt = clamp((cosZenith - 0.02) * 3.2, 0.0, 1.0);
            float core = 1.0 - smoothstep(0.01, 0.24, dist);
            brightness += core * mag * tw * airExt * ((layer == 0) ? 1.15 : 0.72);
        }
    }
    return brightness;
}

half4 main(float2 fragCoord) {
    float aspect = u_res.x / max(1.0, u_res.y);
    // Top-left (0,0) -> bottom-up UV where uv.y = 0 is bottom, 1 is zenith
    float2 uv = float2(fragCoord.x / max(1.0, u_res.x), 1.0 - fragCoord.y / max(1.0, u_res.y));

    float horizonFrac = 0.225;
    float3 viewDir = normalize(float3((uv.x - 0.5) * aspect * 1.18, max(0.01, uv.y - horizonFrac + 0.045) * 1.25, 1.0));
    float viewMu = clamp(viewDir.y, 0.015, 1.0);
    float viewMass = opticalAirmass(viewMu);

    // Sun & Moon celestial vectors from cycle phase (0 sunrise, 0.25 noon, 0.5 sunset, 0.75 midnight)
    float angle = u_phase * 6.2831853;
    float sunElev = sin(angle);
    float sunAzX = -cos(angle) * 0.78;
    float3 sunDir = normalize(float3(sunAzX, sunElev * 0.74, 1.0));
    float3 moonDir = normalize(float3(-sunAzX * 0.88, -sunElev * 0.72, 1.0));

    float dayWeight = smoothstep(-0.22, 0.38, sunElev);
    float twilightWeight = smoothstep(-0.42, -0.02, sunElev) * (1.0 - smoothstep(0.04, 0.42, sunElev));
    float nightWeight = 1.0 - smoothstep(-0.30, 0.22, sunElev);

    // Physical Rayleigh & Mie optical depths
    float3 betaR = float3(0.145, 0.34, 0.78);
    float3 betaM = float3(0.055, 0.062, 0.078);

    float sunMu = clamp(sunElev, 0.015, 1.0);
    float sunMass = opticalAirmass(sunMu);
    float3 sunTrans = exp(-betaR * sunMass * 0.92 - betaM * sunMass * 0.55);

    float cosViewSun = dot(viewDir, sunDir);
    float rayleighPhase = 0.75 * (1.0 + cosViewSun * cosViewSun);
    float mieAureole = hgPhase(cosViewSun, 0.76);
    float mieWide = hgPhase(cosViewSun, 0.42);

    float3 scatterCoeff = betaR * (1.0 + 0.35 * twilightWeight);
    float3 pathTrans = exp(-scatterCoeff * viewMass * 0.42);
    float3 inScatter = (float3(0.14, 0.38, 0.95) * rayleighPhase * 0.85 + float3(0.45, 0.38, 0.32) * mieWide * 0.65)
        * (1.0 - pathTrans) * (0.28 + 1.35 * sunTrans);

    // Twilight belt scattering from ozone Chappuis absorption + low-angle sun red/amber scatter
    float lowHorizon = exp(-max(0.0, viewMu - 0.01) * 7.5);
    float3 twilightBelt = mix(float3(0.95, 0.44, 0.22), float3(0.68, 0.28, 0.52), smoothstep(0.0, 0.55, viewMu))
        * twilightWeight * lowHorizon * (0.55 + 0.85 * max(0.0, cosViewSun));

    // Nocturnal atmospheric airglow + galactic sky depth
    float3 nightSkyZenith = float3(0.010, 0.022, 0.058);
    float3 nightSkyHoriz = float3(0.032, 0.062, 0.130);
    float3 nightSky = mix(nightSkyHoriz, nightSkyZenith, smoothstep(0.02, 0.72, viewMu));

    float3 skyRadiance = nightSky * (0.35 + 0.65 * nightWeight) + inScatter * dayWeight + twilightBelt;

    // Night galactic starlight band & twinkling starfield (attenuated near horizon & in daylight)
    float skyClarity = nightWeight * smoothstep(0.02, 0.20, viewMu);
    if (skyClarity > 0.005) {
        float galDot = dot(viewDir, normalize(float3(0.54, 0.66, 0.52)));
        float galPlane = exp(-(galDot * galDot * 9.61));
        float galDust = fbm4(viewDir.xy * 6.5 + float2(1.4, 2.7));
        skyRadiance += float3(0.042, 0.068, 0.135) * galPlane * smoothstep(0.32, 0.82, galDust) * skyClarity * 0.85;

        float stars = starField(viewDir, u_time, viewMu);
        float3 starTint = mix(float3(0.84, 0.92, 1.0), float3(1.0, 0.91, 0.78), hash21(floor(viewDir.xy * 60.0)));
        skyRadiance += starTint * stars * skyClarity * 1.45;
    }

    // Photosphere Sun Disc with Eddington limb darkening & solar Mie corona
    float sunVis = smoothstep(-0.10, 0.12, sunElev);
    if (sunVis > 0.005) {
        skyRadiance += sunTrans * (mieAureole * 0.48 + pow(max(0.0, cosViewSun), 24.0) * 0.55) * sunVis;
        float sunAngularRad = 0.034;
        float cosSunEdge = cos(sunAngularRad);
        if (cosViewSun > cosSunEdge) {
            float muDisc = clamp((cosViewSun - cosSunEdge) / (1.0 - cosSunEdge), 0.0, 1.0);
            float limb = pow(muDisc, 0.38);
            float3 solarCore = mix(float3(1.0, 0.52, 0.18), float3(1.8, 1.72, 1.52), sunTrans);
            skyRadiance += solarCore * limb * sunVis * 2.2;
        }
    }

    // 3D Crescent Moon with physical solar illumination + subtle Earthshine
    float moonElev = -sunElev;
    float moonVis = smoothstep(-0.10, 0.15, moonElev);
    if (moonVis > 0.005) {
        float cosViewMoon = dot(viewDir, moonDir);
        float moonHalo = hgPhase(cosViewMoon, 0.68) * 0.14 + pow(max(0.0, cosViewMoon), 38.0) * 0.22;
        skyRadiance += float3(0.48, 0.66, 0.98) * moonHalo * moonVis * (0.35 + 0.65 * nightWeight);

        float moonR = 0.030;
        float sinTheta = length(viewDir - moonDir * cosViewMoon);
        if (cosViewMoon > 0.0 && sinTheta < moonR) {
            float2 dPos = float2(
                dot(viewDir - moonDir * cosViewMoon, float3(1.0, 0.0, 0.0)),
                dot(viewDir - moonDir * cosViewMoon, float3(0.0, 1.0, 0.0))
            ) / moonR;
            float r2 = dot(dPos, dPos);
            if (r2 < 1.0) {
                float nz = sqrt(max(0.0, 1.0 - r2));
                float3 moonNormal = normalize(float3(dPos.x, dPos.y, nz));
                float3 cresSun = normalize(float3(-0.76, 0.36, 0.38));
                float nDotL = clamp(dot(moonNormal, cresSun), 0.0, 1.0);
                float terminator = smoothstep(0.02, 0.24, nDotL);
                float albedo = 0.82 + 0.18 * valueNoise(dPos * 4.5 + 2.1);
                float3 litMoon = float3(1.12, 1.09, 1.02) * albedo * (0.18 + 0.82 * sqrt(nDotL));
                float3 earthshine = float3(0.055, 0.075, 0.125) * albedo;
                float edgeSoft = 1.0 - smoothstep(0.93, 1.0, sqrt(r2));
                float3 moonSurf = mix(earthshine, litMoon, terminator);
                skyRadiance = mix(skyRadiance, skyRadiance * (1.0 - 0.82 * edgeSoft) + moonSurf * edgeSoft, moonVis);
            }
        }
    }

    // Volumetric horizon-foreshortened 4-octave fBm clouds with solar transmittance + Beer-Lambert shading
    if (uv.y > horizonFrac - 0.02) {
        float planeAlt = max(0.065, uv.y - horizonFrac + 0.065);
        float2 cloudUv = float2((uv.x - 0.5) * aspect / planeAlt * 0.58, 0.42 / planeAlt);
        float dens = cloudDensity(cloudUv, u_time);
        if (dens > 0.005) {
            float2 toSunStep = normalize(sunDir.xy + float2(0.001, 0.12)) * 0.16;
            float shadowDens = cloudDensity(cloudUv + toSunStep, u_time);
            float directTrans = exp(-shadowDens * 1.9);
            float silverLining = hgPhase(cosViewSun, 0.70) * 0.55 * sunVis;

            float3 cloudSunColor = (sunTrans * float3(1.15, 0.96, 0.84) * (0.45 + 0.75 * directTrans) + silverLining * sunTrans) * dayWeight;
            float3 cloudSkyAmbient = mix(float3(0.04, 0.07, 0.14), float3(0.36, 0.48, 0.68), dayWeight)
                + twilightWeight * float3(0.55, 0.28, 0.22) * (0.5 + 0.5 * directTrans);
            float3 cloudMoonLit = float3(0.11, 0.16, 0.26) * moonVis * (0.5 + 0.5 * directTrans);
            float3 cloudColor = cloudSunColor + cloudSkyAmbient * (0.52 + 0.48 * directTrans) + cloudMoonLit;

            float distFade = smoothstep(0.065, 0.20, planeAlt) * (1.0 - smoothstep(0.58, 0.98, uv.y));
            float alpha = clamp(dens * 0.78 * distFade, 0.0, 0.88);
            skyRadiance = mix(skyRadiance, cloudColor, alpha);
        }
    }

    // Horizon aerial perspective fog color for distant ridges
    float3 horizonFog = skyRadiance * 0.82 + twilightWeight * float3(0.18, 0.09, 0.08);
    horizonFog = clamp(horizonFog, 0.0, 1.0);

    // 3 Layered atmospheric mountain ridges with physical aerial perspective extinction
    float farY = 0.26 + ridgeHeight(uv.x * aspect, 2.2, 0.4, 0.045);
    float midY = 0.19 + ridgeHeight(uv.x * aspect, 3.1, 1.9, 0.036);
    float nearY = 0.135 + ridgeHeight(uv.x * aspect, 4.0, 3.2, 0.024);

    float3 farRidgeCol = mix(horizonFog * float3(0.55, 0.62, 0.75), float3(0.04, 0.07, 0.14), nightWeight * 0.7);
    float3 midRidgeCol = mix(float3(0.12, 0.22, 0.34), float3(0.025, 0.045, 0.09), nightWeight);
    float3 nearRidgeCol = mix(float3(0.06, 0.12, 0.20), float3(0.012, 0.024, 0.05), nightWeight);

    float aa = 1.5 / max(1.0, u_res.y);
    float maskFar = 1.0 - smoothstep(farY - aa, farY + aa, uv.y);
    float maskMid = 1.0 - smoothstep(midY - aa, midY + aa, uv.y);
    float maskNear = 1.0 - smoothstep(nearY - aa, nearY + aa, uv.y);

    skyRadiance = mix(skyRadiance, farRidgeCol, maskFar * 0.78);
    skyRadiance = mix(skyRadiance, midRidgeCol, maskMid * 0.90);

    // Distant Masjid Dome & Slender Minaret silhouette nestled cleanly on right mid-ridge
    float mx = (uv.x - 0.74) * aspect;
    float domeW = 0.040;
    float baseH = 0.156;
    if (abs(mx) < domeW * 1.45) {
        float dRatio = clamp(abs(mx) / domeW, 0.0, 1.0);
        float domeProfile = baseH + sqrt(max(0.0, 1.0 - dRatio * dRatio)) * 0.044;
        float wallProfile = (abs(mx) < domeW * 1.38) ? baseH : 0.0;
        float domeTop = max(domeProfile, wallProfile);
        float domeMask = 1.0 - smoothstep(domeTop - aa, domeTop + aa, uv.y);
        skyRadiance = mix(skyRadiance, nearRidgeCol, domeMask * 0.94);
    }
    float minX = mx - domeW * 1.85;
    if (abs(minX) < 0.013) {
        float minTop = baseH + 0.066 - abs(minX) * 2.4;
        float minMask = 1.0 - smoothstep(minTop - aa, minTop + aa, uv.y);
        skyRadiance = mix(skyRadiance, nearRidgeCol, minMask * 0.94);
    }

    skyRadiance = mix(skyRadiance, nearRidgeCol, maskNear);

    float3 outRgb = acesToneMap(skyRadiance);
    return half4(half3(outRgb), 1.0);
}
"""
    }
}

@Composable
private fun GlesDayNightTransitionBackdrop(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }

    AndroidView(
        factory = { ctx: Context ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 0, 0)
                setRenderer(GlesAtmosphereRenderer())
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                preserveEGLContextOnPause = true
                glViewHolder[0] = this
            }
        },
        onRelease = { view ->
            runCatching { view.onPause() }
            if (glViewHolder[0] === view) {
                glViewHolder[0] = null
            }
        },
        modifier = modifier
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { glViewHolder[0]?.onResume() }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> runCatching { glViewHolder[0]?.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { glViewHolder[0]?.onPause() }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { glViewHolder[0]?.onPause() }
            glViewHolder[0] = null
        }
    }
}

private class GlesAtmosphereRenderer : GLSurfaceView.Renderer {
    private var programId = 0
    private var vboId = 0
    private var aPosLoc = 0
    private var uResLoc = 0
    private var uPhaseLoc = 0
    private var uTimeLoc = 0
    private var surfaceWidth = 1f
    private var surfaceHeight = 1f

    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(12 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f, 1f))
            position(0)
        }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.02f, 0.04f, 0.10f, 1f)
        val vsId = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fsId = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES30.glCreateProgram().also { prog ->
            GLES30.glAttachShader(prog, vsId)
            GLES30.glAttachShader(prog, fsId)
            GLES30.glLinkProgram(prog)
            GLES30.glDeleteShader(vsId)
            GLES30.glDeleteShader(fsId)
        }
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            programId = 0
            return
        }
        val buffers = IntArray(1)
        GLES30.glGenBuffers(1, buffers, 0)
        vboId = buffers[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 12 * 4, quadBuffer, GLES30.GL_STATIC_DRAW)

        aPosLoc = GLES30.glGetAttribLocation(programId, "a_pos")
        uResLoc = GLES30.glGetUniformLocation(programId, "u_res")
        uPhaseLoc = GLES30.glGetUniformLocation(programId, "u_phase")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "u_time")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1).toFloat()
        surfaceHeight = height.coerceAtLeast(1).toFloat()
        GLES30.glViewport(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1))
    }

    override fun onDrawFrame(gl: GL10?) {
        if (programId == 0) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            return
        }
        val phase = DayNightCycleClock.currentPhase()
        val timeSec = DayNightCycleClock.elapsedSeconds()

        GLES30.glUseProgram(programId)
        GLES30.glUniform2f(uResLoc, surfaceWidth, surfaceHeight)
        GLES30.glUniform1f(uPhaseLoc, phase)
        GLES30.glUniform1f(uTimeLoc, timeSec)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glEnableVertexAttribArray(aPosLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 2, GLES30.GL_FLOAT, false, 0, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glDisableVertexAttribArray(aPosLoc)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
in vec2 a_pos;
out vec2 v_uv;
void main() {
    v_uv = a_pos * 0.5 + 0.5;
    gl_Position = vec4(a_pos, 0.0, 1.0);
}"""

        private const val FRAGMENT_SHADER = """#version 300 es
precision highp float;
in vec2 v_uv;
out vec4 fragColor;

uniform vec2 u_res;
uniform float u_phase;
uniform float u_time;

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.x, p.y, p.x) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm4(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    vec2 q = p;
    for (int i = 0; i < 4; i++) {
        v += amp * valueNoise(q);
        q = vec2(q.x * 1.68 - q.y * 1.12, q.x * 1.12 + q.y * 1.68) + vec2(13.7, 29.3);
        amp *= 0.5;
    }
    return v;
}

float hgPhase(float mu, float g) {
    float g2 = g * g;
    float d = max(0.0005, 1.0 + g2 - 2.0 * g * mu);
    return (1.0 - g2) / (12.56637 * d * sqrt(d));
}

float opticalAirmass(float mu) {
    float c = clamp(mu, 0.0, 1.0);
    return clamp(1.0 / (c + 0.025 * exp(-11.0 * c)), 1.0, 38.0);
}

vec3 acesToneMap(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

float ridgeHeight(float x, float freq, float shift, float amp) {
    float s1 = sin(x * freq + shift) * 0.58;
    float s2 = sin(x * freq * 2.13 - shift * 1.4) * 0.28;
    float s3 = (valueNoise(vec2(x * freq * 3.1 + shift, shift * 2.0)) - 0.5) * 0.36;
    return (s1 + s2 + s3) * amp;
}

float cloudDensity(vec2 p, float t) {
    vec2 warp = vec2(
        fbm4(p * 0.45 + vec2(t * 0.009, -t * 0.004)),
        fbm4(p * 0.45 + vec2(5.2 - t * 0.006, t * 0.006))
    );
    float base = fbm4(p + warp * 1.35 + vec2(t * 0.014, 0.0));
    float detail = fbm4(p * 2.4 - vec2(t * 0.022, 3.1));
    float d = smoothstep(0.46, 0.84, base) * (0.72 + 0.38 * detail);
    return clamp(d - 0.10 * (1.0 - detail), 0.0, 1.0);
}

float starField(vec3 dir, float timeSec, float cosZenith) {
    vec2 sphereUv = vec2(atan(dir.x, dir.z) * 3.1 + timeSec * 0.006, asin(clamp(dir.y, -0.99, 0.99)) * 4.4);
    float brightness = 0.0;
    for (int layer = 0; layer < 2; layer++) {
        float scale = (layer == 0) ? 26.0 : 48.0;
        vec2 st = sphereUv * scale;
        vec2 cell = floor(st);
        vec2 f = fract(st) - 0.5;
        float h = hash21(cell + vec2(float(layer) * 71.0, 19.0));
        if (h > 0.968) {
            vec2 jitter = vec2(hash21(cell * 1.7 + 3.1), hash21(cell * 2.3 + 9.7)) - 0.5;
            float dist = length(f - jitter * 0.65);
            float mag = pow((h - 0.968) / 0.032, 1.6);
            float tw = 0.65 + 0.35 * sin(timeSec * (1.6 + h * 4.0) + h * 62.0);
            float airExt = clamp((cosZenith - 0.02) * 3.2, 0.0, 1.0);
            float core = 1.0 - smoothstep(0.01, 0.24, dist);
            brightness += core * mag * tw * airExt * ((layer == 0) ? 1.15 : 0.72);
        }
    }
    return brightness;
}

void main() {
    float aspect = u_res.x / max(1.0, u_res.y);
    vec2 uv = v_uv;

    float horizonFrac = 0.225;
    vec3 viewDir = normalize(vec3((uv.x - 0.5) * aspect * 1.18, max(0.01, uv.y - horizonFrac + 0.045) * 1.25, 1.0));
    float viewMu = clamp(viewDir.y, 0.015, 1.0);
    float viewMass = opticalAirmass(viewMu);

    float angle = u_phase * 6.2831853;
    float sunElev = sin(angle);
    float sunAzX = -cos(angle) * 0.78;
    vec3 sunDir = normalize(vec3(sunAzX, sunElev * 0.74, 1.0));
    vec3 moonDir = normalize(vec3(-sunAzX * 0.88, -sunElev * 0.72, 1.0));

    float dayWeight = smoothstep(-0.22, 0.38, sunElev);
    float twilightWeight = smoothstep(-0.42, -0.02, sunElev) * (1.0 - smoothstep(0.04, 0.42, sunElev));
    float nightWeight = 1.0 - smoothstep(-0.30, 0.22, sunElev);

    vec3 betaR = vec3(0.145, 0.34, 0.78);
    vec3 betaM = vec3(0.055, 0.062, 0.078);

    float sunMu = clamp(sunElev, 0.015, 1.0);
    float sunMass = opticalAirmass(sunMu);
    vec3 sunTrans = exp(-betaR * sunMass * 0.92 - betaM * sunMass * 0.55);

    float cosViewSun = dot(viewDir, sunDir);
    float rayleighPhase = 0.75 * (1.0 + cosViewSun * cosViewSun);
    float mieAureole = hgPhase(cosViewSun, 0.76);
    float mieWide = hgPhase(cosViewSun, 0.42);

    vec3 scatterCoeff = betaR * (1.0 + 0.35 * twilightWeight);
    vec3 pathTrans = exp(-scatterCoeff * viewMass * 0.42);
    vec3 inScatter = (vec3(0.14, 0.38, 0.95) * rayleighPhase * 0.85 + vec3(0.45, 0.38, 0.32) * mieWide * 0.65)
        * (1.0 - pathTrans) * (0.28 + 1.35 * sunTrans);

    float lowHorizon = exp(-max(0.0, viewMu - 0.01) * 7.5);
    vec3 twilightBelt = mix(vec3(0.95, 0.44, 0.22), vec3(0.68, 0.28, 0.52), smoothstep(0.0, 0.55, viewMu))
        * twilightWeight * lowHorizon * (0.55 + 0.85 * max(0.0, cosViewSun));

    vec3 nightSkyZenith = vec3(0.010, 0.022, 0.058);
    vec3 nightSkyHoriz = vec3(0.032, 0.062, 0.130);
    vec3 nightSky = mix(nightSkyHoriz, nightSkyZenith, smoothstep(0.02, 0.72, viewMu));

    vec3 skyRadiance = nightSky * (0.35 + 0.65 * nightWeight) + inScatter * dayWeight + twilightBelt;

    float skyClarity = nightWeight * smoothstep(0.02, 0.20, viewMu);
    if (skyClarity > 0.005) {
        float galDot = dot(viewDir, normalize(vec3(0.54, 0.66, 0.52)));
        float galPlane = exp(-(galDot * galDot * 9.61));
        float galDust = fbm4(viewDir.xy * 6.5 + vec2(1.4, 2.7));
        skyRadiance += vec3(0.042, 0.068, 0.135) * galPlane * smoothstep(0.32, 0.82, galDust) * skyClarity * 0.85;

        float stars = starField(viewDir, u_time, viewMu);
        vec3 starTint = mix(vec3(0.84, 0.92, 1.0), vec3(1.0, 0.91, 0.78), hash21(floor(viewDir.xy * 60.0)));
        skyRadiance += starTint * stars * skyClarity * 1.45;
    }

    float sunVis = smoothstep(-0.10, 0.12, sunElev);
    if (sunVis > 0.005) {
        skyRadiance += sunTrans * (mieAureole * 0.48 + pow(max(0.0, cosViewSun), 24.0) * 0.55) * sunVis;
        float sunAngularRad = 0.034;
        float cosSunEdge = cos(sunAngularRad);
        if (cosViewSun > cosSunEdge) {
            float muDisc = clamp((cosViewSun - cosSunEdge) / (1.0 - cosSunEdge), 0.0, 1.0);
            float limb = pow(muDisc, 0.38);
            vec3 solarCore = mix(vec3(1.0, 0.52, 0.18), vec3(1.8, 1.72, 1.52), sunTrans);
            skyRadiance += solarCore * limb * sunVis * 2.2;
        }
    }

    float moonElev = -sunElev;
    float moonVis = smoothstep(-0.10, 0.15, moonElev);
    if (moonVis > 0.005) {
        float cosViewMoon = dot(viewDir, moonDir);
        float moonHalo = hgPhase(cosViewMoon, 0.68) * 0.14 + pow(max(0.0, cosViewMoon), 38.0) * 0.22;
        skyRadiance += vec3(0.48, 0.66, 0.98) * moonHalo * moonVis * (0.35 + 0.65 * nightWeight);

        float moonR = 0.030;
        float sinTheta = length(viewDir - moonDir * cosViewMoon);
        if (cosViewMoon > 0.0 && sinTheta < moonR) {
            vec2 dPos = vec2(
                dot(viewDir - moonDir * cosViewMoon, vec3(1.0, 0.0, 0.0)),
                dot(viewDir - moonDir * cosViewMoon, vec3(0.0, 1.0, 0.0))
            ) / moonR;
            float r2 = dot(dPos, dPos);
            if (r2 < 1.0) {
                float nz = sqrt(max(0.0, 1.0 - r2));
                vec3 moonNormal = normalize(vec3(dPos.x, dPos.y, nz));
                vec3 cresSun = normalize(vec3(-0.76, 0.36, 0.38));
                float nDotL = clamp(dot(moonNormal, cresSun), 0.0, 1.0);
                float terminator = smoothstep(0.02, 0.24, nDotL);
                float albedo = 0.82 + 0.18 * valueNoise(dPos * 4.5 + 2.1);
                vec3 litMoon = vec3(1.12, 1.09, 1.02) * albedo * (0.18 + 0.82 * sqrt(nDotL));
                vec3 earthshine = vec3(0.055, 0.075, 0.125) * albedo;
                float edgeSoft = 1.0 - smoothstep(0.93, 1.0, sqrt(r2));
                vec3 moonSurf = mix(earthshine, litMoon, terminator);
                skyRadiance = mix(skyRadiance, skyRadiance * (1.0 - 0.82 * edgeSoft) + moonSurf * edgeSoft, moonVis);
            }
        }
    }

    if (uv.y > horizonFrac - 0.02) {
        float planeAlt = max(0.065, uv.y - horizonFrac + 0.065);
        vec2 cloudUv = vec2((uv.x - 0.5) * aspect / planeAlt * 0.58, 0.42 / planeAlt);
        float dens = cloudDensity(cloudUv, u_time);
        if (dens > 0.005) {
            vec2 toSunStep = normalize(sunDir.xy + vec2(0.001, 0.12)) * 0.16;
            float shadowDens = cloudDensity(cloudUv + toSunStep, u_time);
            float directTrans = exp(-shadowDens * 1.9);
            float silverLining = hgPhase(cosViewSun, 0.70) * 0.55 * sunVis;

            vec3 cloudSunColor = (sunTrans * vec3(1.15, 0.96, 0.84) * (0.45 + 0.75 * directTrans) + silverLining * sunTrans) * dayWeight;
            vec3 cloudSkyAmbient = mix(vec3(0.04, 0.07, 0.14), vec3(0.36, 0.48, 0.68), dayWeight)
                + twilightWeight * vec3(0.55, 0.28, 0.22) * (0.5 + 0.5 * directTrans);
            vec3 cloudMoonLit = vec3(0.11, 0.16, 0.26) * moonVis * (0.5 + 0.5 * directTrans);
            vec3 cloudColor = cloudSunColor + cloudSkyAmbient * (0.52 + 0.48 * directTrans) + cloudMoonLit;

            float distFade = smoothstep(0.065, 0.20, planeAlt) * (1.0 - smoothstep(0.58, 0.98, uv.y));
            float alpha = clamp(dens * 0.78 * distFade, 0.0, 0.88);
            skyRadiance = mix(skyRadiance, cloudColor, alpha);
        }
    }

    vec3 horizonFog = clamp(skyRadiance * 0.82 + twilightWeight * vec3(0.18, 0.09, 0.08), 0.0, 1.0);
    float farY = 0.26 + ridgeHeight(uv.x * aspect, 2.2, 0.4, 0.045);
    float midY = 0.19 + ridgeHeight(uv.x * aspect, 3.1, 1.9, 0.036);
    float nearY = 0.135 + ridgeHeight(uv.x * aspect, 4.0, 3.2, 0.024);

    vec3 farRidgeCol = mix(horizonFog * vec3(0.55, 0.62, 0.75), vec3(0.04, 0.07, 0.14), nightWeight * 0.7);
    vec3 midRidgeCol = mix(vec3(0.12, 0.22, 0.34), vec3(0.025, 0.045, 0.09), nightWeight);
    vec3 nearRidgeCol = mix(vec3(0.06, 0.12, 0.20), vec3(0.012, 0.024, 0.05), nightWeight);

    float aa = 1.5 / max(1.0, u_res.y);
    float maskFar = 1.0 - smoothstep(farY - aa, farY + aa, uv.y);
    float maskMid = 1.0 - smoothstep(midY - aa, midY + aa, uv.y);
    float maskNear = 1.0 - smoothstep(nearY - aa, nearY + aa, uv.y);

    skyRadiance = mix(skyRadiance, farRidgeCol, maskFar * 0.78);
    skyRadiance = mix(skyRadiance, midRidgeCol, maskMid * 0.90);

    float mx = (uv.x - 0.74) * aspect;
    float domeW = 0.040;
    float baseH = 0.156;
    if (abs(mx) < domeW * 1.45) {
        float dRatio = clamp(abs(mx) / domeW, 0.0, 1.0);
        float domeProfile = baseH + sqrt(max(0.0, 1.0 - dRatio * dRatio)) * 0.044;
        float wallProfile = (abs(mx) < domeW * 1.38) ? baseH : 0.0;
        float domeTop = max(domeProfile, wallProfile);
        float domeMask = 1.0 - smoothstep(domeTop - aa, domeTop + aa, uv.y);
        skyRadiance = mix(skyRadiance, nearRidgeCol, domeMask * 0.94);
    }
    float minX = mx - domeW * 1.85;
    if (abs(minX) < 0.013) {
        float minTop = baseH + 0.066 - abs(minX) * 2.4;
        float minMask = 1.0 - smoothstep(minTop - aa, minTop + aa, uv.y);
        skyRadiance = mix(skyRadiance, nearRidgeCol, minMask * 0.94);
    }

    skyRadiance = mix(skyRadiance, nearRidgeCol, maskNear);
    fragColor = vec4(acesToneMap(skyRadiance), 1.0);
}"""
    }
}

@Composable
private fun DayNightStaticFallback(phase: Float, modifier: Modifier = Modifier) {
    val daylight = DayNightCycleMath.daylightMix(phase)
    val zenith = lerpColor(Color(0xFF040814), Color(0xFF1C6CC2), daylight)
    val mid = lerpColor(Color(0xFF0B162F), Color(0xFF4BA2E8), daylight)
    val horiz = lerpColor(Color(0xFF19305C), Color(0xFFCDEBFB), daylight)
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to zenith,
                0.5f to mid,
                1.0f to horiz
            ),
            size = size
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
