package com.example.feature.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ArabicScript
import com.example.data.quran.HdPageManager
import com.example.data.quran.IndoPakPageCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class BookTurnDir {
    /** Arabic RTL forward turn: lifts LEFT page rightwards across the center spine. */
    NEXT,
    /** Arabic RTL backward turn: lifts RIGHT page leftwards across the center spine. */
    PREV
}

private data class ActiveTurnState(
    val dir: BookTurnDir,
    val frontPage: Int,
    val backPage: Int,
    val underLeftPage: Int,
    val underRightPage: Int,
    val cornerYNorm: Float,
    val isDragging: Boolean
)

/**
 * Pure geometry & layout helpers for the landscape two-page realistic open book.
 */
internal object LandscapeBookMath {
    /**
     * For Arabic RTL Mushaf spread index (0-based):
     * rightPage is odd/lower (1, 3, 5...), leftPage is even/higher (2, 4, 6...) or > totalPages for endpaper.
     */
    fun spreadPages(spreadIndex: Int, totalPages: Int): Pair<Int, Int> {
        val safeSpread = spreadIndex.coerceAtLeast(0)
        val rightPage = (safeSpread * 2 + 1).coerceIn(1, totalPages.coerceAtLeast(1))
        val leftPage = rightPage + 1
        return rightPage to leftPage
    }

    fun spreadCount(totalPages: Int): Int = ((totalPages.coerceAtLeast(1) + 1) / 2).coerceAtLeast(1)

    fun spreadIndexForPage(page: Int, totalPages: Int): Int =
        ((page.coerceIn(1, totalPages.coerceAtLeast(1)) - 1) / 2).coerceIn(0, spreadCount(totalPages) - 1)

    fun computeDragProgress(
        dir: BookTurnDir,
        pointerX: Float,
        spineX: Float,
        pageW: Float
    ): Float {
        if (pageW <= 1f) return 0f
        val raw = when (dir) {
            BookTurnDir.NEXT -> (pointerX - (spineX - pageW)) / (pageW * 2f)
            BookTurnDir.PREV -> ((spineX + pageW) - pointerX) / (pageW * 2f)
        }
        return raw.coerceIn(0f, 1f)
    }

    fun resolveReleaseTarget(progress: Float, velocityX: Float, dir: BookTurnDir): Float {
        val directionalVel = if (dir == BookTurnDir.NEXT) velocityX else -velocityX
        return when {
            directionalVel > 650f -> 1f
            directionalVel < -650f -> 0f
            progress > 0.34f -> 1f
            else -> 0f
        }
    }
}

private val BookSettleEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Lightweight LRU bitmap cache for ultra-smooth 60/120fps landscape book page turns.
 * Reads cached HD/Indo-Pak PNGs or bundled assets off the UI thread.
 */
private class SpreadBitmapCache(
    private val context: Context,
    private val hdPageManager: HdPageManager
) {
    private val maxEntries = 10
    private val cache = object : LruCache<String, Bitmap>(maxEntries) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Let GC reclaim naturally so active draw frames never hit recycled bitmaps.
        }
    }

    private fun key(page: Int, script: ArabicScript): String = "${script.id}_$page"

    fun getCached(page: Int, script: ArabicScript): Bitmap? = cache.get(key(page, script))

    suspend fun loadOrGet(page: Int, script: ArabicScript, totalPages: Int): Bitmap? {
        if (page !in 1..totalPages) return null
        val k = key(page, script)
        cache.get(k)?.let { return it }

        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val file: File? = hdPageManager.cachedFileOrNull(page, script)
                val targetMaxWidth = 960
                when {
                    file != null && file.exists() -> decodeSampledFile(file, targetMaxWidth)
                    script == ArabicScript.UTHMANI -> {
                        val assetName = "pages/page${page.toString().padStart(3, '0')}.png"
                        decodeSampledAsset(assetName, targetMaxWidth)
                    }
                    script == ArabicScript.INDOPAK -> {
                        // Ensure Indo-Pak scan downloads/extracts lazily if missing
                        val ready = hdPageManager.ensureIndoPakPageReady(page)
                        if (ready) {
                            hdPageManager.cachedFileOrNull(page, script)?.let { f ->
                                decodeSampledFile(f, targetMaxWidth)
                            }
                        } else null
                    }
                    else -> null
                }
            }.getOrNull()
        }
        if (decoded != null) {
            cache.put(k, decoded)
        }
        return decoded
    }

    private fun decodeSampledFile(file: File, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = computeInSampleSize(bounds.outWidth, targetWidth)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun decodeSampledAsset(assetName: String, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetName).use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = computeInSampleSize(bounds.outWidth, targetWidth)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.assets.open(assetName).use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun computeInSampleSize(outWidth: Int, targetWidth: Int): Int {
        var sample = 1
        if (outWidth > targetWidth) {
            val halfW = outWidth / 2
            while (halfW / sample >= targetWidth) {
                sample *= 2
            }
        }
        return sample
    }
}

/**
 * Realistic open hardcover book with Arabic RTL cylindrical strip page-turn physics
 * and synthesized paper-rustle sound. Used strictly in landscape two-page mode.
 */
