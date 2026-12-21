package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * App-themed 3D claymorphism palette for each tab icon.
 */
data class ClayTabPalette(
    val bodyTop: Color,
    val bodyBottom: Color,
    val shadowStrokeLight: Color,
    val shadowStrokeDark: Color,
    val activeLabelLight: Color,
    val activeLabelDark: Color
)

/**
 * Builds a cohesive clay gradient derived directly from the active app theme colors
 * (Classic, Warm, Dark, Obsidian, Rain Glass, Day-Night, Soft Neumorphic).
 */
fun clayPaletteForRoute(
    route: String,
    primaryColor: Color = Color(0xFF1B7B58),
    goldColor: Color = Color(0xFFD69E2E),
    mutedColor: Color = Color(0xFF7A736B),
    isDark: Boolean = false
): ClayTabPalette {
    val accentBase = when {
        route.contains("hadith", ignoreCase = true) -> lerp(primaryColor, goldColor, 0.56f)
        route.contains("qibla", ignoreCase = true) -> lerp(primaryColor, goldColor, 0.34f)
        route.contains("quran", ignoreCase = true) -> lerp(primaryColor, goldColor, 0.14f)
        route.contains("more", ignoreCase = true) -> lerp(primaryColor, mutedColor, 0.35f)
        else -> primaryColor
    }
    val top = lerp(accentBase, Color.White, if (isDark) 0.40f else 0.34f)
    val bottom = lerp(accentBase, if (isDark) Color(0xFF0A0D12) else Color(0xFF14181E), if (isDark) 0.16f else 0.20f)
    val shadowLight = lerp(mutedColor, Color(0xFF2B241D), 0.30f).copy(alpha = 0.62f)
    val shadowDark = Color(0xFF05080D).copy(alpha = 0.78f)
    return ClayTabPalette(
        bodyTop = top,
        bodyBottom = bottom,
        shadowStrokeLight = shadowLight,
        shadowStrokeDark = shadowDark,
        activeLabelLight = primaryColor,
        activeLabelDark = lerp(primaryColor, Color.White, 0.32f)
    )
}

private val ClayFormEase = CubicBezierEasing(0.34f, 1.32f, 0.64f, 1f)
private val ClayDrawEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/**
 * Builds clean, crash-proof 24×24 outline stroke paths rendered as stacked 3D clay tubes:
 * - Soft grounded shadow
 * - Molded clay underside shadow stroke (+1y)
 * - Main theme-tinted vertical gradient clay stroke
 * - Specular white rim highlight (-0.4x, -0.6y) with sheen sweep
 */
private fun buildClayPathsForRoute(route: String): List<Path> = when {
    route.contains("home", ignoreCase = true) -> listOf(
        // Arched doorway
        Path().apply {
            moveTo(9.2f, 20.6f)
            lineTo(9.2f, 14.2f)
            cubicTo(9.2f, 11.8f, 14.8f, 11.8f, 14.8f, 14.2f)
            lineTo(14.8f, 20.6f)
        },
        // Gable & house walls
        Path().apply {
            moveTo(3.4f, 10.6f)
            lineTo(11.1f, 3.6f)
            cubicTo(11.6f, 3.1f, 12.4f, 3.1f, 12.9f, 3.6f)
            lineTo(20.6f, 10.6f)
            lineTo(20.6f, 19.2f)
            cubicTo(20.6f, 20.1f, 19.9f, 20.6f, 19.0f, 20.6f)
            lineTo(5.0f, 20.6f)
            cubicTo(4.1f, 20.6f, 3.4f, 20.1f, 3.4f, 19.2f)
            close()
        }
    )

    route.contains("quran", ignoreCase = true) -> listOf(
        // Left open Mushaf leaf
        Path().apply {
            moveTo(12f, 6.2f)
            cubicTo(9.8f, 4.7f, 6.5f, 4.4f, 3.2f, 5.2f)
            lineTo(3.2f, 18.6f)
            cubicTo(6.5f, 17.8f, 9.8f, 18.2f, 12f, 19.8f)
        },
        // Right open Mushaf leaf
        Path().apply {
            moveTo(12f, 6.2f)
            cubicTo(14.2f, 4.7f, 17.5f, 4.4f, 20.8f, 5.2f)
            lineTo(20.8f, 18.6f)
            cubicTo(17.5f, 17.8f, 14.2f, 18.2f, 12f, 19.8f)
        },
        // Center binding seam
        Path().apply {
            moveTo(12f, 6.2f)
            lineTo(12f, 19.8f)
        }
    )

    route.contains("hadith", ignoreCase = true) -> listOf(
        // Hardcover Hadith volume outline
        Path().apply {
            moveTo(18.8f, 17.2f)
            lineTo(18.8f, 5.4f)
            cubicTo(18.8f, 4.3f, 18.0f, 3.6f, 17.0f, 3.6f)
            lineTo(7.2f, 3.6f)
            cubicTo(5.9f, 3.6f, 5.0f, 4.5f, 5.0f, 5.8f)
            lineTo(5.0f, 18.4f)
            cubicTo(5.0f, 19.6f, 5.9f, 20.4f, 7.2f, 20.4f)
            lineTo(18.8f, 20.4f)
        },
        // Lower page-edge crease
        Path().apply {
            moveTo(5.2f, 18.0f)
            cubicTo(5.6f, 17.0f, 6.4f, 16.5f, 7.4f, 16.5f)
            lineTo(18.8f, 16.5f)
        },
        // Hanging ribbon bookmark on cover
        Path().apply {
            moveTo(10.0f, 3.6f)
            lineTo(10.0f, 11.2f)
            lineTo(12.2f, 9.4f)
            lineTo(14.4f, 11.2f)
            lineTo(14.4f, 3.6f)
        }
    )

    route.contains("qibla", ignoreCase = true) -> listOf(
        // Outer compass bezel ring
        Path().apply {
            addOval(Rect(3.2f, 3.2f, 20.8f, 20.8f))
        },
        // Diamond compass needle pointing toward Qibla
        Path().apply {
            moveTo(16.2f, 7.8f)
            lineTo(14.1f, 14.1f)
            lineTo(7.8f, 16.2f)
            lineTo(9.9f, 9.9f)
            close()
        }
    )

    else -> listOf(
        // Three sculpted clay dots for More
        Path().apply { addOval(Rect(4.0f, 10.0f, 8.0f, 14.0f)) },
        Path().apply { addOval(Rect(10.0f, 10.0f, 14.0f, 14.0f)) },
        Path().apply { addOval(Rect(16.0f, 10.0f, 20.0f, 14.0f)) }
    )
}

