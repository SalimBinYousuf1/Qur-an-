package com.example.feature.reader

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PaperLight
import com.example.ui.theme.ReaderNightNeutral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val PageSettleEasing = CubicBezierEasing(0.32f, 0.04f, 0.22f, 1.0f)

/**
 * Pure arc-length paper-strip physics ported directly from `book_page_turn.html`
 * and adapted for RTL Arabic/Urdu Mushaf reading order (left-to-right turns forward)
 * with zero dark cast shadows so Qur'an ayahs remain crisp and bright throughout.
 */
object MeshTurnMath {
    const val DEFAULT_SEGMENTS = 36

    data class CurlGeometry(
        val segments: Int,
        val sx: FloatArray,
        val topY: FloatArray,
        val botY: FloatArray,
        val z: FloatArray,
        val isFrontFacing: BooleanArray,
        val outerEdgeX: Float
    )

    /**
     * Computes arc-length curled strip vertices for a single RTL page turning around
     * its right spine ([spineX]).
     *
     * [progress] sweeps 0f (flat covering screen) -> 1f (turned away to right).
     * For backward turn (bringing previous page back from the right), pass `1f - pullProgress`.
     */
    fun computeRtlSinglePageCurl(
        progress: Float,
        spineX: Float,
        centerY: Float,
        pageW: Float,
        pageH: Float,
        segments: Int = DEFAULT_SEGMENTS
    ): CurlGeometry {
        val p = progress.coerceIn(0f, 1f)
        val pi = PI.toFloat()
        val a = pi * (1f - p)
        val kappa = 0.86f * sin(pi * p)
        val ds = 1f / segments

        val psi = FloatArray(segments + 1)
        for (i in 0..segments) {
            psi[i] = a + kappa * (i * ds)
        }

        val xArr = FloatArray(segments + 1)
        val zArr = FloatArray(segments + 1)
        for (i in 0 until segments) {
            val pm = 0.5f * (psi[i] + psi[i + 1])
            xArr[i + 1] = xArr[i] + cos(pm) * ds
            zArr[i + 1] = zArr[i] + sin(pm) * ds
        }

        val sx = FloatArray(segments + 1)
        val topY = FloatArray(segments + 1)
        val botY = FloatArray(segments + 1)
        val isFront = BooleanArray(segments + 1)

        for (i in 0..segments) {
            val zi = zArr[i].coerceAtLeast(0f)
            val sc = 1f + zi * 0.055f
            val liftY = zi * pageH * 0.042f
            sx[i] = spineX + xArr[i] * pageW * sc
            topY[i] = centerY - 0.5f * pageH * sc - liftY
            botY[i] = centerY + 0.5f * pageH * sc - liftY
            isFront[i] = cos(psi[i]) <= 0f
        }

        return CurlGeometry(
            segments = segments,
            sx = sx,
            topY = topY,
            botY = botY,
            z = zArr,
            isFrontFacing = isFront,
            outerEdgeX = sx[segments]
        )
    }

