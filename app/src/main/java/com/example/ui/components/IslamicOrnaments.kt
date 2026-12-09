package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

internal val OrnamentGoldDark = Color(0xFFB38632)
internal val OrnamentGoldMid = Color(0xFFD6B260)
internal val OrnamentGoldBright = Color(0xFFE9CE88)
internal val ParchmentSpandrelBg = Color(0xFFF7F3EA)
internal val LatticeStrokeColor = Color(0xFFDFD5C1)

/**
 * Draws the subtle interlocking Islamic 8-point star geometric lattice pattern across corners/edges.
 */
@Composable
fun IslamicLatticeBackground(
    modifier: Modifier = Modifier,
    lineColor: Color = LatticeStrokeColor,
    cellDp: Dp = 54.dp,
    alphaScale: Float = 0.72f
) {
    Canvas(modifier = modifier) {
        val cell = cellDp.toPx()
        if (cell <= 4f) return@Canvas
        val cols = (size.width / cell).toInt() + 2
        val rows = (size.height / cell).toInt() + 2
        val stroke = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val c = lineColor.copy(alpha = alphaScale)

        for (r in -1..rows) {
            for (col in -1..cols) {
                val cx = col * cell
                val cy = r * cell
                val half = cell * 0.48f
                val inner = cell * 0.20f

                // Outer octagon diamond links
                val path = Path().apply {
                    moveTo(cx, cy - half)
                    lineTo(cx + inner, cy - inner)
                    lineTo(cx + half, cy)
                    lineTo(cx + inner, cy + inner)
                    lineTo(cx, cy + half)
                    lineTo(cx - inner, cy + inner)
                    lineTo(cx - half, cy)
                    lineTo(cx - inner, cy - inner)
                    close()
                }
                drawPath(path, color = c, style = stroke)

                // Interlocking rotated square inside cell
                val boxOffset = cell * 0.34f
                drawRect(
                    color = c.copy(alpha = alphaScale * 0.65f),
                    topLeft = Offset(cx - boxOffset, cy - boxOffset),
                    size = Size(boxOffset * 2f, boxOffset * 2f),
                    style = stroke
                )
            }
        }
    }
}

/**
 * Draws the Splash screen mirrored top & bottom Moorish ogee arches over cool silver mist,
 * hanging golden fanous lantern, pale crescent moon, and soft misty mosque skyline silhouette.
 */
