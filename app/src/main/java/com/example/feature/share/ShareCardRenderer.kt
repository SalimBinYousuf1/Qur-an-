package com.example.feature.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

object ShareCardRenderer {

    private val ARABIC_OR_URDU_REGEX = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    fun containsArabicOrUrdu(text: String): Boolean = ARABIC_OR_URDU_REGEX.containsMatchIn(text)

    fun sharePlainText(context: Context, text: String, title: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (!title.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun renderShareCardBitmap(
        context: Context,
        data: ShareContentData,
        background: ShareCardBackground,
        englishFont: ShareEnglishFont,
        widthPx: Int = 1080
    ): Bitmap {
        val amiriRegular = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
        val amiriBold = runCatching { ResourcesCompat.getFont(context, R.font.amiri_bold) }.getOrNull() ?: amiriRegular
        val interFont = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.SANS_SERIF
        val englishTypeface = when (englishFont) {
            ShareEnglishFont.INTER -> interFont
            ShareEnglishFont.SERIF -> runCatching { ResourcesCompat.getFont(context, R.font.noto_serif) }.getOrNull() ?: Typeface.SERIF
            ShareEnglishFont.CRIMSON -> runCatching { ResourcesCompat.getFont(context, R.font.crimson_pro) }.getOrNull() ?: Typeface.SERIF
        }

        val padX = (widthPx * 0.088f).toInt()
        val padTop = (widthPx * 0.095f).toInt()
        val contentWidth = (widthPx - padX * 2).coerceAtLeast(320)

        val arabicText = data.arabicText.trim()
        val translationText = data.translationText.trim()
        val urduText = data.urduText.trim()
        val refText = data.reference.trim()
        val pageLabel = data.pageLabel.trim()

        // Dynamic scale based on content length so short ayahs feel airy and long ones remain clean & legible
        val totalChars = arabicText.length + translationText.length + urduText.length
        val arabicSizePx = when {
            arabicText.length < 75 -> 68f
            arabicText.length < 180 -> 58f
            arabicText.length < 360 -> 49f
            else -> 42f
        }
        val translationIsRtl = containsArabicOrUrdu(translationText)
        val translationSizePx = when {
            translationIsRtl -> if (totalChars < 240) 46f else 39f
            translationText.length < 120 -> 38f
            translationText.length < 320 -> 33f
            else -> 29f
        }
        val urduSizePx = if (urduText.length < 180) 44f else 37f

        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriRegular
            textSize = arabicSizePx
            color = background.primaryInkHex
        }
        val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (translationIsRtl) amiriRegular else englishTypeface
            textSize = translationSizePx
            color = if (arabicText.isNotEmpty()) background.secondaryInkHex else background.primaryInkHex
        }
        val urduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriRegular
            textSize = urduSizePx
            color = background.secondaryInkHex
        }
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (containsArabicOrUrdu(refText)) amiriBold else interFont
            textSize = 27f
            color = background.secondaryInkHex
            letterSpacing = 0.02f
        }
        val stampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = interFont
            textSize = 25f
            color = background.stampBlueHex
            isFakeBoldText = true
            letterSpacing = 0.01f
        }

        val arabicLayout = if (arabicText.isNotEmpty()) {
            StaticLayout.Builder
                .obtain(arabicText, 0, arabicText.length, arabicPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.56f)
                .setIncludePad(true)
                .build()
        } else null

        val translationLayout = if (translationText.isNotEmpty()) {
            StaticLayout.Builder
                .obtain(translationText, 0, translationText.length, translationPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(
                    if (translationIsRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
                )
                .setLineSpacing(0f, if (translationIsRtl) 1.52f else 1.38f)
                .setIncludePad(true)
                .build()
        } else null

        val urduLayout = if (urduText.isNotEmpty()) {
            StaticLayout.Builder
                .obtain(urduText, 0, urduText.length, urduPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.54f)
                .setIncludePad(true)
                .build()
        } else null

        // Calculate clean compact height (curved edges, zero wasted vertical space)
        var bodyHeight = 0
        if (arabicLayout != null) bodyHeight += arabicLayout.height
        if (arabicLayout != null && (translationLayout != null || urduLayout != null)) bodyHeight += 42
        if (translationLayout != null) bodyHeight += translationLayout.height
        if (translationLayout != null && urduLayout != null) bodyHeight += 28
        if (urduLayout != null) bodyHeight += urduLayout.height

        val topOrnamentSpace = if (background == ShareCardBackground.STARS_MIDNIGHT) 86 else 52
        val masjidSpace = if (background == ShareCardBackground.MASJID) 150 else 0
        val footerHeight = 112
        val minHeight = 760
        val totalHeight = (padTop + topOrnamentSpace + bodyHeight + 68 + masjidSpace + footerHeight).coerceAtLeast(minHeight)

        val bitmap = Bitmap.createBitmap(widthPx, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Clip cleanly to curved outer edges
        val cornerRadius = 56f
        val cardRect = RectF(0f, 0f, widthPx.toFloat(), totalHeight.toFloat())
        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, totalHeight.toFloat(),
                background.topColorHex,
                background.bottomColorHex,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, bgPaint)

        // Subtle scene artwork for themed backgrounds
        when (background) {
            ShareCardBackground.STARS_MIDNIGHT -> drawStarsAndCrescent(canvas, widthPx.toFloat(), totalHeight.toFloat())
            ShareCardBackground.MASJID -> drawMinimalMasjidSilhouette(canvas, widthPx.toFloat(), totalHeight.toFloat())
            else -> Unit
        }

        // Ultra-subtle hairline inner border for tactile print polish
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = background.dividerHex
        }
        val innerRect = RectF(28f, 28f, widthPx - 28f, totalHeight - 28f)
        canvas.drawRoundRect(innerRect, 36f, 36f, framePaint)

        // Center body vertically inside available space above footer (+ Masjid silhouette)
        val bodyTopLimit = (padTop + topOrnamentSpace).toFloat()
        val bodyBottomLimit = (totalHeight - footerHeight - masjidSpace - 24).toFloat()
        val availSpace = (bodyBottomLimit - bodyTopLimit).coerceAtLeast(bodyHeight.toFloat())
        var cursorY = bodyTopLimit + (availSpace - bodyHeight) * 0.46f

        if (arabicLayout != null) {
            canvas.save()
            canvas.translate(padX.toFloat(), cursorY)
            arabicLayout.draw(canvas)
            canvas.restore()
            cursorY += arabicLayout.height.toFloat()
        }

        if (arabicLayout != null && (translationLayout != null || urduLayout != null)) {
            // Minimal hairline separator
            val lineY = cursorY + 21f
            val sepHalfW = 72f
            val cx = widthPx / 2f
            val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = background.dividerHex
                strokeWidth = 2.4f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(cx - sepHalfW, lineY, cx + sepHalfW, lineY, sepPaint)
            cursorY += 42f
        }

        if (translationLayout != null) {
            canvas.save()
            canvas.translate(padX.toFloat(), cursorY)
            translationLayout.draw(canvas)
            canvas.restore()
            cursorY += translationLayout.height.toFloat()
        }

        if (translationLayout != null && urduLayout != null) {
            cursorY += 28f
        }

        if (urduLayout != null) {
            canvas.save()
            canvas.translate(padX.toFloat(), cursorY)
            urduLayout.draw(canvas)
            canvas.restore()
        }

        // Bottom hairline + Reference + Blue Stamp ("Qur'an app : Salim Bin Yousuf")
        val footerTopY = totalHeight - footerHeight.toFloat()
        val footerRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = background.dividerHex
            strokeWidth = 1.6f
        }
        canvas.drawLine(padX.toFloat(), footerTopY, (widthPx - padX).toFloat(), footerTopY, footerRulePaint)

        // Left: Reference (and page label if present)
        val combinedRef = buildString {
            if (refText.isNotEmpty()) append(refText)
            if (pageLabel.isNotEmpty()) {
                if (isNotEmpty()) append("  •  ")
                append(pageLabel)
            }
        }
        if (combinedRef.isNotEmpty()) {
            val fmRef = refPaint.fontMetrics
            val refBaseY = footerTopY + 46f - (fmRef.ascent + fmRef.descent) / 2f
            refPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(combinedRef, widthPx / 2f, refBaseY, refPaint)
        }

        // Bottom page-number area: required small blue stamp
        val fmStamp = stampPaint.fontMetrics
        val stampY = (if (combinedRef.isNotEmpty()) footerTopY + 82f else footerTopY + 58f) -
            (fmStamp.ascent + fmStamp.descent) / 2f
        stampPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(SHARE_STAMP_TEXT, widthPx / 2f, stampY, stampPaint)

        canvas.restore()
        return bitmap
    }

    private fun drawStarsAndCrescent(canvas: Canvas, w: Float, h: Float) {
        val rng = Random(786)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(46) { i ->
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * (h * 0.88f)
            val radius = if (i % 7 == 0) rng.nextFloat() * 2.6f + 2.1f else rng.nextFloat() * 1.6f + 0.8f
            val alpha = if (i % 5 == 0) 210 else rng.nextInt(70, 165)
            starPaint.color = Color.argb(alpha, 232, 240, 255)
            if (i % 11 == 0) {
                val r = radius * 2.5f
                val path = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx + r * 0.25f, sy - r * 0.25f)
                    lineTo(sx + r, sy)
                    lineTo(sx + r * 0.25f, sy + r * 0.25f)
                    lineTo(sx, sy + r)
                    lineTo(sx - r * 0.25f, sy + r * 0.25f)
                    lineTo(sx - r, sy)
                    lineTo(sx - r * 0.25f, sy - r * 0.25f)
                    close()
                }
                canvas.drawPath(path, starPaint)
            } else {
                canvas.drawCircle(sx, sy, radius, starPaint)
            }
        }

        // Delicate crescent moon top-right
        val moonLayer = canvas.saveLayer(0f, 0f, w, h * 0.35f, null)
        val mx = w - 122f
        val my = 112f
        val mr = 34f
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 244, 233, 198)
        }
        canvas.drawCircle(mx, my, mr, moonPaint)
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        canvas.drawCircle(mx + 14f, my - 10f, mr * 0.84f, clearPaint)
        canvas.restoreToCount(moonLayer)
    }

    private fun drawMinimalMasjidSilhouette(canvas: Canvas, w: Float, h: Float) {
        val baseLine = h - 112f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, baseLine - 180f, 0f, baseLine,
                Color.argb(0, 212, 184, 114),
                Color.argb(38, 212, 184, 114),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, baseLine - 180f, w, baseLine, glowPaint)

        val silPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 7, 25, 21)
            style = Paint.Style.FILL
        }

        val cx = w / 2f
        val masjidPath = Path().apply {
            moveTo(0f, baseLine)
            lineTo(0f, baseLine - 26f)
            // Left minaret
            val lm = cx - 225f
            lineTo(lm - 16f, baseLine - 26f)
            lineTo(lm - 14f, baseLine - 126f)
            lineTo(lm, baseLine - 164f)
            lineTo(lm + 14f, baseLine - 126f)
            lineTo(lm + 16f, baseLine - 26f)
            // Left side dome
            lineTo(cx - 142f, baseLine - 26f)
            cubicTo(cx - 138f, baseLine - 78f, cx - 98f, baseLine - 82f, cx - 92f, baseLine - 26f)
            // Central grand dome
            lineTo(cx - 72f, baseLine - 26f)
            cubicTo(cx - 74f, baseLine - 112f, cx - 18f, baseLine - 136f, cx, baseLine - 152f)
            cubicTo(cx + 18f, baseLine - 136f, cx + 74f, baseLine - 112f, cx + 72f, baseLine - 26f)
            // Right side dome
            lineTo(cx + 92f, baseLine - 26f)
            cubicTo(cx + 98f, baseLine - 82f, cx + 138f, baseLine - 78f, cx + 142f, baseLine - 26f)
            // Right minaret
            val rm = cx + 225f
            lineTo(rm - 16f, baseLine - 26f)
            lineTo(rm - 14f, baseLine - 126f)
            lineTo(rm, baseLine - 164f)
            lineTo(rm + 14f, baseLine - 126f)
            lineTo(rm + 16f, baseLine - 26f)
            lineTo(w, baseLine - 26f)
            lineTo(w, baseLine)
            close()
        }
        canvas.drawPath(masjidPath, silPaint)

        // Subtle gold spire finials
        val finialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 224, 198, 132)
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, baseLine - 152f, cx, baseLine - 168f, finialPaint)
        canvas.drawLine(cx - 225f, baseLine - 164f, cx - 225f, baseLine - 178f, finialPaint)
        canvas.drawLine(cx + 225f, baseLine - 164f, cx + 225f, baseLine - 178f, finialPaint)
    }

    fun shareBitmapViaFileProvider(
        context: Context,
        bitmap: Bitmap,
        fileNameBase: String = "quran_card"
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        // Clean old temp share files gently
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60 * 1000L }
            ?.forEach { it.delete() }
        val safeName = fileNameBase.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "quran_card" }
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, SHARE_STAMP_TEXT)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Image").apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNameBase: String = "quran_card"
    ): Result<String> = runCatching {
        val safeName = fileNameBase.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "quran_card" }
        val displayName = "${safeName}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QuranApp")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create image file in Gallery.")

        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IllegalStateException("Failed to write PNG image.")
            }
            out.flush()
        } ?: throw IllegalStateException("Could not open Gallery output stream.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        "Saved to Pictures/QuranApp"
    }
}