/**
 * Tracks whether the bottom tab bar has rendered once and which tab index (if any)
 * is actively being navigated TO so 3D claymorphism formation plays strictly on that
 * transition tab—never replaying all 5 icons when returning from a sub-screen.
 */
object ClayTabBarSession {
    var hasRenderedOnce: Boolean = false
    var lastSelectedRoute: String? = null
    var pendingAnimateRoute: String? = null

    fun markTabTransition(targetRoute: String) {
        if (targetRoute != lastSelectedRoute) {
            pendingAnimateRoute = targetRoute
        }
    }

    fun consumeAnimationFor(route: String): Boolean {
        if (pendingAnimateRoute == route) {
            pendingAnimateRoute = null
            return true
        }
        return false
    }

    internal fun resetForTests() {
        hasRenderedOnce = false
        lastSelectedRoute = null
        pendingAnimateRoute = null
    }
}

/**
 * App-themed 3D claymorphism tube-stroke icon with progressive stroke draw-on,
 * 3D formIn entrance (depth/rotateX/rotateZ/scale/alpha), and specular sheen sweep.
 * Plays formation strictly when `formationKey > 0` (active tab transition) or when
 * explicitly requested—staying instantly settled when returning from sub-screens.
 */
@Composable
fun BottomTab3DIcon(
    route: String,
    selected: Boolean,
    pressed: Boolean,
    primaryColor: Color,
    goldColor: Color,
    mutedColor: Color,
    isDark: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 29.dp,
    formationKey: Int = 0
) {
    val palette = remember(route, primaryColor, goldColor, mutedColor, isDark) {
        clayPaletteForRoute(
            route = route,
            primaryColor = primaryColor,
            goldColor = goldColor,
            mutedColor = mutedColor,
            isDark = isDark
        )
    }
    val paths = remember(route) { buildClayPathsForRoute(route) }
    val measures = remember(paths) {
        paths.map { path -> PathMeasure().apply { setPath(path, false) } }
    }
    val segmentPaths = remember(paths) { List(paths.size) { Path() } }
    // Start settled (1f, flat, visible) so returning from child screens never flashes/re-animates all 5 tabs.
    val strokeProgress = remember(paths) { List(paths.size) { Animatable(1f) } }
    val sheenAlpha = remember { Animatable(0.7f) }

    val rotX = remember { Animatable(0f) }
    val rotZ = remember { Animatable(0f) }
    val formScale = remember { Animatable(1f) }
    val formAlpha = remember { Animatable(1f) }

    val selectedWeight by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.88f,
        animationSpec = tween(durationMillis = 280),
        label = "clay_selected_weight"
    )

    // Only animate when formationKey > 0 (triggered strictly for the destination tab of a real transition).
    LaunchedEffect(formationKey) {
        if (formationKey <= 0) {
            strokeProgress.forEach { it.snapTo(1f) }
            formAlpha.snapTo(1f)
            formScale.snapTo(1f)
            rotX.snapTo(0f)
            rotZ.snapTo(0f)
            sheenAlpha.snapTo(0.7f)
            return@LaunchedEffect
        }
        val startDelay = 40L
        strokeProgress.forEach { it.snapTo(0f) }
        formAlpha.snapTo(0f)
        formScale.snapTo(0.72f)
        rotX.snapTo(34f)
        rotZ.snapTo(-8f)
        sheenAlpha.snapTo(0.7f)

        delay(startDelay)

        strokeProgress.forEachIndexed { idx, anim ->
            launch {
                if (idx > 0) delay(idx * 160L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = ClayDrawEase)
                )
            }
        }

        launch {
            formAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420)
            )
        }
        launch {
            formScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 820
                    0.72f at 0 using ClayFormEase
                    1.05f at 620 using ClayFormEase
                    1.0f at 820
                }
            )
        }
        launch {
            rotX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 820
                    38f at 0 using ClayFormEase
                    -4f at 620 using ClayFormEase
                    0f at 820
                }
            )
        }
        launch {
            rotZ.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 820
                    -10f at 0 using ClayFormEase
                    1f at 620 using ClayFormEase
                    0f at 820
                }
            )
        }
        launch {
            delay(500L)
            sheenAlpha.animateTo(
                targetValue = 0.7f,
                animationSpec = keyframes {
                    durationMillis = 1200
                    0.7f at 0
                    1.0f at 420
                    0.7f at 1200
                }
            )
        }
    }

    val shadowStrokeColor = if (isDark) palette.shadowStrokeDark else palette.shadowStrokeLight
    val castShadowColor = if (isDark) Color(0x55000000) else primaryColor.copy(alpha = 0.16f)

    // Unselected icons use a calmer theme-tinted clay so the active tab pops clearly
    val activeTop = if (selected) palette.bodyTop else lerp(mutedColor, palette.bodyTop, 0.42f)
    val activeBottom = if (selected) palette.bodyBottom else lerp(mutedColor, palette.bodyBottom, 0.34f)
    val mainBrush = remember(activeTop, activeBottom) {
        Brush.verticalGradient(
            colors = listOf(activeTop, activeBottom),
            startY = 2f,
            endY = 22f
        )
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .graphicsLayer {
                cameraDistance = 12f * density
                rotationX = rotX.value.coerceIn(-45f, 45f)
                rotationZ = rotZ.value.coerceIn(-20f, 20f)
                val s = (formScale.value * selectedWeight * (if (pressed) 0.92f else 1f)).coerceIn(0.4f, 1.35f)
                scaleX = s
                scaleY = s
                alpha = formAlpha.value.coerceIn(0f, 1f)
            }
    ) {
        if (this.size.minDimension <= 0f) return@Canvas
        val unitScale = this.size.minDimension / 24f
        val ox = (this.size.width - 24f * unitScale) / 2f
        val oy = (this.size.height - 24f * unitScale) / 2f
        val hiAlpha = sheenAlpha.value.coerceIn(0.55f, 1f) * if (selected) 0.95f else 0.55f

        withTransform({
            translate(left = ox, top = oy)
            scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
        }) {
            val shadowBaseStyle = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bodyStyle = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val hiStyle = Stroke(width = 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val castStyle = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            paths.indices.forEach { idx ->
                val prog = strokeProgress[idx].value.coerceIn(0f, 1f)
                if (prog <= 0.01f) return@forEach
                val measure = measures[idx]
                val totalLen = measure.length
                if (!totalLen.isFinite() || totalLen <= 0f) return@forEach
                val seg = segmentPaths[idx]
                seg.reset()
                if (prog >= 0.995f) {
                    seg.addPath(paths[idx])
                } else {
                    measure.getSegment(0f, totalLen * prog, seg, true)
                }
                if (seg.isEmpty) return@forEach

                // Soft grounded cast shadow
                withTransform({ translate(left = 0f, top = 1.7f) }) {
                    drawPath(path = seg, color = castShadowColor, style = castStyle)
                }

                // Layer 1: Sculpted clay underside shadow stroke (+1y)
                withTransform({ translate(left = 0f, top = 0.95f) }) {
                    drawPath(path = seg, color = shadowStrokeColor, style = shadowBaseStyle)
                }

                // Layer 2: Main vertical gradient clay body stroke (theme-tinted)
                drawPath(path = seg, brush = mainBrush, style = bodyStyle)

                // Layer 3: White specular rim highlight (-0.35x, -0.55y)
                withTransform({ translate(left = -0.35f, top = -0.55f) }) {
                    drawPath(path = seg, color = Color.White.copy(alpha = hiAlpha), style = hiStyle)
                }
            }
        }
    }
}
