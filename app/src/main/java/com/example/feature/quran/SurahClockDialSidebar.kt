package com.example.feature.quran

import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.formatNumber
import com.example.ui.theme.LocalQuranColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private val DialRed = Color(0xFFFF3B30)
private val DialReadoutRed = Color(0xFFFF6961)
private val DialReadoutBg = Color(0xFF19191B)
private val DialDetentEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val TickSpacingDp = 18.dp
private val TickRowHeightDp = 20.dp
private val SidebarWidthDp = 64.dp

private class DialHapticsController(
    private val vibrator: Vibrator?,
    private val view: android.view.View
) {
    private val hasVibrator: Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
    private val supportsTickPrimitive: Boolean = hasVibrator &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
        runCatching {
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) == true
        }.getOrDefault(false)

    private val minorEffect: VibrationEffect? = if (!hasVibrator) null else runCatching {
        when {
            supportsTickPrimitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                    .compose()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            else ->
                VibrationEffect.createOneShot(6L, 75)
        }
    }.getOrNull()

    private val majorEffect: VibrationEffect? = if (!hasVibrator) null else runCatching {
        when {
            supportsTickPrimitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.78f)
                    .compose()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            else ->
                VibrationEffect.createOneShot(11L, 140)
        }
    }.getOrNull()

    private var lastTickUptimeMs = 0L

    fun tick(isMajor: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (now - lastTickUptimeMs < 24L) return
        lastTickUptimeMs = now

        val effect = if (isMajor) majorEffect else minorEffect
        if (hasVibrator && effect != null) {
            val played = runCatching {
                vibrator?.vibrate(effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}

@Composable
private fun rememberDialHaptics(): DialHapticsController {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) {
        val vibrator = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
        }.getOrNull()
        DialHapticsController(vibrator = vibrator, view = view)
    }
}

private fun averageItemMetrics(info: LazyListLayoutInfo, totalCount: Int): Pair<Float, Float> {
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return 1f to (totalCount - 1).coerceAtLeast(1).toFloat()
    val avgItemSize = (visible.sumOf { it.size }.toFloat() / visible.size).coerceAtLeast(1f)
    val effectiveViewport = (
        info.viewportEndOffset - info.viewportStartOffset -
            info.beforeContentPadding - info.afterContentPadding
        ).toFloat().coerceAtLeast(avgItemSize)
    val visibleCount = (effectiveViewport / avgItemSize).coerceAtLeast(1f)
    val maxFirst = (totalCount - visibleCount).coerceAtLeast(1f)
    return avgItemSize to maxFirst
}

private fun dialIndexFromList(listState: LazyListState, totalCount: Int): Float {
    val maxIdx = (totalCount - 1).coerceAtLeast(1)
    val info = listState.layoutInfo
    val firstVisible = info.visibleItemsInfo.firstOrNull()
        ?: return listState.firstVisibleItemIndex.toFloat().coerceIn(0f, maxIdx.toFloat())
    return when {
        !listState.canScrollBackward -> 0f
        !listState.canScrollForward -> maxIdx.toFloat()
        else -> {
            val (avgItemSize, maxFirst) = averageItemMetrics(info, totalCount)
            val offsetFrac = (-firstVisible.offset).toFloat() / avgItemSize
            val raw = (listState.firstVisibleItemIndex + offsetFrac).coerceIn(0f, maxFirst)
            (raw / maxFirst * maxIdx.toFloat()).coerceIn(0f, maxIdx.toFloat())
        }
    }
}

private fun listTargetForDialIndex(
    dialIdx: Float,
    info: LazyListLayoutInfo,
    totalCount: Int
): Pair<Int, Int> {
    val maxIdx = (totalCount - 1).coerceAtLeast(0)
    if (maxIdx <= 0) return 0 to 0
    val (avgItemSize, maxFirst) = averageItemMetrics(info, totalCount)
    val raw = (dialIdx / maxIdx.toFloat() * maxFirst).coerceIn(0f, maxFirst)
    val item = floor(raw).toInt().coerceIn(0, maxIdx)
    val offsetPx = ((raw - item) * avgItemSize).roundToInt().coerceAtLeast(0)
    return item to offsetPx
}

/**
 * Right-edge 1–114 precision clock sidebar scroll dial synced two-way with [listState].
 * The visual tick track snaps smoothly to the exact integer [activeIdx] so the fixed red
 * indicator needle always aligns dead-center on the displayed number mark (never above or below),
 * paired with lossless proportional list mapping, smooth inertia, and tactile mechanical ticks.
 */
@Composable
fun SurahClockDialSidebar(
    listState: LazyListState,
    totalCount: Int,
    isArabicUi: Boolean,
    surahNames: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    if (totalCount <= 1) return

    val colors = LocalQuranColors.current
    val density = LocalDensity.current
    val dialHaptics = rememberDialHaptics()
    val scope = rememberCoroutineScope()

    val maxIdx = totalCount - 1
    val tickSpacingPx = with(density) { TickSpacingDp.toPx() }

    val surfaceFadeColor = if (colors.isAtmospheric) colors.sheetSurface else colors.surface
    val majorLineColor = if (colors.isDark) Color(0xFFB4B4BC) else Color(0xFF5A5A60)
    val minorLineColor = if (colors.isDark) Color(0xFF5E5E66) else Color(0xFFB8B8BF)
    val mutedLabelColor = colors.textSecondary

    var rawDialIndex by remember(totalCount) { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isSyncingFromDial by remember { mutableStateOf(false) }
    var showReadout by remember { mutableStateOf(false) }
    var lastHapticIdx by remember { mutableIntStateOf(0) }
    var overlaySignal by remember { mutableIntStateOf(0) }
    var hasEverScrolled by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    // Conflated scroll channel prevents overlapping scrollToItem coroutines during fast drags
    val scrollChannel = remember { Channel<Pair<Int, Int>>(Channel.CONFLATED) }
    LaunchedEffect(listState) {
        for ((item, offsetPx) in scrollChannel) {
            listState.scrollToItem(item, offsetPx)
        }
    }

    // Lossless continuous scroll position derived from the Surah LazyColumn
    val listDerivedIndex by remember(listState, totalCount) {
        derivedStateOf { dialIndexFromList(listState, totalCount) }
    }

    // Trigger tactile ticks whenever the active integer changes during interaction
    fun triggerHapticIfChanged(idx: Int, forceScrollActive: Boolean) {
        if (idx != lastHapticIdx) {
            lastHapticIdx = idx
            if (forceScrollActive) {
                val num = 1 + idx
                val isMajor = num == 1 || num == totalCount || num % 5 == 0
                dialHaptics.tick(isMajor = isMajor)
            }
        }
    }

    // Sync dial from list when user scrolls the Surah list directly (plus real scroll haptics!)
    LaunchedEffect(listDerivedIndex, listState.isScrollInProgress) {
        if (isDragging || isSyncingFromDial) return@LaunchedEffect
        val moved = abs(listDerivedIndex - rawDialIndex) > 0.015f
        val wasActive = listState.isScrollInProgress || (hasEverScrolled && moved)
        rawDialIndex = listDerivedIndex
        val nextIdx = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
        triggerHapticIfChanged(nextIdx, forceScrollActive = wasActive)
        if (wasActive) {
            hasEverScrolled = true
            overlaySignal += 1
        }
    }

    // Auto-hide readout pill smoothly after interaction stops
    LaunchedEffect(overlaySignal, isDragging) {
        if (isDragging) {
            showReadout = true
        } else if (overlaySignal > 0) {
            showReadout = true
            delay(950L)
            if (!isDragging) {
                showReadout = false
            }
        }
    }

    val activeIdx = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
    val activeNumber = 1 + activeIdx
    val activeSurahName = surahNames.getOrNull(activeIdx).orEmpty()

    // Track ALWAYS glides cleanly to the exact integer tick mark so the red needle
    // sits dead-center on the displayed number (e.g., exactly on the 20 mark when showing 20)
    val trackPosition by animateFloatAsState(
        targetValue = activeIdx.toFloat(),
        animationSpec = tween(durationMillis = 130, easing = DialDetentEase),
        label = "surah_dial_track_pos"
    )

    val readoutAlpha by animateFloatAsState(
        targetValue = if (showReadout) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = DialDetentEase),
        label = "surah_dial_readout_alpha"
    )
    val readoutScale by animateFloatAsState(
        targetValue = if (showReadout) 1f else 0.90f,
        animationSpec = tween(durationMillis = 180, easing = DialDetentEase),
        label = "surah_dial_readout_scale"
    )
    val readoutOffsetX by animateFloatAsState(
        targetValue = if (showReadout) 0f else 10f,
        animationSpec = tween(durationMillis = 180, easing = DialDetentEase),
        label = "surah_dial_readout_tx"
    )
    val railAccentAlpha by animateFloatAsState(
        targetValue = if (showReadout || isDragging) 1f else 0.35f,
        animationSpec = tween(durationMillis = 200),
        label = "surah_dial_rail_alpha"
    )

    val readoutText = remember(activeNumber, totalCount, isArabicUi) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = DialReadoutRed, fontWeight = FontWeight.Bold)) {
                append(formatNumber(activeNumber, isArabicUi))
            }
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.72f), fontWeight = FontWeight.Medium)) {
                append(" / ${formatNumber(totalCount, isArabicUi)}")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                contentDescription = "Surah dial $activeNumber of $totalCount"
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        // Floating dark readout pill positioned dead-center beside the red needle
        if (readoutAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .padding(end = SidebarWidthDp + 4.dp)
                    .graphicsLayer {
                        alpha = readoutAlpha
                        scaleX = readoutScale
                        scaleY = readoutScale
                        translationX = readoutOffsetX * density.density
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    }
                    .testTag("surah_dial_readout"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DialReadoutBg.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = readoutText,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1
                        )
                        if (activeSurahName.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 7.dp)
                                    .size(3.dp)
                                    .background(Color.White.copy(alpha = 0.35f), CircleShape)
                            )
                            Text(
                                text = activeSurahName,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                // Crisp subtle connector tick pointing toward the red needle
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(1.5.dp)
                        .background(DialRed.copy(alpha = 0.8f), RoundedCornerShape(1.dp))
                )
            }
        }

        // Fixed right-edge vertical dial sidebar
        BoxWithConstraints(
            modifier = Modifier
                .width(SidebarWidthDp)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.28f to surfaceFadeColor.copy(alpha = 0.90f),
                        1.0f to surfaceFadeColor.copy(alpha = 0.98f)
                    )
                )
                .pointerInput(totalCount, tickSpacingPx) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            settleJob?.cancel()
                            settleJob = null
                            isDragging = true
                            isSyncingFromDial = true
                            hasEverScrolled = true
                            showReadout = true
                            lastHapticIdx = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
                            dialHaptics.tick(isMajor = false)
                            velocityTracker.resetTracking()
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val deltaIndex = -dragAmount / tickSpacingPx
                            rawDialIndex = (rawDialIndex + deltaIndex).coerceIn(0f, maxIdx.toFloat())
                            val targetIdx = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
                            triggerHapticIfChanged(targetIdx, forceScrollActive = true)
                            scrollChannel.trySend(
                                listTargetForDialIndex(rawDialIndex, listState.layoutInfo, totalCount)
                            )
                            overlaySignal += 1
                        },
                        onDragEnd = {
                            isDragging = false
                            val velocityPxPerSec = velocityTracker.calculateVelocity().y
                            // Convert px/sec into indices/sec (drag up = higher Surah)
                            var indicesPerSec = (-velocityPxPerSec / tickSpacingPx).coerceIn(-160f, 160f)
                            settleJob?.cancel()
                            settleJob = scope.launch {
                                var prevNanos = withFrameNanos { it }
                                while (abs(indicesPerSec) > 0.6f) {
                                    val nowNanos = withFrameNanos { it }
                                    val dtSec = ((nowNanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                    prevNanos = nowNanos

                                    rawDialIndex = (rawDialIndex + indicesPerSec * dtSec).coerceIn(0f, maxIdx.toFloat())
                                    // Smooth frame-rate-independent damping (~0.90 per 16ms frame)
                                    indicesPerSec *= Math.pow(0.90, (dtSec / 0.016f).toDouble()).toFloat()

                                    val targetIdx = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
                                    triggerHapticIfChanged(targetIdx, forceScrollActive = true)
                                    scrollChannel.trySend(
                                        listTargetForDialIndex(rawDialIndex, listState.layoutInfo, totalCount)
                                    )
                                    overlaySignal += 1
                                }
                                // Smooth magnetic settle onto exact integer detent (zero drift on release)
                                val snapped = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
                                val anim = Animatable(rawDialIndex)
                                anim.animateTo(
                                    targetValue = snapped.toFloat(),
                                    animationSpec = tween(durationMillis = 120, easing = DialDetentEase)
                                ) {
                                    rawDialIndex = value
                                    scrollChannel.trySend(
                                        listTargetForDialIndex(value, listState.layoutInfo, totalCount)
                                    )
                                }
                                rawDialIndex = snapped.toFloat()
                                scrollChannel.trySend(
                                    listTargetForDialIndex(snapped.toFloat(), listState.layoutInfo, totalCount)
                                )
                                triggerHapticIfChanged(snapped, forceScrollActive = true)
                                overlaySignal += 1
                                delay(80L)
                                isSyncingFromDial = false
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            settleJob?.cancel()
                            val snapped = rawDialIndex.roundToInt().coerceIn(0, maxIdx)
                            settleJob = scope.launch {
                                rawDialIndex = snapped.toFloat()
                                scrollChannel.trySend(
                                    listTargetForDialIndex(snapped.toFloat(), listState.layoutInfo, totalCount)
                                )
                                overlaySignal += 1
                                delay(80L)
                                isSyncingFromDial = false
                            }
                        }
                    )
                }
                .pointerInput(totalCount, tickSpacingPx) {
                    detectTapGestures { offset ->
                        val centerY = size.height / 2f
                        val deltaIdx = ((offset.y - centerY) / tickSpacingPx).roundToInt()
                        if (deltaIdx != 0) {
                            settleJob?.cancel()
                            val targetIdx = (activeIdx + deltaIdx).coerceIn(0, maxIdx)
                            hasEverScrolled = true
                            isSyncingFromDial = true
                            triggerHapticIfChanged(targetIdx, forceScrollActive = true)
                            settleJob = scope.launch {
                                val startVal = rawDialIndex
                                val anim = Animatable(startVal)
                                anim.animateTo(
                                    targetValue = targetIdx.toFloat(),
                                    animationSpec = tween(durationMillis = 220, easing = DialDetentEase)
                                ) {
                                    rawDialIndex = value
                                    scrollChannel.trySend(
                                        listTargetForDialIndex(value, listState.layoutInfo, totalCount)
                                    )
                                }
                                rawDialIndex = targetIdx.toFloat()
                                scrollChannel.trySend(
                                    listTargetForDialIndex(targetIdx.toFloat(), listState.layoutInfo, totalCount)
                                )
                                overlaySignal += 1
                                delay(80L)
                                isSyncingFromDial = false
                            }
                        } else {
                            dialHaptics.tick(isMajor = false)
                            overlaySignal += 1
                        }
                    }
                }
                .testTag("surah_clock_dial"),
            contentAlignment = Alignment.CenterEnd
        ) {
            val viewportHeight = maxHeight.coerceAtMost(360.dp)
            val halfVisibleTicks = ((viewportHeight / TickSpacingDp) / 2f).toInt() + 2
            val centerTrackIdx = trackPosition.roundToInt().coerceIn(0, maxIdx)
            val startTick = (centerTrackIdx - halfVisibleTicks).coerceAtLeast(0)
            val endTick = (centerTrackIdx + halfVisibleTicks).coerceAtMost(maxIdx)

            // Delicate inner hairline rail framing the precision dial
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(0.5.dp)
                    .height(viewportHeight * 0.72f)
                    .graphicsLayer { alpha = railAccentAlpha }
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.25f to colors.divider.copy(alpha = 0.85f),
                            0.75f to colors.divider.copy(alpha = 0.85f),
                            1.0f to Color.Transparent
                        )
                    )
            )

            // Soft center slot highlight behind the active tick mark
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth()
                    .height(22.dp)
                    .graphicsLayer { alpha = 0.45f + 0.55f * railAccentAlpha }
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.55f to DialRed.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
                            1.0f to DialRed.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
                        )
                    )
            )

            // Vertically masked tick track (every row shares identical TickRowHeightDp for pixel-exact centering)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(viewportHeight)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.22f to Color.Black,
                                0.78f to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                for (i in startTick..endTick) {
                    val num = 1 + i
                    val isMajor = num == 1 || num == totalCount || num % 5 == 0
                    val dist = abs(i - trackPosition)
                    val proximity = (1f - dist).coerceIn(0f, 1f)
                    val isCurrent = i == activeIdx
                    val yOffsetPx = ((i - trackPosition) * tickSpacingPx).roundToInt()

                    // Subtle barrel perspective: edge ticks ease slightly smaller & softer
                    val barrelScale = (1f - dist * 0.015f).coerceIn(0.84f, 1f) + proximity * 0.14f
                    val barrelAlpha = (1f - dist * 0.055f).coerceIn(0.35f, 1f)
                    val labelColor = lerp(mutedLabelColor, DialRed, proximity)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TickRowHeightDp)
                            .offset { IntOffset(0, yOffsetPx) },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            val showLabel = isMajor || proximity > 0.08f
                            if (showLabel) {
                                Text(
                                    text = formatNumber(num, isArabicUi),
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (isCurrent || proximity > 0.5f) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                        color = labelColor,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.graphicsLayer {
                                        alpha = if (isMajor) barrelAlpha else proximity * barrelAlpha
                                        scaleX = barrelScale
                                        scaleY = barrelScale
                                        transformOrigin = TransformOrigin(1f, 0.5f)
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(
                                        when {
                                            isMajor -> 18.dp
                                            proximity > 0.05f -> (10f + 8f * proximity).dp
                                            else -> 10.dp
                                        }
                                    )
                                    .height(1.5.dp)
                                    .graphicsLayer {
                                        alpha = if (isMajor) {
                                            barrelAlpha * (1f - proximity * 0.65f)
                                        } else {
                                            barrelAlpha * (0.65f - proximity * 0.35f)
                                        }
                                    }
                                    .background(
                                        color = if (isMajor || isCurrent) majorLineColor else minorLineColor,
                                        shape = RoundedCornerShape(1.dp)
                                    )
                            )
                        }
                    }
                }
            }

            // Fixed center red indicator needle locked dead-center with soft glow & ruby anchor dot
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(30.dp)
                    .height(8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                0.0f to DialRed.copy(alpha = 0.0f),
                                0.35f to DialRed.copy(alpha = 0.20f),
                                1.0f to DialRed.copy(alpha = 0.34f)
                            ),
                            shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(2.2.dp)
                        .background(
                            color = DialRed,
                            shape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(DialRed, CircleShape)
                )
            }
        }
    }
}
