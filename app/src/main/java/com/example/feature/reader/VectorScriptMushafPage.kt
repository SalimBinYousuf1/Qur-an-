package com.example.feature.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.ArabicScript
import com.example.data.quran.AyahEntity
import com.example.data.quran.SurahEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.ArabicNormalizer
import com.example.ui.theme.AyahHighlightColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PaperLight
import com.example.ui.theme.QuranTypographyTokens
import kotlin.math.ceil

internal data class AyahCharRange(
    val start: Int,
    val end: Int,
    val ayah: AyahEntity
)

private data class MushafVerseBlock(
    val surah: SurahEntity?,
    val showHeader: Boolean,
    val showBismillah: Boolean,
    val ayahs: List<AyahEntity>
)

internal data class MeasuredTextBlockLayout(
    val coords: LayoutCoordinates,
    val layoutResult: TextLayoutResult,
    val ranges: List<AyahCharRange>
)

internal class ScriptMushafHitTester {
    var rootCoords: LayoutCoordinates? = null
    val blockLayouts = mutableStateMapOf<Int, MeasuredTextBlockLayout>()

    fun findAyahAtRootOffset(localInMushafBox: Offset): AyahEntity? {
        val root = rootCoords ?: return null
        if (!root.isAttached) return null
        for ((_, block) in blockLayouts) {
            if (!block.coords.isAttached) continue
            val blockTopLeft = root.localPositionOf(block.coords, Offset.Zero)
            val rel = localInMushafBox - blockTopLeft
            val boxSize = block.coords.size
            if (rel.x < -24f || rel.y < -12f || rel.x > boxSize.width + 24f || rel.y > boxSize.height + 12f) {
                continue
            }
            val clamped = Offset(
                x = rel.x.coerceIn(0f, (boxSize.width - 1).coerceAtLeast(0).toFloat()),
                y = rel.y.coerceIn(0f, (boxSize.height - 1).coerceAtLeast(0).toFloat())
            )
            val charIdx = block.layoutResult.getOffsetForPosition(clamped)
            val hit = block.ranges.firstOrNull { charIdx in it.start..it.end }
            if (hit != null) return hit.ayah
        }
        return null
    }
}

