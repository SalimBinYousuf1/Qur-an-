package com.example.feature.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.formatNumber
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

internal object PageDialMath {
    const val MIN_PAGE = 1
    const val MAX_PAGE = 604
    const val HOLD_DELAY_MS = 250L
    const val DEG_PER_STEP = 16f
    const val MAX_VISIBLE_RADIUS = 2.6f
    const val FADE_START_RADIUS = 1.6f

    fun tickAlpha(offsetSteps: Float): Float {
        val dist = abs(offsetSteps)
        return when {
            dist >= MAX_VISIBLE_RADIUS -> 0f
            dist <= FADE_START_RADIUS -> 1f
            else -> (1f - (dist - FADE_START_RADIUS) / (MAX_VISIBLE_RADIUS - FADE_START_RADIUS)).coerceIn(0f, 1f)
        }
    }

    fun snapTargetPage(
        position: Float,
        minPage: Int = MIN_PAGE,
        maxPage: Int = MAX_PAGE
    ): Int = position.roundToInt().coerceIn(minPage, maxPage)

    fun applyDragDelta(
        currentPos: Float,
        dragDeltaPx: Float,
        stepPx: Float,
        minPage: Int = MIN_PAGE,
        maxPage: Int = MAX_PAGE
    ): Float {
        if (stepPx <= 0f) return currentPos
        // Arabic RTL Mushaf order: higher pages sit left, lower pages right;
        // dragging finger right brings higher pages from the left into center.
        val rawNext = currentPos + (dragDeltaPx / stepPx)
        val minF = minPage.toFloat()
        val maxF = maxPage.toFloat()
        return when {
            rawNext < minF -> (minF + (rawNext - minF) * 0.22f).coerceAtLeast(minF - 0.35f)
            rawNext > maxF -> (maxF + (rawNext - maxF) * 0.22f).coerceAtMost(maxF + 0.35f)
            else -> rawNext
        }
    }

    fun stepBackward(currentPage: Int, minPage: Int = MIN_PAGE): Int =
        if (currentPage > minPage) currentPage - 1 else minPage

    fun stepForward(currentPage: Int, maxPage: Int = MAX_PAGE): Int =
        if (currentPage < maxPage) currentPage + 1 else maxPage
}

internal val PageDialTriggerSize = 36.dp

private val DialEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val SpeedoGold = Color(0xFFFFD60A)
private val SpeedoCrownDark = Color(0xFF20242B)
private val SpeedoBodyDark = Color(0xFF15181D)
private val SpeedoTriggerDark = Color(0xFF16191E)
private val SpeedoRim = Color(0xFF39404B)
private val SpeedoRimHighlight = Color(0xFF6E7785)
private val SpeedoTickWhite = Color(0xFFEFF3F8)
private val SpeedoLabelMuted = Color(0xFFC5CCD6)
private val DialCloseRed = Color(0xFFEF4444)
private val DialCloseFill = Color(0xFF331418)
private val DialCloseFillPressed = Color(0xFF471C22)

/**
 * Sleek motorcycle/bike speedometer-inspired 5-number mini rotary arc page dial (1..604).
 * - Compact circular digit trigger below Mushaf calligraphy.
 * - Hold >= 250ms opens the true circular speedometer arc right above the digit.
 * - Drag smoothly across 1..604 (or tap left/right on the arc to step backward > 1 / forward < 604).
 * - Tap the digit button while open or tap anywhere outside the dial to close smoothly.
 */