@Composable
internal fun LandscapeOpenBookSpread(
    currentPage: Int,
    totalPages: Int,
    script: ArabicScript,
    isNight: Boolean,
    isAnyZoomed: Boolean,
    zoomedPage: Int?,
    hdPageManager: HdPageManager,
    onPageSelected: (Int) -> Unit,
    onSpreadZoomChanged: (Boolean) -> Unit = {},
    externalZoomCommand: Pair<Int, Float>? = null,
    onSpreadZoomScaleChanged: (Float) -> Unit = {},
    onZoomStarted: () -> Unit = {},
    onToggleBars: () -> Unit = {},
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int, isZoomedMode: Boolean, pageModifier: Modifier) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    val density = LocalDensity.current
    val hdVersion by hdPageManager.cachedVersion.collectAsStateWithLifecycleFallback(0)

    val spreadCount = LandscapeBookMath.spreadCount(totalPages)
    val targetSpread = LandscapeBookMath.spreadIndexForPage(currentPage, totalPages)
    var displayedSpread by remember(script, totalPages) { mutableIntStateOf(targetSpread) }

    LaunchedEffect(targetSpread) {
        displayedSpread = targetSpread
    }

    val soundPlayer = remember(context) { PaperTurnSoundPlayer(context) }
    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    val bitmapCache = remember(context, hdPageManager) { SpreadBitmapCache(context, hdPageManager) }
    var cacheTick by remember { mutableIntStateOf(0) }

    // Preload current spread and neighboring spreads on IO so page turns feel instantaneous
    LaunchedEffect(displayedSpread, script, totalPages, hdVersion) {
        val pagesToWarm = buildList {
            for (delta in -1..1) {
                val sp = displayedSpread + delta
                if (sp in 0 until spreadCount) {
                    val (r, l) = LandscapeBookMath.spreadPages(sp, totalPages)
                    add(r)
                    if (l <= totalPages) add(l)
                }
            }
        }
        pagesToWarm.forEach { pg ->
            val before = bitmapCache.getCached(pg, script)
            val loaded = bitmapCache.loadOrGet(pg, script, totalPages)
            if (before == null && loaded != null) cacheTick++
        }
    }

    val turnProgressAnim = remember { Animatable(0f) }
    var turnState by remember { mutableStateOf<ActiveTurnState?>(null) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var lastDragCornerY by remember { mutableFloatStateOf(0.75f) }

    var spreadScale by remember(script, totalPages) { mutableFloatStateOf(1f) }
    var spreadOffset by remember(script, totalPages) { mutableStateOf(Offset.Zero) }
    var spreadZoomingOut by remember(script, totalPages) { mutableStateOf(false) }
    var spreadZoomAnimJob by remember(script, totalPages) { mutableStateOf<Job?>(null) }
    var spreadBoxSize by remember { mutableStateOf(IntSize.Zero) }

    val isSpreadZoomed = spreadScale > 1.02f
    LaunchedEffect(isSpreadZoomed) {
        onSpreadZoomChanged(isSpreadZoomed)
    }
    LaunchedEffect(spreadScale) {
        onSpreadZoomScaleChanged(spreadScale)
    }
    LaunchedEffect(externalZoomCommand) {
        val cmd = externalZoomCommand ?: return@LaunchedEffect
        val targetScale = cmd.second.coerceIn(1f, 4f)
        spreadZoomAnimJob?.cancel()
        val startScale = spreadScale
        val startOffset = spreadOffset
        val targetOffset = if (targetScale <= 1.02f || spreadBoxSize.width <= 0 || spreadBoxSize.height <= 0) {
            Offset.Zero
        } else {
            val ratio = targetScale / startScale.coerceAtLeast(1f)
            val maxOffsetX = (spreadBoxSize.width * (targetScale - 1f)) / 2f
            val maxOffsetY = (spreadBoxSize.height * (targetScale - 1f)) / 2f
            Offset(
                x = (startOffset.x * ratio).coerceIn(-maxOffsetX, maxOffsetX),
                y = (startOffset.y * ratio).coerceIn(-maxOffsetY, maxOffsetY)
            )
        }
        spreadZoomingOut = false
        spreadZoomAnimJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            ) {
                val t = value
                spreadScale = startScale + (targetScale - startScale) * t
                spreadOffset = Offset(
                    x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                    y = startOffset.y + (targetOffset.y - startOffset.y) * t
                )
            }
            spreadScale = targetScale
            spreadOffset = targetOffset
        }
    }

    val latestSpread by rememberUpdatedState(displayedSpread)
    val latestTotalPages by rememberUpdatedState(totalPages)
    val latestSpreadCount by rememberUpdatedState(spreadCount)
    val latestOnPageSelected by rememberUpdatedState(onPageSelected)
    val latestOnToggleBars by rememberUpdatedState(onToggleBars)
    val latestOnZoomStarted by rememberUpdatedState(onZoomStarted)
    val latestZoomed by rememberUpdatedState(isAnyZoomed || isSpreadZoomed)

    val bitmapPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    }

    fun startAnimatedTurn(dir: BookTurnDir, cornerY: Float) {
        if (turnState != null || latestZoomed) return
        val sp = latestSpread
        if (dir == BookTurnDir.NEXT && sp >= latestSpreadCount - 1) return
        if (dir == BookTurnDir.PREV && sp <= 0) return

        val (curRight, curLeft) = LandscapeBookMath.spreadPages(sp, latestTotalPages)
        val (nextRight, nextLeft) = LandscapeBookMath.spreadPages(sp + 1, latestTotalPages)
        val (prevRight, prevLeft) = LandscapeBookMath.spreadPages(sp - 1, latestTotalPages)

        val state = if (dir == BookTurnDir.NEXT) {
            ActiveTurnState(
                dir = BookTurnDir.NEXT,
                frontPage = curLeft,
                backPage = nextRight,
                underLeftPage = nextLeft,
                underRightPage = curRight,
                cornerYNorm = cornerY.coerceIn(0.08f, 0.92f),
                isDragging = false
            )
        } else {
            ActiveTurnState(
                dir = BookTurnDir.PREV,
                frontPage = curRight,
                backPage = prevLeft,
                underLeftPage = curLeft,
                underRightPage = prevRight,
                cornerYNorm = cornerY.coerceIn(0.08f, 0.92f),
                isDragging = false
            )
        }
        turnState = state
        soundPlayer.playFullTurn()

        settleJob?.cancel()
        settleJob = scope.launch {
            turnProgressAnim.snapTo(0f)
            turnProgressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = BookSettleEasing)
            )
            val destSpread = if (dir == BookTurnDir.NEXT) sp + 1 else sp - 1
            displayedSpread = destSpread
            val (destRight, _) = LandscapeBookMath.spreadPages(destSpread, latestTotalPages)
            turnState = null
            turnProgressAnim.snapTo(0f)
            latestOnPageSelected(destRight)
        }
    }

    fun finishDrag(targetProgress: Float) {
        val active = turnState ?: return
        turnState = active.copy(isDragging = false)
        val completing = targetProgress >= 0.5f
        soundPlayer.playDragRelease(completingTurn = completing)

        val remaining = abs(targetProgress - turnProgressAnim.value)
        val durationMs = (240 + remaining * 260).roundToInt().coerceIn(220, 480)

        settleJob?.cancel()
        settleJob = scope.launch {
            turnProgressAnim.animateTo(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = durationMs, easing = BookSettleEasing)
            )
            if (completing) {
                val destSpread = if (active.dir == BookTurnDir.NEXT) latestSpread + 1 else latestSpread - 1
                displayedSpread = destSpread.coerceIn(0, latestSpreadCount - 1)
                val (destRight, _) = LandscapeBookMath.spreadPages(displayedSpread, latestTotalPages)
                turnState = null
                turnProgressAnim.snapTo(0f)
                latestOnPageSelected(destRight)
            } else {
                turnState = null
                turnProgressAnim.snapTo(0f)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { spreadBoxSize = it }
            .pointerInput(script, totalPages) {
                detectTapGestures(
                    onTap = { latestOnToggleBars() },
                    onDoubleTap = { tapOffset ->
                        spreadZoomAnimJob?.cancel()
                        val startScale = spreadScale
                        val startOffset = spreadOffset
                        val (targetScale, nextZoomingOut) = nextBidirectionalDoubleTapStep(startScale, spreadZoomingOut)
                        spreadZoomingOut = nextZoomingOut
                        if (targetScale > 1.02f) {
                            latestOnZoomStarted()
                        }
                        val targetOffset = if (targetScale <= 1.02f || spreadBoxSize.width <= 0 || spreadBoxSize.height <= 0) {
                            Offset.Zero
                        } else {
                            val cx = spreadBoxSize.width / 2f
                            val cy = spreadBoxSize.height / 2f
                            val ratio = targetScale / startScale.coerceAtLeast(1f)
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            val rawX = dx - (dx - startOffset.x) * ratio
                            val rawY = dy - (dy - startOffset.y) * ratio
                            val maxOffsetX = (spreadBoxSize.width * (targetScale - 1f)) / 2f
                            val maxOffsetY = (spreadBoxSize.height * (targetScale - 1f)) / 2f
                            Offset(
                                x = rawX.coerceIn(-maxOffsetX, maxOffsetX),
                                y = rawY.coerceIn(-maxOffsetY, maxOffsetY)
                            )
                        }
                        spreadZoomAnimJob = scope.launch {
                            val anim = Animatable(0f)
                            anim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 240, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                            ) {
                                val t = value
                                spreadScale = startScale + (targetScale - startScale) * t
                                spreadOffset = Offset(
                                    x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                                    y = startOffset.y + (targetOffset.y - startOffset.y) * t
                                )
                            }
                            spreadScale = targetScale
                            spreadOffset = targetOffset
                        }
                    }
                )
            }
            .pointerInput(script, totalPages) {
                val edgeFlipThresholdPx = 72.dp.toPx()
                val touchSlopPx = viewConfig.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var edgeOverscrollX = 0f
                    var totalDx = 0f
                    var totalDy = 0f
                    var movedBeyondSlop = false
                    var usedMultiTouch = false
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2) {
                            if (!usedMultiTouch) {
                                latestOnZoomStarted()
                            }
                            usedMultiTouch = true
                            movedBeyondSlop = true
                            edgeOverscrollX = 0f
                        }
                        if (pointerCount >= 2 || spreadScale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (pointerCount == 1) {
                                totalDx += abs(panChange.x)
                                totalDy += abs(panChange.y)
                                val primary = event.changes.firstOrNull { it.id == down.id }
                                val radialDist = primary?.let { (it.position - down.position).getDistance() } ?: 0f
                                if (radialDist > touchSlopPx) {
                                    movedBeyondSlop = true
                                }
                            }
                            if (pointerCount >= 2 || movedBeyondSlop) {
                                spreadZoomAnimJob?.cancel()
                                val newScale = (spreadScale * zoomChange).coerceIn(1f, 4f)
                                if (newScale > 1.02f) {
                                    val maxOffsetX = (spreadBoxSize.width * (newScale - 1f)) / 2f
                                    val maxOffsetY = (spreadBoxSize.height * (newScale - 1f)) / 2f
                                    val prevX = spreadOffset.x
                                    val clampedX = (prevX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
                                    val clampedY = (spreadOffset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                    if (!usedMultiTouch && pointerCount == 1) {
                                        val overflowRight = (prevX + panChange.x) - maxOffsetX
                                        val overflowLeft = (prevX + panChange.x) + maxOffsetX
                                        when {
                                            overflowRight > 0f -> edgeOverscrollX += overflowRight
                                            overflowLeft < 0f -> edgeOverscrollX += overflowLeft
                                            abs(panChange.x) > 0f &&
                                                ((edgeOverscrollX > 0f && panChange.x < 0f) ||
                                                    (edgeOverscrollX < 0f && panChange.x > 0f)) -> {
                                                edgeOverscrollX += panChange.x
                                            }
                                        }
                                    }
                                    spreadScale = newScale
                                    spreadOffset = Offset(x = clampedX, y = clampedY)
                                    event.changes.forEach { it.consume() }
                                } else {
                                    spreadScale = 1f
                                    spreadZoomingOut = false
                                    spreadOffset = Offset.Zero
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    val _unusedDown = down
                    if (!usedMultiTouch &&
                        abs(edgeOverscrollX) >= edgeFlipThresholdPx &&
                        abs(edgeOverscrollX) > totalDy * 0.9f
                    ) {
                        val turnDir = if (edgeOverscrollX > 0f) BookTurnDir.NEXT else BookTurnDir.PREV
                        val canTurn = (turnDir == BookTurnDir.NEXT && latestSpread < latestSpreadCount - 1) ||
                            (turnDir == BookTurnDir.PREV && latestSpread > 0)
                        if (canTurn) {
                            spreadScale = 1f
                            spreadZoomingOut = false
                            spreadOffset = Offset.Zero
                            onSpreadZoomChanged(false)
                            startAnimatedTurn(turnDir, 0.5f)
                        }
                    }
                }
            }
            .testTag("mushaf_spread_pager"),
        contentAlignment = Alignment.Center
    ) {

        val availW = constraints.maxWidth.toFloat()
        val availH = constraints.maxHeight.toFloat()
        val pageAspect = if (script == ArabicScript.INDOPAK) {
            IndoPakPageCatalog.PDF_PAGE_ASPECT
        } else {
            1024f / 1656f
        }

        // Preserve classic open-book proportions inside available landscape viewport
        val padReserveX = with(density) { 42.dp.toPx() }
        val padReserveY = with(density) { 28.dp.toPx() }
        val maxBookW = (availW - padReserveX * 2f).coerceAtLeast(120f)
        val maxBookH = (availH - padReserveY * 2f).coerceAtLeast(120f)
        val pageH = min(maxBookH, (maxBookW / 2f) / pageAspect)
        val pageW = pageH * pageAspect
        val spineX = availW / 2f
        val bookTop = (availH - pageH) / 2f - with(density) { 2.dp.toPx() }

        val bookW = pageW * 2f
        val pageWDp = with(density) { pageW.toDp() }
        val pageHDp = with(density) { pageH.toDp() }
        val bookLeftDp = with(density) { (spineX - pageW).toDp() }
        val bookTopDp = with(density) { bookTop.toDp() }

        val (rightPage, leftPage) = LandscapeBookMath.spreadPages(displayedSpread, totalPages)
        val activeTurn = turnState

        // Reference cacheTick so newly decoded bitmaps trigger a crisp repaint
        val readTick = cacheTick

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = spreadScale
                    scaleY = spreadScale
                    translationX = spreadOffset.x
                    translationY = spreadOffset.y
                }
                .pointerInput(script, totalPages, availW, availH, pageW, pageH, spineX, bookTop) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestZoomed || turnState != null) return@awaitEachGesture

                        val inBookY = down.position.y >= bookTop - 16f && down.position.y <= bookTop + pageH + 16f
                        val inBookX = down.position.x >= spineX - pageW - 28f && down.position.x <= spineX + pageW + 28f
                        if (!inBookX || !inBookY) return@awaitEachGesture

                        val isLeftSide = down.position.x < spineX
                        val canNext = latestSpread < latestSpreadCount - 1
                        val canPrev = latestSpread > 0

                        var totalDx = 0f
                        var totalDy = 0f
                        var startedDrag = false
                        var dragDir: BookTurnDir? = null
                        val downTime = down.uptimeMillis
                        var lastX = down.position.x
                        var lastTime = downTime
                        var velocityX = 0f
                        lastDragCornerY = ((down.position.y - bookTop) / pageH).coerceIn(0.08f, 0.92f)

                        while (true) {
                            val event = awaitPointerEvent()
                            // Multi-touch pinch belongs to page zoom, never page turn
                            if (event.changes.count { it.pressed } >= 2) {
                                if (startedDrag) {
                                    finishDrag(0f)
                                }
                                return@awaitEachGesture
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (startedDrag && dragDir != null) {
                                    change.consume()
                                    val target = LandscapeBookMath.resolveReleaseTarget(
                                        progress = turnProgressAnim.value,
                                        velocityX = velocityX,
                                        dir = dragDir!!
                                    )
                                    finishDrag(target)
                                }
                                // Quick taps anywhere in landscape fall through to toggle header & pill.
                                break
                            }

                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                totalDx += delta.x
                                totalDy += delta.y
                                val dtSec = ((change.uptimeMillis - lastTime) / 1000f).coerceAtLeast(0.008f)
                                velocityX = (change.position.x - lastX) / dtSec
                                lastX = change.position.x
                                lastTime = change.uptimeMillis

                                if (!startedDrag) {
                                    if (abs(totalDx) > viewConfig.touchSlop && abs(totalDx) > abs(totalDy) * 1.15f) {
                                        val desiredDir = if (totalDx > 0f) BookTurnDir.NEXT else BookTurnDir.PREV
                                        val allowed = (desiredDir == BookTurnDir.NEXT && canNext && isLeftSide) ||
                                            (desiredDir == BookTurnDir.PREV && canPrev && !isLeftSide) ||
                                            (desiredDir == BookTurnDir.NEXT && canNext && totalDx > viewConfig.touchSlop * 1.8f) ||
                                            (desiredDir == BookTurnDir.PREV && canPrev && totalDx < -viewConfig.touchSlop * 1.8f)
                                        if (allowed) {
                                            startedDrag = true
                                            dragDir = desiredDir
                                            val sp = latestSpread
                                            val (curR, curL) = LandscapeBookMath.spreadPages(sp, latestTotalPages)
                                            val (nextR, nextL) = LandscapeBookMath.spreadPages(sp + 1, latestTotalPages)
                                            val (prevR, prevL) = LandscapeBookMath.spreadPages(sp - 1, latestTotalPages)
                                            val state = if (desiredDir == BookTurnDir.NEXT) {
                                                ActiveTurnState(
                                                    dir = BookTurnDir.NEXT,
                                                    frontPage = curL,
                                                    backPage = nextR,
                                                    underLeftPage = nextL,
                                                    underRightPage = curR,
                                                    cornerYNorm = lastDragCornerY,
                                                    isDragging = true
                                                )
                                            } else {
                                                ActiveTurnState(
                                                    dir = BookTurnDir.PREV,
                                                    frontPage = curR,
                                                    backPage = prevL,
                                                    underLeftPage = curL,
                                                    underRightPage = prevR,
                                                    cornerYNorm = lastDragCornerY,
                                                    isDragging = true
                                                )
                                            }
                                            settleJob?.cancel()
                                            turnState = state
                                            val prog = LandscapeBookMath.computeDragProgress(
                                                dir = desiredDir,
                                                pointerX = change.position.x,
                                                spineX = spineX,
                                                pageW = pageW
                                            )
                                            scope.launch { turnProgressAnim.snapTo(prog) }
                                            change.consume()
                                        }
                                    }
                                } else if (dragDir != null) {
                                    change.consume()
                                    val cornerY = ((change.position.y - bookTop) / pageH).coerceIn(0.08f, 0.92f)
                                    val prog = LandscapeBookMath.computeDragProgress(
                                        dir = dragDir!!,
                                        pointerX = change.position.x,
                                        spineX = spineX,
                                        pageW = pageW
                                    )
                                    turnState = turnState?.copy(cornerYNorm = cornerY)
                                    scope.launch { turnProgressAnim.snapTo(prog) }
                                }
                            }
                        }
                    }
                }
        ) {
            // 1. Realistic hardcover binding, ambient shadow, stacked paper edges, and desk depth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _tick = readTick // subscribe to decoded page bitmap updates
                drawBookShell(
                    spineX = spineX,
                    bookTop = bookTop,
                    pageW = pageW,
                    pageH = pageH,
                    currentSpread = displayedSpread,
                    totalSpreads = spreadCount,
                    isNight = isNight
                )

                // Draw static underlying pages when actively turning a leaf
                if (activeTurn != null) {
                    val leftBmp = bitmapCache.getCached(activeTurn.underLeftPage, script)
                    val rightBmp = bitmapCache.getCached(activeTurn.underRightPage, script)
                    drawStaticBookPage(
                        bitmap = leftBmp,
                        paint = bitmapPaint,
                        spineX = spineX,
                        bookTop = bookTop,
                        pageW = pageW,
                        pageH = pageH,
                        isLeft = true,
                        isNight = isNight,
                        isEndpaper = activeTurn.underLeftPage > totalPages
                    )
                    drawStaticBookPage(
                        bitmap = rightBmp,
                        paint = bitmapPaint,
                        spineX = spineX,
                        bookTop = bookTop,
                        pageW = pageW,
                        pageH = pageH,
                        isLeft = false,
                        isNight = isNight,
                        isEndpaper = activeTurn.underRightPage > totalPages
                    )
                }
            }

            // 2. Live interactive MushafPageCard pair seamlessly positioned inside the book binding (idle state)
            Row(
                modifier = Modifier
                    .offset { IntOffset(bookLeftDp.roundToPx(), bookTopDp.roundToPx()) }
                    .width(with(density) { bookW.toDp() })
                    .height(pageHDp)
                    .alpha(if (activeTurn == null) 1f else 0f)
            ) {
                Box(modifier = Modifier.width(pageWDp).fillMaxHeight()) {
                    if (leftPage <= totalPages) {
                        pageContent(leftPage, false, Modifier.fillMaxSize())
                    }
                }
                Box(modifier = Modifier.width(pageWDp).fillMaxHeight()) {
                    pageContent(rightPage, false, Modifier.fillMaxSize())
                }
            }

            // 3. Spine valley shadow, curved belly arch highlight, burgundy silk ribbon, and turning leaf
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _tick = readTick
                if (activeTurn == null) {
                    drawPageSurfaceLighting(
                        spineX = spineX,
                        bookTop = bookTop,
                        pageW = pageW,
                        pageH = pageH,
                        isLeft = true,
                        isEndpaper = leftPage > totalPages,
                        isNight = isNight
                    )
                    drawPageSurfaceLighting(
                        spineX = spineX,
                        bookTop = bookTop,
                        pageW = pageW,
                        pageH = pageH,
                        isLeft = false,
                        isEndpaper = false,
                        isNight = isNight
                    )
                }

                // Silk burgundy bookmark ribbon peeking cleanly from bottom of spine
                drawSilkRibbon(
                    spineX = spineX,
                    bookTop = bookTop,
                    pageH = pageH
                )

                // Ultra-smooth 36-strip cylindrical turning leaf with cast shadow & Lambertian bend shading
                if (activeTurn != null) {
                    drawTurningLeafRtl(
                        progress = turnProgressAnim.value,
                        dir = activeTurn.dir,
                        cornerYNorm = activeTurn.cornerYNorm,
                        frontBmp = bitmapCache.getCached(activeTurn.frontPage, script),
                        backBmp = bitmapCache.getCached(activeTurn.backPage, script),
                        frontIsEndpaper = activeTurn.frontPage > totalPages,
                        backIsEndpaper = activeTurn.backPage > totalPages,
                        spineX = spineX,
                        bookTop = bookTop,
                        pageW = pageW,
                        pageH = pageH,
                        isNight = isNight,
                        paint = bitmapPaint
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBookShell(
    spineX: Float,
    bookTop: Float,
    pageW: Float,
    pageH: Float,
    currentSpread: Int,
    totalSpreads: Int,
    isNight: Boolean
) {
    val padX = max(12f, pageW * 0.042f)
    val padY = max(10f, pageH * 0.026f)
    val leftEdge = spineX - pageW - padX
    val rightEdge = spineX + pageW + padX
    val topEdge = bookTop - padY
    val bottomEdge = bookTop + pageH + padY
    val coverCorner = CornerRadius(10f, 10f)

    // Deep soft ambient desk shadow beneath hardcover board
    val shadowLayers = 3
    for (i in shadowLayers downTo 1) {
        val expand = i * 8f
        val yOff = i * 6f
        drawRoundRect(
            color = Color.Black.copy(alpha = (0.14f / i) * if (isNight) 1.3f else 1.0f),
            topLeft = Offset(leftEdge - expand * 0.6f, topEdge + yOff),
            size = Size((rightEdge - leftEdge) + expand * 1.2f, (bottomEdge - topEdge) + expand * 0.5f),
            cornerRadius = CornerRadius(12f + expand * 0.4f, 12f + expand * 0.4f)
        )
    }

    // Hardcover leather/cloth board gradient (warm walnut-burgundy tone)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = if (isNight) {
                listOf(Color(0xFF2B1C16), Color(0xFF1E130F), Color(0xFF140C09))
            } else {
                listOf(Color(0xFF42281F), Color(0xFF2E1C15), Color(0xFF20130E))
            },
            start = Offset(leftEdge, topEdge),
            end = Offset(rightEdge, bottomEdge)
        ),
        topLeft = Offset(leftEdge, topEdge),
        size = Size(rightEdge - leftEdge, bottomEdge - topEdge),
        cornerRadius = coverCorner
    )

    // Subtle brass/gold bevel trim border highlight
    drawRoundRect(
        color = Color(0xFFDAB98A).copy(alpha = if (isNight) 0.14f else 0.24f),
        topLeft = Offset(leftEdge + 2.5f, topEdge + 2.5f),
        size = Size((rightEdge - leftEdge) - 5f, (bottomEdge - topEdge) - 5f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 1.2f)
    )

    // Stacked paper block edges shifting thickness with reading progress (RTL: right holds remaining/early pages)
    val safeSpreads = totalSpreads.coerceAtLeast(1)
    val maxStack = max(9f, pageW * 0.036f)
    val leftRatio = (safeSpreads - currentSpread - 0.15f) / safeSpreads.toFloat()
    val rightRatio = (currentSpread + 0.35f) / safeSpreads.toFloat()
    val leftThick = max(3.5f, maxStack * leftRatio.coerceIn(0.18f, 1f))
    val rightThick = max(3.5f, maxStack * rightRatio.coerceIn(0.18f, 1f))

    val edgeColorsL = if (isNight) {
        listOf(Color(0xFF5A5349), Color(0xFF756C5F), Color(0xFF5F574C))
    } else {
        listOf(Color(0xFFC8BCA6), Color(0xFFE5DBCA), Color(0xFFCFC2AA))
    }
    val edgeColorsR = edgeColorsL.reversed()

    // Left stack edge
    drawRect(
        brush = Brush.horizontalGradient(
            colors = edgeColorsL,
            startX = spineX - pageW - leftThick,
            endX = spineX - pageW
        ),
        topLeft = Offset(spineX - pageW - leftThick, bookTop + 2f),
        size = Size(leftThick, pageH - 4f)
    )
    // Right stack edge
    drawRect(
        brush = Brush.horizontalGradient(
            colors = edgeColorsR,
            startX = spineX + pageW,
            endX = spineX + pageW + rightThick
        ),
        topLeft = Offset(spineX + pageW, bookTop + 2f),
        size = Size(rightThick, pageH - 4f)
    )

    // Fine vertical sheet striations
    val lineCol = if (isNight) Color.Black.copy(alpha = 0.28f) else Color(0xFF5C4A34).copy(alpha = 0.18f)
    var xOff = 2f
    while (xOff < leftThick - 1f) {
        drawLine(
            color = lineCol,
            start = Offset(spineX - pageW - xOff, bookTop + 3f),
            end = Offset(spineX - pageW - xOff, bookTop + pageH - 3f),
            strokeWidth = 0.8f
        )
        xOff += 2.2f
    }
    xOff = 2f
    while (xOff < rightThick - 1f) {
        drawLine(
            color = lineCol,
            start = Offset(spineX + pageW + xOff, bookTop + 3f),
            end = Offset(spineX + pageW + xOff, bookTop + pageH - 3f),
            strokeWidth = 0.8f
        )
        xOff += 2.2f
    }

    // Bottom paper block shadow
    drawRect(
        color = Color.Black.copy(alpha = 0.30f),
        topLeft = Offset(spineX - pageW - leftThick, bookTop + pageH),
        size = Size(pageW * 2f + leftThick + rightThick, 3.5f)
    )

    // Base warm cream paper background behind live pages so odd endpaper/loading frames stay archival
    drawRect(
        color = if (isNight) Color(0xFF1A1D24) else Color(0xFFF6F1E6),
        topLeft = Offset(spineX - pageW, bookTop),
        size = Size(pageW * 2f, pageH)
    )
}

