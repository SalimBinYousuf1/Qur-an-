package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Physical 3D spring press modifier that tilts, compresses, and depresses an icon
 * or button along the Z/X axis with damped spring physics—like a finger pressing a
 * real ceramic/clay key.
 */
fun Modifier.tactile3DPress(
    pressed: Boolean,
    depthScale: Float = 0.90f,
    tiltXDeg: Float = 14f,
    pressDropDp: Float = 2.2f
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) depthScale else 1.0f,
        animationSpec = spring(
            dampingRatio = if (pressed) 0.85f else 0.46f,
            stiffness = if (pressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "tactile_3d_scale"
    )
    val rotX by animateFloatAsState(
        targetValue = if (pressed) tiltXDeg else 0f,
        animationSpec = spring(
            dampingRatio = if (pressed) 0.8f else 0.48f,
            stiffness = if (pressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "tactile_3d_rotx"
    )
    val dropY by animateFloatAsState(
        targetValue = if (pressed) pressDropDp else 0f,
        animationSpec = spring(
            dampingRatio = if (pressed) 0.85f else 0.5f,
            stiffness = if (pressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "tactile_3d_drop"
    )
    this.graphicsLayer {
        cameraDistance = 14f * density
        scaleX = scale
        scaleY = scale
        rotationX = rotX
        translationY = dropY * density
    }
}

/**
 * Fires a subtle physical haptic tick when pressed becomes true.
 */
@Composable
fun TactileHapticOnPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true
) {
    val view = LocalView.current
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }
}

/**
 * Sculpted 3D clay-glass icon medallion used throughout More and Islamic Companion lists.
 * Combines a grounded shadow shelf, directional vertical gradient face, specular top-left rim,
 * subtle inner sheen arc, and a crisp high-contrast glyph shifted with subtle depth offset
 * so every icon feels tactile, dimensional, and unmistakably recognizable.
 */
@Composable
fun Tactile3DIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    pressed: Boolean = false
) {
    val corner = size * 0.30f
    val topFace = lerp(accentColor, Color.White, if (isDark) 0.28f else 0.34f)
    val bottomFace = lerp(accentColor, if (isDark) Color(0xFF0A0D12) else Color(0xFF14181E), if (isDark) 0.24f else 0.16f)
    val rimLight = Color.White.copy(alpha = if (isDark) 0.34f else 0.72f)
    val rimDark = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f)
    val castShadow = if (isDark) Color.Black.copy(alpha = 0.48f) else accentColor.copy(alpha = 0.32f)

    Box(
        modifier = modifier
            .size(size)
            .tactile3DPress(pressed = pressed, depthScale = 0.88f, tiltXDeg = 16f, pressDropDp = 2.0f),
        contentAlignment = Alignment.Center
    ) {
        // Grounded 3D bevel base + specular highlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = corner.toPx()
            val pad = 1.dp.toPx()
            val depthOffset = if (pressed) 1.dp.toPx() else 2.6.dp.toPx()

            // Soft underside cast shadow
            drawRoundRect(
                color = castShadow,
                topLeft = Offset(pad, pad + depthOffset),
                size = Size(this.size.width - pad * 2f, this.size.height - pad * 2f - 0.5.dp.toPx()),
                cornerRadius = CornerRadius(r, r)
            )

            // Molded 3D side extrusion
            drawRoundRect(
                color = lerp(accentColor, Color.Black, 0.42f),
                topLeft = Offset(pad, pad + 1.4.dp.toPx()),
                size = Size(this.size.width - pad * 2f, this.size.height - pad * 2f - 1.dp.toPx()),
                cornerRadius = CornerRadius(r, r)
            )

            // Main sculpted clay face
            val faceSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f - 1.8.dp.toPx())
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topFace, accentColor, bottomFace),
                    startY = 0f,
                    endY = faceSize.height
                ),
                topLeft = Offset(pad, pad),
                size = faceSize,
                cornerRadius = CornerRadius(r, r)
            )

            // Crisp specular top-left rim bevel
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(rimLight, Color.Transparent, rimDark),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                topLeft = Offset(pad + 0.5.dp.toPx(), pad + 0.5.dp.toPx()),
                size = Size(faceSize.width - 1.dp.toPx(), faceSize.height - 1.dp.toPx()),
                cornerRadius = CornerRadius(r - 0.5.dp.toPx(), r - 0.5.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle upper glossy pill reflection
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.24f else 0.36f),
                        Color.Transparent
                    ),
                    startY = pad + 1.dp.toPx(),
                    endY = faceSize.height * 0.48f
                ),
                topLeft = Offset(pad + 3.dp.toPx(), pad + 2.dp.toPx()),
                size = Size(faceSize.width - 6.dp.toPx(), faceSize.height * 0.42f),
                cornerRadius = CornerRadius(r * 0.72f, r * 0.72f)
            )
        }

        // Crisp subtle shadow glyph underneath white foreground glyph for real floating depth
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.24f),
            modifier = Modifier
                .size(size * 0.52f)
                .graphicsLayer {
                    translationY = 0.7.dp.toPx()
                }
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(size * 0.52f)
                .graphicsLayer {
                    translationY = -0.8.dp.toPx()
                }
        )
    }
}
