package com.example.data.quran

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.prefs.ArabicScript
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.ArabicNormalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Manages Ultra HD Mushaf PNG pages for ALL 3 Arabic scripts:
 * - UTHMANI: 1920x3106 Madani calligraphy PNGs from files.quran.app (bundled assets fallback)
 * - INDOPAK: 1440x2328 high-DPI Nastaliq/South Asian Mushaf PNG pages + tap hitboxes
 * - IMLAEI: 1440x2328 high-DPI Standard Modern Arabic Mushaf PNG pages + tap hitboxes
 */
class HdPageManager(private val context: Context) {

    companion object {
        const val TOTAL_PAGES = 604
        const val HD_PACK_ID = "hd_mushaf_pages"
        const val HD_PACK_ID_UTHMANI = "hd_mushaf_pages"
        const val HD_PACK_ID_INDOPAK = "hd_mushaf_indopak"
        const val HD_PACK_ID_IMLAEI = "hd_mushaf_imlaei"

        private const val MIN_VALID_PNG_BYTES = 4096L
        private const val PAGE_WIDTH_PX = 1440
        private const val PAGE_HEIGHT_PX = 2328

        fun packIdForScript(script: ArabicScript): String = when (script) {
            ArabicScript.INDOPAK -> HD_PACK_ID_INDOPAK
            ArabicScript.IMLAEI -> HD_PACK_ID_IMLAEI
            ArabicScript.UTHMANI -> HD_PACK_ID_UTHMANI
        }

        fun scriptForPackId(packId: String): ArabicScript? = when (packId) {
            HD_PACK_ID_INDOPAK -> ArabicScript.INDOPAK
            HD_PACK_ID_IMLAEI -> ArabicScript.IMLAEI
            HD_PACK_ID_UTHMANI -> ArabicScript.UTHMANI
            else -> null
        }

        fun hdPageUrl(page: Int): String =
            "https://files.quran.app/hafs/madani/width_1920/page${page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')}.png"

        fun hdPageFileName(page: Int): String =
            "page${page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')}.png"

        fun hasPngMagicHeader(bytes: ByteArray): Boolean =
            bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte() &&
                bytes[4] == 0x0D.toByte() &&
                bytes[5] == 0x0A.toByte() &&
                bytes[6] == 0x1A.toByte() &&
                bytes[7] == 0x0A.toByte()
        private const val SCRIPT_FONT_MARKER = ".amiri_font_v2"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()

    private val _cachedVersion = MutableStateFlow(0)
    val cachedVersion: StateFlow<Int> = _cachedVersion.asStateFlow()

    val hdDir: File
        get() = File(context.filesDir, "hd_pages").apply { mkdirs() }

    fun hdDirFor(script: ArabicScript): File {
        val dir = File(hdDir, script.id).apply { mkdirs() }
        if (script == ArabicScript.INDOPAK || script == ArabicScript.IMLAEI) {
            val marker = File(dir, SCRIPT_FONT_MARKER)
            if (!marker.exists()) {
                dir.listFiles { f ->
                    f.isFile && (f.name.endsWith(".png") || f.name.endsWith(".boxes.json"))
                }?.forEach { it.delete() }
                runCatching { marker.writeText("amiri", Charsets.UTF_8) }
            }
        }
        return dir
    }

    fun hdPageFile(page: Int, script: ArabicScript = ArabicScript.UTHMANI): File =
        File(hdDirFor(script), hdPageFileName(page))

    fun hdBoxFile(page: Int, script: ArabicScript): File =
        File(hdDirFor(script), "page${page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')}.boxes.json")

    private fun legacyUthmaniFile(page: Int): File =
        File(hdDir, hdPageFileName(page))

    fun cachedFileOrNull(page: Int, script: ArabicScript = ArabicScript.UTHMANI): File? {
        if (page !in 1..TOTAL_PAGES) return null
        val file = hdPageFile(page, script)
        if (file.exists() && file.length() >= MIN_VALID_PNG_BYTES) return file
        if (script == ArabicScript.UTHMANI) {
            val legacy = legacyUthmaniFile(page)
            if (legacy.exists() && legacy.length() >= MIN_VALID_PNG_BYTES) return legacy
        }
        return null
    }

    fun cachedBoxesOrNull(page: Int, script: ArabicScript): List<AyahBoxEntity>? {
        if (script == ArabicScript.UTHMANI || page !in 1..TOTAL_PAGES) return null
        val boxFile = hdBoxFile(page, script)
        if (!boxFile.exists() || boxFile.length() == 0L) return null
        return runCatching {
            val arr = JSONArray(boxFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AyahBoxEntity(
                            id = i + 1,
                            ayahGlobalIndex = o.getInt("g"),
                            page = page,
                            x = o.getDouble("x").toFloat(),
                            y = o.getDouble("y").toFloat(),
                            width = o.getDouble("w").toFloat(),
                            height = o.getDouble("h").toFloat()
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun cachedCount(script: ArabicScript = ArabicScript.UTHMANI): Int {
        val primaryCount = hdDirFor(script).listFiles { f ->
            f.isFile && f.name.endsWith(".png") && f.length() >= MIN_VALID_PNG_BYTES
        }?.size ?: 0
        if (script != ArabicScript.UTHMANI) return primaryCount
        val legacyCount = hdDir.listFiles { f ->
            f.isFile && f.name.endsWith(".png") && f.length() >= MIN_VALID_PNG_BYTES
        }?.size ?: 0
        return maxOf(primaryCount, legacyCount)
    }

    fun cachedSizeBytes(script: ArabicScript = ArabicScript.UTHMANI): Long {
        val dirBytes = hdDirFor(script).listFiles { f ->
            f.isFile && (f.name.endsWith(".png") || f.name.endsWith(".json"))
        }?.sumOf { it.length() } ?: 0L
        if (script != ArabicScript.UTHMANI) return dirBytes
        val legacyBytes = hdDir.listFiles { f ->
            f.isFile && f.name.endsWith(".png")
        }?.sumOf { it.length() } ?: 0L
        return dirBytes + legacyBytes
    }

    fun totalCachedSizeBytes(): Long =
        ArabicScript.entries.sumOf { cachedSizeBytes(it) }

    fun notifyCacheUpdated() {
        _cachedVersion.update { it + 1 }
    }

    fun ensurePageAndPrefetch(page: Int) {
        if (page !in 1..TOTAL_PAGES) return
        scope.launch {
            val targets = listOf(page, page + 1, page - 1, page + 2)
                .distinct()
                .filter { it in 1..TOTAL_PAGES }
            for (pg in targets) {
                if (cachedFileOrNull(pg, ArabicScript.UTHMANI) == null) {
                    downloadPageBlocking(pg)
                }
            }
        }
    }

    fun ensureScriptPageAndPrefetch(
        page: Int,
        script: ArabicScript,
        surahMap: Map<Int, SurahEntity>,
        fetchPageData: suspend (Int, ArabicScript) -> Pair<List<AyahEntity>, Map<Int, String>>
    ) {
        if (page !in 1..TOTAL_PAGES) return
        if (script == ArabicScript.UTHMANI) {
            ensurePageAndPrefetch(page)
            return
        }
        scope.launch {
            val targets = listOf(page, page + 1, page - 1)
                .distinct()
                .filter { it in 1..TOTAL_PAGES }
            for (pg in targets) {
                if (cachedFileOrNull(pg, script) == null) {
                    val (ayahs, scriptTexts) = runCatching { fetchPageData(pg, script) }.getOrNull() ?: continue
                    if (ayahs.isNotEmpty()) {
                        renderAndCacheScriptPageBlocking(
                            page = pg,
                            script = script,
                            ayahs = ayahs,
                            scriptTexts = scriptTexts,
                            surahMap = surahMap
                        )
                    }
                }
            }
        }
    }

    fun downloadPageBlocking(
        page: Int,
        registerCall: ((Call) -> Unit)? = null,
        unregisterCall: ((Call) -> Unit)? = null
    ): Boolean {
        if (page !in 1..TOTAL_PAGES) return false
        if (cachedFileOrNull(page, ArabicScript.UTHMANI) != null) return true
        val flightKey = "uthmani:$page"
        if (!inFlightKeys.add(flightKey)) return cachedFileOrNull(page, ArabicScript.UTHMANI) != null

        val destDir = hdDirFor(ArabicScript.UTHMANI)
        val dest = hdPageFile(page, ArabicScript.UTHMANI)
        val tmp = File(destDir, "${dest.name}.part")
        var call: Call? = null
        return try {
            destDir.mkdirs()
            val req = Request.Builder()
                .url(hdPageUrl(page))
                .header("Accept", "image/png,*/*")
                .build()
            call = client.newCall(req)
            registerCall?.invoke(call)
            call.execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                body.byteStream().use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val firstRead = input.read(buffer)
                    if (firstRead < 8 || !hasPngMagicHeader(buffer)) {
                        return false
                    }
                    FileOutputStream(tmp).use { out ->
                        out.write(buffer, 0, firstRead)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                        }
                        out.flush()
                    }
                }
                if (tmp.length() < MIN_VALID_PNG_BYTES) {
                    tmp.delete()
                    return false
                }
                if (dest.exists()) dest.delete()
                val renamed = tmp.renameTo(dest)
                if (renamed) {
                    notifyCacheUpdated()
                }
                renamed
            }
        } catch (_: Throwable) {
            tmp.delete()
            false
        } finally {
            call?.let { unregisterCall?.invoke(it) }
            inFlightKeys.remove(flightKey)
        }
    }

    private fun typefaceForScript(script: ArabicScript): Typeface {
        val fontRes = when (script) {
            ArabicScript.INDOPAK -> R.font.amiri
            ArabicScript.IMLAEI -> R.font.amiri
            ArabicScript.UTHMANI -> R.font.amiri_quran
        }
        return runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT
    }

    private fun latinTypeface(): Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.SANS_SERIF

    fun renderAndCacheScriptPageBlocking(
        page: Int,
        script: ArabicScript,
        ayahs: List<AyahEntity>,
        scriptTexts: Map<Int, String>,
        surahMap: Map<Int, SurahEntity>,
        forceRebuild: Boolean = false
    ): Boolean {
        if (page !in 1..TOTAL_PAGES || ayahs.isEmpty() || script == ArabicScript.UTHMANI) return false
        if (!forceRebuild && cachedFileOrNull(page, script) != null && cachedBoxesOrNull(page, script) != null) {
            return true
        }
        val flightKey = "${script.id}:$page"
        if (!inFlightKeys.add(flightKey)) {
            return cachedFileOrNull(page, script) != null
        }
        val destDir = hdDirFor(script)
        val destPng = hdPageFile(page, script)
        val tmpPng = File(destDir, "${destPng.name}.part")
        val destBoxes = hdBoxFile(page, script)

        return try {
            destDir.mkdirs()
            val w = PAGE_WIDTH_PX
            val h = PAGE_HEIGHT_PX
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Warm ivory archival Mushaf paper
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.rgb(252, 251, 247),
                        Color.rgb(251, 249, 243),
                        Color.rgb(249, 246, 239)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // Single crisp ornamental Mushaf frame (no stacked double borders)
            val pageFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.0f
                color = Color.argb(185, 174, 134, 44)
            }
            val pageFrameRect = RectF(42f, 44f, w - 42f, h - 44f)
            canvas.drawRoundRect(pageFrameRect, 18f, 18f, pageFramePaint)

            val arabicTf = typefaceForScript(script)
            val latinTf = latinTypeface()

            val inkColor = Color.rgb(22, 26, 23)
            val subInkColor = Color.rgb(92, 100, 94)
            val medallionColor = Color.rgb(154, 108, 24)
            val emeraldBannerInk = Color.rgb(18, 62, 46)

            // Header strip inside frame
            val headerSurah = ayahs.firstOrNull()?.let { surahMap[it.surahId] }
            val pageJuz = ayahs.firstOrNull()?.juz ?: ((page - 1) / 20 + 1).coerceIn(1, 30)
            val headerY = 104f
            val leftMargin = 82f
            val rightMargin = w - 82f
            val contentWidth = (rightMargin - leftMargin).toInt()

            val headerArabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = arabicTf
                textSize = 40f
                color = Color.argb(220, 22, 26, 23)
                textAlign = Paint.Align.RIGHT
            }
            headerSurah?.let {
                val surahLabel = ArabicDiacriticsHelper.formatForScript(it.nameArabic, script)
                canvas.drawText(surahLabel, rightMargin - 4f, headerY, headerArabicPaint)
            }

            val headerMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = latinTf
                textSize = 30f
                color = subInkColor
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("Page $page  •  Juz $pageJuz", leftMargin + 4f, headerY - 4f, headerMetaPaint)

            val headerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(95, 174, 134, 44)
                strokeWidth = 2f
            }
            canvas.drawLine(leftMargin, 126f, rightMargin, 126f, headerLinePaint)

            // Group verses into Surah sections
            data class Block(
                val surah: SurahEntity?,
                val showHeader: Boolean,
                val showBismillah: Boolean,
                val ayahs: List<AyahEntity>,
                val styledText: SpannableStringBuilder,
                val ranges: List<Triple<Int, Int, AyahEntity>>
            )

            val groupedBlocks = mutableListOf<List<AyahEntity>>()
            var currentList = mutableListOf<AyahEntity>()
            var currentSurahId = ayahs.first().surahId
            for (a in ayahs) {
                if ((a.number == 1 || a.surahId != currentSurahId) && currentList.isNotEmpty()) {
                    groupedBlocks.add(currentList)
                    currentList = mutableListOf()
                }
                currentSurahId = a.surahId
                currentList.add(a)
            }
            if (currentList.isNotEmpty()) groupedBlocks.add(currentList)

            val blocks = groupedBlocks.map { list ->
                val first = list.first()
                val showHeader = first.number == 1
                val showBismillah = showHeader && first.surahId != 1 && first.surahId != 9
                val ranges = ArrayList<Triple<Int, Int, AyahEntity>>(list.size)
                val ssb = SpannableStringBuilder()
                list.forEachIndexed { idx, ayah ->
                    val start = ssb.length
                    val rawText = scriptTexts[ayah.globalIndex]
                        ?.takeIf { it.isNotBlank() }
                        ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
                    ssb.append(rawText)
                    val endNum = ArabicNormalizer.toArabicIndic(ayah.number)
                    val marker = "\u00A0\uFD3F$endNum\uFD3E"
                    val markerStart = ssb.length
                    ssb.append(marker)
                    ssb.setSpan(
                        ForegroundColorSpan(medallionColor),
                        markerStart,
                        ssb.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    val end = ssb.length
                    ranges.add(Triple(start, end, ayah))
                    if (idx < list.lastIndex) ssb.append(" ")
                }
                Block(
                    surah = surahMap[first.surahId],
                    showHeader = showHeader,
                    showBismillah = showBismillah,
                    ayahs = list,
                    styledText = ssb,
                    ranges = ranges
                )
            }

            val bodyTop = 148f
            val bodyBottom = h - 78f
            val bodyBudget = bodyBottom - bodyTop
            val bannerHeight = 98f
            val bismillahHeight = 68f
            val blockGap = 18f

            val fixedOverhead = blocks.sumOf { blk ->
                (if (blk.showHeader) (bannerHeight + 16f).toDouble() else 0.0) +
                    (if (blk.showBismillah) (bismillahHeight + 10f).toDouble() else 0.0)
            }.toFloat() + (blocks.size - 1).coerceAtLeast(0) * blockGap

            val verseHeightBudget = (bodyBudget - fixedOverhead).coerceAtLeast(bodyBudget * 0.45f)

            fun measureLayoutForSize(block: Block, textSizePx: Float): StaticLayout {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = arabicTf
                    textSize = textSizePx
                    color = inkColor
                }
                val align = if (page <= 2 || block.ayahs.size <= 3) {
                    Layout.Alignment.ALIGN_CENTER
                } else {
                    Layout.Alignment.ALIGN_NORMAL
                }
                val lineMult = if (script == ArabicScript.INDOPAK) 1.54f else 1.48f
                return StaticLayout.Builder
                    .obtain(block.styledText, 0, block.styledText.length, tp, contentWidth)
                    .setAlignment(align)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setLineSpacing(0f, lineMult)
                    .setIncludePad(true)
                    .build()
            }

            // Binary-search crisp optimal text size to fill page balanced & comfortably
            var lo = if (script == ArabicScript.INDOPAK) 38f else 34f
            var hi = if (script == ArabicScript.INDOPAK) 82f else 74f
            var bestSize = lo
            repeat(10) {
                val mid = (lo + hi) / 2f
                val totalH = blocks.sumOf { measureLayoutForSize(it, mid).height }.toFloat()
                if (totalH <= verseHeightBudget) {
                    bestSize = mid
                    lo = mid
                } else {
                    hi = mid
                }
            }
            val finalSize = (bestSize - 0.8f).coerceAtLeast(if (script == ArabicScript.INDOPAK) 38f else 34f)
            val measuredLayouts = blocks.map { measureLayoutForSize(it, finalSize) }

            val totalRenderedH = fixedOverhead + measuredLayouts.sumOf { it.height }.toFloat()
            var cursorY = bodyTop + ((bodyBudget - totalRenderedH).coerceAtLeast(0f) * if (page <= 2) 0.42f else 0.16f)

            val bannerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(236, 245, 239)
            }
            val bannerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f
                color = Color.argb(200, 174, 134, 44)
            }
            val bannerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = arabicTf
                textSize = 46f
                color = emeraldBannerInk
                textAlign = Paint.Align.CENTER
            }
            val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = arabicTf
                textSize = (finalSize * 0.90f).coerceIn(38f, 58f)
                color = inkColor
                textAlign = Paint.Align.CENTER
            }
            val bismillahText = ArabicDiacriticsHelper.bismillahForScript(script)

            val collectedBoxes = JSONArray()

            blocks.forEachIndexed { idx, blk ->
                if (blk.showHeader && blk.surah != null) {
                    val bRect = RectF(leftMargin, cursorY, rightMargin, cursorY + bannerHeight)
                    canvas.drawRoundRect(bRect, 18f, 18f, bannerFill)
                    canvas.drawRoundRect(bRect, 18f, 18f, bannerBorderPaint)
                    // Subtle diamond ornaments left & right inside banner
                    val cy = bRect.centerY()
                    val diamondPath = Path().apply {
                        moveTo(leftMargin + 36f, cy - 10f)
                        lineTo(leftMargin + 46f, cy)
                        lineTo(leftMargin + 36f, cy + 10f)
                        lineTo(leftMargin + 26f, cy)
                        close()
                        moveTo(rightMargin - 36f, cy - 10f)
                        lineTo(rightMargin - 26f, cy)
                        lineTo(rightMargin - 36f, cy + 10f)
                        lineTo(rightMargin - 46f, cy)
                        close()
                    }
                    canvas.drawPath(diamondPath, bannerBorderPaint)

                    val sName = ArabicDiacriticsHelper.formatForScript(blk.surah.nameArabic, script)
                    val titleStr = "سُورَةُ $sName"
                    val fm = bannerTextPaint.fontMetrics
                    val baseline = bRect.centerY() - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(titleStr, bRect.centerX(), baseline, bannerTextPaint)
                    cursorY += bannerHeight + 16f
                }

                if (blk.showBismillah) {
                    val fm = bismillahPaint.fontMetrics
                    val baseline = cursorY + (bismillahHeight - (fm.ascent + fm.descent)) / 2f
                    canvas.drawText(bismillahText, w / 2f, baseline, bismillahPaint)
                    cursorY += bismillahHeight + 10f
                }

                val layout = measuredLayouts[idx]
                canvas.save()
                canvas.translate(leftMargin, cursorY)
                layout.draw(canvas)
                canvas.restore()

                // Record tight ink-centered normalized Ayah bounding boxes for interactive tap & follow highlighter
                val tpFm = layout.paint.fontMetrics
                val selPath = Path()
                val selBounds = RectF()
                for ((start, end, ayah) in blk.ranges) {
                    if (end <= start) continue
                    val safeStart = start.coerceIn(0, (blk.styledText.length - 1).coerceAtLeast(0))
                    val safeEnd = (end - 1).coerceIn(safeStart, (blk.styledText.length - 1).coerceAtLeast(safeStart))
                    val startLine = layout.getLineForOffset(safeStart)
                    val endLine = layout.getLineForOffset(safeEnd)
                    for (line in startLine..endLine) {
                        val lineStart = layout.getLineStart(line)
                        val lineEnd = layout.getLineEnd(line)
                        var segStart = maxOf(start, lineStart)
                        var segEnd = minOf(end, lineEnd)
                        while (segStart < segEnd && blk.styledText[segStart].isWhitespace()) segStart++
                        while (segEnd > segStart && blk.styledText[segEnd - 1].isWhitespace()) segEnd--
                        if (segEnd <= segStart) continue

                        selPath.reset()
                        layout.getSelectionPath(segStart, segEnd, selPath)
                        selPath.computeBounds(selBounds, true)

                        var segLeft = selBounds.left.coerceIn(0f, contentWidth.toFloat())
                        var segRight = selBounds.right.coerceIn(0f, contentWidth.toFloat())
                        if (segRight - segLeft < 12f) {
                            val lastChar = (segEnd - 1).coerceIn(segStart, blk.styledText.length - 1)
                            val h0 = layout.getPrimaryHorizontal(segStart)
                            val h1 = layout.getPrimaryHorizontal(lastChar)
                            segLeft = minOf(h0, h1).coerceIn(0f, contentWidth.toFloat())
                            segRight = maxOf(h0, h1).coerceIn(0f, contentWidth.toFloat())
                        }
                        val lineBoundLeft = layout.getLineLeft(line).coerceAtLeast(0f)
                        val lineBoundRight = layout.getLineRight(line).coerceAtMost(contentWidth.toFloat())
                        segLeft = maxOf(segLeft, lineBoundLeft)
                        segRight = minOf(segRight, lineBoundRight)

                        val baseline = cursorY + layout.getLineBaseline(line).toFloat()
                        val lineTopMax = cursorY + layout.getLineTop(line).toFloat()
                        val lineBottomMax = cursorY + layout.getLineBottom(line).toFloat()
                        val inkTop = (baseline + tpFm.ascent * 0.96f - 4f).coerceAtLeast(lineTopMax)
                        val inkBottom = (baseline + tpFm.descent * 1.05f + 4f).coerceAtMost(lineBottomMax)

                        val boxWidthPx = (segRight - segLeft).coerceAtLeast(36f)
                        val boxHeightPx = (inkBottom - inkTop).coerceAtLeast(24f)
                        val boxJson = JSONObject()
                            .put("g", ayah.globalIndex)
                            .put("l", line + 1)
                            .put("x", ((leftMargin + segLeft) / w.toFloat()).coerceIn(0f, 1f))
                            .put("y", (inkTop / h.toFloat()).coerceIn(0f, 1f))
                            .put("w", (boxWidthPx / w.toFloat()).coerceIn(0.02f, 1f))
                            .put("h", (boxHeightPx / h.toFloat()).coerceIn(0.01f, 0.4f))
                        collectedBoxes.put(boxJson)
                    }
                }

                cursorY += layout.height.toFloat() + blockGap
            }

            FileOutputStream(tmpPng).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            bitmap.recycle()

            if (tmpPng.length() < MIN_VALID_PNG_BYTES) {
                tmpPng.delete()
                return false
            }
            if (destPng.exists()) destPng.delete()
            val ok = tmpPng.renameTo(destPng)
            if (ok) {
                destBoxes.writeText(collectedBoxes.toString(), Charsets.UTF_8)
                notifyCacheUpdated()
            }
            ok
        } catch (_: Throwable) {
            tmpPng.delete()
            false
        } finally {
            inFlightKeys.remove(flightKey)
        }
    }

    fun clearScript(script: ArabicScript) {
        runCatching {
            hdDirFor(script).deleteRecursively()
            hdDirFor(script).mkdirs()
            if (script == ArabicScript.UTHMANI) {
                hdDir.listFiles { f -> f.isFile && f.name.endsWith(".png") }?.forEach { it.delete() }
            }
        }
        notifyCacheUpdated()
    }

    fun clearAll() {
        runCatching {
            hdDir.deleteRecursively()
            hdDir.mkdirs()
        }
        notifyCacheUpdated()
    }
}
