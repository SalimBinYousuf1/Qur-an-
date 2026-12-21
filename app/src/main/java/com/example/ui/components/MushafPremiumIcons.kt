package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Bespoke, architecturally balanced vector icons for the Mushaf reader chrome.
 * Every glyph uses consistent optical stroke weight, rounded caps/joins, and
 * unmistakable silhouettes so users immediately understand each action.
 */
object MushafPremiumIcons {

    private val strokeBrush = SolidColor(Color.Black)

    val Back: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafBack",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = true
        ).apply {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.0f, 5.5f)
                lineTo(4.75f, 12.0f)
                lineTo(11.0f, 18.5f)
            }
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.2f, 12.0f)
                lineTo(19.25f, 12.0f)
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafSearch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Precision lens circle
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.75f, 4.0f)
                curveTo(14.48f, 4.0f, 17.5f, 7.02f, 17.5f, 10.75f)
                curveTo(17.5f, 14.48f, 14.48f, 17.5f, 10.75f, 17.5f)
                curveTo(7.02f, 17.5f, 4.0f, 14.48f, 4.0f, 10.75f)
                curveTo(4.0f, 7.02f, 7.02f, 4.0f, 10.75f, 4.0f)
                close()
            }
            // Subtle optical specular arc inside lens
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.6f, 9.2f)
                curveTo(8.1f, 7.8f, 9.3f, 6.9f, 10.8f, 6.8f)
            }
            // Weighted loupe handle
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.85f, 15.85f)
                lineTo(20.0f, 20.0f)
            }
        }.build()
    }

    val Translation: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafTranslation",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Left refined 'A' glyph (target language)
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 16.5f)
                lineTo(7.5f, 7.2f)
                lineTo(11.0f, 16.5f)
                moveTo(5.2f, 13.6f)
                lineTo(9.8f, 13.6f)
            }
            // Right script stroke glyph representing Arabic / source translation
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.2f, 8.0f)
                lineTo(19.8f, 8.0f)
                moveTo(16.5f, 5.8f)
                lineTo(16.5f, 8.0f)
                moveTo(18.6f, 8.2f)
                curveTo(18.1f, 11.4f, 16.3f, 14.2f, 13.2f, 16.0f)
                moveTo(14.3f, 10.7f)
                curveTo(15.4f, 12.6f, 17.2f, 14.4f, 19.6f, 15.8f)
            }
            // Subtle base rule tying both languages together
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.0f, 19.5f)
                lineTo(19.0f, 19.5f)
            }
        }.build()
    }

    val EyeOpen: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafEyeOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Almond eyelid contour
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.6f, 12.0f)
                curveTo(4.9f, 7.7f, 8.15f, 5.6f, 12.0f, 5.6f)
                curveTo(15.85f, 5.6f, 19.1f, 7.7f, 21.4f, 12.0f)
                curveTo(19.1f, 16.3f, 15.85f, 18.4f, 12.0f, 18.4f)
                curveTo(8.15f, 18.4f, 4.9f, 16.3f, 2.6f, 12.0f)
                close()
            }
            // Iris ring
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12.0f, 8.9f)
                curveTo(13.71f, 8.9f, 15.1f, 10.29f, 15.1f, 12.0f)
                curveTo(15.1f, 13.71f, 13.71f, 15.1f, 12.0f, 15.1f)
                curveTo(10.29f, 15.1f, 8.9f, 13.71f, 8.9f, 12.0f)
                curveTo(8.9f, 10.29f, 10.29f, 8.9f, 12.0f, 8.9f)
                close()
            }
            // Solid crisp pupil
            path(fill = strokeBrush) {
                moveTo(12.0f, 10.8f)
                curveTo(12.66f, 10.8f, 13.2f, 11.34f, 13.2f, 12.0f)
                curveTo(13.2f, 12.66f, 12.66f, 13.2f, 12.0f, 13.2f)
                curveTo(11.34f, 13.2f, 10.8f, 12.66f, 10.8f, 12.0f)
                curveTo(10.8f, 11.34f, 11.34f, 10.8f, 12.0f, 10.8f)
                close()
            }
        }.build()
    }

    val EyeLocked: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafEyeLocked",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Eye contour
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.0f, 12.0f)
                curveTo(5.2f, 8.0f, 8.3f, 6.0f, 12.0f, 6.0f)
                curveTo(13.5f, 6.0f, 14.9f, 6.32f, 16.2f, 6.95f)
                moveTo(21.0f, 12.0f)
                curveTo(18.8f, 16.0f, 15.7f, 18.0f, 12.0f, 18.0f)
                curveTo(10.45f, 18.0f, 9.0f, 17.65f, 7.7f, 17.0f)
            }
            // Inner pupil ring
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.55f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.8f, 10.0f)
                curveTo(10.4f, 9.35f, 11.2f, 9.0f, 12.0f, 9.0f)
                curveTo(13.66f, 9.0f, 15.0f, 10.34f, 15.0f, 12.0f)
                curveTo(15.0f, 12.8f, 14.65f, 13.6f, 14.0f, 14.2f)
            }
            // Crisp diagonal lock/hide slash
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.0f, 4.2f)
                lineTo(20.0f, 19.8f)
            }
        }.build()
    }

    val Rotate: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafRotate",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Tilted device outline representing orientation switch
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.1f, 6.2f)
                lineTo(13.4f, 4.8f)
                curveTo(14.3f, 4.55f, 15.2f, 5.1f, 15.45f, 6.0f)
                lineTo(18.0f, 15.6f)
                curveTo(18.25f, 16.5f, 17.7f, 17.4f, 16.8f, 17.65f)
                lineTo(11.5f, 19.05f)
                curveTo(10.6f, 19.3f, 9.7f, 18.75f, 9.45f, 17.85f)
                lineTo(6.9f, 8.25f)
                curveTo(6.65f, 7.35f, 7.2f, 6.45f, 8.1f, 6.2f)
                close()
            }
            // Sweeping rotation arc around device
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.6f, 13.8f)
                curveTo(3.4f, 16.9f, 5.3f, 19.6f, 8.3f, 20.6f)
                moveTo(20.4f, 10.2f)
                curveTo(20.6f, 7.1f, 18.7f, 4.4f, 15.7f, 3.4f)
            }
            // Arrowheads
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.7f, 3.4f)
                lineTo(17.9f, 2.7f)
                moveTo(15.7f, 3.4f)
                lineTo(16.7f, 5.5f)
                moveTo(8.3f, 20.6f)
                lineTo(6.1f, 21.3f)
                moveTo(8.3f, 20.6f)
                lineTo(7.3f, 18.5f)
            }
        }.build()
    }

    val Tafsir: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafTafsir",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Left folio of open book
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 6.4f)
                curveTo(10.0f, 5.1f, 7.2f, 4.8f, 3.8f, 5.4f)
                curveTo(3.2f, 5.5f, 2.8f, 6.0f, 2.8f, 6.6f)
                lineTo(2.8f, 17.5f)
                curveTo(2.8f, 18.1f, 3.3f, 18.6f, 3.9f, 18.5f)
                curveTo(7.1f, 18.0f, 9.8f, 18.3f, 12.0f, 19.6f)
            }
            // Right folio of open book
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 6.4f)
                curveTo(14.0f, 5.1f, 16.8f, 4.8f, 20.2f, 5.4f)
                curveTo(20.8f, 5.5f, 21.2f, 6.0f, 21.2f, 6.6f)
                lineTo(21.2f, 17.5f)
                curveTo(21.2f, 18.1f, 20.7f, 18.6f, 20.1f, 18.5f)
                curveTo(16.9f, 18.0f, 14.2f, 18.3f, 12.0f, 19.6f)
                lineTo(12.0f, 6.4f)
            }
            // Refined commentary lines inside both pages
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.25f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.6f, 9.4f)
                lineTo(9.4f, 9.4f)
                moveTo(5.6f, 12.4f)
                lineTo(9.4f, 12.4f)
                moveTo(14.6f, 9.4f)
                lineTo(18.4f, 9.4f)
                moveTo(14.6f, 12.4f)
                lineTo(17.5f, 12.4f)
            }
        }.build()
    }

    val GoToGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafGoToGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top-left page tile
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 5.5f)
                curveTo(4.0f, 4.67f, 4.67f, 4.0f, 5.5f, 4.0f)
                lineTo(9.3f, 4.0f)
                curveTo(10.13f, 4.0f, 10.8f, 4.67f, 10.8f, 5.5f)
                lineTo(10.8f, 9.3f)
                curveTo(10.8f, 10.13f, 10.13f, 10.8f, 9.3f, 10.8f)
                lineTo(5.5f, 10.8f)
                curveTo(4.67f, 10.8f, 4.0f, 10.13f, 4.0f, 9.3f)
                close()
            }
            // Top-right page tile (subtle filled accent dot inside for "current page")
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.2f, 5.5f)
                curveTo(13.2f, 4.67f, 13.87f, 4.0f, 14.7f, 4.0f)
                lineTo(18.5f, 4.0f)
                curveTo(19.33f, 4.0f, 20.0f, 4.67f, 20.0f, 5.5f)
                lineTo(20.0f, 9.3f)
                curveTo(20.0f, 10.13f, 19.33f, 10.8f, 18.5f, 10.8f)
                lineTo(14.7f, 10.8f)
                curveTo(13.87f, 10.8f, 13.2f, 10.13f, 13.2f, 9.3f)
                close()
            }
            path(fill = strokeBrush) {
                moveTo(16.6f, 6.2f)
                curveTo(17.26f, 6.2f, 17.8f, 6.74f, 17.8f, 7.4f)
                curveTo(17.8f, 8.06f, 17.26f, 8.6f, 16.6f, 8.6f)
                curveTo(15.94f, 8.6f, 15.4f, 8.06f, 15.4f, 7.4f)
                curveTo(15.4f, 6.74f, 15.94f, 6.2f, 16.6f, 6.2f)
                close()
            }
            // Bottom-left page tile
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 14.7f)
                curveTo(4.0f, 13.87f, 4.67f, 13.2f, 5.5f, 13.2f)
                lineTo(9.3f, 13.2f)
                curveTo(10.13f, 13.2f, 10.8f, 13.87f, 10.8f, 14.7f)
                lineTo(10.8f, 18.5f)
                curveTo(10.8f, 19.33f, 10.13f, 20.0f, 9.3f, 20.0f)
                lineTo(5.5f, 20.0f)
                curveTo(4.67f, 20.0f, 4.0f, 19.33f, 4.0f, 18.5f)
                close()
            }
            // Bottom-right page tile
            path(
                stroke = strokeBrush,
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.2f, 14.7f)
                curveTo(13.2f, 13.87f, 13.87f, 13.2f, 14.7f, 13.2f)
                lineTo(18.5f, 13.2f)
                curveTo(19.33f, 13.2f, 20.0f, 13.87f, 20.0f, 14.7f)
                lineTo(20.0f, 18.5f)
                curveTo(20.0f, 19.33f, 19.33f, 20.0f, 18.5f, 20.0f)
                lineTo(14.7f, 20.0f)
                curveTo(13.87f, 20.0f, 13.2f, 19.33f, 13.2f, 18.5f)
                close()
            }
        }.build()
    }

    val MoreDots: ImageVector by lazy {
        ImageVector.Builder(
            name = "MushafMoreDots",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            listOf(5.8f, 12.0f, 18.2f).forEach { cx ->
                path(
                    stroke = strokeBrush,
                    strokeLineWidth = 1.65f
                ) {
                    moveTo(cx, 10.15f)
                    curveTo(cx + 1.02f, 10.15f, cx + 1.85f, 10.98f, cx + 1.85f, 12.0f)
                    curveTo(cx + 1.85f, 13.02f, cx + 1.02f, 13.85f, cx, 13.85f)
                    curveTo(cx - 1.02f, 13.85f, cx - 1.85f, 13.02f, cx - 1.85f, 12.0f)
                    curveTo(cx - 1.85f, 10.98f, cx - 1.02f, 10.15f, cx, 10.15f)
                    close()
                }
            }
        }.build()
    }
}