    /**
     * Computes arc-length curled strip vertices for a Two-Page RTL open spread around
     * the center book [spineX].
     *
     * [isForwardTurn] == true: Left page flips across center spine to the right.
     * [isForwardTurn] == false: Right page flips across center spine to the left.
     */
    fun computeRtlSpreadPageCurl(
        progress: Float,
        isForwardTurn: Boolean,
        spineX: Float,
        centerY: Float,
        pageW: Float,
        pageH: Float,
        segments: Int = DEFAULT_SEGMENTS
    ): CurlGeometry {
        val p = progress.coerceIn(0f, 1f)
        val pi = PI.toFloat()
        val a = if (isForwardTurn) pi * (1f - p) else pi * p
        val kappa = 0.88f * sin(pi * p)
        val ds = 1f / segments

        val psi = FloatArray(segments + 1)
        for (i in 0..segments) {
            psi[i] = if (isForwardTurn) {
                a + kappa * (i * ds)
            } else {
                a - kappa * (i * ds)
            }
        }

        val xArr = FloatArray(segments + 1)
        val zArr = FloatArray(segments + 1)
        for (i in 0 until segments) {
            val pm = 0.5f * (psi[i] + psi[i + 1])
            xArr[i + 1] = xArr[i] + cos(pm) * ds
            zArr[i + 1] = zArr[i] + sin(pm) * ds
        }

        val sx = FloatArray(segments + 1)
        val topY = FloatArray(segments + 1)
        val botY = FloatArray(segments + 1)
        val isFront = BooleanArray(segments + 1)

        for (i in 0..segments) {
            val zi = zArr[i].coerceAtLeast(0f)
            val sc = 1f + zi * 0.065f
            val liftY = zi * pageH * 0.05f
            sx[i] = spineX + xArr[i] * pageW * sc
            topY[i] = centerY - 0.5f * pageH * sc - liftY
            botY[i] = centerY + 0.5f * pageH * sc - liftY
            isFront[i] = if (isForwardTurn) cos(psi[i]) <= 0f else cos(psi[i]) >= 0f
        }

        return CurlGeometry(
            segments = segments,
            sx = sx,
            topY = topY,
            botY = botY,
            z = zArr,
            isFrontFacing = isFront,
            outerEdgeX = sx[segments]
        )
    }

    /**
     * Converts horizontal swipe velocity + distance into target commit (`1f` or `0f`) matching HTML release logic.
     */
    fun resolveReleaseTarget(
        progress: Float,
        forwardVelocityPxPerSec: Float,
        pageWidthPx: Float
    ): Float {
        val thresholdVel = pageWidthPx * 0.75f
        return when {
            forwardVelocityPxPerSec > thresholdVel -> 1f
            forwardVelocityPxPerSec < -thresholdVel -> 0f
            progress > 0.42f -> 1f
            else -> 0f
        }
    }
}

/**
 * Single-page RTL interactive 3D paper-turn book wrapper that captures any Compose page content
 * (Indo-Pak HD/vector, Imla'i HD/vector, or Rasm Uthmani) and renders realistic arc-length
 * curled leaves on swipe/turn without darkening or obscuring ayahs.
 */