@Composable
fun SplashArchBackdropCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun buildArchShape(): Path {
            val topSideY = h * 0.165f
            val botSideY = h * 0.842f
            return Path().apply {
                // Start left-top arch shoulder
                moveTo(0f, topSideY)
                // Left Moorish S-curve up to top apex
                cubicTo(
                    w * 0.14f, topSideY + h * 0.008f,
                    w * 0.22f, h * 0.088f,
                    w * 0.34f, h * 0.068f
                )
                cubicTo(
                    w * 0.42f, h * 0.055f,
                    w * 0.47f, h * 0.024f,
                    w * 0.50f, 0f
                )
                // Right Moorish S-curve down to right shoulder
                cubicTo(
                    w * 0.53f, h * 0.024f,
                    w * 0.58f, h * 0.055f,
                    w * 0.66f, h * 0.068f
                )
                cubicTo(
                    w * 0.78f, h * 0.088f,
                    w * 0.86f, topSideY + h * 0.008f,
                    w, topSideY
                )
                lineTo(w, botSideY)
                // Bottom-right Moorish S-curve to bottom apex
                cubicTo(
                    w * 0.86f, botSideY - h * 0.006f,
                    w * 0.78f, h * 0.908f,
                    w * 0.66f, h * 0.930f
                )
                cubicTo(
                    w * 0.58f, h * 0.946f,
                    w * 0.53f, h * 0.976f,
                    w * 0.50f, h
                )
                // Bottom-left Moorish S-curve up to left shoulder
                cubicTo(
                    w * 0.47f, h * 0.976f,
                    w * 0.42f, h * 0.946f,
                    w * 0.34f, h * 0.930f
                )
                cubicTo(
                    w * 0.22f, h * 0.908f,
                    w * 0.14f, botSideY - h * 0.006f,
                    0f, botSideY
                )
                close()
            }
        }

        fun buildTopContour(yOffset: Float): Path {
            val topSideY = h * 0.165f + yOffset
            return Path().apply {
                moveTo(0f, topSideY)
                cubicTo(
                    w * 0.14f, topSideY + h * 0.008f,
                    w * 0.22f, h * 0.088f + yOffset,
                    w * 0.34f, h * 0.068f + yOffset
                )
                cubicTo(
                    w * 0.42f, h * 0.055f + yOffset,
                    w * 0.47f, h * 0.024f + yOffset,
                    w * 0.50f, yOffset
                )
                cubicTo(
                    w * 0.53f, h * 0.024f + yOffset,
                    w * 0.58f, h * 0.055f + yOffset,
                    w * 0.66f, h * 0.068f + yOffset
                )
                cubicTo(
                    w * 0.78f, h * 0.088f + yOffset,
                    w * 0.86f, topSideY + h * 0.008f,
                    w, topSideY
                )
            }
        }

        fun buildBottomContour(yOffset: Float): Path {
            val botSideY = h * 0.842f - yOffset
            return Path().apply {
                moveTo(0f, botSideY)
                cubicTo(
                    w * 0.14f, botSideY - h * 0.006f,
                    w * 0.22f, h * 0.908f - yOffset,
                    w * 0.34f, h * 0.930f - yOffset
                )
                cubicTo(
                    w * 0.42f, h * 0.946f - yOffset,
                    w * 0.47f, h * 0.976f - yOffset,
                    w * 0.50f, h - yOffset
                )
                cubicTo(
                    w * 0.53f, h * 0.976f - yOffset,
                    w * 0.58f, h * 0.946f - yOffset,
                    w * 0.66f, h * 0.930f - yOffset
                )
                cubicTo(
                    w * 0.78f, h * 0.908f - yOffset,
                    w * 0.86f, botSideY - h * 0.006f,
                    w, botSideY
                )
            }
        }

        val archShape = buildArchShape()
        clipPath(archShape) {
            // Misty alabaster-to-parchment interior fill
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFDDE1E6),
                        0.18f to Color(0xFFEAEDF0),
                        0.38f to Color(0xFFF5F5F2),
                        0.72f to Color(0xFFF8F6F0),
                        1.00f to Color(0xFFF1EDE4)
                    )
                )
            )

            // Soft misty mosque silhouette behind calligraphy
            drawMistyMosqueSkyline(
                centerX = w * 0.50f,
                baseY = h * 0.34f,
                width = w * 0.96f,
                height = h * 0.18f,
                tint = Color(0xFF9EA5AF),
                topAlpha = 0.22f
            )

            // Pale crescent moon to the right & slightly lower than the lantern
            val moonCenter = Offset(w * 0.68f, h * 0.125f)
            val moonRadius = 17.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55FFFBF0), Color.Transparent),
                    center = moonCenter,
                    radius = moonRadius * 2.1f
                ),
                radius = moonRadius * 2.1f,
                center = moonCenter
            )
            val moonPath = Path().apply {
                val outerR = moonRadius
                // Crescent via even-odd paths
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        moonCenter.x - outerR,
                        moonCenter.y - outerR,
                        moonCenter.x + outerR,
                        moonCenter.y + outerR
                    )
                )
            }
            val crescentMask = Path.combine(
                androidx.compose.ui.graphics.PathOperation.Difference,
                moonPath,
                Path().apply {
                    val innerR = moonRadius * 0.84f
                    val ox = moonCenter.x + moonRadius * 0.36f
                    val oy = moonCenter.y - moonRadius * 0.16f
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            ox - innerR,
                            oy - innerR,
                            ox + innerR,
                            oy + innerR
                        )
                    )
                }
            )
            drawPath(
                path = crescentMask,
                color = Color(0xFFFDFBF4).copy(alpha = 0.88f)
            )

            // Hanging gold fanous lantern from top arch apex
            val cx = w * 0.50f
            val lanternTopY = h * 0.068f
            val lanternHeight = 58.dp.toPx()
            val lanternWidth = 30.dp.toPx()
            val glowCenter = Offset(cx, lanternTopY + lanternHeight * 0.58f)

            // Cord
            drawLine(
                color = OrnamentGoldDark.copy(alpha = 0.85f),
                start = Offset(cx, 0f),
                end = Offset(cx, lanternTopY),
                strokeWidth = 1.2.dp.toPx()
            )
            // Warm radial amber glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x66FFE082),
                        Color(0x28FFD056),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = lanternHeight * 1.15f
                ),
                radius = lanternHeight * 1.15f,
                center = glowCenter
            )

            drawFanousLantern(
                cx = cx,
                topY = lanternTopY,
                width = lanternWidth,
                height = lanternHeight
            )
        }

        // Double hairline gold borders on both mirrored arches
        val goldBrush = Brush.horizontalGradient(
            colors = listOf(OrnamentGoldDark, OrnamentGoldBright, OrnamentGoldMid, OrnamentGoldDark)
        )
        drawPath(
            path = buildTopContour(0f),
            brush = goldBrush,
            style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = buildTopContour(4.dp.toPx()),
            color = OrnamentGoldMid.copy(alpha = 0.55f),
            style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = buildBottomContour(0f),
            brush = goldBrush,
            style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = buildBottomContour(4.dp.toPx()),
            color = OrnamentGoldMid.copy(alpha = 0.55f),
            style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFanousLantern(
    cx: Float,
    topY: Float,
    width: Float,
    height: Float
) {
    // Hanging ring
    val ringR = 2.6.dp.toPx()
    drawCircle(
        color = OrnamentGoldDark,
        radius = ringR,
        center = Offset(cx, topY + ringR),
        style = Stroke(width = 1.2.dp.toPx())
    )
    val domeTop = topY + ringR * 2f
    val domeH = height * 0.24f
    val bodyTop = domeTop + domeH
    val bodyH = height * 0.48f
    val baseTop = bodyTop + bodyH
    val baseH = height * 0.22f

    // Dome cap
    val domePath = Path().apply {
        moveTo(cx, domeTop)
        cubicTo(cx + width * 0.25f, domeTop + domeH * 0.25f, cx + width * 0.48f, domeTop + domeH * 0.75f, cx + width * 0.50f, bodyTop)
        lineTo(cx - width * 0.50f, bodyTop)
        cubicTo(cx - width * 0.48f, domeTop + domeH * 0.75f, cx - width * 0.25f, domeTop + domeH * 0.25f, cx, domeTop)
        close()
    }
    drawPath(
        path = domePath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF9C7222), Color(0xFFE7C771), Color(0xFF9C7222)),
            startX = cx - width * 0.5f,
            endX = cx + width * 0.5f
        )
    )

    // Lantern glass body
    val topHalfW = width * 0.42f
    val botHalfW = width * 0.30f
    val bodyPath = Path().apply {
        moveTo(cx - topHalfW, bodyTop)
        lineTo(cx + topHalfW, bodyTop)
        lineTo(cx + botHalfW, baseTop)
        lineTo(cx - botHalfW, baseTop)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFCE6),
                Color(0xFFFFD86B),
                Color(0xFFD99A2E)
            ),
            center = Offset(cx, bodyTop + bodyH * 0.48f),
            radius = bodyH * 0.8f
        )
    )
    drawPath(
        path = bodyPath,
        color = Color(0xFF8C6418),
        style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
    )
    // Vertical filigree ribs
    for (frac in listOf(-0.42f, 0f, 0.42f)) {
        drawLine(
            color = Color(0xFF8C6418).copy(alpha = 0.85f),
            start = Offset(cx + topHalfW * frac, bodyTop),
            end = Offset(cx + botHalfW * frac, baseTop),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Tapered pedestal base + bottom finial
    val basePath = Path().apply {
        moveTo(cx - botHalfW * 1.1f, baseTop)
        lineTo(cx + botHalfW * 1.1f, baseTop)
        lineTo(cx + width * 0.14f, baseTop + baseH * 0.55f)
        lineTo(cx, baseTop + baseH)
        lineTo(cx - width * 0.14f, baseTop + baseH * 0.55f)
        close()
    }
    drawPath(
        path = basePath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF8E671A), Color(0xFFD4AC4F), Color(0xFF8E671A)),
            startX = cx - botHalfW,
            endX = cx + botHalfW
        )
    )
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMistyMosqueSkyline(
    centerX: Float,
    baseY: Float,
    width: Float,
    height: Float,
    tint: Color,
    topAlpha: Float
) {
    val path = Path().apply {
        val left = centerX - width / 2f
        val right = centerX + width / 2f
        moveTo(left, baseY)
        // Left outer dome
        lineTo(left, baseY - height * 0.18f)
        lineTo(centerX - width * 0.36f, baseY - height * 0.18f)
        cubicTo(
            centerX - width * 0.34f, baseY - height * 0.35f,
            centerX - width * 0.28f, baseY - height * 0.35f,
            centerX - width * 0.26f, baseY - height * 0.18f
        )
        // Left minaret
        lineTo(centerX - width * 0.235f, baseY - height * 0.18f)
        lineTo(centerX - width * 0.228f, baseY - height * 0.72f)
        lineTo(centerX - width * 0.220f, baseY - height * 0.84f)
        lineTo(centerX - width * 0.212f, baseY - height * 0.72f)
        lineTo(centerX - width * 0.205f, baseY - height * 0.18f)

        // Left inner dome
        lineTo(centerX - width * 0.17f, baseY - height * 0.22f)
        cubicTo(
            centerX - width * 0.15f, baseY - height * 0.44f,
            centerX - width * 0.08f, baseY - height * 0.44f,
            centerX - width * 0.06f, baseY - height * 0.22f
        )

        // Central grand pointed dome
        cubicTo(
            centerX - width * 0.07f, baseY - height * 0.56f,
            centerX - width * 0.02f, baseY - height * 0.68f,
            centerX, baseY - height * 0.76f
        )
        cubicTo(
            centerX + width * 0.02f, baseY - height * 0.68f,
            centerX + width * 0.07f, baseY - height * 0.56f,
            centerX + width * 0.06f, baseY - height * 0.22f
        )

        // Right inner dome
        cubicTo(
            centerX + width * 0.08f, baseY - height * 0.44f,
            centerX + width * 0.15f, baseY - height * 0.44f,
            centerX + width * 0.17f, baseY - height * 0.22f
        )

        // Right minaret
        lineTo(centerX + width * 0.205f, baseY - height * 0.18f)
        lineTo(centerX + width * 0.212f, baseY - height * 0.72f)
        lineTo(centerX + width * 0.220f, baseY - height * 0.84f)
        lineTo(centerX + width * 0.228f, baseY - height * 0.72f)
        lineTo(centerX + width * 0.235f, baseY - height * 0.18f)

        // Right outer dome
        lineTo(centerX + width * 0.26f, baseY - height * 0.18f)
        cubicTo(
            centerX + width * 0.28f, baseY - height * 0.35f,
            centerX + width * 0.34f, baseY - height * 0.35f,
            centerX + width * 0.36f, baseY - height * 0.18f
        )
        lineTo(right, baseY - height * 0.18f)
        lineTo(right, baseY)
        close()
    }

    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = topAlpha),
                tint.copy(alpha = topAlpha * 0.35f),
                Color.Transparent
            ),
            startY = baseY - height,
            endY = baseY
        )
    )
}