private fun DrawScope.drawPageSurfaceLighting(
    spineX: Float,
    bookTop: Float,
    pageW: Float,
    pageH: Float,
    isLeft: Boolean,
    isEndpaper: Boolean,
    isNight: Boolean
) {
    val pageLeft = if (isLeft) spineX - pageW else spineX

    if (isEndpaper) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isNight) {
                    listOf(Color(0xFF1D2028), Color(0xFF161920))
                } else {
                    listOf(Color(0xFFEBE2D1), Color(0xFFF5EFE2))
                },
                startX = pageLeft,
                endX = pageLeft + pageW
            ),
            topLeft = Offset(pageLeft, bookTop),
            size = Size(pageW, pageH)
        )
    }

    // Natural spine gutter valley shadow
    val gutterW = pageW * 0.16f
    if (isLeft) {
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.58f to Color(0xFF1C140C).copy(alpha = if (isNight) 0.14f else 0.06f),
                    0.90f to Color(0xFF140D08).copy(alpha = if (isNight) 0.36f else 0.22f),
                    1f to Color(0xFF0A0603).copy(alpha = if (isNight) 0.54f else 0.38f)
                ),
                startX = spineX - gutterW,
                endX = spineX
            ),
            topLeft = Offset(spineX - gutterW, bookTop),
            size = Size(gutterW, pageH)
        )
    } else {
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF0A0603).copy(alpha = if (isNight) 0.54f else 0.38f),
                    0.10f to Color(0xFF140D08).copy(alpha = if (isNight) 0.36f else 0.22f),
                    0.42f to Color(0xFF1C140C).copy(alpha = if (isNight) 0.14f else 0.06f),
                    1f to Color.Transparent
                ),
                startX = spineX,
                endX = spineX + gutterW
            ),
            topLeft = Offset(spineX, bookTop),
            size = Size(gutterW, pageH)
        )
    }

    // Subtle page belly arch sheen
    if (!isNight) {
        val archStart = if (isLeft) spineX - pageW else spineX + pageW * 0.15f
        val archW = pageW * 0.85f
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.45f to Color(0xFFFFFAF0).copy(alpha = 0.09f),
                    1f to Color.Transparent
                ),
                startX = archStart,
                endX = archStart + archW
            ),
            topLeft = Offset(archStart, bookTop),
            size = Size(archW, pageH)
        )
    }
}