@Composable
fun RealPageTurnSingleBook(
    currentPage: Int,
    minPage: Int = 1,
    maxPage: Int = 604,
    isZoomed: Boolean,
    isNight: Boolean,
    refreshSignature: Any?,
    onPageCommitted: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestCurrentPage by rememberUpdatedState(currentPage)
    val latestOnPageCommitted by rememberUpdatedState(onPageCommitted)
    val latestIsZoomed by rememberUpdatedState(isZoomed)

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val bitmapCache = remember { mutableStateMapOf<Int, Bitmap>() }
    val pageLayers = remember { mutableMapOf<Int, GraphicsLayer>() }

    // Turn state: 0 = idle, +1 = forward (L->R drag to page+1), -1 = backward (R->L drag to page-1)
    var turnDirection by remember { mutableIntStateOf(0) }
    var turnOriginPage by remember { mutableIntStateOf(currentPage) }
    var isSettling by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val animProgress = remember { Animatable(0f) }

    val activeProgress = if (isSettling) animProgress.value else dragProgress
    val isTurning = turnDirection != 0

    // Evict distant cached snapshots and force re-capture when script/night/selection changes
    LaunchedEffect(refreshSignature) {
        bitmapCache.clear()
    }

    DisposableEffect(Unit) {
        onDispose {
            bitmapCache.clear()
        }
    }

    val paperTone = remember(isNight) {
        if (isNight) Color(0xFF1A1E26) else PaperLight
    }
    val foldRimColor = remember(isNight) {
        if (isNight) Color(0x558CA4C8) else GoldAccent.copy(alpha = 0.42f)
    }

    fun layerFor(pg: Int): GraphicsLayer {
        return pageLayers[pg] ?: error("Missing layer for $pg")
    }

    suspend fun capturePageIfReady(pg: Int) {
        if (pg !in minPage..maxPage) return
        val layer = pageLayers[pg] ?: return
        runCatching {
            val img = layer.toImageBitmap()
            val bmp = img.asAndroidBitmap()
            if (bmp.width > 1 && bmp.height > 1) {
                bitmapCache[pg] = bmp
            }
        }
    }

    // Periodically capture active & neighbor pages while idle so drag starts instantaneously
    LaunchedEffect(currentPage, refreshSignature, viewportSize, isTurning) {
        if (!isTurning && viewportSize.width > 10 && viewportSize.height > 10) {
            delay(90)
            capturePageIfReady(currentPage)
            capturePageIfReady(currentPage + 1)
            capturePageIfReady(currentPage - 1)
            // Keep memory tidy: retain +-2 pages around current
            val keysToDrop = bitmapCache.keys.filter { abs(it - currentPage) > 2 }
            keysToDrop.forEach { bitmapCache.remove(it) }
        }
    }

    val currLayer = rememberGraphicsLayer()
    val nextLayer = rememberGraphicsLayer()
    val prevLayer = rememberGraphicsLayer()
    pageLayers[currentPage] = currLayer
    if (currentPage + 1 <= maxPage) pageLayers[currentPage + 1] = nextLayer
    if (currentPage - 1 >= minPage) pageLayers[currentPage - 1] = prevLayer

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .pointerInput(isZoomed) {
                if (isZoomed) return@pointerInput
                var dir = 0
                var startDragX = 0f
                var lastX = 0f
                var lastTimeMs = 0L
                var velocityPxPerSec = 0f

                detectHorizontalDragGestures(
                    onDragStart = {
                        if (isSettling || latestIsZoomed) return@detectHorizontalDragGestures
                        dir = 0
                        startDragX = 0f
                        lastX = 0f
                        velocityPxPerSec = 0f
                        lastTimeMs = System.nanoTime() / 1_000_000L
                    },
                    onDragCancel = {
                        if (dir != 0 && !isSettling) {
                            isSettling = true
                            val target = 0f
                            scope.launch {
                                animProgress.snapTo(dragProgress)
                                animProgress.animateTo(
                                    target,
                                    animationSpec = tween(260, easing = PageSettleEasing)
                                )
                                turnDirection = 0
                                dragProgress = 0f
                                isSettling = false
                            }
                        }
                        dir = 0
                    },
                    onDragEnd = {
                        if (dir != 0 && !isSettling) {
                            val w = viewportSize.width.toFloat().coerceAtLeast(300f)
                            val forwardVel = if (dir > 0) velocityPxPerSec else -velocityPxPerSec
                            val target = MeshTurnMath.resolveReleaseTarget(
                                progress = dragProgress,
                                forwardVelocityPxPerSec = forwardVel,
                                pageWidthPx = w
                            )
                            val committedDir = dir
                            val origin = turnOriginPage
                            val destPage = (origin + committedDir).coerceIn(minPage, maxPage)
                            val durMs = (220 + (abs(target - dragProgress) * 320f).roundToInt()).coerceIn(180, 520)
                            isSettling = true
                            scope.launch {
                                animProgress.snapTo(dragProgress)
                                animProgress.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = durMs, easing = PageSettleEasing)
                                )
                                if (target >= 0.99f && destPage != origin) {
                                    latestOnPageCommitted(destPage)
                                }
                                turnDirection = 0
                                dragProgress = 0f
                                isSettling = false
                            }
                        }
                        dir = 0
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (latestIsZoomed || isSettling) return@detectHorizontalDragGestures
                        val w = viewportSize.width.toFloat().coerceAtLeast(300f)
                        val nowMs = System.nanoTime() / 1_000_000L
                        val dt = (nowMs - lastTimeMs).coerceAtLeast(1L)
                        velocityPxPerSec = dragAmount / dt * 1000f
                        lastTimeMs = nowMs
                        startDragX += dragAmount

                        if (dir == 0) {
                            if (abs(startDragX) < 6f) return@detectHorizontalDragGestures
                            val origin = latestCurrentPage
                            // RTL Arabic/Urdu Mushaf: drag L->R turns forward (+1), drag R->L turns back (-1)
                            val chosenDir = if (startDragX > 0f) 1 else -1
                            val targetPg = origin + chosenDir
                            if (targetPg !in minPage..maxPage) {
                                return@detectHorizontalDragGestures
                            }
                            dir = chosenDir
                            turnOriginPage = origin
                            turnDirection = chosenDir
                            scope.launch {
                                capturePageIfReady(origin)
                                capturePageIfReady(targetPg)
                            }
                        }

                        change.consume()
                        val rawP = if (dir > 0) startDragX / w else -startDragX / w
                        dragProgress = rawP.coerceIn(0f, 1f)
                        lastX += dragAmount
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Off-visual pre-recorded adjacent pages sitting directly behind active leaf
        if (currentPage - 1 >= minPage) {
            key("buf_${currentPage - 1}") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            prevLayer.record { this@drawWithContent.drawContent() }
                        }
                ) {
                    pageContent(currentPage - 1)
                }
            }
        }
        if (currentPage + 1 <= maxPage) {
            key("buf_${currentPage + 1}") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            nextLayer.record { this@drawWithContent.drawContent() }
                        }
                ) {
                    pageContent(currentPage + 1)
                }
            }
        }

        // Live active interactive Compose page (visible when idle; kept ready & recorded during idle)
        key("active_$currentPage") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        currLayer.record { this@drawWithContent.drawContent() }
                        if (!isTurning) {
                            drawLayer(currLayer)
                        }
                    }
            ) {
                pageContent(currentPage)
            }
        }

        // Realistic 3D curved sheet canvas rendered cleanly during active drag / settle
        if (isTurning) {
            val basePage = if (turnDirection > 0) turnOriginPage + 1 else turnOriginPage
            val turningLeafPage = if (turnDirection > 0) turnOriginPage else turnOriginPage - 1
            val effectiveProgress = if (turnDirection > 0) activeProgress else 1f - activeProgress

            val baseBitmap = bitmapCache[basePage]
            val leafBitmap = bitmapCache[turningLeafPage]

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas

                val geom = MeshTurnMath.computeRtlSinglePageCurl(
                    progress = effectiveProgress,
                    spineX = w,
                    centerY = h * 0.5f,
                    pageW = w,
                    pageH = h
                )

                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    val paperArgb = paperTone.toArgb()
                    val rimArgb = foldRimColor.toArgb()

                    // 1. Crisp, 100% bright destination page revealed underneath (no dark cast shadow!)
                    if (baseBitmap != null && !baseBitmap.isRecycled) {
                        val basePaint = Paint(Paint.FILTER_BITMAP_FLAG)
                        nc.drawBitmap(
                            baseBitmap,
                            null,
                            android.graphics.RectF(0f, 0f, w, h),
                            basePaint
                        )
                    } else {
                        nc.drawColor(paperArgb)
                    }

                    // 2. Turned curling leaf above base page (sorted back-to-front by strip Z depth)
                    drawCurledLeafStrips(
                        nativeCanvas = nc,
                        geom = geom,
                        frontBitmap = leafBitmap,
                        backBitmap = null,
                        isForwardFromLeft = true,
                        singlePageMode = true,
                        paperFallbackArgb = paperArgb,
                        foldRimArgb = rimArgb
                    )
                }
            }
        }
    }
}