/**
 * 8-pointed gold star rosette flanked by small diamonds & fading horizontal gold lines.
 */
@Composable
fun GoldRosetteDivider(
    modifier: Modifier = Modifier,
    starSize: Dp = 18.dp,
    goldColor: Color = OrnamentGoldDark
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val cy = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.85f))
                ),
                start = Offset(0f, cy),
                end = Offset(size.width - 10.dp.toPx(), cy),
                strokeWidth = 0.9.dp.toPx()
            )
            // Small diamond next to star
            val dx = size.width - 5.dp.toPx()
            val dR = 2.2.dp.toPx()
            val diamond = Path().apply {
                moveTo(dx, cy - dR)
                lineTo(dx + dR, cy)
                lineTo(dx, cy + dR)
                lineTo(dx - dR, cy)
                close()
            }
            drawPath(diamond, color = goldColor)
        }

        Canvas(
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .size(starSize)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rOuter = size.minDimension / 2f - 1.dp.toPx()
            val rInner = rOuter * 0.42f
            val starPath = Path()
            for (i in 0 until 16) {
                val angle = Math.toRadians(i * 22.5)
                val r = if (i % 2 == 0) rOuter else rInner
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
            }
            starPath.close()
            drawPath(starPath, color = goldColor, style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round))
            // Inner rotated square & center dot
            val sq = rInner * 0.72f
            drawRect(
                color = goldColor,
                topLeft = Offset(cx - sq, cy - sq),
                size = Size(sq * 2f, sq * 2f),
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(color = goldColor, radius = 1.6.dp.toPx(), center = Offset(cx, cy))
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val cy = size.height / 2f
            val dx = 5.dp.toPx()
            val dR = 2.2.dp.toPx()
            val diamond = Path().apply {
                moveTo(dx, cy - dR)
                lineTo(dx + dR, cy)
                lineTo(dx, cy + dR)
                lineTo(dx - dR, cy)
                close()
            }
            drawPath(diamond, color = goldColor)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(goldColor.copy(alpha = 0.85f), Color.Transparent)
                ),
                start = Offset(10.dp.toPx(), cy),
                end = Offset(size.width, cy),
                strokeWidth = 0.9.dp.toPx()
            )
        }
    }
}