private fun DrawScope.drawSilkRibbon(
    spineX: Float,
    bookTop: Float,
    pageH: Float
) {
    val rx = spineX - 4f
    val ry = bookTop + pageH - 4f
    val rw = 10f
    val rh = max(20f, pageH * 0.064f)

    // Soft cast shadow under ribbon tail
    val shadowPath = Path().apply {
        moveTo(rx + 1f, ry + 2f)
        lineTo(rx + rw + 1f, ry + 2f)
        lineTo(rx + rw + 3f, ry + rh + 4f)
        lineTo(rx + rw * 0.5f + 2f, ry + rh - 3f)
        lineTo(rx + 2f, ry + rh + 4f)
        close()
    }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.35f))

    val ribbonPath = Path().apply {
        moveTo(rx, ry)
        lineTo(rx + rw, ry)
        lineTo(rx + rw + 2f, ry + rh)
        lineTo(rx + rw * 0.5f + 1f, ry + rh - 7f)
        lineTo(rx + 2f, ry + rh)
        close()
    }
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF6E1E24), Color(0xFF962C35), Color(0xFF541419)),
            startX = rx,
            endX = rx + rw + 2f
        )
    )
}

private fun DrawScope.drawStaticBookPage(
    bitmap: Bitmap?,
    paint: Paint,
    spineX: Float,
    bookTop: Float,
    pageW: Float,
    pageH: Float,
    isLeft: Boolean,
    isNight: Boolean,
    isEndpaper: Boolean
) {
    val left = if (isLeft) spineX - pageW else spineX
    val dst = RectF(left, bookTop, left + pageW, bookTop + pageH)

    if (bitmap != null && !isEndpaper) {
        drawRect(
            color = if (isNight) Color(0xFF1A1D24) else Color(0xFFF6F1E6),
            topLeft = Offset(left, bookTop),
            size = Size(pageW, pageH)
        )
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmap(bitmap, null, dst, paint)
        }
        if (isNight) {
            drawRect(
                color = Color(0x700B0F18),
                topLeft = Offset(left, bookTop),
                size = Size(pageW, pageH)
            )
        }
    } else {
        drawRect(
            color = if (isNight) Color(0xFF1A1E26) else Color(0xFFF3ECDD),
            topLeft = Offset(left, bookTop),
            size = Size(pageW, pageH)
        )
    }

    drawPageSurfaceLighting(
        spineX = spineX,
        bookTop = bookTop,
        pageW = pageW,
        pageH = pageH,
        isLeft = isLeft,
        isEndpaper = isEndpaper,
        isNight = isNight
    )
}