/**
 * Two-page RTL landscape open spread with center spine & realistic 3D leaf turning.
 */
@Composable
fun RealPageTurnSpreadBook(
    currentSpreadIdx: Int,
    maxSpreadIdx: Int = 301,
    isZoomed: Boolean,
    isNight: Boolean,
    refreshSignature: Any?,
    onSpreadCommitted: (Int) -> Unit,
    modifier: Modifier = Modifier,
    spreadContent: @Composable (spreadIdx: Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestSpreadIdx by rememberUpdatedState(currentSpreadIdx)
    val latestOnSpreadCommitted by rememberUpdatedState(onSpreadCommitted)
    val latestIsZoomed by rememberUpdatedState(isZoomed)

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val spreadBitmapCache = remember { mutableStateMapOf<Int, Bitmap>() }
    val spreadLayers = remember { mutableMapOf<Int, GraphicsLayer>() }

    var turnDirection by remember { mutableIntStateOf(0) } // +1 L->R (next), -1 R->L (prev)
    var turnOriginSpread by remember { mutableIntStateOf(currentSpreadIdx) }
    var isSettling by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val animProgress = remember { Animatable(0f) }

    val activeProgress = if (isSettling) animProgress.value else dragProgress
    val isTurning = turnDirection != 0

    LaunchedEffect(refreshSignature) {
        spreadBitmapCache.clear()
    }

    DisposableEffect(Unit) {
        onDispose {
            spreadBitmapCache.clear()
        }
    }

    val paperTone = remember(isNight) {
        if (isNight) Color(0xFF1A1E26) else PaperLight
    }
    val foldRimColor = remember(isNight) {
        if (isNight) Color(0x558CA4C8) else GoldAccent.copy(alpha = 0.42f)
    }

    suspend fun captureSpreadIfReady(spreadIdx: Int) {
        if (spreadIdx !in 0..maxSpreadIdx) return
        val layer = spreadLayers[spreadIdx] ?: return
        runCatching {
            val bmp = layer.toImageBitmap().asAndroidBitmap()
            if (bmp.width > 1 && bmp.height > 1) {
                spreadBitmapCache[spreadIdx] = bmp
            }
        }
    }

    LaunchedEffect(currentSpreadIdx, refreshSignature, viewportSize, isTurning) {
        if (!isTurning && viewportSize.width > 10 && viewportSize.height > 10) {
            delay(90)
            captureSpreadIfReady(currentSpreadIdx)
            captureSpreadIfReady(currentSpreadIdx + 1)
            captureSpreadIfReady(currentSpreadIdx - 1)
            val keysToDrop = spreadBitmapCache.keys.filter { abs(it - currentSpreadIdx) > 2 }
            keysToDrop.forEach { spreadBitmapCache.remove(it) }
        }
    }

    val currLayer = rememberGraphicsLayer()
    val nextLayer = rememberGraphicsLayer()
    val prevLayer = rememberGraphicsLayer()
    spreadLayers[currentSpreadIdx] = currLayer
    if (currentSpreadIdx + 1 <= maxSpreadIdx) spreadLayers[currentSpreadIdx + 1] = nextLayer
    if (currentSpreadIdx - 1 >= 0) spreadLayers[currentSpreadIdx - 1] = prevLayer

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .pointerInput(isZoomed) {
                if (isZoomed) return@pointerInput
                var dir = 0
                var startDragX = 0f
                var lastTimeMs = 0L
                var velocityPxPerSec = 0f

                detectHorizontalDragGestures(
                    onDragStart = {
                        if (isSettling || latestIsZoomed) return@detectHorizontalDragGestures
                        dir = 0
                        startDragX = 0f
                        velocityPxPerSec = 0f
                        lastTimeMs = System.nanoTime() / 1_000_000L
                    },
                    onDragCancel = {
                        if (dir != 0 && !isSettling) {
                            isSettling = true
                            scope.launch {
                                animProgress.snapTo(dragProgress)
                                animProgress.animateTo(0f, tween(260, easing = PageSettleEasing))
                                turnDirection = 0
                                dragProgress = 0f
                                isSettling = false
                            }
                        }
                        dir = 0
                    },
                    onDragEnd = {
                        if (dir != 0 && !isSettling) {
                            val halfW = (viewportSize.width * 0.5f).coerceAtLeast(220f)
                            val forwardVel = if (dir > 0) velocityPxPerSec else -velocityPxPerSec
                            val target = MeshTurnMath.resolveReleaseTarget(dragProgress, forwardVel, halfW)
                            val committedDir = dir
                            val origin = turnOriginSpread
                            val destSpread = (origin + committedDir).coerceIn(0, maxSpreadIdx)
                            val durMs = (240 + (abs(target - dragProgress) * 340f).roundToInt()).coerceIn(200, 560)
                            isSettling = true
                            scope.launch {
                                animProgress.snapTo(dragProgress)
                                animProgress.animateTo(target, tween(durMs, easing = PageSettleEasing))
                                if (target >= 0.99f && destSpread != origin) {
                                    latestOnSpreadCommitted(destSpread)
                                }
                                turnDirection = 0
                                dragProgress = 0f
                                isSettling = false
                            }
                        }
                        dir = 0
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (latestIsZoomed || isSettling) return@detectHorizontalDragGestures
                        val halfW = (viewportSize.width * 0.5f).coerceAtLeast(220f)
                        val nowMs = System.nanoTime() / 1_000_000L
                        val dt = (nowMs - lastTimeMs).coerceAtLeast(1L)
                        velocityPxPerSec = dragAmount / dt * 1000f
                        lastTimeMs = nowMs
                        startDragX += dragAmount

                        if (dir == 0) {
                            if (abs(startDragX) < 6f) return@detectHorizontalDragGestures
                            val origin = latestSpreadIdx
                            val chosenDir = if (startDragX > 0f) 1 else -1
                            val targetSpread = origin + chosenDir
                            if (targetSpread !in 0..maxSpreadIdx) return@detectHorizontalDragGestures
                            dir = chosenDir
                            turnOriginSpread = origin
                            turnDirection = chosenDir
                            scope.launch {
                                captureSpreadIfReady(origin)
                                captureSpreadIfReady(targetSpread)
                            }
                        }
                        change.consume()
                        val rawP = if (dir > 0) startDragX / halfW else -startDragX / halfW
                        dragProgress = rawP.coerceIn(0f, 1f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (currentSpreadIdx - 1 >= 0) {
            key("spread_buf_${currentSpreadIdx - 1}") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            prevLayer.record { this@drawWithContent.drawContent() }
                        }
                ) {
                    spreadContent(currentSpreadIdx - 1)
                }
            }
        }
        if (currentSpreadIdx + 1 <= maxSpreadIdx) {
            key("spread_buf_${currentSpreadIdx + 1}") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            nextLayer.record { this@drawWithContent.drawContent() }
                        }
                ) {
                    spreadContent(currentSpreadIdx + 1)
                }
            }
        }

        key("spread_active_$currentSpreadIdx") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        currLayer.record { this@drawWithContent.drawContent() }
                        if (!isTurning) {
                            drawLayer(currLayer)
                        }
                    }
            ) {
                spreadContent(currentSpreadIdx)
            }
        }

        if (isTurning) {
            val isForward = turnDirection > 0
            val curSpreadBmp = spreadBitmapCache[turnOriginSpread]
            val targetSpreadBmp = spreadBitmapCache[turnOriginSpread + turnDirection]

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val halfW = w * 0.5f
                if (halfW <= 1f || h <= 1f) return@Canvas

                val geom = MeshTurnMath.computeRtlSpreadPageCurl(
                    progress = activeProgress,
                    isForwardTurn = isForward,
                    spineX = halfW,
                    centerY = h * 0.5f,
                    pageW = halfW,
                    pageH = h
                )

                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    val paperArgb = paperTone.toArgb()
                    val rimArgb = foldRimColor.toArgb()
                    val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)

                    // Left base half: destination spread on forward turn; current spread on backward turn
                    val leftBaseBmp = if (isForward) targetSpreadBmp else curSpreadBmp
                    if (leftBaseBmp != null && !leftBaseBmp.isRecycled) {
                        val bw = leftBaseBmp.width
                        val bh = leftBaseBmp.height
                        nc.drawBitmap(
                            leftBaseBmp,
                            android.graphics.Rect(0, 0, bw / 2, bh),
                            android.graphics.RectF(0f, 0f, halfW, h),
                            bmpPaint
                        )
                    } else {
                        nc.drawRect(0f, 0f, halfW, h, Paint().apply { color = paperArgb })
                    }

                    // Right base half: current spread on forward turn; destination spread on backward turn
                    val rightBaseBmp = if (isForward) curSpreadBmp else targetSpreadBmp
                    if (rightBaseBmp != null && !rightBaseBmp.isRecycled) {
                        val bw = rightBaseBmp.width
                        val bh = rightBaseBmp.height
                        nc.drawBitmap(
                            rightBaseBmp,
                            android.graphics.Rect(bw / 2, 0, bw, bh),
                            android.graphics.RectF(halfW, 0f, w, h),
                            bmpPaint
                        )
                    } else {
                        nc.drawRect(halfW, 0f, w, h, Paint().apply { color = paperArgb })
                    }

                    // Turning spread leaf: front side comes from current spread's turning half;
                    // back/verso side comes from destination spread's newly-revealed half!
                    val frontHalfRect = if (isForward) 0 else 1 // 0 = left half [0..0.5], 1 = right half [0.5..1]
                    drawSpreadCurledLeafStrips(
                        nativeCanvas = nc,
                        geom = geom,
                        frontSpreadBitmap = curSpreadBmp,
                        backSpreadBitmap = targetSpreadBmp,
                        isForwardFromLeft = isForward,
                        frontHalfIndex = frontHalfRect,
                        paperFallbackArgb = paperArgb,
                        foldRimArgb = rimArgb
                    )
                }
            }
        }
    }
}