/**
 * Pointed gold mihrab arch dome divider icon flanked by fading hairline gold lines.
 */
@Composable
fun GoldMihrabDivider(
    modifier: Modifier = Modifier,
    goldColor: Color = OrnamentGoldDark
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            val cy = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.88f))
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        Canvas(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(width = 24.dp, height = 16.dp)
        ) {
            val w = size.width
            val h = size.height
            val mihrab = Path().apply {
                moveTo(w * 0.08f, h * 0.92f)
                lineTo(w * 0.08f, h * 0.62f)
                cubicTo(w * 0.08f, h * 0.34f, w * 0.34f, h * 0.24f, w * 0.50f, h * 0.06f)
                cubicTo(w * 0.66f, h * 0.24f, w * 0.92f, h * 0.34f, w * 0.92f, h * 0.62f)
                lineTo(w * 0.92f, h * 0.92f)
            }
            drawPath(
                path = mihrab,
                color = goldColor,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            val cy = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(goldColor.copy(alpha = 0.88f), Color.Transparent)
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 0.9.dp.toPx()
            )
        }
    }
}

/**
 * 4-point gold compass diamond ornament with fading side lines for the bottom of Splash screen.
 */
@Composable
fun GoldFourPointDivider(
    modifier: Modifier = Modifier,
    goldColor: Color = OrnamentGoldDark
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val cy = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.82f))
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        Canvas(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(14.dp)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 1.dp.toPx()
            val c = r * 0.34f
            val star = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + c, cy - c)
                lineTo(cx + r, cy)
                lineTo(cx + c, cy + c)
                lineTo(cx, cy + r)
                lineTo(cx - c, cy + c)
                lineTo(cx - r, cy)
                lineTo(cx - c, cy - c)
                close()
            }
            drawPath(star, color = goldColor, style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round))
            drawCircle(color = goldColor, radius = 1.4.dp.toPx(), center = Offset(cx, cy))
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val cy = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(goldColor.copy(alpha = 0.82f), Color.Transparent)
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 0.9.dp.toPx()
            )
        }
    }
}