private data class StripPoint(
    val u: Float,
    val x: Float,
    val yTop: Float,
    val yBot: Float,
    val z: Float
)

/**
 * Arabic RTL cylindrical strip-sliced page turn matching the HTML physics:
 * - NEXT lifts the LEFT leaf rightwards across the center spine (theta: PI -> 0).
 * - PREV lifts the RIGHT leaf leftwards across the center spine (theta: 0 -> PI).
 * - Applies cast shadow, corner peel tilt from touch Y, Lambertian shading, and outer paper rim highlight.
 */
private fun DrawScope.drawTurningLeafRtl(
    progress: Float,
    dir: BookTurnDir,
    cornerYNorm: Float,
    frontBmp: Bitmap?,
    backBmp: Bitmap?,
    frontIsEndpaper: Boolean,
    backIsEndpaper: Boolean,
    spineX: Float,
    bookTop: Float,
    pageW: Float,
    pageH: Float,
    isNight: Boolean,
    paint: Paint
) {
    val p = progress.coerceIn(0.0005f, 0.9995f)
    val isNext = dir == BookTurnDir.NEXT
    val sinP = sin(p * PI).toFloat()

    // Corner peel tilt driven by vertical grab position
    val tiltBias = (cornerYNorm - 0.5f) * 0.26f
    val tilt = tiltBias * sinP

    // Shadow cast onto the spread underneath the lifting leaf
    val edgeX = if (isNext) {
        (spineX - pageW) + (pageW * 2f) * p
    } else {
        (spineX + pageW) - (pageW * 2f) * p
    }
    val shadowSpread = max(16f, pageW * 0.34f * sinP)
    val sLeft = max(spineX - pageW, edgeX - shadowSpread)
    val sRight = min(spineX + pageW, edgeX + shadowSpread)
    if (sRight > sLeft) {
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.5f to Color(0xFF0F0A06).copy(alpha = (0.34f * sinP).coerceIn(0f, 0.45f)),
                    1f to Color.Transparent
                ),
                startX = edgeX - shadowSpread,
                endX = edgeX + shadowSpread
            ),
            topLeft = Offset(sLeft, bookTop),
            size = Size(sRight - sLeft, pageH)
        )
    }

    // Parametric angle around spine: 0 = flat RIGHT, PI = flat LEFT
    val theta = if (isNext) (1f - p) * PI.toFloat() else p * PI.toFloat()
    val cosT = cos(theta)
    val bendAmp = sin(theta) * pageW * 0.165f
    val perspectiveY = pageH * 0.088f

    val strips = 36
    val pts = ArrayList<StripPoint>(strips + 1)
    for (i in 0..strips) {
        val u = i.toFloat() / strips.toFloat()
        val localAngle = theta - sin(u * PI).toFloat() * (0.28f * sin(theta))
        val bendX = (if (isNext) 1f else -1f) * sin(u * PI).toFloat() * bendAmp * 0.24f
        val x = spineX + cos(localAngle) * (u * pageW) + bendX
        val z = sin(localAngle) * (u * pageW)
        val yLift = (z / pageW) * perspectiveY

        val topSkew = tilt * u * pageH * 0.38f
        val botSkew = -tilt * u * pageH * 0.34f
        pts.add(
            StripPoint(
                u = u,
                x = x,
                yTop = bookTop - yLift * (0.55f + max(0f, cornerYNorm - 0.5f) * 0.32f) + topSkew,
                yBot = bookTop + pageH + yLift * (0.48f + max(0f, 0.5f - cornerYNorm) * 0.32f) + botSkew,
                z = z
            )
        )
    }

    // Which side of the physical sheet faces the viewer
    val showingFront = if (isNext) cosT < 0f else cosT >= 0f
    val activeBmp = if (showingFront) frontBmp else backBmp
    val isEndpaper = if (showingFront) frontIsEndpaper else backIsEndpaper
    val paperFill = if (isNight) Color(0xFF1D212A) else Color(0xFFF5EFE2)

    val srcRect = AndroidRect()
    val dstRect = RectF()
    val stripPath = Path()

    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        for (i in 0 until strips) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val dx = p1.x - p0.x
            if (abs(dx) < 0.08f) continue

            val drawX = min(p0.x, p1.x)
            val drawW = abs(dx) + 0.95f
            val drawY = (p0.yTop + p1.yTop) * 0.5f
            val drawH = ((p0.yBot + p1.yBot) * 0.5f) - drawY

            stripPath.reset()
            stripPath.moveTo(p0.x, p0.yTop)
            stripPath.lineTo(p1.x, p1.yTop)
            stripPath.lineTo(p1.x, p1.yBot)
            stripPath.lineTo(p0.x, p0.yBot)
            stripPath.close()

            nc.save()
            nc.clipPath(android.graphics.Path().apply {
                moveTo(p0.x, p0.yTop)
                lineTo(p1.x, p1.yTop)
                lineTo(p1.x, p1.yBot)
                lineTo(p0.x, p0.yBot)
                close()
            })

            // Archival paper base fills any seam or endpaper leaf
            val baseColor = android.graphics.Color.argb(
                255,
                (paperFill.red * 255).toInt(),
                (paperFill.green * 255).toInt(),
                (paperFill.blue * 255).toInt()
            )
            nc.drawColor(baseColor)

            if (activeBmp != null && !isEndpaper) {
                val bmpW = activeBmp.width.toFloat()
                val bmpH = activeBmp.height
                // Map strip u (0=spine, 1=outer edge) onto the correct horizontal edge of each Arabic page:
                // - A LEFT page has its spine at its RIGHT edge (u=0 -> bmpW, u=1 -> 0).
                // - A RIGHT page has its spine at its LEFT edge (u=0 -> 0, u=1 -> bmpW).
                val pageIsLeftOriented = (isNext && showingFront) || (!isNext && !showingFront)
                val sx0 = if (pageIsLeftOriented) ((1f - p1.u) * bmpW).toInt() else (p0.u * bmpW).toInt()
                val sx1 = if (pageIsLeftOriented) ((1f - p0.u) * bmpW).toInt() else (p1.u * bmpW).toInt()
                srcRect.set(
                    min(sx0, sx1).coerceIn(0, activeBmp.width - 1),
                    0,
                    max(sx0, sx1).coerceIn(1, activeBmp.width),
                    bmpH
                )
                dstRect.set(drawX, drawY, drawX + drawW, drawY + drawH)
                nc.drawBitmap(activeBmp, srcRect, dstRect, paint)

                if (isNight) {
                    nc.drawColor(android.graphics.Color.argb(112, 11, 15, 24))
                }
            }

            // Realistic cylindrical Lambertian bend shading + soft highlight sheen
            val slope = (p1.z - p0.z) / max(0.5f, abs(dx) + abs(p1.z - p0.z))
            val normLight = 0.5f + slope * 0.45f
            val shade = max(0f, 1f - normLight)
            if (shade > 0.08f) {
                val a = (shade * 0.34f * sinP * 255f).toInt().coerceIn(0, 120)
                nc.drawColor(android.graphics.Color.argb(a, 24, 16, 10))
            } else {
                val a = ((0.18f - shade) * 0.48f * sinP * 255f).toInt().coerceIn(0, 60)
                nc.drawColor(android.graphics.Color.argb(a, 255, 249, 236))
            }

            // Inner spine valley shadow along turning crease
            if (p0.u < 0.22f) {
                val gAlpha = ((1f - p0.u / 0.22f) * 0.32f * 255f).toInt().coerceIn(0, 100)
                nc.drawColor(android.graphics.Color.argb(gAlpha, 18, 12, 6))
            }

            nc.restore()
        }
    }

    // Crisp outer paper edge rim highlight
    val tip = pts[strips]
    drawLine(
        color = if (isNight) Color(0xFFA8A092).copy(alpha = 0.45f) else Color(0xFFFFF8E8).copy(alpha = 0.78f),
        start = Offset(tip.x, tip.yTop),
        end = Offset(tip.x, tip.yBot),
        strokeWidth = 1.4f
    )
}

@Composable
private fun kotlinx.coroutines.flow.StateFlow<Int>.collectAsStateWithLifecycleFallback(
    initial: Int
): androidx.compose.runtime.State<Int> {
    val state = remember { mutableIntStateOf(initial) }
    LaunchedEffect(this) {
        collect { state.intValue = it }
    }
    return state
}