private fun drawCurledLeafStrips(
    nativeCanvas: android.graphics.Canvas,
    geom: MeshTurnMath.CurlGeometry,
    frontBitmap: Bitmap?,
    backBitmap: Bitmap?,
    isForwardFromLeft: Boolean,
    singlePageMode: Boolean,
    paperFallbackArgb: Int,
    foldRimArgb: Int
) {
    val seg = geom.segments
    // Sort strips back-to-front by average Z height for clean fold self-occlusion
    val order = (0 until seg).sortedBy { i -> 0.5f * (geom.z[i] + geom.z[i + 1]) }
    val matrix = Matrix()
    val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paperFallbackArgb
        style = Paint.Style.FILL
    }
    val stripPath = Path()
    val srcPts = FloatArray(8)
    val dstPts = FloatArray(8)

    for (i in order) {
        val front = geom.isFrontFacing[i] || geom.isFrontFacing[i + 1]
        val x0 = geom.sx[i]
        val x1 = geom.sx[i + 1]
        // Tiny sub-pixel overlap prevents vertical hairline seams between quads
        val sign = if (x1 >= x0) 1f else -1f
        val x0Pad = x0 - sign * 0.55f
        val x1Pad = x1 + sign * 0.55f

        dstPts[0] = x0Pad; dstPts[1] = geom.topY[i]
        dstPts[2] = x1Pad; dstPts[3] = geom.topY[i + 1]
        dstPts[4] = x1Pad; dstPts[5] = geom.botY[i + 1]
        dstPts[6] = x0Pad; dstPts[7] = geom.botY[i]

        val bmp = if (front) frontBitmap else backBitmap
        if (bmp != null && !bmp.isRecycled && (front || !singlePageMode)) {
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            val u0Raw = i.toFloat() / seg
            val u1Raw = (i + 1).toFloat() / seg
            val (u0, u1) = if (isForwardFromLeft) {
                if (front) (1f - u0Raw) to (1f - u1Raw) else u0Raw to u1Raw
            } else {
                if (front) u0Raw to u1Raw else (1f - u0Raw) to (1f - u1Raw)
            }
            srcPts[0] = u0 * bw; srcPts[1] = 0f
            srcPts[2] = u1 * bw; srcPts[3] = 0f
            srcPts[4] = u1 * bw; srcPts[5] = bh
            srcPts[6] = u0 * bw; srcPts[7] = bh

            if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                nativeCanvas.drawBitmap(bmp, matrix, bmpPaint)
            }
        } else {
            stripPath.reset()
            stripPath.moveTo(dstPts[0], dstPts[1])
            stripPath.lineTo(dstPts[2], dstPts[3])
            stripPath.lineTo(dstPts[4], dstPts[5])
            stripPath.lineTo(dstPts[6], dstPts[7])
            stripPath.close()
            nativeCanvas.drawPath(stripPath, paperPaint)
        }
    }

    // Delicate 1.2px warm outer paper rim on the curled free edge (zero dark shadowing)
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foldRimArgb
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }
    nativeCanvas.drawLine(
        geom.sx[seg],
        geom.topY[seg],
        geom.sx[seg],
        geom.botY[seg],
        rimPaint
    )
}

