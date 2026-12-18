package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mainstream front-facing hyper-realistic 3D sculpted icons for the bottom pill tab bar.
 * Kept straight-on (minimal micro-tilt on selection bounce only) so every tab is
 * instantaneously recognizable while exhibiting genuine extruded thickness, directional
 * studio lighting, specular rim glints, soft contact shadows, and damped spring physics.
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
    size: Dp = 26.dp
) {
    // True damped spring physics: gentle vertical pop, squash-and-stretch on press,
    // crisp straight-on settle (zero distracting permanent sideways tilt).
    val selectProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 380f),
        label = "tab3d_select"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else if (selected) 1.09f else 0.98f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "tab3d_scale"
    )
    val liftY by animateFloatAsState(
        targetValue = if (pressed) 1.2f else if (selected) -2.4f else 0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 400f),
        label = "tab3d_lift"
    )
    // Subtle physical nod on transition that damps cleanly back near 0° so icons stay crisp & readable
    val microTiltX by animateFloatAsState(
        targetValue = if (pressed) 8f else if (selected) 2.5f else 0f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 360f),
        label = "tab3d_tilt_x"
    )

    val mainColor = lerp(mutedColor, primaryColor, selectProgress.coerceIn(0f, 1f))
    val accentGold = lerp(mutedColor.copy(alpha = 0.72f), goldColor, selectProgress.coerceIn(0f, 1f))
    val shadowAlphaBase = if (isDark) 0.44f else 0.24f

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .graphicsLayer {
                cameraDistance = 14f * density
                rotationX = microTiltX
                translationY = liftY * density
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        val s = this.size.minDimension / 128f
        val ox = (this.size.width - 128f * s) / 2f
        val oy = (this.size.height - 128f * s) / 2f

        withTransform({
            translate(left = ox, top = oy)
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
        }) {
            val shScale = (1f - (selectProgress * 0.14f)).coerceIn(0.8f, 1.05f)
            drawTabContactShadow(
                cx = 64f,
                cy = 109f,
                rx = 34f * shScale,
                ry = 7.5f * shScale,
                alpha = shadowAlphaBase * (1f + selectProgress * 0.22f)
            )

            when {
                route.contains("home", ignoreCase = true) ->
                    drawHome3D(mainColor, accentGold, selectProgress, isDark)
                route.contains("quran", ignoreCase = true) ->
                    drawQuran3D(mainColor, accentGold, selectProgress, isDark)
                route.contains("hadith", ignoreCase = true) ->
                    drawHadith3D(mainColor, accentGold, selectProgress, isDark)
                route.contains("qibla", ignoreCase = true) ->
                    drawQibla3D(mainColor, accentGold, selectProgress, isDark)
                else ->
                    drawMore3D(mainColor, accentGold, selectProgress, isDark)
            }
        }
    }
}

private fun tabShade(c: Color, amount: Float): Color =
    lerp(c, Color(0xFF0A0E14), amount.coerceIn(0f, 1f))

private fun tabTint(c: Color, amount: Float): Color =
    lerp(c, Color.White, amount.coerceIn(0f, 1f))