@Composable
fun PageArcDial(
    currentPage: Int,
    arcOpen: Boolean,
    onArcOpenChange: (Boolean) -> Unit,
    onPageSelected: (Int) -> Unit,
    isNight: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    maxPage: Int = PageDialMath.MAX_PAGE,
    displayOffset: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val latestMaxPage by rememberUpdatedState(maxPage.coerceAtLeast(PageDialMath.MIN_PAGE))
    val latestCurrentPage by rememberUpdatedState(currentPage.coerceIn(PageDialMath.MIN_PAGE, latestMaxPage))
    val latestArcOpen by rememberUpdatedState(arcOpen)
    val latestOnPageSelected by rememberUpdatedState(onPageSelected)
    val latestOnArcOpenChange by rememberUpdatedState(onArcOpenChange)

    var smoothPos by remember { mutableFloatStateOf(latestCurrentPage.toFloat()) }
    var lastHapticPage by remember { mutableIntStateOf(latestCurrentPage) }
    var isHoldingTrigger by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var momentumJob by remember { mutableStateOf<Job?>(null) }

    val stepPx = with(density) { 40.dp.toPx() }
    val snapAnim = remember { Animatable(latestCurrentPage.toFloat()) }

    LaunchedEffect(latestCurrentPage, arcOpen, isDragging) {
        if (!isDragging && (momentumJob == null || momentumJob?.isActive != true)) {
            val target = latestCurrentPage.toFloat()
            if (abs(smoothPos - target) > 0.01f) {
                smoothPos = target
            }
            lastHapticPage = latestCurrentPage
        }
    }

    fun emitHapticIfChanged(candidatePage: Int) {
        if (candidatePage != lastHapticPage) {
            lastHapticPage = candidatePage
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun settleToNearest(withVelocityStepsPerSec: Float = 0f, commitNow: Boolean = true) {
        momentumJob?.cancel()
        momentumJob = scope.launch {
            isDragging = false
            var velSteps = withVelocityStepsPerSec
            if (abs(velSteps) > 0.35f) {
                var lastNanos = 0L
                while (abs(velSteps) > 0.2f) {
                    val dt = withFrameNanos { now ->
                        val d = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                        lastNanos = now
                        d
                    }
                    val next = smoothPos + velSteps * dt
                    if (next < PageDialMath.MIN_PAGE.toFloat()) {
                        smoothPos = PageDialMath.MIN_PAGE.toFloat()
                        break
                    }
                    if (next > latestMaxPage.toFloat()) {
                        smoothPos = latestMaxPage.toFloat()
                        break
                    }
                    smoothPos = next
                    emitHapticIfChanged(PageDialMath.snapTargetPage(next, maxPage = latestMaxPage))
                    velSteps *= 0.89f
                }
            }
            val targetPage = PageDialMath.snapTargetPage(smoothPos, maxPage = latestMaxPage)
            snapAnim.snapTo(smoothPos)
            snapAnim.animateTo(
                targetValue = targetPage.toFloat(),
                animationSpec = tween(durationMillis = 150, easing = DialEaseOut)
            ) {
                smoothPos = value
            }
            smoothPos = targetPage.toFloat()
            emitHapticIfChanged(targetPage)
            if (commitNow && targetPage != latestCurrentPage) {
                latestOnPageSelected(targetPage)
            }
        }
    }

    fun stepToPage(target: Int) {
        val clamped = target.coerceIn(PageDialMath.MIN_PAGE, latestMaxPage)
        if (clamped == PageDialMath.snapTargetPage(smoothPos, maxPage = latestMaxPage) && clamped == latestCurrentPage) return
        momentumJob?.cancel()
        momentumJob = scope.launch {
            snapAnim.snapTo(smoothPos)
            snapAnim.animateTo(
                targetValue = clamped.toFloat(),
                animationSpec = tween(durationMillis = 170, easing = DialEaseOut)
            ) {
                smoothPos = value
            }
            smoothPos = clamped.toFloat()
            emitHapticIfChanged(clamped)
            if (clamped != latestCurrentPage) {
                latestOnPageSelected(clamped)
            }
        }
    }

    val displayedPage = if (arcOpen) PageDialMath.snapTargetPage(smoothPos, maxPage = latestMaxPage) else latestCurrentPage

    Column(
        modifier = modifier.widthIn(min = 48.dp, max = 280.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = arcOpen,
            enter = fadeIn(tween(200, easing = DialEaseOut)) +
                slideInVertically(tween(240, easing = DialEaseOut)) { it / 4 } +
                scaleIn(
                    animationSpec = tween(240, easing = DialEaseOut),
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 1f)
                ),
            exit = fadeOut(tween(180, easing = DialEaseOut)) +
                slideOutVertically(tween(180, easing = DialEaseOut)) { it / 5 } +
                scaleOut(
                    animationSpec = tween(180, easing = DialEaseOut),
                    targetScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 1f)
                )
        ) {
            Box(
                modifier = Modifier
                    .width(276.dp)
                    .height(104.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Sleek true-circular speedometer arc dome
                SpeedometerArcDome(
                    smoothPos = smoothPos,
                    activeInt = displayedPage,
                    minPage = PageDialMath.MIN_PAGE,
                    maxPage = latestMaxPage,
                    displayOffset = displayOffset,
                    isArabic = isArabic,
                    modifier = Modifier
                        .width(276.dp)
                        .height(74.dp)
                        .testTag("page_dial_dome")
                        .pointerInput(latestMaxPage) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                momentumJob?.cancel()
                                isDragging = true
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                var totalDrag = 0f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        change.consume()
                                        totalDrag += abs(delta.x)
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val next = PageDialMath.applyDragDelta(
                                            currentPos = smoothPos,
                                            dragDeltaPx = delta.x,
                                            stepPx = stepPx,
                                            maxPage = latestMaxPage
                                        )
                                        smoothPos = next
                                        emitHapticIfChanged(PageDialMath.snapTargetPage(next, maxPage = latestMaxPage))
                                    }
                                }

                                if (totalDrag < viewConfig.touchSlop) {
                                    isDragging = false
                                    val centerX = size.width / 2f
                                    val cur = PageDialMath.snapTargetPage(smoothPos, maxPage = latestMaxPage)
                                    // Arabic RTL order: left side holds higher pages (forward), right side holds lower pages (backward)
                                    when {
                                        down.position.x < centerX - 20f && cur < latestMaxPage ->
                                            stepToPage(PageDialMath.stepForward(cur, maxPage = latestMaxPage))
                                        down.position.x > centerX + 20f && cur > PageDialMath.MIN_PAGE ->
                                            stepToPage(PageDialMath.stepBackward(cur))
                                        else -> settleToNearest(0f)
                                    }
                                } else {
                                    val vxPxPerSec = velocityTracker.calculateVelocity().x
                                    val vxStepsPerSec = (vxPxPerSec / stepPx).coerceIn(-22f, 22f)
                                    settleToNearest(withVelocityStepsPerSec = vxStepsPerSec)
                                }
                            }
                        }
                )

                // Crisp floating readout at crown (zero boxy background, crisp text shadow)
                Text(
                    text = formatNumber(displayedPage + displayOffset, isArabic),
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    color = SpeedoGold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .testTag("page_dial_readout")
                )

                // Hairline glowing center needle sitting cleanly at apex of speedometer rim
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 21.dp)
                        .width(2.dp)
                        .height(10.dp)
                        .background(SpeedoGold, RoundedCornerShape(2.dp))
                )
            }
        }

        // Sleek compact 36dp circular trigger digit inside an accessible 48dp touch target;
        // smoothly turns into a crisp red X when open so users know tapping closes the dial.
        val triggerFill by animateColorAsState(
            targetValue = when {
                arcOpen && isHoldingTrigger -> DialCloseFillPressed
                arcOpen -> DialCloseFill
                isHoldingTrigger -> Color(0xFF242830)
                else -> SpeedoTriggerDark
            },
            animationSpec = tween(durationMillis = 180, easing = DialEaseOut),
            label = "dial_trigger_fill"
        )
        val triggerBorder by animateColorAsState(
            targetValue = if (arcOpen) DialCloseRed.copy(alpha = 0.92f) else Color(0xFF333942),
            animationSpec = tween(durationMillis = 180, easing = DialEaseOut),
            label = "dial_trigger_border"
        )
        val triggerContentDesc = if (arcOpen) "Close page dial" else "Page ${displayedPage + displayOffset}"
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = triggerContentDesc
                }
                .testTag("page_dial_trigger")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val wasOpenOnDown = latestArcOpen
                        var openedByThisHold = false
                        var scrubbed = false
                        isHoldingTrigger = true
                        momentumJob?.cancel()

                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val holdJob = scope.launch {
                            delay(PageDialMath.HOLD_DELAY_MS)
                            if (!wasOpenOnDown) {
                                openedByThisHold = true
                                smoothPos = latestCurrentPage.toFloat()
                                latestOnArcOpenChange(true)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }

                        var totalDragX = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (openedByThisHold || latestArcOpen) {
                                    totalDragX += abs(delta.x)
                                    if (totalDragX >= viewConfig.touchSlop * 0.5f) {
                                        scrubbed = true
                                        isDragging = true
                                        val next = PageDialMath.applyDragDelta(
                                            currentPos = smoothPos,
                                            dragDeltaPx = delta.x,
                                            stepPx = stepPx,
                                            maxPage = latestMaxPage
                                        )
                                        smoothPos = next
                                        emitHapticIfChanged(PageDialMath.snapTargetPage(next, maxPage = latestMaxPage))
                                    }
                                }
                            }
                        }

                        holdJob.cancel()
                        isHoldingTrigger = false

                        if (scrubbed) {
                            val vxPxPerSec = velocityTracker.calculateVelocity().x
                            val vxStepsPerSec = (vxPxPerSec / stepPx).coerceIn(-22f, 22f)
                            settleToNearest(withVelocityStepsPerSec = vxStepsPerSec)
                        } else if (wasOpenOnDown && !openedByThisHold) {
                            settleToNearest(0f)
                            latestOnArcOpenChange(false)
                        } else if (!wasOpenOnDown && !openedByThisHold) {
                            smoothPos = latestCurrentPage.toFloat()
                            latestOnArcOpenChange(true)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .shadow(elevation = if (isNight) 6.dp else 4.dp, shape = CircleShape, clip = false)
                    .graphicsLayer {
                        val s = if (isHoldingTrigger) 0.90f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .defaultMinSize(minWidth = PageDialTriggerSize, minHeight = PageDialTriggerSize)
                    .clip(CircleShape)
                    .background(triggerFill)
                    .border(if (arcOpen) 1.4.dp else 1.dp, triggerBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = arcOpen,
                    transitionSpec = {
                        (fadeIn(tween(170, easing = DialEaseOut)) + scaleIn(tween(190, easing = DialEaseOut), initialScale = 0.65f)) togetherWith
                            (fadeOut(tween(120, easing = DialEaseOut)) + scaleOut(tween(120, easing = DialEaseOut), targetScale = 0.65f))
                    },
                    label = "dial_trigger_glyph"
                ) { isOpen ->
                    if (isOpen) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = DialCloseRed,
                            modifier = Modifier
                                .padding(7.dp)
                                .width(20.dp)
                                .height(20.dp)
                                .testTag("page_dial_close_icon")
                        )
                    } else {
                        Text(
                            text = formatNumber(displayedPage + displayOffset, isArabic),
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = SpeedoGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedometerArcDome(
    smoothPos: Float,
    activeInt: Int,
    minPage: Int,
    maxPage: Int,
    displayOffset: Int = 0,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val wheelRadiusPx = with(density) { 145.dp.toPx() }
    val tickTopOffsetPx = with(density) { 7.dp.toPx() }
    val tickHeightPx = with(density) { 8.dp.toPx() }
    val minorTickHeightPx = with(density) { 4.5.dp.toPx() }
    val activeTickHeightPx = with(density) { 10.dp.toPx() }
    val labelTopOffsetPx = with(density) { 21.dp.toPx() }

    val startPage = floor(smoothPos - 3f).toInt().coerceAtLeast(minPage)
    val endPage = ceil(smoothPos + 3f).toInt().coerceAtMost(maxPage)

    Canvas(
        modifier = modifier.clipToBounds()
    ) {
        val cx = size.width / 2f
        val cy = wheelRadiusPx
        val r = wheelRadiusPx - 1f

        // True circular speedometer dome cap: smoothly curved chord without rectangular blobs
        val domePath = Path().apply {
            addOval(
                Rect(
                    left = cx - r,
                    top = cy - r,
                    right = cx + r,
                    bottom = cy + r
                )
            )
        }

        clipPath(domePath) {
            // Solid opaque dark instrument housing gradient
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(SpeedoCrownDark, SpeedoBodyDark),
                    center = Offset(cx, size.height * 0.25f),
                    radius = wheelRadiusPx
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height)
            )

            // Precision bike speedometer minor intermediate half-step ticks (RTL: higher left, lower right)
            for (page in startPage until endPage) {
                val halfPos = page + 0.5f
                val offsetSteps = smoothPos - halfPos
                val alpha = PageDialMath.tickAlpha(offsetSteps)
                if (alpha <= 0.02f) continue

                val angleRad = Math.toRadians((offsetSteps * PageDialMath.DEG_PER_STEP).toDouble())
                val sinA = sin(angleRad).toFloat()
                val cosA = cos(angleRad).toFloat()
                val rOuter = wheelRadiusPx - tickTopOffsetPx
                val rInner = rOuter - minorTickHeightPx
                drawLine(
                    color = SpeedoTickWhite.copy(alpha = alpha * 0.26f),
                    start = Offset(cx + rOuter * sinA, cy - rOuter * cosA),
                    end = Offset(cx + rInner * sinA, cy - rInner * cosA),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Major speedometer page ticks + scaled tabular digits (RTL: higher left, lower right)
            for (page in startPage..endPage) {
                val offsetSteps = smoothPos - page
                val alpha = PageDialMath.tickAlpha(offsetSteps)
                if (alpha <= 0.01f) continue

                val angleRad = Math.toRadians((offsetSteps * PageDialMath.DEG_PER_STEP).toDouble())
                val sinA = sin(angleRad).toFloat()
                val cosA = cos(angleRad).toFloat()
                val isSelected = page == activeInt

                val rOuter = wheelRadiusPx - tickTopOffsetPx
                val rInner = rOuter - if (isSelected) activeTickHeightPx else tickHeightPx

                drawLine(
                    color = (if (isSelected) SpeedoGold else SpeedoTickWhite).copy(alpha = alpha * if (isSelected) 1f else 0.78f),
                    start = Offset(cx + rOuter * sinA, cy - rOuter * cosA),
                    end = Offset(cx + rInner * sinA, cy - rInner * cosA),
                    strokeWidth = if (isSelected) 2.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val label = formatNumber(page + displayOffset, isArabic)
                val textStyle = TextStyle(
                    fontSize = if (isSelected) 13.sp else 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = (if (isSelected) SpeedoGold else SpeedoLabelMuted).copy(alpha = alpha),
                    fontFeatureSettings = "tnum"
                )
                val measured = textMeasurer.measure(text = label, style = textStyle)
                val rLabel = wheelRadiusPx - labelTopOffsetPx - measured.size.height / 2f
                val lx = cx + rLabel * sinA - measured.size.width / 2f
                val ly = cy - rLabel * cosA - measured.size.height / 2f
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(lx, ly)
                )
            }

            // Crisp metallic bottom bezel horizon line across the circular chord
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, SpeedoRim, SpeedoRim, Color.Transparent)
                ),
                start = Offset(0f, size.height - 0.8.dp.toPx()),
                end = Offset(size.width, size.height - 0.8.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Brushed metallic upper arch bezel rim (sharp 1dp hairline)
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(SpeedoRimHighlight, SpeedoRim),
                startY = 0f,
                endY = size.height
            ),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.1.dp.toPx())
        )
    }
}