private fun drawSpreadCurledLeafStrips(
    nativeCanvas: android.graphics.Canvas,
    geom: MeshTurnMath.CurlGeometry,
    frontSpreadBitmap: Bitmap?,
    backSpreadBitmap: Bitmap?,
    isForwardFromLeft: Boolean,
    frontHalfIndex: Int,
    paperFallbackArgb: Int,
    foldRimArgb: Int
) {
    val seg = geom.segments
    val order = (0 until seg).sortedBy { i -> 0.5f * (geom.z[i] + geom.z[i + 1]) }
    val matrix = Matrix()
    val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paperFallbackArgb
        style = Paint.Style.FILL
    }
    val stripPath = Path()
    val srcPts = FloatArray(8)
    val dstPts = FloatArray(8)

    for (i in order) {
        val front = geom.isFrontFacing[i] || geom.isFrontFacing[i + 1]
        val x0 = geom.sx[i]
        val x1 = geom.sx[i + 1]
        val sign = if (x1 >= x0) 1f else -1f
        val x0Pad = x0 - sign * 0.55f
        val x1Pad = x1 + sign * 0.55f

        dstPts[0] = x0Pad; dstPts[1] = geom.topY[i]
        dstPts[2] = x1Pad; dstPts[3] = geom.topY[i + 1]
        dstPts[4] = x1Pad; dstPts[5] = geom.botY[i + 1]
        dstPts[6] = x0Pad; dstPts[7] = geom.botY[i]

        val bmp = if (front) frontSpreadBitmap else backSpreadBitmap
        if (bmp != null && !bmp.isRecycled) {
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            val halfStart = if (front) frontHalfIndex * 0.5f else (1 - frontHalfIndex) * 0.5f
            val u0Raw = i.toFloat() / seg
            val u1Raw = (i + 1).toFloat() / seg
            val (localU0, localU1) = if (isForwardFromLeft) {
                if (front) (1f - u0Raw) to (1f - u1Raw) else u0Raw to u1Raw
            } else {
                if (front) u0Raw to u1Raw else (1f - u0Raw) to (1f - u1Raw)
            }
            val gx0 = (halfStart + localU0 * 0.5f) * bw
            val gx1 = (halfStart + localU1 * 0.5f) * bw

            srcPts[0] = gx0; srcPts[1] = 0f
            srcPts[2] = gx1; srcPts[3] = 0f
            srcPts[4] = gx1; srcPts[5] = bh
            srcPts[6] = gx0; srcPts[7] = bh

            if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                nativeCanvas.drawBitmap(bmp, matrix, bmpPaint)
            }
        } else {
            stripPath.reset()
            stripPath.moveTo(dstPts[0], dstPts[1])
            stripPath.lineTo(dstPts[2], dstPts[3])
            stripPath.lineTo(dstPts[4], dstPts[5])
            stripPath.lineTo(dstPts[6], dstPts[7])
            stripPath.close()
            nativeCanvas.drawPath(stripPath, paperPaint)
        }
    }

    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foldRimArgb
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }
    nativeCanvas.drawLine(
        geom.sx[seg],
        geom.topY[seg],
        geom.sx[seg],
        geom.botY[seg],
        rimPaint
    )
}