private fun DrawScope.drawTabContactShadow(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    alpha: Float
) {
    withTransform({
        translate(left = cx, top = cy)
        scale(scaleX = 1f, scaleY = ry / rx, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF05080F).copy(alpha = alpha),
                    Color(0xFF05080F).copy(alpha = alpha * 0.35f),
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

private fun DrawScope.drawHome3D(
    primary: Color,
    gold: Color,
    sel: Float,
    isDark: Boolean
) {
    // Wall body (clean front-facing sculpted ceramic cube)
    val wallBase = if (sel > 0.3f) {
        lerp(if (isDark) Color(0xFF3E4656) else Color(0xFFF3F5F8), Color(0xFFFCFDFB), sel)
    } else {
        if (isDark) Color(0xFF3A4150) else Color(0xFFDDE3EC)
    }

    // Extruded underside depth
    drawRoundRect(
        color = tabShade(wallBase, 0.30f),
        topLeft = Offset(28f, 60f),
        size = Size(72f, 44f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Front wall face with studio gradient
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(tabTint(wallBase, 0.25f), wallBase, tabShade(wallBase, 0.14f)),
            start = Offset(28f, 54f),
            end = Offset(100f, 100f)
        ),
        topLeft = Offset(28f, 56f),
        size = Size(72f, 44f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Roof cast shadow onto upper wall
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0E14).copy(alpha = 0.22f), Color.Transparent),
            startY = 56f,
            endY = 69f
        ),
        topLeft = Offset(28f, 56f),
        size = Size(72f, 13f)
    )

    // Arched doorway with warm golden glow when selected
    val doorPath = Path().apply {
        moveTo(52f, 100f)
        lineTo(52f, 76f)
        cubicTo(52f, 67f, 76f, 67f, 76f, 76f)
        lineTo(76f, 100f)
        close()
    }
    drawPath(
        path = doorPath,
        brush = Brush.verticalGradient(
            colors = if (sel > 0.2f) {
                listOf(tabTint(gold, 0.25f), primary)
            } else {
                listOf(tabShade(primary, 0.35f), tabShade(primary, 0.50f))
            },
            startY = 68f,
            endY = 100f
        )
    )

    // Extruded beveled roof gable
    val roofPath = Path().apply {
        moveTo(15f, 60f)
        quadraticTo(64f, 16f, 64f, 16f)
        quadraticTo(113f, 60f, 113f, 60f)
        lineTo(104f, 66f)
        lineTo(64f, 32f)
        lineTo(24f, 66f)
        close()
    }
    withTransform({ translate(top = 4.5f) }) {
        drawPath(roofPath, tabShade(primary, 0.42f))
    }
    drawPath(
        path = roofPath,
        brush = Brush.linearGradient(
            colors = listOf(tabTint(primary, 0.32f), primary, tabShade(primary, 0.22f)),
            start = Offset(20f, 20f),
            end = Offset(110f, 68f)
        )
    )
    // Specular ridge rim
    drawLine(
        color = Color.White.copy(alpha = 0.62f),
        start = Offset(20f, 57f),
        end = Offset(64f, 20f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawQuran3D(
    primary: Color,
    gold: Color,
    sel: Float,
    isDark: Boolean
) {
    // Hardcover extruded 3D backplate
    drawRoundRect(
        color = tabShade(primary, 0.44f),
        topLeft = Offset(14f, 32f),
        size = Size(100f, 70f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(tabTint(primary, 0.22f), primary, tabShade(primary, 0.20f)),
            start = Offset(14f, 28f),
            end = Offset(114f, 98f)
        ),
        topLeft = Offset(14f, 27f),
        size = Size(100f, 70f),
        cornerRadius = CornerRadius(12f, 12f)
    )

    // Left & right crisp stacked ivory parchment leaves
    val pageTop = if (isDark && sel < 0.2f) Color(0xFFCFD6E2) else Color(0xFFFFFFFF)
    val pageEdge = if (isDark && sel < 0.2f) Color(0xFFA6B0C2) else Color(0xFFE7E2D6)
    val leftPage = Path().apply {
        moveTo(64f, 32f)
        cubicTo(50f, 23f, 31f, 23f, 20f, 30f)
        lineTo(20f, 88f)
        cubicTo(31f, 82f, 50f, 82f, 64f, 92f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(64f, 32f)
        cubicTo(78f, 23f, 97f, 23f, 108f, 30f)
        lineTo(108f, 88f)
        cubicTo(97f, 82f, 78f, 82f, 64f, 92f)
        close()
    }
    drawPath(
        leftPage,
        brush = Brush.horizontalGradient(listOf(pageEdge, pageTop, Color(0xFFD6D0C4)), 20f, 64f)
    )
    drawPath(
        rightPage,
        brush = Brush.horizontalGradient(listOf(Color(0xFFD6D0C4), pageTop, pageEdge), 64f, 108f)
    )

    // Center spine valley ambient occlusion
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xFF0A0D14).copy(alpha = 0.26f), Color.Transparent),
            startX = 56f,
            endX = 72f
        ),
        topLeft = Offset(56f, 30f),
        size = Size(16f, 62f)
    )

    // Subtle crisp verse ink lines
    val ink = tabShade(primary, 0.35f).copy(alpha = 0.55f)
    for (r in 0..2) {
        val y = 44f + r * 12f
        drawLine(ink, Offset(30f, y), Offset(54f, y + 1.2f), strokeWidth = 3.2f, cap = StrokeCap.Round)
        drawLine(ink, Offset(74f, y + 1.2f), Offset(98f, y), strokeWidth = 3.2f, cap = StrokeCap.Round)
    }

    // Gold silk ribbon bookmark protruding from bottom spine
    val ribbon = Path().apply {
        moveTo(58f, 82f)
        lineTo(70f, 82f)
        lineTo(70f, 104f)
        lineTo(64f, 98f)
        lineTo(58f, 104f)
        close()
    }
    drawPath(
        ribbon,
        brush = Brush.verticalGradient(listOf(tabTint(gold, 0.25f), tabShade(gold, 0.16f)))
    )
}

private fun DrawScope.drawHadith3D(
    primary: Color,
    gold: Color,
    sel: Float,
    isDark: Boolean
) {
    // Back stacked volume (gives unmistakable multi-volume Hadith library depth)
    drawRoundRect(
        color = tabShade(primary, 0.42f),
        topLeft = Offset(22f, 20f),
        size = Size(72f, 82f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(tabTint(primary, 0.16f), tabShade(primary, 0.16f)),
            start = Offset(22f, 20f),
            end = Offset(94f, 102f)
        ),
        topLeft = Offset(22f, 18f),
        size = Size(72f, 82f),
        cornerRadius = CornerRadius(12f, 12f)
    )

    // Front main sculpted volume
    drawRoundRect(
        color = tabShade(primary, 0.48f),
        topLeft = Offset(34f, 28f),
        size = Size(74f, 76f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(tabTint(primary, 0.30f), primary, tabShade(primary, 0.20f)),
            start = Offset(34f, 24f),
            end = Offset(108f, 98f)
        ),
        topLeft = Offset(34f, 24f),
        size = Size(74f, 76f),
        cornerRadius = CornerRadius(12f, 12f)
    )

    // Exposed cream page block edge along the bottom
    val edgeColor = if (isDark && sel < 0.2f) Color(0xFFBFC8D6) else Color(0xFFFDFBF6)
    drawRoundRect(
        color = edgeColor,
        topLeft = Offset(40f, 87f),
        size = Size(64f, 10f),
        cornerRadius = CornerRadius(5f, 5f)
    )

    // Spine groove + embossed gold crest medallion on cover
    drawLine(
        color = Color(0xFF0A0D14).copy(alpha = 0.22f),
        start = Offset(46f, 26f),
        end = Offset(46f, 86f),
        strokeWidth = 3.2f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tabTint(gold, 0.35f), gold, tabShade(gold, 0.22f)),
            center = Offset(72f, 50f),
            radius = 18f
        ),
        radius = 13.5f,
        center = Offset(75f, 53f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = 4f,
        center = Offset(70.5f, 48.5f)
    )

    // Top-left bevel highlight
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.56f), Color.Transparent),
            start = Offset(34f, 24f),
            end = Offset(104f, 92f)
        ),
        topLeft = Offset(35f, 25f),
        size = Size(72f, 74f),
        cornerRadius = CornerRadius(11f, 11f),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawQibla3D(
    primary: Color,
    gold: Color,
    sel: Float,
    isDark: Boolean
) {
    // Extruded metallic compass body cylinder
    drawCircle(
        color = tabShade(primary, 0.46f),
        radius = 45f,
        center = Offset(64f, 67f)
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(tabTint(primary, 0.38f), primary, tabShade(primary, 0.24f)),
            start = Offset(22f, 20f),
            end = Offset(106f, 106f)
        ),
        radius = 45f,
        center = Offset(64f, 61f)
    )

    // Recessed concave porcelain dial face
    val dialTop = if (isDark && sel < 0.2f) Color(0xFF394150) else Color(0xFFFDFEFE)
    val dialBot = if (isDark && sel < 0.2f) Color(0xFF242B36) else Color(0xFFDCE3EC)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(dialTop, dialBot),
            center = Offset(58f, 54f),
            radius = 38f
        ),
        radius = 35f,
        center = Offset(64f, 61f)
    )

    // 4 crisp cardinal dial ticks
    val tickCol = tabShade(primary, 0.28f).copy(alpha = 0.45f)
    for (i in 0 until 4) {
        val rad = i * PI / 2.0
        val sx = 64f + (27f * cos(rad)).toFloat()
        val sy = 61f + (27f * sin(rad)).toFloat()
        val ex = 64f + (32f * cos(rad)).toFloat()
        val ey = 61f + (32f * sin(rad)).toFloat()
        drawLine(tickCol, Offset(sx, sy), Offset(ex, ey), strokeWidth = 3.2f, cap = StrokeCap.Round)
    }

    // Dual-tone sculpted 3D needle with gentle spring swing on selection
    val needleAngle = -35f + sel * 8f
    withTransform({ rotate(degrees = needleAngle, pivot = Offset(64f, 61f)) }) {
        val north = Path().apply {
            moveTo(64f, 33f)
            lineTo(74f, 61f)
            lineTo(54f, 61f)
            close()
        }
        val south = Path().apply {
            moveTo(64f, 89f)
            lineTo(74f, 61f)
            lineTo(54f, 61f)
            close()
        }
        // Subtle needle drop shadow onto dial
        withTransform({ translate(left = 2f, top = 3.5f) }) {
            drawPath(north, Color(0xFF0A0D14).copy(alpha = 0.22f))
            drawPath(south, Color(0xFF0A0D14).copy(alpha = 0.16f))
        }
        drawPath(
            north,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFEF5350), Color(0xFFC62828)),
                start = Offset(58f, 33f),
                end = Offset(72f, 61f)
            )
        )
        drawPath(
            south,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFEFF3F8), Color(0xFFB5C0D0)),
                start = Offset(56f, 61f),
                end = Offset(72f, 89f)
            )
        )
    }

    // Raised brass center jewel pin
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, gold, tabShade(gold, 0.30f)),
            center = Offset(61f, 58f),
            radius = 9f
        ),
        radius = 7.5f,
        center = Offset(64f, 61f)
    )

    // Upper-left glass bevel glint arc
    drawArc(
        color = Color.White.copy(alpha = 0.65f),
        startAngle = -148f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(23f, 20f),
        size = Size(82f, 82f),
        style = Stroke(width = 3.4f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawMore3D(
    primary: Color,
    gold: Color,
    sel: Float,
    isDark: Boolean
) {
    val centers = floatArrayOf(30f, 64f, 98f)
    val baseRadius = 15.5f
    centers.forEachIndexed { idx, cx ->
        val pop = if (sel > 0.05f) sin((sel * PI + idx * 0.45f)).toFloat() * 5f else 0f
        val cy = 64f - pop
        val beadColor = if (idx == 1 && sel > 0.3f) gold else primary

        // Extruded sphere contact shadow
        drawTabContactShadow(cx, 88f, 13f, 4.2f, if (isDark) 0.36f else 0.22f)

        // Sculpted glossy 3D orb
        drawCircle(
            color = tabShade(beadColor, 0.42f),
            radius = baseRadius,
            center = Offset(cx, cy + 3.2f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tabTint(beadColor, 0.46f), beadColor, tabShade(beadColor, 0.22f)),
                center = Offset(cx - 5f, cy - 6f),
                radius = baseRadius * 1.45f
            ),
            radius = baseRadius,
            center = Offset(cx, cy)
        )
        // Pinpoint studio specular highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = 3.8f,
            center = Offset(cx - 5f, cy - 5.5f)
        )
    }
}