@Composable
internal fun VectorScriptMushafPage(
    page: Int,
    script: ArabicScript,
    ayahs: List<AyahEntity>,
    scriptTexts: Map<Int, String>,
    allSurahs: List<SurahEntity>,
    highlightedAyahGlobal: Int?,
    isNight: Boolean,
    isArabicUi: Boolean,
    hitTester: ScriptMushafHitTester,
    isZoomed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val surahMap = remember(allSurahs) { allSurahs.associateBy { it.id } }
    val paperBg = if (isNight) Color(0xFF1A1E26) else PaperLight
    val inkColor = if (isNight) Color(0xFFECEFF4) else Color(0xFF161B17)
    val subInkColor = if (isNight) Color(0xFF9EA6B8) else Color(0xFF5D655E)
    val medallionColor = if (isNight) Color(0xFFD8AF58) else Color(0xFF9A6F1E)
    val bannerBg = if (isNight) Color(0xFF232934) else Color(0xFFECF5EF)
    val bannerBorder = if (isNight) GoldAccent.copy(alpha = 0.50f) else GoldAccent.copy(alpha = 0.78f)
    val dividerColor = if (isNight) GoldAccent.copy(alpha = 0.28f) else GoldAccent.copy(alpha = 0.42f)

    val blocks = remember(ayahs, surahMap) {
        if (ayahs.isEmpty()) {
            emptyList()
        } else {
            val out = ArrayList<MushafVerseBlock>()
            var currentAyahs = ArrayList<AyahEntity>()
            var currentSurahId = ayahs.first().surahId
            var currentShowHeader = ayahs.first().number == 1
            var currentShowBismillah = currentShowHeader && currentSurahId != 1 && currentSurahId != 9

            for (a in ayahs) {
                if (a.number == 1 && currentAyahs.isNotEmpty()) {
                    out.add(
                        MushafVerseBlock(
                            surah = surahMap[currentSurahId],
                            showHeader = currentShowHeader,
                            showBismillah = currentShowBismillah,
                            ayahs = currentAyahs
                        )
                    )
                    currentAyahs = ArrayList()
                    currentSurahId = a.surahId
                    currentShowHeader = true
                    currentShowBismillah = a.surahId != 1 && a.surahId != 9
                } else if (a.surahId != currentSurahId && currentAyahs.isNotEmpty()) {
                    out.add(
                        MushafVerseBlock(
                            surah = surahMap[currentSurahId],
                            showHeader = currentShowHeader,
                            showBismillah = currentShowBismillah,
                            ayahs = currentAyahs
                        )
                    )
                    currentAyahs = ArrayList()
                    currentSurahId = a.surahId
                    currentShowHeader = a.number == 1
                    currentShowBismillah = currentShowHeader && a.surahId != 1 && a.surahId != 9
                }
                currentAyahs.add(a)
            }
            if (currentAyahs.isNotEmpty()) {
                out.add(
                    MushafVerseBlock(
                        surah = surahMap[currentSurahId],
                        showHeader = currentShowHeader,
                        showBismillah = currentShowBismillah,
                        ayahs = currentAyahs
                    )
                )
            }
            out
        }
    }

    val builtBlocks = remember(blocks, scriptTexts, script, medallionColor) {
        blocks.map { block ->
            val ranges = ArrayList<AyahCharRange>(block.ayahs.size)
            val annotated = buildAnnotatedString {
                block.ayahs.forEachIndexed { idx, ayah ->
                    val start = length
                    val raw = scriptTexts[ayah.globalIndex]
                        ?: ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, script)
                    append(raw)
                    val endNum = ArabicNormalizer.toArabicIndic(ayah.number)
                    append("\u00A0")
                    withStyle(
                        SpanStyle(
                            color = medallionColor,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append("\uFD3F$endNum\uFD3E")
                    }
                    val end = length
                    ranges.add(AyahCharRange(start, end, ayah))
                    if (idx < block.ayahs.lastIndex) {
                        append(" ")
                    }
                }
            }
            Triple(block, annotated, ranges)
        }
    }

    val headerSurah = remember(ayahs, surahMap) {
        ayahs.firstOrNull()?.let { surahMap[it.surahId] }
    }
    val pageJuz = ayahs.firstOrNull()?.juz ?: ((page - 1) / 20 + 1).coerceIn(1, 30)
    val bismillahText = remember(script) { ArabicDiacriticsHelper.bismillahForScript(script) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(paperBg)
                .then(
                    if (isZoomed) {
                        Modifier
                    } else {
                        Modifier
                            .padding(6.dp)
                            .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    }
                )
                .onGloballyPositioned { hitTester.rootCoords = it }
        ) {
            val density = LocalDensity.current
            val textMeasurer = rememberTextMeasurer()
            val horizontalPad = if (maxWidth > 480.dp) 18.dp else 13.dp
            val verticalPad = if (maxHeight > 600.dp) 10.dp else 6.dp
            val headerStripHeight = 26.dp
            val maxTextWidthPx = with(density) { (maxWidth - horizontalPad * 2).toPx().toInt().coerceAtLeast(120) }
            val availableHeightPx = with(density) { (maxHeight - verticalPad * 2 - headerStripHeight - 6.dp).toPx() }
            val surahBannerOverheadPx = with(density) { 46.dp.toPx() }
            val bismillahOverheadPx = with(density) { 30.dp.toPx() }
            val blockSpacingPx = with(density) { 6.dp.toPx() }

            val fittedFontSp = remember(
                builtBlocks,
                script,
                maxTextWidthPx,
                availableHeightPx
            ) {
                if (builtBlocks.isEmpty() || availableHeightPx <= 100f) {
                    18f
                } else {
                    val fixedOverheadPx = builtBlocks.sumOf { (blk, _, _) ->
                        var h = 0.0
                        if (blk.showHeader) h += surahBannerOverheadPx
                        if (blk.showBismillah) h += bismillahOverheadPx
                        h
                    }.toFloat() + (builtBlocks.size - 1).coerceAtLeast(0) * blockSpacingPx
                    val budgetForVerses = (availableHeightPx - fixedOverheadPx).coerceAtLeast(availableHeightPx * 0.45f)

                    var lo = if (script == ArabicScript.INDOPAK) 13.5f else 12.5f
                    var hi = if (script == ArabicScript.INDOPAK) 29f else 26f
                    var best = lo
                    repeat(9) {
                        val mid = (lo + hi) / 2f
                        val style = QuranTypographyTokens.mushafPageText(mid, script)
                        var measuredSum = 0f
                        for ((_, annotated, _) in builtBlocks) {
                            val result = textMeasurer.measure(
                                text = annotated,
                                style = style,
                                constraints = Constraints(maxWidth = maxTextWidthPx)
                            )
                            measuredSum += result.size.height.toFloat()
                        }
                        if (measuredSum <= budgetForVerses) {
                            best = mid
                            lo = mid
                        } else {
                            hi = mid
                        }
                    }
                    // Nudge slightly down by 0.25sp so diacritics never touch bottom edge
                    (best - 0.25f).coerceAtLeast(if (script == ArabicScript.INDOPAK) 13.5f else 12.5f)
                }
            }

            val verseTextStyle = QuranTypographyTokens.mushafPageText(fittedFontSp, script)
            val needsScroll = remember(builtBlocks, verseTextStyle, maxTextWidthPx, availableHeightPx) {
                val fixedOverhead = builtBlocks.sumOf { (blk, _, _) ->
                    var h = 0.0
                    if (blk.showHeader) h += surahBannerOverheadPx
                    if (blk.showBismillah) h += bismillahOverheadPx
                    h
                }.toFloat()
                val textSum = builtBlocks.sumOf { (_, annotated, _) ->
                    textMeasurer.measure(
                        text = annotated,
                        style = verseTextStyle,
                        constraints = Constraints(maxWidth = maxTextWidthPx)
                    ).size.height
                }.toFloat()
                (fixedOverhead + textSum) > availableHeightPx * 1.01f
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = verticalPad)
            ) {
                // Compact Mushaf top running header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerStripHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = headerSurah?.let {
                            ArabicDiacriticsHelper.formatForScript(it.nameArabic, script)
                        } ?: "",
                        style = QuranTypographyTokens.arabicListName(script).copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        ),
                        color = inkColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatNumber(page, isArabicUi)}  •  ${
                            if (isArabicUi) "الجزء ${formatNumber(pageJuz, true)}"
                            else "Juz $pageJuz"
                        }",
                        style = QuranTypographyTokens.Caption.copy(fontSize = 11.5.sp),
                        color = subInkColor,
                        maxLines = 1
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                Spacer(modifier = Modifier.height(5.dp))

                val bodyModifier = if (needsScroll) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                }

                Column(
                    modifier = bodyModifier,
                    verticalArrangement = if (builtBlocks.size == 1 && !builtBlocks.first().first.showHeader && !needsScroll) {
                        Arrangement.Center
                    } else {
                        Arrangement.spacedBy(5.dp)
                    }
                ) {
                    builtBlocks.forEachIndexed { blockIdx, (block, annotated, ranges) ->
                        if (block.showHeader && block.surah != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bannerBg,
                                border = BorderStroke(0.9.dp, bannerBorder),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (isArabicUi) {
                                            "سُورَةُ ${ArabicDiacriticsHelper.formatForScript(block.surah.nameArabic, script)}"
                                        } else {
                                            "سُورَةُ ${ArabicDiacriticsHelper.formatForScript(block.surah.nameArabic, script)}  •  ${block.surah.nameTransliteration}"
                                        },
                                        style = QuranTypographyTokens.arabicListName(script).copy(
                                            fontSize = 17.sp,
                                            lineHeight = 24.sp
                                        ),
                                        color = if (isNight) Color(0xFFECF3EE) else Color(0xFF132E21),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (block.showBismillah) {
                            Text(
                                text = bismillahText,
                                style = QuranTypographyTokens.mushafPageText(
                                    sizeSp = (fittedFontSp * 0.92f).coerceIn(13f, 22f),
                                    script = script
                                ),
                                color = inkColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.dp)
                            )
                        }

                        var textLayoutResult by remember(page, script, blockIdx, annotated) {
                            mutableStateOf<TextLayoutResult?>(null)
                        }
                        val highlightedRange = remember(highlightedAyahGlobal, ranges) {
                            highlightedAyahGlobal?.let { target ->
                                ranges.firstOrNull { it.ayah.globalIndex == target }
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (highlightedRange != null && textLayoutResult != null) {
                                val layout = textLayoutResult!!
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val safeStart = highlightedRange.start.coerceIn(0, (annotated.length - 1).coerceAtLeast(0))
                                    val safeEnd = (highlightedRange.end - 1).coerceIn(safeStart, (annotated.length - 1).coerceAtLeast(safeStart))
                                    val startLine = layout.getLineForOffset(safeStart)
                                    val endLine = layout.getLineForOffset(safeEnd)
                                    for (line in startLine..endLine) {
                                        val lineStart = layout.getLineStart(line)
                                        val lineEnd = layout.getLineEnd(line)
                                        var segStart = maxOf(highlightedRange.start, lineStart)
                                        var segEnd = minOf(highlightedRange.end, lineEnd)
                                        while (segStart < segEnd && annotated[segStart].isWhitespace()) segStart++
                                        while (segEnd > segStart && annotated[segEnd - 1].isWhitespace()) segEnd--
                                        if (segEnd <= segStart) continue

                                        var minLeft = Float.POSITIVE_INFINITY
                                        var maxRight = Float.NEGATIVE_INFINITY
                                        for (chIdx in segStart until segEnd) {
                                            val box = layout.getBoundingBox(chIdx)
                                            if (box.right > box.left) {
                                                if (box.left < minLeft) minLeft = box.left
                                                if (box.right > maxRight) maxRight = box.right
                                            }
                                        }
                                        if (!minLeft.isFinite() || !maxRight.isFinite() || maxRight <= minLeft) {
                                            val lastChar = (segEnd - 1).coerceIn(segStart, annotated.length - 1)
                                            val h0 = layout.getHorizontalPosition(segStart, true)
                                            val h1 = layout.getHorizontalPosition(lastChar, false)
                                            minLeft = minOf(h0, h1)
                                            maxRight = maxOf(h0, h1)
                                        }
                                        val left = minLeft.coerceIn(layout.getLineLeft(line), size.width)
                                        val right = maxRight.coerceIn(left, minOf(layout.getLineRight(line), size.width))

                                        val lineTop = layout.getLineTop(line)
                                        val lineBottom = layout.getLineBottom(line)
                                        val baseline = layout.getLineBaseline(line)
                                        val ascentSpan = (baseline - lineTop).coerceAtLeast(8f)
                                        val inkTop = (baseline - ascentSpan * 0.88f).coerceAtLeast(lineTop)
                                        val inkBottom = (baseline + ascentSpan * 0.34f).coerceAtMost(lineBottom)

                                        if (right > left && inkBottom > inkTop) {
                                            drawRoundRect(
                                                color = AyahHighlightColor,
                                                topLeft = Offset(left, inkTop),
                                                size = Size(ceil(right - left), ceil(inkBottom - inkTop)),
                                                cornerRadius = CornerRadius(6f, 6f)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = annotated,
                                style = verseTextStyle,
                                color = inkColor,
                                textAlign = if (page <= 2 || block.ayahs.size <= 3) TextAlign.Center else TextAlign.Justify,
                                onTextLayout = { result ->
                                    textLayoutResult = result
                                    hitTester.blockLayouts[blockIdx]?.let { prev ->
                                        hitTester.blockLayouts[blockIdx] = prev.copy(layoutResult = result, ranges = ranges)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        val existing = hitTester.blockLayouts[blockIdx]
                                        val res = textLayoutResult ?: existing?.layoutResult
                                        if (res != null) {
                                            hitTester.blockLayouts[blockIdx] = MeasuredTextBlockLayout(
                                                coords = coords,
                                                layoutResult = res,
                                                ranges = ranges
                                            )
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
