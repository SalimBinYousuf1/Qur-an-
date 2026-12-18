package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Pure-Kotlin coordinate transform mapping normalized [0..1] artwork bounding boxes
 * onto rendered screen coordinates matching [ContentScale.Crop] or [ContentScale.Fit].
 */
object ExactImageHotspotMath {
    const val DEFAULT_IMAGE_W = 852f
    const val DEFAULT_IMAGE_H = 1846f

    data class RectF(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    ) {
        val width: Float get() = (right - left).coerceAtLeast(0f)
        val height: Float get() = (bottom - top).coerceAtLeast(0f)
    }

    fun shouldUseFitLayout(containerWidth: Float, containerHeight: Float): Boolean {
        if (containerHeight <= 0f) return false
        return (containerWidth / containerHeight) > 0.62f
    }

    fun mapNormalizedRect(
        rect: RectF,
        containerWidth: Float,
        containerHeight: Float,
        imageWidth: Float = DEFAULT_IMAGE_W,
        imageHeight: Float = DEFAULT_IMAGE_H,
        fitCenter: Boolean = shouldUseFitLayout(containerWidth, containerHeight)
    ): RectF {
        if (containerWidth <= 0f || containerHeight <= 0f) return RectF(0f, 0f, 0f, 0f)
        val scale = if (fitCenter) {
            minOf(containerWidth / imageWidth, containerHeight / imageHeight)
        } else {
            maxOf(containerWidth / imageWidth, containerHeight / imageHeight)
        }
        val renderedW = imageWidth * scale
        val renderedH = imageHeight * scale
        val offsetX = (containerWidth - renderedW) / 2f
        val offsetY = (containerHeight - renderedH) / 2f
        return RectF(
            left = offsetX + rect.left * renderedW,
            top = offsetY + rect.top * renderedH,
            right = offsetX + rect.right * renderedW,
            bottom = offsetY + rect.bottom * renderedH
        )
    }
}

@Composable
fun ExactImageHotspot(
    normalizedRect: ExactImageHotspotMath.RectF,
    containerWidthPx: Float,
    containerHeightPx: Float,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(50),
    fitCenter: Boolean = ExactImageHotspotMath.shouldUseFitLayout(containerWidthPx, containerHeightPx),
    rippleColor: Color = Color.White.copy(alpha = 0.24f)
) {
    val density = LocalDensity.current
    val mapped = remember(normalizedRect, containerWidthPx, containerHeightPx, fitCenter) {
        ExactImageHotspotMath.mapNormalizedRect(
            rect = normalizedRect,
            containerWidth = containerWidthPx,
            containerHeight = containerHeightPx,
            fitCenter = fitCenter
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val widthDp = with(density) { mapped.width.toDp().coerceAtLeast(48.dp) }
    val heightDp = with(density) { mapped.height.toDp().coerceAtLeast(48.dp) }
    val extraX = with(density) { ((widthDp.toPx() - mapped.width) / 2f).roundToInt() }
    val extraY = with(density) { ((heightDp.toPx() - mapped.height) / 2f).roundToInt() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = mapped.left.roundToInt() - extraX,
                    y = mapped.top.roundToInt() - extraY
                )
            }
            .size(width = widthDp, height = heightDp)
            .clip(shape)
            .semantics {
                this.role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = rippleColor),
                onClick = onClick
            )
            .testTag(testTag)
    )
}
